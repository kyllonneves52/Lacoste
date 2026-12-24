package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import com.lacoste.auto.Prefs;
import com.lacoste.auto.MonitorService;
import java.util.Map;

/** Connects the current Lacoste pairing to the recovered native order engine. */
public final class LegacyOrderBridge {
  private static volatile boolean started = false;
  private LegacyOrderBridge() {}

  public static synchronized boolean configureAndStart(Context context, Map<String, Object> cfg) {
    try {
      Context c = context.getApplicationContext();
      String base = value(cfg.get("baseUrl"));
      String token = value(cfg.get("deviceToken"));
      String deviceId = value(cfg.get("deviceId"));
      if (base.isEmpty() || token.isEmpty() || deviceId.isEmpty()) return false;
      if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
      String androidId = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
      if (androidId == null || androidId.trim().isEmpty()) androidId = deviceId;
      // Association/token remain those issued by the current Lacoste API.
      Prefs.setUrlPainel(c, base);
      Prefs.setToken(c, token);
      Prefs.setAndroidIdLocal(c, androidId);
      Prefs.setStatusDispositivo(c, "online");
      Prefs.setComunicacaoAtiva(c, true);
      Prefs.setSimAtivo(c, Math.max(1, Math.min(2, number(cfg.get("simPreference"), 1))));
      Intent i = new Intent(c, MonitorService.class);
      i.setAction(MonitorService.ACTION_WAKE);
      try {
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
        started = true;
      } catch (Throwable t) {
        AppLogSafe.note(context, "MonitorService start: " + t.getMessage());
        return false;
      }
      // FCM sync after bridge
      try { com.lacoste.auto.ApiClient.sincronizarFcmAgora(c); } catch (Throwable ignored) {}
      return true;
    } catch (Throwable t) {
      AppLogSafe.note(context, "Motor recuperado: " + t.getClass().getSimpleName() + ": " + t.getMessage());
      return false;
    }
  }

  public static synchronized void onStopped() { started = false; }

  public static synchronized void stop(Context context) {
    try {
      Prefs.setComunicacaoAtiva(context, false);
      context.getApplicationContext().stopService(new Intent(context, MonitorService.class));
    } catch (Throwable ignored) {}
    started = false;
  }

  public static boolean isAccessibilityEnabled(Context context) {
    try {
      android.view.accessibility.AccessibilityManager am =
          (android.view.accessibility.AccessibilityManager) context.getSystemService(Context.ACCESSIBILITY_SERVICE);
      if (am == null) return false;
      String expected = context.getPackageName() + "/com.lacoste.auto.UssdAccessibilityService";
      for (android.accessibilityservice.AccessibilityServiceInfo info :
          am.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
        if (info.getId() != null && info.getId().contains("com.lacoste.auto.UssdAccessibilityService")) return true;
      }
      return false;
    } catch (Throwable ignored) { return false; }
  }

  private static String value(Object o) { return o == null ? "" : String.valueOf(o).trim(); }
  private static int number(Object o, int fallback) { try { return Integer.parseInt(value(o)); } catch (Exception e) { return fallback; } }

  private static final class AppLogSafe {
    static void note(Context c, String message) {
      try { com.lacoste.auto.AppLog.add(c, "LegacyOrderBridge", message); } catch (Throwable ignored) {}
    }
  }
}
