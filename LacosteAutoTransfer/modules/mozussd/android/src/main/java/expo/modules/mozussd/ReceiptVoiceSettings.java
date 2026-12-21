package expo.modules.mozussd;
import android.content.Context;
import org.json.JSONObject;
public final class ReceiptVoiceSettings {
    public static final ReceiptVoiceSettings INSTANCE = new ReceiptVoiceSettings();
    private ReceiptVoiceSettings() {}
    public final JSONObject raw(Context c) {
        try {
            String s = c.getSharedPreferences("receipt_voice", 0).getString("voiceSettings", "{}");
            return new JSONObject(s == null || s.isEmpty() ? "{}" : s);
        } catch (Exception e) { return new JSONObject(); }
    }
    public final void configure(Context c, JSONObject input) {
        try {
            c.getSharedPreferences("receipt_voice", 0).edit()
              .putString("voiceSettings", (input == null ? new JSONObject() : input).toString()).apply();
        } catch (Exception ignored) {}
    }
}
