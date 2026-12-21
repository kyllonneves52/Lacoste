package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class MozUssdModuleKt {
    private MozUssdModuleKt() {}

    public static final List<UssdStep> parseSteps(JSONArray array) {
        ArrayList<UssdStep> out = new ArrayList<>();
        if (array == null) return out;
        try {
            for (int i = 0; i < array.length(); i++) {
                Object obj = array.opt(i);
                if (obj instanceof JSONObject) {
                    JSONObject jo = (JSONObject) obj;
                    String input = jo.optString("input", "");
                    String expect = jo.optString("expect", "");
                    out.add(new UssdStep(input, expect.isEmpty() ? null : expect));
                } else if (obj != null) {
                    out.add(new UssdStep(String.valueOf(obj), null));
                }
            }
        } catch (Exception ignored) {}
        return out;
    }
}
