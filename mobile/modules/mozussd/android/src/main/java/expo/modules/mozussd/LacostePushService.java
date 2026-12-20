package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

public final class LacostePushService extends FirebaseMessagingService {
  private static final String TAG = "LacosteFCM";
  @Override public void onCreate() { super.onCreate(); LacosteFirebase.init(getApplicationContext()); }
  public static void sync(Context context) {
    if (!LacosteFirebase.init(context)) return;
    FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> register(context.getApplicationContext(), token)).addOnFailureListener(e -> Log.w(TAG, "Could not obtain FCM token", e));
  }
  @Override public void onNewToken(String token) { super.onNewToken(token); register(getApplicationContext(), token); }
  @Override public void onMessageReceived(RemoteMessage message) {
    if ("NEW_ORDER".equalsIgnoreCase(message.getData().get("type"))) {
      try { Intent i = new Intent(this, AutomationService.class); if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i); }
      catch (Exception e) { Log.w(TAG, "Could not wake automation; polling remains active", e); }
    }
  }
  private static void register(Context context, String fcmToken) {
    new Thread(() -> {
      HttpURLConnection c = null;
      try {
        JSONObject cfg = new JSONObject(UssdStorage.INSTANCE.prefs(context).getString("remote.config", "{}"));
        String base = cfg.optString("baseUrl").replaceAll("/$", ""), id = cfg.optString("deviceId"), auth = cfg.optString("deviceToken");
        if (base.isEmpty() || id.isEmpty() || auth.isEmpty()) return;
        c = (HttpURLConnection) new URL(base + "/v1/device/fcm").openConnection();
        c.setRequestMethod("POST"); c.setConnectTimeout(10000); c.setReadTimeout(10000); c.setDoOutput(true);
        c.setRequestProperty("Authorization", "Bearer " + auth); c.setRequestProperty("Content-Type", "application/json");
        byte[] body = new JSONObject().put("device_id", id).put("fcm_token", fcmToken).toString().getBytes("UTF-8");
        try (OutputStream out = c.getOutputStream()) { out.write(body); }
        Log.i(TAG, "FCM token registration HTTP " + c.getResponseCode());
      } catch (Exception e) { Log.w(TAG, "FCM token registration deferred; polling remains active", e); }
      finally { if (c != null) c.disconnect(); }
    }, "lacoste-fcm-register").start();
  }
}
