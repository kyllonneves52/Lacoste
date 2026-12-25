package expo.modules.mozussd;

import android.content.Context;
import android.util.Log;

/**
 * Inicializa Firebase com os mesmos valores do google-services.json do projecto exemplo (lacoste-auto).
 * Valores públicos do cliente Android — a chave privada fica só no servidor.
 */
public final class LacosteFirebase {
    private static final String TAG = "LacosteFirebase";
    // google-services.json (project lacoste-auto / package com.lacoste.auto)
    private static final String API_KEY = "AIzaSyD-IAivEoY9YbFLv9kS1xCz7NORYWjUweyU";
    private static final String APP_ID = "1:417979947808:android:9178109ced005284555545";
    private static final String PROJECT_ID = "lacoste-auto";
    private static final String SENDER_ID = "417979947808";

    private LacosteFirebase() {}

    public static void ensure(Context context) {
        try {
            Class<?> firebaseApp = Class.forName("com.google.firebase.FirebaseApp");
            Object apps = firebaseApp.getMethod("getApps", Context.class).invoke(null, context);
            if (apps instanceof java.util.List && !((java.util.List<?>) apps).isEmpty()) return;

            String apiKey = API_KEY;
            String appId = APP_ID;
            String projectId = PROJECT_ID;
            String senderId = SENDER_ID;
            // Prefer BuildConfig se existir e estiver preenchido
            try {
                Class<?> bc = Class.forName(context.getPackageName() + ".BuildConfig");
                Object v;
                v = bc.getField("LACOSTE_FIREBASE_API_KEY").get(null);
                if (v != null && String.valueOf(v).length() > 5) apiKey = String.valueOf(v);
                v = bc.getField("LACOSTE_FIREBASE_APP_ID").get(null);
                if (v != null && String.valueOf(v).length() > 5) appId = String.valueOf(v);
                v = bc.getField("LACOSTE_FIREBASE_PROJECT_ID").get(null);
                if (v != null && String.valueOf(v).length() > 3) projectId = String.valueOf(v);
                v = bc.getField("LACOSTE_FIREBASE_SENDER_ID").get(null);
                if (v != null && String.valueOf(v).length() > 3) senderId = String.valueOf(v);
            } catch (Throwable ignored) {}

            Class<?> builderCl = Class.forName("com.google.firebase.FirebaseOptions$Builder");
            Object builder = builderCl.getConstructor().newInstance();
            builder = builderCl.getMethod("setApiKey", String.class).invoke(builder, apiKey);
            builder = builderCl.getMethod("setApplicationId", String.class).invoke(builder, appId);
            builder = builderCl.getMethod("setProjectId", String.class).invoke(builder, projectId);
            builder = builderCl.getMethod("setGcmSenderId", String.class).invoke(builder, senderId);
            Object options = builderCl.getMethod("build").invoke(builder);
            firebaseApp.getMethod("initializeApp", Context.class, Class.forName("com.google.firebase.FirebaseOptions"))
                    .invoke(null, context.getApplicationContext(), options);
            Log.i(TAG, "Firebase initialized project=" + projectId);
        } catch (Throwable t) {
            Log.w(TAG, "Firebase init skipped: " + t.getClass().getSimpleName() + " " + t.getMessage());
        }
    }
}
