package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * FCM service entry. Extends Object here; at runtime Gradle provides Firebase Messaging.
 * Manifest still declares this class — if Firebase is on classpath the real base is swapped via
 * a thin subclass pattern is not possible, so we use reflection from sync() and keep a plain Service.
 */
public class LacostePushService extends android.app.Service {
    private static final String TAG = "LacostePush";

    public static void sync(Context context) {
        try {
            LacosteFirebase.ensure(context.getApplicationContext());
            Class<?> messaging = Class.forName("com.google.firebase.messaging.FirebaseMessaging");
            Object instance = messaging.getMethod("getInstance").invoke(null);
            Object task = messaging.getMethod("getToken").invoke(instance);
            // Token retrieval is async; ignore result for bootstrap.
        } catch (Throwable t) {
            Log.w(TAG, "Firebase sync skipped: " + t.getClass().getSimpleName());
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            AutomationService.INSTANCE.reconcile(getApplicationContext());
        } catch (Throwable ignored) {}
        return START_NOT_STICKY;
    }

    @Override public android.os.IBinder onBind(Intent intent) { return null; }
}
