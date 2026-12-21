package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Map;
import kotlin.Metadata;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import org.json.JSONObject;

/* compiled from: ReceiptVoiceSettings.kt */
@Metadata(d1 = {"\u0000,\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0002\b\u0003\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0004\u001a\n \u0006*\u0004\u0018\u00010\u00050\u00052\u0006\u0010\u0007\u001a\u00020\bH\u0002J\u000e\u0010\t\u001a\u00020\n2\u0006\u0010\u0007\u001a\u00020\bJ\u001a\u0010\u000b\u001a\u000e\u0012\u0004\u0012\u00020\r\u0012\u0004\u0012\u00020\u00010\f2\u0006\u0010\u0007\u001a\u00020\bJ\"\u0010\u000e\u001a\u000e\u0012\u0004\u0012\u00020\r\u0012\u0004\u0012\u00020\u00010\f2\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\u000f\u001a\u00020\n¨\u0006\u0010"}, d2 = {"Lexpo/modules/mozussd/ReceiptVoiceSettings;", "", "<init>", "()V", "prefs", "Landroid/content/SharedPreferences;", "kotlin.jvm.PlatformType", "c", "Landroid/content/Context;", "raw", "Lorg/json/JSONObject;", "view", "", "", "configure", "input", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class ReceiptVoiceSettings {
    public static final ReceiptVoiceSettings INSTANCE = new ReceiptVoiceSettings();

    private ReceiptVoiceSettings() {
    }

    private final SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("mozusd.clientesmb.v1", 0);
    }

    public final JSONObject raw(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        return new JSONObject(prefs(c).getString("voiceSettings", "{}"));
    }

    public final Map<String, Object> view(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        JSONObject raw = raw(c);
        return MapsKt.mapOf(TuplesKt.to("enabled", Boolean.valueOf(raw.optBoolean("enabled", true))), TuplesKt.to("language", raw.optString("language", "pt-BR")), TuplesKt.to("rate", Double.valueOf(raw.optDouble("rate", 1.0d))), TuplesKt.to("pitch", Double.valueOf(raw.optDouble("pitch", 1.0d))), TuplesKt.to("volume", Double.valueOf(raw.optDouble("volume", 1.0d))));
    }

    public final Map<String, Object> configure(Context c, JSONObject input) {
        Intrinsics.checkNotNullParameter(c, "c");
        Intrinsics.checkNotNullParameter(input, "input");
        JSONObject put = new JSONObject().put("enabled", input.optBoolean("enabled", true));
        String optString = input.optString("language", "pt-BR");
        if (!ReceiptSpeechPolicy.INSTANCE.getLanguageTags().contains(optString)) {
            optString = null;
        }
        JSONObject put2 = put.put("language", optString != null ? optString : "pt-BR");
        for (String str : java.util.Arrays.asList("rate", "pitch", "volume")) {
            double optDouble = input.optDouble(str, 1.0d);
            double r4 = 1.0d;
            if (Math.abs(optDouble) <= Double.MAX_VALUE) {
                r4 = RangesKt.coerceIn(optDouble, Intrinsics.areEqual(str, "volume") ? 0.0d : 0.5d, Intrinsics.areEqual(str, "volume") ? 1.0d : 2.0d);
            }
            put2.put(str, r4);
        }
        prefs(c).edit().putString("voiceSettings", put2.toString()).commit();
        ReceiptSpeech.INSTANCE.settingsChanged();
        return view(c);
    }
}
