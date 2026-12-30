package expo.modules.mozussd

import android.content.Context
import android.telephony.SubscriptionManager
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class MozUssdModule : Module() {
  private fun app(): Context = requireNotNull(appContext.reactContext) { "Android context unavailable" }

  override fun definition() = ModuleDefinition {
    Name("MozUssd")

    OnCreate {
      MozUssdFacade.boot(app().applicationContext)
    }

    AsyncFunction("getSimCards") {
      val c = app()
      if (c.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
        return@AsyncFunction emptyList<Map<String, Any?>>()
      }
      val sm = c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
      (sm?.activeSubscriptionInfoList ?: emptyList()).sortedBy { it.simSlotIndex }.map {
        mapOf(
          "slotIndex" to it.simSlotIndex,
          "subscriptionId" to it.subscriptionId,
          "carrierName" to (it.carrierName?.toString() ?: ""),
          "displayName" to (it.displayName?.toString() ?: "")
        )
      }
    }

    AsyncFunction("getServiceStatus") {
      MozUssdFacade.serviceStatus(app())
    }

    AsyncFunction("getRemoteConfig") {
      MozUssdFacade.remoteConfig(app())
    }

    AsyncFunction("getRemoteStatus") {
      MozUssdFacade.remoteStatus()
    }

    AsyncFunction("getOrderExecutorHistory") {
      LacosteOrderExecutor.INSTANCE.history(app())
    }

    AsyncFunction("getLocalExecutionLog") {
      com.lacoste.auto.AppLog.ler(app())
    }

    AsyncFunction("getOrderExecutorStatus") {
      MozUssdFacade.orderExecutorStatus(app())
    }

    AsyncFunction("getOrderHistory") {
      MozUssdFacade.orderHistory(app())
    }

    AsyncFunction("configureRemote") { raw: String ->
      MozUssdFacade.configureRemote(app(), raw)
    }

    AsyncFunction("syncFcm") {
      try {
        expo.modules.mozussd.LacostePushService.sync(app())
        mapOf("ok" to true, "started" to true)
      } catch (t: Throwable) {
        mapOf("ok" to false, "error" to (t.message ?: t.javaClass.simpleName))
      }
    }

    AsyncFunction("getSmsConfig") {
      MozUssdFacade.smsConfig(app())
    }

    AsyncFunction("configureSms") { raw: String ->
      MozUssdFacade.configureSms(app(), raw)
    }

    AsyncFunction("getSmsHistory") {
      MozUssdFacade.smsHistory(app())
    }

    AsyncFunction("clearSmsHistory") {
      MozUssdFacade.clearSmsHistory(app())
    }

    AsyncFunction("kickSmsQueue") {
      MozUssdFacade.kickSms(app())
      true
    }

    AsyncFunction("getStatus") {
      MozUssdFacade.fullStatus(app())
    }

    AsyncFunction("startSession") { code: String, sim: Int, stepsJson: String, mode: String, jobId: String, awaitCarrier: Boolean, requireExpected: Boolean, expect: String ->
      MozUssdFacade.startSession(app(), code, sim, stepsJson, mode, jobId, awaitCarrier, requireExpected, expect)
    }

    AsyncFunction("cancelSession") {
      MozUssdFacade.cancelSession()
    }

    AsyncFunction("openAccessibilitySettings") {
      MozUssdFacade.openAccessibilitySettings(app())
      true
    }

    AsyncFunction("getDiagnostics") {
      MozUssdFacade.diagnostics(app())
    }

    AsyncFunction("getAndroidId") {
      MozUssdFacade.androidId(app())
    }

    AsyncFunction("copyToClipboard") { value: String ->
      val c = app().applicationContext
      val clipboard = c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
      clipboard.setPrimaryClip(android.content.ClipData.newPlainText("LACOSTE AUTO", value))
      true
    }

    AsyncFunction("getPermissionStatus") {
      MozUssdFacade.permissionStatus(app())
    }

    AsyncFunction("resetDailyLimit") { sim: Int ->
      MozUssdFacade.resetDailyLimit(app(), sim)
      true
    }

    AsyncFunction("resetAllDailyLimits") {
      MozUssdFacade.resetAllDailyLimits(app())
      true
    }

    AsyncFunction("getFixedNumbers") {
      MozUssdFacade.fixedNumbers(app())
    }

    AsyncFunction("setFixedNumber") { sim: Int, number: String ->
      MozUssdFacade.setFixedNumber(app(), sim, number)
    }

    AsyncFunction("setCreditSimPreference") { sim: Int ->
      MozUssdFacade.setCreditSimPreference(app(), sim)
      true
    }

    AsyncFunction("recordTransferSuccess") { sim: Int ->
      MozUssdFacade.recordTransferSuccess(app(), sim)
      true
    }

    AsyncFunction("setBalance") { sim: Int, balance: String ->
      MozUssdFacade.setBalance(app(), sim, balance)
      true
    }

    AsyncFunction("openBatteryOptimizationSettings") {
      MozUssdFacade.openBatteryOptimizationSettings(app())
      true
    }

    AsyncFunction("requestBatteryUnrestricted") {
      MozUssdFacade.openBatteryOptimizationSettings(app())
      true
    }

    AsyncFunction("openBackgroundSettings") {
      MozUssdFacade.openBackgroundSettings(app())
      true
    }

    AsyncFunction("startBackgroundMonitor") {
      MozUssdFacade.startBackgroundMonitor(app())
    }

    AsyncFunction("stopBackgroundMonitor") {
      MozUssdFacade.stopBackgroundMonitor(app())
    }

    AsyncFunction("getUssdHistory") {
      MozUssdFacade.ussdHistory(app())
    }

    AsyncFunction("clearDiagnostics") {
      MozUssdFacade.clearDiagnostics(app())
    }

    AsyncFunction("consultBalance") { sim: Int ->
      MozUssdFacade.consultBalance(app(), sim)
    }

    AsyncFunction("sendManualTransfer") { mb: Int, number: String, sim: Int ->
      MozUssdFacade.sendManualTransfer(app(), mb, number, sim)
    }

    AsyncFunction("sendCreditTransfer") { valueMt: String, number: String, sim: Int ->
      MozUssdFacade.sendCreditTransfer(app(), valueMt, number, sim)
    }

    AsyncFunction("startStock") { repetitions: Int, targetValue: String, sim: Int ->
      MozUssdFacade.startStock(app(), repetitions, targetValue, sim)
    }

    AsyncFunction("startStockSequence") { repetitions: Int, sim: Int ->
      MozUssdFacade.startStockSequence(app(), repetitions, sim)
    }

    AsyncFunction("startStockSequenceWithValue") { repetitions: Int, sim: Int, targetValue: String ->
      MozUssdFacade.startStockSequence(app(), repetitions, targetValue, sim)
    }

    AsyncFunction("setRequireExpectedText") { _: Boolean ->
      false
    }

    AsyncFunction("requestPhonePermission") {
      MozUssdFacade.openAppSettings(app())
      true
    }

    AsyncFunction("requestSmsPermissions") {
      MozUssdFacade.openAppSettings(app())
      true
    }

    AsyncFunction("requestSmsPermission") {
      MozUssdFacade.openAppSettings(app())
      true
    }

    AsyncFunction("requestNotificationPermission") {
      MozUssdFacade.openAppSettings(app())
      true
    }

    AsyncFunction("registerSmsDevice") {
      // Registo SMS via API é feito no bridge JS; aqui devolve estado local
      mapOf("ok" to true, "message" to "Use API registerSmsDevice no bridge")
    }

    AsyncFunction("searchReceiptById") { id: String ->
      mapOf("receipt" to mapOf("id" to id, "status" to "local_only"), "message" to "Pesquisa completa via API no bridge")
    }


    AsyncFunction("setAutoEnvio") { hora: String, destino: String, ativo: Boolean ->
      com.lacoste.auto.Prefs.setAutoEnvio(app(), hora, destino, ativo)
      mapOf("ok" to true, "hora" to hora, "destino" to destino, "ativo" to ativo)
    }

  }
}
