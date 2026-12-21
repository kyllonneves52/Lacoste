package expo.modules.mozussd;
import android.content.Context;
public final class LacosteFirebase {
    private LacosteFirebase() {}
    public static void ensure(Context context) {
        try {
            Class<?> firebaseApp = Class.forName("com.google.firebase.FirebaseApp");
            Object apps = firebaseApp.getMethod("getApps", Context.class).invoke(null, context);
            if (apps instanceof java.util.List && !((java.util.List<?>) apps).isEmpty()) return;
            Class<?> builderCl = Class.forName("com.google.firebase.FirebaseOptions$Builder");
            Object builder = builderCl.getConstructor().newInstance();
            builder = builderCl.getMethod("setApiKey", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_API_KEY);
            builder = builderCl.getMethod("setApplicationId", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_APP_ID);
            builder = builderCl.getMethod("setProjectId", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_PROJECT_ID);
            builder = builderCl.getMethod("setGcmSenderId", String.class).invoke(builder, BuildConfig.LACOSTE_FIREBASE_SENDER_ID);
            Object options = builderCl.getMethod("build").invoke(builder);
            firebaseApp.getMethod("initializeApp", Context.class, Class.forName("com.google.firebase.FirebaseOptions"))
                .invoke(null, context, options);
        } catch (Throwable ignored) {}
    }
}
