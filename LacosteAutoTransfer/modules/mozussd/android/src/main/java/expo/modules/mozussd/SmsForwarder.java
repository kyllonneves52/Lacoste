package expo.modules.mozussd;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.PowerManager;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONObject;

/** SMS outbound queue worker (ported from Kotlin object to break Java↔Kotlin cycle). */
public final class SmsForwarder {
  public static final SmsForwarder INSTANCE = new SmsForwarder();

  private final AtomicBoolean busy = new AtomicBoolean(false);
  private final ExecutorService executor = Executors.newSingleThreadExecutor();
  private volatile boolean restored = false;
  private volatile long lastStartedAt = 0L;
  private volatile long lastFinishedAt = 0L;
  private volatile long lastAttemptAt = 0L;

  private SmsForwarder() {}

  public Map<String, Object> status() {
    Map<String, Object> m = new HashMap<>();
    m.put("busy", busy.get());
    m.put("lastStartedAt", lastStartedAt);
    m.put("lastFinishedAt", lastFinishedAt);
    m.put("lastAttemptAt", lastAttemptAt);
    return m;
  }

  public void kick(Context context) {
    kick(context, null);
  }

  public void kick(final Context context, final Runnable done) {
    final Context app = context.getApplicationContext();
    if (!busy.compareAndSet(false, true)) {
      if (done != null) done.run();
      return;
    }
    executor.execute(new Runnable() {
      @Override public void run() {
        lastStartedAt = System.currentTimeMillis();
        try {
          if (!restored) {
            SmsStore.INSTANCE.get(app).recover();
            restored = true;
          }
          int count = 0;
          while (count < 20) {
            SmsSettings settings = SmsSettings.INSTANCE;
            if (!settings.enabled(app) || !settings.smsPermission(app)) break;
            ConnectivityManager cm = (ConnectivityManager) app.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities caps = null;
            if (cm != null && cm.getActiveNetwork() != null) {
              caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
            }
            if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) break;
            JSONObject cfg = settings.raw(app);
            SmsStore store = SmsStore.INSTANCE.get(app);
            Map<String, Object> next = store.next(cfg.optBoolean("enabled"), cfg.optBoolean("paymentEnabled"));
            if (next == null) break;
            long id = ((Number) next.get("id")).longValue();
            if (!store.markSending(id)) { count++; continue; }
            lastAttemptAt = System.currentTimeMillis();
            PowerManager.WakeLock lock = null;
            try {
              PowerManager pm = (PowerManager) app.getSystemService(Context.POWER_SERVICE);
              lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Lacoste:SmsDelivery");
              lock.acquire(660000L);
              boolean payment = "pagamento".equals(String.valueOf(next.get("channel")));
              JSONObject payload;
              if (payment) {
                payload = new JSONObject()
                  .put("eventId", next.get("sms_id"))
                  .put("text", next.get("body"))
                  .put("sender", next.get("sender"))
                  .put("receivedAt", next.get("received_at"))
                  .put("sentAt", next.get("sent_at"))
                  .put("sim", next.get("sim") != null ? next.get("sim") : JSONObject.NULL);
              } else {
                payload = new JSONObject().put("texto", next.get("body"));
              }
              String token = SmsSecrets.INSTANCE.open(String.valueOf(next.get("key")));
              byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
              SmsHttpResult result = SmsHttpDelivery.INSTANCE.send(
                String.valueOf(next.get("url")), token, String.valueOf(next.get("sms_id")), bytes, 600000, payment);
              SmsHttpResult safe = token.isEmpty() ? result
                : new SmsHttpResult(result.getStatus(), result.getHttp(),
                    result.getResponse().replace(token, "[chave oculta]"), result.getDetail());
              int attempts = next.get("attempts") instanceof Number ? ((Number) next.get("attempts")).intValue() + 1 : 1;
              store.finish(id, safe, attempts);
              settings.note(app, safe.getDetail());
            } catch (Exception e) {
              int attempts = 1;
              try { if (next.get("attempts") instanceof Number) attempts = ((Number) next.get("attempts")).intValue() + 1; } catch (Exception ignored) {}
              store.finish(id, new SmsHttpResult("UNCERTAIN", null, "", "Falha no processamento: " + e.getClass().getSimpleName()), attempts);
            } finally {
              if (lock != null && lock.isHeld()) lock.release();
            }
            count++;
          }
        } catch (Exception e) {
          SmsSettings.INSTANCE.note(app, "Falha ao processar a fila SMS (" + e.getClass().getSimpleName() + "); os registos foram conservados");
        } finally {
          lastFinishedAt = System.currentTimeMillis();
          busy.set(false);
          if (SmsSettings.INSTANCE.enabled(app)) SmsDeliveryJob.INSTANCE.schedule(app);
          if (done != null) done.run();
        }
      }
    });
  }

  /** Compatibility for decompiled Java: kick$default(INSTANCE, ctx, null, 2, null) */
  public static void kick$default(SmsForwarder self, Context context, Runnable done, int mask, Object marker) {
    if ((mask & 2) != 0) done = null;
    (self != null ? self : INSTANCE).kick(context, done);
  }
}
