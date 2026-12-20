package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.ClosedRange;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.sequences.SequencesKt;
import kotlin.text.MatchResult;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

/* compiled from: ClientesMbTransferPolicy.kt */
@Metadata(d1 = {"\u0000T\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\t\n\u0002\b\u0005\n\u0002\u0010\u0006\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0006\n\u0002\u0010\u000b\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0002\b\u0014\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u001f\u0010\n\u001a\u0004\u0018\u00010\u000b2\u0006\u0010\f\u001a\u00020\r2\u0006\u0010\u000e\u001a\u00020\rH\u0002¢\u0006\u0002\u0010\u000fJ\u0015\u0010\u0010\u001a\u0004\u0018\u00010\u000b2\u0006\u0010\f\u001a\u00020\r¢\u0006\u0002\u0010\u0011J\u0015\u0010\u0012\u001a\u0004\u0018\u00010\u000b2\u0006\u0010\f\u001a\u00020\r¢\u0006\u0002\u0010\u0011J\u001e\u0010\u0013\u001a\u00020\u00142\u0006\u0010\f\u001a\u00020\r2\u0006\u0010\u0015\u001a\u00020\u00052\u0006\u0010\u0016\u001a\u00020\rJ\u0016\u0010\u001a\u001a\u00020\u001b2\u0006\u0010\f\u001a\u00020\r2\u0006\u0010\u001c\u001a\u00020\u0014J$\u0010\u001d\u001a\b\u0012\u0004\u0012\u00020\u001f0\u001e2\u0006\u0010\u0015\u001a\u00020\r2\u0006\u0010\u0016\u001a\u00020\r2\u0006\u0010 \u001a\u00020!J\u0016\u0010\"\u001a\u00020\u00142\u0006\u0010#\u001a\u00020\u00142\u0006\u0010$\u001a\u00020\u001bJ\u0016\u0010&\u001a\u00020\u00142\u0006\u0010'\u001a\u00020(2\u0006\u0010)\u001a\u00020\rJ&\u0010*\u001a\u00020\u00142\u0006\u0010+\u001a\u00020\u00052\u0006\u0010,\u001a\u00020\u00052\u0006\u0010-\u001a\u00020\u00142\u0006\u0010.\u001a\u00020\u0014J\u0016\u0010/\u001a\u00020\u00142\u0006\u00100\u001a\u00020\u00142\u0006\u00101\u001a\u00020\u0014J&\u00102\u001a\u00020\u00142\u0006\u00103\u001a\u00020\r2\u0006\u00104\u001a\u00020\u00142\u0006\u00105\u001a\u00020\u00142\u0006\u00106\u001a\u00020\u0014J.\u00107\u001a\u00020\u00142\u0006\u00103\u001a\u00020\r2\u0006\u00108\u001a\u00020\u00142\u0006\u00109\u001a\u00020\u00142\u0006\u0010:\u001a\u00020!2\u0006\u0010;\u001a\u00020\rR\u000e\u0010\u0004\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\u0017\u001a\u00020\u0018X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0019\u001a\u00020\u0018X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010%\u001a\u00020\u0018X\u0082\u0004¢\u0006\u0002\n\u0000¨\u0006<"}, d2 = {"Lexpo/modules/mozussd/ClientesMbTransferPolicy;", "", "<init>", "()V", "STEP_TIMEOUT_MS", "", "CARRIER_TIMEOUT_MS", "SESSION_TIMEOUT_MS", "CLEANUP_TIMEOUT_MS", "WORKFLOW_TIMEOUT_MS", "readLine", "", "content", "", "label", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Double;", "initialBalance", "(Ljava/lang/String;)Ljava/lang/Double;", "finalBalance", "messageMatches", "", "mb", "number", "transferSuccess", "Lkotlin/text/Regex;", "negative", "carrierOutcome", "Lexpo/modules/mozussd/CarrierOutcome;", "finalWindow", "steps", "", "Lexpo/modules/mozussd/UssdStep;", "sim", "", "waitForFinal", "readOnly", "outcome", "waitingForCarrier", "isTransferResponse", "current", "Lexpo/modules/mozussd/UssdPopup;", "sentFingerprint", "shouldPoll", "now", "last", "ready", "wakePending", "canFinishAfterAbsence", "requireCarrierFinal", "carrierFinalSeen", "confirmed", "state", "operatorConfirmed", "popupClosed", "resultReady", "canRetryTransfer", "possibleRecipient", "closed", "attempts", "reason", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class ClientesMbTransferPolicy {
    public static final long CARRIER_TIMEOUT_MS = 60000;
    public static final long CLEANUP_TIMEOUT_MS = 10000;
    public static final long SESSION_TIMEOUT_MS = 150000;
    public static final long STEP_TIMEOUT_MS = 30000;
    public static final long WORKFLOW_TIMEOUT_MS = 240000;
    public static final ClientesMbTransferPolicy INSTANCE = new ClientesMbTransferPolicy();
    private static final Regex transferSuccess = new Regex("(?:transferiste|transferiu|transferid[oa]|transferencia).{0,100}com sucesso");
    private static final Regex negative = new Regex("nao|\\bsem\\b|insuficiente|invalido|falhou|recusad|rejeitad|cancelad|aguarde|aguardar|processa|pendente|recebera|sera|\\bse\\b|\\bcaso\\b|\\bquando\\b");
    private static final Regex waitingForCarrier = new Regex("aguarde|a aguardar|a processar|em processamento|a ser processad|esta a processar|em curso|please wait|pending|processing|awaiting|being processed");

    public final boolean canFinishAfterAbsence(boolean requireCarrierFinal, boolean carrierFinalSeen) {
        return !requireCarrierFinal || carrierFinalSeen;
    }

    public final boolean shouldPoll(long now, long last, boolean ready, boolean wakePending) {
        if (now - last < STEP_TIMEOUT_MS) {
            return ready && wakePending;
        }
        return true;
    }

    public final boolean waitForFinal(boolean readOnly, CarrierOutcome outcome) {
        Intrinsics.checkNotNullParameter(outcome, "outcome");
        return !readOnly;
    }

    private ClientesMbTransferPolicy() {
    }

    private final Double readLine(String content, String label) {
        List list = SequencesKt.toList(Regex.findAll$default(new Regex("(?im)^\\s*" + label + "\\s*:\\s*([0-9]+(?:[ .,\\u00a0][0-9]+)*)\\s*MB\\b"), content, 0, 2, (Object) null));
        if (list.size() != 1) {
            return null;
        }
        String replace = new Regex("[ \\u00a0]").replace(StringsKt.trim((String) ((MatchResult) CollectionsKt.single(list)).getGroupValues().get(1)).toString(), "");
        Double doubleOrNull = StringsKt.toDoubleOrNull(new Regex("[0-9]{1,3}(?:[.,][0-9]{3})+").matches(replace) ? StringsKt.replace$default(StringsKt.replace$default(replace, ".", "", false, 4, (Object) null), ",", "", false, 4, (Object) null) : StringsKt.replace$default(replace, ',', '.', false, 4, (Object) null));
        if (doubleOrNull != null) {
            double doubleValue = doubleOrNull.doubleValue();
            if (Math.abs(doubleValue) <= Double.MAX_VALUE && doubleValue >= 0.0d && doubleValue <= 1.0E8d) {
                return doubleOrNull;
            }
        }
        return null;
    }

    public final Double initialBalance(String content) {
        Intrinsics.checkNotNullParameter(content, "content");
        return readLine(content, "Saldo de dados");
    }

    public final Double finalBalance(String content) {
        Intrinsics.checkNotNullParameter(content, "content");
        return readLine(content, "Internet");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Long messageMatches$lambda$1(MatchResult it) {
        Intrinsics.checkNotNullParameter(it, "it");
        return StringsKt.toLongOrNull((String) it.getGroupValues().get(1));
    }

    public final boolean messageMatches(String content, long mb, String number) {
        Intrinsics.checkNotNullParameter(content, "content");
        Intrinsics.checkNotNullParameter(number, "number");
        List list = SequencesKt.toList(SequencesKt.map(Regex.findAll$default(new Regex("\\b([0-9]+)\\s*mb\\b"), UssdFlowPolicyKt.normalized(content), 0, 2, (Object) null), new Function1() { // from class: expo.modules.mozussd.ClientesMbTransferPolicy$$ExternalSyntheticLambda0
            @Override // kotlin.jvm.functions.Function1
            public final Object invoke(Object obj) {
                Long messageMatches$lambda$1;
                messageMatches$lambda$1 = ClientesMbTransferPolicy.messageMatches$lambda$1((MatchResult) obj);
                return messageMatches$lambda$1;
            }
        }));
        List list2 = SequencesKt.toList(SequencesKt.map(Regex.findAll$default(new Regex("(?<![0-9])(?:\\+?258)?(8[2-7][0-9]{7})(?![0-9])"), content, 0, 2, (Object) null), new Function1() { // from class: expo.modules.mozussd.ClientesMbTransferPolicy$$ExternalSyntheticLambda1
            @Override // kotlin.jvm.functions.Function1
            public final Object invoke(Object obj) {
                String messageMatches$lambda$2;
                messageMatches$lambda$2 = ClientesMbTransferPolicy.messageMatches$lambda$2((MatchResult) obj);
                return messageMatches$lambda$2;
            }
        }));
        String removePrefix = StringsKt.removePrefix(StringsKt.removePrefix(number, "+"), "258");
        List<Long> list3 = list;
        if (!(list3 instanceof Collection) || !list3.isEmpty()) {
            for (Long l : list3) {
                if (l == null || l.longValue() != mb) {
                    break;
                }
            }
        }
        List list4 = list2;
        if ((list4 instanceof Collection) && list4.isEmpty()) {
            return true;
        }
        Iterator it = list4.iterator();
        while (it.hasNext()) {
            if (!Intrinsics.areEqual((String) it.next(), removePrefix)) {
                return false;
            }
        }
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final String messageMatches$lambda$2(MatchResult it) {
        Intrinsics.checkNotNullParameter(it, "it");
        return (String) it.getGroupValues().get(1);
    }

    public final CarrierOutcome carrierOutcome(String content, boolean finalWindow) {
        Intrinsics.checkNotNullParameter(content, "content");
        CarrierOutcome classify = UssdCarrierConfirmation.INSTANCE.classify(content, finalWindow);
        if (classify == CarrierOutcome.UNCONFIRMED && finalWindow) {
            String normalized = UssdFlowPolicyKt.normalized(content);
            if (!negative.containsMatchIn(normalized) && transferSuccess.containsMatchIn(normalized)) {
                return CarrierOutcome.CONFIRMED;
            }
        }
        return classify;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public final List<UssdStep> steps(String mb, String number, int sim) {
        Intrinsics.checkNotNullParameter(mb, "mb");
        Intrinsics.checkNotNullParameter(number, "number");
        Long longOrNull = StringsKt.toLongOrNull(mb);
        if (longOrNull == null || !RangesKt.intRangeContains((ClosedRange<Integer>) new IntRange(1, 500000), longOrNull.longValue()) || 1 > sim || sim >= 3) {
            throw new IllegalArgumentException("Quantidade de MB ou SIM inválido no recibo".toString());
        }
        String removePrefix = StringsKt.removePrefix(new Regex("[\\s()+-]").replace(number, ""), "258");
        if (!new Regex("8[2-7][0-9]{7}").matches(removePrefix)) {
            throw new IllegalArgumentException("Número de destino inválido no recibo".toString());
        }
        int i = 2;
        List listOf = CollectionsKt.listOf((Object[]) new String[]{"8", "2", longOrNull.toString(), removePrefix});
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(listOf, 10));
        Iterator it = listOf.iterator();
        while (it.hasNext()) {
            arrayList.add(new UssdStep((String) it.next(), null, i, 0 == true ? 1 : 0));
        }
        return arrayList;
    }

    public final boolean isTransferResponse(UssdPopup current, String sentFingerprint) {
        Intrinsics.checkNotNullParameter(current, "current");
        Intrinsics.checkNotNullParameter(sentFingerprint, "sentFingerprint");
        return (current.getBusy() || StringsKt.isBlank(current.getContent()) || Intrinsics.areEqual(current.getFingerprint(), sentFingerprint) || waitingForCarrier.containsMatchIn(current.getFingerprint())) ? false : true;
    }

    public final boolean confirmed(String state, boolean operatorConfirmed, boolean popupClosed, boolean resultReady) {
        Intrinsics.checkNotNullParameter(state, "state");
        return Intrinsics.areEqual(state, "SUCCESS") && operatorConfirmed && popupClosed && resultReady;
    }

    public final boolean canRetryTransfer(String state, boolean possibleRecipient, boolean closed, int attempts, String reason) {
        Intrinsics.checkNotNullParameter(state, "state");
        Intrinsics.checkNotNullParameter(reason, "reason");
        return !possibleRecipient && closed && attempts < 2 && Intrinsics.areEqual(state, "FAILED") && StringsKt.startsWith$default(reason, "TIMEOUT", false, 2, (Object) null);
    }
}
