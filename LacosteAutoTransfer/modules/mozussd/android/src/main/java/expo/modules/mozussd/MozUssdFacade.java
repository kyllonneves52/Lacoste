package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** Stable API for Kotlin Expo module (reflection-based). */
public final class MozUssdFacade {
  private MozUssdFacade() {}

  private static Object instance(String simpleName) {
    try {
      Class<?> c = Class.forName("expo.modules.mozussd." + simpleName);
      Field f;
      try {
        f = c.getField("INSTANCE");
      } catch (NoSuchFieldException nf) {
        f = c.getDeclaredField("INSTANCE");
        f.setAccessible(true);
      }
      return f.get(null);
    } catch (Exception e) {
      throw new RuntimeException("Classe nativa em falta: expo.modules.mozussd." + simpleName + " — " + e.getClass().getSimpleName() + ": " + e.getMessage(), e);
    }
  }

  private static Object instanceOrNull(String simpleName) {
    try { return instance(simpleName); } catch (Throwable t) { return null; }
  }

  private static Object call(Object target, String method, Class<?>[] types, Object... args) {
    try {
      Method m = target.getClass().getMethod(method, types);
      return m.invoke(target, args);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  private static Object callStatic(String simpleName, String method, Class<?>[] types, Object... args) {
    try {
      Class<?> c = Class.forName("expo.modules.mozussd." + simpleName);
      Method m = c.getMethod(method, types);
      return m.invoke(null, args);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public static void boot(Context c) {
    try { callStatic("LacostePushService", "sync", new Class<?>[]{Context.class}, c); } catch (Throwable ignored) {}
    try { UssdSession.INSTANCE.restoreInterrupted(c); } catch (Throwable ignored) {}
    try {
      Map<String, Object> remote = remoteConfig(c);
      if (Boolean.TRUE.equals(remote.get("enabled"))) ClientesMbAgent.INSTANCE.resume(c.getApplicationContext());
      call(instance("AutomationService"), "reconcile", new Class<?>[]{Context.class}, c);
    } catch (Throwable ignored) {}
    try {
      Object settings = instance("SmsSettings");
      Boolean enabled = (Boolean) call(settings, "enabled", new Class<?>[]{Context.class}, c);
      if (Boolean.TRUE.equals(enabled)) {
        Object fwd = instance("SmsForwarder");
        try { call(fwd, "kick", new Class<?>[]{Context.class, Runnable.class}, c, null); }
        catch (Throwable t) { call(fwd, "kick", new Class<?>[]{Context.class}, c); }
      }
    } catch (Throwable ignored) {}
  }

  public static Map<String, Object> serviceStatus(Context c) {
    Map<String, Object> out = new HashMap<>();
    try {
      Object acc = instance("UssdAccessibilityService");
      out.put("accessibilityEnabled", call(acc, "isEnabled", new Class<?>[]{Context.class}, c));
      Object inst = null;
      try { inst = acc.getClass().getField("instance").get(acc); } catch (Throwable ignored) {}
      out.put("accessibilityConnected", inst != null);
    } catch (Throwable t) {
      out.put("accessibilityEnabled", false);
      out.put("accessibilityConnected", false);
    }
    out.put("callPermission", c.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
        == android.content.pm.PackageManager.PERMISSION_GRANTED);
    try { out.put("active", UssdSession.INSTANCE.active()); }
    catch (Throwable t) { out.put("active", false); }
    out.put("requireExpectedText", false);
    out.put("executionMode", "SEQUENCE_ONLY");
    return out;
  }

  /** Always return a React Native bridge-compatible map. Never leak org.json.JSONObject. */
  @SuppressWarnings("unchecked")
  public static Map<String, Object> remoteConfig(Context c) {
    try {
      Object value = call(instance("UssdRemoteAgent"), "config", new Class<?>[]{Context.class}, c);
      if (value instanceof Map) return (Map<String, Object>) value;
    } catch (Throwable ignored) {}
    return new HashMap<>();
  }

  public static Object remoteStatus() {
    try { return call(instance("UssdRemoteAgent"), "status", new Class<?>[]{}); }
    catch (Throwable t) { return Collections.emptyMap(); }
  }

  public static Map<String, Object> orderExecutorStatus(Context c) {
    try {
      // Referência directa evita ClassNotFoundException se R8 falhar nas keep rules
      @SuppressWarnings("unchecked") Map<String, Object> result =
          (Map<String, Object>) LacosteOrderExecutor.INSTANCE.status(c);
      return result;
    } catch (Throwable t) {
      Map<String, Object> out = new HashMap<>();
      out.put("executor", "LacosteOrderExecutor");
      out.put("available", false);
      out.put("error", t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()));
      return out;
    }
  }

  @SuppressWarnings("unchecked")
  public static List<Map<String, Object>> orderHistory(Context c) {
    try { return LacosteOrderExecutor.INSTANCE.history(c); }
    catch (Throwable t) { return Collections.emptyList(); }
  }

  @SuppressWarnings("unchecked")
  public static Map<String, Object> configureRemote(Context c, String raw) {
    try {
      JSONObject cfg = new JSONObject(raw == null ? "{}" : raw);
      Object value = call(instance("UssdRemoteAgent"), "configure", new Class<?>[]{Context.class, JSONObject.class}, c, cfg);
      // Guarda credenciais para o FCM e o motor de pedidos (exemplo)
      try {
        android.content.SharedPreferences.Editor ed = c.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE).edit();
        if (cfg.has("baseUrl")) ed.putString("baseUrl", cfg.optString("baseUrl"));
        if (cfg.has("deviceId")) ed.putString("deviceId", cfg.optString("deviceId"));
        if (cfg.has("deviceToken")) ed.putString("deviceToken", cfg.optString("deviceToken"));
        if (cfg.has("pullUrl")) ed.putString("pullUrl", cfg.optString("pullUrl"));
        if (cfg.has("resultUrl")) ed.putString("resultUrl", cfg.optString("resultUrl"));
        ed.putBoolean("enabled", cfg.optBoolean("enabled", true));
        if (cfg.has("expiresAt")) ed.putString("expiresAt", cfg.optString("expiresAt"));
        ed.apply();
        // Bloqueio de executor quando licença expira
        try {
          if (cfg.has("expiresAt") && cfg.optString("expiresAt").length() > 8) {
            com.lacoste.auto.Prefs.setDeviceExpiresAt(c, cfg.optString("expiresAt"));
          }
          if (cfg.has("deviceToken") && cfg.optString("deviceToken").length() > 5) {
            com.lacoste.auto.Prefs.setToken(c, cfg.optString("deviceToken"));
          }
          if (cfg.has("baseUrl") && cfg.optString("baseUrl").length() > 5) {
            com.lacoste.auto.Prefs.setUrlPainel(c, cfg.optString("baseUrl"));
          }
        } catch (Throwable ignored) {}
        String pending = c.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE).getString("pendingFcmToken", "");
        if (pending != null && pending.length() > 10) {
          LacostePushService.registerToken(c, pending);
        }
        LacostePushService.sync(c);
      } catch (Throwable ignored) {}

      // UNE o motor do exemplo.zip: MonitorService + ApiClient + UssdTransferManager
      try {
        java.util.Map<String, Object> bridgeCfg = new java.util.HashMap<>();
        bridgeCfg.put("baseUrl", cfg.optString("baseUrl", ""));
        bridgeCfg.put("deviceToken", cfg.optString("deviceToken", ""));
        bridgeCfg.put("deviceId", cfg.optString("deviceId", ""));
        bridgeCfg.put("simPreference", cfg.optInt("simPreference", 1));
        boolean started = LegacyOrderBridge.configureAndStart(c, bridgeCfg);
        if (value instanceof Map) {
          @SuppressWarnings("unchecked") java.util.Map<String, Object> m = (java.util.Map<String, Object>) value;
          m.put("legacyOrderEngine", started);
          m.put("orderEngine", started ? "MonitorService+UssdTransferManager" : "remote-agent-only");
          return m;
        }
      } catch (Throwable t) {
        android.util.Log.w("MozUssdFacade", "LegacyOrderBridge: " + t.getMessage());
      }

      if (value instanceof Map) return (Map<String, Object>) value;
      return remoteConfig(c);
    } catch (Exception e) {
      throw new RuntimeException("Não foi possível guardar a configuração da automação: " + e.getMessage(), e);
    }
  }

  public static Map<String, Object> smsConfig(Context c) {
    Object settings = instanceOrNull("SmsSettings");
    if (settings != null) {
      try {
        Object value = call(settings, "view", new Class<?>[]{Context.class}, c);
        if (value instanceof JSONObject) return jsonToMap((JSONObject) value);
        if (value instanceof Map) {
          @SuppressWarnings("unchecked") Map<String, Object> map = (Map<String, Object>) value;
          return map;
        }
      } catch (Throwable ignored) {}
    }
    try {
      android.content.SharedPreferences prefs = c.getApplicationContext().getSharedPreferences("sms_settings", Context.MODE_PRIVATE);
      return jsonToMap(new JSONObject(prefs.getString("config", "{}")));
    } catch (Throwable ignored) {}
    return new HashMap<>();
  }

  public static Map<String, Object> configureSms(Context c, String raw) {
    JSONObject input;
    try { input = new JSONObject(raw == null ? "{}" : raw); } catch (Exception e) { input = new JSONObject(); }
    // Preferência: SmsSettings nativo
    Object settings = instanceOrNull("SmsSettings");
    if (settings != null) {
      try {
        Object value = call(settings, "configure", new Class<?>[]{Context.class, JSONObject.class}, c, input);
        if (value instanceof JSONObject) return jsonToMap((JSONObject) value);
        if (value instanceof Map) {
          @SuppressWarnings("unchecked") Map<String, Object> map = (Map<String, Object>) value;
          return map;
        }
      } catch (Throwable t) {
        // fallback abaixo
      }
    }
    // Fallback local: guarda em SharedPreferences sem depender da classe SmsSettings
    try {
      android.content.SharedPreferences prefs = c.getApplicationContext().getSharedPreferences("sms_settings", Context.MODE_PRIVATE);
      JSONObject cur;
      try { cur = new JSONObject(prefs.getString("config", "{}")); } catch (Exception e) { cur = new JSONObject(); }
      java.util.Iterator<String> it = input.keys();
      while (it.hasNext()) {
        String k = it.next();
        cur.put(k, input.get(k));
      }
      prefs.edit().putString("config", cur.toString()).apply();
      try {
        Object fwd = instanceOrNull("SmsForwarder");
        if (fwd != null) call(fwd, "kick", new Class<?>[]{Context.class, String.class}, c, null);
      } catch (Throwable ignored) {}
      return jsonToMap(cur);
    } catch (Exception e) {
      throw new RuntimeException("Não foi possível guardar a configuração SMS: " + e.getMessage(), e);
    }
  }

  /** Converts Android JSON objects recursively to types supported by the Expo bridge. */
  private static Map<String, Object> jsonToMap(JSONObject json) {
    Map<String, Object> out = new HashMap<>();
    if (json == null) return out;
    java.util.Iterator<String> keys = json.keys();
    while (keys.hasNext()) {
      String key = keys.next();
      Object value = json.opt(key);
      if (value == JSONObject.NULL) value = null;
      else if (value instanceof JSONObject) value = jsonToMap((JSONObject) value);
      else if (value instanceof org.json.JSONArray) value = jsonToList((org.json.JSONArray) value);
      out.put(key, value);
    }
    return out;
  }

  private static List<Object> jsonToList(org.json.JSONArray array) {
    List<Object> out = new java.util.ArrayList<>();
    if (array == null) return out;
    for (int i = 0; i < array.length(); i++) {
      Object value = array.opt(i);
      if (value == JSONObject.NULL) value = null;
      else if (value instanceof JSONObject) value = jsonToMap((JSONObject) value);
      else if (value instanceof org.json.JSONArray) value = jsonToList((org.json.JSONArray) value);
      out.add(value);
    }
    return out;
  }

  public static Object smsHistory(Context c) {
    try {
      Object store = call(instance("SmsStore"), "get", new Class<?>[]{Context.class}, c);
      return call(store, "history", new Class<?>[]{});
    } catch (Throwable t) { return Collections.emptyList(); }
  }

  public static Object clearSmsHistory(Context c) {
    try {
      Object store = call(instance("SmsStore"), "get", new Class<?>[]{Context.class}, c);
      return call(store, "clearFinished", new Class<?>[]{});
    } catch (Throwable t) { return null; }
  }

  public static void kickSms(Context c) {
    try {
      Object fwd = instance("SmsForwarder");
      try { call(fwd, "kick", new Class<?>[]{Context.class, Runnable.class}, c, null); }
      catch (Throwable t) { call(fwd, "kick", new Class<?>[]{Context.class}, c); }
    } catch (Throwable ignored) {}
  }


  public static Map<String, Object> startSession(Context c, String code, int sim, String stepsJson, String mode, String jobId, boolean awaitCarrier, boolean requireExpected, String expect) {
    try {
      List<UssdStep> steps;
      try {
        steps = MozUssdModuleKt.parseSteps(new org.json.JSONArray(stepsJson == null || stepsJson.trim().isEmpty() ? "[]" : stepsJson));
      } catch (Exception parseError) {
        throw new IllegalArgumentException("Lista de passos USSD inválida: " + parseError.getMessage(), parseError);
      }
      // Direct class reference guarantees UssdSession is linked into the Android module.
      // Current engine supports the carrier-final flag; expected-text policy remains explicitly disabled.
      return UssdSession.INSTANCE.start(c, code, sim, steps, mode, jobId, awaitCarrier);
    } catch (Exception e) {
      throw new RuntimeException("Falha ao iniciar sessão USSD: " + e.getMessage(), e);
    }
  }

  public static Object cancelSession() {
    try { return UssdSession.INSTANCE.cancel(); }
    catch (Throwable t) { return null; }
  }

  public static void openAccessibilitySettings(Context c) {
    Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    c.startActivity(i);
  }

  public static Map<String, Object> diagnostics(Context c) {
    Map<String, Object> out = new HashMap<>();
    out.put("service", "MozUssd");
    try { out.put("activeSession", UssdSession.INSTANCE.active()); }
    catch (Throwable t) { out.put("activeSession", false); }
    try { out.put("remote", remoteStatus()); } catch (Throwable ignored) {}
    try { out.put("orderExecutor", orderExecutorStatus(c)); } catch (Throwable ignored) {}
    try { out.put("sms", smsConfig(c)); } catch (Throwable ignored) {}
    return out;
  }
  private static android.content.SharedPreferences appPrefs(Context c) {
    return c.getApplicationContext().getSharedPreferences("lacoste_ui_state", Context.MODE_PRIVATE);
  }

  private static void ensureDailyCounters(Context c) {
    String today = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date());
    android.content.SharedPreferences p = appPrefs(c);
    if (!today.equals(p.getString("counter_day", ""))) {
      p.edit().putString("counter_day", today).putInt("used_sim1", 0).putInt("used_sim2", 0).apply();
    }
  }

