package expo.modules.mozussd;

import android.content.Context;

/** Firebase bootstrap (reflection so module compiles even if Firebase classes resolve at runtime via Gradle). */
public final class LacosteFirebase {
    private LacosteFirebase() {}
    public static void ensure(Context context) {
        try {
            Class<?> firebaseApp = Class.forName("com.google.firebase.FirebaseApp");
            Object existing = firebaseApp.getMethod("getApps", Context.class).invoke(null, context);
            if (existing instanceof java.util.List && !((java.util.List<?>) existing).isEmpty()) return;
            Class<?> opts = Class.forName("com.google.firebase.FirebaseOptions$Builder");
            Object builder = opts.getConstructor().newInstance();
            builder = builder.getClass().getMethod("setApiKey", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_API_KEY);
            builder = builder.getClass().getMethod("setApplicationId", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_APP_ID);
            builder = builder.getClass().getMethod("setProjectId", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_PROJECT_ID);
            builder = builder.getClass().getMethod("setGcmSenderId", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_SENDER_ID);
            Object options = builder.getClass().getMethod("build").invoke(builder);
            firebaseApp.getMethod("initializeApp", Context.class, Class.forName("com.google.firebase.FirebaseOptions")).invoke(null, context, options);
        } catch (Throwable ignored) {}
    }
}
