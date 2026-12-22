package expo.modules.mozussd

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * ClientesMB agent — rewritten clean from DEX classes3.
 * Handles pull of pending receipts, USSD transfer phases, and result postback.
 */
object ClientesMbAgent {
  private const val PREFS = "clientes_mb_agent"
  private const val ACTIVE = "clientesmb.active"
  private const val WORK = "clientesmb.work"
  private val main = Handler(Looper.getMainLooper())
  private val executor = Executors.newSingleThreadExecutor()
  private val busy = AtomicBoolean(false)
  private val lastPoll = ConcurrentHashMap<String, Long>()
  private val wakePending = ConcurrentHashMap.newKeySet<String>()

  private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun running(c: Context): Boolean = prefs(c).getBoolean("running", false)

  fun hasWork(c: Context): Boolean {
    if (prefs(c).getBoolean("hasWork", false)) return true
    val w = prefs(c).getString(WORK, null) ?: return false
    return try {
      val o = JSONObject(w)
      val phase = o.optString("phase")
      phase.isNotBlank() && phase !in listOf("DONE", "FAILED", "CANCELLED")
    } catch (_: Exception) { false }
  }

  fun ownsSession(c: Context, remoteJobId: String?): Boolean {
    if (remoteJobId.isNullOrBlank()) return false
    return remoteJobId == prefs(c).getString("ownerJobId", "")
  }

  fun pause(c: Context) {
    prefs(c).edit().putBoolean("running", false).putBoolean("hasWork", false).apply()
    busy.set(false)
  }

  fun resume(c: Context) {
    prefs(c).edit().putBoolean("running", true).apply()
  }

  fun status(c: Context): Map<String, Any?> = mapOf(
    "running" to running(c),
    "hasWork" to hasWork(c),
    "busy" to busy.get()
  )

  fun history(c: Context): List<Map<String, Any?>> = emptyList()

  fun current(c: Context): JSONObject {
    val w = prefs(c).getString(WORK, null) ?: return JSONObject()
    return try { JSONObject(w) } catch (_: Exception) { JSONObject() }
  }

  /** Main tick: pull pending work and advance phases. Returns true if work progressed. */
  fun tick(c: Context): Boolean {
    val app = c.applicationContext
    if (!busy.compareAndSet(false, true)) return false
    return try {
      val remote = UssdRemoteAgent.INSTANCE.config(app)
      if (remote["enabled"] != true && !prefs(app).getBoolean("running", false)) return false
      val cfg = loadAgentConfig(app) ?: return false
      // Advance existing work
      val work = current(app)
      if (work.length() > 0) {
        advanceWork(app, cfg, work)
        return true
      }
      // Pull new work
      pullAndStart(app, cfg)
    } catch (e: Exception) {
      note(app, "ClientesMB tick: ${e.javaClass.simpleName}")
      false
    } finally {
      busy.set(false)
    }
  }

  private fun loadAgentConfig(c: Context): JSONObject? {
    return try {
      val remote = UssdRemoteAgent.INSTANCE.config(c)
      val base = (remote["baseUrl"] as? String).orEmpty().trimEnd('/')
      val id = (remote["deviceId"] as? String).orEmpty().ifBlank { device(c) }
      val token = (remote["deviceToken"] as? String).orEmpty()
      if (base.isNotBlank() && token.isNotBlank() && id.isNotBlank()) {
        JSONObject().put("apiMode", true).put("baseUrl", base).put("deviceId", id)
          .put("deviceToken", token).put("pullUrl", "$base/devices/$id/pull")
          .put("resultUrl", "$base/devices/$id/result")
      } else {
        val pull = remote["pullUrl"] as? String
        val result = remote["resultUrl"] as? String
        val key = remote["encryptedKey"] as? String ?: SmsSettings.INSTANCE.raw(c).optString("encryptedKey")
        if (pull.isNullOrBlank() && result.isNullOrBlank()) {
          val saved = prefs(c).getString("config", null) ?: return null
          JSONObject(saved)
        } else JSONObject().put("pullUrl", pull ?: "").put("resultUrl", result ?: "").put("encryptedKey", key ?: "")
      }
    } catch (_: Exception) { null }
  }

