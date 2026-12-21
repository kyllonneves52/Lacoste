package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;

public final class ReceiptVoiceSettings {
    public static final ReceiptVoiceSettings INSTANCE = new ReceiptVoiceSettings();
    private ReceiptVoiceSettings() {}
    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("receipt_voice", Context.MODE_PRIVATE);
    }
    public final JSONObject raw(Context c) {
        try {
            String s = prefs(c).getString("voiceSettings", "{}");
            return new JSONObject(s == null || s.isEmpty() ? "{}" : s);
        } catch (Exception e) { return new JSONObject(); }
    }
    public final void configure(Context c, JSONObject input) {
        try {
            prefs(c).edit().putString("voiceSettings", (input == null ? new JSONObject() : input).toString()).apply();
        } catch (Exception ignored) {}
    }
}
