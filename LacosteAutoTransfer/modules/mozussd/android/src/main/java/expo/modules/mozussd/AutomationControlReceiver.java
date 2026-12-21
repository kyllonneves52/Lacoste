package expo.modules.mozussd;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: AutomationService.kt */
@Metadata(d1 = {"\u0000\u001e\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\tH\u0016¨\u0006\n"}, d2 = {"Lexpo/modules/mozussd/AutomationControlReceiver;", "Landroid/content/BroadcastReceiver;", "<init>", "()V", "onReceive", "", "context", "Landroid/content/Context;", "intent", "Landroid/content/Intent;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class AutomationControlReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        try {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(intent, "intent");
        String action = intent.getAction();
        if (action != null) {
            int hashCode = action.hashCode();
            if (hashCode == -50778996) {
                if (action.equals("expo.modules.mozussd.PAUSE")) {
                    OutgoingSmsAgent.INSTANCE.pause(context);
                    NativeNotifications.INSTANCE.pause(context);
                    ClientesMbAgent.INSTANCE.pause(context);
                    SmsSettings.INSTANCE.pause(context);
                    return;
                }
                return;
            }
            if (hashCode != 798292259) {
                if (hashCode != 1737074039 || !action.equals("android.intent.action.MY_PACKAGE_REPLACED")) {
                    return;
                }
            } else if (!action.equals("android.intent.action.BOOT_COMPLETED")) {
                return;
            }
            if ((SmsSettings.INSTANCE.raw(context).optBoolean("autostart") && SmsSettings.INSTANCE.background(context)) || ClientesMbAgent.INSTANCE.running(context) || NativeNotifications.INSTANCE.enabled(context) || OutgoingSmsAgent.INSTANCE.enabled(context)) {
                AutomationService.INSTANCE.reconcile(context);
            }
            if (SmsSettings.INSTANCE.enabled(context)) {
                SmsDeliveryJob.INSTANCE.schedule(context);
            }
            if (OutgoingSmsAgent.INSTANCE.enabled(context)) {
                OutgoingSmsJob.INSTANCE.schedule(context);
            }
        }
        } catch (Exception ignored) {}
    }
}