  public static String androidId(Context c) {
    try {
      String id = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ANDROID_ID);
      if (id != null && id.trim().length() >= 8) return id.trim();
    } catch (Throwable ignored) {}
    try {
      String id2 = android.provider.Settings.Secure.getString(c.getApplicationContext().getContentResolver(), "android_id");
      if (id2 != null && id2.trim().length() >= 8) return id2.trim();
    } catch (Throwable ignored) {}
    try {
      // Fallback estável por instalação (não muda entre aberturas da mesma instalação)
      android.content.SharedPreferences p = appPrefs(c);
      String cached = p.getString("cached_android_id", "");
      if (cached != null && cached.trim().length() >= 8) return cached.trim();
      String gen = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
      p.edit().putString("cached_android_id", gen).apply();
      return gen;
    } catch (Throwable ignored) {}
    return "";
  }

  public static boolean setFixedNumber(Context c, int sim, String raw) {
    if (sim != 1 && sim != 2) return false;
    String n = raw == null ? "" : raw.replaceAll("\\D", "");
    if (!n.isEmpty() && !n.matches("^(84|85)\\d{7}$")) return false;
    appPrefs(c).edit().putString(sim == 1 ? "fixed_sim1" : "fixed_sim2", n).apply();
    return true;
  }

  public static void resetDailyLimit(Context c, int sim) {
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("SIM deve ser 1 ou 2");
    ensureDailyCounters(c);
    appPrefs(c).edit().putInt(sim == 1 ? "used_sim1" : "used_sim2", 0).apply();
  }

  public static void resetAllDailyLimits(Context c) {
    ensureDailyCounters(c);
    appPrefs(c).edit().putInt("used_sim1", 0).putInt("used_sim2", 0).apply();
  }

  public static void setCreditSimPreference(Context c, int sim) {
    if (sim < 0 || sim > 2) throw new IllegalArgumentException("SIM preferencial inválido");
    appPrefs(c).edit().putInt("credit_sim", sim).apply();
  }

  public static void recordTransferSuccess(Context c, int sim) {
    if (sim != 1 && sim != 2) return;
    ensureDailyCounters(c);
    android.content.SharedPreferences p = appPrefs(c);
    String key = sim == 1 ? "used_sim1" : "used_sim2";
    p.edit().putInt(key, Math.min(10, p.getInt(key, 0) + 1)).apply();
  }

  public static void setBalance(Context c, int sim, String balance) {
    if (sim != 1 && sim != 2) return;
    appPrefs(c).edit().putString(sim == 1 ? "balance_sim1" : "balance_sim2", balance == null ? "—" : balance).apply();
  }

  public static Map<String, Object> fullStatus(Context c) {
    Map<String, Object> out = new HashMap<>();
    try { out.put("session", UssdSession.INSTANCE.snapshot()); } catch (Throwable t) { out.put("session", null); }
    try { out.put("remote", remoteStatus()); } catch (Throwable ignored) {}
    try { out.put("orderExecutor", orderExecutorStatus(c)); } catch (Throwable ignored) {}
    try { out.put("sms", smsConfig(c)); } catch (Throwable ignored) {}
    ensureDailyCounters(c);
    android.content.SharedPreferences p = appPrefs(c);
    out.put("numeroFixoSim1", p.getString("fixed_sim1", ""));
    out.put("numeroFixoSim2", p.getString("fixed_sim2", ""));
    out.put("simCreditoDisponivel", p.getInt("credit_sim", 0));
    out.put("transferenciasRestantesSim1", Math.max(0, 10 - p.getInt("used_sim1", 0)));
    out.put("transferenciasRestantesSim2", Math.max(0, 10 - p.getInt("used_sim2", 0)));
    try { out.put("saldoSim1", p.getString("balance_sim1", "—")); } catch (Throwable ignored) {}
    try { out.put("saldoSim2", p.getString("balance_sim2", "—")); } catch (Throwable ignored) {}
    return out;
  }

  public static Map<String, Object> permissionStatus(Context c) {
    Map<String, Object> out = new HashMap<>();
    out.put("phone", c.checkSelfPermission(android.Manifest.permission.CALL_PHONE) == android.content.pm.PackageManager.PERMISSION_GRANTED
        && c.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED);
    out.put("sms", c.checkSelfPermission(android.Manifest.permission.RECEIVE_SMS) == android.content.pm.PackageManager.PERMISSION_GRANTED);
    out.put("notifications", android.os.Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED);
    try {
      Object acc = instance("UssdAccessibilityService");
      out.put("accessibility", call(acc, "isEnabled", new Class<?>[]{Context.class}, c));
    } catch (Throwable t) { out.put("accessibility", false); }
    try {
      android.os.PowerManager pm = (android.os.PowerManager)c.getSystemService(Context.POWER_SERVICE);
      out.put("batteryExempt", android.os.Build.VERSION.SDK_INT < 23 || pm.isIgnoringBatteryOptimizations(c.getPackageName()));
    } catch (Throwable t) { out.put("batteryExempt", false); }
    out.put("background", appPrefs(c).getBoolean("background_enabled", false));
    return out;
  }

  public static void openBatteryOptimizationSettings(Context c) {
    Intent i;
    if (android.os.Build.VERSION.SDK_INT >= 23) {
      i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
          android.net.Uri.parse("package:" + c.getPackageName()));
    } else {
      i = new Intent(Settings.ACTION_SETTINGS);
    }
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    c.startActivity(i);
  }

  public static void openBackgroundSettings(Context c) {
    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        android.net.Uri.parse("package:" + c.getPackageName()));
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    c.startActivity(i);
  }

  public static boolean startBackgroundMonitor(Context c) {
    appPrefs(c).edit().putBoolean("background_enabled", true).apply();
    boolean ok = false;
    // 1) Motor exemplo (MonitorService + UssdTransferManager) — fluxo do interrogatório
    try {
      java.util.Map<String, Object> cfg = remoteConfig(c);
      if (cfg == null) cfg = new java.util.HashMap<>();
      android.content.SharedPreferences rp = c.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE);
      if (!cfg.containsKey("baseUrl") || String.valueOf(cfg.get("baseUrl")).isEmpty())
        cfg.put("baseUrl", rp.getString("baseUrl", ""));
      if (!cfg.containsKey("deviceToken") || String.valueOf(cfg.get("deviceToken")).isEmpty())
        cfg.put("deviceToken", rp.getString("deviceToken", ""));
      if (!cfg.containsKey("deviceId") || String.valueOf(cfg.get("deviceId")).isEmpty())
        cfg.put("deviceId", rp.getString("deviceId", ""));
      boolean started = LegacyOrderBridge.configureAndStart(c.getApplicationContext(), cfg);
      ok = started || ok;
      try { com.lacoste.auto.ApiClient.sincronizarFcmAgora(c.getApplicationContext()); } catch (Throwable ignored) {}
    } catch (Throwable t) {
      android.util.Log.w("MozUssdFacade", "startBackgroundMonitor bridge: " + t.getMessage());
    }
    // 2) Agente Lacoste (pull) em paralelo como fallback
    try {
      ClientesMbAgent.INSTANCE.resume(c.getApplicationContext());
      Object service = instance("AutomationService");
      call(service, "reconcile", new Class<?>[]{Context.class}, c.getApplicationContext());
      ok = true;
    } catch (Throwable t) {
      android.util.Log.w("MozUssdFacade", "startBackgroundMonitor agent: " + t.getMessage());
    }
    return ok;
  }

  public static boolean stopBackgroundMonitor(Context c) {
    appPrefs(c).edit().putBoolean("background_enabled", false).apply();
    try { LegacyOrderBridge.stop(c.getApplicationContext()); } catch (Throwable ignored) {}
    try {
      ClientesMbAgent.INSTANCE.pause(c.getApplicationContext());
      UssdRemoteAgent.INSTANCE.detach("ui-stop");
      Object service = instance("AutomationService");
      call(service, "reconcile", new Class<?>[]{Context.class}, c.getApplicationContext());
      return true;
    } catch (Throwable t) { return false; }
  }

  public static List<Map<String, Object>> ussdHistory(Context c) {
    return UssdStorage.INSTANCE.history(c);
  }

  public static boolean clearDiagnostics(Context c) {
    try {
      UssdStorage.INSTANCE.prefs(c).edit().remove("history").apply();
      return true;
    } catch (Throwable t) { return false; }
  }

  public static Map<String, Object> consultBalance(Context c, int sim) {
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    List<UssdStep> steps = new ArrayList<>();
    steps.add(new UssdStep("7", null));
    steps.add(new UssdStep("2", null));
    Map<String, Object> result = UssdSession.INSTANCE.start(c, "*162#", sim - 1, steps, "BALANCE", "manual-balance-" + System.currentTimeMillis(), false);
    return result;
  }

  public static Map<String, Object> sendManualTransfer(Context c, int mb, String number, int sim) {
    ensureDailyCounters(c);
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    String n = number == null ? "" : number.replaceAll("\\D", "");
    if (n.isEmpty()) n = appPrefs(c).getString("fixed_sim" + sim, "");
    if (!n.matches("^(84|85)\\d{7}$")) throw new IllegalArgumentException("Número inválido: use 9 dígitos começando por 84 ou 85.");
    if (mb < 100 || mb > 10240) throw new IllegalArgumentException("Quantidade deve estar entre 100 e 10240 MB.");
    if (appPrefs(c).getInt("used_sim" + sim, 0) >= 10) throw new IllegalStateException("Limite diário de 10 transferências atingido no SIM " + sim + ".");
    UssdSession.INSTANCE.releaseStale(120000L);
    if (UssdSession.INSTANCE.active()) throw new IllegalStateException("Já existe uma sessão USSD em execução. Aguarde terminar.");
    List<UssdStep> steps = new ArrayList<>();
    steps.add(new UssdStep("7", null));
    steps.add(new UssdStep("2", null));
    steps.add(new UssdStep(String.valueOf(mb), null));
    steps.add(new UssdStep(n, null));
    return UssdSession.INSTANCE.start(c, "*162#", sim - 1, steps, "TRANSFER", "manual-transfer-" + System.currentTimeMillis(), true);
  }


  /** Crédito Vodacom: fluxo de menu do layout de referência (*111# -> 11 -> 4 -> valor número). */
  public static Map<String, Object> sendCreditTransfer(Context c, String valueMt, String number, int sim) {
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    String n = number == null ? "" : number.replaceAll("\\D", "");
    if (!n.matches("^(84|85)\\d{7}$")) throw new IllegalArgumentException("Número inválido: use 9 dígitos começando por 84 ou 85.");
    String value = valueMt == null ? "" : valueMt.trim().replace(',', '.');
    double amount;
    try { amount = Double.parseDouble(value); } catch (Exception e) { throw new IllegalArgumentException("Valor de crédito inválido."); }
    if (!Double.isFinite(amount) || amount <= 0) throw new IllegalArgumentException("O valor de crédito deve ser maior que zero.");
    if (UssdSession.INSTANCE.active()) throw new IllegalStateException("Já existe uma sessão USSD em execução. Aguarde terminar.");
    return UssdSession.INSTANCE.startCreditTransfer(c, value, n, sim);
  }


}
