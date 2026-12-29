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
    // UNIÃO: só motor com.lacoste.auto — não inicia LacosteOrderExecutor/ClientesMbAgent/UssdRemoteAgent
    try { callStatic("LacostePushService", "sync", new Class<?>[]{Context.class}, c); } catch (Throwable ignored) {}
    try {
      Map<String, Object> remote = remoteConfig(c);
      if (Boolean.TRUE.equals(remote.get("enabled"))) {
        LegacyOrderBridge.configureAndStart(c.getApplicationContext(), remote);
      }
    } catch (Throwable ignored) {}
    // SMS forwarder mantém-se se estiver activo (ponto 7 / 8 SMS continua)
    try {
      Object settings = instance("SmsSettings");
      Boolean enabled = (Boolean) call(settings, "enabled", new Class<?>[]{Context.class}, c);
      if (Boolean.TRUE.equals(enabled)) {
        try { Class<?> svc = Class.forName("expo.modules.mozussd.SmsMonitorService"); svc.getMethod("start", Context.class).invoke(null, c); } catch (Throwable ignored) {
          try { Object poller = instance("SmsInboxPoller"); call(poller, "start", new Class<?>[]{Context.class}, c); } catch (Throwable ignored2) {}
        }
        try { Class.forName("expo.modules.mozussd.TokenRevalidator").getField("INSTANCE").get(null).getClass().getMethod("start", Context.class).invoke(Class.forName("expo.modules.mozussd.TokenRevalidator").getField("INSTANCE").get(null), c); } catch (Throwable ignored) {}
        Object fwd = instance("SmsForwarder");
        try { call(fwd, "kick", new Class<?>[]{Context.class, Runnable.class}, c, null); }
        catch (Throwable t) { call(fwd, "kick", new Class<?>[]{Context.class}, c); }
      }
    } catch (Throwable ignored) {}
  }

  public static Map<String, Object> serviceStatus(Context c) {
    Map<String, Object> out = new HashMap<>();
    // UNIÃO: estado da acessibilidade canónica com.lacoste.auto
    try {
      boolean en = LegacyOrderBridge.isAccessibilityEnabled(c);
      out.put("accessibilityEnabled", en);
      out.put("accessibilityConnected", en);
      out.put("accessibilityService", "com.lacoste.auto.UssdAccessibilityService");
    } catch (Throwable t) {
      out.put("accessibilityEnabled", false);
      out.put("accessibilityConnected", false);
    }
    out.put("callPermission", c.checkSelfPermission(android.Manifest.permission.CALL_PHONE)
        == android.content.pm.PackageManager.PERMISSION_GRANTED);
    try { out.put("active", UssdSession.INSTANCE.active() || com.lacoste.auto.UssdAccessibilityService.stockEmExecucao()); }
    catch (Throwable t) { out.put("active", com.lacoste.auto.UssdAccessibilityService.stockEmExecucao()); }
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
        ed.apply();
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
    // UNIÃO: UssdSession não executa. Use consultBalance / sendManualTransfer / startStock / MonitorService.
    Map<String, Object> blocked = new HashMap<>();
    blocked.put("ok", false);
    blocked.put("error", "UssdSession desactivado. Motor de execução: com.lacoste.auto.UssdTransferManager / MonitorService.");
    blocked.put("engine", "blocked");
    blocked.put("hint", "mode=" + mode + " jobId=" + jobId);
    return blocked;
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

  public static void openAppSettings(Context c) {
    try {
      Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
      i.setData(android.net.Uri.parse("package:" + c.getPackageName()));
      i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      c.startActivity(i);
    } catch (Throwable t) {
      openAccessibilitySettings(c);
    }
  }


  public static Map<String, Object> diagnostics(Context c) {
    Map<String, Object> out = new HashMap<>();
    out.put("service", "MozUssd");
    try { out.put("activeSession", UssdSession.INSTANCE.active() || com.lacoste.auto.UssdAccessibilityService.stockEmExecucao()); }
    catch (Throwable t) { out.put("activeSession", com.lacoste.auto.UssdAccessibilityService.stockEmExecucao()); }
    try { out.put("stock", com.lacoste.auto.UssdAccessibilityService.stockStatus()); } catch (Throwable ignored) {}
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

  public static Map<String, String> fixedNumbers(Context c) {
    android.content.SharedPreferences p = appPrefs(c);
    Map<String, String> out = new HashMap<>();
    out.put("sim1", p.getString("fixed_sim1", ""));
    out.put("sim2", p.getString("fixed_sim2", ""));
    return out;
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
    try { out.put("stock", com.lacoste.auto.UssdAccessibilityService.stockStatus()); } catch (Throwable ignored) {}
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
    // UNIÃO: apenas motor com.lacoste.auto (MonitorService)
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
      ok = started;
    } catch (Throwable t) {
      android.util.Log.w("MozUssdFacade", "startBackgroundMonitor bridge: " + t.getMessage());
    }
    // NÃO iniciar ClientesMbAgent / AutomationService / LacosteOrderExecutor
    return ok;
  }

  public static boolean stopBackgroundMonitor(Context c) {
    appPrefs(c).edit().putBoolean("background_enabled", false).apply();
    try { LegacyOrderBridge.stop(c.getApplicationContext()); } catch (Throwable ignored) {}
    // Para agentes legados se ainda existirem (não os inicia)
    try { ClientesMbAgent.INSTANCE.pause(c.getApplicationContext()); } catch (Throwable ignored) {}
    try { UssdRemoteAgent.INSTANCE.detach("ui-stop"); } catch (Throwable ignored) {}
    return true;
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

    /** UNIÃO: saldo via UssdTransferManager (motor com.lacoste.auto), NÃO UssdSession. */
  public static Map<String, Object> consultBalance(Context c, int sim) {
    ensureDailyCounters(c);
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
    final Map<String, Object> out = new HashMap<>();
    out.put("ok", false);
    out.put("engine", "UssdTransferManager");
    try {
      com.lacoste.auto.Prefs.setSimAtivo(c, sim);
    } catch (Throwable ignored) {}
    com.lacoste.auto.UssdTransferManager.consultarSaldo(c, sim, new com.lacoste.auto.UssdTransferManager.SaldoCallback() {
      @Override public void onErro(int s, String mensagem) {
        out.put("ok", false);
        out.put("sim", s);
        out.put("error", mensagem == null ? "erro" : mensagem);
        latch.countDown();
      }
      @Override public void onSaldoLido(int s, int saldoMB) {
        out.put("ok", true);
        out.put("sim", s);
        out.put("balanceMb", saldoMB);
        out.put("saldoMB", saldoMB);
        latch.countDown();
      }
    });
    try {
      if (!latch.await(120, java.util.concurrent.TimeUnit.SECONDS)) {
        out.put("ok", false);
        out.put("error", "Timeout a consultar saldo (motor antigo).");
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      out.put("ok", false);
      out.put("error", "Interrompido");
    }
    if (!Boolean.TRUE.equals(out.get("ok"))) {
      try { com.lacoste.auto.AppLog.add(c, "Consulta de saldo", "SIM " + sim + ": " + String.valueOf(out.get("error"))); } catch (Throwable ignored) {}
    }
    return out;
  }

  /** UNIÃO: transferência MB via UssdTransferManager. */
  public static Map<String, Object> sendManualTransfer(Context c, int mb, String number, int sim) {
    ensureDailyCounters(c);
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    String n = number == null ? "" : number.replaceAll("\\D", "");
    if (n.isEmpty()) n = appPrefs(c).getString("fixed_sim" + sim, "");
    if (!n.matches("^(84|85)\\d{7}$")) throw new IllegalArgumentException("Número inválido: use 9 dígitos começando por 84 ou 85.");
    if (mb < 100 || mb > 10240) throw new IllegalArgumentException("Quantidade deve estar entre 100 e 10240 MB.");
    if (appPrefs(c).getInt("used_sim" + sim, 0) >= 10) throw new IllegalStateException("Limite diário de 10 transferências atingido no SIM " + sim + ".");
    try { com.lacoste.auto.Prefs.setSimAtivo(c, sim); } catch (Throwable ignored) {}
    final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
    final Map<String, Object> out = new HashMap<>();
    out.put("ok", false);
    out.put("engine", "UssdTransferManager");
    out.put("mb", mb);
    out.put("number", n);
    out.put("sim", sim);
    com.lacoste.auto.UssdTransferManager.transferir(c, mb, n, new com.lacoste.auto.UssdTransferManager.ResultadoCallback() {
      @Override public void onErro(String mensagem) {
        out.put("ok", false);
        out.put("error", mensagem == null ? "erro" : mensagem);
        latch.countDown();
      }
      @Override public void onFalhaSaldoInsuficiente(String detalhes) {
        out.put("ok", false);
        out.put("error", "Saldo insuficiente: " + (detalhes == null ? "" : detalhes));
        latch.countDown();
      }
      @Override public void onSucesso(int s, int saldoRestanteMB) {
        out.put("ok", true);
        out.put("sim", s);
        out.put("saldoRestanteMB", saldoRestanteMB);
        try { appPrefs(c).edit().putInt("used_sim" + sim, appPrefs(c).getInt("used_sim" + sim, 0) + 1).apply(); } catch (Throwable ignored) {}
        latch.countDown();
      }
    });
    try {
      if (!latch.await(180, java.util.concurrent.TimeUnit.SECONDS)) {
        out.put("ok", false);
        out.put("error", "Timeout na transferência (motor antigo).");
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      out.put("ok", false);
      out.put("error", "Interrompido");
    }
    try {
      if (Boolean.TRUE.equals(out.get("ok"))) com.lacoste.auto.AppLog.add(c, "Transferência MB", "OK: " + mb + " MB para " + n + " (SIM " + sim + ").");
      else com.lacoste.auto.AppLog.add(c, "Transferência MB", "FALHOU: " + mb + " MB para " + n + " (SIM " + sim + "): " + String.valueOf(out.get("error")));
    } catch (Throwable ignored) {}
    return out;
  }

  /** UNIÃO: crédito via UssdTransferManager.transferirCredito. */
  public static Map<String, Object> sendCreditTransfer(Context c, String valueMt, String number, int sim) {
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    String n = number == null ? "" : number.replaceAll("\\D", "");
    if (!n.matches("^(84|85)\\d{7}$")) throw new IllegalArgumentException("Número inválido: use 9 dígitos começando por 84 ou 85.");
    String value = valueMt == null ? "" : valueMt.trim().replace(',', '.');
    double amount;
    try { amount = Double.parseDouble(value); } catch (Exception e) { throw new IllegalArgumentException("Valor de crédito inválido."); }
    if (!Double.isFinite(amount) || amount <= 0) throw new IllegalArgumentException("O valor de crédito deve ser maior que zero.");
    try { com.lacoste.auto.Prefs.setSimAtivo(c, sim); } catch (Throwable ignored) {}
    final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
    final Map<String, Object> out = new HashMap<>();
    out.put("ok", false);
    out.put("engine", "UssdTransferManager");
    // transferirCredito(Context, double/valor, numero, callback) — assinatura do motor antigo
    try {
      com.lacoste.auto.UssdTransferManager.transferirCredito(c, value, n, new com.lacoste.auto.UssdTransferManager.ResultadoCreditoCallback() {
        @Override public void onErro(String mensagem) {
          out.put("ok", false);
          out.put("error", mensagem == null ? "erro" : mensagem);
          latch.countDown();
        }
        @Override public void onSucesso(int s) {
          out.put("ok", true);
          out.put("sim", s);
          latch.countDown();
        }
      });
    } catch (Throwable t) {
      // fallback assinatura com double
      try {
        java.lang.reflect.Method m = com.lacoste.auto.UssdTransferManager.class.getMethod(
          "transferirCredito", Context.class, double.class, String.class, com.lacoste.auto.UssdTransferManager.ResultadoCreditoCallback.class);
        m.invoke(null, c, amount, n, new com.lacoste.auto.UssdTransferManager.ResultadoCreditoCallback() {
          @Override public void onErro(String mensagem) {
            out.put("ok", false); out.put("error", mensagem); latch.countDown();
          }
          @Override public void onSucesso(int s) {
            out.put("ok", true); out.put("sim", s); latch.countDown();
          }
        });
      } catch (Throwable t2) {
        out.put("ok", false);
        out.put("error", "transferirCredito: " + t.getMessage());
        latch.countDown();
      }
    }
    try {
      if (!latch.await(180, java.util.concurrent.TimeUnit.SECONDS)) {
        out.put("ok", false);
        out.put("error", "Timeout crédito (motor antigo).");
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      out.put("ok", false);
      out.put("error", "Interrompido");
    }
    try {
      if (Boolean.TRUE.equals(out.get("ok"))) com.lacoste.auto.AppLog.add(c, "Transferência de saldo", "OK: " + value + " MT para " + n + " (SIM " + sim + ").");
      else com.lacoste.auto.AppLog.add(c, "Transferência de saldo", "FALHOU: " + value + " MT para " + n + " (SIM " + sim + "): " + String.valueOf(out.get("error")));
    } catch (Throwable ignored) {}
    return out;
  }

  /** Stock operador: usa o ÚNICO serviço registado no Manifest (com.lacoste.auto). */
  public static Map<String, Object> startStock(Context c, int repetitions, String targetValue, int sim) {
    return startStockSequence(c, repetitions, targetValue, sim);
  }

  public static Map<String, Object> startStockSequence(Context c, int repetitions, int sim) {
    return startStockSequence(c, repetitions, "1", sim);
  }

  /** *109# → 2 → 3 → 3 → 2 → valor configurado; sem número fixo e sem pacote de internet 7. */
  public static Map<String, Object> startStockSequence(Context c, int repetitions, String targetValue, int sim) {
    if (sim != 1 && sim != 2) throw new IllegalArgumentException("Escolha SIM 1 ou SIM 2");
    if (repetitions < 1 || repetitions > 100) throw new IllegalArgumentException("Repetições devem estar entre 1 e 100");
    String target = targetValue == null ? "" : targetValue.trim();
    if (!target.matches("[0-9]{1,8}")) throw new IllegalArgumentException("Valor de stock inválido");
    if (!com.lacoste.auto.UssdAccessibilityService.estaAtivo()) {
      throw new IllegalStateException("Serviço de acessibilidade LACOSTE AUTO não está ligado. Ativa-o nas Definições do Android.");
    }
    com.lacoste.auto.UssdAccessibilityService.iniciarStock(c.getApplicationContext(), repetitions, target, sim,
      new com.lacoste.auto.UssdAccessibilityService.StockCallback() {
        @Override public void onComplete(boolean success, String summary) {
          com.lacoste.auto.AppLog.add(c, "STOCK", (success ? "Concluído: " : "Falhou: ") + summary);
        }
        @Override public void onError(String reason) {
          com.lacoste.auto.AppLog.add(c, "STOCK", "Não iniciado: " + reason);
        }
      });
    Map<String, Object> out = new HashMap<>();
    out.put("ok", true); out.put("state", "STARTING"); out.put("transport", "STOCK");
    out.put("code", "*109#"); out.put("stockTotal", repetitions); out.put("stockCurrent", 1);
    out.put("stockTarget", target); out.put("sim", sim); out.put("sequence", "2 → 3 → 3 → 2 → " + target);
    out.put("message", "STOCK iniciado no serviço de acessibilidade LACOSTE AUTO.");
    return out;
  }

  /** Bloqueia arranque genérico de sessão; os fluxos stock e pedidos remotos têm entradas dedicadas. */
  public static Map<String, Object> startSessionBlocked(Context c) {
    Map<String, Object> out = new HashMap<>();
    out.put("ok", false);
    out.put("error", "Arranque genérico de sessão bloqueado. Usa os fluxos dedicados de transferência ou stock.");
    return out;
  }

}
