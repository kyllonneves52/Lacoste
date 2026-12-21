package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.List;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

public final class MozUssdModuleKt {
    private MozUssdModuleKt() {}

    public static final List<UssdStep> parseSteps(JSONArray array) {
        Intrinsics.checkNotNullParameter(array, "array");
        ArrayList<UssdStep> out = new ArrayList<>(array.length());
        try {
            for (int i = 0; i < array.length(); i++) {
                Object obj = array.get(i);
                UssdStep step;
                if (obj instanceof JSONObject) {
                    JSONObject jo = (JSONObject) obj;
                    String input = jo.optString("input", String.valueOf(obj));
                    String expect = jo.optString("expect", "");
                    step = new UssdStep(input, StringsKt.isBlank(expect) ? null : expect);
                } else {
                    step = new UssdStep(String.valueOf(obj), null);
                }
                out.add(step);
            }
        } catch (Exception e) {
            // return what we have
        }
        return out;
    }
}
