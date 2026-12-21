package expo.modules.mozussd;

import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.sequences.SequencesKt;
import kotlin.text.MatchResult;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

/* compiled from: PackageFlowPolicy.kt */
@Metadata(d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u0006\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0010\u000b\n\u0002\b\t\n\u0002\u0010\t\n\u0002\b\u0002\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J%\u0010\u0004\u001a\u0004\u0018\u00010\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\u00072\u0006\u0010\t\u001a\u00020\u0007¢\u0006\u0002\u0010\nJ[\u0010\u000b\u001a\u00020\f2\b\u0010\r\u001a\u0004\u0018\u00010\u00052\b\u0010\u000e\u001a\u0004\u0018\u00010\u00052\u0006\u0010\u000f\u001a\u00020\u00072\b\u0010\u0010\u001a\u0004\u0018\u00010\u00052\u0006\u0010\u0011\u001a\u00020\f2\u0006\u0010\u0012\u001a\u00020\u00072\u0006\u0010\u0013\u001a\u00020\u00072\u0006\u0010\u0014\u001a\u00020\u00072\b\b\u0002\u0010\u0015\u001a\u00020\u0016¢\u0006\u0002\u0010\u0017¨\u0006\u0018"}, d2 = {"Lexpo/modules/mozussd/PackageFlowPolicy;", "", "<init>", "()V", "readBalance", "", ReactTextInputShadowNode.PROP_TEXT, "", "label", "unit", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Double;", "result", "", "initial", "final", "direction", "expected", "confirmed", "successText", "message", "number", "mb", "", "(Ljava/lang/Double;Ljava/lang/Double;Ljava/lang/String;Ljava/lang/Double;ZLjava/lang/String;Ljava/lang/String;Ljava/lang/String;J)Z", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class PackageFlowPolicy {
    public static final PackageFlowPolicy INSTANCE = new PackageFlowPolicy();

    private PackageFlowPolicy() {
    }

    public final Double readBalance(String text, String label, String unit) {
        Intrinsics.checkNotNullParameter(text, "text");
        Intrinsics.checkNotNullParameter(label, "label");
        Intrinsics.checkNotNullParameter(unit, "unit");
        if (CollectionsKt.listOf((Object[]) new String[]{"MB", "MT"}).contains(unit) && !StringsKt.isBlank(label)) {
            List list = SequencesKt.toList(Regex.findAll$default(new Regex("(?im)^\\s*" + Regex.Companion.escape(label) + "\\s*:\\s*([0-9]+(?:[ .,\\u00a0][0-9]+)*)\\s*" + unit + "\\b"), text, 0, 2, (Object) null));
            if (list.size() != 1) {
                return null;
            }
            String replace = new Regex("[ \\u00a0]").replace((CharSequence) ((MatchResult) CollectionsKt.single(list)).getGroupValues().get(1), "");
            Double doubleOrNull = StringsKt.toDoubleOrNull((Intrinsics.areEqual(unit, "MB") && new Regex("[0-9]{1,3}(?:[.,][0-9]{3})+").matches(replace)) ? StringsKt.replace$default(StringsKt.replace$default(replace, ".", "", false, 4, (Object) null), ",", "", false, 4, (Object) null) : StringsKt.replace$default(replace, ',', '.', false, 4, (Object) null));
            if (doubleOrNull != null) {
                double doubleValue = doubleOrNull.doubleValue();
                if (Math.abs(doubleValue) <= Double.MAX_VALUE && 0.0d <= doubleValue && doubleValue <= 1.0E8d) {
                    return doubleOrNull;
                }
            }
        }
        return null;
    }

    public final boolean result(Double initial, Double r13, String direction, Double expected, boolean confirmed, String successText, String message, String number, long mb) {
        double doubleValue;
        double doubleValue2;
        Intrinsics.checkNotNullParameter(direction, "direction");
        Intrinsics.checkNotNullParameter(successText, "successText");
        Intrinsics.checkNotNullParameter(message, "message");
        Intrinsics.checkNotNullParameter(number, "number");
        if (initial != null && r13 != null && initial.doubleValue() >= 0.0d && r13.doubleValue() >= 0.0d) {
            if (Intrinsics.areEqual(direction, "decrease")) {
                doubleValue = initial.doubleValue();
                doubleValue2 = r13.doubleValue();
            } else {
                doubleValue = r13.doubleValue();
                doubleValue2 = initial.doubleValue();
            }
            double d = doubleValue - doubleValue2;
            if (Math.abs(d) <= Double.MAX_VALUE && d > 0.0d) {
                String removePrefix = StringsKt.removePrefix(StringsKt.removePrefix(number, "+"), "258");
                List list = SequencesKt.toList(SequencesKt.map(Regex.findAll$default(new Regex("(?<![0-9])(?:\\+?258)?(8[2-7][0-9]{7})(?![0-9])"), message, 0, 2, (Object) null), new Function1() { // from class: expo.modules.mozussd.PackageFlowPolicy$$ExternalSyntheticLambda0
                    @Override // kotlin.jvm.functions.Function1
                    public final Object invoke(Object obj) {
                        String result$lambda$1;
                        result$lambda$1 = PackageFlowPolicy.result$lambda$1((MatchResult) obj);
                        return result$lambda$1;
                    }
                }));
                if (!(list instanceof Collection) || !list.isEmpty()) {
                    Iterator it = list.iterator();
                    while (it.hasNext()) {
                        if (!Intrinsics.areEqual((String) it.next(), removePrefix)) {
                            return false;
                        }
                    }
                }
                if (mb > 0) {
                    Iterator it2 = Regex.findAll$default(new Regex("\\b([0-9]+)\\s*mb\\b"), new Regex("\\b(?:minimo|maximo)(?:\\s+de)?\\s*[:=]?\\s*\\d+\\s*mb\\b").replace(UssdFlowPolicyKt.normalized(message), ""), 0, 2, (Object) null).iterator();
                    while (it2.hasNext()) {
                        Long longOrNull = StringsKt.toLongOrNull((String) ((MatchResult) it2.next()).getGroupValues().get(1));
                        if (longOrNull == null || longOrNull.longValue() != mb) {
                            return false;
                        }
                    }
                }
                if (expected != null) {
                    return Math.abs(d - expected.doubleValue()) < 1.0E-6d;
                }
                String normalized = UssdFlowPolicyKt.normalized(message);
                if (!new Regex("nao|insuficiente|invalido|falhou|recusad|rejeitad|cancelad|aguarde|pendente|processa|sera|recebera").containsMatchIn(normalized) && ((confirmed && new Regex("\\bsucesso\\b|successfully").containsMatchIn(normalized)) || (!StringsKt.isBlank(successText) && StringsKt.contains$default(normalized, UssdFlowPolicyKt.normalized(successText), false, 2, (Object) null)))) {
                    return true;
                }
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final String result$lambda$1(MatchResult it) {
        Intrinsics.checkNotNullParameter(it, "it");
        return (String) it.getGroupValues().get(1);
    }
}
