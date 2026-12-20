package expo.modules.mozussd;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import com.google.android.gms.dynamite.descriptors.com.google.mlkit.dynamite.barcode.ModuleDescriptor;
import expo.modules.interfaces.permissions.PermissionsResponse;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.io.CloseableKt;
import kotlin.io.ConstantsKt;
import kotlin.io.TextStreamsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;
import org.json.JSONObject;

/* compiled from: OutgoingSmsAgent.kt */
@Metadata(d1 = {"\u0000J\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\t\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\u0010$\n\u0000\n\u0002\u0010 \n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\b\bÆ\u0002\u0018\u00002\u00020\u0001:\u0001\u001fB\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0004\u001a\n \u0006*\u0004\u0018\u00010\u00050\u00052\u0006\u0010\u0007\u001a\u00020\bH\u0002J\u0010\u0010\u000b\u001a\u00020\f2\u0006\u0010\u0007\u001a\u00020\bH\u0002J\u000e\u0010\r\u001a\u00020\u000e2\u0006\u0010\u0007\u001a\u00020\bJ\u0018\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\u0011\u001a\u00020\fH\u0002J\u001c\u0010\u0012\u001a\u0010\u0012\u0004\u0012\u00020\f\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u00132\u0006\u0010\u0007\u001a\u00020\bJ\"\u0010\u0014\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\f\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u00130\u00152\u0006\u0010\u0007\u001a\u00020\bJ$\u0010\u0016\u001a\u0010\u0012\u0004\u0012\u00020\f\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u00132\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\u0017\u001a\u00020\u0018J\u000e\u0010\u0019\u001a\u00020\u00102\u0006\u0010\u0007\u001a\u00020\bJ \u0010\u001a\u001a\u00020\u00182\u0006\u0010\u001b\u001a\u00020\f2\u0006\u0010\u001c\u001a\u00020\f2\u0006\u0010\u001d\u001a\u00020\u0018H\u0002J\u000e\u0010\u001e\u001a\u00020\u00102\u0006\u0010\u0007\u001a\u00020\bR\u000e\u0010\t\u001a\u00020\nX\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006 "}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsAgent;", "", "<init>", "()V", "prefs", "Landroid/content/SharedPreferences;", "kotlin.jvm.PlatformType", "c", "Landroid/content/Context;", "nextPull", "", "device", "", "enabled", "", "note", "", "message", "view", "", "history", "", "configure", "input", "Lorg/json/JSONObject;", "pause", "request", "token", "route", "body", "tick", "ApiFailure", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class OutgoingSmsAgent {
    public static final OutgoingSmsAgent INSTANCE = new OutgoingSmsAgent();
    private static long nextPull;

    private OutgoingSmsAgent() {
    }

    private final SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("vendaauto.outgoing.v1", 0);
    }

    private final String device(Context c) {
        String string = prefs(c).getString("device", null);
        if (string != null) {
            return string;
        }
        String uuid = UUID.randomUUID().toString();
        if (!INSTANCE.prefs(c).edit().putString("device", uuid).commit()) {
            throw new IllegalStateException("Check failed.");
        }
        Intrinsics.checkNotNullExpressionValue(uuid, "also(...)");
        return uuid;
    }

    public final boolean enabled(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        return prefs(c).getBoolean("enabled", false) && NativeNotifications.INSTANCE.smsAccount$mozusd_release(c) != null;
    }

    private final void note(Context c, String message) {
        prefs(c).edit().putString("message", message).apply();
    }

    public final Map<String, Object> view(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        Pair<Long, String> smsAccount$mozusd_release = NativeNotifications.INSTANCE.smsAccount$mozusd_release(c);
        long longValue = smsAccount$mozusd_release != null ? smsAccount$mozusd_release.getFirst().longValue() : 0L;
        Pair[] pairArr = new Pair[6];
        pairArr[0] = TuplesKt.to("enabled", Boolean.valueOf(prefs(c).getBoolean("enabled", false)));
        pairArr[1] = TuplesKt.to("accountId", Long.valueOf(longValue));
        pairArr[2] = TuplesKt.to("permission", Boolean.valueOf(c.checkSelfPermission("android.permission.SEND_SMS") == 0));
        pairArr[3] = TuplesKt.to("sim", Integer.valueOf(prefs(c).getInt("sim", 0)));
        pairArr[4] = TuplesKt.to("message", prefs(c).getString("message", "Ative para enviar os SMS preparados pelo ClientesMB."));
        pairArr[5] = TuplesKt.to("counts", OutgoingSmsStore.INSTANCE.get(c).counts(longValue));
        return MapsKt.mapOf(pairArr);
    }

    public final List<Map<String, Object>> history(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        OutgoingSmsStore outgoingSmsStore = OutgoingSmsStore.INSTANCE.get(c);
        Pair<Long, String> smsAccount$mozusd_release = NativeNotifications.INSTANCE.smsAccount$mozusd_release(c);
        return outgoingSmsStore.history(smsAccount$mozusd_release != null ? smsAccount$mozusd_release.getFirst().longValue() : 0L);
    }

    public final Map<String, Object> configure(Context c, JSONObject input) {
        Intrinsics.checkNotNullParameter(c, "c");
        Intrinsics.checkNotNullParameter(input, "input");
        boolean optBoolean = input.optBoolean("enabled");
        if (optBoolean) {
            if (NativeNotifications.INSTANCE.smsAccount$mozusd_release(c) == null) {
                throw new IllegalArgumentException("Entre na sua conta no Painel antes de ativar SMS.".toString());
            }
            if (c.checkSelfPermission("android.permission.SEND_SMS") != 0 || c.checkSelfPermission("android.permission.READ_PHONE_STATE") != 0) {
                throw new IllegalArgumentException("Permita enviar SMS e identificar o SIM nas definições Android.".toString());
            }
            if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                throw new IllegalArgumentException("Permita notificações para manter o envio visível.".toString());
            }
        }
        if (!prefs(c).edit().putBoolean("enabled", optBoolean).commit()) {
            throw new IllegalStateException("Check failed.");
        }
        nextPull = 0L;
        note(c, optBoolean ? "SMS ativados; a aguardar mensagens da sua conta." : "Envio SMS pausado. A fila está conservada.");
        AutomationService.INSTANCE.reconcile(c);
        if (optBoolean) {
            OutgoingSmsJob.INSTANCE.schedule(c);
        }
        return view(c);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* compiled from: OutgoingSmsAgent.kt */
    @Metadata(d1 = {"\u0000\u0016\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0002\b\u0005\b\u0002\u0018\u00002\u00060\u0001j\u0002`\u0002B\u000f\u0012\u0006\u0010\u0003\u001a\u00020\u0004¢\u0006\u0004\b\u0005\u0010\u0006R\u0011\u0010\u0003\u001a\u00020\u0004¢\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\b¨\u0006\t"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsAgent$ApiFailure;", "Ljava/lang/Exception;", "Lkotlin/Exception;", "code", "", "<init>", "(I)V", "getCode", "()I", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class ApiFailure extends Exception {
        private final int code;

        public ApiFailure(int i) {
            this.code = i;
        }

        public final int getCode() {
            return this.code;
        }
    }

    public final void pause(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        JSONObject put = new JSONObject().put("enabled", false);
        Intrinsics.checkNotNullExpressionValue(put, "put(...)");
        configure(c, put);
    }

    private final JSONObject request(String token, String route, JSONObject body) {
        URLConnection openConnection = new URL("https://automacao.mozchats.com/api/mobile/sms/" + route).openConnection();
        Intrinsics.checkNotNull(openConnection, "null cannot be cast to non-null type java.net.HttpURLConnection");
        HttpURLConnection httpURLConnection = (HttpURLConnection) openConnection;
        try {
            httpURLConnection.setConnectTimeout(8000);
            httpURLConnection.setReadTimeout(ModuleDescriptor.MODULE_VERSION);
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setDoOutput(true);
            httpURLConnection.setRequestProperty("Authorization", "Bearer " + token);
            httpURLConnection.setRequestProperty("Content-Type", "application/json");
            BufferedReader outputStream = httpURLConnection.getOutputStream();
            try {
                String jSONObject = body.toString();
                Intrinsics.checkNotNullExpressionValue(jSONObject, "toString(...)");
                byte[] bytes = jSONObject.getBytes(Charsets.UTF_8);
                Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
                outputStream.write(bytes);
                Unit unit = Unit.INSTANCE;
                CloseableKt.closeFinally(outputStream, null);
                int responseCode = httpURLConnection.getResponseCode();
                if (200 > responseCode || responseCode >= 300) {
                    throw new ApiFailure(httpURLConnection.getResponseCode());
                }
                InputStream inputStream = httpURLConnection.getInputStream();
                Intrinsics.checkNotNullExpressionValue(inputStream, "getInputStream(...)");
                Reader inputStreamReader = new InputStreamReader(inputStream, Charsets.UTF_8);
                outputStream = inputStreamReader instanceof BufferedReader ? (BufferedReader) inputStreamReader : new BufferedReader(inputStreamReader, ConstantsKt.DEFAULT_BUFFER_SIZE);
                try {
                    JSONObject jSONObject2 = new JSONObject(TextStreamsKt.readText(outputStream));
                    CloseableKt.closeFinally(outputStream, null);
                    return jSONObject2;
                } finally {
                }
            } finally {
                try {
                    throw th;
                } finally {
                }
            }
        } finally {
            httpURLConnection.disconnect();
        }
    }

    public final synchronized void tick(Context c) {
        Object obj;
        Intrinsics.checkNotNullParameter(c, "c");
        if (enabled(c) && !UssdSession.INSTANCE.active() && !ClientesMbAgent.INSTANCE.hasWork(c)) {
            Pair<Long, String> smsAccount$mozusd_release = NativeNotifications.INSTANCE.smsAccount$mozusd_release(c);
            if (smsAccount$mozusd_release == null) {
                return;
            }
            long longValue = smsAccount$mozusd_release.getFirst().longValue();
            String second = smsAccount$mozusd_release.getSecond();
            OutgoingSmsStore outgoingSmsStore = OutgoingSmsStore.INSTANCE.get(c);
            long currentTimeMillis = System.currentTimeMillis();
            outgoingSmsStore.expire(currentTimeMillis);
            try {
                for (JSONObject jSONObject : outgoingSmsStore.reports(longValue)) {
                    boolean areEqual = Intrinsics.areEqual(jSONObject.getString(PermissionsResponse.STATUS_KEY), "SENT");
                    JSONObject put = tick$identity(c, jSONObject).put("estado", areEqual ? "ENVIADA" : "TENTAR_NOVAMENTE").put("tentativas", jSONObject.getInt("attempts")).put("erro", jSONObject.optString("error"));
                    if (areEqual) {
                        put.put("attempt_id", jSONObject.getString("active_attempt")).put("partes", outgoingSmsStore.proof(jSONObject));
                    }
                    Intrinsics.checkNotNull(put);
                    JSONObject request = request(second, "resultado", put);
                    if (request.optBoolean("recebido")) {
                        if (Intrinsics.areEqual(request.optString("estado"), "CANCELADA")) {
                            outgoingSmsStore.cancel(jSONObject.getLong("id"));
                        } else {
                            outgoingSmsStore.reported(jSONObject.getLong("id"), Intrinsics.areEqual(request.optString("estado"), "ENVIADA"));
                        }
                    }
                }
                if (currentTimeMillis >= nextPull && outgoingSmsStore.known(longValue).length() < 100) {
                    nextPull = 15000 + currentTimeMillis;
                    JSONObject put2 = new JSONObject().put("device_id", device(c)).put("conhecidos", outgoingSmsStore.known(longValue));
                    Intrinsics.checkNotNullExpressionValue(put2, "put(...)");
                    JSONObject request2 = request(second, "reservar", put2);
                    if (request2.optLong("revendedor_id") != longValue) {
                        throw new IllegalArgumentException("A resposta SMS pertence a outra conta".toString());
                    }
                    prefs(c).edit().putBoolean("serverEnabled", request2.optBoolean("ativo")).putInt("sim", request2.optInt("sim")).apply();
                    JSONObject optJSONObject = request2.optJSONObject("sms");
                    if (optJSONObject != null) {
                        outgoingSmsStore.add(longValue, optJSONObject);
                    }
                    if (!request2.optBoolean("ativo")) {
                        note(c, "Escolha LACOSTE AUTO como envio de mensagens no ClientesMB.");
                    }
                }
            } catch (Exception e) {
                if ((e instanceof ApiFailure) && ((ApiFailure) e).getCode() == 401) {
                    NativeNotifications.INSTANCE.logout(c);
                    note(c, "Entre novamente no Painel para retomar SMS.");
                    return;
                }
                note(c, ((e instanceof ApiFailure) && ((ApiFailure) e).getCode() == 409) ? "SMS desta conta reservados a outro telefone." : "Sem ligação ao servidor. A fila SMS e os resultados estão guardados.");
            }
            Pair<Long, String> smsAccount$mozusd_release2 = NativeNotifications.INSTANCE.smsAccount$mozusd_release(c);
            if (smsAccount$mozusd_release2 != null && smsAccount$mozusd_release2.getFirst().longValue() == longValue && enabled(c) && prefs(c).getBoolean("serverEnabled", true) && !outgoingSmsStore.sending() && !UssdSession.INSTANCE.active() && !ClientesMbAgent.INSTANCE.hasWork(c)) {
                JSONObject ready = outgoingSmsStore.ready(longValue, currentTimeMillis);
                if (ready == null) {
                    return;
                }
                if (!Intrinsics.areEqual(ready.getString("tipo"), "RECIBO")) {
                    try {
                        JSONObject tick$identity = tick$identity(c, ready);
                        Intrinsics.checkNotNullExpressionValue(tick$identity, "tick$identity(...)");
                        if (!request(second, "verificar", tick$identity).optBoolean("permitido")) {
                            outgoingSmsStore.cancel(ready.getLong("id"));
                            return;
                        } else if (currentTimeMillis - prefs(c).getLong("lastMarketing", 0L) < ClientesMbTransferPolicy.CARRIER_TIMEOUT_MS) {
                            return;
                        }
                    } catch (Exception unused) {
                        return;
                    }
                }
                try {
                } catch (Exception e2) {
                    String message = e2.getMessage();
                    if (message == null) {
                        message = "SIM ou permissão indisponível; nova tentativa automática.";
                    }
                    OutgoingSmsStore.defer$default(outgoingSmsStore, ready, message, false, 4, null);
                    String message2 = e2.getMessage();
                    if (message2 == null) {
                        message2 = "nova tentativa agendada";
                    }
                    note(c, "SMS pendente: " + message2);
                }
                if (c.checkSelfPermission("android.permission.SEND_SMS") != 0) {
                    throw new IllegalArgumentException("Permissão de enviar SMS pendente.".toString());
                }
                Object systemService = c.getSystemService("telephony_subscription_service");
                Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telephony.SubscriptionManager");
                List<SubscriptionInfo> activeSubscriptionInfoList = ((SubscriptionManager) systemService).getActiveSubscriptionInfoList();
                if (activeSubscriptionInfoList == null) {
                    activeSubscriptionInfoList = CollectionsKt.emptyList();
                }
                Iterator<T> it = activeSubscriptionInfoList.iterator();
                while (true) {
                    if (it.hasNext()) {
                        obj = it.next();
                        if (((SubscriptionInfo) obj).getSimSlotIndex() == ready.getInt("sim") - 1) {
                            break;
                        }
                    } else {
                        obj = null;
                        break;
                    }
                }
                SubscriptionInfo subscriptionInfo = (SubscriptionInfo) obj;
                if (subscriptionInfo == null) {
                    throw new IllegalStateException("O SIM configurado não está disponível.".toString());
                }
                SmsManager createForSubscriptionId = Build.VERSION.SDK_INT >= 31 ? ((SmsManager) c.getSystemService(SmsManager.class)).createForSubscriptionId(subscriptionInfo.getSubscriptionId()) : SmsManager.getSmsManagerForSubscriptionId(subscriptionInfo.getSubscriptionId());
                ArrayList<String> divideMessage = createForSubscriptionId.divideMessage(ready.getString("mensagem"));
                int size = divideMessage.size();
                if (1 > size || size >= 151) {
                    throw new IllegalArgumentException("Mensagem excede o número de partes suportadas.".toString());
                }
                String begin = outgoingSmsStore.begin(ready, divideMessage.size(), currentTimeMillis);
                ArrayList<PendingIntent> arrayList = new ArrayList<>();
                int size2 = divideMessage.size();
                int i = 0;
                while (i < size2) {
                    int i2 = size2;
                    Intent putExtra = new Intent(c, (Class<?>) OutgoingSmsStatusReceiver.class).setAction("expo.modules.mozussd.OUTGOING_SMS_SENT").setData(Uri.parse("vendaauto://sms/" + ready.getLong("id") + "/" + begin + "/" + i)).putExtra("sms_id", ready.getLong("id")).putExtra("attempt", begin).putExtra("part", i);
                    Intrinsics.checkNotNullExpressionValue(putExtra, "putExtra(...)");
                    arrayList.add(PendingIntent.getBroadcast(c, 0, putExtra, 201326592));
                    i++;
                    size2 = i2;
                }
                if (!Intrinsics.areEqual(ready.getString("tipo"), "RECIBO")) {
                    prefs(c).edit().putLong("lastMarketing", currentTimeMillis).apply();
                }
                try {
                    createForSubscriptionId.sendMultipartTextMessage(ready.getString("numero"), null, divideMessage, arrayList, null);
                    note(c, "SMS para " + ready.getString("numero") + " · SIM " + ready.getInt("sim") + " · aguarda confirmação Android.");
                } catch (SecurityException unused2) {
                    int size3 = divideMessage.size();
                    for (int i3 = 0; i3 < size3; i3++) {
                        outgoingSmsStore.callback(ready.getLong("id"), begin, i3, -100);
                    }
                    note(c, "Permissão SMS recusada; a mensagem volta à fila.");
                } catch (Exception unused3) {
                    note(c, "Envio iniciado sem resposta final. Aguarda confirmação antes de repetir.");
                }
            }
        }
    }

    private static final JSONObject tick$identity(Context context, JSONObject jSONObject) {
        return new JSONObject().put("sms_id", jSONObject.getLong("id")).put("device_id", INSTANCE.device(context)).put("claim_token", jSONObject.getString("claim_token")).put("message_hash", jSONObject.getString("message_hash"));
    }
}
