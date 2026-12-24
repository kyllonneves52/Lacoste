package com.lacoste.auto;

import android.content.Context;
import android.util.Log;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;

/** Firebase client config (project lacoste-auto) — same as exemplo.zip. */
public final class FirebaseConfig {
    private static final String TAG = "LacosteFirebase";
    private static final String API_KEY = "AIzaSyD-IAivEoY9bFLv9kS1xCz7NORYWjUweyU";
    private static final String APP_ID = "1:417979947808:android:9178109ced005284555545";
    private static final String PROJECT_ID = "lacoste-auto";
    private static final String SENDER_ID = "417979947808";
    private FirebaseConfig() {}

    public static boolean inicializar(Context context) {
        try {
            if (FirebaseApp.getApps(context).size() > 0) return true;
            String apiKey = API_KEY, appId = APP_ID, projectId = PROJECT_ID, senderId = SENDER_ID;
            try {
                Class<?> bc = Class.forName(context.getPackageName() + ".BuildConfig");
                Object v;
                v = bc.getField("FIREBASE_API_KEY").get(null);
                if (v != null && String.valueOf(v).length() > 5) apiKey = String.valueOf(v);
                v = bc.getField("FIREBASE_APP_ID").get(null);
                if (v != null && String.valueOf(v).length() > 5) appId = String.valueOf(v);
                v = bc.getField("FIREBASE_PROJECT_ID").get(null);
                if (v != null && String.valueOf(v).length() > 3) projectId = String.valueOf(v);
                v = bc.getField("FIREBASE_MESSAGING_SENDER_ID").get(null);
                if (v != null && String.valueOf(v).length() > 3) senderId = String.valueOf(v);
            } catch (Throwable ignored) {}
            FirebaseOptions options = new FirebaseOptions.Builder()
                    .setApiKey(apiKey)
                    .setApplicationId(appId)
                    .setProjectId(projectId)
                    .setGcmSenderId(senderId)
                    .build();
            FirebaseApp.initializeApp(context.getApplicationContext(), options);
            Log.i(TAG, "Firebase initialized project=" + projectId);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Falha ao inicializar Firebase", e);
            return false;
        }
    }
}
