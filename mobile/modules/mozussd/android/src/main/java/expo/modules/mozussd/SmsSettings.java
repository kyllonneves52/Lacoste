package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import com.google.android.gms.common.internal.ImagesContract;
import java.util.Map;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import org.json.JSONObject;

/* compiled from: SmsSettings.kt */
@Metadata(d1 = {"\u0000<\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0003\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\u0003\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0016\u0010\u0004\u001a\n \u0006*\u0004\u0018\u00010\u00050\u00052\u0006\u0010\u0007\u001a\u00020\bJ\u000e\u0010\t\u001a\u00020\n2\u0006\u0010\u0007\u001a\u00020\bJ\u000e\u0010\u000b\u001a\u00020\f2\u0006\u0010\u0007\u001a\u00020\bJ\u000e\u0010\r\u001a\u00020\f2\u0006\u0010\u0007\u001a\u00020\bJ\u000e\u0010\u000e\u001a\u00020\f2\u0006\u0010\u0007\u001a\u00020\bJ\u001c\u0010\u000f\u001a\u0010\u0012\u0004\u0012\u00020\u0011\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u00102\u0006\u0010\u0007\u001a\u00020\bJ$\u0010\u0012\u001a\u0010\u0012\u0004\u0012\u00020\u0011\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u00102\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\u0013\u001a\u00020\nJ\u0016\u0010\u0014\u001a\u00020\u00152\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\u0016\u001a\u00020\u0011J\u000e\u0010\u0017\u001a\u00020\u00152\u0006\u0010\u0007\u001a\u00020\b¨\u0006\u0018"}, d2 = {"Lexpo/modules/mozussd/SmsSettings;", "", "<init>", "()V", "prefs", "Landroid/content/SharedPreferences;", "kotlin.jvm.PlatformType", "context", "Landroid/content/Context;", "raw", "Lorg/json/JSONObject;", "smsPermission", "", "enabled", "background", "view", "", "", "configure", "input", "note", "", "message", "pause", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SmsSettings {
    public static final SmsSettings INSTANCE = new SmsSettings();

    private SmsSettings() {
    }

    public final SharedPreferences prefs(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        return context.getApplicationContext().getSharedPreferences("mozusd.sms.v1", 0);
    }

    public final JSONObject raw(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        String string = prefs(context).getString("config", "{}");
        return new JSONObject(string != null ? string : "{}");
    }

    public final boolean smsPermission(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        return context.checkSelfPermission("android.permission.RECEIVE_SMS") == 0;
    }

    public final boolean enabled(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        JSONObject raw = raw(context);
        return raw.optBoolean("enabled") || raw.optBoolean("paymentEnabled");
    }

    public final boolean background(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        return raw(context).optBoolean("backgroundEnabled");
    }

    public final Map<String, Object> view(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        JSONObject raw = raw(context);
        String optString = raw.optString(ImagesContract.URL);
        if (StringsKt.isBlank(optString)) {
            optString = SmsDeliveryPolicy.DEFAULT_URL;
        }
        raw.put(ImagesContract.URL, optString);
        Intrinsics.checkNotNullExpressionValue(raw.optString("encryptedKey"), "optString(...)");
        boolean z = true;
        raw.put("hasApiKey", !StringsKt.isBlank(r2));
        raw.remove("encryptedKey");
        raw.put("connectTimeoutSeconds", 600);
        raw.put("smsPermission", smsPermission(context));
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            z = false;
        }
        raw.put("notificationPermission", z);
        Object systemService = context.getSystemService("power");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.os.PowerManager");
        raw.put("batteryUnrestricted", ((PowerManager) systemService).isIgnoringBatteryOptimizations(context.getPackageName()));
        raw.put("serviceRunning", AutomationService.INSTANCE.getRunning());
        raw.put("statusMessage", prefs(context).getString("statusMessage", "Automação ainda não ativada"));
        raw.put("lastWake", prefs(context).getString("lastWake", ""));
        raw.put("queueCounts", new JSONObject(SmsStore.INSTANCE.get(context).counts()));
        raw.put("delivery", new JSONObject(SmsForwarder.INSTANCE.status()));
        return UssdStorage.INSTANCE.toMap(raw);
    }

    /* JADX WARN: Removed duplicated region for block: B:28:0x00cc A[Catch: all -> 0x020a, TryCatch #0 {, blocks: (B:3:0x0001, B:4:0x0046, B:6:0x004c, B:9:0x0058, B:14:0x0060, B:16:0x0068, B:17:0x0073, B:20:0x0085, B:22:0x009a, B:26:0x00a6, B:28:0x00cc, B:32:0x00d8, B:33:0x00dc, B:35:0x00e2, B:37:0x00ec, B:40:0x00ef, B:42:0x00fc, B:43:0x0108, B:44:0x0113, B:46:0x0114, B:48:0x011c, B:49:0x0126, B:51:0x012e, B:53:0x0144, B:55:0x014c, B:58:0x0160, B:59:0x016b, B:60:0x016c, B:62:0x0174, B:64:0x0184, B:67:0x018c, B:70:0x0195, B:71:0x01a0, B:73:0x01a1, B:75:0x01a9, B:77:0x01af, B:80:0x01b8, B:81:0x01c3, B:82:0x01c4, B:84:0x01dc, B:86:0x01e7, B:87:0x01ec, B:90:0x01f2, B:91:0x01fd, B:92:0x0136, B:94:0x013e, B:96:0x01fe, B:97:0x0209), top: B:2:0x0001 }] */
    /* JADX WARN: Removed duplicated region for block: B:48:0x011c A[Catch: all -> 0x020a, TryCatch #0 {, blocks: (B:3:0x0001, B:4:0x0046, B:6:0x004c, B:9:0x0058, B:14:0x0060, B:16:0x0068, B:17:0x0073, B:20:0x0085, B:22:0x009a, B:26:0x00a6, B:28:0x00cc, B:32:0x00d8, B:33:0x00dc, B:35:0x00e2, B:37:0x00ec, B:40:0x00ef, B:42:0x00fc, B:43:0x0108, B:44:0x0113, B:46:0x0114, B:48:0x011c, B:49:0x0126, B:51:0x012e, B:53:0x0144, B:55:0x014c, B:58:0x0160, B:59:0x016b, B:60:0x016c, B:62:0x0174, B:64:0x0184, B:67:0x018c, B:70:0x0195, B:71:0x01a0, B:73:0x01a1, B:75:0x01a9, B:77:0x01af, B:80:0x01b8, B:81:0x01c3, B:82:0x01c4, B:84:0x01dc, B:86:0x01e7, B:87:0x01ec, B:90:0x01f2, B:91:0x01fd, B:92:0x0136, B:94:0x013e, B:96:0x01fe, B:97:0x0209), top: B:2:0x0001 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final synchronized Map<String, Object> configure(Context context, JSONObject input) {
        boolean z;
        String obj;
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(input, "input");
        JSONObject jSONObject = new JSONObject(raw(context).toString());
        for (String str : CollectionsKt.listOf((Object[]) new String[]{"enabled", "paymentEnabled", "backgroundEnabled", "autostart", "wakeOnSms", "wakeOnWebhook", "allowHttp"})) {
            if (input.has(str)) {
                jSONObject.put(str, input.optBoolean(str));
            }
        }
        if (input.has("consentVersion")) {
            jSONObject.put("consentVersion", input.optInt("consentVersion"));
        }
        String optString = jSONObject.optString(ImagesContract.URL);
        if (StringsKt.isBlank(optString)) {
            optString = SmsDeliveryPolicy.DEFAULT_URL;
        }
        String optString2 = input.optString(ImagesContract.URL, optString);
        SmsDeliveryPolicy smsDeliveryPolicy = SmsDeliveryPolicy.INSTANCE;
        Intrinsics.checkNotNull(optString2);
        if (!jSONObject.optBoolean("allowHttp") && jSONObject.optBoolean("enabled")) {
            z = false;
            jSONObject.put(ImagesContract.URL, smsDeliveryPolicy.destination(optString2, z));
            String optString3 = input.optString("apiKey");
            Intrinsics.checkNotNullExpressionValue(optString3, "optString(...)");
            obj = StringsKt.trim(optString3).toString();
            if (obj.length() > 0) {
                int length = obj.length();
                if (8 <= length && length < 2049) {
                    String str2 = obj;
                    int i = 0;
                    while (true) {
                        if (i < str2.length()) {
                            if (Character.isISOControl(str2.charAt(i))) {
                                break;
                            }
                            i++;
                        } else if (!StringsKt.contains$default(obj, "{v=", false, 2, (Object) null)) {
                            jSONObject.put("encryptedKey", SmsSecrets.INSTANCE.seal(obj));
                        }
                    }
                }
                throw new IllegalArgumentException("Introduza uma chave real da API".toString());
            }
            if (input.optBoolean("clearApiKey")) {
                jSONObject.remove("encryptedKey");
                jSONObject.put("enabled", false);
            }
            if ((!jSONObject.optBoolean("enabled") || jSONObject.optBoolean("paymentEnabled")) && (jSONObject.optInt("consentVersion") != 1 || !smsPermission(context))) {
                throw new IllegalArgumentException("Leia a informação de SMS e conceda a permissão antes de ativar".toString());
            }
            if (jSONObject.optBoolean("enabled")) {
                String optString4 = jSONObject.optString("encryptedKey");
                Intrinsics.checkNotNullExpressionValue(optString4, "optString(...)");
                if (StringsKt.isBlank(optString4)) {
                    throw new IllegalArgumentException("Introduza a chave da API de recibos".toString());
                }
            }
            if (jSONObject.optBoolean("paymentEnabled")) {
                Object obj2 = UssdRemoteAgent.INSTANCE.config(context).get("deviceToken");
                String str3 = obj2 instanceof String ? (String) obj2 : null;
                if (str3 == null) {
                    str3 = "";
                }
                if (StringsKt.isBlank(str3)) {
                    throw new IllegalArgumentException("Crie primeiro o link do telefone na aba API".toString());
                }
            }
            if (jSONObject.optBoolean("backgroundEnabled") && Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                throw new IllegalArgumentException("Permita notificações para manter a automação visível".toString());
            }
            if (!prefs(context).edit().putString("config", jSONObject.toString()).commit()) {
                throw new IllegalStateException("Não foi possível guardar a configuração".toString());
            }
            AutomationService.INSTANCE.reconcile(context);
            if (enabled(context)) {
                SmsForwarder.kick$default(SmsForwarder.INSTANCE, context, null, 2, null);
            }
        }
        z = true;
        jSONObject.put(ImagesContract.URL, smsDeliveryPolicy.destination(optString2, z));
        String optString32 = input.optString("apiKey");
        Intrinsics.checkNotNullExpressionValue(optString32, "optString(...)");
        obj = StringsKt.trim(optString32).toString();
        if (obj.length() > 0) {
        }
        if (input.optBoolean("clearApiKey")) {
        }
        if (!jSONObject.optBoolean("enabled")) {
        }
        throw new IllegalArgumentException("Leia a informação de SMS e conceda a permissão antes de ativar".toString());
        return view(context);
    }

    public final void note(Context context, String message) {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(message, "message");
        prefs(context).edit().putString("statusMessage", message).apply();
    }

    public final void pause(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        prefs(context).edit().putString("config", raw(context).put("enabled", false).put("paymentEnabled", false).put("backgroundEnabled", false).toString()).commit();
        UssdRemoteAgent.INSTANCE.pause(context);
        AutomationService.INSTANCE.reconcile(context);
        note(context, "Automação pausada pelo utilizador; nenhum novo SMS será recolhido ou enviado");
    }
}
