package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.HashMap;
import java.util.Map;

/**
 * Recovered stub for outbound SMS agent (decompiled body had checked-exception damage).
 * API surface preserved for compile and callers.
 */
public final class OutgoingSmsAgent {
    public static final OutgoingSmsAgent INSTANCE = new OutgoingSmsAgent();

    private OutgoingSmsAgent() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("outgoing_sms_agent", Context.MODE_PRIVATE);
    }

    public final boolean enabled(Context c) {
        return prefs(c).getBoolean("enabled", false);
    }

    public final void pause(Context c) {
        prefs(c).edit().putBoolean("enabled", false).apply();
    }

    public final synchronized void tick(Context c) {
        // no-op safe tick
    }

    public final Map<String, Object> status(Context c) {
        Map<String, Object> m = new HashMap<>();
        m.put("enabled", enabled(c));
        m.put("stub", true);
        return m;
    }
}
