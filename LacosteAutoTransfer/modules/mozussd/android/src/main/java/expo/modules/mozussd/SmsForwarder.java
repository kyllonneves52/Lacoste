package expo.modules.mozussd;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.PowerManager;
import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import com.google.android.gms.common.internal.ImagesContract;
import expo.modules.interfaces.permissions.PermissionsResponse;
import expo.modules.mozussd.SmsStore;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicBoolean;
import kotlin.Metadata;
import kotlin.Result;
import kotlin.ResultKt;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.MapsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;
import org.json.JSONObject;

/* compiled from: SmsForwarder.kt */
@Metadata(d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0012\u0010\u000f\u001a\u000e\u0012\u0004\u0012\u00020\u0011\u0012\u0004\u0012\u00020\u00010\u0010J \u0010\u0012\u001a\u00020\u00132\u0006\u0010\u0014\u001a\u00020\u00152\u0010\b\u0002\u0010\u0016\u001a\n\u0012\u0004\u0012\u00020\u0013\u0018\u00010\u0017R\u0016\u0010\u0004\u001a\n \u0006*\u0004\u0018\u00010\u00050\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\fX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\fX\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006\u0018"}, d2 = {"Lexpo/modules/mozussd/SmsForwarder;", "", "<init>", "()V", "executor", "Ljava/util/concurrent/ExecutorService;", "kotlin.jvm.PlatformType", "busy", "Ljava/util/concurrent/atomic/AtomicBoolean;", "restored", "", "lastStartedAt", "", "lastFinishedAt", "lastAttemptAt", PermissionsResponse.STATUS_KEY, "", "", "kick", "", "context", "Landroid/content/Context;", "done", "Lkotlin/Function0;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SmsForwarder {
    private static volatile long lastAttemptAt;
    private static volatile long lastFinishedAt;
    private static volatile long lastStartedAt;
    private static boolean restored;
    public static final SmsForwarder INSTANCE = new SmsForwarder();
    private static final ExecutorService executor = Executors.newSingleThreadExecutor(new ThreadFactory() { // from class: expo.modules.mozussd.SmsForwarder$$ExternalSyntheticLambda0
        @Override // java.util.concurrent.ThreadFactory
        public final Thread newThread(Runnable runnable) {
            Thread executor$lambda$1;
            executor$lambda$1 = SmsForwarder.executor$lambda$1(runnable);
            return executor$lambda$1;
        }
    });
    private static final AtomicBoolean busy = new AtomicBoolean(false);

    private SmsForwarder() {
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Thread executor$lambda$1(Runnable runnable) {
        Thread thread = new Thread(runnable, "Automation-SMS");
        thread.setDaemon(true);
        return thread;
    }

    public final Map<String, Object> status() {
        return MapsKt.mapOf(TuplesKt.to("busy", Boolean.valueOf(busy.get())), TuplesKt.to("lastStartedAt", Long.valueOf(lastStartedAt)), TuplesKt.to("lastFinishedAt", Long.valueOf(lastFinishedAt)), TuplesKt.to("lastAttemptAt", Long.valueOf(lastAttemptAt)));
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static /* synthetic */ void kick$default(SmsForwarder smsForwarder, Context context, Function0 function0, int i, Object obj) {
        if ((i & 2) != 0) {
            function0 = null;
        }
        smsForwarder.kick(context, function0);
    }

    public final void kick(Context context, final Function0<Unit> done) {
        Intrinsics.checkNotNullParameter(context, "context");
        final Context applicationContext = context.getApplicationContext();
        if (busy.compareAndSet(false, true)) {
            executor.execute(new Runnable() { // from class: expo.modules.mozussd.SmsForwarder$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    SmsForwarder.kick$lambda$4(applicationContext, done);
                }
            });
        } else if (done != null) {
            done.invoke();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Finally extract failed */
    public static final void kick$lambda$4(Context context, Function0 function0) {
        JSONObject put;
        Object m468constructorimpl;
        Object obj;
        String obj2;
        lastStartedAt = System.currentTimeMillis();
        try {
            try {
                if (!restored) {
                    SmsStore.Companion companion = SmsStore.INSTANCE;
                    Intrinsics.checkNotNull(context);
                    companion.get(context).recover();
                    restored = true;
                }
                int i = 0;
                while (true) {
                    if (i >= 20) {
                        break;
                    }
                    SmsSettings smsSettings = SmsSettings.INSTANCE;
                    Intrinsics.checkNotNull(context);
                    if (!smsSettings.enabled(context)) {
                        SmsSettings.INSTANCE.note(context, "Encaminhamento e confirmação SMS pausados; fila conservada");
                        break;
                    }
                    if (!SmsSettings.INSTANCE.smsPermission(context)) {
                        SmsSettings.INSTANCE.note(context, "Permissão SMS em falta; conceda nas definições para processar a fila");
                        break;
                    }
                    Object systemService = context.getSystemService("connectivity");
                    Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.net.ConnectivityManager");
                    ConnectivityManager connectivityManager = (ConnectivityManager) systemService;
                    NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(connectivityManager.getActiveNetwork());
                    if (networkCapabilities == null || !networkCapabilities.hasCapability(12)) {
                        break;
                    }
                    JSONObject raw = SmsSettings.INSTANCE.raw(context);
                    Map<String, Object> next = SmsStore.INSTANCE.get(context).next(raw.optBoolean("enabled"), raw.optBoolean("paymentEnabled"));
                    if (next != null) {
                        long parseLong = Long.parseLong(String.valueOf(MapsKt.getValue(next, "id")));
                        if (SmsStore.INSTANCE.get(context).markSending(parseLong)) {
                            lastAttemptAt = System.currentTimeMillis();
                            SmsSettings.INSTANCE.note(context, "A enviar SMS para a API; a aguardar resposta HTTP");
                            Object systemService2 = context.getSystemService("power");
                            Intrinsics.checkNotNull(systemService2, "null cannot be cast to non-null type android.os.PowerManager");
                            PowerManager.WakeLock newWakeLock = ((PowerManager) systemService2).newWakeLock(1, "Operacoes:SmsDelivery");
                            try {
                                newWakeLock.acquire(660000L);
                                boolean areEqual = Intrinsics.areEqual(next.get("channel"), "pagamento");
                                if (areEqual) {
                                    JSONObject put2 = new JSONObject().put("eventId", next.get("sms_id")).put(ReactTextInputShadowNode.PROP_TEXT, next.get("body")).put("sender", next.get("sender")).put("receivedAt", Long.parseLong(String.valueOf(MapsKt.getValue(next, "received_at")))).put("sentAt", Long.parseLong(String.valueOf(MapsKt.getValue(next, "sent_at"))));
                                    Object obj3 = next.get("sim");
                                    if (obj3 == null || (obj2 = obj3.toString()) == null || (obj = StringsKt.toIntOrNull(obj2)) == null) {
                                        obj = JSONObject.NULL;
                                    }
                                    put = put2.put("sim", obj);
                                } else {
                                    put = new JSONObject().put("texto", next.get("body"));
                                }
                                try {
                                    Result.Companion companion2 = Result.INSTANCE;
                                    String open = SmsSecrets.INSTANCE.open(String.valueOf(MapsKt.getValue(next, "key")));
                                    SmsHttpDelivery smsHttpDelivery = SmsHttpDelivery.INSTANCE;
                                    String valueOf = String.valueOf(MapsKt.getValue(next, ImagesContract.URL));
                                    String valueOf2 = String.valueOf(MapsKt.getValue(next, "sms_id"));
                                    String jSONObject = put.toString();
                                    Intrinsics.checkNotNullExpressionValue(jSONObject, "toString(...)");
                                    byte[] bytes = jSONObject.getBytes(Charsets.UTF_8);
                                    Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
                                    SmsHttpResult send$default = SmsHttpDelivery.send$default(smsHttpDelivery, valueOf, open, valueOf2, bytes, 0, areEqual, 16, null);
                                    m468constructorimpl = Result.m468constructorimpl(SmsHttpResult.copy$default(send$default, null, null, open.length() == 0 ? send$default.getResponse() : StringsKt.replace$default(send$default.getResponse(), open, "[chave oculta]", false, 4, (Object) null), null, 11, null));
                                } catch (Throwable th) {
                                    Result.Companion companion3 = Result.INSTANCE;
                                    m468constructorimpl = Result.m468constructorimpl(ResultKt.createFailure(th));
                                }
                                Throwable m471exceptionOrNullimpl = Result.m471exceptionOrNullimpl(m468constructorimpl);
                                if (m471exceptionOrNullimpl != null) {
                                    m468constructorimpl = new SmsHttpResult("REJECTED", null, null, "Chave indisponível; volte a configurar (" + m471exceptionOrNullimpl.getClass().getSimpleName() + ")", 6, null);
                                }
                                SmsHttpResult smsHttpResult = (SmsHttpResult) m468constructorimpl;
                                SmsStore.INSTANCE.get(context).finish(parseLong, smsHttpResult, Integer.parseInt(String.valueOf(MapsKt.getValue(next, "attempts"))) + 1);
                                SmsSettings.INSTANCE.note(context, (areEqual && Intrinsics.areEqual(smsHttpResult.getStatus(), "SENT")) ? "Prova SMS entregue ao gateway; consulte a decisão no histórico" : smsHttpResult.getDetail());
                                if (newWakeLock.isHeld()) {
                                    newWakeLock.release();
                                }
                            } catch (Throwable th2) {
                                if (newWakeLock.isHeld()) {
                                    newWakeLock.release();
                                }
                                throw th2;
                            }
                        }
                        i++;
                    } else if (i == 0) {
                        SmsSettings.INSTANCE.note(context, SmsStore.INSTANCE.get(context).hasPending(raw) ? "Fila verificada; a aguardar a próxima tentativa programada" : "Fila verificada; não há SMS pendentes nos canais ativos");
                    }
                }
                SmsSettings.INSTANCE.note(context, "Sem internet; SMS guardados no telefone");
            } catch (Exception e) {
                SmsSettings smsSettings2 = SmsSettings.INSTANCE;
                Intrinsics.checkNotNull(context);
                smsSettings2.note(context, "Falha ao processar a fila SMS (" + e.getClass().getSimpleName() + "); os registos foram conservados");
                lastFinishedAt = System.currentTimeMillis();
                busy.set(false);
                if (SmsSettings.INSTANCE.enabled(context)) {
                    SmsDeliveryJob.INSTANCE.schedule(context);
                }
                if (function0 == null) {
                }
            }
        } finally {
            lastFinishedAt = System.currentTimeMillis();
            busy.set(false);
            SmsSettings smsSettings3 = SmsSettings.INSTANCE;
            Intrinsics.checkNotNull(context);
            if (smsSettings3.enabled(context)) {
                SmsDeliveryJob.INSTANCE.schedule(context);
            }
            if (function0 != null) {
                function0.invoke();
            }
        }
    }
}
