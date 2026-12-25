package expo.modules.mozussd

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Central LACOSTE AUTO order executor.
 * The legacy agent delegates here; UssdSession remains the single USSD engine.
 */
object LacosteOrderExecutor {
  private const val PREFS = "clientes_mb_agent"
  private const val WORK = "clientesmb.work"
  private val busy = AtomicBoolean(false)

  private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

  fun running(c: Context): Boolean = prefs(c).getBoolean("running", false)

  fun hasWork(c: Context): Boolean {
    val p = prefs(c)
    val raw = p.getString(WORK, null)
    if (raw == null) {
      val flag = p.getBoolean("hasWork", false)
      if (flag) p.edit().putString("lastError", "Existe uma tarefa marcada como ativa, mas o seu registo local não está disponível. Nova transferência bloqueada por segurança.").apply()
      return flag
    }
    return try {
      val phase = JSONObject(raw).optString("phase")
      val active = phase.isNotBlank() && phase !in listOf("DONE", "FAILED", "CANCELLED")
      if (!active) p.edit().putBoolean("hasWork", false).apply()
      active
    } catch (_: Exception) {
      // Never discard a possibly submitted job and then pull another one: that could duplicate a transfer.
      p.edit().putBoolean("hasWork", true)
        .putString("lastError", "Estado local da tarefa inválido. A fila foi bloqueada para evitar uma transferência duplicada.").apply()
      true
    }
  }

  fun ownsSession(c: Context, remoteJobId: String?): Boolean {
    if (remoteJobId.isNullOrBlank()) return false
    return remoteJobId == prefs(c).getString("ownerJobId", "")
  }

  fun pause(c: Context) {
    // Pausar não apaga a tarefa nem um resultado pendente de entrega.
    prefs(c).edit().putBoolean("running", false).apply()
  }

  fun resume(c: Context) {
    prefs(c).edit().putBoolean("running", true).apply()
    UssdRemoteAgent.INSTANCE.attach(c.applicationContext, "order-executor-resume")
  }

  fun status(c: Context): Map<String, Any?> {
    val w = current(c)
    return mapOf(
      "executor" to "LacosteOrderExecutor",
      "running" to running(c),
      "hasWork" to hasWork(c),
      "busy" to busy.get(),
      "phase" to w.optString("phase", "IDLE"),
      "jobId" to w.optString("jobId", ""),
      "lastError" to prefs(c).getString("lastError", ""),
      "lastActivityAt" to prefs(c).getLong("lastActivityAt", 0L),
      "lastApiSuccessAt" to prefs(c).getLong("lastApiSuccessAt", 0L)
    )
  }

  fun history(c: Context): List<Map<String, Any?>> {
    val raw = prefs(c).getString("history", "[]") ?: "[]"
    return try {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { i ->
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        val item = linkedMapOf<String, Any?>()
        val keys = o.keys()
        while (keys.hasNext()) { val k = keys.next(); item[k] = bridgeValue(o.opt(k)) }
        item
      }
    } catch (_: Exception) { emptyList() }
  }

  private fun bridgeValue(value: Any?): Any? = when {
    value == null || value === JSONObject.NULL -> null
    value is JSONObject -> {
      val out = linkedMapOf<String, Any?>()
      val keys = value.keys()
      while (keys.hasNext()) { val key = keys.next(); out[key] = bridgeValue(value.opt(key)) }
      out
    }
    value is JSONArray -> (0 until value.length()).map { bridgeValue(value.opt(it)) }
    value is Number || value is String || value is Boolean -> value
    else -> value.toString()
  }

