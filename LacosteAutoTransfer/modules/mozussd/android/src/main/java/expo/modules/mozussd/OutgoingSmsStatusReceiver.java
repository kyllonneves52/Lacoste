package expo.modules.mozussd;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: OutgoingSmsAgent.kt */
@Metadata(d1 = {"\u0000\u001e\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\tH\u0016¨\u0006\n"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsStatusReceiver;", "Landroid/content/BroadcastReceiver;", "<init>", "()V", "onReceive", "", "context", "Landroid/content/Context;", "intent", "Landroid/content/Intent;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class OutgoingSmsStatusReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(intent, "intent");
        if (Intrinsics.areEqual(intent.getAction(), "expo.modules.mozussd.OUTGOING_SMS_SENT")) {
            OutgoingSmsStore outgoingSmsStore = OutgoingSmsStore.INSTANCE.get(context);
            long longExtra = intent.getLongExtra("sms_id", -1L);
            String stringExtra = intent.getStringExtra("attempt");
            if (stringExtra == null) {
                return;
            }
            outgoingSmsStore.callback(longExtra, stringExtra, intent.getIntExtra("part", -1), getResultCode());
            AutomationService.INSTANCE.reconcile(context);
            OutgoingSmsJob.INSTANCE.schedule(context);
        }
        } catch (Exception ignored) {}
    }
}
