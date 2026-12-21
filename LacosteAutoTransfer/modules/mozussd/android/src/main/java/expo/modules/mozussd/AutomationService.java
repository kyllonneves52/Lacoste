package expo.modules.mozussd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: AutomationService.kt */
@Metadata(d1 = {"\u00005\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0004*\u0001\u0007\u0018\u0000 \u00162\u00020\u0001:\u0001\u0016B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\b\u0010\t\u001a\u00020\nH\u0016J\"\u0010\u000b\u001a\u00020\f2\b\u0010\r\u001a\u0004\u0018\u00010\u000e2\u0006\u0010\u000f\u001a\u00020\f2\u0006\u0010\u0010\u001a\u00020\fH\u0016J\b\u0010\u0011\u001a\u00020\nH\u0016J\u0014\u0010\u0012\u001a\u0004\u0018\u00010\u00132\b\u0010\r\u001a\u0004\u0018\u00010\u000eH\u0016J\u0018\u0010\u0014\u001a\u00020\n2\u0006\u0010\u0010\u001a\u00020\f2\u0006\u0010\u0015\u001a\u00020\fH\u0016R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u0010\u0010\u0006\u001a\u00020\u0007X\u0082\u0004¢\u0006\u0004\n\u0002\u0010\b¨\u0006\u0017"}, d2 = {"Lexpo/modules/mozussd/AutomationService;", "Landroid/app/Service;", "<init>", "()V", "handler", "Landroid/os/Handler;", "check", "expo/modules/mozussd/AutomationService$check$1", "Lexpo/modules/mozussd/AutomationService$check$1;", "onCreate", "", "onStartCommand", "", "intent", "Landroid/content/Intent;", "flags", "startId", "onDestroy", "onBind", "Landroid/os/IBinder;", "onTimeout", "fgsType", "Companion", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class AutomationService extends Service {
    public static final String CHANNEL = "operacoes_automation_v1";

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    public static final int NOTIFICATION_ID = 9041;
    private static volatile boolean running;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable check = new Runnable() { // from class: expo.modules.mozussd.AutomationService$check$1
        @Override // java.lang.Runnable
        public void run() {
            Handler handler;
            if (!AutomationService.INSTANCE.shouldRun(AutomationService.this)) {
                AutomationService.this.stopSelf();
                return;
            }
            if (SmsSettings.INSTANCE.background(AutomationService.this)) {
                SmsForwarder.INSTANCE.kick(AutomationService.this, null);
            }
            if (NativeNotifications.INSTANCE.enabled(AutomationService.this)) {
                NativeNotifications.INSTANCE.kick(AutomationService.this);
            }
            handler = AutomationService.this.handler;
            handler.postDelayed(this, 15000L);
        }
    };

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        try {
            UssdSession ussdSession = UssdSession.INSTANCE;
            Context applicationContext = getApplicationContext();
            Intrinsics.checkNotNullExpressionValue(applicationContext, "getApplicationContext(...)");
            ussdSession.restoreInterrupted(applicationContext);
            Companion companion = INSTANCE;
            AutomationService automationService = this;
            companion.createChannel(automationService);
            Notification notification = companion.notification(automationService, "Avisos da sua conta e automações ativadas nas definições. Pode pausar a qualquer momento.");
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification, 1073741824);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
            running = true;
            UssdRemoteAgent ussdRemoteAgent = UssdRemoteAgent.INSTANCE;
            Context applicationContext2 = getApplicationContext();
            Intrinsics.checkNotNullExpressionValue(applicationContext2, "getApplicationContext(...)");
            ussdRemoteAgent.attach(applicationContext2, "background");
            if (NativeNotifications.INSTANCE.enabled(automationService)) {
                NativeNotifications.INSTANCE.kick(automationService);
            }
            this.handler.post(this.check);
            SmsSettings.INSTANCE.note(automationService, "Automação ativa em segundo plano");
        } catch (Exception ignored) {}
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (INSTANCE.shouldRun(this)) {
                return 1;
            }
        } catch (Exception ignored) {}
        stopSelf();
        return 2;
    }

    @Override // android.app.Service
    public void onDestroy() {
        running = false;
        this.handler.removeCallbacksAndMessages(null);
        UssdRemoteAgent.INSTANCE.detach("background");
        NativeNotifications.INSTANCE.detach();
        super.onDestroy();
    }

    /* compiled from: AutomationService.kt */
    @Metadata(d1 = {"\u00004\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u000e\u001a\u00020\t2\u0006\u0010\u000f\u001a\u00020\u0010J\u000e\u0010\u0011\u001a\u00020\u00122\u0006\u0010\u000f\u001a\u00020\u0010J\u0016\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0015\u001a\u00020\u0005J\u000e\u0010\u0016\u001a\u00020\u00122\u0006\u0010\u000f\u001a\u00020\u0010R\u000e\u0010\u0004\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0086T¢\u0006\u0002\n\u0000R\u001a\u0010\b\u001a\u00020\tX\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b\n\u0010\u000b\"\u0004\b\f\u0010\r¨\u0006\u0017"}, d2 = {"Lexpo/modules/mozussd/AutomationService$Companion;", "", "<init>", "()V", "CHANNEL", "", "NOTIFICATION_ID", "", "running", "", "getRunning", "()Z", "setRunning", "(Z)V", "shouldRun", "context", "Landroid/content/Context;", "createChannel", "", "notification", "Landroid/app/Notification;", "text", "reconcile", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final boolean getRunning() {
            return AutomationService.running;
        }

        public final void setRunning(boolean z) {
            AutomationService.running = z;
        }

        public final boolean shouldRun(Context context) {
            Intrinsics.checkNotNullParameter(context, "context");
            return SmsSettings.INSTANCE.background(context) || ClientesMbAgent.INSTANCE.running(context) || NativeNotifications.INSTANCE.enabled(context) || OutgoingSmsAgent.INSTANCE.enabled(context) || Boolean.TRUE.equals(UssdRemoteAgent.INSTANCE.config(context).get("enabled"));
        }

        public final void createChannel(Context context) {
            Intrinsics.checkNotNullParameter(context, "context");
            if (Build.VERSION.SDK_INT >= 26) {
                Object systemService = context.getSystemService("notification");
                Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.NotificationManager");
                NotificationChannel notificationChannel = new NotificationChannel(AutomationService.CHANNEL, "Serviço LACOSTE AUTO", 2);
                notificationChannel.setDescription("Estado da automação ativada pelo utilizador");
                notificationChannel.setLockscreenVisibility(0);
                ((NotificationManager) systemService).createNotificationChannel(notificationChannel);
            }
        }

        public final Notification notification(Context context, String text) {
            Intrinsics.checkNotNullParameter(context, "context");
            Intrinsics.checkNotNullParameter(text, "text");
            PendingIntent activity = PendingIntent.getActivity(context, 9042, context.getPackageManager().getLaunchIntentForPackage(context.getPackageName()), 201326592);
            PendingIntent broadcast = PendingIntent.getBroadcast(context, 9043, new Intent(context, (Class<?>) AutomationControlReceiver.class).setAction("expo.modules.mozussd.PAUSE"), 201326592);
            Integer valueOf = Integer.valueOf(context.getResources().getIdentifier("ic_stat_venda_auto", "drawable", context.getPackageName()));
            if (valueOf.intValue() == 0) {
                valueOf = null;
            }
            Notification build = (Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(context, AutomationService.CHANNEL) : new Notification.Builder(context)).setSmallIcon(valueOf != null ? valueOf.intValue() : android.R.drawable.stat_notify_sync).setContentTitle("LACOSTE AUTO · serviço ativo").setContentText(text).setContentIntent(activity).setVisibility(0).setOngoing(true).addAction(new Notification.Action.Builder((Icon) null, "Pausar", broadcast).build()).build();
            Intrinsics.checkNotNullExpressionValue(build, "build(...)");
            return build;
        }

        public final void reconcile(Context context) {
            Intrinsics.checkNotNullParameter(context, "context");
            if (!shouldRun(context)) {
                context.stopService(new Intent(context, (Class<?>) AutomationService.class));
                return;
            }
            if (getRunning()) {
                return;
            }
            try {
                Intent intent = new Intent(context, (Class<?>) AutomationService.class);
                if (Build.VERSION.SDK_INT >= 26) {
                    context.startForegroundService(intent);
                } else {
                    context.startService(intent);
                }
            } catch (Exception e) {
                SmsSettings.INSTANCE.note(context, "Android bloqueou o arranque em segundo plano (" + e.getClass().getSimpleName() + "); abra o aplicativo para retomar");
                SmsDeliveryJob.INSTANCE.schedule(context);
                OutgoingSmsJob.INSTANCE.schedule(context);
            }
        }
    }

    public void onTimeout(int startId, int fgsType) {
        SmsSettings.INSTANCE.note(this, "Android interrompeu o serviço; abra o aplicativo para retomar");
        stopSelf();
    }
}
