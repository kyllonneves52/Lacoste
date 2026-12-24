package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/**
 * Remote USSD job agent — rewritten clean from DEX.
 * Polls remote config and triggers local USSD / ClientesMB / SMS work.
 */
public final class UssdRemoteAgent {
    public static final UssdRemoteAgent INSTANCE = new UssdRemoteAgent();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AtomicBoolean attached = new AtomicBoolean(false);
    private final AtomicBoolean ticking = new AtomicBoolean(false);
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private UssdRemoteAgent() {}

    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("ussd_remote", Context.MODE_PRIVATE);
    }

    public final Map<String, Object> config(Context c) {
        Map<String, Object> m = new HashMap<>();
        SharedPreferences p = prefs(c);
        m.put("enabled", p.getBoolean("enabled", false));
        m.put("pullUrl", p.getString("pullUrl", ""));
        m.put("resultUrl", p.getString("resultUrl", ""));
        m.put("baseUrl", p.getString("baseUrl", "https://automacao.mozchats.com"));
        m.put("encryptedKey", p.getString("encryptedKey", ""));
        m.put("deviceId", p.getString("deviceId", ""));
        m.put("deviceToken", p.getString("deviceToken", ""));
        m.put("sseUrl", p.getString("sseUrl", "https://automacao.mozchats.com/api/mobile/sse"));
        return m;
    }

    public final Map<String, Object> status() {
        Map<String, Object> m = new HashMap<>();
        m.put("attached", attached.get());
        m.put("ticking", ticking.get());
        return m;
    }

    public final Object configure(Context c, JSONObject raw) {
        if (raw == null) return config(c);
        SharedPreferences.Editor e = prefs(c).edit();
        if (raw.has("enabled")) e.putBoolean("enabled", raw.optBoolean("enabled"));
        String[] keys = {"pullUrl", "resultUrl", "baseUrl", "encryptedKey", "deviceId", "deviceToken", "sseUrl"};
        for (String k : keys) {
            if (raw.has(k)) e.putString(k, raw.optString(k));
        }
        e.apply();
        if (raw.optBoolean("enabled")) {
            attach(c, "configure");
        } else {
            detach("configure");
            try { LegacyOrderBridge.stop(c); } catch (Throwable ignored) {}
            try { ClientesMbAgent.INSTANCE.pause(c); } catch (Throwable ignored) {}
        }
        return config(c);
    }

    public final void attach(Context c, String reason) {
        attached.set(true);
        try { LegacyOrderBridge.configureAndStart(c, config(c)); } catch (Throwable ignored) {}
        main.post(() -> tick(c.getApplicationContext()));
    }

    public final void detach(String reason) {
        attached.set(false);
    }

    public final void pause(Context c) {
        prefs(c).edit().putBoolean("enabled", false).apply();
        detach("pause");
        try { LegacyOrderBridge.stop(c); } catch (Throwable ignored) {}
        try { ClientesMbAgent.INSTANCE.pause(c); } catch (Throwable ignored) {}
    }

    public final void tick(final Context context) {
        if (!attached.get() && !prefs(context).getBoolean("enabled", false)) return;
        if (!ticking.compareAndSet(false, true)) return;
        executor.execute(() -> {
            try {
                try {
                    Map<String, Object> cfg = config(context);
                    if (Boolean.TRUE.equals(cfg.get("enabled"))) {
                        LegacyOrderBridge.configureAndStart(context, cfg);
                    }
                } catch (Throwable ignored) {}
                try {
                    if (ClientesMbAgent.INSTANCE.tick(context)) return;
                } catch (Throwable ignored) {}
                try {
                    OutgoingSmsAgent.INSTANCE.tick(context);
                } catch (Throwable ignored) {}
                try {
                    if (SmsSettings.INSTANCE.enabled(context)) {
                        SmsForwarder.INSTANCE.kick(context, null);
                    }
                } catch (Throwable ignored) {}
            } finally {
                ticking.set(false);
                if (attached.get() || prefs(context).getBoolean("enabled", false)) {
                    main.postDelayed(() -> tick(context), 5000L);
                }
            }
        });
    }
}
