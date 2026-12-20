package expo.modules.mozussd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

/* compiled from: SimLimitAlerts.kt */
@Metadata(d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\b\n\u0002\b\u0002\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J&\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\t2\u0006\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\t¨\u0006\r"}, d2 = {"Lexpo/modules/mozussd/SimLimitAlerts;", "", "<init>", "()V", "observe", "", "c", "Landroid/content/Context;", "session", "", "sim", "", "content", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SimLimitAlerts {
    public static final SimLimitAlerts INSTANCE = new SimLimitAlerts();

    private SimLimitAlerts() {
    }

    public final synchronized void observe(Context c, String session, int sim, String content) {
        Intrinsics.checkNotNullParameter(c, "c");
        Intrinsics.checkNotNullParameter(session, "session");
        Intrinsics.checkNotNullParameter(content, "content");
        if (!StringsKt.isBlank(session) && 1 <= sim && sim < 3 && ReceiptSpeechPolicy.INSTANCE.simLimitReached(content)) {
            SharedPreferences sharedPreferences = c.getSharedPreferences("vendaauto.sim-limits.v1", 0);
            if (Intrinsics.areEqual(sharedPreferences.getString("session." + sim, null), session)) {
                return;
            }
            if (sharedPreferences.edit().putString("session." + sim, session).commit()) {
                String str = "SIM " + sim + ": limite atingido. Troque o cartão.";
                ReceiptSpeech.announce$default(ReceiptSpeech.INSTANCE, c, "limit:" + session + ":" + sim, "SIM_LIMIT", "", null, Integer.valueOf(sim), 16, null);
                if (NativeNotifications.INSTANCE.permission(c)) {
                    try {
                        Object systemService = c.getSystemService("notification");
                        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.NotificationManager");
                        NotificationManager notificationManager = (NotificationManager) systemService;
                        if (Build.VERSION.SDK_INT >= 26) {
                            notificationManager.createNotificationChannel(new NotificationChannel("vendaauto.sim-limits.v1", "Limite do cartão SIM", 4));
                        }
                        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, "vendaauto.sim-limits.v1") : new Notification.Builder(c);
                        Integer valueOf = Integer.valueOf(c.getResources().getIdentifier("ic_stat_venda_auto", "drawable", c.getPackageName()));
                        Integer num = valueOf.intValue() != 0 ? valueOf : null;
                        builder.setSmallIcon(num != null ? num.intValue() : android.R.drawable.stat_notify_error).setContentTitle("Limite atingido · SIM " + sim).setContentText(str).setStyle(new Notification.BigTextStyle().bigText(str)).setAutoCancel(true).setCategory("err");
                        Intent launchIntentForPackage = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
                        if (launchIntentForPackage != null) {
                            builder.setContentIntent(PendingIntent.getActivity(c, sim + 6400, launchIntentForPackage, 201326592));
                        }
                        notificationManager.notify("VendaAuto:SimLimit", sim + 6400, builder.build());
                    } catch (Exception unused) {
                    }
                }
            }
        }
    }
}