  private fun recordHistory(c: Context, payload: JSONObject) {
    try {
      val p = prefs(c)
      val old = try { JSONArray(p.getString("history", "[]")) } catch (_: Exception) { JSONArray() }
      val next = JSONArray().put(payload)
      for (i in 0 until minOf(old.length(), 99)) next.put(old.getJSONObject(i))
      val result = payload.optJSONObject("result")
      val failure = if (payload.optString("state") == "FAILED" || payload.optString("state") == "UNKNOWN") {
        result?.optString("error", "Resultado da operadora não confirmado.") ?: "Resultado da operadora não confirmado."
      } else ""
      p.edit().putString("history", next.toString())
        .putString("lastError", failure)
        .putLong("lastActivityAt", System.currentTimeMillis()).apply()
    } catch (e: Exception) {
      prefs(c).edit().putString("lastError", "Falha ao guardar histórico local: ${e.message ?: e.javaClass.simpleName}")
        .putLong("lastActivityAt", System.currentTimeMillis()).apply()
    }
  }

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
      val cfg = loadAgentConfig(app) ?: run {
        prefs(app).edit().putString("lastError", "Configuração incompleta: confirma URL da API, Android ID e token do dispositivo.")
          .putLong("lastActivityAt", System.currentTimeMillis()).apply()
        return false
      }
      // Advance existing work
      val work = current(app)
      if (work.length() > 0) {
        if (work.optString("phase") == "RESULT_PENDING") {
          if (System.currentTimeMillis() >= work.optLong("nextAttemptAt", 0L)) postResult(app, cfg, work)
          return true
        }
        advanceWork(app, cfg, work)
        return true
      }
      // Pull new work
      pullAndStart(app, cfg)
    } catch (e: Exception) {
      prefs(app).edit().putString("lastError", "${e.javaClass.simpleName}: ${e.message ?: "erro"}")
        .putLong("lastActivityAt", System.currentTimeMillis()).apply()
      note(app, "Executor Lacoste: ${e.javaClass.simpleName}: ${e.message ?: "erro"}")
      try { com.lacoste.auto.AppLog.add(app, "LACOSTE_EXECUTOR_ERROR", "${e.javaClass.simpleName}: ${e.message ?: "erro"}") } catch (_: Throwable) {}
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
      val job = resp.optJSONObject("job")
      if (job == null) {
        val now = System.currentTimeMillis()
        val last = prefs(c).getLong("lastEmptyPullTraceAt", 0L)
        if (now - last >= 60000L) {
          prefs(c).edit().putLong("lastEmptyPullTraceAt", now).apply()
          trace(c, cfg, JSONObject(), "PULL_EMPTY", "Android consultou a fila; não havia pedidos disponíveis.")
        }
        return false
      }
      val arr = job.optJSONArray("steps") ?: JSONArray()
      val isStock = job.optString("type") == "stock"
      val work = JSONObject()
        .put("config", cfg)
        .put("type", job.optString("type").lowercase())
        .put("stockRepetitions", job.optInt("repetitions"))
        .put("stockTarget", job.optString("targetValue"))
        .put("numero", job.optString("numero"))
        .put("valorMT", job.optString("valorMT"))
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
      trace(c, cfg, work, "ANDROID_JOB_RECEIVED", "Pedido recebido e guardado localmente pelo Android.")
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
              trace(c, cfg, work, "USSD_START_REQUESTED", "A iniciar fluxo USSD de STOCK.")
              val started = UssdSession.INSTANCE.startStock(c, work.optInt("stockRepetitions"), work.optString("stockTarget"), work.optInt("sim", 1), work.optString("jobId"))
              if (started["state"]?.toString() == "FAILED") {
                queueStartFailure(c, cfg, work, started["error"]?.toString() ?: "Não foi possível iniciar STOCK.")
              } else {
                work.put("phase", "TRANSFER_WAIT").put("phaseAt", System.currentTimeMillis()); saveWork(c, work)
              }
            } catch (e: Exception) {
              queueStartFailure(c, cfg, work, "Falha ao iniciar STOCK: ${e.message ?: e.javaClass.simpleName}")
            }
            return
          }
          val sim = work.optInt("sim", 1).coerceIn(1, 2)
          try {
            trace(c, cfg, work, "USSD_START_REQUESTED", "A iniciar sessão USSD.", detail = JSONObject().put("simSlot", sim).put("type", work.optString("type")))
            val started: Map<String, Any?> = if (work.optString("type") == "credito" || work.optString("type") == "saldo") {
              // Uses the same *100# balance precheck + *111# transfer flow as manual credit.
              UssdSession.INSTANCE.startCreditTransfer(
                c, work.optString("valorMT"), work.optString("numero"), sim, work.optString("jobId")
              )
            } else {
              val arr = work.optJSONArray("steps") ?: JSONArray()
              val steps = mutableListOf<UssdStep>()
              for (i in 0 until arr.length()) {
                val item = arr.opt(i)
                if (item is JSONObject) steps.add(UssdStep(item.optString("input", ""), item.optString("expect").takeIf { it.isNotBlank() }))
                else if (item != null) steps.add(UssdStep(item.toString(), null))
              }
              // Keep the native TRANSFER flow so its existing balance precheck and 180 ms
              // accessibility cadence remain active. Do not replace or speed up UssdSession.
              UssdSession.INSTANCE.start(c, work.optString("ussdCode"), sim - 1, steps, "TRANSFER", work.optString("jobId"), true)
            }
            if (started["state"]?.toString() == "FAILED") {
              queueStartFailure(c, cfg, work, started["error"]?.toString() ?: "A sessão USSD não iniciou.")
            } else {
              work.put("phase", "TRANSFER_WAIT").put("phaseAt", System.currentTimeMillis())
              saveWork(c, work)
            }
          } catch (e: Exception) {
            queueStartFailure(c, cfg, work, "Falha ao iniciar operação USSD: ${e.message ?: e.javaClass.simpleName}")
          }
        } else {
          val snap = UssdSession.INSTANCE.snapshot()
          val state = snap["state"]?.toString() ?: "UNKNOWN"
          if (state in listOf("SUCCESS", "COMPLETED", "FAILED", "UNKNOWN", "CANCELLED")) {
            prepareResult(c, cfg, work)
          } else if (!UssdSession.INSTANCE.active() && state !in listOf("RUNNING", "MENU_DETECTED", "WAITING_CARRIER")) {
            val failed = JSONObject(snap as Map<*, *>).put("state", "UNKNOWN")
              .put("error", "A sessão USSD terminou sem um estado final reconhecido.")
            work.put("resultPayload", JSONObject().put("jobId", work.optString("jobId"))
              .put("state", "UNKNOWN").put("simSlot", work.optInt("sim", 1)).put("result", failed))
            work.put("phase", "RESULT_PENDING").put("attempts", 0).put("nextAttemptAt", 0L)
            saveWork(c, work); prepareResult(c, cfg, work)
          } else if (work.optString("type") == "stock" && System.currentTimeMillis() - work.optLong("phaseAt") > 5000L) {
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
          UssdSession.INSTANCE.finish(UssdSession.State.FAILED, "Falha ao iniciar USSD: ${e.message ?: e.javaClass.simpleName}")
          work.put("phase", "TRANSFER_WAIT").put("phaseAt", System.currentTimeMillis())
          saveWork(c, work)
          note(c, "Executor USSD: ${e.javaClass.simpleName}: ${e.message ?: "erro"}")
        }
      }
      phase.endsWith("_WAIT") -> {
        if (UssdSession.INSTANCE.active()) return
        // Session finished — post result
        prepareResult(c, cfg, work)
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

  private fun queueStartFailure(c: Context, cfg: JSONObject, work: JSONObject, message: String) {
    val result = JSONObject()
      .put("state", "FAILED")
      .put("transport", work.optString("type"))
      .put("jobId", work.optString("jobId"))
      .put("error", message)
      .put("finishedAt", System.currentTimeMillis())
    val payload = JSONObject()
      .put("jobId", work.optString("jobId"))
      .put("state", "FAILED")
      .put("simSlot", work.optInt("sim", 1))
      .put("error", message)
      .put("result", result)
    work.put("resultPayload", payload)
      .put("phase", "RESULT_PENDING")
      .put("attempts", 0)
      .put("nextAttemptAt", 0L)
      .put("phaseAt", System.currentTimeMillis())
    saveWork(c, work)
    trace(c, cfg, work, "USSD_START_FAILED", message, "error")
    note(c, message)
    postResult(c, cfg, work)
  }

  private fun prepareResult(c: Context, cfg: JSONObject, work: JSONObject) {
    if (work.optString("phase") == "RESULT_PENDING") return
    val snap = UssdSession.INSTANCE.snapshot()
    val state = when (snap["state"]?.toString()) {
      "SUCCESS", "COMPLETED" -> "SUCCESS"
      "FAILED" -> "FAILED"
      "CANCELLED" -> "CANCELLED"
      else -> "UNKNOWN"
    }
    val result = JSONObject(snap as Map<*, *>)
    trace(c, cfg, work, "USSD_RESULT_CAPTURED", "Sessão USSD terminou; resultado preparado para a API.", if (state == "SUCCESS") "info" else "warning", result)
    val payload = JSONObject()
      .put("jobId", work.optString("jobId"))
      .put("state", state)
      .put("simSlot", work.optInt("sim", 1))
      .put("result", result)
    work.put("resultPayload", payload)
      .put("phase", "RESULT_PENDING")
      .put("attempts", 0)
      .put("nextAttemptAt", 0L)
      .put("phaseAt", System.currentTimeMillis())
    saveWork(c, work)
    postResult(c, cfg, work)
  }

  private fun postResult(c: Context, cfg: JSONObject, work: JSONObject) {
    val payload = work.optJSONObject("resultPayload") ?: run {
      work.put("phase", "TRANSFER_WAIT")
      saveWork(c, work)
      prepareResult(c, cfg, work)
      return
    }
    val sent = if (work.optBoolean("apiMode")) {
      requestApi(c, cfg, true, payload)?.let { it.optInt("httpStatus", 0) in 200..299 && it.optBoolean("ok", true) } == true
    } else {
      val legacyPayload = JSONObject()
        .put("claimId", work.optString("claimId"))
        .put("receiptId", work.optLong("receiptId"))
        .put("deviceId", work.optString("deviceId"))
        .put("session", payload.optJSONObject("result") ?: JSONObject())
        .put("phase", "DONE")
      request(c, cfg, work.optString("claimId"), legacyPayload, true)?.let { it.optInt("httpStatus", 0) in 200..299 } == true
    }
    if (sent) {
      val state = payload.optString("state", "UNKNOWN")
      trace(c, cfg, work, "API_RESULT_ACKNOWLEDGED", "API confirmou a receção do resultado final.", if (state == "SUCCESS") "info" else "warning", payload)
      if (state == "SUCCESS") {
        try { MozUssdFacade.recordTransferSuccess(c, work.optInt("sim", 1)) } catch (_: Throwable) {}
      }
      recordHistory(c, JSONObject()
        .put("jobId", work.optString("jobId"))
        .put("type", work.optString("type"))
        .put("state", state)
        .put("sim", work.optInt("sim", 1))
        .put("finishedAt", System.currentTimeMillis())
        .put("result", payload.optJSONObject("result") ?: JSONObject()))
      note(c, "LACOSTE: resultado ${state} confirmado pela API")
      clearWork(c)
    } else {
      val attempts = work.optInt("attempts", 0) + 1
      val delay = minOf(60000L, 5000L * attempts.coerceAtMost(12))
      work.put("attempts", attempts)
        .put("nextAttemptAt", System.currentTimeMillis() + delay)
        .put("phase", "RESULT_PENDING")
      saveWork(c, work)
      trace(c, cfg, work, "API_RESULT_PENDING", "API ainda não confirmou o resultado; será tentado novamente.", "warning", JSONObject().put("attempt", attempts).put("httpStatus", payload.optInt("httpStatus", 0)))
      prefs(c).edit().putString("lastError", "Resultado ainda não confirmado pela API (tentativa ${attempts}).")
        .putLong("lastActivityAt", System.currentTimeMillis()).apply()
      note(c, "LACOSTE: API não confirmou o resultado; será reenviado automaticamente.")
    }
  }

  private fun trace(c: Context, cfg: JSONObject, work: JSONObject, stage: String, message: String, level: String = "info", detail: JSONObject = JSONObject()) {
    var conn: HttpURLConnection? = null
    try {
      val base = cfg.optString("baseUrl").trimEnd('/')
      val id = cfg.optString("deviceId", device(c)).ifBlank { device(c) }
      val token = cfg.optString("deviceToken")
      if (base.isBlank() || id.isBlank() || token.isBlank()) return
      val body = JSONObject().put("orderId", work.optString("jobId")).put("stage", stage)
        .put("level", level).put("message", message).put("detail", detail).toString().toByteArray(Charsets.UTF_8)
      conn = (URL("$base/devices/$id/trace").openConnection() as HttpURLConnection).apply {
        connectTimeout = 5000; readTimeout = 5000; requestMethod = "POST"; doOutput = true
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("X-Device-ID", id)
        setRequestProperty("X-Android-ID", id)
        setRequestProperty("Content-Type", "application/json; charset=utf-8")
      }
      conn.outputStream.use { it.write(body) }
      val code = conn.responseCode
      if (code !in 200..299) note(c, "TRACE: API recusou evento $stage (HTTP $code)")
    } catch (e: Exception) {
      // Observabilidade nunca deve bloquear nem repetir uma transferência.
      note(c, "TRACE local: $stage — ${e.javaClass.simpleName}: ${e.message ?: "erro"}")
    } finally {
      try { com.lacoste.auto.AppLog.add(c, "LACOSTE_TRACE", "$stage | $message") } catch (_: Throwable) {}
      conn?.disconnect()
    }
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
      if (code in 200..299) {
        prefs(c).edit().remove("lastError").putLong("lastApiSuccessAt", System.currentTimeMillis()).apply()
      }
      if (code !in 200..299) {
        val detail = json.optString("message", json.optString("error", text.take(180)))
        val message = "API remota HTTP $code: ${detail.ifBlank { "resposta sem detalhe" }}"
        prefs(c).edit().putString("lastError", message).putLong("lastActivityAt", System.currentTimeMillis()).apply()
        note(c, message)
      }
      json
    } catch (e: Exception) {
      val message = "API remota ${e.javaClass.simpleName}: ${e.message ?: "sem detalhe"}"
      prefs(c).edit().putString("lastError", message).putLong("lastActivityAt", System.currentTimeMillis()).apply()
      note(c, message)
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
