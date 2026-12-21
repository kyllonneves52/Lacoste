package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.List;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

/** Helpers for MozUssdModule (recovered from decompiled Kotlin). */
public final class MozUssdModuleKt {
    private MozUssdModuleKt() {}

    public static final List<UssdStep> parseSteps(JSONArray array) {
        Intrinsics.checkNotNullParameter(array, "array");
        ArrayList<UssdStep> out = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            Object obj = array.get(i);
            UssdStep step;
            if (obj instanceof JSONObject) {
                JSONObject jo = (JSONObject) obj;
                String input = jo.getString("input");
                Intrinsics.checkNotNullExpressionValue(input, "getString(...)");
                String expect = jo.optString("expect");
                Intrinsics.checkNotNull(expect);
                step = new UssdStep(input, StringsKt.isBlank(expect) ? null : expect);
            } else {
                step = new UssdStep(String.valueOf(obj), null);
            }
            out.add(step);
        }
        return out;
    }
}
