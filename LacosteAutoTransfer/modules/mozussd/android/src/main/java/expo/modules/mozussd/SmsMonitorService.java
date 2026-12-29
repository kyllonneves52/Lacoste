package expo.modules.mozussd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;

/**
 * Foreground service que mantém o polling de SMS vivo.
 * Notificação discreta permanente: "Lacoste SMS activo".
 */
public final class SmsMonitorService extends Service {
    private static final String CHANNEL = "lacoste_sms_monitor";
    private static final int NOTIF_ID = 9045;

    public static void start(Context c) {
        try {
            Intent i = new Intent(c.getApplicationContext(), SmsMonitorService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                c.getApplicationContext().startForegroundService(i);
            } else {
                c.getApplicationContext().startService(i);
            }
        } catch (Exception ignored) {}
    }

    public static void stop(Context c) {
        try {
            c.getApplicationContext().stopService(new Intent(c.getApplicationContext(), SmsMonitorService.class));
        } catch (Exception ignored) {}
        try { SmsInboxPoller.INSTANCE.stop(); } catch (Exception ignored) {}
    }

    @Override public void onCreate() {
        super.onCreate();
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CHANNEL, "Lacoste SMS", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("Mantém a verificação de pagamentos por SMS activa");
                ch.setShowBadge(false);
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null) nm.createNotificationChannel(ch);
            }
            Notification n = new NotificationCompat.Builder(this, CHANNEL)
                .setContentTitle("Lacoste SMS activo")
                .setContentText("A verificar pagamentos da operadora")
                .setSmallIcon(android.R.drawable.stat_notify_chat)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
            startForeground(NOTIF_ID, n);
        } catch (Exception e) {
            try { startForeground(NOTIF_ID, new Notification()); } catch (Exception ignored) {}
        }
        try { SmsInboxPoller.INSTANCE.start(getApplicationContext()); } catch (Exception ignored) {}
        try { SmsForwarder.INSTANCE.kick(getApplicationContext(), null); } catch (Exception ignored) {}
        try { SmsDeliveryJob.INSTANCE.schedule(getApplicationContext()); } catch (Exception ignored) {}
        try { TokenRevalidator.INSTANCE.start(getApplicationContext()); } catch (Exception ignored) {}
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (!SmsSettings.INSTANCE.enabled(getApplicationContext())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try { SmsInboxPoller.INSTANCE.start(getApplicationContext()); } catch (Exception ignored) {}
        return START_STICKY;
    }

    @Override public void onDestroy() {
        try { SmsInboxPoller.INSTANCE.stop(); } catch (Exception ignored) {}
        // NÃO parar TokenRevalidator aqui se MonitorService ainda estiver activo — ele também o arranca
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
