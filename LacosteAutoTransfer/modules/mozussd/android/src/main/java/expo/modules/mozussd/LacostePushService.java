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
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Núcleo FCM do app.
 * - sync(): pede token real ao Firebase e regista na API
 * - registerToken(): POST /v1/device/fcm
 * - onPushData/wakeAgent: acorda MonitorService + UssdRemoteAgent
 *
 * O serviço registado no Manifest com MESSAGING_EVENT é VendaPushService
 * (único FirebaseMessagingService). Esta classe NÃO é MessagingService.
 */
public class LacostePushService extends android.app.Service {
    private static final String TAG = "LacosteFCM";
    private static final AtomicBoolean SYNCING = new AtomicBoolean(false);
    private static volatile long nextSyncAt = 0L;
    private static volatile long retryDelayMs = 60000L;
    private static final java.util.concurrent.ExecutorService FCM_EXECUTOR = Executors.newSingleThreadExecutor();

    /** Obtém token FCM real e envia à API. Seguro chamar várias vezes. */
    public static void sync(Context context) {
        final Context app = context.getApplicationContext();
        if (System.currentTimeMillis() < nextSyncAt) return;
        FCM_EXECUTOR.execute(() -> {
            if (System.currentTimeMillis() < nextSyncAt) return;
            if (!SYNCING.compareAndSet(false, true)) {
                Log.i(TAG, "sync already in progress");
                return;
            }
            try {
                LacosteFirebase.ensure(app);
                // Retry: token pode não estar pronto nos primeiros segundos após install
                String token = null;
                Exception last = null;
                for (int attempt = 1; attempt <= 4; attempt++) {
                    try {
                        token = fetchTokenOnce();
                        if (token != null && token.length() > 20) break;
                        token = null;
                    } catch (Exception e) {
                        last = e;
                        Log.w(TAG, "getToken attempt " + attempt + ": " + e.getClass().getSimpleName() + " " + e.getMessage());
                    }
                    try { Thread.sleep(1500L * attempt); } catch (InterruptedException ignored) {}
                }
                if (token == null || token.length() <= 20) {
                    long waitMs = retryDelayMs;
                    nextSyncAt = System.currentTimeMillis() + waitMs;
                    retryDelayMs = Math.min(30L * 60L * 1000L, retryDelayMs * 2L);
                    String detail = last != null ? String.valueOf(last.getMessage()) : "";
                    if (detail.contains("FIS_AUTH_ERROR")) {
                        Log.e(TAG, "FCM FIS_AUTH_ERROR: Firebase rejeitou a autenticação de instalações. Verificar API key/restrições e Firebase Installations API no projeto lacoste-auto.");
                    }
                    Log.w(TAG, "FCM token unavailable; retry scheduled in " + (waitMs / 1000L) + "s" + (last != null ? (": " + detail) : ""));
                    return;
                }
                // Rejeita placeholders óbvios
                String low = token.toLowerCase();
                if (low.startsWith("test_") || low.contains("fake") || low.contains("placeholder")) {
                    Log.w(TAG, "Ignoring placeholder FCM token");
                    return;
                }
                registerToken(app, token);
                retryDelayMs = 60000L;
                nextSyncAt = 0L;
            } catch (Throwable t) {
                nextSyncAt = System.currentTimeMillis() + retryDelayMs;
                retryDelayMs = Math.min(30L * 60L * 1000L, retryDelayMs * 2L);
                Log.w(TAG, "sync failed; retry scheduled: " + t.getClass().getSimpleName() + " " + t.getMessage());
            } finally {
                SYNCING.set(false);
            }
        });
    }

    private static String fetchTokenOnce() throws Exception {
        Class<?> messaging = Class.forName("com.google.firebase.messaging.FirebaseMessaging");
        Object instance = messaging.getMethod("getInstance").invoke(null);
        Object task = messaging.getMethod("getToken").invoke(instance);
        try {
            Class<?> tasks = Class.forName("com.google.android.gms.tasks.Tasks");
            Object tokenObj = tasks.getMethod("await", Class.forName("com.google.android.gms.tasks.Task"))
                    .invoke(null, task);
            return tokenObj != null ? String.valueOf(tokenObj) : null;
        } catch (Throwable awaitFail) {
            // Fallback async listener with short wait
            final String[] holder = new String[1];
            final Object lock = new Object();
            Class<?> listener = Class.forName("com.google.android.gms.tasks.OnSuccessListener");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(
                    listener.getClassLoader(),
                    new Class[]{listener},
                    (p, method, args) -> {
                        if ("onSuccess".equals(method.getName()) && args != null && args.length > 0) {
                            holder[0] = String.valueOf(args[0]);
                            synchronized (lock) { lock.notifyAll(); }
                        }
                        return null;
                    }
            );
            task.getClass().getMethod("addOnSuccessListener", listener).invoke(task, proxy);
            synchronized (lock) {
                if (holder[0] == null) lock.wait(8000);
            }
            return holder[0];
        }
    }

