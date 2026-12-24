package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.util.Log;
import org.json.JSONObject;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * Recebe FCM (MESSAGING_EVENT) e:
 * - regista o token na API (devices.fcm_token)
 * - ao receber NEW_ORDER, acorda o agente remoto para pull imediato
 *
 * Nome no manifesto: expo.modules.mozussd.VendaPushService (alias abaixo).
 */
public class LacostePushService extends android.app.Service {
    private static final String TAG = "LacosteFCM";

    /** Chamado pelo bootstrap / activate para obter token e enviar à API. */
    public static void sync(Context context) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                LacosteFirebase.ensure(context.getApplicationContext());
                Class<?> messaging = Class.forName("com.google.firebase.messaging.FirebaseMessaging");
                Object instance = messaging.getMethod("getInstance").invoke(null);
                Object task = messaging.getMethod("getToken").invoke(instance);
                // Tasks.await se disponível; senão addOnSuccessListener
                try {
                    Class<?> tasks = Class.forName("com.google.android.gms.tasks.Tasks");
                    Object tokenObj = tasks.getMethod("await", Class.forName("com.google.android.gms.tasks.Task"))
                            .invoke(null, task);
                    String token = tokenObj != null ? String.valueOf(tokenObj) : "";
                    if (token != null && token.length() > 10) {
                        registerToken(context.getApplicationContext(), token);
                    }
                } catch (Throwable t) {
                    // Fallback: OnSuccessListener
                    try {
                        Class<?> listener = Class.forName("com.google.android.gms.tasks.OnSuccessListener");
                        java.lang.reflect.Proxy.newProxyInstance(
                            listener.getClassLoader(),
                            new Class[]{listener},
                            (proxy, method, args) -> {
                                if ("onSuccess".equals(method.getName()) && args != null && args.length > 0) {
                                    String token = String.valueOf(args[0]);
                                    if (token != null && token.length() > 10) {
                                        registerToken(context.getApplicationContext(), token);
                                    }
                                }
                                return null;
                            }
                        );
                        task.getClass().getMethod("addOnSuccessListener", listener)
                                .invoke(task, java.lang.reflect.Proxy.newProxyInstance(
                                        listener.getClassLoader(),
                                        new Class[]{listener},
                                        (proxy, method, args) -> {
                                            if ("onSuccess".equals(method.getName()) && args != null && args.length > 0) {
                                                String token = String.valueOf(args[0]);
                                                if (token != null && token.length() > 10) {
                                                    registerToken(context.getApplicationContext(), token);
                                                }
                                            }
                                            return null;
                                        }
                                ));
                    } catch (Throwable ignored) {
                        Log.w(TAG, "getToken async failed: " + t.getClass().getSimpleName());
                    }
                }
            } catch (Throwable t) {
                Log.w(TAG, "sync skipped: " + t.getClass().getSimpleName() + " " + t.getMessage());
            }
        });
    }

    public static void registerToken(Context context, String fcmToken) {
        try {
            SharedPreferences remote = context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE);
            String base = remote.getString("baseUrl", "");
            String deviceId = remote.getString("deviceId", "");
            String deviceToken = remote.getString("deviceToken", "");
            if (base == null || base.isEmpty()) {
                SharedPreferences app = context.getSharedPreferences("lacoste_app", Context.MODE_PRIVATE);
                base = app.getString("api_url", "http://fi19.bot-hosting.cloud:25544");
                deviceId = deviceId == null || deviceId.isEmpty() ? app.getString("device_id", "") : deviceId;
                deviceToken = deviceToken == null || deviceToken.isEmpty() ? app.getString("device_token", "") : deviceToken;
            }
            if (deviceId == null || deviceId.isEmpty() || deviceToken == null || deviceToken.isEmpty()) {
                Log.w(TAG, "registerToken: device not configured yet");
                // Guarda localmente para enviar quando activate correr
                context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE)
                        .edit().putString("pendingFcmToken", fcmToken).apply();
                return;
            }
            base = base.replaceAll("/$", "");
            postFcm(base + "/v1/device/fcm", deviceId, deviceToken, fcmToken);
            // Compat hosting
            postFcm(base + "/autosistema/dispositivo/push", deviceId, deviceToken, fcmToken);
            context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE)
                    .edit().putString("fcmToken", fcmToken).remove("pendingFcmToken").apply();
            Log.i(TAG, "FCM token registered with API");
        } catch (Throwable t) {
            Log.w(TAG, "registerToken failed: " + t.getMessage());
        }
    }

    private static void postFcm(String url, String deviceId, String deviceToken, String fcmToken) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(12000);
            conn.setReadTimeout(12000);
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Authorization", "Bearer " + deviceToken);
            conn.setRequestProperty("X-Device-ID", deviceId);
            conn.setRequestProperty("X-Android-ID", deviceId);
            conn.setRequestProperty("X-App-Token", deviceToken);
            JSONObject body = new JSONObject();
            body.put("device_id", deviceId);
            body.put("androidId", deviceId);
            body.put("fcm_token", fcmToken);
            body.put("fcmToken", fcmToken);
            body.put("deviceToken", deviceToken);
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(bytes.length);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
            }
            int code = conn.getResponseCode();
            Log.i(TAG, "POST " + url + " -> HTTP " + code);
        } catch (Throwable t) {
            Log.w(TAG, "POST " + url + " failed: " + t.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static void onPushData(Context context, java.util.Map<String, String> data) {
        if (data == null) return;
        String type = data.get("type");
        String androidId = data.get("androidId");
        SharedPreferences remote = context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE);
        String deviceId = remote.getString("deviceId", "");
        if (androidId != null && !androidId.isEmpty() && deviceId != null && !deviceId.isEmpty()
                && !androidId.equalsIgnoreCase(deviceId)) {
            Log.w(TAG, "Push ignored: androidId mismatch");
            return;
        }
        Log.i(TAG, "Push received type=" + type);
        if ("NEW_ORDER".equalsIgnoreCase(type) || "DEVICE_COMMAND".equalsIgnoreCase(type) || type == null) {
            wakeAgent(context);
        }
    }

    public static void wakeAgent(Context context) {
        Context app = context.getApplicationContext();
        // 1) Motor exemplo: MonitorService (processa .enviar)
        try {
            Intent mi = new Intent();
            mi.setClassName(app.getPackageName(), "com.lacoste.auto.MonitorService");
            mi.setAction("com.lacoste.auto.ACTION_WAKE_ORDER");
            if (android.os.Build.VERSION.SDK_INT >= 26) app.startForegroundService(mi);
            else app.startService(mi);
        } catch (Throwable t) {
            Log.w(TAG, "wake MonitorService: " + t.getMessage());
        }
        // 2) Agente remoto Lacoste (pull)
        try {
            UssdRemoteAgent.INSTANCE.attach(app, "fcm");
            UssdRemoteAgent.INSTANCE.tick(app);
        } catch (Throwable t) {
            Log.w(TAG, "wakeAgent remote: " + t.getMessage());
        }
        try {
            AutomationService.INSTANCE.reconcile(app);
        } catch (Throwable ignored) {}
        try {
            Intent i = new Intent(context, AutomationWakeActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(i);
        } catch (Throwable ignored) {}
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            if (intent != null && intent.getExtras() != null) {
                java.util.Map<String, String> data = new java.util.HashMap<>();
                for (String k : intent.getExtras().keySet()) {
                    Object v = intent.getExtras().get(k);
                    if (v != null) data.put(k, String.valueOf(v));
                }
                onPushData(getApplicationContext(), data);
            }
            sync(getApplicationContext());
        } catch (Throwable ignored) {}
        return START_NOT_STICKY;
    }

    @Override
    public android.os.IBinder onBind(Intent intent) {
        return null;
    }
}
