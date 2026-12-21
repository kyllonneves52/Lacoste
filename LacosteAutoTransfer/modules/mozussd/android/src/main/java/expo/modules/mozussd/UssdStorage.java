package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class UssdStorage {
    public static final UssdStorage INSTANCE = new UssdStorage();
    private UssdStorage() {}

    public final SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("ussd_storage", Context.MODE_PRIVATE);
    }

    public final void save(Context c, Map<String, ?> data, boolean durable) {
        try {
            prefs(c).edit().putString("session", new JSONObject(data).toString()).apply();
        } catch (Exception ignored) {}
    }

    public final Map<String, Object> toMap(JSONObject o) {
        Map<String, Object> m = new HashMap<>();
        if (o == null) return m;
        try {
            Iterator<String> it = o.keys();
            while (it.hasNext()) {
                String k = it.next();
                m.put(k, o.opt(k));
            }
        } catch (Exception ignored) {}
        return m;
    }

    public final List<Map<String, Object>> history(Context c) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("history", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) out.add(toMap(o));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
