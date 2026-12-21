package expo.modules.mozussd;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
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
      Field f = c.getField("INSTANCE");
      return f.get(null);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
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
    try { call(instance("UssdSession"), "restoreInterrupted", new Class<?>[]{Context.class}, c); } catch (Throwable ignored) {}
    try { call(instance("AutomationService"), "reconcile", new Class<?>[]{Context.class}, c); } catch (Throwable ignored) {}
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
    try { out.put("active", call(instance("UssdSession"), "active", new Class<?>[]{})); }
    catch (Throwable t) { out.put("active", false); }
    out.put("requireExpectedText", false);
    out.put("executionMode", "SEQUENCE_ONLY");
    return out;
  }

  public static Object remoteConfig(Context c) {
    try { return call(instance("UssdRemoteAgent"), "config", new Class<?>[]{Context.class}, c); }
    catch (Throwable t) { return new JSONObject(); }
  }

  public static Object remoteStatus() {
    try { return call(instance("UssdRemoteAgent"), "status", new Class<?>[]{}); }
    catch (Throwable t) { return Collections.emptyMap(); }
  }

  public static Object configureRemote(Context c, String raw) {
    try {
      return call(instance("UssdRemoteAgent"), "configure", new Class<?>[]{Context.class, JSONObject.class}, c, new JSONObject(raw));
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public static Object smsConfig(Context c) {
    try { return call(instance("SmsSettings"), "view", new Class<?>[]{Context.class}, c); }
    catch (Throwable t) { return new JSONObject(); }
  }

  public static Object configureSms(Context c, String raw) {
    try {
      return call(instance("SmsSettings"), "configure", new Class<?>[]{Context.class, JSONObject.class}, c, new JSONObject(raw));
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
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

  public static Object fullStatus(Context c) {
    Map<String, Object> out = new HashMap<>();
    try { out.put("session", call(instance("UssdSession"), "snapshot", new Class<?>[]{})); } catch (Throwable t) { out.put("session", null); }
    try { out.put("remote", remoteStatus()); } catch (Throwable ignored) {}
    try { out.put("sms", smsConfig(c)); } catch (Throwable ignored) {}
    return out;
  }

  @SuppressWarnings("unchecked")
  public static Object startSession(Context c, String code, int sim, String stepsJson, String mode, String jobId, boolean awaitCarrier, boolean requireExpected, String expect) {
    try {
      Object session = instance("UssdSession");
      List<?> steps = Collections.emptyList();
      try {
        Class<?> kt = Class.forName("expo.modules.mozussd.MozUssdModuleKt");
        Method parse = kt.getMethod("parseSteps", org.json.JSONArray.class);
        steps = (List<?>) parse.invoke(null, new org.json.JSONArray(stepsJson == null ? "[]" : stepsJson));
      } catch (Throwable ignored) {}
      try {
        return call(session, "start", new Class<?>[]{Context.class, String.class, int.class, List.class, String.class, String.class, boolean.class, boolean.class, String.class},
            c, code, sim, steps, mode, jobId, awaitCarrier, requireExpected, expect);
      } catch (Throwable t) {
        return call(session, "start", new Class<?>[]{Context.class, String.class, int.class, List.class, String.class, String.class, boolean.class},
            c, code, sim, steps, mode, jobId, awaitCarrier);
      }
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  public static Object cancelSession() {
    try { return call(instance("UssdSession"), "cancel", new Class<?>[]{}); }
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
    try { out.put("activeSession", call(instance("UssdSession"), "active", new Class<?>[]{})); }
    catch (Throwable t) { out.put("activeSession", false); }
    try { out.put("remote", remoteStatus()); } catch (Throwable ignored) {}
    try { out.put("sms", smsConfig(c)); } catch (Throwable ignored) {}
    return out;
  }
}
