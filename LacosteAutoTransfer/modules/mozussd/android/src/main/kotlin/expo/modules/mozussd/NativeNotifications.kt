package expo.modules.mozussd

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * SSE / native notifications agent — rewritten clean from DEX.
 */
object NativeNotifications {
  private const val PREFS = "native_notifications"
  private val main = Handler(Looper.getMainLooper())
  private val executor = Executors.newSingleThreadExecutor()
  private val listening = AtomicBoolean(false)
  private val generation = AtomicLong(0)

  private fun prefs(c: Context) =
    c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun enabled(c: Context): Boolean = prefs(c).getBoolean("enabled", false)

  fun pause(c: Context) {
    prefs(c).edit().putBoolean("enabled", false).apply()
    generation.incrementAndGet()
    listening.set(false)
  }

  fun detach() {
    generation.incrementAndGet()
    listening.set(false)
  }

  fun permission(c: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 33) {
      return c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    return true
  }

  fun smsAccount(c: Context): Pair<Long, String>? {
    val id = prefs(c).getLong("smsAccountId", -1L)
    val token = prefs(c).getString("smsAccountToken", null)
    if (id < 0 || token.isNullOrBlank()) return null
    return id to token
  }

  @JvmName("smsAccount\$mozusd_release")
  fun smsAccountMozusdRelease(c: Context): Pair<Long, String>? = smsAccount(c)

  fun logout(c: Context) {
    prefs(c).edit().remove("smsAccountId").remove("smsAccountToken").apply()
  }

  fun kick(c: Context) {
    val app = c.applicationContext
    if (!enabled(app)) return
    if (!listening.compareAndSet(false, true)) return
    val gen = generation.incrementAndGet()
    executor.execute {
      try {
        listenLoop(app, gen)
      } finally {
        listening.set(false)
        if (enabled(app) && generation.get() == gen) {
          main.postDelayed({ kick(app) }, 5000L)
        }
      }
    }
  }

  private fun listenLoop(c: Context, gen: Long) {
    val account = smsAccount(c) ?: return
    val (accountId, token) = account
    val base = prefs(c).getString("sseUrl", "https://automacao.mozchats.com/api/mobile/sse") ?: return
    val cursorKey = "cursor.$accountId"
    val after = prefs(c).getLong(cursorKey, 0L)
    val url = if (after > 0) "$base?after=$after" else base
    var conn: HttpURLConnection? = null
    try {
      conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15000
        readTimeout = 120000
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Accept", "text/event-stream")
      }
      if (conn.responseCode !in 200..299) {
        throw IllegalStateException("SSE HTTP ${conn.responseCode}")
      }
      BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
        while (generation.get() == gen) {
          val line = reader.readLine() ?: break
          if (line.startsWith("data:")) {
            val data = line.removePrefix("data:").trim()
            if (data.isNotBlank() && data != "{}") {
              handleEvent(c, data, cursorKey)
            }
          }
        }
      }
    } catch (e: Exception) {
      try { SmsSettings.INSTANCE.note(c, "Avisos SSE: ${e.javaClass.simpleName}") } catch (_: Exception) {}
    } finally {
      conn?.disconnect()
    }
  }

  private fun handleEvent(c: Context, data: String, cursorKey: String) {
    try {
      val json = JSONObject(data)
      val id = json.optLong("id", 0L)
      if (id > 0) prefs(c).edit().putLong(cursorKey, id).apply()
      val type = json.optString("type")
      when (type) {
        "OUTGOING_SMS", "sms_out" -> OutgoingSmsAgent.INSTANCE.tick(c)
        "CLIENTES_MB", "clientesmb" -> ClientesMbAgent.tick(c)
        "USSD_JOB" -> UssdRemoteAgent.INSTANCE.tick(c)
        else -> {
          if (json.has("texto") || json.has("body")) {
            // generic notification payload
          }
        }
      }
    } catch (_: Exception) {}
  }

  fun status(c: Context): JSONObject = JSONObject()
    .put("enabled", enabled(c))
    .put("listening", listening.get())
    .put("hasAccount", smsAccount(c) != null)
}
