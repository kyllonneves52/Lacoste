package expo.modules.mozussd

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.PowerManager
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object SmsForwarder {
  private val busy = AtomicBoolean(false)
  private val executor = Executors.newSingleThreadExecutor()
  @Volatile private var restored = false
  @Volatile private var lastStartedAt = 0L
  @Volatile private var lastFinishedAt = 0L
  @Volatile private var lastAttemptAt = 0L

  fun status(): Map<String, Any> = mapOf("busy" to busy.get(), "lastStartedAt" to lastStartedAt, "lastFinishedAt" to lastFinishedAt, "lastAttemptAt" to lastAttemptAt)

  fun kick(context: Context, done: (() -> Unit)? = null) {
    val app = context.applicationContext
    if (!busy.compareAndSet(false, true)) { done?.invoke(); return }
    executor.execute {
      lastStartedAt = System.currentTimeMillis()
      try {
        if (!restored) { SmsStore.INSTANCE.get(app).recover(); restored = true }
        var count = 0
        while (count < 20) {
          val settings = SmsSettings.INSTANCE
          if (!settings.enabled(app) || !settings.smsPermission(app)) break
          val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
          val caps = cm?.activeNetwork?.let { cm.getNetworkCapabilities(it) }
          if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) break
          val cfg = settings.raw(app)
          val store = SmsStore.INSTANCE.get(app)
          val next = store.next(cfg.optBoolean("enabled"), cfg.optBoolean("paymentEnabled")) ?: break
          val id = (next["id"] as Number).toLong()
          if (!store.markSending(id)) { count++; continue }
          lastAttemptAt = System.currentTimeMillis()
          var lock: PowerManager.WakeLock? = null
          try {
            val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Lacoste:SmsDelivery")
            lock.acquire(660_000L)
            val payment = next["channel"]?.toString() == "pagamento"
            val payload = if (payment) JSONObject().put("eventId", next["sms_id"]).put("text", next["body"]).put("sender", next["sender"]).put("receivedAt", next["received_at"]).put("sentAt", next["sent_at"]).put("sim", next["sim"] ?: JSONObject.NULL) else JSONObject().put("texto", next["body"])
            val token = SmsSecrets.INSTANCE.open(next["key"].toString())
            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            val result = SmsHttpDelivery.INSTANCE.send(next["url"].toString(), token, next["sms_id"].toString(), bytes, 600000, payment)
            val safe = if (token.isNotEmpty()) SmsHttpResult(result.status, result.http, result.response.replace(token, "[chave oculta]"), result.detail) else result
            store.finish(id, safe, (next["attempts"] as Number).toInt() + 1)
            settings.note(app, safe.detail)
          } catch (e: Exception) {
            store.finish(id, SmsHttpResult("UNCERTAIN", null, "", "Falha no processamento: ${e.javaClass.simpleName}"), (next["attempts"] as? Number)?.toInt()?.plus(1) ?: 1)
          } finally { if (lock?.isHeld == true) lock.release() }
          count++
        }
      } catch (e: Exception) {
        SmsSettings.INSTANCE.note(app, "Falha ao processar a fila SMS (${e.javaClass.simpleName}); os registos foram conservados")
      } finally {
        lastFinishedAt = System.currentTimeMillis()
        busy.set(false)
        if (SmsSettings.INSTANCE.enabled(app)) SmsDeliveryJob.INSTANCE.schedule(app)
        done?.invoke()
      }
    }
  }
}
