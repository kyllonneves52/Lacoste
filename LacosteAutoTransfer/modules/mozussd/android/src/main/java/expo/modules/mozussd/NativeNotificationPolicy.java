package expo.modules.mozussd;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: NativeNotificationPolicy.kt */
@Metadata(d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\t\n\u0002\b\u0004\n\u0002\u0010\u000e\n\u0002\b\u0004\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003JF\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\u00072\u0006\u0010\t\u001a\u00020\u00072\u0006\u0010\n\u001a\u00020\u00072\u0006\u0010\u000b\u001a\u00020\f2\u0006\u0010\r\u001a\u00020\u00052\u0006\u0010\u000e\u001a\u00020\u00052\u0006\u0010\u000f\u001a\u00020\u0005¨\u0006\u0010"}, d2 = {"Lexpo/modules/mozussd/NativeNotificationPolicy;", "", "<init>", "()V", "permits", "", "account", "", "owner", "id", "cursor", "type", "", "enabled", "sales", "changes", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class NativeNotificationPolicy {
    public static final NativeNotificationPolicy INSTANCE = new NativeNotificationPolicy();

    private NativeNotificationPolicy() {
    }

    public final boolean permits(long account, long owner, long id, long cursor, String type, boolean enabled, boolean sales, boolean changes) {
        Intrinsics.checkNotNullParameter(type, "type");
        if (account > 0 && account == owner && id > cursor && enabled) {
            if (!Intrinsics.areEqual(type, "TRANSFER_COMPLETED")) {
                sales = Intrinsics.areEqual(type, "SIM_CHANGED") ? changes : false;
            }
            if (sales) {
                return true;
            }
        }
        return false;
    }
}
