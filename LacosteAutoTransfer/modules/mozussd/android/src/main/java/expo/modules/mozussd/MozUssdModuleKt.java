package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: MozUssdModule.kt */
@Metadata(d1 = {"\u0000\u0012\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\u001a\u0014\u0010\u0000\u001a\b\u0012\u0004\u0012\u00020\u00020\u00012\u0006\u0010\u0003\u001a\u00020\u0004¨\u0006\u0005"}, d2 = {"parseSteps", "", "Lexpo/modules/mozussd/UssdStep;", "array", "Lorg/json/JSONArray;", "mozusd_release"}, k = 2, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class MozUssdModuleKt {
    /* JADX WARN: Multi-variable type inference failed */
    public static final List<UssdStep> parseSteps(JSONArray array) {
        UssdStep ussdStep;
        Intrinsics.checkNotNullParameter(array, "array");
        IntRange until = RangesKt.until(0, array.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator<Integer> it = until.iterator();
        while (it.hasNext()) {
            Object obj = array.get(((IntIterator) it).nextInt());
            Object[] objArr = 0;
            Object[] objArr2 = 0;
            if (obj instanceof JSONObject) {
                JSONObject jSONObject = (JSONObject) obj;
                String string = jSONObject.getString("input");
                Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
                String optString = jSONObject.optString("expect");
                Intrinsics.checkNotNull(optString);
                ussdStep = new UssdStep(string, StringsKt.isBlank(optString) ? null : optString);
            } else {
                ussdStep = new UssdStep(obj.toString(), objArr2 == true ? 1 : 0, 2, objArr == true ? 1 : 0);
            }
            arrayList.add(ussdStep);
        }
        return arrayList;
    }
}
