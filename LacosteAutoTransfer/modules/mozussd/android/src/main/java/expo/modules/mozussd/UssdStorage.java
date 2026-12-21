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

    public final SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences("ussd_storage", Context.MODE_PRIVATE);
    }

    public final Map<String, Object> toMap(JSONObject json) {
        Map<String, Object> m = new HashMap<>();
        if (json == null) return m;
        try {
            Iterator<String> it = json.keys();
            while (it.hasNext()) {
                String k = it.next();
                m.put(k, json.opt(k));
            }
        } catch (Exception ignored) {}
        return m;
    }

    public final synchronized void save(Context context, Map<String, ? extends Object> result, boolean terminal) {
        try {
            SharedPreferences prefs = prefs(context);
            SharedPreferences.Editor ed = prefs.edit().putString("session", new JSONObject(result).toString());
            if (terminal) {
                JSONArray hist;
                try { hist = new JSONArray(prefs.getString("history", "[]")); }
                catch (Exception e) { hist = new JSONArray(); }
                hist.put(new JSONObject(result));
                while (hist.length() > 50) hist.remove(0);
                ed.putString("history", hist.toString());
            }
            ed.apply();
        } catch (Exception ignored) {}
    }

    public final List<Map<String, Object>> history(Context context) {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs(context).getString("history", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(toMap(o));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
