package expo.modules.mozussd;

import java.util.LinkedHashSet;
import java.util.Set;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010#\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\t\n\u0002\b\n\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\b\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0006\u0010\u0015\u001a\u00020\u0016J \u0010\u0017\u001a\u00020\t2\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u00192\b\b\u0002\u0010\u001b\u001a\u00020\tJ\u0016\u0010\u001c\u001a\u00020\u001d2\u0006\u0010\u001e\u001a\u00020\u001f2\u0006\u0010 \u001a\u00020\tJ\u000e\u0010!\u001a\u00020\u00162\u0006\u0010\u001e\u001a\u00020\u001fJ\u0006\u0010\"\u001a\u00020\u0016J\u0006\u0010#\u001a\u00020\u0016J\u000e\u0010$\u001a\u00020\t2\u0006\u0010%\u001a\u00020\u000bJ\u0006\u0010&\u001a\u00020\u0016R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u000e¢\u0006\u0002\n\u0000R\u0014\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u0007X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\tX\u0082\u000e¢\u0006\u0002\n\u0000R\u0012\u0010\n\u001a\u0004\u0018\u00010\u000bX\u0082\u000e¢\u0006\u0004\n\u0002\u0010\fR\u001e\u0010\u000e\u001a\u00020\t2\u0006\u0010\r\u001a\u00020\t@BX\u0086\u000e¢\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u0010R\u001e\u0010\u0011\u001a\u00020\t2\u0006\u0010\r\u001a\u00020\t@BX\u0086\u000e¢\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u0010R\u001e\u0010\u0013\u001a\u00020\t2\u0006\u0010\r\u001a\u00020\t@BX\u0086\u000e¢\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\u0010¨\u0006'"}, d2 = {"Lexpo/modules/mozussd/UssdCompletionTracker;", "", "<init>", "()V", "recordedMenu", "", "attempted", "", "responseSeen", "", "absentSince", "", "Ljava/lang/Long;", "value", "completed", "getCompleted", "()Z", "watching", "getWatching", "closed", "getClosed", "reset", "", "complete", "sent", "", "total", "queryReceived", "observe", "Lexpo/modules/mozussd/UssdCompletionAction;", "popup", "Lexpo/modules/mozussd/UssdPopup;", "newCycle", "notClicked", "windowRemoved", "present", "absent", "now", "stop", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdCompletionTracker {
    private Long absentSince;
    private boolean closed;
    private boolean completed;
    private boolean responseSeen;
    private boolean watching;
    private String recordedMenu = "";
    private final Set<String> attempted = new LinkedHashSet();

    public final boolean getCompleted() {
        return this.completed;
    }

    public final boolean getWatching() {
        return this.watching;
    }

    public final boolean getClosed() {
        return this.closed;
    }

    public final void reset() {
        this.completed = false;
        this.watching = false;
        this.closed = false;
        this.recordedMenu = "";
        this.attempted.clear();
        this.responseSeen = false;
        this.absentSince = null;
    }

    public static /* synthetic */ boolean complete$default(UssdCompletionTracker ussdCompletionTracker, int i, int i2, boolean z, int i3, Object obj) {
        if ((i3 & 4) != 0) {
            z = false;
        }
        return ussdCompletionTracker.complete(i, i2, z);
    }

    public final boolean complete(int sent, int total, boolean queryReceived) {
        if (this.completed || sent != total) {
            return false;
        }
        if (total == 0 && !queryReceived) {
            return false;
        }
        this.completed = true;
        this.watching = true;
        return true;
    }

    public final UssdCompletionAction observe(UssdPopup popup, boolean newCycle) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        present();
        if (!this.watching || popup.getBusy() || !newCycle) {
            return UssdCompletionAction.WAIT;
        }
        String str = popup.getIdentity() + "|" + popup.getFingerprint();
        this.responseSeen = true;
        String str2 = str + "|" + popup.getClosePath();
        if (popup.getClosePath() != null && this.attempted.add(str2)) {
            return UssdCompletionAction.DISMISS;
        }
        if (popup.getClosePath() != null || Intrinsics.areEqual(this.recordedMenu, str)) {
            return UssdCompletionAction.WAIT;
        }
        this.recordedMenu = str;
        return UssdCompletionAction.RECORD_ONLY;
    }

    public final void notClicked(UssdPopup popup) {
        Intrinsics.checkNotNullParameter(popup, "popup");
        this.attempted.remove(popup.getIdentity() + "|" + popup.getFingerprint() + "|" + popup.getClosePath());
    }

    public final void windowRemoved() {
        if (this.watching) {
            this.responseSeen = true;
        }
    }

    public final void present() {
        this.absentSince = null;
    }

    public final boolean absent(long now) {
        if (!this.watching || !this.responseSeen) {
            return false;
        }
        Long l = this.absentSince;
        if (l == null) {
            this.absentSince = Long.valueOf(now);
            return false;
        }
        if (now - l.longValue() < 250) {
            return false;
        }
        this.closed = true;
        this.watching = false;
        return true;
    }

    public final void stop() {
        this.watching = false;
    }
}
