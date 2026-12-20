package expo.modules.mozussd;

import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import expo.modules.interfaces.permissions.PermissionsResponse;
import java.util.List;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.RegexOption;
import kotlin.text.StringsKt;

/* compiled from: ReceiptSpeechPolicy.kt */
@Metadata(d1 = {"\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010 \n\u0002\b\u0007\n\u0002\u0010\b\n\u0002\b\u0002\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007J3\u0010\f\u001a\u0004\u0018\u00010\u00072\u0006\u0010\r\u001a\u00020\u00072\u0006\u0010\u000e\u001a\u00020\u00072\b\b\u0002\u0010\u000f\u001a\u00020\u00072\n\b\u0002\u0010\u0010\u001a\u0004\u0018\u00010\u0011¢\u0006\u0002\u0010\u0012R\u0017\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00070\t¢\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000b¨\u0006\u0013"}, d2 = {"Lexpo/modules/mozussd/ReceiptSpeechPolicy;", "", "<init>", "()V", "simLimitReached", "", "content", "", "languageTags", "", "getLanguageTags", "()Ljava/util/List;", ReactTextInputShadowNode.PROP_TEXT, "event", "name", PermissionsResponse.STATUS_KEY, "sim", "", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Integer;)Ljava/lang/String;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class ReceiptSpeechPolicy {
    public static final ReceiptSpeechPolicy INSTANCE = new ReceiptSpeechPolicy();
    private static final List<String> languageTags = CollectionsKt.listOf((Object[]) new String[]{"pt-BR", "pt-PT"});

    private ReceiptSpeechPolicy() {
    }

    public final boolean simLimitReached(String content) {
        Intrinsics.checkNotNullParameter(content, "content");
        String normalized = UssdFlowPolicyKt.normalized(content);
        if (StringsKt.contains$default(normalized, "tempo limite", false, 2, (Object) null) || StringsKt.contains$default(normalized, "limite de tempo", false, 2, (Object) null) || new Regex("\\b(?:nao|ainda nao)\\s+(?:foi\\s+)?(?:atingiu|atingido|alcancou|alcancado|excedeu|excedido)").containsMatchIn(normalized)) {
            return false;
        }
        return new Regex("\\blimite\\b.{0,90}\\b(?:atingid[oa]|excedid[oa]|alcancad[oa]|ultrapassad[oa])\\b|\\b(?:atingiu|excedeu|alcancou|ultrapassou)\\b.{0,90}\\blimite\\b|\\blimit\\b.{0,35}\\b(?:reached|exceeded)\\b", RegexOption.DOT_MATCHES_ALL).containsMatchIn(normalized);
    }

    public final List<String> getLanguageTags() {
        return languageTags;
    }

    public static /* synthetic */ String text$default(ReceiptSpeechPolicy receiptSpeechPolicy, String str, String str2, String str3, Integer num, int i, Object obj) {
        if ((i & 4) != 0) {
            str3 = "";
        }
        if ((i & 8) != 0) {
            num = null;
        }
        return receiptSpeechPolicy.text(str, str2, str3, num);
    }

    public final String text(String event, String name, String status, Integer sim) {
        Intrinsics.checkNotNullParameter(event, "event");
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(status, "status");
        if (Intrinsics.areEqual(event, "SIM_LIMIT")) {
            if (CollectionsKt.contains(CollectionsKt.listOf((Object[]) new Integer[]{1, 2}), sim)) {
                return "SIM " + sim + ": limite atingido. Troque o cartão.";
            }
            return null;
        }
        if (Intrinsics.areEqual(event, "SIM_CHANGED")) {
            if (CollectionsKt.contains(CollectionsKt.listOf((Object[]) new Integer[]{1, 2}), sim)) {
                return "Cartão SIM " + sim + " atualizado. Verifique o novo cartão no painel.";
            }
            return null;
        }
        String take = StringsKt.take(StringsKt.trim(new Regex("\\s+").replace(new Regex("[\\p{Cntrl}]").replace(name, " "), " ")).toString(), 120);
        if (StringsKt.isBlank(take)) {
            return null;
        }
        if (Intrinsics.areEqual(event, "PAYMENT")) {
            return "Pagamento efetuado por " + take + ".";
        }
        if (Intrinsics.areEqual(event, "COMPLETED") && Intrinsics.areEqual(status, "CONCLUIDO")) {
            return "Transferência concluída para " + take + ".";
        }
        return null;
    }
}
