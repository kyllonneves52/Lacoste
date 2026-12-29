package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import com.lacoste.auto.MonitorService;
import com.lacoste.auto.PollingService;
import com.lacoste.auto.Prefs;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Revalidação leve a cada 5 min em background (não depende do ecrã SMS).
 * 1 pedido HTTP; se expirado/revogado → para SMS + transferência.
 */
public final class TokenRevalidator {
    public static final TokenRevalidator INSTANCE = new TokenRevalidator();
    private static final long INTERVAL_MS = 5L * 60L * 1000L;
    private static final String TAG = "TokenRevalidator";
    private final Object lock = new Object();
    private HandlerThread thread;
    private Handler handler;
    private volatile boolean running;

    private TokenRevalidator() {}

    public void start(Context context) {
        final Context app = context.getApplicationContext();
        synchronized (lock) {
            if (running) return;
            running = true;
            thread = new HandlerThread("LacosteTokenRevalidator");
            thread.start();
            handler = new Handler(thread.getLooper());
            handler.post(new Runnable() {
                @Override public void run() {
                    try { check(app); } catch (Throwable t) {
                        Log.w(TAG, "check: " + t.getMessage());
                    }
                    if (running && handler != null) handler.postDelayed(this, INTERVAL_MS);
                }
            });
        }
    }

    public void stop() {
        synchronized (lock) {
            running = false;
            if (handler != null) handler.removeCallbacksAndMessages(null);
            if (thread != null) {
                try { thread.quitSafely(); } catch (Exception ignored) {}
                thread = null;
                handler = null;
            }
        }
    }

    /** Para todos os pollings e marca estado visível. */
    public static void stopAllPollings(Context context, String reason) {
        Context app = context.getApplicationContext();
        try { SmsSettings.INSTANCE.setTokenExpired(app, true); } catch (Exception ignored) {}
        try { SmsSettings.INSTANCE.note(app, reason != null ? reason : "Token expirado — associa outra vez no bot"); } catch (Exception ignored) {}
        try {
            // desliga recepção SMS
            JSONObject off = new JSONObject();
            off.put("enabled", false);
            off.put("paymentEnabled", false);
            off.put("backgroundEnabled", false);
            SmsSettings.INSTANCE.configure(app, off);
        } catch (Exception ignored) {}
        try { SmsMonitorService.stop(app); } catch (Exception ignored) {}
        try { SmsInboxPoller.INSTANCE.stop(); } catch (Exception ignored) {}
        try { PollingService.parar(); } catch (Exception ignored) {}
        try {
            app.stopService(new Intent(app, MonitorService.class));
        } catch (Exception ignored) {}
        // flag legível pelo JS (AsyncStorage bridge usa prefs do app se disponível)
        try {
            SharedPreferences sp = app.getSharedPreferences("lacoste_token_state", Context.MODE_PRIVATE);
            sp.edit().putBoolean("token_expired", true).putString("token_expired_reason", reason == null ? "" : reason).apply();
        } catch (Exception ignored) {}
        Log.w(TAG, "pollings parados: " + reason);
    }

    public static void clearExpiredFlag(Context context) {
        try {
            SmsSettings.INSTANCE.setTokenExpired(context, false);
            context.getApplicationContext()
                .getSharedPreferences("lacoste_token_state", Context.MODE_PRIVATE)
                .edit().putBoolean("token_expired", false).apply();
        } catch (Exception ignored) {}
    }

    private void check(Context app) {
        String smsToken = null;
        try {
            // token SMS selado → open
            JSONObject cfg = SmsSettings.INSTANCE.raw(app);
            String sealed = cfg.optString("encryptedKey", "");
            if (!sealed.isEmpty()) {
                smsToken = SmsSecrets.INSTANCE.open(sealed);
            }
        } catch (Exception ignored) {}
        String deviceToken = null;
        try { deviceToken = Prefs.getToken(app); } catch (Exception ignored) {}
        if ((smsToken == null || smsToken.isEmpty()) && (deviceToken == null || deviceToken.isEmpty())) {
            return; // nada a revalidar
        }

        String base = null;
        try {
            String u = SmsSettings.INSTANCE.raw(app).optString("url", "");
            if (u.contains("/api/recibo")) base = u.replace("/api/recibo", "");
            if (base == null || base.isEmpty()) base = Prefs.getUrlPainel(app);
        } catch (Exception ignored) {}
        if (base == null || base.isEmpty()) return;
        base = base.replaceAll("/$", "");

        String tokenToCheck = (smsToken != null && !smsToken.isEmpty()) ? smsToken : deviceToken;
        try {
            JSONObject resp = postValidate(base + "/v1/device/token/validate", tokenToCheck);
            if (resp == null) return; // rede — manter modo
            boolean ok = resp.optBoolean("ok", false);
            boolean expired = resp.optBoolean("expired", false);
            String msg = resp.optString("message", "");
            if (!ok || expired || msg.toLowerCase().contains("expir") || msg.toLowerCase().contains("revog")) {
                stopAllPollings(app, "Token expirado — associa outra vez no bot");
                return;
            }
            // ok — limpar flag se estava
            clearExpiredFlag(app);
            // actualizar capabilities se vierem
            try {
                JSONArray caps = resp.optJSONArray("capabilities");
                if (caps != null) {
                    Prefs.setCapabilities(app, caps.toString());
                }
            } catch (Exception ignored) {}
        } catch (Exception e) {
            Log.w(TAG, "validate falhou (mantém modo): " + e.getMessage());
        }
    }

    private static JSONObject postValidate(String urlStr, String token) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(12000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + token);
        byte[] body = ("{\"token\":\"" + token.replace("\"", "") + "\"}").getBytes(StandardCharsets.UTF_8);
        conn.setRequestProperty("Content-Length", String.valueOf(body.length));
        try (OutputStream os = conn.getOutputStream()) { os.write(body); }
        int code = conn.getResponseCode();
        BufferedReader br = new BufferedReader(new InputStreamReader(
            code >= 400 ? conn.getErrorStream() : conn.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        JSONObject j = new JSONObject(sb.length() > 0 ? sb.toString() : "{}");
        if (code == 403 || code == 401) {
            j.put("ok", false);
            if (!j.has("expired")) j.put("expired", true);
        }
        return j;
    }
}
