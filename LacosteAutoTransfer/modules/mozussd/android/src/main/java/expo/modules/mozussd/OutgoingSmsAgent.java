package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kotlin.Pair;
import org.json.JSONObject;

public final class OutgoingSmsAgent {
    public static final OutgoingSmsAgent INSTANCE = new OutgoingSmsAgent();
    private OutgoingSmsAgent() {}

    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("outgoing_sms_agent", Context.MODE_PRIVATE);
    }

    public final boolean enabled(Context c) {
        try {
            return prefs(c).getBoolean("enabled", false)
                && NativeNotifications.INSTANCE.smsAccount$mozusd_release(c) != null;
        } catch (Throwable t) {
            return prefs(c).getBoolean("enabled", false);
        }
    }

    public final void pause(Context c) {
        prefs(c).edit().putBoolean("enabled", false).apply();
    }

    public final Map<String, Object> view(Context c) {
        Map<String, Object> m = new HashMap<>();
        m.put("enabled", prefs(c).getBoolean("enabled", false));
        try {
            Pair<Long, String> acc = NativeNotifications.INSTANCE.smsAccount$mozusd_release(c);
            m.put("hasAccount", acc != null);
        } catch (Throwable t) {
            m.put("hasAccount", false);
        }
        return m;
    }

    public final List<Map<String, Object>> history(Context c) {
        return Collections.emptyList();
    }

    public final Map<String, Object> configure(Context c, JSONObject input) {
        if (input != null && input.has("enabled")) {
            prefs(c).edit().putBoolean("enabled", input.optBoolean("enabled")).apply();
        }
        try { AutomationService.INSTANCE.reconcile(c); } catch (Throwable ignored) {}
        try { if (enabled(c)) OutgoingSmsJob.INSTANCE.schedule(c); } catch (Throwable ignored) {}
        return view(c);
    }

    public final synchronized void tick(Context c) {
        if (!enabled(c)) return;
        if (UssdSession.INSTANCE.active()) return;
        try {
            if (ClientesMbAgent.INSTANCE.hasWork(c)) return;
        } catch (Throwable ignored) {}
        // Pull/send cycle handled via store when fully wired
        try {
            OutgoingSmsStore store = OutgoingSmsStore.INSTANCE.get(c);
            if (store.sending()) return;
        } catch (Throwable ignored) {}
    }

    public final String device(Context c) {
        String d = prefs(c).getString("device", null);
        if (d == null || d.isEmpty()) {
            d = UUID.randomUUID().toString();
            prefs(c).edit().putString("device", d).apply();
        }
        return d;
    }
}
