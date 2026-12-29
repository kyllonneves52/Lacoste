package com.lacoste.auto;

import java.util.HashMap;  // <- ADICIONA ESSA
import java.util.Map;      // <- ADICIONA ESSA
import android.content.Context;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.concurrent.TimeUnit;
import com.google.android.gms.tasks.Tasks;

/* JADX INFO: loaded from: classes3.dex */
public class ApiClient {
    private static final String TAG = "AutosistemaApiClient";

    public interface Callback {
        void onResultado(boolean z, String str);
    }

    public interface ConcluirCallback {
        void onResultado(boolean z);
    }

    public interface PedidosCallback {
        void onErro(String str);

        void onPedidos(JSONArray jSONArray);
    }

    public static String obterAndroidId(Context ctx) {
        try {
            return Settings.Secure.getString(ctx.getContentResolver(), "android_id");
        } catch (Exception e) {
            return "desconhecido";
        }
    }

    public static boolean identidadeLocalValida(Context ctx) {
        String atual = obterAndroidId(ctx);
        String salvo = Prefs.getAndroidIdLocal(ctx);
        if (salvo == null || salvo.isEmpty()) {
            Prefs.setAndroidIdLocal(ctx, atual);
            return true;
        }
        // Mesmo dispositivo (case-insensitive): só sincroniza, NÃO apaga token
        if (salvo.equalsIgnoreCase(atual)) {
            if (!salvo.equals(atual)) Prefs.setAndroidIdLocal(ctx, atual);
            return true;
        }
        // Android ID realmente mudou (outro telefone / factory reset)
        Prefs.setAndroidIdLocal(ctx, atual);
        Prefs.setToken(ctx, "");
        Prefs.setStatusDispositivo(ctx, "nao_registado");
        AppLog.add(ctx, TAG, "Identidade local mudou; token antigo removido.");
        return false;
    }

