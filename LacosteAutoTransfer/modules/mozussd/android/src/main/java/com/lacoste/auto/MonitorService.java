package com.lacoste.auto;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import java.util.HashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

public class MonitorService extends Service {

    private static final String CANAL_ID = "autosistema_monitor";

    private static final long COOLDOWN_FALHA_MS = 120000;
    private static final long INTERVALO_HEARTBEAT_MS = 30000;
    private static final long INTERVALO_LICENCA_MS = 60000;
    private static final long INTERVALO_RETRY_ERRO_MS = 6000;

    private static final int MAX_TENTATIVAS_ERRO = 3;
    private static final int NOTIF_ID = 7788;

    private static final String TAG = "MonitorService";
    public static final String ACTION_WAKE = "com.lacoste.auto.ACTION_WAKE_ORDER";

    private static volatile boolean processandoPedido = false;
    private static volatile boolean consultandoFila = false;

    private static final Map<String, Long> ultimaFalhaPorPedido =
            new HashMap<>();

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final Runnable licenseRunnable = new Runnable() {
        @Override
        public void run() {
            Context ctx = getApplicationContext();

            if (!LicenseManager.estaAtivado(ctx)) {
                AppLog.add(ctx, TAG,
                        "Licença expirada/inválida. MonitorService será parado.");
                handler.removeCallbacks(heartbeatRunnable);
                try { expo.modules.mozussd.TokenRevalidator.stopAllPollings(ctx, "Licença/token inválido — associa outra vez no bot"); } catch (Exception ignored) {}
                stopSelf();
                return;
            }

            handler.postDelayed(this, INTERVALO_LICENCA_MS);
        }
    };

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {

            try {
                ApiClient.enviarHeartbeat(
                        MonitorService.this.getApplicationContext()
                );
            } catch (Exception e) {
                AppLog.add(
                        MonitorService.this.getApplicationContext(),
                        TAG,
                        "Erro no heartbeat: " + e.getMessage()
                );
            }

            handler.postDelayed(
                    this,
                    INTERVALO_HEARTBEAT_MS
            );
        }
    };

    @Override
    public void onCreate() {

        super.onCreate();

        criarCanalSeNecessario();

        try {
            startForeground(
                    NOTIF_ID,
                    construirNotificacao()
            );
        } catch (Exception e) {

            AppLog.add(
                    getApplicationContext(),
                    TAG,
                    "Erro ao iniciar foreground: " + e.getMessage()
            );
        }

        handler.post(heartbeatRunnable);
        handler.post(licenseRunnable);
        try { expo.modules.mozussd.TokenRevalidator.INSTANCE.start(getApplicationContext()); } catch (Exception ignored) {}
        // Só puxa pedidos de MB se o token tiver capability "transfer"
        if (Prefs.hasCapability(getApplicationContext(), "transfer")) {
            PollingService.iniciar(getApplicationContext());
        } else {
            AppLog.add(getApplicationContext(), TAG, "Polling de pedidos OFF — token sem capability transfer");
            PollingService.parar();
        }

        try {
            TtsHelper.iniciar(
                    getApplicationContext()
            );
        } catch (Exception e) {

            AppLog.add(
                    getApplicationContext(),
                    TAG,
                    "Erro ao iniciar TTS: " + e.getMessage()
            );
        }

        AppLog.add(
                getApplicationContext(),
                TAG,
                "MonitorService iniciado."
        );
    }

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId
    ) {
        Context ctx = getApplicationContext();
        // Qualquer start/wake tenta a fila (FCM, poll, boot, UI)
        boolean wake = intent == null || intent.getAction() == null
                || ACTION_WAKE.equals(intent.getAction())
                || Intent.ACTION_RUN.equals(intent.getAction());
        if (wake && !processandoPedido) {
            if (!Prefs.hasCapability(ctx, "transfer")) {
                AppLog.add(ctx, TAG, "WAKE ignorado: sem capability transfer (modo só SMS)");
            } else if (!ApiClient.identidadeLocalValida(ctx)) {
                AppLog.add(ctx, TAG, "WAKE ignorado: identidade local inválida");
            } else if (!LicenseManager.estaAtivado(ctx)) {
                AppLog.add(ctx, TAG, "WAKE ignorado: LicenseManager não activado (falta token/baseUrl)");
            } else if (!Prefs.getComunicacaoAtiva(ctx)) {
                AppLog.add(ctx, TAG, "WAKE ignorado: comunicação inactiva");
            } else {
                // Já NÃO bloqueia por temSimDisponivel (Vodacom) — isso impedia ver pedidos
                consultarFila(ctx);
            }
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {

        handler.removeCallbacks(
                heartbeatRunnable
        );
        handler.removeCallbacks(licenseRunnable);
        PollingService.parar();
        consultandoFila = false;
        processandoPedido = false;

        AppLog.add(
                getApplicationContext(),
                TAG,
                "MonitorService parado."
        );
        try { expo.modules.mozussd.LegacyOrderBridge.onStopped(); } catch (Throwable ignored) {}

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private boolean temSimDisponivel(Context ctx) {
        // Não bloquear a fila por operadora. O UssdTransferManager trata falhas de SIM.
        return true;
    }

    
    /** Auto-envio 20/3 min antes da hora configurada (expiration-config). */
    private void verificarAutoEnvio(final Context ctx) {
        try {
            String hour = Prefs.getAutoEnvioHora(ctx); // HH:MM or null
            String dest = Prefs.getAutoEnvioDestino(ctx);
            boolean on = Prefs.isAutoEnvioAtivo(ctx);
            if (!on || hour == null || hour.isEmpty() || dest == null || dest.isEmpty()) return;
            java.util.Calendar now = java.util.Calendar.getInstance();
            String[] parts = hour.split(":");
            int th = Integer.parseInt(parts[0]);
            int tm = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            int nowM = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
            int targetM = th * 60 + tm;
            int diff = targetM - nowM;
            if (diff == 20) {
                AppLog.add(ctx, TAG, "Auto-envio: aviso -20 min saldo → " + dest);
                // consulta saldo SIM ativo e notifica
                final int sim = Prefs.getSimAtivo(ctx);
                UssdTransferManager.consultarSaldo(ctx, sim, new UssdTransferManager.SaldoCallback() {
                    @Override public void onErro(int s, String m) { AppLog.add(ctx, TAG, "Auto-envio aviso erro: " + m); }
                    @Override public void onSaldoLido(int s, int saldoMB) {
                        AppLog.add(ctx, TAG, "Auto-envio aviso: SIM" + s + " = " + saldoMB + "MB → " + dest);
                    }
                });
            } else if (diff == 3) {
                AppLog.add(ctx, TAG, "Auto-envio: -3 min executar envio quase total → " + dest);
                final int sim = Prefs.getSimAtivo(ctx);
                UssdTransferManager.consultarSaldo(ctx, sim, new UssdTransferManager.SaldoCallback() {
                    @Override public void onErro(int s, String m) { AppLog.add(ctx, TAG, "Auto-envio erro saldo: " + m); }
                    @Override public void onSaldoLido(int s, int saldoMB) {
                        if (saldoMB <= 10) {
                            AppLog.add(ctx, TAG, "Auto-envio: saldo " + saldoMB + "MB <=10 — não envia");
                            return;
                        }
                        int enviar = saldoMB - 10;
                        if (enviar < 100) {
                            AppLog.add(ctx, TAG, "Auto-envio: " + enviar + "MB <100 — não envia");
                            return;
                        }
                        UssdTransferManager.transferir(ctx, enviar, dest, new UssdTransferManager.ResultadoCallback() {
                            @Override public void onErro(String m) { AppLog.add(ctx, TAG, "Auto-envio falhou: " + m); }
                            @Override public void onFalhaSaldoInsuficiente(String d) { AppLog.add(ctx, TAG, "Auto-envio saldo insuf: " + d); }
                            @Override public void onSucesso(int simR, int rest) {
                                AppLog.add(ctx, TAG, "Auto-envio OK: enviou até restar " + rest + "MB");
                            }
                        });
                    }
                });
            }
        } catch (Throwable t) {
            AppLog.add(ctx, TAG, "Auto-envio: " + t.getMessage());
        }
    }

    private void consultarFila(final Context ctx) {
        if (processandoPedido || consultandoFila) return;
        // UNIÃO: lock local do motor antigo apenas (processandoPedido/consultandoFila)
        // Não consulta UssdSession/ClientesMbAgent — esses deixaram de ser executores.
        consultandoFila = true;

        AppLog.add(
                ctx,
                TAG,
                "A consultar fila..."
        );

        ApiClient.buscarPedidos(
                ctx,
                new ApiClient.PedidosCallback() {

                    @Override
                    public void onPedidos(JSONArray pedidos) {
                        consultandoFila = false;

                        if (pedidos == null
                                || pedidos.length() == 0) {

                            return;
                        }

                        for (int i = 0;
                             i < pedidos.length();
                             i++) {

                            JSONObject pedido =
                                    pedidos.optJSONObject(i);

                            if (pedido == null) {
                                continue;
                            }

                            String pedidoId =
                                    pedido.optString(
                                            "pedidoId",
                                            ""
                                    );

                            if (pedidoId.isEmpty()) {
                                continue;
                            }

                            Long ultimaFalha =
                                    ultimaFalhaPorPedido.get(
                                            pedidoId
                                    );

                            boolean podeTentar =
                                    ultimaFalha == null
                                            || System.currentTimeMillis()
                                            - ultimaFalha
                                            >= COOLDOWN_FALHA_MS;

                            if (podeTentar) {

                                processarPedido(
                                        ctx,
                                        pedido
                                );

                                return;
                            }
                        }
                    }

                    @Override
                    public void onErro(String motivo) {
                        consultandoFila = false;

                        AppLog.add(
                                ctx,
                                TAG,
                                "Falha ao consultar fila: "
                                        + motivo
                        );
                    }
                }
        );
    }

    private void processarPedido(
            final Context ctx,
            JSONObject pedido
    ) {

        final String pedidoId =
                pedido.optString(
                        "pedidoId",
                        ""
                );

        if (pedidoId.isEmpty()) {
            return;
        }

        if (Prefs.pedidoJaEntregue(
                ctx,
                pedidoId
        )) {

            AppLog.add(
                    ctx,
                    TAG,
                    "Pedido " + pedidoId
                            + " ja foi entregue antes -- "
                            + "NAO vou redisscar, "
                            + "so reenvio a confirmacao ao painel."
            );

            ApiClient.concluirPedido(
                    ctx,
                    pedidoId,
                    new ApiClient.ConcluirCallback() {

                        @Override
                        public void onResultado(boolean ok) {

                            AppLog.add(
                                    ctx,
                                    TAG,
                                    "Reenvio de confirmacao do pedido "
                                            + pedidoId
                                            + ": "
                                            + ok
                            );
                        }
                    }
            );

            return;
        }

        String tipo =
                pedido.optString(
                        "tipo",
                        pedido.optString("type", "megas")
                );

        if ("stock".equalsIgnoreCase(tipo) || pedido.optBoolean("stockAutomation", false)) {
            processarPedidoStock(ctx, pedido, pedidoId);
            return;
        }

        if ("credito".equalsIgnoreCase(tipo)) {

            processarPedidoCredito(
                    ctx,
                    pedido,
                    pedidoId
            );

            return;
        }

        String numero =
                pedido.optString(
                        "numero",
                        ""
                );

        int quantidadeMB =
                pedido.optInt(
                        "quantidadeMB",
                        0
                );

        String quantidadeLabel =
                pedido.optString(
                        "quantidadeLabel",
                        quantidadeMB + "MB"
                );

        if (numero.isEmpty()
                || quantidadeMB <= 0) {

            AppLog.add(
                    ctx,
                    TAG,
                    "Pedido " + pedidoId
                            + " ignorado -- dados invalidos "
                            + "(numero=" + numero
                            + " mb=" + quantidadeMB
                            + ")"
            );

            ApiClient.falharPedido(
                    ctx,
                    pedidoId,
                    "Dados do pedido invalidos "
                            + "(numero ou quantidade em falta)."
            );

            ultimaFalhaPorPedido.put(
                    pedidoId,
                    System.currentTimeMillis()
            );

            return;
        }

        boolean modoTeste = pedido.optBoolean("testMode", false);

        // A verificação de pagamento pertence exclusivamente ao LC Verification.
        // Este APK recebe apenas pedidos já liberados pelo servidor.
        if (!modoTeste) {
            AppLog.add(ctx, TAG, "Pedido liberado pelo servidor; LC Verification já tratou o pagamento quando exigido.");
        }

        if (processandoPedido) {
            return;
        }

        int simPreferencia = pedido.optInt("simPreference", 0);
        if (simPreferencia == 1 || simPreferencia == 2) {
            Prefs.setSimAtivo(ctx, simPreferencia);
            AppLog.add(ctx, TAG, "SIM definido pelo pedido: SIM " + simPreferencia);
        }

        processandoPedido = true;

        AppLog.add(
                ctx,
                TAG,
                "Pedido recebido: "
                        + quantidadeLabel
                        + " para "
                        + numero
                        + " (id="
                        + pedidoId
                        + ")"
        );

        tentarTransferencia(
                ctx,
                pedidoId,
                numero,
                quantidadeMB,
                1
        );
    }

    private void processarPedidoStock(Context ctx, JSONObject pedido, String pedidoId) {
        if (processandoPedido) return;
        int repetitions = pedido.optInt("stockRepetitions", pedido.optInt("repetitions", pedido.optInt("quantidadeMB", 1)));
        String target = pedido.optString("stockTarget", pedido.optString("targetValue", pedido.optString("valorMT", "")));
        int sim = pedido.optInt("simPreference", pedido.optInt("sim", Prefs.getSimAtivo(ctx)));
        if (sim != 1 && sim != 2) sim = 1;
        if (repetitions < 1 || repetitions > 100 || target == null || !target.matches("[0-9]{1,8}")) {
            ApiClient.falharPedido(ctx, pedidoId, "Dados de STOCK inválidos: repetições/valor ausentes.");
            return;
        }
        processandoPedido = true;
        final int simFinal = sim;
        AppLog.add(ctx, TAG, "STOCK recebido pelo MonitorService: " + repetitions + " ciclos, valor=" + target + ", SIM=" + simFinal + ", pedido=" + pedidoId);
        UssdAccessibilityService.iniciarStock(ctx, repetitions, target, simFinal, new UssdAccessibilityService.StockCallback() {
            @Override public void onComplete(boolean success, String summary) {
                if (success) {
                    Prefs.marcarPedidoEntregue(ctx, pedidoId);
                    ApiClient.concluirPedido(ctx, pedidoId, ok -> {
                        AppLog.add(ctx, TAG, "STOCK concluído e reportado ao API pedido=" + pedidoId + " api=" + ok + " | " + summary);
                        liberarProcessamentoDepois(ctx, pedidoId, true);
                    });
                } else {
                    ApiClient.falharPedido(ctx, pedidoId, summary == null || summary.isEmpty() ? "STOCK não concluído." : summary);
                    AppLog.add(ctx, TAG, "STOCK falhou pedido=" + pedidoId + " | " + summary);
                    liberarProcessamentoDepois(ctx, pedidoId, false);
                }
            }
            @Override public void onError(String reason) {
                ApiClient.falharPedido(ctx, pedidoId, "STOCK não iniciado: " + reason);
                AppLog.add(ctx, TAG, "STOCK não iniciado pedido=" + pedidoId + " | " + reason);
                liberarProcessamentoDepois(ctx, pedidoId, false);
            }
        });
    }

    private void processarPedidoCredito(
            Context ctx,
            JSONObject pedido,
            String pedidoId
    ) {

        String numero =
                pedido.optString(
                        "numero",
                        ""
                );

        String valorMT =
                pedido.optString(
                        "valorMT",
                        pedido.optString(
                                "valor",
                                ""
                        )
                );

        if (numero.isEmpty()
                || valorMT.isEmpty()) {

            AppLog.add(
                    ctx,
                    TAG,
                    "Pedido de credito "
                            + pedidoId
                            + " ignorado -- dados invalidos "
                            + "(numero="
                            + numero
                            + " valorMT="
                            + valorMT
                            + ")"
            );

            ApiClient.falharPedido(
                    ctx,
                    pedidoId,
                    "Dados do pedido de credito invalidos "
                            + "(numero ou valorMT em falta)."
            );

            ultimaFalhaPorPedido.put(
                    pedidoId,
                    System.currentTimeMillis()
            );

            return;
        }

        if (processandoPedido) {
            return;
        }

        processandoPedido = true;

        AppLog.add(
                ctx,
                TAG,
                "Pedido de credito recebido: "
                        + valorMT
                        + "MT para "
                        + numero
                        + " (id="
                        + pedidoId
                        + ")"
        );

        tentarTransferenciaCredito(
                ctx,
                pedidoId,
                numero,
                valorMT,
                1
        );
    }

    private void tentarTransferenciaCredito(
            final Context ctx,
            final String pedidoId,
            final String numero,
            final String valorMT,
            final int tentativa
    ) {

        UssdTransferManager.transferirCredito(
                ctx,
                valorMT,
                numero,
                new UssdTransferManager.ResultadoCreditoCallback() {

                    @Override
                    public void onSucesso(int sim) {

                        AppLog.add(
                                ctx,
                                TAG,
                                "Pedido de credito concluido "
                                        + "(id="
                                        + pedidoId
                                        + ", via SIM "
                                        + sim
                                        + ") -- "
                                        + "a confirmar ao painel..."
                        );

                        ultimaFalhaPorPedido.remove(
                                pedidoId
                        );

                        Prefs.marcarPedidoEntregue(
                                ctx,
                                pedidoId
                        );

                        liberarProcessamentoDepois(
                                ctx,
                                pedidoId,
                                true
                        );

                        ApiClient.concluirPedido(
                                ctx,
                                pedidoId,
                                new ApiClient.ConcluirCallback() {

                                    @Override
                                    public void onResultado(
                                            boolean ok
                                    ) {

                                        AppLog.add(
                                                ctx,
                                                TAG,
                                                "Pedido de credito "
                                                        + pedidoId
                                                        + " confirmado ao painel: "
                                                        + ok
                                        );

                                        liberarProcessamento();
                                    }
                                }
                        );
                    }

                    @Override
                    public void onErro(String motivo) {

                        String m =
                                motivo == null
                                        ? ""
                                        : motivo.toLowerCase();

                        boolean definitivo =
                                m.contains(
                                        "saldo insuficiente"
                                )
                                || m.contains(
                                        "numero invalido"
                                )
                                || m.contains(
                                        "valor de credito invalido"
                                )
                                || m.contains(
                                        "proprio numero"
                                );

                        if (definitivo
                                || tentativa
                                >= MAX_TENTATIVAS_ERRO) {

                            AppLog.add(
                                    ctx,
                                    TAG,
                                    "Pedido de credito "
                                            + pedidoId
                                            + ": falhou ("
                                            + motivo
                                            + ")"
                            );

                            ApiClient.falharPedido(
                                    ctx,
                                    pedidoId,
                                    motivo
                            );

                            ultimaFalhaPorPedido.put(
                                    pedidoId,
                                    System.currentTimeMillis()
                            );

                            liberarProcessamento();

                            return;
                        }

                        final int proximaTentativa =
                                tentativa + 1;

                        AppLog.add(
                                ctx,
                                TAG,
                                "Pedido de credito "
                                        + pedidoId
                                        + ": erro tecnico ("
                                        + motivo
                                        + ") -- tentativa "
                                        + proximaTentativa
                                        + "/"
                                        + MAX_TENTATIVAS_ERRO
                                        + " em 6s..."
                        );

                        handler.postDelayed(
                                new Runnable() {

                                    @Override
                                    public void run() {

                                        tentarTransferenciaCredito(
                                                ctx,
                                                pedidoId,
                                                numero,
                                                valorMT,
                                                proximaTentativa
                                        );
                                    }
                                },
                                INTERVALO_RETRY_ERRO_MS
                        );
                    }
                }
        );
    }

    private void tentarTransferencia(
            final Context ctx,
            final String pedidoId,
            final String numero,
            final int quantidadeMB,
            final int tentativa
    ) {

        UssdTransferManager.transferir(
                ctx,
                quantidadeMB,
                numero,
                new UssdTransferManager.ResultadoCallback() {

                    @Override
                    public void onSucesso(
                            int sim,
                            int saldoRestanteMB
                    ) {

                        AppLog.add(
                                ctx,
                                TAG,
                                "Pedido concluido "
                                        + "(id="
                                        + pedidoId
                                        + ", via SIM "
                                        + sim
                                        + ", saldo restante "
                                        + saldoRestanteMB
                                        + "MB) -- "
                                        + "a confirmar ao painel..."
                        );

                        ultimaFalhaPorPedido.remove(
                                pedidoId
                        );

                        Prefs.marcarPedidoEntregue(
                                ctx,
                                pedidoId
                        );

                        ApiClient.concluirPedido(
                                ctx,
                                pedidoId,
                                new ApiClient.ConcluirCallback() {

                                    @Override
                                    public void onResultado(
                                            boolean ok
                                    ) {

                                        AppLog.add(
                                                ctx,
                                                TAG,
                                                "Pedido "
                                                        + pedidoId
                                                        + " confirmado ao painel: "
                                                        + ok
                                        );

                                        liberarProcessamento();
                                    }
                                }
                        );

                        handler.postDelayed(
                                new Runnable() {

                                    @Override
                                    public void run() {

                                        liberarProcessamento();
                                    }
                                },
                                INTERVALO_HEARTBEAT_MS
                        );
                    }

                    @Override
                    public void onFalhaSaldoInsuficiente(
                            String detalhes
                    ) {

                        AppLog.add(
                                ctx,
                                TAG,
                                "Pedido falhou (id="
                                        + pedidoId
                                        + "): "
                                        + detalhes
                        );

                        ApiClient.falharPedido(
                                ctx,
                                pedidoId,
                                detalhes
                        );

                        ultimaFalhaPorPedido.put(
                                pedidoId,
                                System.currentTimeMillis()
                        );

                        liberarProcessamento();
                    }

                    @Override
                    public void onErro(String motivo) {

                        if (tentativa
                                < MAX_TENTATIVAS_ERRO) {

                            final int proximaTentativa =
                                    tentativa + 1;

                            AppLog.add(
                                    ctx,
                                    TAG,
                                    "Pedido "
                                            + pedidoId
                                            + ": erro tecnico ("
                                            + motivo
                                            + ") -- tentativa "
                                            + proximaTentativa
                                            + "/"
                                            + MAX_TENTATIVAS_ERRO
                                            + " em 6s..."
                            );

                            handler.postDelayed(
                                    new Runnable() {

                                        @Override
                                        public void run() {

                                            tentarTransferencia(
                                                    ctx,
                                                    pedidoId,
                                                    numero,
                                                    quantidadeMB,
                                                    proximaTentativa
                                            );
                                        }
                                    },
                                    INTERVALO_RETRY_ERRO_MS
                            );

                            return;
                        }

                        AppLog.add(
                                ctx,
                                TAG,
                                "Pedido "
                                        + pedidoId
                                        + ": falhou apos "
                                        + MAX_TENTATIVAS_ERRO
                                        + " tentativas: "
                                        + motivo
                        );

                        ApiClient.falharPedido(
                                ctx,
                                pedidoId,
                                motivo
                        );

                        ultimaFalhaPorPedido.put(
                                pedidoId,
                                System.currentTimeMillis()
                        );

                        liberarProcessamento();
                    }
                }
        );
    }




    private void liberarProcessamento() {
        processandoPedido = false;
    }

    private void liberarProcessamentoDepois(
            Context ctx,
            String pedidoId,
            boolean sucesso
    ) {

        handler.postDelayed(
                new Runnable() {

                    @Override
                    public void run() {

                        if (processandoPedido) {

                            AppLog.add(
                                    ctx,
                                    TAG,
                                    "Liberando processamento do pedido "
                                            + pedidoId
                            );

                            processandoPedido = false;
                        }
                    }
                },
                INTERVALO_HEARTBEAT_MS
        );
    }

    private void criarCanalSeNecessario() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel canal =
                    new NotificationChannel(
                            CANAL_ID,
                            "Monitor Autosistema",
                            NotificationManager.IMPORTANCE_LOW
                    );

            canal.setDescription(
                    "Mantém o monitor de pedidos e FCM ativo."
            );

            canal.setShowBadge(false);

            NotificationManager nm =
                    (NotificationManager)
                            getSystemService(
                                    NotificationManager.class
                            );

            if (nm != null) {
                nm.createNotificationChannel(canal);
            }
        }
    }

    private Notification construirNotificacao() {

        int total = 0;

        try {
            total = Prefs.getTotalEnviados(this);
        } catch (Exception ignored) {
        }

        return new NotificationCompat.Builder(
                this,
                CANAL_ID
        )
                .setContentTitle(
                        "Autosistema Transfer ativo"
                )
                .setContentText(
                        "A monitorizar M-Pesa/E-Mola • "
                                + total
                                + " enviados"
                )
                .setSmallIcon(
                        android.R.drawable.stat_sys_download_done
                )
                .setOngoing(true)
                .setPriority(
                        NotificationCompat.PRIORITY_LOW
                )
                .build();
    }
}