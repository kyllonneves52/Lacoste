package expo.modules.mozussd;

import kotlin.Metadata;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;

/* JADX WARN: Failed to restore enum class, 'enum' modifier and super class removed */
/* JADX WARN: Unknown enum class pattern. Please report as an issue! */
/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000\f\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0002\b\u0007\b\u0086\u0081\u0002\u0018\u00002\b\u0012\u0004\u0012\u00020\u00000\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003j\u0002\b\u0004j\u0002\b\u0005j\u0002\b\u0006j\u0002\b\u0007¨\u0006\b"}, d2 = {"Lexpo/modules/mozussd/CarrierOutcome;", "", "<init>", "(Ljava/lang/String;I)V", "CONFIRMED", "REJECTED", "PENDING", "UNCONFIRMED", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class CarrierOutcome {
    private static final /* synthetic */ EnumEntries $ENTRIES;
    private static final /* synthetic */ CarrierOutcome[] $VALUES;
    public static final CarrierOutcome CONFIRMED = new CarrierOutcome("CONFIRMED", 0);
    public static final CarrierOutcome REJECTED = new CarrierOutcome("REJECTED", 1);
    public static final CarrierOutcome PENDING = new CarrierOutcome("PENDING", 2);
    public static final CarrierOutcome UNCONFIRMED = new CarrierOutcome("UNCONFIRMED", 3);

    private static final /* synthetic */ CarrierOutcome[] $values() {
        return new CarrierOutcome[]{CONFIRMED, REJECTED, PENDING, UNCONFIRMED};
    }

    public static EnumEntries<CarrierOutcome> getEntries() {
        return $ENTRIES;
    }

    static {
        CarrierOutcome[] $values = $values();
        $VALUES = $values;
        $ENTRIES = EnumEntriesKt.enumEntries($values);
    }

    private CarrierOutcome(String str, int i) {
    }

    public static CarrierOutcome valueOf(String str) {
        return (CarrierOutcome) Enum.valueOf(CarrierOutcome.class, str);
    }

    public static CarrierOutcome[] values() {
        return (CarrierOutcome[]) $VALUES.clone();
    }
}
