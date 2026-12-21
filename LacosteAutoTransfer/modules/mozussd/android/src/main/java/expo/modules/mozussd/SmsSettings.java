package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.HashMap;
import java.util.Map;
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
            return new JSONObject(s == null || s.isEmpty() ? "{}" : s);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public final boolean enabled(Context c) { return raw(c).optBoolean("enabled", false); }
    public final boolean background(Context c) { return raw(c).optBoolean("backgroundEnabled", false); }
    public final boolean smsPermission(Context c) {
        return c.checkSelfPermission("android.permission.RECEIVE_SMS") == android.content.pm.PackageManager.PERMISSION_GRANTED;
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
    }
    public final JSONObject view(Context c) {
        JSONObject raw = raw(c);
        try {
            raw.put("smsPermission", smsPermission(c));
            raw.put("hasApiKey", !raw.optString("encryptedKey").isEmpty());
            raw.remove("encryptedKey");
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
            prefs(c).edit().putString("config", cur.toString()).apply();
            return view(c);
        } catch (Exception e) {
            return view(c);
        }
    }
}
