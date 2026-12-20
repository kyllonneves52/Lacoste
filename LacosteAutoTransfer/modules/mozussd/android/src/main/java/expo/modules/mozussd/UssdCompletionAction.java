package expo.modules.mozussd;

import kotlin.Metadata;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;

/* JADX WARN: Failed to restore enum class, 'enum' modifier and super class removed */
/* JADX WARN: Unknown enum class pattern. Please report as an issue! */
/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000\f\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0002\b\u0006\b\u0086\u0081\u0002\u0018\u00002\b\u0012\u0004\u0012\u00020\u00000\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003j\u0002\b\u0004j\u0002\b\u0005j\u0002\b\u0006¨\u0006\u0007"}, d2 = {"Lexpo/modules/mozussd/UssdCompletionAction;", "", "<init>", "(Ljava/lang/String;I)V", "WAIT", "RECORD_ONLY", "DISMISS", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdCompletionAction {
    private static final /* synthetic */ EnumEntries $ENTRIES;
    private static final /* synthetic */ UssdCompletionAction[] $VALUES;
    public static final UssdCompletionAction WAIT = new UssdCompletionAction("WAIT", 0);
    public static final UssdCompletionAction RECORD_ONLY = new UssdCompletionAction("RECORD_ONLY", 1);
    public static final UssdCompletionAction DISMISS = new UssdCompletionAction("DISMISS", 2);

    private static final /* synthetic */ UssdCompletionAction[] $values() {
        return new UssdCompletionAction[]{WAIT, RECORD_ONLY, DISMISS};
    }

    public static EnumEntries<UssdCompletionAction> getEntries() {
        return $ENTRIES;
    }

    static {
        UssdCompletionAction[] $values = $values();
        $VALUES = $values;
        $ENTRIES = EnumEntriesKt.enumEntries($values);
    }

    private UssdCompletionAction(String str, int i) {
    }

    public static UssdCompletionAction valueOf(String str) {
        return (UssdCompletionAction) Enum.valueOf(UssdCompletionAction.class, str);
    }

    public static UssdCompletionAction[] values() {
        return (UssdCompletionAction[]) $VALUES.clone();
    }
}
