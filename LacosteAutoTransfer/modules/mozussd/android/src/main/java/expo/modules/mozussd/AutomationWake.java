package expo.modules.mozussd;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: AutomationWakeActivity.kt */
@Metadata(d1 = {"\u0000.\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\t\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000b\n\u0002\b\u0004\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u001e\u0010\b\u001a\u00020\t2\u0006\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\u00052\u0006\u0010\r\u001a\u00020\u000eJ\u0016\u0010\u000f\u001a\u00020\t2\u0006\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\u0005J(\u0010\u0010\u001a\u00020\t2\u0006\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\u00052\u0006\u0010\r\u001a\u00020\u000e2\u0006\u0010\u0011\u001a\u00020\u000eH\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006\u0012"}, d2 = {"Lexpo/modules/mozussd/AutomationWake;", "", "<init>", "()V", "lastKey", "", "lastAt", "", "request", "", "context", "Landroid/content/Context;", "key", "webhook", "", "requestForReceipt", "show", "receipt", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class AutomationWake {
    private static long lastAt;
    public static final AutomationWake INSTANCE = new AutomationWake();
    private static String lastKey = "";

    private AutomationWake() {
    }

    public final synchronized void request(Context context, String key, boolean webhook) {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(key, "key");
        if (SmsSettings.INSTANCE.raw(context).optBoolean(webhook ? "wakeOnWebhook" : "wakeOnSms")) {
            show(context, key, webhook, false);
        }
    }

    public final synchronized void requestForReceipt(Context context, String key) {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(key, "key");
        show(context, key, true, true);
    }

    private final void show(final Context context, String key, final boolean webhook, final boolean receipt) {
        Object systemService = context.getSystemService("power");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.os.PowerManager");
        Object systemService2 = context.getSystemService("keyguard");
        Intrinsics.checkNotNull(systemService2, "null cannot be cast to non-null type android.app.KeyguardManager");
        KeyguardManager keyguardManager = (KeyguardManager) systemService2;
        if (!((PowerManager) systemService).isInteractive() || keyguardManager.isDeviceLocked()) {
            long elapsedRealtime = SystemClock.elapsedRealtime();
            if (!Intrinsics.areEqual(lastKey, key) || elapsedRealtime - lastAt >= ClientesMbTransferPolicy.STEP_TIMEOUT_MS) {
                lastKey = key;
                lastAt = elapsedRealtime;
                new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: expo.modules.mozussd.AutomationWake$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        AutomationWake.show$lambda$1(webhook, context, receipt);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void show$lambda$1(boolean z, Context context, boolean z2) {
        String str = z ? "Há um pedido USSD; desbloqueie o telefone para executar" : "SMS recebido; envio em segundo plano";
        try {
            UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
            (companion != null ? companion : context).startActivity(new Intent(context, (Class<?>) AutomationWakeActivity.class).addFlags(805306368).putExtra("webhook", z).putExtra("receipt", z2));
            SmsSettings.INSTANCE.prefs(context).edit().putString("lastWake", "Pedido de ecrã: ".concat(str)).apply();
        } catch (Exception e) {
            SmsSettings.INSTANCE.prefs(context).edit().putString("lastWake", "Android impediu abrir o ecrã (" + e.getClass().getSimpleName() + ")").apply();
        }
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0) {
            AutomationService.INSTANCE.createChannel(context);
            Object systemService = context.getSystemService("notification");
            Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.NotificationManager");
            Notification notification = AutomationService.INSTANCE.notification(context, str);
            notification.flags &= -3;
            Unit unit = Unit.INSTANCE;
            ((NotificationManager) systemService).notify(9045, notification);
        }
    }
}
