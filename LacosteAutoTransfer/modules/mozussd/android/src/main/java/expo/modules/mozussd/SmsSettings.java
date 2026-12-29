package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import org.json.JSONObject;

public final class SmsSettings {
    public static final SmsSettings INSTANCE = new SmsSettings();
    private SmsSettings() {}

    public final SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("sms_settings", Context.MODE_PRIVATE);
    }

    public final JSONObject raw(Context c) {
        try {
            String s = prefs(c).getString("config", "{}");
            JSONObject cfg = new JSONObject(s == null || s.isEmpty() ? "{}" : s);
            // Se ainda não há URL, usa o default. NÃO sobrescrever URL válida já configurada
            // (era a causa do HTTP 404 quando o host default estava desactualizado).
            String url = cfg.optString("url", "").trim();
            if (url.isEmpty()) {
                cfg.put("url", SmsDeliveryPolicy.DEFAULT_URL);
                prefs(c).edit().putString("config", cfg.toString()).apply();
            }
            return cfg;
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    // A receção de SMS de pagamento também precisa de manter o receiver ativo.
    // Algumas versões do ecrã guardavam paymentEnabled=true mas enabled=false,
    // fazendo o BroadcastReceiver ignorar todos os SMS.
    public final boolean enabled(Context c) {
        JSONObject cfg = raw(c);
        return cfg.optBoolean("enabled", false) || cfg.optBoolean("paymentEnabled", false);
    }
    public final boolean background(Context c) { return raw(c).optBoolean("backgroundEnabled", false); }

    public final boolean smsPermission(Context c) {
        return c.checkSelfPermission("android.permission.RECEIVE_SMS")
            == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    public final boolean readSmsPermission(Context c) {
        return c.checkSelfPermission("android.permission.READ_SMS")
            == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    public final void setInboxError(Context c, String msg) {
        prefs(c).edit().putString("inboxError", msg == null ? "" : msg).apply();
    }

    public final String inboxError(Context c) {
        return prefs(c).getString("inboxError", "");
    }

    public final void setTokenExpired(Context c, boolean v) {
        prefs(c).edit().putBoolean("tokenExpired", v).apply();
        if (v) note(c, "Token expirado — associa outra vez no bot");
    }

    public final boolean tokenExpired(Context c) {
        return prefs(c).getBoolean("tokenExpired", false);
    }

    public final void note(Context c, String message) {
        prefs(c).edit().putString("statusMessage", message == null ? "" : message).apply();
    }

    public final void pause(Context c) {
        try {
            JSONObject j = raw(c);
            j.put("enabled", false);
            j.put("paymentEnabled", false);
            j.put("backgroundEnabled", false);
            prefs(c).edit().putString("config", j.toString()).apply();
        } catch (Exception ignored) {}
        try { SmsForwarder.INSTANCE.kick(c, null); } catch (Exception ignored) {}
    }

    public final JSONObject view(Context c) {
        JSONObject raw = raw(c);
        try {
            String u = raw.optString("url", "").trim();
            if (u.isEmpty()) u = SmsDeliveryPolicy.DEFAULT_URL;
            raw.put("url", u);
            raw.put("hasApiKey", !raw.optString("encryptedKey").isEmpty());
            raw.put("tokenGuardado", !raw.optString("encryptedKey").isEmpty());
            raw.remove("encryptedKey");
            raw.remove("apiKey");
            raw.put("smsPermission", smsPermission(c));
            raw.put("receiveSmsPermission", smsPermission(c));
            raw.put("readSmsPermission", readSmsPermission(c));
            raw.put("inboxError", inboxError(c));
            raw.put("tokenExpired", tokenExpired(c));
            boolean notif = true;
            if (Build.VERSION.SDK_INT >= 33) {
                notif = c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
            }
            raw.put("notificationPermission", notif);
            Object pm = c.getSystemService(Context.POWER_SERVICE);
            if (pm instanceof PowerManager) {
                raw.put("batteryUnrestricted", ((PowerManager) pm).isIgnoringBatteryOptimizations(c.getPackageName()));
            }
        } catch (Exception ignored) {}
        return raw;
    }

    public final Object configure(Context c, JSONObject input) {
        try {
            JSONObject cur = raw(c);
            if (input != null) {
                java.util.Iterator<String> it = input.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    cur.put(k, input.get(k));
                }
            }
            // Preferir URL enviada pelo ecrã; se vazia, manter a actual ou DEFAULT.
            if (input != null && input.has("url")) {
                String u = input.optString("url", "").trim();
                if (!u.isEmpty()) cur.put("url", u);
            }
            if (cur.optString("url", "").trim().isEmpty()) {
                cur.put("url", SmsDeliveryPolicy.DEFAULT_URL);
            }
            if (input != null && input.has("apiKey")) {
                String key = input.optString("apiKey", "").trim();
                if (!key.isEmpty()) cur.put("encryptedKey", SmsSecrets.INSTANCE.seal(key));
            }
            cur.remove("apiKey"); // nunca persistir o token em texto simples
            prefs(c).edit().putString("config", cur.toString()).apply();
            if (enabled(c)) {
                // PONTO 2: ressuscitar fila FAILED por falta de token/config
                try {
                    setTokenExpired(c, false);
                try { TokenRevalidator.clearExpiredFlag(c); } catch (Exception ignored) {}
                SmsStore.INSTANCE.get(c).requeueFailedToken();
                } catch (Exception ignored) {}
                try { SmsForwarder.INSTANCE.kick(c, null); } catch (Exception ignored) {}
                try { SmsDeliveryJob.INSTANCE.schedule(c); } catch (Exception ignored) {}
                try { SmsMonitorService.start(c); } catch (Exception ignored) {}
                try { SmsInboxPoller.INSTANCE.start(c); } catch (Exception ignored) {}
            } else {
                try { SmsInboxPoller.INSTANCE.stop(); } catch (Exception ignored) {}
                try { SmsMonitorService.stop(c); } catch (Exception ignored) {}
            }
            return view(c);
        } catch (Exception e) {
            return view(c);
        }
    }
}
