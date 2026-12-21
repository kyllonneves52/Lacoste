package expo.modules.mozussd;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;
public class LacostePushService extends Service {
    public static void sync(Context context) {
        try {
            LacosteFirebase.ensure(context.getApplicationContext());
            Class<?> messaging = Class.forName("com.google.firebase.messaging.FirebaseMessaging");
            Object instance = messaging.getMethod("getInstance").invoke(null);
            messaging.getMethod("getToken").invoke(instance);
        } catch (Throwable t) {
            Log.w("LacostePush", "sync skipped: " + t.getClass().getSimpleName());
        }
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        try { AutomationService.INSTANCE.reconcile(getApplicationContext()); } catch (Throwable ignored) {}
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}
