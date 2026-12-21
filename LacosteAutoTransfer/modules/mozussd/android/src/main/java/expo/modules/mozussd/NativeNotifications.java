package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import kotlin.Pair;
import org.json.JSONObject;

/**
 * Recovered stub for native notification / SSE agent.
 * Decompiled listen() body was unrecoverable; public API preserved for compile.
 */
public final class NativeNotifications {
    public static final NativeNotifications INSTANCE = new NativeNotifications();

    private NativeNotifications() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("native_notifications", Context.MODE_PRIVATE);
    }

    public final boolean enabled(Context context) {
        return prefs(context).getBoolean("enabled", false);
    }

    public final void pause(Context context) {
        prefs(context).edit().putBoolean("enabled", false).apply();
    }

    public final void kick(Context context) {
        // no-op
    }

    public final void detach() {
        // no-op
    }

    public final boolean permission(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public final Pair<Long, String> smsAccount$mozusd_release(Context context) {
        long id = prefs(context).getLong("smsAccountId", -1L);
        String token = prefs(context).getString("smsAccountToken", null);
        if (id < 0 || token == null || token.isEmpty()) return null;
        return new Pair<>(id, token);
    }

    public final void logout(Context context) {
        prefs(context).edit().remove("smsAccountId").remove("smsAccountToken").apply();
    }

    public final JSONObject status(Context context) {
        JSONObject o = new JSONObject();
        try {
            o.put("enabled", enabled(context));
            o.put("stub", true);
        } catch (Exception ignored) {}
        return o;
    }
}
