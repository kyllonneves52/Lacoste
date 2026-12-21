package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

public final class UssdRemoteAgent {
    public static final UssdRemoteAgent INSTANCE = new UssdRemoteAgent();
    private UssdRemoteAgent() {}

    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("ussd_remote", Context.MODE_PRIVATE);
    }

    public final Map<String, Object> config(Context c) {
        Map<String, Object> m = new HashMap<>();
        m.put("enabled", prefs(c).getBoolean("enabled", false));
        return m;
    }
    public final Map<String, Object> status() {
        Map<String, Object> m = new HashMap<>();
        m.put("stub", true);
        return m;
    }
    public final Object configure(Context c, JSONObject raw) {
        try {
            if (raw != null && raw.has("enabled")) {
                prefs(c).edit().putBoolean("enabled", raw.optBoolean("enabled")).apply();
            }
        } catch (Exception ignored) {}
        return config(c);
    }
    public final void attach(Context c, String reason) {}
    public final void detach(String reason) {}
    public final void pause(Context c) {
        prefs(c).edit().putBoolean("enabled", false).apply();
    }
}
