package expo.modules.mozussd;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import expo.modules.interfaces.permissions.PermissionsResponse;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.io.CloseableKt;
import kotlin.io.ConstantsKt;
import kotlin.io.TextStreamsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: UssdRemoteAgent.kt */
@Metadata(d1 = {"\u0000\\\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010#\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0010\"\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0010$\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0002\b\b\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0010\u0010\u0012\u001a\u00020\u00132\u0006\u0010\u0014\u001a\u00020\u0015H\u0002J\u0018\u0010\u0016\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u00192\b\b\u0002\u0010\u001a\u001a\u00020\bJ\u0010\u0010\u001b\u001a\u00020\u00172\b\b\u0002\u0010\u001a\u001a\u00020\bJ\u000e\u0010\u001c\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u0019J\u0014\u0010\u001d\u001a\u0010\u0012\u0004\u0012\u00020\b\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001eJ\u001c\u0010\u001f\u001a\u0010\u0012\u0004\u0012\u00020\b\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001e2\u0006\u0010\u0018\u001a\u00020\u0019J$\u0010 \u001a\u0010\u0012\u0004\u0012\u00020\b\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001e2\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001f\u001a\u00020\u0015J!\u0010!\u001a\u0002H\"\"\u0004\b\u0000\u0010\"2\f\u0010#\u001a\b\u0012\u0004\u0012\u0002H\"0$H\u0002¢\u0006\u0002\u0010%J\u0010\u0010&\u001a\u00020\u00132\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J\u0010\u0010'\u001a\u00020\u00172\u0006\u0010\u0018\u001a\u00020\u0019H\u0002J \u0010(\u001a\u00020\u00152\u0006\u0010)\u001a\u00020\b2\u0006\u0010*\u001a\u00020\b2\u0006\u0010+\u001a\u00020\u0015H\u0002R\u0010\u0010\u0004\u001a\u0004\u0018\u00010\u0005X\u0082\u000e¢\u0006\u0002\n\u0000R\u0014\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\b0\u0007X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\bX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\f\u001a\u00020\rX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\bX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\bX\u0082\u000e¢\u0006\u0002\n\u0000R\u0014\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\b0\u0011X\u0082\u0004¢\u0006\u0002\n\u0000¨\u0006,"}, d2 = {"Lexpo/modules/mozussd/UssdRemoteAgent;", "", "<init>", "()V", "executor", "Ljava/util/concurrent/ScheduledExecutorService;", "owners", "", "", "main", "Landroid/os/Handler;", "message", "lastContact", "", "activeJob", "progressHash", "terminalStates", "", "deliveryReady", "", "value", "Lorg/json/JSONObject;", "attach", "", "context", "Landroid/content/Context;", "owner", "detach", "pause", PermissionsResponse.STATUS_KEY, "", "config", "configure", "onMain", "T", "action", "Lkotlin/Function0;", "(Lkotlin/jvm/functions/Function0;)Ljava/lang/Object;", "ready", "tick", "request", "endpoint", "token", "payload", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdRemoteAgent {
    private static ScheduledExecutorService executor;
    private static volatile long lastContact;
    public static final UssdRemoteAgent INSTANCE = new UssdRemoteAgent();
    private static final Set<String> owners = new LinkedHashSet();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static volatile String message = "Gatilho ainda não configurado";
    private static volatile String activeJob = "";
    private static String progressHash = "";
    private static final Set<String> terminalStates = SetsKt.setOf((Object[]) new String[]{"COMPLETED", "SUCCESS", "FAILED", "UNKNOWN", "CANCELLED"});

    private UssdRemoteAgent() {
    }

    private final boolean deliveryReady(JSONObject value) {
        UssdResultDeliveryPolicy ussdResultDeliveryPolicy = UssdResultDeliveryPolicy.INSTANCE;
        String optString = value.optString("state");
        Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
        return ussdResultDeliveryPolicy.terminal(optString, value.has("resultReady") ? Boolean.valueOf(value.optBoolean("resultReady")) : null);
    }

    public static /* synthetic */ void attach$default(UssdRemoteAgent ussdRemoteAgent, Context context, String str, int i, Object obj) {
        if ((i & 2) != 0) {
            str = "accessibility";
        }
        ussdRemoteAgent.attach(context, str);
    }

    public final synchronized void attach(Context context, String owner) {
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(owner, "owner");
        owners.add(owner);
        ScheduledExecutorService scheduledExecutorService = executor;
        if (scheduledExecutorService == null || scheduledExecutorService.isShutdown()) {
            final Context applicationContext = context.getApplicationContext();
            ScheduledExecutorService newSingleThreadScheduledExecutor = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() { // from class: expo.modules.mozussd.UssdRemoteAgent$$ExternalSyntheticLambda3
                @Override // java.util.concurrent.ThreadFactory
                public final Thread newThread(Runnable runnable) {
                    Thread attach$lambda$1;
                    attach$lambda$1 = UssdRemoteAgent.attach$lambda$1(runnable);
                    return attach$lambda$1;
                }
            });
            executor = newSingleThreadScheduledExecutor;
            Intrinsics.checkNotNull(newSingleThreadScheduledExecutor);
            newSingleThreadScheduledExecutor.scheduleWithFixedDelay(new Runnable() { // from class: expo.modules.mozussd.UssdRemoteAgent$$ExternalSyntheticLambda4
                @Override // java.lang.Runnable
                public final void run() {
                    UssdRemoteAgent.attach$lambda$2(applicationContext);
                }
            }, 0L, 3L, TimeUnit.SECONDS);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Thread attach$lambda$1(Runnable runnable) {
        Thread thread = new Thread(runnable, "Automation-webhook");
        thread.setDaemon(true);
        return thread;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void attach$lambda$2(Context context) {
        try {
            UssdRemoteAgent ussdRemoteAgent = INSTANCE;
            Intrinsics.checkNotNull(context);
            ussdRemoteAgent.tick(context);
        } catch (Exception e) {
            message = "Ligação ao webhook indisponível: " + e.getClass().getSimpleName() + "; resultado guardado para nova tentativa";
        }
    }

    public static /* synthetic */ void detach$default(UssdRemoteAgent ussdRemoteAgent, String str, int i, Object obj) {
        if ((i & 1) != 0) {
            str = "accessibility";
        }
        ussdRemoteAgent.detach(str);
    }

    public final synchronized void detach(String owner) {
        Intrinsics.checkNotNullParameter(owner, "owner");
        Set<String> set = owners;
        set.remove(owner);
        if (set.isEmpty()) {
            ScheduledExecutorService scheduledExecutorService = executor;
            if (scheduledExecutorService != null) {
                scheduledExecutorService.shutdownNow();
            }
            executor = null;
            message = "Abra a automação para receber pedidos";
        }
    }

    public final void pause(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        String string = UssdStorage.INSTANCE.prefs(context).getString("remote.config", "{}");
        UssdStorage.INSTANCE.prefs(context).edit().putString("remote.config", new JSONObject(string != null ? string : "{}").put("enabled", false).toString()).commit();
    }

    public final Map<String, Object> status() {
        Pair[] pairArr = new Pair[4];
        pairArr[0] = TuplesKt.to("message", message);
        pairArr[1] = TuplesKt.to("lastContact", Long.valueOf(lastContact));
        pairArr[2] = TuplesKt.to("activeJobId", activeJob);
        pairArr[3] = TuplesKt.to("connected", Boolean.valueOf(UssdAccessibilityService.Companion.getInstance() != null));
        return MapsKt.mapOf(pairArr);
    }

    public final Map<String, Object> config(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        UssdStorage ussdStorage = UssdStorage.INSTANCE;
        String string = UssdStorage.INSTANCE.prefs(context).getString("remote.config", "{}");
        return ussdStorage.toMap(new JSONObject(string != null ? string : "{}"));
    }

    public final synchronized Map<String, Object> configure(Context context, JSONObject config) {
        JSONObject jSONObject;
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(config, "config");
        SharedPreferences prefs = UssdStorage.INSTANCE.prefs(context);
        String string = prefs.getString("remote.config", "{}");
        if (string == null) {
            string = "{}";
        }
        JSONObject jSONObject2 = new JSONObject(string);
        if ((prefs.contains("remote.inflight") || prefs.contains("remote.outbox")) && !Intrinsics.areEqual(jSONObject2.optString("deviceId"), config.optString("deviceId"))) {
            throw new IllegalStateException("Conclua e entregue o pedido atual antes de trocar de dispositivo".toString());
        }
        if (config.optBoolean("enabled")) {
            URL url = new URL(config.getString("baseUrl"));
            if (!Intrinsics.areEqual(url.getProtocol(), "https") || url.getUserInfo() != null) {
                throw new IllegalArgumentException("Use um servidor HTTPS".toString());
            }
            String optString = config.optString("deviceId");
            Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
            if (!new Regex("[a-zA-Z0-9_-]{8,100}").matches(optString) || config.optString("deviceToken").length() < 24) {
                throw new IllegalArgumentException("Credenciais do gatilho inválidas".toString());
            }
        }
        jSONObject = new JSONObject();
        for (String str : CollectionsKt.listOf((Object[]) new String[]{"baseUrl", "deviceId", "deviceToken", "webhookUrl", "name"})) {
            jSONObject.put(str, config.optString(str));
        }
        jSONObject.put("enabled", config.optBoolean("enabled"));
        prefs.edit().putString("remote.config", jSONObject.toString()).commit();
        if (UssdAccessibilityService.Companion.getInstance() != null) {
            attach$default(this, context, null, 2, null);
        }
        return UssdStorage.INSTANCE.toMap(jSONObject);
    }

    private final <T> T onMain(final Function0<? extends T> action) {
        final CompletableFuture completableFuture = new CompletableFuture();
        main.post(new Runnable() { // from class: expo.modules.mozussd.UssdRemoteAgent$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                UssdRemoteAgent.onMain$lambda$6(completableFuture, action);
            }
        });
        try {
            return (T) completableFuture.get(10L, TimeUnit.SECONDS);
        } catch (Exception e) {
            completableFuture.cancel(false);
            throw e;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onMain$lambda$6(CompletableFuture completableFuture, Function0 function0) {
        if (completableFuture.isCancelled()) {
            return;
        }
        try {
            completableFuture.complete(function0.invoke());
        } catch (Exception e) {
            completableFuture.completeExceptionally(e);
        }
    }

    private final boolean ready(final Context context) {
        return ((Boolean) onMain(new Function0() { // from class: expo.modules.mozussd.UssdRemoteAgent$$ExternalSyntheticLambda1
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                boolean ready$lambda$7;
                ready$lambda$7 = UssdRemoteAgent.ready$lambda$7(context);
                return Boolean.valueOf(ready$lambda$7);
            }
        })).booleanValue();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final boolean ready$lambda$7(Context context) {
        UssdAccessibilityService companion;
        Object systemService = context.getSystemService("keyguard");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.KeyguardManager");
        boolean isDeviceLocked = ((KeyguardManager) systemService).isDeviceLocked();
        Object systemService2 = context.getSystemService("power");
        Intrinsics.checkNotNull(systemService2, "null cannot be cast to non-null type android.os.PowerManager");
        return (isDeviceLocked || !((PowerManager) systemService2).isInteractive() || UssdSession.INSTANCE.active() || context.checkSelfPermission("android.permission.CALL_PHONE") != 0 || context.checkSelfPermission("android.permission.READ_PHONE_STATE") != 0 || (companion = UssdAccessibilityService.Companion.getInstance()) == null || companion.hasOpenPhonePopup()) ? false : true;
    }

    private final void tick(final Context context) {
        final SharedPreferences prefs = UssdStorage.INSTANCE.prefs(context);
        if ((ClientesMbAgent.INSTANCE.hasWork(context) || !(prefs.contains("remote.inflight") || prefs.contains("remote.outbox"))) && ClientesMbAgent.INSTANCE.tick(context)) {
            return;
        }
        try {
            OutgoingSmsAgent.INSTANCE.tick(context);
        } catch (Exception unused) {
        }
        String string = prefs.getString("remote.config", "{}");
        JSONObject jSONObject = new JSONObject(string != null ? string : "{}");
        String optString = jSONObject.optString("deviceToken");
        Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
        if (StringsKt.isBlank(optString)) {
            return;
        }
        String string2 = jSONObject.getString("baseUrl");
        Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
        String str = StringsKt.trimEnd(string2, new char[]{'/'}) + "/devices/" + jSONObject.getString("deviceId");
        String string3 = jSONObject.getString("deviceToken");
        String string4 = prefs.getString("remote.outbox", null);
        if (string4 != null) {
            JSONObject jSONObject2 = new JSONObject(string4);
            Map<String, Object> snapshot = UssdSession.INSTANCE.snapshot();
            if (Intrinsics.areEqual(snapshot.get("jobId"), jSONObject2.optString("jobId")) && !INSTANCE.deliveryReady(new JSONObject(snapshot))) {
                message = "Todas as etapas enviadas; aguarda fechar o modal antes do JSON final";
                return;
            }
            if (Intrinsics.areEqual(snapshot.get("jobId"), jSONObject2.optString("jobId")) && CollectionsKt.contains(terminalStates, snapshot.get("state"))) {
                jSONObject2 = new JSONObject(snapshot);
                String inflightRaw = prefs.getString("remote.inflight", "{}");
                JSONObject inflightJob = new JSONObject(inflightRaw != null ? inflightRaw : "{}");
                SimSelectionPolicy.recordOutcome(context, inflightJob.optInt("selectedSimSlot", -1), jSONObject2.optString("state"), jSONObject2.optString("jobId"));
            }
            JSONObject inflightMeta = new JSONObject(prefs.getString("remote.inflight", "{}"));
            int selectedSlot = inflightMeta.optInt("selectedSimSlot", -1);
            if (selectedSlot >= 0) jSONObject2.put("simSlot", selectedSlot + 1);
            UssdRemoteAgent ussdRemoteAgent = INSTANCE;
            if (!ussdRemoteAgent.deliveryReady(jSONObject2)) {
                message = "Resultado ainda não liberado; aguarda fecho do modal";
                return;
            }
            Intrinsics.checkNotNull(string3);
            ussdRemoteAgent.request(str + "/result", string3, jSONObject2);
            prefs.edit().remove("remote.outbox").commit();
            activeJob = "";
            progressHash = "";
            message = "Resultado entregue ao webhook";
            return;
        }
        String string5 = prefs.getString("remote.inflight", null);
        if (string5 != null) {
            JSONObject jSONObject3 = new JSONObject(string5);
            UssdRemoteAgent ussdRemoteAgent2 = INSTANCE;
            String string6 = jSONObject3.getString("jobId");
            Intrinsics.checkNotNullExpressionValue(string6, "getString(...)");
            activeJob = string6;
            Map<String, Object> snapshot2 = UssdSession.INSTANCE.snapshot();
            JSONObject jSONObject4 = Intrinsics.areEqual(snapshot2.get("jobId"), activeJob) ? new JSONObject(snapshot2) : new JSONObject().put("jobId", activeJob).put("state", "UNKNOWN").put("error", "O processo foi interrompido antes da confirmação; o USSD não será repetido").put("finishedAt", System.currentTimeMillis());
            Intrinsics.checkNotNull(jSONObject4);
            boolean deliveryReady = ussdRemoteAgent2.deliveryReady(jSONObject4);
            jSONObject4.put("terminal", deliveryReady);
            if (deliveryReady) {
                prefs.edit().putString("remote.outbox", jSONObject4.toString()).remove("remote.inflight").commit();
                message = "Fluxo concluído; resultado guardado para entrega";
                return;
            }
            String valueOf = String.valueOf(jSONObject4.toString().hashCode());
            if (!Intrinsics.areEqual(valueOf, progressHash)) {
                Intrinsics.checkNotNull(string3);
                ussdRemoteAgent2.request(str + "/result", string3, jSONObject4);
                progressHash = valueOf;
            } else if (System.currentTimeMillis() - lastContact >= 15000) {
                Intrinsics.checkNotNull(string3);
                JSONObject put = new JSONObject().put("ready", false);
                Intrinsics.checkNotNullExpressionValue(put, "put(...)");
                ussdRemoteAgent2.request(str + "/pull", string3, put);
            }
            message = "Pedido " + activeJob + ": " + jSONObject4.optString("state") + " · etapa " + jSONObject4.optInt("stepsCompleted") + "/" + jSONObject4.optInt("stepsTotal");
            return;
        }
        if (!jSONObject.optBoolean("enabled")) {
            message = "Gatilho pausado";
            return;
        }
        boolean ready = ready(context);
        Intrinsics.checkNotNull(string3);
        JSONObject put2 = new JSONObject().put("ready", ready).put("agentVersion", "0.5.2");
        Intrinsics.checkNotNullExpressionValue(put2, "put(...)");
        JSONObject request = request(str + "/pull", string3, put2);
        if (!ready) {
            String optString2 = request.optString("pendingJobId");
            Intrinsics.checkNotNullExpressionValue(optString2, "optString(...)");
            if (!StringsKt.isBlank(optString2)) {
                AutomationWake.INSTANCE.request(context, "job:" + request.optString("pendingJobId"), true);
            }
            message = "Gatilho ligado; aguarda telefone desbloqueado, permissões e modal anterior fechado";
            return;
        }
        final JSONObject optJSONObject = request.optJSONObject("job");
        if (optJSONObject == null) {
            message = "Gatilho ligado; a aguardar pedidos";
            return;
        }
        String string7 = optJSONObject.getString("jobId");
        Intrinsics.checkNotNullExpressionValue(string7, "getString(...)");
        activeJob = string7;
        prefs.edit().putString("remote.inflight", optJSONObject.toString()).commit();
        onMain(new Function0() { // from class: expo.modules.mozussd.UssdRemoteAgent$$ExternalSyntheticLambda2
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit tick$lambda$10;
                tick$lambda$10 = UssdRemoteAgent.tick$lambda$10(context, optJSONObject, prefs);
                return tick$lambda$10;
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit tick$lambda$10(Context context, JSONObject jSONObject, SharedPreferences sharedPreferences) {
        UssdSession ussdSession = UssdSession.INSTANCE;
        String string = jSONObject.getString("ussdCode");
        Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
        int optInt = SimSelectionPolicy.chooseSlot(context, jSONObject.optInt("sim", 0));
        if (optInt < 0) {
            Map<String, Object> failed = new LinkedHashMap<>();
            failed.put("jobId", jSONObject.optString("jobId"));
            failed.put("state", "FAILED");
            failed.put("error", "Nenhum SIM ativo disponível ou permissão de telefone ausente");
            failed.put("finishedAt", System.currentTimeMillis());
            UssdStorage.INSTANCE.save(context, failed, true);
            sharedPreferences.edit().putString("remote.outbox", new JSONObject(failed).put("terminal", true).toString()).remove("remote.inflight").commit();
            return Unit.INSTANCE;
        }
        jSONObject.put("selectedSimSlot", optInt);
        sharedPreferences.edit().putString("remote.inflight", jSONObject.toString()).commit();
        JSONArray jSONArray = jSONObject.getJSONArray("steps");
        Intrinsics.checkNotNullExpressionValue(jSONArray, "getJSONArray(...)");
        Map start$default = UssdSession.start$default(ussdSession, context, string, optInt, MozUssdModuleKt.parseSteps(jSONArray), "DIALER", jSONObject.getString("jobId"), false, null, null, null, 960, null);
        if (INSTANCE.deliveryReady(new JSONObject(start$default))) {
            sharedPreferences.edit().putString("remote.outbox", new JSONObject(start$default).put("terminal", true).toString()).remove("remote.inflight").commit();
        }
        return Unit.INSTANCE;
    }

    private final JSONObject request(String endpoint, String token, JSONObject payload) {
        URLConnection openConnection = new URL(endpoint).openConnection();
        Intrinsics.checkNotNull(openConnection, "null cannot be cast to non-null type java.net.HttpURLConnection");
        HttpURLConnection httpURLConnection = (HttpURLConnection) openConnection;
        try {
            httpURLConnection.setConnectTimeout(15000);
            httpURLConnection.setReadTimeout(30000);
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setDoOutput(true);
            httpURLConnection.setRequestProperty("Authorization", "Bearer " + token);
            httpURLConnection.setRequestProperty("Content-Type", "application/json");
            httpURLConnection.setRequestProperty("Accept", "application/json");
            BufferedReader outputStream = httpURLConnection.getOutputStream();
            try {
                String jSONObject = payload.toString();
                Intrinsics.checkNotNullExpressionValue(jSONObject, "toString(...)");
                byte[] bytes = jSONObject.getBytes(Charsets.UTF_8);
                Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
                outputStream.write(bytes);
                Unit unit = Unit.INSTANCE;
                CloseableKt.closeFinally(outputStream, null);
                int responseCode = httpURLConnection.getResponseCode();
                if (200 > responseCode || responseCode >= 300) {
                    throw new IllegalStateException(("HTTP " + responseCode).toString());
                }
                InputStream inputStream = httpURLConnection.getInputStream();
                Intrinsics.checkNotNullExpressionValue(inputStream, "getInputStream(...)");
                Reader inputStreamReader = new InputStreamReader(inputStream, Charsets.UTF_8);
                outputStream = inputStreamReader instanceof BufferedReader ? (BufferedReader) inputStreamReader : new BufferedReader(inputStreamReader, ConstantsKt.DEFAULT_BUFFER_SIZE);
                try {
                    String readText = TextStreamsKt.readText(outputStream);
                    CloseableKt.closeFinally(outputStream, null);
                    if (readText.length() > 1000000) {
                        throw new IllegalArgumentException("Resposta demasiado grande".toString());
                    }
                    lastContact = System.currentTimeMillis();
                    return new JSONObject(readText);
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
}
