package expo.modules.mozussd;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\n\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001B\u001b\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u0003¢\u0006\u0004\b\u0005\u0010\u0006J\t\u0010\n\u001a\u00020\u0003HÆ\u0003J\u000b\u0010\u000b\u001a\u0004\u0018\u00010\u0003HÆ\u0003J\u001f\u0010\f\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u0003HÆ\u0001J\u0013\u0010\r\u001a\u00020\u000e2\b\u0010\u000f\u001a\u0004\u0018\u00010\u0001HÖ\u0003J\t\u0010\u0010\u001a\u00020\u0011HÖ\u0001J\t\u0010\u0012\u001a\u00020\u0003HÖ\u0001R\u0011\u0010\u0002\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\bR\u0013\u0010\u0004\u001a\u0004\u0018\u00010\u0003¢\u0006\b\n\u0000\u001a\u0004\b\t\u0010\b¨\u0006\u0013"}, d2 = {"Lexpo/modules/mozussd/UssdStep;", "", "input", "", "expect", "<init>", "(Ljava/lang/String;Ljava/lang/String;)V", "getInput", "()Ljava/lang/String;", "getExpect", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final /* data */ class UssdStep {
    private final String expect;
    private final String input;

    public static /* synthetic */ UssdStep copy$default(UssdStep ussdStep, String str, String str2, int i, Object obj) {
        if ((i & 1) != 0) {
            str = ussdStep.input;
        }
        if ((i & 2) != 0) {
            str2 = ussdStep.expect;
        }
        return ussdStep.copy(str, str2);
    }

    /* renamed from: component1, reason: from getter */
    public final String getInput() {
        return this.input;
    }

    /* renamed from: component2, reason: from getter */
    public final String getExpect() {
        return this.expect;
    }

    public final UssdStep copy(String input, String expect) {
        Intrinsics.checkNotNullParameter(input, "input");
        return new UssdStep(input, expect);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UssdStep)) {
            return false;
        }
        UssdStep ussdStep = (UssdStep) other;
        return Intrinsics.areEqual(this.input, ussdStep.input) && Intrinsics.areEqual(this.expect, ussdStep.expect);
    }

    public int hashCode() {
        int hashCode = this.input.hashCode() * 31;
        String str = this.expect;
        return hashCode + (str == null ? 0 : str.hashCode());
    }

    public String toString() {
        return "UssdStep(input=" + this.input + ", expect=" + this.expect + ")";
    }

    public UssdStep(String input, String str) {
        Intrinsics.checkNotNullParameter(input, "input");
        this.input = input;
        this.expect = str;
    }

    public /* synthetic */ UssdStep(String str, String str2, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, (i & 2) != 0 ? null : str2);
    }

    public final String getExpect() {
        return this.expect;
    }

    public final String getInput() {
        return this.input;
    }
}