    public static void registerToken(Context context, String fcmToken) {
        try {
            if (fcmToken == null || fcmToken.trim().length() < 20) {
                Log.w(TAG, "registerToken: token too short");
                return;
            }
            fcmToken = fcmToken.trim();
            SharedPreferences remote = context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE);
            String base = remote.getString("baseUrl", "");
            String deviceId = remote.getString("deviceId", "");
            String deviceToken = remote.getString("deviceToken", "");
            if (base == null || base.isEmpty() || deviceId == null || deviceId.isEmpty()
                    || deviceToken == null || deviceToken.isEmpty()) {
                SharedPreferences app = context.getSharedPreferences("lacoste_app", Context.MODE_PRIVATE);
                if (base == null || base.isEmpty()) base = app.getString("api_url", "");
                if (deviceId == null || deviceId.isEmpty()) deviceId = app.getString("device_id", "");
                if (deviceToken == null || deviceToken.isEmpty()) deviceToken = app.getString("device_token", "");
            }
            // Fallback Prefs do motor exemplo
            if (deviceId == null || deviceId.isEmpty() || deviceToken == null || deviceToken.isEmpty()
                    || base == null || base.isEmpty()) {
                try {
                    if (base == null || base.isEmpty()) base = com.lacoste.auto.Prefs.getUrlPainel(context);
                    if (deviceToken == null || deviceToken.isEmpty()) deviceToken = com.lacoste.auto.Prefs.getToken(context);
                    if (deviceId == null || deviceId.isEmpty()) deviceId = com.lacoste.auto.ApiClient.obterAndroidId(context);
                } catch (Throwable ignored) {}
            }
            // Último recurso: android_id do sistema + Prefs do motor legado
            if (deviceId == null || deviceId.isEmpty()) {
                try {
                    deviceId = android.provider.Settings.Secure.getString(
                            context.getContentResolver(),
                            android.provider.Settings.Secure.ANDROID_ID);
                } catch (Throwable ignored) {}
            }
            if (deviceToken == null || deviceToken.isEmpty()) {
                try { deviceToken = com.lacoste.auto.Prefs.getToken(context); } catch (Throwable ignored) {}
            }
            if (base == null || base.isEmpty()) {
                try { base = com.lacoste.auto.Prefs.getUrlPainel(context); } catch (Throwable ignored) {}
            }
            if (deviceId == null || deviceId.isEmpty() || deviceToken == null || deviceToken.isEmpty()
                    || base == null || base.isEmpty()) {
                Log.w(TAG, "registerToken: device not configured yet — saving pendingFcmToken"
                        + " base=" + (base == null || base.isEmpty() ? "VAZIO" : "ok")
                        + " id=" + (deviceId == null || deviceId.isEmpty() ? "VAZIO" : "ok")
                        + " tok=" + (deviceToken == null || deviceToken.isEmpty() ? "VAZIO" : "ok"));
                context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE)
                        .edit().putString("pendingFcmToken", fcmToken).apply();
                try { com.lacoste.auto.Prefs.setFcmToken(context, fcmToken); } catch (Throwable ignored) {}
                return;
            }
            base = base.replaceAll("/$", "");
            boolean ok1 = postFcm(base + "/v1/device/fcm", deviceId, deviceToken, fcmToken);
            boolean ok2 = postFcm(base + "/autosistema/dispositivo/push", deviceId, deviceToken, fcmToken);
            // Também via ApiClient se existir (mantém Prefs locais alinhados)
            try {
                com.lacoste.auto.Prefs.setFcmToken(context, fcmToken);
            } catch (Throwable ignored) {}
            context.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE)
                    .edit().putString("fcmToken", fcmToken).remove("pendingFcmToken").apply();
            Log.i(TAG, "FCM token registered with API ok_v1=" + ok1 + " ok_legacy=" + ok2);
            if (!ok1 && !ok2) {
                Log.w(TAG, "FCM POST falhou nos dois endpoints — a tentar ApiClient");
                try { com.lacoste.auto.ApiClient.registarTokenPush(context, fcmToken); } catch (Throwable ignored) {}
            } else {
                try { com.lacoste.auto.ApiClient.registarTokenPush(context, fcmToken); } catch (Throwable ignored) {}
            }
        } catch (Throwable t) {
            Log.w(TAG, "registerToken failed: " + t.getMessage());
        }
    }

    private static boolean postFcm(String url, String deviceId, String deviceToken, String fcmToken) {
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
            return code >= 200 && code < 300;
        } catch (Throwable t) {
            Log.w(TAG, "POST " + url + " failed: " + t.getMessage());
            return false;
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
        // DEVICE_COMMAND do motor exemplo
        if ("DEVICE_COMMAND".equalsIgnoreCase(type)) {
            try {
                String commandId = data.get("commandId");
                String comando = data.get("comando");
                if (comando == null || comando.isEmpty()) comando = data.get("command");
                String sim = data.get("sim");
                Class<?> runner = Class.forName("com.lacoste.auto.DeviceCommandRunner");
                runner.getMethod("run", Context.class, String.class, String.class, String.class)
                        .invoke(null, context.getApplicationContext(), commandId, comando, sim);
            } catch (Throwable t) {
                Log.w(TAG, "DeviceCommandRunner: " + t.getMessage());
            }
        }
        if ("NEW_ORDER".equalsIgnoreCase(type) || "DEVICE_COMMAND".equalsIgnoreCase(type) || type == null) {
            wakeAgent(context);
        }
    }

    public static void wakeAgent(Context context) {
        Context app = context.getApplicationContext();
        try {
            Intent mi = new Intent();
            mi.setClassName(app.getPackageName(), "com.lacoste.auto.MonitorService");
            mi.setAction("com.lacoste.auto.ACTION_WAKE_ORDER");
            if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(mi);
            else app.startService(mi);
        } catch (Throwable t) {
            Log.w(TAG, "wake MonitorService: " + t.getMessage());
        }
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
