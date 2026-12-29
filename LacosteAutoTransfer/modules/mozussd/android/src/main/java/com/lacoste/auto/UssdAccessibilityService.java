package com.lacoste.auto;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.app.NotificationCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;

import java.util.List;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UssdAccessibilityService extends AccessibilityService {

    private static final String TAG = "UssdAccessibility";

    private static final String CANAL_ID = "autosistema_monitor";

    private static final long DEBOUNCE_MS = 120L;
    private static final long REDE_SEGURANCA_MS = 150L;
    private static final long TIMEOUT_TOTAL_MS = 45000L;
    private static final long STALE_THRESHOLD_MS = 60000L;

    private static final int NOTIF_ID_USSD = 7789;

    private static final String KW_CANCELAR = "cancelar";
    private static final String KW_ENVIAR = "enviar";
    private static final String KW_OK = "ok";

    private static final String KW_INTERNET = "servicos de internet";
    private static final String KW_TRANSFERIR = "transferir megas";
    private static final String KW_SALDO_DLG = "saldo de dados";
    private static final String KW_QUANTOS = "quantos megas";
    private static final String KW_RECIPIENTE = "numero do recipiente";

    private static final String KW_SUCESSO = "transferiste com sucesso";
    private static final String KW_LIMITE = "limite diario";
    private static final String KW_INSUF = "saldo insuficiente";
    private static final String KW_MMI = "codigo mmi invalido";
    private static final String KW_PROPRIO_NUMERO = "proprio numero";
    private static final String KW_PROPRIO_NUMERO_ALT = "nao estas permitido";

    private static final String KW_CRED_MENU_PRINCIPAL = "super jackpot";
    private static final String KW_CRED_TRANSFERIR = "transferir credito";
    private static final String KW_CRED_INTRODUZ_VALOR = "introduz valor";
    private static final String KW_CRED_SUCESSO = "efectuada com sucesso";
    private static final String KW_CRED_SALDO_LABEL = "saldo:";
    private static final String KW_CRED_OFERTA_REJEITAR = "rejeitar";
    private static final String KW_CRED_PROMO_INTERSTICIAL =
            "couldnt guess the best offer";

    private static volatile long inicioOperacaoMs = 0L;

    private static UssdAccessibilityService instancia;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private volatile Estado estado = Estado.IDLE;

    private volatile TipoOperacao tipoOperacaoAtual = TipoOperacao.MEGAS;

    private TransferenciaCallback callbackAtual;
    private CreditoCallback creditoCallbackAtual;

    private String numeroAtual;
    private int quantidadeMBAtual;

    private String valorCreditoAtual;

    private Runnable timeoutRunnable;

    private PowerManager.WakeLock wakeLock;

    private long lastEventMs = 0L;

    private int numeroTentativa = 0;

    private int saldoInicialLido = -1;

    private boolean apenasConsulta = false;

    private volatile boolean ultimoPassoEnviado = false;

    // STOCK runs inside the same registered com.lacoste accessibility service as MB/credit.
    private volatile boolean stockMode = false;
    private long stockStageStartedAt = 0L;
    private int stockTotal = 0, stockCurrent = 0, stockStage = 0, stockSim = 1;
    private String stockTarget = "", stockLastScreen = "";
    private long stockLastActionAt = 0L;
    private Runnable stockAttemptTimeout;
    private final List<String> stockResults = new ArrayList<>();
    private StockCallback stockCallback;
    private volatile boolean stockActionPending = false;
    private static volatile String lastStockState = "IDLE";
    private static volatile String lastStockSummary = "";
    private static volatile long lastStockFinishedAt = 0L;

    public interface StockCallback {
        void onComplete(boolean success, String summary);
        void onError(String reason);
    }


    public interface TransferenciaCallback {

        void onErro(String erro);

        void onLimiteDiarioAtingido();

        void onSaldoInsuficiente(int saldo);

        void onSaldoLido(int saldo);

        void onSucesso(int saldoRestante);
    }


    public interface CreditoCallback {

        void onErro(String erro);

        void onSaldoLido(double saldo);

        void onSucesso();
    }


    private enum Estado {

        IDLE,

        MENU_PRINCIPAL,

        SUBMENU,

        SALDO,

        NUMERO,

        RESULTADO,

        CREDITO_MENU,

        CREDITO_SUBMENU,

        CREDITO_VALOR_NUMERO,

        CREDITO_RESULTADO,

        CREDITO_CONSULTA_SALDO
    }


    private enum TipoOperacao {

        MEGAS,

        CREDITO,
        STOCK
    }


    // =========================================================
    // SERVIÇO
    // =========================================================

    @Override
    protected void onServiceConnected() {

        super.onServiceConnected();

        instancia = this;

        AccessibilityServiceInfo info = getServiceInfo();

        if (info == null) {
            info = new AccessibilityServiceInfo();
        }

        info.eventTypes =
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                        | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;

        info.feedbackType =
                AccessibilityServiceInfo.FEEDBACK_GENERIC;

        info.flags =
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                        | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
                        | AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;

        info.notificationTimeout = 50L;

        setServiceInfo(info);

        Log.i(TAG, "Serviço de acessibilidade pronto.");
    }


    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {

        if (estado == Estado.IDLE) {
            return;
        }

        long agora = System.currentTimeMillis();

        if (agora - lastEventMs < DEBOUNCE_MS) {
            return;
        }

        lastEventMs = agora;

        // Reagir rápido à mudança de ecrã USSD (stock/MB/saldo)
        long delayEv = (stockMode || estado == Estado.SUBMENU || estado == Estado.EXECUTANDO) ? 60L : 120L;
        handler.postDelayed(
                new Runnable() {
                    @Override
                    public void run() {
                        processarEcraAtual();
                    }
                },
                delayEv
        );
    }


    @Override
    public void onInterrupt() {

        Log.w(TAG, "Serviço de acessibilidade interrompido.");
    }


    @Override
    public boolean onUnbind(Intent intent) {

        Log.w(
                TAG,
                "Serviço de acessibilidade a ser desativado."
        );

        if (estado != Estado.IDLE) {

            TransferenciaCallback cbMegas =
                    callbackAtual;

            CreditoCallback cbCredito =
                    creditoCallbackAtual;

            estado = Estado.IDLE;

            callbackAtual = null;
            creditoCallbackAtual = null;

            cancelarTimeout();

            voltarAoBackground();

            if (cbMegas != null) {

                cbMegas.onErro(
                        "Serviço de acessibilidade foi desativado durante a operação."
                );
            }

            if (cbCredito != null) {

                cbCredito.onErro(
                        "Serviço de acessibilidade foi desativado durante a operação."
                );
            }
        }

        return super.onUnbind(intent);
    }


    @Override
    public void onDestroy() {

        cancelarTimeout();

        voltarAoBackground();

        instancia = null;

        super.onDestroy();

        Log.w(
                TAG,
                "Serviço de acessibilidade destruído pelo sistema."
        );
    }


    // =========================================================
    // ESTADO
    // =========================================================

    public static boolean estaAtivo() {
        return instancia != null;
    }

    public static boolean stockEmExecucao() {
        UssdAccessibilityService s = instancia;
        return s != null && s.stockMode;
    }

    public static java.util.Map<String, Object> stockStatus() {
        java.util.Map<String, Object> out = new java.util.HashMap<>();
        UssdAccessibilityService s = instancia;
        out.put("available", s != null);
        out.put("active", s != null && s.stockMode);
        out.put("state", s != null && s.stockMode ? "RUNNING" : lastStockState);
        out.put("current", s != null ? s.stockCurrent : 0);
        out.put("total", s != null ? s.stockTotal : 0);
        out.put("stage", s != null ? s.stockStage : 0);
        out.put("target", s != null ? s.stockTarget : "");
        out.put("summary", lastStockSummary);
        out.put("finishedAt", lastStockFinishedAt);
        return out;
    }


    // =========================================================
    // INICIAR MEGAS
    // =========================================================

    /** Starts operator stock flow *109# -> 2 -> 3 -> 3 -> 2 using the registered service. */
    public static void iniciarStock(Context ctx, int repetitions, String targetValue, int sim, StockCallback callback) {
        UssdAccessibilityService service = instancia;
        if (service == null) { if (callback != null) callback.onError("Serviço de acessibilidade com.lacoste.auto não está ativo."); return; }
        service.handler.post(() -> service.iniciarStockLocal(ctx, repetitions, targetValue, sim, callback));
    }

    private void iniciarStockLocal(Context ctx, int repetitions, String targetValue, int sim, StockCallback callback) {
        if (estado != Estado.IDLE) { if (callback != null) callback.onError("Já existe uma operação USSD em execução."); return; }
        if (repetitions < 1 || repetitions > 100) { if (callback != null) callback.onError("Repetições de stock devem estar entre 1 e 100."); return; }
        String target = targetValue == null ? "" : targetValue.trim();
        if (!target.matches("[0-9]{1,8}")) { if (callback != null) callback.onError("Valor de stock inválido."); return; }
        if (sim != 1 && sim != 2) sim = 1;
        if (checkSelfPermission(android.Manifest.permission.CALL_PHONE) != android.content.pm.PackageManager.PERMISSION_GRANTED) { if (callback != null) callback.onError("Sem permissão CALL_PHONE."); return; }
        stockMode = true; stockTotal = repetitions; stockCurrent = 1; stockStage = 0; stockSim = sim;
        stockStageStartedAt = System.currentTimeMillis();
        stockTarget = target; stockLastScreen = ""; stockLastActionAt = 0L; stockResults.clear(); stockCallback = callback;
        stockActionPending = false;
        lastStockState = "RUNNING"; lastStockSummary = ""; lastStockFinishedAt = 0L;
        tipoOperacaoAtual = TipoOperacao.STOCK; estado = Estado.SUBMENU; numeroTentativa++; inicioOperacaoMs = System.currentTimeMillis();
        promoverParaForeground("A executar STOCK " + stockCurrent + "/" + stockTotal + "...");
        AppLog.add(this, TAG, "STOCK iniciar *109# repeticoes=" + repetitions + " SIM=" + sim + " target=" + target);
        discarStock();
        agendarTimeoutStock();
        agendarPollingContinuo();
    }

    private void discarStock() {
        try {
            String encoded = "*109" + Uri.encode("#");
            Intent intent = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + encoded));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            int slot = Math.max(0, stockSim - 1);
            intent.putExtra("com.android.phone.extra.slot", slot);
            intent.putExtra("slot", slot);
            android.telecom.TelecomManager tm = (android.telecom.TelecomManager) getSystemService(TELECOM_SERVICE);
            if (tm != null) {
                try { List<android.telecom.PhoneAccountHandle> accounts = tm.getCallCapablePhoneAccounts();
                    if (accounts != null && !accounts.isEmpty()) intent.putExtra(android.telecom.TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, accounts.get(Math.min(slot, accounts.size() - 1)));
                } catch (Throwable ignored) {}
            }
            startActivity(intent);
        } catch (Exception e) { finalizarStock(false, "Falha ao iniciar *109#: " + e.getMessage()); }
    }

    private void agendarTimeoutStock() {
        if (stockAttemptTimeout != null) handler.removeCallbacks(stockAttemptTimeout);
        stockAttemptTimeout = () -> { if (stockMode) finalizarStockRepeticao(false, "Timeout: a tela/opção USSD esperada não chegou."); };
        handler.postDelayed(stockAttemptTimeout, 90000L);
    }

    private void processarEcraStock(AccessibilityNodeInfo root, String texto, String norm) {
        if (!stockMode || root == null || stockActionPending) return;
        String lower = norm == null ? "" : norm.toLowerCase(java.util.Locale.ROOT);
        boolean fail = lower.contains("falha") || lower.contains("erro") || lower.contains("insuficiente")
            || lower.contains("invalido") || lower.contains("inválido") || lower.contains("não permitido")
            || lower.contains("nao permitido") || lower.contains("sem sucesso") || lower.contains("limite diario")
            || lower.contains("não foi possível") || lower.contains("nao foi possivel") || lower.contains("não tens saldo")
            || lower.contains("nao tens saldo");
        boolean success = lower.contains("sucesso") || lower.contains("pedido efectuado") || lower.contains("pedido efetuado")
            || lower.contains("activado com sucesso") || lower.contains("ativado com sucesso");
        if (fail || success) {
            clicarOK(root);
            finalizarStockRepeticao(success && !fail, texto);
            return;
        }
        long now = System.currentTimeMillis();
        // Timeout por etapa: não fica pendurado nem cola no sítio errado
        if (stockStageStartedAt > 0 && now - stockStageStartedAt > 25000L) {
            AppLog.add(this, TAG, "[STOCK] TIMEOUT etapa " + (stockStage + 1) + " após " + (now - stockStageStartedAt) + "ms — campo/opção não apareceu");
            finalizarStockRepeticao(false, "Timeout etapa " + (stockStage + 1) + ": a operadora não mostrou o campo/opção a tempo.");
            return;
        }
        if (texto.equals(stockLastScreen) && now - stockLastActionAt < 400L) return;

        if (stockStage < 4) {
            String choice = new String[]{"2", "3", "3", "2"}[stockStage];
            int action = responderStock(root, choice, stockStage + 1, texto);
            // 1 = clique menu; 2 = SET_TEXT + confirmar (stage avançado no callback)
            if (action == 1) {
                stockLastScreen = texto; stockLastActionAt = now; stockStage++;
                long ms1 = System.currentTimeMillis() - stockStageStartedAt;
                AppLog.add(this, TAG, "[STOCK] etapa " + stockStage + " opção " + choice + " clicada em " + ms1 + "ms");
                stockStageStartedAt = System.currentTimeMillis();
            } else if (action == 2) {
                stockLastScreen = texto; stockLastActionAt = now;
                AppLog.add(this, TAG, "STOCK " + stockCurrent + "/" + stockTotal + " opção " + choice + " preenchida (SET_TEXT); a confirmar…");
            } else if (action == 0 && now - stockLastActionAt > 1200L) {
                stockLastActionAt = now;
                AppLog.add(this, TAG, "STOCK aguarda campo/botão USSD; etapa=" + (stockStage + 1) + "/5; janela=" + String.valueOf(root.getPackageName()));
            }
            return;
        }

        // Depois da sequência 2→3→3→2, a operadora pede o valor configurado no comando .stock.
        if (stockStage == 4) {
            int action = responderStock(root, stockTarget, 5, texto);
            if (action == 1) {
                stockLastScreen = texto; stockLastActionAt = now; stockStage = 5;
                AppLog.add(this, TAG, "STOCK " + stockCurrent + "/" + stockTotal + " valor " + stockTarget + " enviado após 2→3→3→2");
            } else if (action == 0) {
                int option = clicarOpcaoContendo(root, stockTarget) ? 1 : 0;
                if (option == 1) {
                    stockLastScreen = texto; stockLastActionAt = now; stockStage = 5;
                    AppLog.add(this, TAG, "STOCK opção correspondente ao valor " + stockTarget + " selecionada");
                } else if (now - stockLastActionAt > 2500L) {
                    stockLastActionAt = now;
                    AppLog.add(this, TAG, "STOCK aguarda campo/opção do valor " + stockTarget + " após sequência 2→3→3→2");
                }
            }
            return;
        }

        if (stockStage >= 5 && (lower.contains("confirmar") || lower.contains("confirma") || lower.contains("continuar"))) {
            if (clicarPorTexto(root, "OK") || clicarPorTexto(root, "Enviar") || clicarPorTexto(root, "Confirmar")) {
                stockLastScreen = texto; stockLastActionAt = now; stockStage = 6;
                AppLog.add(this, TAG, "STOCK confirmação final enviada; a aguardar resultado da operadora");
            }
        }
    }

    /** Returns 0 when no action was possible, 1 when a menu option was clicked,
     *  and 2 when text was set and the send button is being clicked asynchronously. */
    private int responderStock(AccessibilityNodeInfo root, String value, int nextStage, String screen) {
        AccessibilityNodeInfo field = encontrarCampoUssd(root);
        if (field != null) {
            try {
                Bundle args = new Bundle();
                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
                boolean ok = field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
                if (!ok) {
                    // Fallback: focus + paste via ACTION_SET_TEXT retry
                    field.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
                    ok = field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
                }
                if (ok) {
                    stockActionPending = true;
                    final int expectedStage = stockStage;
                    // Confirmar o mais rápido possível (operadora reage ao botão)
                    handler.postDelayed(() -> {
                        boolean clicked = clicarEnviarStockAtual();
                        if (!clicked) clicked = clicarEnviarStockAtual(); // 2ª tentativa imediata
                        if (clicked && stockMode && stockStage == expectedStage) {
                            stockStage = nextStage;
                            stockLastScreen = screen;
                            stockLastActionAt = System.currentTimeMillis();
                            long msCampo = System.currentTimeMillis() - stockStageStartedAt;
                            AppLog.add(this, TAG, "[STOCK] etapa " + stockStage + " campo detectado e colado valor=" + value + " em " + msCampo + "ms, confirmado");
                            stockStageStartedAt = System.currentTimeMillis();
                        } else {
                            stockLastActionAt = System.currentTimeMillis();
                            AppLog.add(this, TAG, "STOCK texto " + value + " preenchido; botão Enviar/OK pendente");
                        }
                        stockActionPending = false;
                    }, 80L);
                    return 2;
                }
            } finally { field.recycle(); }
        }
        // Fallback: clicar opção de menu com o dígito/valor
        if (clicarOpcaoMenu(root, value)) return 1;
        if (clicarOpcaoContendo(root, value)) return 1;
        return 0;
    }

    /** Procura o campo de input USSD em vários fabricantes. */
    private AccessibilityNodeInfo encontrarCampoUssd(AccessibilityNodeInfo root) {
        if (root == null) return null;
        AccessibilityNodeInfo field = encontrarPorId(root, "android:id/edit");
        if (field != null) return field;
        field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (field != null) return field;
        // Varredura: EditText class
        return encontrarEditText(root);
    }

    private AccessibilityNodeInfo encontrarEditText(AccessibilityNodeInfo node) {
        if (node == null) return null;
        CharSequence cn = node.getClassName();
        if (cn != null && cn.toString().toLowerCase(java.util.Locale.ROOT).contains("edittext") && node.isEditable()) {
            return AccessibilityNodeInfo.obtain(node);
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child == null) continue;
            AccessibilityNodeInfo found = encontrarEditText(child);
            if (found != null) { child.recycle(); return found; }
            child.recycle();
        }
        return null;
    }

    private boolean clicarEnviarStockAtual() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try {
            if (clicarPorTexto(root, "Enviar") || clicarPorTexto(root, "Send")
                    || clicarPorTexto(root, "OK") || clicarPorTexto(root, "Ok")) return true;
            if (clicarPorId(root, "android:id/button2")) return true;
            return clicarPorId(root, "android:id/button1");
        } finally { root.recycle(); }
    }

    private boolean clicarOpcaoContendo(AccessibilityNodeInfo node, String wanted) {
        if (node == null || wanted == null || wanted.trim().isEmpty()) return false;
        String w = wanted.trim().toLowerCase(java.util.Locale.ROOT);
        CharSequence t = node.getText(); CharSequence d = node.getContentDescription();
        String text = t == null ? "" : t.toString().toLowerCase(java.util.Locale.ROOT);
        String desc = d == null ? "" : d.toString().toLowerCase(java.util.Locale.ROOT);
        java.util.regex.Pattern exactValue = java.util.regex.Pattern.compile("(^|\\D)" + java.util.regex.Pattern.quote(w) + "($|\\D)");
        boolean valueMatch = exactValue.matcher(text).find() || exactValue.matcher(desc).find();
        if (valueMatch) {
            if (node.isClickable() && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
            AccessibilityNodeInfo parent = node.getParent();
            if (parent != null) { try { if (parent.isClickable() && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true; } finally { parent.recycle(); } }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) { boolean ok = clicarOpcaoContendo(child, wanted); child.recycle(); if (ok) return true; }
        }
        return false;
    }

    private boolean clicarOpcaoMenu(AccessibilityNodeInfo node, String choice) {
        if (node == null) return false;
        CharSequence t = node.getText(); CharSequence d = node.getContentDescription();
        String text = t == null ? "" : t.toString().trim(); String desc = d == null ? "" : d.toString().trim();
        String pattern = "^" + Pattern.quote(choice) + "(?:\\s|[.)\\-:]).*";
        boolean match = text.equals(choice) || desc.equals(choice) || text.matches(pattern) || desc.matches(pattern);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) { boolean ok = clicarOpcaoMenu(child, choice); child.recycle(); if (ok) return true; }
        }
        if (match && node.isClickable()) return node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        if (match) { AccessibilityNodeInfo parent = node.getParent(); if (parent != null) { try { if (parent.isClickable()) return parent.performAction(AccessibilityNodeInfo.ACTION_CLICK); } finally { parent.recycle(); } } }
        return false;
    }

    private void finalizarStockRepeticao(boolean success, String reason) {
        if (!stockMode) return;
        if (stockAttemptTimeout != null) handler.removeCallbacks(stockAttemptTimeout);
        stockResults.add("Repetição " + stockCurrent + "/" + stockTotal + ": " + (success ? "OK" : "FALHOU — " + (reason == null ? "sem confirmação" : reason)));
        if (stockCurrent >= stockTotal) {
            String summary = android.text.TextUtils.join("\n", stockResults);
            boolean allOk = stockResults.size() == stockTotal && stockResults.stream().allMatch(x -> x.contains(": OK"));
            finalizarStock(allOk, summary); return;
        }
        stockCurrent++; stockStage = 0; stockLastScreen = ""; stockLastActionAt = 0L;
        handler.postDelayed(() -> { if (stockMode) { discarStock(); agendarTimeoutStock(); } }, 300L);
    }

    private void finalizarStock(boolean success, String summary) {
        if (!stockMode) return;
        stockMode = false; stockActionPending = false; if (stockAttemptTimeout != null) handler.removeCallbacks(stockAttemptTimeout);
        cancelarTimeout(); voltarAoBackground(); estado = Estado.IDLE; tipoOperacaoAtual = TipoOperacao.MEGAS;
        lastStockState = success ? "COMPLETED" : "FAILED"; lastStockSummary = summary == null ? "" : summary; lastStockFinishedAt = System.currentTimeMillis();
        StockCallback cb = stockCallback; stockCallback = null;
        AppLog.add(this, TAG, "STOCK terminado sucesso=" + success + " | " + summary);
        if (cb != null) cb.onComplete(success, summary == null ? "" : summary);
    }

    public static void iniciarProcessamento(
            int quantidadeMB,
            String numero,
            TransferenciaCallback callback) {

        UssdAccessibilityService service = instancia;

        if (service == null) {

            if (callback != null) {

                callback.onErro(
                        "Serviço de acessibilidade não está ativo. "
                                + "Ativa em Definições → Acessibilidade."
                );
            }

            return;
        }

        service.iniciarMegas(
                quantidadeMB,
                numero,
                callback,
                false
        );
    }


    public static void iniciarTransferenciaComSaldoReal(
            String numero,
            TransferenciaCallback callback) {

        UssdAccessibilityService service = instancia;

        if (service == null) {

            if (callback != null) {

                callback.onErro(
                        "Serviço de acessibilidade não está ativo. "
                                + "Ativa em Definições → Acessibilidade."
                );
            }

            return;
        }

        service.iniciarMegas(
                -1,
                numero,
                callback,
                false
        );
    }


    public static void iniciarConsultaSaldo(
            TransferenciaCallback callback) {

        UssdAccessibilityService service = instancia;

        if (service == null) {

            if (callback != null) {

                callback.onErro(
                        "Serviço de acessibilidade não está ativo. "
                                + "Ativa em Definições → Acessibilidade."
                );
            }

            return;
        }

        service.iniciarMegas(
                0,
                "",
                callback,
                true
        );
    }


    // =========================================================
    // INICIAR CRÉDITO
    // =========================================================

    public static void iniciarTransferenciaCredito(
            String valorMT,
            String numero,
            CreditoCallback callback) {

        UssdAccessibilityService service = instancia;

        if (service == null) {

            if (callback != null) {

                callback.onErro(
                        "Serviço de acessibilidade não está ativo. "
                                + "Ativa em Definições → Acessibilidade."
                );
            }

            return;
        }

        service.iniciarCredito(
                valorMT,
                numero,
                callback,
                false
        );
    }


    public static void iniciarConsultaSaldoCredito(
            CreditoCallback callback) {

        UssdAccessibilityService service = instancia;

        if (service == null) {

            if (callback != null) {

                callback.onErro(
                        "Serviço de acessibilidade não está ativo. "
                                + "Ativa em Definições → Acessibilidade."
                );
            }

            return;
        }

        service.iniciarCredito(
                null,
                null,
                callback,
                true
        );
    }


    // =========================================================
    // FOREGROUND
    // =========================================================

    private void promoverParaForeground(
            String mensagem) {

        try {

            PowerManager pm =
                    (PowerManager) getSystemService(POWER_SERVICE);

            if (pm != null) {

                if (wakeLock != null &&
                        wakeLock.isHeld()) {

                    wakeLock.release();
                }

                wakeLock =
                        pm.newWakeLock(
                                PowerManager.PARTIAL_WAKE_LOCK,
                                "Autosistema:UssdWakeLock"
                        );

                wakeLock.acquire(STALE_THRESHOLD_MS);
            }


            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

                NotificationChannel canal =
                        new NotificationChannel(
                                CANAL_ID,
                                "Monitor Autosistema",
                                NotificationManager.IMPORTANCE_LOW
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


            Notification notif =
                    new NotificationCompat.Builder(
                            this,
                            CANAL_ID
                    )
                            .setContentTitle(
                                    "Autosistema Transfer"
                            )
                            .setContentText(mensagem)
                            .setSmallIcon(
                                    android.R.drawable.stat_sys_download_done
                            )
                            .setOngoing(true)
                            .setPriority(
                                    NotificationCompat.PRIORITY_LOW
                            )
                            .build();

            startForeground(
                    NOTIF_ID_USSD,
                    notif
            );

        } catch (Exception e) {

            Log.w(
                    TAG,
                    "promoverParaForeground falhou: "
                            + e.getMessage()
            );
        }
    }


    private void voltarAoBackground() {

        try {

            if (wakeLock != null &&
                    wakeLock.isHeld()) {

                wakeLock.release();
            }

            wakeLock = null;

            if (Build.VERSION.SDK_INT >= 24) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }

        } catch (Exception e) {

            Log.w(
                    TAG,
                    "voltarAoBackground falhou: "
                            + e.getMessage()
            );
        }
    }


    // =========================================================
    // INICIAR OPERAÇÃO MEGAS
    // =========================================================

    private void iniciarMegas(
            int quantidadeMB,
            String numero,
            TransferenciaCallback callback,
            boolean somenteConsulta) {

        cancelarOperacaoEmCurso();

        tipoOperacaoAtual = TipoOperacao.MEGAS;

        quantidadeMBAtual = quantidadeMB;

        numeroAtual = numero;

        callbackAtual = callback;

        saldoInicialLido = -1;

        apenasConsulta = somenteConsulta;

        ultimoPassoEnviado = false;

        estado = Estado.MENU_PRINCIPAL;

        inicioOperacaoMs =
                System.currentTimeMillis();

        numeroTentativa++;

        AppLog.add(
                this,
                TAG,
                "INICIAR[MEGAS] tentativa="
                        + numeroTentativa
                        + " consulta="
                        + somenteConsulta
                        + " mb="
                        + quantidadeMB
                        + " numero="
                        + numero
        );

        promoverParaForeground(
                somenteConsulta
                        ? "A consultar saldo..."
                        : "A transferir "
                        + quantidadeMB
                        + "MB..."
        );

        timeoutRunnable =
                new Runnable() {

                    @Override
                    public void run() {

                        finalizarComErro(
                                "Timeout — a rede/USSD pode estar instável. Tenta novamente."
                        );
                    }
                };

        handler.postDelayed(
                timeoutRunnable,
                TIMEOUT_TOTAL_MS
        );

        agendarPollingContinuo();
    }


    // =========================================================
    // INICIAR CRÉDITO
    // =========================================================

    private void iniciarCredito(
            String valorMT,
            String numero,
            CreditoCallback callback,
            boolean somenteConsultaSaldo) {

        cancelarOperacaoEmCurso();

        tipoOperacaoAtual = TipoOperacao.CREDITO;

        valorCreditoAtual = valorMT;

        numeroAtual = numero;

        creditoCallbackAtual = callback;

        ultimoPassoEnviado = false;

        estado =
                somenteConsultaSaldo
                        ? Estado.CREDITO_CONSULTA_SALDO
                        : Estado.CREDITO_MENU;

        inicioOperacaoMs =
                System.currentTimeMillis();

        numeroTentativa++;

        AppLog.add(
                this,
                TAG,
                "INICIAR[CREDITO] tentativa="
                        + numeroTentativa
                        + " consultaSaldo="
                        + somenteConsultaSaldo
                        + " valor="
                        + valorMT
                        + " numero="
                        + numero
        );

        promoverParaForeground(
                somenteConsultaSaldo
                        ? "A consultar saldo crédito..."
                        : "A transferir crédito "
                        + valorMT
                        + "MT..."
        );

        timeoutRunnable =
                new Runnable() {

                    @Override
                    public void run() {

                        finalizarComErro(
                                "Timeout — a rede/USSD pode estar instável. Tenta novamente."
                        );
                    }
                };

        handler.postDelayed(
                timeoutRunnable,
                TIMEOUT_TOTAL_MS
        );

        agendarPollingContinuo();
    }


    // =========================================================
    // POLLING
    // =========================================================

    private void agendarPollingContinuo() {

        handler.postDelayed(
                new Runnable() {

                    @Override
                    public void run() {

                        if (estado != Estado.IDLE) {

                            Log.d(
                                    TAG,
                                    "Polling continuo -- relendo ecra. estado="
                                            + estado
                            );

                            processarEcraAtual();

                            agendarPollingContinuo();
                        }
                    }
                },
                350L
        );
    }


    // =========================================================
    // CANCELAR OPERAÇÃO
    // =========================================================

    private void cancelarOperacaoEmCurso() {

        if (stockMode) {
            finalizarStock(false, "Operação STOCK interrompida por uma nova operação USSD.");
            return;
        }

        if (estado == Estado.IDLE) {
            return;
        }

        Log.w(
                TAG,
                "Nova operação pedida -- cancelando a anterior. estado="
                        + estado
        );

        cancelarTimeout();

        TransferenciaCallback cbMegasAntigo =
                callbackAtual;

        CreditoCallback cbCreditoAntigo =
                creditoCallbackAtual;

        estado = Estado.IDLE;

        callbackAtual = null;

        creditoCallbackAtual = null;

        if (cbMegasAntigo != null) {

            cbMegasAntigo.onErro(
                    "Operação cancelada -- uma nova foi iniciada."
            );
        }

        if (cbCreditoAntigo != null) {

            cbCreditoAntigo.onErro(
                    "Operação cancelada -- uma nova foi iniciada."
            );
        }
    }


    // =========================================================
    // PROCESSAMENTO DO ECRÃ
    // =========================================================

    private void processarEcraAtual() {

        if (estado == Estado.IDLE) {
            return;
        }

        AccessibilityNodeInfo root =
                getRootInActiveWindow();

        if (root == null) {
            return;
        }

        try {

            String textoOriginal =
                    coletarTexto(root);

            if (textoOriginal == null ||
                    textoOriginal.trim().isEmpty()) {

                return;
            }

            String norm =
                    normalizar(textoOriginal);


            if (getPackageName() != null &&
                    getPackageName().equals(
                            root.getPackageName()
                    ) &&
                    !pareceRespostaOperadora(norm)) {

                AppLog.add(
                        this,
                        TAG,
                        "tentativa="
                                + numeroTentativa
                                + " ignorado -- janela da própria app."
                );

                return;
            }


            if (stockMode) {
                processarEcraStock(root, textoOriginal, norm);
                return;
            }

            if (pareceTelaPropriaApp(norm)) {

                AppLog.add(
                        this,
                        TAG,
                        "tentativa="
                                + numeroTentativa
                                + " ignorado -- texto da própria app."
                );

                return;
            }


            AppLog.add(
                    this,
                    TAG,
                    "tentativa="
                            + numeroTentativa
                            + " tipo="
                            + tipoOperacaoAtual
                            + " estado="
                            + estado
                            + " | texto="
                            + norm.replace(
                                    "\n",
                                    " | "
                            )
            );


            if (norm.contains(
                    KW_CRED_PROMO_INTERSTICIAL
            )) {

                clicarOK(root);

                AppLog.add(
                        this,
                        TAG,
                        "Promoção descartada -- aguardando ecrã real."
                );

                return;
            }


            if (!norm.contains(KW_MMI) &&
                    !norm.contains("codigo invalido")) {

                if (tipoOperacaoAtual ==
                        TipoOperacao.CREDITO) {

                    processarEcraCredito(
                            root,
                            textoOriginal,
                            norm
                    );

                } else {

                    processarEcraMegas(
                            root,
                            textoOriginal,
                            norm
                    );
                }

                return;
            }


            clicarOK(root);

            Log.w(
                    TAG,
                    "Código MMI inválido."
            );

            finalizarComErro(
                    "MMI_INVALIDO"
            );

        } finally {

            root.recycle();
        }
    }


    // =========================================================
    // IDENTIFICAÇÃO DA OPERADORA
    // =========================================================

    private boolean pareceRespostaOperadora(
            String norm) {

        return norm.contains(KW_MMI)
                || norm.contains("codigo invalido")
                || norm.contains(KW_SUCESSO)
                || norm.contains(KW_LIMITE)
                || norm.contains(KW_INSUF)
                || norm.contains(KW_PROPRIO_NUMERO)
                || norm.contains(KW_PROPRIO_NUMERO_ALT)
                || norm.contains(KW_INTERNET)
                || norm.contains(KW_TRANSFERIR)
                || norm.contains(KW_SALDO_DLG)
                || norm.contains(KW_QUANTOS)
                || norm.contains(KW_RECIPIENTE)
                || norm.contains(KW_CRED_MENU_PRINCIPAL)
                || norm.contains(KW_CRED_TRANSFERIR)
                || norm.contains(KW_CRED_INTRODUZ_VALOR)
                || norm.contains(KW_CRED_SUCESSO)
                || norm.contains(KW_CRED_SALDO_LABEL)
                || norm.contains(KW_CRED_PROMO_INTERSTICIAL);
    }


    private boolean pareceTelaPropriaApp(
            String norm) {

        return norm.contains(
                "autosistema transfer"
        )
                || norm.contains(
                "automacao de transferencia"
        )
                || norm.contains(
                "saldo e transferencias"
        )
                || norm.contains(
                "toca pra consultar"
        )
                || norm.contains(
                "restantes hoje"
        )
                || norm.contains(
                "resetar / n"
        )
                || norm.contains(
                "link do painel"
        )
                || norm.contains(
                "token do painel"
        )
                || norm.contains(
                "log detalhado"
        );
    }


    // =========================================================
    // MEGAS
    // =========================================================

    private void processarEcraMegas(
            AccessibilityNodeInfo root,
            String textoOriginal,
            String norm) {

        if (norm.contains(KW_SUCESSO)) {

            if (!numeroConfereNaMensagem(
                    textoOriginal
            )) {

                Log.w(
                        TAG,
                        "Sucesso encontrado mas número não confere."
                );

                return;
            }

            int saldoRestante;

            if (saldoInicialLido >= 0) {

                saldoRestante =
                        saldoInicialLido
                                - quantidadeMBAtual;

            } else {

                saldoRestante =
                        parseSaldoMegas(
                                textoOriginal
                        );
            }

            clicarOK(root);

            finalizarComSucesso(
                    saldoRestante
            );

            return;
        }


        if (norm.contains(KW_LIMITE)) {

            clicarOK(root);

            finalizarComLimiteDiario();

            return;
        }


        if (norm.contains(KW_INSUF)) {

            clicarOK(root);

            finalizarComSaldoInsuficiente(-1);

            return;
        }


        if (norm.contains(KW_PROPRIO_NUMERO) ||
                norm.contains(KW_PROPRIO_NUMERO_ALT)) {

            clicarOK(root);

            finalizarComErro(
                    "PROPRIO_NUMERO"
            );

            return;
        }


        switch (estado) {

            case MENU_PRINCIPAL:

                // Opção Internet no *162# = 7 (não 8)
                if (norm.contains(KW_INTERNET) &&
                        responder(root, "7")) {

                    estado = Estado.SUBMENU;
                }

                break;


            case SUBMENU:

                if (norm.contains(KW_TRANSFERIR) &&
                        responder(root, "2")) {

                    estado = Estado.SALDO;
                }

                break;


            case SALDO:

                if (norm.contains(KW_SALDO_DLG) ||
                        norm.contains(KW_QUANTOS)) {

                    int saldo =
                            parseSaldoMegas(
                                    textoOriginal
                            );

                    if (saldo >= 0) {

                        saldoInicialLido =
                                saldo;

                        if (callbackAtual != null) {

                            callbackAtual.onSaldoLido(
                                    saldo
                            );
                        }
                    }


                    if (apenasConsulta) {

                        clicarCancelar(root);

                        finalizarComSucesso(
                                saldo
                        );

                        break;
                    }


                    if (quantidadeMBAtual == -1) {

                        if (saldo < 0) {

                            clicarCancelar(root);

                            finalizarComErro(
                                    "Nao foi possível ler o saldo do ecra."
                            );

                            break;
                        }


                        if (saldo < 100) {

                            clicarCancelar(root);

                            finalizarComSaldoInsuficiente(
                                    saldo
                            );

                            break;
                        }


                        quantidadeMBAtual =
                                Math.min(
                                        saldo,
                                        UssdTransferManager.MAX_MB_TRANSFERENCIA
                                );

                        AppLog.add(
                                this,
                                TAG,
                                "Modo saldo real: saldo="
                                        + saldo
                                        + "MB, transferindo="
                                        + quantidadeMBAtual
                        );
                    }


                    if (saldo >= 0 &&
                            saldo < quantidadeMBAtual) {

                        clicarCancelar(root);

                        finalizarComSaldoInsuficiente(
                                saldo
                        );

                    } else if (
                            responder(
                                    root,
                                    String.valueOf(
                                            quantidadeMBAtual
                                    )
                            )
                    ) {

                        estado = Estado.NUMERO;
                    }
                }

                break;


            case NUMERO:

                if (norm.contains(KW_RECIPIENTE) &&
                        responder(
                                root,
                                numeroAtual
                        )) {

                    estado = Estado.RESULTADO;

                    ultimoPassoEnviado = true;
                }

                break;


            default:
                break;
        }
    }


    // =========================================================
    // CRÉDITO
    // =========================================================

    private void processarEcraCredito(
            AccessibilityNodeInfo root,
            String textoOriginal,
            String norm) {

        if (norm.contains(KW_CRED_SUCESSO)) {

            if (!numeroConfereNaMensagem(
                    textoOriginal
            )) {

                Log.w(
                        TAG,
                        "[CREDITO] Número não confere."
                );

                return;
            }

            clicarOK(root);

            finalizarComSucessoCredito();

            return;
        }


        if (norm.contains(KW_PROPRIO_NUMERO) ||
                norm.contains(KW_PROPRIO_NUMERO_ALT)) {

            clicarOK(root);

            finalizarComErro(
                    "PROPRIO_NUMERO"
            );

            return;
        }


        switch (estado) {

            case CREDITO_MENU:

                if (norm.contains(
                        KW_CRED_MENU_PRINCIPAL
                ) &&
                        responder(root, "11")) {

                    estado =
                            Estado.CREDITO_SUBMENU;
                }

                break;


            case CREDITO_SUBMENU:

                if (norm.contains(
                        KW_CRED_TRANSFERIR
                ) &&
                        responder(root, "4")) {

                    estado =
                            Estado.CREDITO_VALOR_NUMERO;
                }

                break;


            case CREDITO_VALOR_NUMERO:

                if (norm.contains(
                        KW_CRED_INTRODUZ_VALOR
                )) {

                    String resposta =
                            valorCreditoAtual
                                    + " "
                                    + numeroAtual;

                    if (responder(
                            root,
                            resposta
                    )) {

                        estado =
                                Estado.CREDITO_RESULTADO;

                        ultimoPassoEnviado = true;
                    }
                }

                break;


            case CREDITO_CONSULTA_SALDO:

                if (norm.contains(
                        KW_CRED_SALDO_LABEL
                )) {

                    double saldo =
                            parseSaldoCredito(
                                    textoOriginal
                            );

                    if (creditoCallbackAtual != null &&
                            saldo >= 0) {

                        creditoCallbackAtual
                                .onSaldoLido(saldo);
                    }

                    clicarCancelar(root);

                    finalizarComSucessoCredito();
                }

                break;


            default:
                break;
        }
    }


    // =========================================================
    // RESPONDER USSD
    // =========================================================

    private boolean responder(
            AccessibilityNodeInfo root,
            String texto) {

        return tentarResponder(
                texto,
                0
        );
    }


    private boolean tentarResponder(
            final String texto,
            final int tentativa) {

        AccessibilityNodeInfo root =
                getRootInActiveWindow();

        if (root == null) {

            if (tentativa >= 3) {
                return false;
            }

            handler.postDelayed(
                    new Runnable() {

                        @Override
                        public void run() {

                            tentarResponder(
                                    texto,
                                    tentativa + 1
                            );
                        }
                    },
                    300L
            );

            return true;
        }


        try {

            AccessibilityNodeInfo campo =
                    encontrarPorId(
                            root,
                            "android:id/edit"
                    );

            if (campo == null) {

                campo =
                        root.findFocus(
                                AccessibilityNodeInfo.FOCUS_INPUT
                        );
            }


            if (campo != null) {

                Bundle args =
                        new Bundle();

                args.putCharSequence(
                        AccessibilityNodeInfoCompat
                                .ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        texto
                );

                boolean preenchido =
                        campo.performAction(
                                AccessibilityNodeInfo.ACTION_SET_TEXT,
                                args
                        );

                if (!preenchido) {

                    Log.w(
                            TAG,
                            "Não foi possível preencher o campo USSD."
                    );
                }


                handler.postDelayed(
                        new Runnable() {

                            @Override
                            public void run() {

                                clicarEnviarAtual();
                            }
                        },
                        120L
                );

                return true;
            }


            if (tentativa >= 3) {

                Log.w(
                        TAG,
                        "Campo de texto não encontrado."
                );

                return false;
            }


            handler.postDelayed(
                    new Runnable() {

                        @Override
                        public void run() {

                            tentarResponder(
                                    texto,
                                    tentativa + 1
                            );
                        }
                    },
                    300L
            );

            return true;

        } finally {

            root.recycle();
        }
    }


    private void clicarEnviarAtual() {

        AccessibilityNodeInfo root =
                getRootInActiveWindow();

        if (root != null) {

            try {

                clicarEnviar(root);

            } finally {

                root.recycle();
            }
        }


        handler.postDelayed(
                new Runnable() {

                    @Override
                    public void run() {

                        if (estado != Estado.IDLE) {

                            processarEcraAtual();
                        }
                    }
                },
                REDE_SEGURANCA_MS
        );
    }


    // =========================================================
    // CLIQUES
    // =========================================================

    private void clicarEnviar(
            AccessibilityNodeInfo root) {

        if (clicarPorTexto(
                root,
                KW_ENVIAR
        )) {
            return;
        }

        if (clicarPorId(
                root,
                "android:id/button2"
        )) {
            return;
        }

        clicarPorId(
                root,
                "android:id/button1"
        );
    }


    private void clicarCancelar(
            AccessibilityNodeInfo root) {

        if (clicarPorTexto(
                root,
                KW_CANCELAR
        )) {
            return;
        }

        if (clicarPorId(
                root,
                "android:id/button1"
        )) {
            return;
        }

        clicarPorId(
                root,
                "android:id/button2"
        );
    }


    private void clicarOK(
            AccessibilityNodeInfo root) {

        if (clicarPorTexto(
                root,
                KW_OK
        )) {
            return;
        }

        clicarPorId(
                root,
                "android:id/button1"
        );
    }


    private boolean clicarPorTexto(
            AccessibilityNodeInfo root,
            String texto) {

        List<AccessibilityNodeInfo> nodes =
                root.findAccessibilityNodeInfosByText(
                        texto
                );

        if (nodes == null) {
            return false;
        }


        for (AccessibilityNodeInfo n : nodes) {

            if (n == null) {
                continue;
            }

            try {

                if (n.isClickable() &&
                        n.performAction(
                                AccessibilityNodeInfo.ACTION_CLICK
                        )) {

                    return true;
                }


                AccessibilityNodeInfo pai =
                        n.getParent();

                if (pai != null) {

                    try {

                        if (pai.isClickable() &&
                                pai.performAction(
                                        AccessibilityNodeInfo.ACTION_CLICK
                                )) {

                            return true;
                        }

                    } finally {

                        pai.recycle();
                    }
                }

            } finally {

                n.recycle();
            }
        }

        return false;
    }


    private boolean clicarPorId(
            AccessibilityNodeInfo root,
            String id) {

        List<AccessibilityNodeInfo> nodes =
                root.findAccessibilityNodeInfosByViewId(id);

        if (nodes == null ||
                nodes.isEmpty()) {

            return false;
        }


        for (AccessibilityNodeInfo n : nodes) {

            if (n == null) {
                continue;
            }

            try {

                if (n.isClickable() ||
                        n.isEnabled()) {

                    if (n.performAction(
                            AccessibilityNodeInfo.ACTION_CLICK
                    )) {

                        return true;
                    }
                }

            } finally {

                n.recycle();
            }
        }

        return false;
    }


    private AccessibilityNodeInfo encontrarPorId(
            AccessibilityNodeInfo root,
            String id) {

        List<AccessibilityNodeInfo> nodes =
                root.findAccessibilityNodeInfosByViewId(id);

        if (nodes == null ||
                nodes.isEmpty()) {

            return null;
        }

        return nodes.get(0);
    }


    // =========================================================
    // TEXTO
    // =========================================================

    private String coletarTexto(
            AccessibilityNodeInfo node) {

        StringBuilder sb =
                new StringBuilder();

        coletarTextoRec(
                node,
                sb
        );

        return sb.toString();
    }


    private void coletarTextoRec(
            AccessibilityNodeInfo node,
            StringBuilder sb) {

        if (node == null) {
            return;
        }


        CharSequence texto =
                node.getText();

        if (texto != null) {

            sb.append(texto)
                    .append("\n");
        }


        for (int i = 0;
             i < node.getChildCount();
             i++) {

            AccessibilityNodeInfo filho =
                    node.getChild(i);

            if (filho != null) {

                coletarTextoRec(
                        filho,
                        sb
                );

                filho.recycle();
            }
        }
    }


    private String normalizar(String s) {

        if (s == null) {
            return "";
        }

        return s
                .toLowerCase()
                .replace('ç', 'c')
                .replace('ã', 'a')
                .replace('â', 'a')
                .replace('á', 'a')
                .replace('à', 'a')
                .replace('é', 'e')
                .replace('ê', 'e')
                .replace('í', 'i')
                .replace('ó', 'o')
                .replace('ô', 'o')
                .replace('õ', 'o')
                .replace('ú', 'u')
                .replace('ü', 'u');
    }


    // =========================================================
    // NÚMERO
    // =========================================================

    private boolean numeroConfereNaMensagem(
            String texto) {

        String numero =
                numeroAtual;

        if (numero == null ||
                numero.isEmpty() ||
                texto == null) {

            return true;
        }


        Matcher m =
                Pattern.compile(
                        "(\\d{9,12})"
                ).matcher(texto);

        boolean encontrou =
                false;


        while (m.find()) {

            encontrou = true;

            String candidato =
                    m.group(1);

            if (candidato.length() == 12 &&
                    candidato.startsWith("258")) {

                candidato =
                        candidato.substring(3);
            }


            if (candidato.equals(numero)) {

                return true;
            }
        }


        return !encontrou;
    }


    // =========================================================
    // SALDO MB
    // =========================================================

    private int parseSaldoMegas(
            String texto) {

        if (texto == null) {
            return -1;
        }


        for (String linha :
                texto.split("\\n")) {

            String low =
                    linha.toLowerCase();

            if (!low.contains("mb")) {
                continue;
            }


            String numeros =
                    low.replaceAll(
                            "[^0-9 ]",
                            " "
                    ).trim();


            if (numeros.isEmpty()) {
                continue;
            }


            String[] partes =
                    numeros.split("\\s+");


            for (String parte :
                    partes) {

                try {

                    int valor =
                            Integer.parseInt(parte);

                    if (valor >= 0) {

                        return valor;
                    }

                } catch (NumberFormatException ignored) {
                }
            }
        }


        return -1;
    }


    // =========================================================
    // SALDO CRÉDITO
    // =========================================================

    private double parseSaldoCredito(
            String texto) {

        if (texto == null) {
            return -1.0d;
        }


        Matcher m =
                Pattern.compile(
                        "saldo\\s*:\\s*([0-9]+(?:[\\.,][0-9]+)?)",
                        Pattern.CASE_INSENSITIVE
                ).matcher(texto);


        if (m.find()) {

            try {

                return Double.parseDouble(
                        m.group(1)
                                .replace(',', '.')
                );

            } catch (NumberFormatException ignored) {
            }
        }


        return -1.0d;
    }


    // =========================================================
    // FINALIZAÇÕES
    // =========================================================

    private void finalizarComSucesso(
            int saldoRestante) {

        AppLog.add(
                this,
                TAG,
                "FIM -> SUCESSO saldoRestante="
                        + saldoRestante
        );

        cancelarTimeout();

        voltarAoBackground();

        estado = Estado.IDLE;

        TransferenciaCallback cb =
                callbackAtual;

        callbackAtual = null;

        if (cb != null) {

            cb.onSucesso(
                    saldoRestante
            );
        }
    }


    private void finalizarComSaldoInsuficiente(
            int saldoAtual) {

        AppLog.add(
                this,
                TAG,
                "FIM -> SALDO_INSUFICIENTE saldo="
                        + saldoAtual
        );

        cancelarTimeout();

        voltarAoBackground();

        estado = Estado.IDLE;

        TransferenciaCallback cb =
                callbackAtual;

        callbackAtual = null;

        if (cb != null) {

            cb.onSaldoInsuficiente(
                    saldoAtual
            );
        }
    }


    private void finalizarComLimiteDiario() {

        AppLog.add(
                this,
                TAG,
                "FIM -> LIMITE_DIARIO"
        );

        cancelarTimeout();

        voltarAoBackground();

        estado = Estado.IDLE;

        TransferenciaCallback cb =
                callbackAtual;

        callbackAtual = null;

        if (cb != null) {

            cb.onLimiteDiarioAtingido();
        }
    }


    private void finalizarComSucessoCredito() {

        AppLog.add(
                this,
                TAG,
                "[CREDITO] FIM -> SUCESSO"
        );

        cancelarTimeout();

        voltarAoBackground();

        estado = Estado.IDLE;

        CreditoCallback cb =
                creditoCallbackAtual;

        creditoCallbackAtual = null;

        if (cb != null) {

            cb.onSucesso();
        }
    }


    private void finalizarComErro(
            String motivo) {

        if (stockMode) { finalizarStock(false, motivo); return; }

        String motivoFinal =
                motivo;

        if (ultimoPassoEnviado) {

            if ("MMI_INVALIDO".equals(
                    motivo
            )) {

                motivoFinal =
                        "MMI_INVALIDO_POS_NUMERO";

            } else if (
                    !"PROPRIO_NUMERO".equals(
                            motivo
                    )
            ) {

                motivoFinal =
                        "ERRO_POS_NUMERO:"
                                + motivo;
            }
        }


        AppLog.add(
                this,
                TAG,
                "FIM -> ERRO motivo="
                        + motivoFinal
                        + " ultimoPassoEnviado="
                        + ultimoPassoEnviado
        );

        cancelarTimeout();

        voltarAoBackground();

        estado = Estado.IDLE;

        TransferenciaCallback cbMegas =
                callbackAtual;

        CreditoCallback cbCredito =
                creditoCallbackAtual;

        callbackAtual = null;

        creditoCallbackAtual = null;


        if (cbMegas != null) {

            cbMegas.onErro(
                    motivoFinal
            );
        }


        if (cbCredito != null) {

            cbCredito.onErro(
                    motivoFinal
            );
        }
    }


    private void cancelarTimeout() {

        if (timeoutRunnable != null) {

            handler.removeCallbacks(
                    timeoutRunnable
            );

            timeoutRunnable = null;
        }
    }
}