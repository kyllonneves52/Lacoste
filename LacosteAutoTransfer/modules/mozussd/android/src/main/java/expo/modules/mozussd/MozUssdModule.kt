package expo.modules.mozussd

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.telephony.SubscriptionManager
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import org.json.JSONObject

class MozUssdModule : Module() {
  private fun app(): Context = requireNotNull(appContext.reactContext) { "Android context unavailable" }

  override fun definition() = ModuleDefinition {
    Name("MozUssd")
    OnCreate {
      val c = app().applicationContext
      LacostePushService.sync(c)
      UssdSession.INSTANCE.restoreInterrupted(c)
      AutomationService.INSTANCE.reconcile(c)
      if (SmsSettings.INSTANCE.enabled(c)) SmsForwarder.kick(c, null)
    }
    AsyncFunction("getSimCards") {
      val c = app()
      if (c.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) return@AsyncFunction emptyList<Map<String, Any?>>()
      val sm = c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
      (sm?.activeSubscriptionInfoList ?: emptyList()).sortedBy { it.simSlotIndex }.map {
        mapOf("slotIndex" to it.simSlotIndex, "subscriptionId" to it.subscriptionId,
          "carrierName" to (it.carrierName?.toString() ?: ""), "displayName" to (it.displayName?.toString() ?: ""))
      }
    }
    AsyncFunction("getServiceStatus") {
      val c = app()
      mapOf("accessibilityEnabled" to UssdAccessibilityService.INSTANCE.isEnabled(c),
        "accessibilityConnected" to (UssdAccessibilityService.INSTANCE.instance != null),
        "callPermission" to (c.checkSelfPermission(android.Manifest.permission.CALL_PHONE) == android.content.pm.PackageManager.PERMISSION_GRANTED),
        "active" to UssdSession.INSTANCE.active(), "requireExpectedText" to false, "executionMode" to "SEQUENCE_ONLY")
    }
    AsyncFunction("getRemoteConfig") { UssdRemoteAgent.INSTANCE.config(app()) }
    AsyncFunction("getRemoteStatus") { UssdRemoteAgent.INSTANCE.status() }
    AsyncFunction("configureRemote") { raw: String -> UssdRemoteAgent.INSTANCE.configure(app(), JSONObject(raw)) }
    AsyncFunction("getSmsConfig") { SmsSettings.INSTANCE.view(app()) }
    AsyncFunction("configureSms") { raw: String -> SmsSettings.INSTANCE.configure(app(), JSONObject(raw)) }
    AsyncFunction("getSmsHistory") { SmsStore.INSTANCE.get(app()).history() }
    AsyncFunction("clearSmsHistory") { SmsStore.INSTANCE.get(app()).clearFinished(); true }
    AsyncFunction("processPendingSms") { SmsForwarder.kick(app(), null); mapOf("started" to true) }
    AsyncFunction("pauseAutomation") { UssdRemoteAgent.INSTANCE.pause(app()); SmsSettings.INSTANCE.pause(app()); true }
    AsyncFunction("openAccessibilitySettings") { app().startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }
    AsyncFunction("openAppSettings") { app().startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(android.net.Uri.parse("package:${app().packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }
    AsyncFunction("openBatterySettings") { app().startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }
    AsyncFunction("openNotificationSettings") { app().startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, app().packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }
    AsyncFunction("getDiagnostics") { mapOf("service" to "MozUssd", "activeSession" to UssdSession.INSTANCE.active(), "remote" to UssdRemoteAgent.INSTANCE.status(), "sms" to SmsSettings.INSTANCE.view(app())) }
    AsyncFunction("setRequireExpectedText") { _: Boolean -> if (UssdSession.INSTANCE.active()) throw IllegalStateException("Não é possível alterar a proteção durante uma sessão"); false }
  }
}
