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

    AsyncFunction("configureRemote") { raw: String ->
      MozUssdFacade.configureRemote(app(), raw)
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

    AsyncFunction("setRequireExpectedText") { _: Boolean ->
      false
    }
  }
}