    public static void registarDispositivo(final Context ctx, final Callback cb) {
        // Firebase/FCM é inicializado pelo módulo nativo actual do Lacoste.
        final String base = Prefs.getUrlPainel(ctx);
        final String token = Prefs.getToken(ctx);
        if (base.isEmpty()) {
            postCallback(cb, false, "Cola o link do painel primeiro.");
        } else if (token.isEmpty()) {
            postCallback(cb, false, "Cola o token primeiro.");
        } else {
            new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    ApiClient.lambda$registarDispositivo$0(token, ctx, base, cb);
                }
            }).start();
        }
    }

    static /* synthetic */ void lambda$registarDispositivo$0(String token, Context ctx, String base, Callback cb) {
        boolean ok;
        try {
            JSONObject body = new JSONObject();
            body.put("name", Build.MANUFACTURER + " " + Build.MODEL);
            JSONObject metadata = new JSONObject();
            metadata.put("platform", "android");
            metadata.put("role", "transfer");
            body.put("metadata", metadata);
            try {
                // FirebaseApp default precisa existir antes de FirebaseMessaging.getInstance().
                FirebaseConfig.inicializar(ctx.getApplicationContext());
                String fcm = Tasks.await(com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken(), 10, TimeUnit.SECONDS);
                if (fcm != null && !fcm.isEmpty()) { body.put("fcmToken", fcm); Prefs.setFcmToken(ctx, fcm); }
            } catch (Exception ignored) {}
            String localAndroidId = obterAndroidId(ctx);
            Prefs.setAndroidIdLocal(ctx, localAndroidId);
            body.put("androidId", localAndroidId);
            body.put("modelo", Build.MANUFACTURER + " " + Build.MODEL);
            body.put("tipo", "transfer");
            body.put("deviceRole", "transfer");
            body.put("platform", "android");
            Map<String, String> headers = new HashMap<>();
            if (!token.isEmpty()) {
                headers.put("X-App-Token", token);
                headers.put("Authorization", "Bearer " + token);
                headers.put("X-Device-ID", localAndroidId);
            }
            JSONObject resp = postJson(base + "/v1/device/register", body, headers);
            if (resp == null || !resp.optBoolean("ok", false)) {
                ok = false;
            } else {
                ok = true;
            }
            if (!ok) {
                postCallback(cb, false, resp != null ? resp.optString("message", "Erro") : "Sem resposta do painel");
                return;
            }
            JSONObject deviceInfo = resp.optJSONObject("device");
            String status = resp.optString("status", deviceInfo != null ? deviceInfo.optString("status", "online") : "online");
            String deviceToken = resp.optString("token", "");
            if (!deviceToken.isEmpty()) Prefs.setToken(ctx, deviceToken);
            Prefs.setStatusDispositivo(ctx, status);
            if (resp.has("slot")) Prefs.setDeviceSlot(ctx, resp.optInt("slot", 0));
            Prefs.setDeviceExpiresAt(ctx, resp.optString("expiresAt", ""));
            postCallback(cb, true, "Registado! Estado: " + status + (resp.has("slot") ? " | Dispositivo " + resp.optInt("slot", 0) + "/2" : ""));
        } catch (Exception e) {
            postCallback(cb, false, "Erro: " + e.getMessage());
        }
    }

    /**
     * Sincroniza o token FCM depois de a licença ser aprovada.
     * Antes desta correção o app pedia o token FCM antes de ter o token
     * do dispositivo; o servidor recusava a sincronização e o FCM ficava vazio.
     */
    public static void sincronizarFcmAgora(final Context ctx) {
        // Single source of truth: LacostePushService handles token retrieval,
        // retries and registration. Avoid duplicate Firebase Installations requests.
        try { expo.modules.mozussd.LacostePushService.sync(ctx.getApplicationContext()); }
        catch (Throwable e) { AppLog.add(ctx, TAG, "FCM sync delegado falhou: " + e.getMessage()); }
    }

    public static void registarTokenPush(final Context ctx, final String fcmToken) {
        Prefs.setFcmToken(ctx, fcmToken);
        if (fcmToken == null || fcmToken.trim().isEmpty()) return;
        final String base = Prefs.getUrlPainel(ctx);
        final String token = Prefs.getToken(ctx);
        if (base.isEmpty() || token.isEmpty()) return;
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("androidId", obterAndroidId(ctx));
                body.put("deviceToken", token);
                body.put("fcmToken", fcmToken.trim());
                Map<String,String> headers = new HashMap<>();
                headers.put("X-Android-Id", obterAndroidId(ctx));
                headers.put("X-App-Token", token);
            headers.put("Authorization", "Bearer " + token);
            headers.put("X-Device-ID", obterAndroidId(ctx));
                JSONObject r = postJson(base + "/autosistema/dispositivo/push", body, headers);
                try { postJson(base + "/v1/device/fcm", body, headers); } catch (Exception ignored) {}
                AppLog.add(ctx, TAG, "Token FCM sincronizado: " + (r != null && r.optBoolean("ok", false)));
            } catch (Exception e) {
                AppLog.add(ctx, TAG, "Falha ao sincronizar FCM: " + e.getMessage());
            }
        }).start();
    }

    public static void verificarStatusDispositivo(final Context ctx, final Callback cb) {
        final String base = Prefs.getUrlPainel(ctx);
        if (base.isEmpty()) {
            return;
        }
        new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                ApiClient.lambda$verificarStatusDispositivo$1(ctx, base, cb);
            }
        }).start();
    }

    static /* synthetic */ void lambda$verificarStatusDispositivo$1(Context ctx, String base, Callback cb) {
        try {
            String androidId = obterAndroidId(ctx);
            Prefs.setAndroidIdLocal(ctx, androidId);
            URL u = new URL(base + "/v1/device/profile?device_id=" + androidId);
            HttpURLConnection conn = (HttpURLConnection) u.openConnection();
            conn.setRequestProperty("Authorization", "Bearer " + Prefs.getToken(ctx));
            conn.setRequestProperty("X-Device-ID", androidId);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            JSONObject resp = lerResposta(conn);
            conn.disconnect();
            if (resp != null) {
                JSONObject deviceInfo = resp.optJSONObject("device");
                String status = deviceInfo != null
                        ? deviceInfo.optString("status", "online")
                        : resp.optString("status", "nao_registado");
                Prefs.setStatusDispositivo(ctx, status);
                Prefs.setUltimaVerificacaoFalhou(ctx, false);
                postCallback(cb, true, status);
            } else {
                Log.w(TAG, "Verificacao de status sem resposta valida do painel -- mantendo ultimo estado conhecido.");
                AppLog.add(ctx, TAG, "Verificacao de status sem resposta valida do painel -- mantendo ultimo estado conhecido.");
                Prefs.setUltimaVerificacaoFalhou(ctx, true);
                postCallback(cb, false, "sem_resposta");
            }
        } catch (Exception e) {
            Log.w(TAG, "Verificacao de status falhou (rede): " + e.getMessage());
            AppLog.add(ctx, TAG, "Verificacao de status falhou (rede): " + e.getMessage());
            Prefs.setUltimaVerificacaoFalhou(ctx, true);
            postCallback(cb, false, e.getMessage());
        }
    }

    public static void buscarPedidos(final Context ctx, final PedidosCallback cb) {
        if (!identidadeLocalValida(ctx)) { cb.onErro("Identidade do dispositivo mudou. Regista novamente o dispositivo."); return; }
        final String base = Prefs.getUrlPainel(ctx);
        final String token = Prefs.getToken(ctx);
        if (base.isEmpty() || token.isEmpty()) {
            cb.onErro("Sem URL ou token do painel configurado.");
        } else {
            new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    ApiClient.lambda$buscarPedidos$3(base, ctx, token, cb);
                }
            }).start();
        }
    }

    /** UNIÃO: claim atómico POST /devices/:deviceId/pull (não lista GET que devolve sent/running). */
    static /* synthetic */ void lambda$buscarPedidos$3(String base, Context ctx, String token, PedidosCallback cb) {
        try {
            String androidId = obterAndroidId(ctx);
            // Preferir pull atómico
            URL u = new URL(base + "/devices/" + androidId + "/pull");
            HttpURLConnection conn = (HttpURLConnection) u.openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(25000);
            conn.setReadTimeout(25000);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-Android-Id", androidId);
            conn.setRequestProperty("X-Device-ID", androidId);
            conn.setRequestProperty("Authorization", "Bearer " + token);
            conn.setRequestProperty("X-App-Token", token);
            try {
                java.io.OutputStream os = conn.getOutputStream();
                os.write("{}".getBytes("UTF-8"));
                os.close();
            } catch (Throwable ignored) {}
            JSONObject resp = lerResposta(conn);
            conn.disconnect();
            JSONArray pedidos = new JSONArray();
            if (resp == null) {
                String msg = "API sem resposta válida em POST /devices/" + androidId + "/pull";
                AppLog.add(ctx, TAG, msg);
                cb.onErro(msg);
                return;
            }
            int httpStatus = resp.optInt("httpStatus", 200);
            if (httpStatus < 200 || httpStatus >= 300 || !resp.optBoolean("ok", true)) {
                String detail = resp.optString("message", resp.optString("error", "sem detalhe"));
                String msg = "API HTTP " + httpStatus + " em POST /devices/" + androidId + "/pull: " + detail;
                AppLog.add(ctx, TAG, msg);
                cb.onErro(msg);
                return;
            }
            if (resp != null) {
                // Formato pull: { job: { jobId, ... } } ou null
                if (resp.has("job") && !resp.isNull("job")) {
                    JSONObject job = resp.optJSONObject("job");
                    if (job != null) {
                        JSONObject ped = new JSONObject();
                        ped.put("pedidoId", job.optString("jobId", job.optString("id", "")));
                        ped.put("jobId", job.optString("jobId", ""));
                        String tipo = job.optString("type", job.optString("tipo", "megas"));
                        ped.put("type", tipo);
                        ped.put("tipo", tipo);
                        ped.put("sim", job.optInt("sim", 1));
                        // API legacy job usa numero/quantidadeMB; o contrato nativo antigo
                        // usava number/destination e mb/quantityMb. Aceitar ambos evita perder
                        // os dados antes de MonitorService validar o pedido.
                        String numero = job.optString("numero", "");
                        if (numero.isEmpty()) numero = job.optString("number", "");
                        if (numero.isEmpty()) numero = job.optString("destination", "");
                        if (!numero.isEmpty()) ped.put("numero", numero);
                        int quantidade = job.optInt("quantidadeMB", 0);
                        if (quantidade <= 0) quantidade = job.optInt("mb", 0);
                        if (quantidade <= 0) quantidade = job.optInt("quantityMb", 0);
                        if (quantidade > 0) ped.put("quantidadeMB", quantidade);
                        if (job.has("valorMT")) ped.put("valorMT", job.optDouble("valorMT", 0));
                        if (job.has("repetitions")) ped.put("stockRepetitions", job.optInt("repetitions"));
                        if (job.has("targetValue")) ped.put("stockTarget", job.optString("targetValue"));
                        pedidos.put(ped);
                    }
                } else if (resp.optBoolean("ok", false)) {
                    // fallback legível se API devolver lista (não deve incluir sent/running no pull)
                    JSONArray arr = resp.optJSONArray("pedidos");
                    if (arr == null) arr = resp.optJSONArray("fila");
                    if (arr != null) pedidos = arr;
                }
            }
            cb.onPedidos(pedidos);
        } catch (Exception e) {
            cb.onErro("Erro de rede (pull): " + e.getMessage());
        }
    }

    public static void concluirPedido(final Context ctx, final String pedidoId, final ConcluirCallback cb) {
        if (!identidadeLocalValida(ctx)) { if (cb != null) cb.onResultado(false); return; }
        final String base = Prefs.getUrlPainel(ctx);
        final String token = Prefs.getToken(ctx);
        if (base.isEmpty() || token.isEmpty()) {
            if (cb != null) {
                cb.onResultado(false);
                return;
            }
            return;
        }
        new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                ApiClient.lambda$concluirPedido$4(pedidoId, ctx, token, base, cb);
            }
        }).start();
    }

    static /* synthetic */ void lambda$concluirPedido$4(String pedidoId, Context ctx, String token, String base, ConcluirCallback cb) {
        boolean ok = false;
        for (int tentativa = 1; tentativa <= 3 && !ok; tentativa++) {
            try {
                JSONObject body = new JSONObject();
                body.put("pedidoId", pedidoId);
                Map<String, String> headers = new HashMap<>();
                headers.put("X-Android-Id", obterAndroidId(ctx));
                headers.put("X-App-Token", token);
            headers.put("Authorization", "Bearer " + token);
            headers.put("X-Device-ID", obterAndroidId(ctx));
                JSONObject resp = postJson(base + "/autosistema/pedido/concluir", body, headers);
                boolean z = false;
                if (resp != null && resp.optBoolean("ok", false)) {
                    z = true;
                }
                ok = z;
                AppLog.add(ctx, TAG, "Pedido " + pedidoId + " marcado concluido no painel (tentativa " + tentativa + "): " + ok);
            } catch (Exception e) {
                AppLog.add(ctx, TAG, "Falha ao marcar pedido " + pedidoId + " como concluido (tentativa " + tentativa + "): " + e.getMessage());
            }
            if (!ok && tentativa < 3) {
                try {
                    Thread.sleep(2000L);
                } catch (InterruptedException e2) {
                }
            }
        }
        if (cb != null) {
            cb.onResultado(ok);
        }
    }

    public static void falharPedido(final Context ctx, final String pedidoId, final String motivo) {
        final String base = Prefs.getUrlPainel(ctx);
        final String token = Prefs.getToken(ctx);
        if (base.isEmpty() || token.isEmpty()) {
            return;
        }
        new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                ApiClient.lambda$falharPedido$5(pedidoId, motivo, ctx, token, base);
            }
        }).start();
    }

    static /* synthetic */ void lambda$falharPedido$5(String pedidoId, String motivo, Context ctx, String token, String base) {
        try {
            JSONObject body = new JSONObject();
            body.put("pedidoId", pedidoId);
            body.put("motivo", motivo);
            Map<String, String> headers = new HashMap<>();
            headers.put("X-Android-Id", obterAndroidId(ctx));
            headers.put("X-App-Token", token);
            headers.put("Authorization", "Bearer " + token);
            headers.put("X-Device-ID", obterAndroidId(ctx));
            JSONObject resp = postJson(base + "/autosistema/pedido/falhou", body, headers);
            boolean ok = false;
            if (resp != null && resp.optBoolean("ok", false)) {
                ok = true;
            }
            AppLog.add(ctx, TAG, "Pedido " + pedidoId + " marcado como falhou no painel (" + motivo + "): " + ok);
        } catch (Exception e) {
            AppLog.add(ctx, TAG, "Falha ao reportar falha do pedido " + pedidoId + ": " + e.getMessage());
        }
    }

    public static void enviarHeartbeat(final Context ctx) {
        if (!identidadeLocalValida(ctx)) return;
        final String base = Prefs.getUrlPainel(ctx);
        final String token = Prefs.getToken(ctx);
        if (base.isEmpty() || token.isEmpty()) {
            return;
        }
        new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                ApiClient.lambda$enviarHeartbeat$6(token, ctx, base);
            }
        }).start();
    }

    static /* synthetic */ void lambda$enviarHeartbeat$6(String token, Context ctx, String base) {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("token", token);
            jSONObject.put("androidId", obterAndroidId(ctx));
            jSONObject.put("toggleAtivo", Prefs.getComunicacaoAtiva(ctx));
            jSONObject.put("simAtivo", Prefs.getSimAtivo(ctx));
            jSONObject.put("simCreditoDisponivel", Prefs.getSimCreditoDisponivel(ctx));
            // Estado do verificador SMS para .plano e avisos no bot
            try {
                boolean smsPerm = ctx.checkSelfPermission("android.permission.RECEIVE_SMS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
                jSONObject.put("smsPermission", smsPerm);
            } catch (Exception ignored) {
                jSONObject.put("smsPermission", false);
            }
            try {
                boolean batteryOk = true;
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    android.os.PowerManager pm = (android.os.PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                    if (pm != null) batteryOk = pm.isIgnoringBatteryOptimizations(ctx.getPackageName());
                }
                jSONObject.put("batteryUnrestricted", batteryOk);
            } catch (Exception ignored) {
                jSONObject.put("batteryUnrestricted", false);
            }
            Map<String, String> heartbeatHeaders = new HashMap<>();
            if (!token.isEmpty()) heartbeatHeaders.put("X-App-Token", token);
            heartbeatHeaders.put("Authorization", "Bearer " + token);
            heartbeatHeaders.put("X-Device-ID", obterAndroidId(ctx));
            JSONArray sims = new JSONArray();
            for (int sim = 1; sim <= 2; sim++) {
                long saldo = Prefs.getSaldo(ctx, sim);
                if (saldo >= 0) {
                    JSONObject simObj = new JSONObject();
                    simObj.put("slot", sim);
                    simObj.put("saldoMB", saldo);
                    simObj.put("transferencias", Prefs.getTransferenciasRestantes(ctx, sim));
                    sims.put(simObj);
                }
            }
            jSONObject.put("sims", sims);
            JSONObject response = postJson(base + "/autosistema/dispositivo/heartbeat", jSONObject, heartbeatHeaders);
            if (response == null || response.optInt("httpStatus", 200) < 200 || response.optInt("httpStatus", 200) >= 300 || !response.optBoolean("ok", true)) {
                int code = response == null ? 0 : response.optInt("httpStatus", 0);
                String detail = response == null ? "sem resposta JSON" : response.optString("message", response.optString("error", "sem detalhe"));
                String msg = "API HTTP " + code + " em POST /autosistema/dispositivo/heartbeat: " + detail;
                Log.w(TAG, msg);
                AppLog.add(ctx, TAG, msg);
            }
        } catch (Exception e) {
            Log.w(TAG, "Heartbeat falhou (sem problema, tenta de novo no próximo ciclo): " + e.getMessage());
            AppLog.add(ctx, TAG, "Heartbeat falhou (sem problema, tenta de novo no proximo ciclo): " + e.getMessage());
        }
    }

    public static void relatarResultadoComRetentativa(final Context ctx, final JSONObject payload, final String endpoint) {
        new Thread(new Runnable() { // from class: com.lacoste.auto.ApiClient$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ApiClient.lambda$relatarResultadoComRetentativa$7(ctx, endpoint, payload);
            }
        }).start();
    }

    static /* synthetic */ void lambda$relatarResultadoComRetentativa$7(Context ctx, String endpoint, JSONObject payload) {
        int tentativa = 0;
        long[] esperasMs = {2000, 5000, 15000, 30000, 60000, 120000, 300000};
        while (true) {
            try {
                String base = Prefs.getUrlPainel(ctx);
                JSONObject resp = postJson(base + endpoint, payload, null);
                if (resp != null && resp.optBoolean("ok", false)) {
                    Log.i(TAG, "Resultado entregue ao painel com sucesso (tentativa " + (tentativa + 1) + ").");
                    AppLog.add(ctx, TAG, "Resultado entregue ao painel com sucesso (tentativa " + (tentativa + 1) + ").");
                    return;
                }
            } catch (Exception e) {
                Log.w(TAG, "Falha ao entregar resultado (tentativa " + (tentativa + 1) + "): " + e.getMessage());
                AppLog.add(ctx, TAG, "Falha ao entregar resultado (tentativa " + (tentativa + 1) + "): " + e.getMessage());
            }
            long espera = esperasMs[Math.min(tentativa, esperasMs.length - 1)];
            tentativa++;
            if (tentativa > 200) {
                return;
            }
            try {
                Thread.sleep(espera);
            } catch (InterruptedException e2) {
                return;
            }
        }
    }

    private static JSONObject postJson(String urlStr, JSONObject body, Map<String, String> headers) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL u = new URL(urlStr);
            conn = (HttpURLConnection) u.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(25000);
            conn.setReadTimeout(25000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            if (headers != null) {
                for (Map.Entry<String, String> e : headers.entrySet()) {
                    conn.setRequestProperty(e.getKey(), e.getValue());
                }
            }
            OutputStream os = conn.getOutputStream();
            try {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                if (os != null) {
                    os.close();
                }
                return lerResposta(conn);
            } finally {
            }
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static JSONObject lerResposta(HttpURLConnection conn) {
        try {
            int codigo = conn.getResponseCode();
            InputStream is = (codigo < 200 || codigo >= 300) ? conn.getErrorStream() : conn.getInputStream();
            if (is == null) {
                JSONObject empty = new JSONObject();
                empty.put("ok", false);
                empty.put("message", "Sem corpo de resposta (HTTP " + codigo + ")");
                empty.put("httpStatus", codigo);
                return empty;
            }
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String linha;
            while ((linha = br.readLine()) != null) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(linha);
            }
            br.close();
            String raw = sb.toString().trim();
            if (raw.isEmpty()) {
                JSONObject empty = new JSONObject();
                empty.put("ok", false);
                empty.put("message", "Resposta vazia (HTTP " + codigo + ")");
                empty.put("httpStatus", codigo);
                return empty;
            }
            // Texto puro / HTML / Vercel "Payment required" etc.
            if (!raw.startsWith("{") && !raw.startsWith("[")) {
                JSONObject err = new JSONObject();
                err.put("ok", false);
                String msg = raw;
                if (codigo == 402 || raw.toLowerCase(java.util.Locale.ROOT).contains("payment required")
                        || raw.toLowerCase(java.util.Locale.ROOT).contains("deployment_disabled")) {
                    msg = "Deploy desativado no Vercel (Payment required / HTTP 402). Ative o projeto ou pague o plano.";
                } else if (raw.length() > 200) {
                    msg = raw.substring(0, 200) + "…";
                }
                err.put("message", msg);
                err.put("httpStatus", codigo);
                return err;
            }
            try {
                JSONObject result = new JSONObject(raw);
                if (!result.has("httpStatus")) result.put("httpStatus", codigo);
                if ((codigo < 200 || codigo >= 300) && !result.has("ok")) {
                    result.put("ok", false);
                }
                return result;
            } catch (Exception parseEx) {
                JSONObject err = new JSONObject();
                err.put("ok", false);
                err.put("message", "Resposta inválida (HTTP " + codigo + "): " + (raw.length() > 120 ? raw.substring(0, 120) + "…" : raw));
                err.put("httpStatus", codigo);
                return err;
            }
        } catch (Exception e) {
            try {
                JSONObject err = new JSONObject();
                err.put("ok", false);
                err.put("message", "Erro ao ler resposta: " + e.getMessage());
                return err;
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private static void postCallback(Callback cb, boolean ok, String msg) {
        if (cb != null) {
            cb.onResultado(ok, msg);
        }
    }

    public static void reportCommandResult(final Context ctx, final JSONObject body) {
        final String base = Prefs.getUrlPainel(ctx);
        if (base == null || base.isEmpty()) return;
        new Thread(() -> {
            try {
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                headers.put("Content-Type", "application/json");
                headers.put("X-Android-Id", obterAndroidId(ctx));
                String token = Prefs.getToken(ctx);
                if (token != null && !token.isEmpty()) {
                    headers.put("X-App-Token", token);
                    headers.put("Authorization", "Bearer " + token);
                    headers.put("X-Device-ID", obterAndroidId(ctx));
                }
                postJson(base + "/autosistema/dispositivo/command-result", body, headers);
            } catch (Exception ignored) {}
        }).start();
    }

    public interface PairingCallback {
        void onCodigo(String codigo, String numero, String sessao);
        void onAguardando(String mensagem);
        void onErro(String mensagem);
    }

    public static void pedirCodigoPareamento(final Context ctx, final String numero, final PairingCallback cb) {
        final String base = Prefs.getUrlPainel(ctx);
        if (base == null || base.isEmpty()) { if (cb != null) cb.onErro("URL do painel não configurada."); return; }
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("numero", numero);
                body.put("androidId", obterAndroidId(ctx));
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                headers.put("Content-Type", "application/json");
                headers.put("X-Android-Id", obterAndroidId(ctx));
                JSONObject resp = postJson(base + "/api/app/pairing/pedir", body, headers);
                if (resp == null) { if (cb != null) cb.onErro("Sem resposta."); return; }
                if (resp.optBoolean("ok") && resp.optString("codigo", "").length() > 0) {
                    if (cb != null) cb.onCodigo(resp.optString("codigo"), resp.optString("numero", numero), resp.optString("sessao", ""));
                } else if (resp.optBoolean("ok")) {
                    if (cb != null) cb.onAguardando(resp.optString("message", "Aguardando .conectar no bot"));
                } else {
                    if (cb != null) cb.onErro(resp.optString("message", "Falha"));
                }
            } catch (Exception e) { if (cb != null) cb.onErro(e.getMessage()); }
        }).start();
    }

    public static void consultarCodigoPareamento(final Context ctx, final String numero, final PairingCallback cb) {
        final String base = Prefs.getUrlPainel(ctx);
        if (base == null || base.isEmpty()) { if (cb != null) cb.onErro("URL do painel não configurada."); return; }
        new Thread(() -> {
            try {
                JSONObject body = new JSONObject();
                if (numero != null) body.put("numero", numero);
                body.put("androidId", obterAndroidId(ctx));
                java.util.Map<String, String> headers = new java.util.HashMap<>();
                headers.put("Content-Type", "application/json");
                JSONObject resp = postJson(base + "/api/app/pairing/codigo", body, headers);
                if (resp == null) { if (cb != null) cb.onErro("Sem resposta."); return; }
                if (resp.optBoolean("disponivel") && resp.optString("codigo", "").length() > 0) {
                    if (cb != null) cb.onCodigo(resp.optString("codigo"), resp.optString("numero", ""), resp.optString("sessao", ""));
                } else {
                    if (cb != null) cb.onAguardando(resp.optString("message", "Ainda sem código"));
                }
            } catch (Exception e) { if (cb != null) cb.onErro(e.getMessage()); }
        }).start();
    }
}
