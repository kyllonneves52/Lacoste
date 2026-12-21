package expo.modules.mozussd;

import kotlin.Metadata;
import kotlin.collections.SetsKt;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0003\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u001d\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\b\u0010\b\u001a\u0004\u0018\u00010\u0005¢\u0006\u0002\u0010\t¨\u0006\n"}, d2 = {"Lexpo/modules/mozussd/UssdResultDeliveryPolicy;", "", "<init>", "()V", "terminal", "", "state", "", "resultReady", "(Ljava/lang/String;Ljava/lang/Boolean;)Z", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdResultDeliveryPolicy {
    public static final UssdResultDeliveryPolicy INSTANCE = new UssdResultDeliveryPolicy();

    private UssdResultDeliveryPolicy() {
    }

    public final boolean terminal(String state, Boolean resultReady) {
        Intrinsics.checkNotNullParameter(state, "state");
        return new java.util.HashSet<>(java.util.Arrays.asList("COMPLETED", "SUCCESS", "FAILED", "UNKNOWN", "CANCELLED")).contains(state) && !Intrinsics.areEqual((Object) resultReady, (Object) false);
    }
}