  private fun pullAndStart(c: Context, cfg: JSONObject): Boolean {
    val claimId = device(c)
    val ready = !UssdSession.INSTANCE.active() && !hasWork(c)
    if (cfg.optBoolean("apiMode")) {
      if (!ready) return false
      val resp = requestApi(c, cfg, false, null) ?: return false
      val job = resp.optJSONObject("job") ?: return false
      val arr = job.optJSONArray("steps") ?: JSONArray()
      val isStock = job.optString("type") == "stock"
      val work = JSONObject()
        .put("config", cfg)
        .put("type", job.optString("type"))
        .put("stockRepetitions", job.optInt("repetitions"))
        .put("stockTarget", job.optString("targetValue"))
        .put("stockNumber", job.optString("number"))
        .put("apiMode", true)
        .put("jobId", job.optString("jobId"))
        .put("deviceId", cfg.optString("deviceId", claimId))
        .put("ussdCode", job.optString("ussdCode"))
        .put("sim", job.optInt("sim", 1))
        .put("steps", arr)
        .put("phase", "TRANSFER_START")
        .put("startedAt", System.currentTimeMillis())
        .put("phaseAt", System.currentTimeMillis())
      if (work.optString("jobId").isBlank() || (!isStock && (work.optString("ussdCode").isBlank() || arr.length() == 0))) return false
      prefs(c).edit().putString(WORK, work.toString()).putBoolean("hasWork", true)
        .putBoolean("running", true).putString("ownerJobId", work.optString("jobId")).apply()
      note(c, "VENDA AUTO: tarefa ${work.optString("jobId")} reservada")
      advanceWork(c, cfg, work)
      return true
    }
    val resp = request(c, cfg, claimId, null, ready) ?: return false
    if (!resp.optBoolean("encontrado")) return false
    val claim = resp.optString("claim_id")
    val recibo = resp.optJSONObject("recibo") ?: return false
    val work = JSONObject()
      .put("config", cfg)
      .put("claimId", claim)
      .put("deviceId", device(c))
      .put("receiptId", recibo.optLong("recibo_id"))
      .put("jobId", "clientesmb-${recibo.optLong("recibo_id")}-$claim")
      .put("receipt", recibo)
      .put("phase", "TRANSFER_START")
      .put("attempt", 0)
      .put("startedAt", System.currentTimeMillis())
      .put("phaseAt", System.currentTimeMillis())
    prefs(c).edit()
      .putString(WORK, work.toString())
      .putBoolean("hasWork", true)
      .putBoolean("running", true)
      .putString("ownerJobId", work.optString("jobId"))
      .apply()
    note(c, "ClientesMB: recibo ${recibo.optLong("recibo_id")} reservado")
    advanceWork(c, cfg, work)
    return true
  }

