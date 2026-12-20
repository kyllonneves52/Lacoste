package expo.modules.mozussd;

import android.content.Context;
import android.util.Log;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

final class LacosteFirebase {
  private static final String TAG = "LacosteFCM";
  private LacosteFirebase() {}
  static boolean init(Context context) {
    try {
      if (!FirebaseApp.getApps(context).isEmpty()) return true;
      String key = BuildConfig.LACOSTE_FIREBASE_API_KEY;
      String appId = BuildConfig.LACOSTE_FIREBASE_APP_ID;
      String project = BuildConfig.LACOSTE_FIREBASE_PROJECT_ID;
      String sender = BuildConfig.LACOSTE_FIREBASE_SENDER_ID;
      if (blank(key) || blank(appId) || blank(project) || blank(sender)) {
        Log.w(TAG, "Firebase credentials are not configured for the LACOSTE AUTO Android application");
        return false;
      }
      FirebaseOptions options = new FirebaseOptions.Builder().setApiKey(key).setApplicationId(appId).setProjectId(project).setGcmSenderId(sender).build();
      FirebaseApp.initializeApp(context.getApplicationContext(), options);
      return true;
    } catch (Exception e) { Log.e(TAG, "Firebase initialization failed", e); return false; }
  }
  private static boolean blank(String s) { return s == null || s.trim().isEmpty(); }
}
