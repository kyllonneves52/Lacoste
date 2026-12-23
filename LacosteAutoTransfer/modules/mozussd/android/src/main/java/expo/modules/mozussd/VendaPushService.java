package expo.modules.mozussd;

import android.util.Log;
import java.util.HashMap;
import java.util.Map;

/**
 * Serviço FCM registado no manifesto (MESSAGING_EVENT).
 * Estende FirebaseMessagingService por reflection-safe subclass se a lib existir;
 * caso contrário o build usa esta classe que estende o MessagingService real.
 */
public class VendaPushService extends com.google.firebase.messaging.FirebaseMessagingService {
    private static final String TAG = "LacosteFCM";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            LacosteFirebase.ensure(getApplicationContext());
            LacostePushService.sync(getApplicationContext());
        } catch (Throwable t) {
            Log.w(TAG, "onCreate: " + t.getMessage());
        }
    }

    @Override
    public void onNewToken(String token) {
        super.onNewToken(token);
        Log.i(TAG, "onNewToken");
        try {
            LacostePushService.registerToken(getApplicationContext(), token);
        } catch (Throwable t) {
            Log.w(TAG, "onNewToken register: " + t.getMessage());
        }
    }

    @Override
    public void onMessageReceived(com.google.firebase.messaging.RemoteMessage message) {
        super.onMessageReceived(message);
        try {
            Map<String, String> data = new HashMap<>();
            if (message.getData() != null) data.putAll(message.getData());
            LacostePushService.onPushData(getApplicationContext(), data);
        } catch (Throwable t) {
            Log.w(TAG, "onMessageReceived: " + t.getMessage());
        }
    }
}