  private fun advanceWork(c: Context, cfg: JSONObject, work: JSONObject) {
    val phase = work.optString("phase")
    if (work.optBoolean("apiMode")) {
      if (phase == "TRANSFER_START" || phase == "TRANSFER_WAIT") {
        if (UssdSession.INSTANCE.active()) return
        if (phase == "TRANSFER_START") {
          if (work.optString("type") == "stock") {
            try {
              UssdSession.INSTANCE.startStock(c, work.optInt("stockRepetitions"), work.optString("stockTarget"), work.optString("stockNumber"), work.optInt("sim", 1))
              work.put("phase", "TRANSFER_WAIT").put("phaseAt", System.currentTimeMillis()); saveWork(c, work)
            } catch (e: Exception) { note(c, "Stock start: ${e.message}") }
            return
          }
          val arr = work.optJSONArray("steps") ?: JSONArray()
          val steps = mutableListOf<UssdStep>()
          for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            if (item is JSONObject) steps.add(UssdStep(item.optString("input", ""), item.optString("expect").takeIf { it.isNotBlank() }))
            else if (item != null) steps.add(UssdStep(item.toString(), null))
          }
          try {
            UssdSession.INSTANCE.start(c, work.optString("ussdCode"), (work.optInt("sim", 1) - 1).coerceIn(0, 1), steps, "REMOTE", work.optString("jobId"), true)
            work.put("phase", "TRANSFER_WAIT").put("phaseAt", System.currentTimeMillis())
            saveWork(c, work)
          } catch (e: Exception) { note(c, "Remote start USSD: ${e.javaClass.simpleName}") }
        } else {
          val snap = UssdSession.INSTANCE.snapshot()
          val state = snap["state"]?.toString() ?: "UNKNOWN"
          if (state in listOf("SUCCESS", "COMPLETED", "FAILED", "UNKNOWN", "CANCELLED")) postResult(c, cfg, work)
          else if (work.optString("type") == "stock" && System.currentTimeMillis() - work.optLong("phaseAt") > 5000L) {
            val progress = JSONObject().put("jobId", work.optString("jobId")).put("state", "RUNNING")
              .put("simSlot", work.optInt("sim", 1)).put("result", JSONObject(snap as Map<*, *>))
            requestApi(c, cfg, true, progress)
            work.put("phaseAt", System.currentTimeMillis()); saveWork(c, work)
          }
        }
      } else clearWork(c)
      return
    }
    when {
      phase == "TRANSFER_START" || phase == "TRANSFER_WAIT" -> {
        if (UssdSession.INSTANCE.active()) return
        val receipt = work.optJSONObject("receipt") ?: return
        val code = receipt.optString("codigo", "*").ifBlank { "*" }
        val sim = receipt.optInt("sim", 1)
        val steps = buildTransferSteps(receipt)
        try {
          UssdSession.INSTANCE.start(
            c, code, sim.coerceAtLeast(1) - 1, steps,
            "TRANSFER", work.optString("jobId"), true
          )
          work.put("phase", "TRANSFER_WAIT")
          work.put("phaseAt", System.currentTimeMillis())
          saveWork(c, work)
        } catch (e: Exception) {
          note(c, "ClientesMB start USSD: ${e.javaClass.simpleName}")
        }
      }
      phase.endsWith("_WAIT") -> {
        if (UssdSession.INSTANCE.active()) return
        // Session finished — post result
        postResult(c, cfg, work)
      }
      else -> {
        // unknown — clear
        clearWork(c)
      }
    }
  }

  private fun buildTransferSteps(receipt: JSONObject): List<UssdStep> {
    val steps = mutableListOf<UssdStep>()
    val arr = receipt.optJSONArray("passos")
    if (arr != null) {
      for (i in 0 until arr.length()) {
        val item = arr.opt(i)
        when (item) {
          is JSONObject -> steps.add(UssdStep(item.optString("input", ""), item.optString("expect").takeIf { it.isNotBlank() }))
          else -> steps.add(UssdStep(item.toString(), null))
        }
      }
    } else {
      val numero = receipt.optString("numero", "")
      val valor = receipt.optString("valor", "")
      if (numero.isNotBlank()) steps.add(UssdStep(numero, null))
      if (valor.isNotBlank()) steps.add(UssdStep(valor, null))
    }
    return steps
  }

  private fun postResult(c: Context, cfg: JSONObject, work: JSONObject) {
    val snap = UssdSession.INSTANCE.snapshot()
    if (work.optBoolean("apiMode")) {
      val state = when (snap["state"]?.toString()) {
        "SUCCESS", "COMPLETED" -> "SUCCESS"
        "FAILED" -> "FAILED"
        "CANCELLED" -> "CANCELLED"
        else -> "UNKNOWN"
      }
      val payload = JSONObject()
        .put("jobId", work.optString("jobId"))
        .put("state", state)
        .put("simSlot", work.optInt("sim", 1))
        .put("result", JSONObject(snap as Map<*, *>))
      if (state == "SUCCESS") {
        try { MozUssdFacade.recordTransferSuccess(c, work.optInt("sim", 1)) } catch (_: Throwable) {}
      }
      val sent = requestApi(c, cfg, true, payload) != null
      note(c, if (sent) "VENDA AUTO: resultado ${state} enviado" else "VENDA AUTO: falha ao entregar resultado")
      clearWork(c)
      return
    }
    val payload = JSONObject()
      .put("claimId", work.optString("claimId"))
      .put("receiptId", work.optLong("receiptId"))
      .put("deviceId", work.optString("deviceId"))
      .put("session", JSONObject(snap as Map<*, *>))
      .put("phase", "DONE")
    try {
      request(c, cfg, work.optString("claimId"), payload, true)
      note(c, "ClientesMB: resultado enviado")
    } catch (e: Exception) {
      note(c, "ClientesMB post: ${e.javaClass.simpleName}")
    }
    clearWork(c)
  }

  private fun saveWork(c: Context, work: JSONObject) {
    prefs(c).edit().putString(WORK, work.toString()).putBoolean("hasWork", true).apply()
  }

  private fun clearWork(c: Context) {
    prefs(c).edit().remove(WORK).putBoolean("hasWork", false).remove("ownerJobId").apply()
  }

  private fun device(c: Context): String =
    android.provider.Settings.Secure.getString(c.contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "unknown"

  private fun requestApi(c: Context, cfg: JSONObject, result: Boolean, payload: JSONObject?): JSONObject? {
    var conn: HttpURLConnection? = null
    return try {
      val url = cfg.optString(if (result) "resultUrl" else "pullUrl")
      if (url.isBlank()) return null
      conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12000; readTimeout = 15000; instanceFollowRedirects = false; useCaches = false
        requestMethod = "POST"
        setRequestProperty("Authorization", "Bearer ${cfg.optString("deviceToken")}")
        setRequestProperty("X-Device-ID", cfg.optString("deviceId", device(c)))
        setRequestProperty("X-Android-ID", cfg.optString("deviceId", device(c)))
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
      }
      val body = (payload ?: JSONObject().put("ready", true)).toString().toByteArray(Charsets.UTF_8)
      conn.doOutput = true; conn.setFixedLengthStreamingMode(body.size)
      conn.outputStream.use { it.write(body) }
      val code = conn.responseCode
      val stream = if (code >= 400) conn.errorStream else conn.inputStream
      val text = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
      val json = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
      json.put("httpStatus", code)
      if (code !in 200..299) note(c, "API remota HTTP $code")
      json
    } catch (e: Exception) {
      note(c, "API remota: ${e.javaClass.simpleName}")
      null
    } finally { conn?.disconnect() }
  }

  private fun note(c: Context, msg: String) {
    try { SmsSettings.INSTANCE.note(c, msg) } catch (_: Exception) {}
  }

  private fun request(c: Context, cfg: JSONObject, claimId: String, payload: JSONObject?, ready: Boolean): JSONObject? {
    val urlKey = if (payload == null) "pullUrl" else "resultUrl"
    val url = cfg.optString(urlKey)
    if (url.isBlank()) return null
    var conn: HttpURLConnection? = null
    return try {
      conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12000
        readTimeout = 15000
        instanceFollowRedirects = false
        useCaches = false
        requestMethod = if (payload == null) "GET" else "POST"
        setRequestProperty("Authorization", "Bearer ${SmsSecrets.INSTANCE.open(cfg.optString("encryptedKey"))}")
        setRequestProperty("X-MozUSSD-Claim", claimId)
        setRequestProperty("X-MozUSSD-Device", device(c))
        setRequestProperty("X-MozUSSD-Package-Flows", "1")
        setRequestProperty("X-MozUSSD-Ready", if (ready) "1" else "0")
      }
      if (payload != null) {
        val bytes = payload.toString().toByteArray(Charsets.UTF_8)
        conn.doOutput = true
        conn.setFixedLengthStreamingMode(bytes.size)
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.outputStream.use { it.write(bytes) }
      }
      val code = conn.responseCode
      val stream = if (code >= 400) conn.errorStream else conn.inputStream
      val body = stream?.bufferedReader(Charsets.UTF_8)?.readText() ?: ""
      val json = try { JSONObject(body) } catch (_: Exception) { JSONObject() }
      json.put("httpStatus", code)
      json
    } catch (e: Exception) {
      note(c, "ClientesMB HTTP: ${e.javaClass.simpleName}")
      null
    } finally {
      conn?.disconnect()
    }
  }
}
