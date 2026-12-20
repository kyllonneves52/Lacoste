package expo.modules.mozussd;

import java.util.LinkedHashSet;
import java.util.Set;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u00006\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010#\n\u0002\u0010\b\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\t\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0006\u0010\u000e\u001a\u00020\u000fJ\u000e\u0010\u0010\u001a\u00020\f2\u0006\u0010\u0011\u001a\u00020\u0012J\u000e\u0010\u0013\u001a\u00020\f2\u0006\u0010\u0011\u001a\u00020\u0012J\u000e\u0010\u0014\u001a\u00020\u000f2\u0006\u0010\u0011\u001a\u00020\u0012J\u000e\u0010\u0015\u001a\u00020\u000f2\u0006\u0010\u0011\u001a\u00020\u0012J\u000e\u0010\u0016\u001a\u00020\u000f2\u0006\u0010\u0011\u001a\u00020\u0012J\u000e\u0010\u0017\u001a\u00020\u000f2\u0006\u0010\u0018\u001a\u00020\u0006J\u000e\u0010\u0019\u001a\u00020\f2\u0006\u0010\u001a\u001a\u00020\nR\u0014\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u0012\u0010\u0007\u001a\u0004\u0018\u00010\u0006X\u0082\u000e¢\u0006\u0004\n\u0002\u0010\bR\u0010\u0010\t\u001a\u0004\u0018\u00010\nX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\r\u001a\u0004\u0018\u00010\nX\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006\u001b"}, d2 = {"Lexpo/modules/mozussd/UssdFlowGate;", "", "<init>", "()V", "retiredWindows", "", "", "sentWindow", "Ljava/lang/Integer;", "sentFingerprint", "", "responseBoundary", "", "reservedFingerprint", "reset", "", "canAccept", "popup", "Lexpo/modules/mozussd/UssdPopup;", "reserve", "release", "sent", "unavailable", "removed", "windowId", "carrierError", "prompt", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdFlowGate {
    private String reservedFingerprint;
    private boolean responseBoundary;
    private final Set<Integer> retiredWindows = new LinkedHashSet();
    private String sentFingerprint;
    private Integer sentWindow;

    public final void reset() {
        this.retiredWindows.clear();
        this.sentWindow = null;
        this.sentFingerprint = null;
        this.responseBoundary = false;
        this.reservedFingerprint = null;
    }

    public final boolean canAccept(UssdPopup popup) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        if (this.reservedFingerprint != null || this.retiredWindows.contains(Integer.valueOf(popup.getWindowId()))) {
            return false;
        }
        if (this.sentWindow == null) {
            return true;
        }
        int windowId = popup.getWindowId();
        Integer num = this.sentWindow;
        return num == null || windowId != num.intValue() || !Intrinsics.areEqual(popup.getFingerprint(), this.sentFingerprint) || this.responseBoundary;
    }

    public final boolean reserve(UssdPopup popup) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        if (!canAccept(popup)) {
            return false;
        }
        this.reservedFingerprint = popup.getFingerprint();
        return true;
    }

    public final void release(UssdPopup popup) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        if (Intrinsics.areEqual(this.reservedFingerprint, popup.getFingerprint())) {
            this.reservedFingerprint = null;
        }
    }

    public final void sent(UssdPopup popup) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        Integer num = this.sentWindow;
        if (num != null) {
            if (num.intValue() == popup.getWindowId()) {
                num = null;
            }
            if (num != null) {
                this.retiredWindows.add(Integer.valueOf(num.intValue()));
            }
        }
        this.sentWindow = Integer.valueOf(popup.getWindowId());
        this.sentFingerprint = popup.getFingerprint();
        this.responseBoundary = false;
        this.reservedFingerprint = null;
    }

    public final void unavailable(UssdPopup popup) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        if (this.reservedFingerprint == null) {
            Integer num = this.sentWindow;
            int windowId = popup.getWindowId();
            if (num == null || num.intValue() != windowId || popup.getReady()) {
                return;
            }
            this.responseBoundary = true;
        }
    }

    public final void removed(int windowId) {
        Integer num;
        if (this.reservedFingerprint == null && (num = this.sentWindow) != null && num.intValue() == windowId) {
            this.responseBoundary = true;
        }
    }

    public final boolean carrierError(String prompt) {
        Intrinsics.checkNotNullParameter(prompt, "prompt");
        return new Regex("codigo mmi (invalido|nao valido)|invalid mmi|problema de (ligacao|conexao)|connection problem|sessao (expirou|terminou|expirada)|session (expired|timed out)|ussd (failed|error)|pedido (recusado|rejeitado)|request (failed|rejected)").containsMatchIn(UssdFlowPolicyKt.normalized(prompt));
    }
}
