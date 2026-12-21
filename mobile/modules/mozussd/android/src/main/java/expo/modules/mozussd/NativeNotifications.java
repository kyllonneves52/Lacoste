package expo.modules.mozussd;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.StatusBarNotification;
import expo.modules.interfaces.permissions.PermissionsResponse;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.collections.MapsKt;
import kotlin.io.CloseableKt;
import kotlin.io.ConstantsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.Ref;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: NativeNotifications.kt */
@Metadata(d1 = {"\u0000`\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\t\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\u0003\n\u0002\u0010$\n\u0000\n\u0002\u0010 \n\u0002\b\u000f\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0006\u001a\n \b*\u0004\u0018\u00010\u00070\u00072\u0006\u0010\t\u001a\u00020\nH\u0002J\u0010\u0010\u0013\u001a\u00020\u00142\u0006\u0010\t\u001a\u00020\nH\u0002J#\u0010\u0015\u001a\u0010\u0012\u0004\u0012\u00020\f\u0012\u0004\u0012\u00020\u0017\u0018\u00010\u00162\u0006\u0010\t\u001a\u00020\nH\u0000¢\u0006\u0002\b\u0018J\u000e\u0010\u0019\u001a\u00020\u00122\u0006\u0010\t\u001a\u00020\nJ\u0018\u0010\u001a\u001a\u00020\u001b2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010\u001c\u001a\u00020\u0017H\u0002J\u000e\u0010\u001d\u001a\u00020\u00122\u0006\u0010\t\u001a\u00020\nJ\u001c\u0010\u001e\u001a\u0010\u0012\u0004\u0012\u00020\u0017\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001f2\u0006\u0010\t\u001a\u00020\nJ\"\u0010 \u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0017\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001f0!2\u0006\u0010\t\u001a\u00020\nJ$\u0010\"\u001a\u0010\u0012\u0004\u0012\u00020\u0017\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001f2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010#\u001a\u00020\u0014J\u0010\u0010$\u001a\u00020\u001b2\u0006\u0010\t\u001a\u00020\nH\u0002J\u000e\u0010%\u001a\u00020\u001b2\u0006\u0010\t\u001a\u00020\nJ$\u0010&\u001a\u0010\u0012\u0004\u0012\u00020\u0017\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001f2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010#\u001a\u00020\u0014J\u000e\u0010'\u001a\u00020\u001b2\u0006\u0010\t\u001a\u00020\nJ\u0006\u0010(\u001a\u00020\u001bJ\u000e\u0010)\u001a\u00020\u001b2\u0006\u0010*\u001a\u00020\nJ\u0018\u0010+\u001a\u00020\u001b2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010,\u001a\u00020\fH\u0002J \u0010-\u001a\u00020\u001b2\u0006\u0010\t\u001a\u00020\n2\u0006\u0010.\u001a\u00020\u00142\u0006\u0010/\u001a\u00020\u0012H\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\fX\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\r\u001a\u0004\u0018\u00010\u000eX\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u000f\u001a\u0004\u0018\u00010\u0010X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0012X\u0082\u000e¢\u0006\u0002\n\u0000¨\u00060"}, d2 = {"Lexpo/modules/mozussd/NativeNotifications;", "", "<init>", "()V", "main", "Landroid/os/Handler;", "prefs", "Landroid/content/SharedPreferences;", "kotlin.jvm.PlatformType", "c", "Landroid/content/Context;", "generation", "", "worker", "Ljava/lang/Thread;", "connection", "Ljava/net/HttpURLConnection;", "connected", "", "raw", "Lorg/json/JSONObject;", "smsAccount", "Lkotlin/Pair;", "", "smsAccount$mozusd_release", "enabled", "note", "", "message", "permission", PermissionsResponse.STATUS_KEY, "", "history", "", "account", "input", "clearOwn", "logout", "configure", "pause", "detach", "kick", "context", "listen", "revision", "show", "data", "sound", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class NativeNotifications {
    private static volatile boolean connected;
    private static volatile HttpURLConnection connection;
    private static volatile long generation;
    private static volatile Thread worker;
    public static final NativeNotifications INSTANCE = new NativeNotifications();
    private static final Handler main = new Handler(Looper.getMainLooper());

    private NativeNotifications() {
    }

    private final SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("vendaauto.notifications.v1", 0);
    }

    private final JSONObject raw(Context c) {
        return new JSONObject(prefs(c).getString("preferences", "{}"));
    }

    public final Pair<Long, String> smsAccount$mozusd_release(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        long j = prefs(c).getLong("accountId", 0L);
        String string = prefs(c).getString("credential", null);
        if (string != null && j > 0) {
            try {
                return TuplesKt.to(Long.valueOf(j), SmsSecrets.INSTANCE.open(string));
            } catch (Exception unused) {
            }
        }
        return null;
    }

    public final boolean enabled(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        return raw(c).optBoolean("enabled", true) && prefs(c).getLong("accountId", 0L) > 0 && prefs(c).contains("credential");
    }

    private final void note(Context c, String message) {
        prefs(c).edit().putString("message", message).apply();
    }

    public final boolean permission(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
            return false;
        }
        Object systemService = c.getSystemService("notification");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.NotificationManager");
        return ((NotificationManager) systemService).areNotificationsEnabled();
    }

    public final Map<String, Object> status(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        JSONObject raw = raw(c);
        return MapsKt.mapOf(TuplesKt.to("enabled", Boolean.valueOf(raw.optBoolean("enabled", true))), TuplesKt.to("sales", Boolean.valueOf(raw.optBoolean("sales", true))), TuplesKt.to("simChanges", Boolean.valueOf(raw.optBoolean("simChanges", true))), TuplesKt.to("sound", Boolean.valueOf(raw.optBoolean("sound", true))), TuplesKt.to("connected", Boolean.valueOf(connected)), TuplesKt.to("permission", Boolean.valueOf(permission(c))), TuplesKt.to("accountId", Long.valueOf(prefs(c).getLong("accountId", 0L))), TuplesKt.to("accountName", prefs(c).getString("accountName", "")), TuplesKt.to("message", prefs(c).getString("message", "Entre no Painel para ligar os avisos à sua conta")));
    }

    public final List<Map<String, Object>> history(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        JSONArray jSONArray = new JSONArray(prefs(c).getString("history." + prefs(c).getLong("accountId", 0L), "[]"));
        IntRange until = RangesKt.until(0, jSONArray.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator<Integer> it = until.iterator();
        while (it.hasNext()) {
            JSONObject jSONObject = jSONArray.getJSONObject(((IntIterator) it).nextInt());
            arrayList.add(MapsKt.mapOf(TuplesKt.to("id", Long.valueOf(jSONObject.optLong("id"))), TuplesKt.to("title", jSONObject.optString("title")), TuplesKt.to("body", jSONObject.optString("body")), TuplesKt.to("type", jSONObject.optString("type")), TuplesKt.to("createdAt", jSONObject.optString("created_at"))));
        }
        return CollectionsKt.reversed(arrayList);
    }

    public final synchronized Map<String, Object> account(Context c, JSONObject input) {
        int length;
        String string;
        Intrinsics.checkNotNullParameter(c, "c");
        Intrinsics.checkNotNullParameter(input, "input");
        long optLong = input.optLong("accountId");
        String optString = input.optString("token");
        if (optLong > 0 && 16 <= (length = optString.length()) && length < 513) {
            Intrinsics.checkNotNull(optString);
            String str = optString;
            boolean z = false;
            for (int i = 0; i < str.length(); i++) {
                if (!Character.isISOControl(str.charAt(i))) {
                }
            }
            if (!Intrinsics.areEqual(input.optString("origin"), "https://automacao.mozchats.com")) {
                throw new IllegalArgumentException("Painel de notificações não reconhecido".toString());
            }
            if (optLong == prefs(c).getLong("accountId", 0L) && (string = prefs(c).getString("credential", null)) != null && Intrinsics.areEqual(SmsSecrets.INSTANCE.open(string), optString)) {
                z = true;
            }
            if (!z) {
                detach();
            }
            SharedPreferences.Editor putLong = prefs(c).edit().putLong("accountId", optLong);
            String optString2 = input.optString("name");
            Intrinsics.checkNotNullExpressionValue(optString2, "optString(...)");
            SharedPreferences.Editor putString = putLong.putString("accountName", StringsKt.take(optString2, 100));
            SmsSecrets smsSecrets = SmsSecrets.INSTANCE;
            Intrinsics.checkNotNull(optString);
            putString.putString("credential", smsSecrets.seal(optString)).apply();
            if (!z) {
                clearOwn(c);
            }
            if (!z || !connected) {
                note(c, raw(c).optBoolean("enabled", true) ? "A ligar os avisos da sua conta" : "Notificações pausadas");
            }
            AutomationService.INSTANCE.reconcile(c);
            if (enabled(c)) {
                kick(c);
            }
        }
        throw new IllegalArgumentException("Sessão inválida para notificações".toString());
        return status(c);
    }

    private final void clearOwn(Context c) {
        Object systemService = c.getSystemService("notification");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.NotificationManager");
        NotificationManager notificationManager = (NotificationManager) systemService;
        StatusBarNotification[] activeNotifications = notificationManager.getActiveNotifications();
        Intrinsics.checkNotNullExpressionValue(activeNotifications, "getActiveNotifications(...)");
        ArrayList<StatusBarNotification> arrayList = new ArrayList();
        for (StatusBarNotification statusBarNotification : activeNotifications) {
            String tag = statusBarNotification.getTag();
            if (tag != null && StringsKt.startsWith$default(tag, "VendaAuto:", false, 2, (Object) null)) {
                arrayList.add(statusBarNotification);
            }
        }
        for (StatusBarNotification statusBarNotification2 : arrayList) {
            notificationManager.cancel(statusBarNotification2.getTag(), statusBarNotification2.getId());
        }
    }

    public final synchronized void logout(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        detach();
        prefs(c).edit().remove("credential").remove("accountId").remove("accountName").putString("message", "Entre no Painel para ligar os avisos à sua conta").apply();
        clearOwn(c);
        AutomationService.INSTANCE.reconcile(c);
    }

    public final Map<String, Object> configure(Context c, JSONObject input) {
        Intrinsics.checkNotNullParameter(c, "c");
        Intrinsics.checkNotNullParameter(input, "input");
        JSONObject jSONObject = new JSONObject();
        for (String str : CollectionsKt.listOf((Object[]) new String[]{"enabled", "sales", "simChanges", "sound"})) {
            jSONObject.put(str, input.optBoolean(str, true));
        }
        prefs(c).edit().putString("preferences", jSONObject.toString()).apply();
        if (!enabled(c)) {
            detach();
            note(c, "Notificações pausadas");
        }
        AutomationService.INSTANCE.reconcile(c);
        if (enabled(c)) {
            kick(c);
        }
        return status(c);
    }

    public final void pause(Context c) {
        Intrinsics.checkNotNullParameter(c, "c");
        JSONObject raw = raw(c);
        raw.put("enabled", false);
        configure(c, raw);
    }

    public final synchronized void detach() {
        generation++;
        connected = false;
        HttpURLConnection httpURLConnection = connection;
        if (httpURLConnection != null) {
            httpURLConnection.disconnect();
        }
        connection = null;
        Thread thread = worker;
        if (thread != null) {
            thread.interrupt();
        }
        worker = null;
    }

    public final synchronized void kick(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        final Context applicationContext = context.getApplicationContext();
        Intrinsics.checkNotNull(applicationContext);
        if (!enabled(applicationContext)) {
            detach();
            return;
        }
        Thread thread = worker;
        if (thread == null || !thread.isAlive()) {
            final long j = generation;
            Thread thread2 = new Thread(new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    NativeNotifications.kick$lambda$7(applicationContext, j);
                }
            }, "VendaAuto-notifications");
            thread2.setDaemon(true);
            thread2.start();
            worker = thread2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void kick$lambda$7(Context context, long j) {
        NativeNotifications nativeNotifications = INSTANCE;
        Intrinsics.checkNotNull(context);
        nativeNotifications.listen(context, j);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:174:0x0378 A[Catch: all -> 0x03ab, TRY_LEAVE, TryCatch #9 {all -> 0x03ab, blocks: (B:15:0x00b5, B:31:0x00e5, B:33:0x00eb, B:54:0x014f, B:172:0x0372, B:174:0x0378), top: B:2:0x000f }] */
    /* JADX WARN: Removed duplicated region for block: B:177:0x0382  */
    /* JADX WARN: Removed duplicated region for block: B:179:0x0388 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:198:0x03b1  */
    /* JADX WARN: Removed duplicated region for block: B:200:0x03b7 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r5v0, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r5v1 */
    /* JADX WARN: Type inference failed for: r5v11 */
    /* JADX WARN: Type inference failed for: r5v12 */
    /* JADX WARN: Type inference failed for: r5v19, types: [java.net.HttpURLConnection] */
    /* JADX WARN: Type inference failed for: r5v2 */
    /* JADX WARN: Type inference failed for: r5v20 */
    /* JADX WARN: Type inference failed for: r5v21 */
    /* JADX WARN: Type inference failed for: r5v23 */
    /* JADX WARN: Type inference failed for: r5v25 */
    /* JADX WARN: Type inference failed for: r5v3, types: [java.net.HttpURLConnection] */
    /* JADX WARN: Type inference failed for: r5v48, types: [T, java.lang.String] */
    /* JADX WARN: Type inference failed for: r5v55 */
    /* JADX WARN: Type inference failed for: r5v56 */
    /* JADX WARN: Type inference failed for: r5v8, types: [java.net.HttpURLConnection] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final void listen(final Context c, final long revision) {
        String str;
        String contentType;
        HttpURLConnection httpURLConnection;
        String readLine;
        HttpURLConnection httpURLConnection2;
        BufferedReader bufferedReader;
        boolean z;
        Handler handler;
        Runnable runnable;
        HttpURLConnection r5 = null;
        boolean z2 = false;
        try {
            try {
                long j = prefs(c).getLong("accountId", 0L);
                String str2 = "cursor." + j;
                if (prefs(c).contains(str2)) {
                    try {
                        str = "?after=" + prefs(c).getLong(str2, 0L);
                    } catch (Exception unused) {
                        r5 = null;
                        if (revision == generation) {
                        }
                        if (r5 != null) {
                        }
                        synchronized (this) {
                        }
                    } catch (Throwable th) {
                        th = th;
                        r5 = null;
                        if (r5 != null) {
                        }
                        synchronized (this) {
                        }
                    }
                } else {
                    str = "";
                }
                URLConnection openConnection = new URL("https://automacao.mozchats.com/api/mobile/notifications/stream" + str).openConnection();
                Intrinsics.checkNotNull(openConnection, "null cannot be cast to non-null type java.net.HttpURLConnection");
                r5 = (HttpURLConnection) openConnection;
                try {
                    r5.setInstanceFollowRedirects(false);
                    r5.setConnectTimeout(15000);
                    r5.setReadTimeout(35000);
                    SmsSecrets smsSecrets = SmsSecrets.INSTANCE;
                    String string = prefs(c).getString("credential", "");
                    Intrinsics.checkNotNull(string);
                    r5.setRequestProperty("Authorization", "Bearer " + smsSecrets.open(string));
                    r5.setRequestProperty("Accept", "text/event-stream");
                    synchronized (this) {
                        try {
                            try {
                                if (revision != generation) {
                                    r5.disconnect();
                                    Unit unit = Unit.INSTANCE;
                                    synchronized (this) {
                                        if (revision == generation) {
                                            worker = null;
                                            connection = null;
                                            connected = false;
                                            handler = main;
                                            runnable = new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                                @Override // java.lang.Runnable
                                                public final void run() {
                                                    NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                                }
                                            };
                                            handler.postDelayed(runnable, 5000L);
                                        }
                                        Unit unit2 = Unit.INSTANCE;
                                    }
                                    return;
                                }
                                connection = r5;
                                Unit unit3 = Unit.INSTANCE;
                                int responseCode = r5.getResponseCode();
                                if (responseCode == 401) {
                                    if (revision == generation) {
                                        main.post(new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda1
                                            @Override // java.lang.Runnable
                                            public final void run() {
                                                NativeNotifications.listen$lambda$10(revision, c);
                                            }
                                        });
                                    }
                                    r5.disconnect();
                                    Unit unit4 = Unit.INSTANCE;
                                    synchronized (this) {
                                        if (revision == generation) {
                                            worker = null;
                                            connection = null;
                                            connected = false;
                                            main.postDelayed(new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                                @Override // java.lang.Runnable
                                                public final void run() {
                                                    NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                                }
                                            }, 5000L);
                                        }
                                        Unit unit5 = Unit.INSTANCE;
                                    }
                                    return;
                                }
                                if (responseCode == 200 && (contentType = r5.getContentType()) != null) {
                                    boolean z3 = true;
                                    if (StringsKt.startsWith$default(contentType, "text/event-stream", false, 2, (Object) null)) {
                                        Ref.ObjectRef objectRef = new Ref.ObjectRef();
                                        objectRef.element = "";
                                        InputStream inputStream = r5.getInputStream();
                                        Intrinsics.checkNotNullExpressionValue(inputStream, "getInputStream(...)");
                                        Reader inputStreamReader = new InputStreamReader(inputStream, Charsets.UTF_8);
                                        BufferedReader bufferedReader2 = inputStreamReader instanceof BufferedReader ? (BufferedReader) inputStreamReader : new BufferedReader(inputStreamReader, ConstantsKt.DEFAULT_BUFFER_SIZE);
                                        try {
                                            BufferedReader bufferedReader3 = bufferedReader2;
                                            r5 = r5;
                                            while (revision == generation) {
                                                NativeNotifications nativeNotifications = INSTANCE;
                                                if (!nativeNotifications.enabled(c) || (readLine = bufferedReader3.readLine()) == null) {
                                                    break;
                                                }
                                                boolean z4 = z3;
                                                if (readLine.length() > 65536) {
                                                    throw new IllegalArgumentException("Aviso inválido".toString());
                                                }
                                                httpURLConnection = r5;
                                                try {
                                                    if (StringsKt.startsWith$default(readLine, "event:", z2, 2, (Object) null)) {
                                                        objectRef.element = StringsKt.trim(StringsKt.substringAfter$default(readLine, ':', (String) null, 2, (Object) null)).toString();
                                                    }
                                                    if (StringsKt.startsWith$default(readLine, "data:", false, 2, (Object) null)) {
                                                        JSONObject jSONObject = new JSONObject(StringsKt.trim(StringsKt.substringAfter$default(readLine, ':', (String) null, 2, (Object) null)).toString());
                                                        if (jSONObject.optLong("revendedor_id") != j) {
                                                            throw new IllegalArgumentException("O aviso não pertence à conta ligada".toString());
                                                        }
                                                        if (revision != generation) {
                                                            break;
                                                        }
                                                        if (Intrinsics.areEqual(objectRef.element, "ready")) {
                                                            connected = z4;
                                                            nativeNotifications.note(c, "Avisos ligados a " + nativeNotifications.prefs(c).getString("accountName", "sua conta"));
                                                            bufferedReader = bufferedReader3;
                                                            nativeNotifications.prefs(c).edit().putLong(str2, RangesKt.coerceAtLeast(jSONObject.optLong("cursor"), 0L)).commit();
                                                        } else {
                                                            bufferedReader = bufferedReader3;
                                                            if (Intrinsics.areEqual(objectRef.element, "notification")) {
                                                                JSONObject raw = nativeNotifications.raw(c);
                                                                long j2 = nativeNotifications.prefs(c).getLong(str2, 0L);
                                                                long optLong = jSONObject.optLong("id");
                                                                NativeNotificationPolicy nativeNotificationPolicy = NativeNotificationPolicy.INSTANCE;
                                                                long optLong2 = jSONObject.optLong("revendedor_id");
                                                                String optString = jSONObject.optString("type");
                                                                Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
                                                                long j3 = j;
                                                                if (nativeNotificationPolicy.permits(j3, optLong2, optLong, j2, optString, raw.optBoolean("enabled", z4), raw.optBoolean("sales", z4), raw.optBoolean("simChanges", z4))) {
                                                                    if (!nativeNotifications.permission(c)) {
                                                                        nativeNotifications.note(c, "Permita as notificações nas definições do telefone");
                                                                        CloseableKt.closeFinally(bufferedReader2, null);
                                                                        httpURLConnection.disconnect();
                                                                        Unit unit6 = Unit.INSTANCE;
                                                                        synchronized (this) {
                                                                            if (revision == generation) {
                                                                                worker = null;
                                                                                connection = null;
                                                                                connected = false;
                                                                                handler = main;
                                                                                runnable = new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                                                                    @Override // java.lang.Runnable
                                                                                    public final void run() {
                                                                                        NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                                                                    }
                                                                                };
                                                                                handler.postDelayed(runnable, 5000L);
                                                                            }
                                                                            Unit unit22 = Unit.INSTANCE;
                                                                            return;
                                                                        }
                                                                    }
                                                                    synchronized (nativeNotifications) {
                                                                        if (revision == generation) {
                                                                            z = true;
                                                                            nativeNotifications.show(c, jSONObject, raw.optBoolean("sound", true));
                                                                            Unit unit7 = Unit.INSTANCE;
                                                                        }
                                                                    }
                                                                    CloseableKt.closeFinally(bufferedReader2, null);
                                                                    httpURLConnection.disconnect();
                                                                    Unit unit8 = Unit.INSTANCE;
                                                                    synchronized (this) {
                                                                        if (revision == generation) {
                                                                            worker = null;
                                                                            connection = null;
                                                                            connected = false;
                                                                            handler = main;
                                                                            runnable = new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                                                                @Override // java.lang.Runnable
                                                                                public final void run() {
                                                                                    NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                                                                }
                                                                            };
                                                                            handler.postDelayed(runnable, 5000L);
                                                                        }
                                                                        Unit unit222 = Unit.INSTANCE;
                                                                        return;
                                                                    }
                                                                }
                                                                z = true;
                                                                if (optLong > j2) {
                                                                    nativeNotifications.prefs(c).edit().putLong(str2, optLong).commit();
                                                                }
                                                                z3 = z;
                                                                bufferedReader3 = bufferedReader;
                                                                j = j3;
                                                                httpURLConnection2 = httpURLConnection;
                                                            }
                                                        }
                                                        bufferedReader3 = bufferedReader;
                                                        z3 = z4;
                                                        httpURLConnection2 = httpURLConnection;
                                                    } else {
                                                        z3 = z4;
                                                        httpURLConnection2 = httpURLConnection;
                                                    }
                                                    z2 = false;
                                                    r5 = httpURLConnection2;
                                                } catch (Throwable th2) {
                                                    th = th2;
                                                    Throwable th3 = th;
                                                    try {
                                                        throw th3;
                                                    } catch (Throwable th4) {
                                                        CloseableKt.closeFinally(bufferedReader2, th3);
                                                        throw th4;
                                                    }
                                                }
                                            }
                                            httpURLConnection = r5;
                                            Unit unit9 = Unit.INSTANCE;
                                            CloseableKt.closeFinally(bufferedReader2, null);
                                            httpURLConnection.disconnect();
                                            Unit unit10 = Unit.INSTANCE;
                                            synchronized (this) {
                                                if (revision == generation) {
                                                    worker = null;
                                                    connection = null;
                                                    connected = false;
                                                    main.postDelayed(new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                                        @Override // java.lang.Runnable
                                                        public final void run() {
                                                            NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                                        }
                                                    }, 5000L);
                                                }
                                                Unit unit11 = Unit.INSTANCE;
                                            }
                                            return;
                                        } catch (Throwable th5) {
                                            th = th5;
                                            httpURLConnection = r5;
                                        }
                                    }
                                }
                                throw new IllegalArgumentException("Serviço de avisos indisponível".toString());
                            } catch (Exception unused2) {
                                if (revision == generation) {
                                    note(c, "A aguardar ligação ao ClientesMB; os avisos pendentes serão retomados");
                                }
                                if (r5 != null) {
                                    r5.disconnect();
                                    Unit unit12 = Unit.INSTANCE;
                                }
                                synchronized (this) {
                                    if (revision == generation) {
                                        worker = null;
                                        connection = null;
                                        connected = false;
                                        main.postDelayed(new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                            @Override // java.lang.Runnable
                                            public final void run() {
                                                NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                            }
                                        }, 5000L);
                                    }
                                    Unit unit13 = Unit.INSTANCE;
                                }
                            }
                        } catch (Exception unused3) {
                            r5 = httpURLConnection;
                            if (revision == generation) {
                            }
                            if (r5 != null) {
                            }
                            synchronized (this) {
                            }
                        } catch (Throwable th6) {
                            th = th6;
                            r5 = httpURLConnection;
                            if (r5 != null) {
                                r5.disconnect();
                                Unit unit14 = Unit.INSTANCE;
                            }
                            synchronized (this) {
                                if (revision == generation) {
                                    worker = null;
                                    connection = null;
                                    connected = false;
                                    main.postDelayed(new Runnable() { // from class: expo.modules.mozussd.NativeNotifications$$ExternalSyntheticLambda0
                                        @Override // java.lang.Runnable
                                        public final void run() {
                                            NativeNotifications.listen$lambda$17$lambda$16(revision, c);
                                        }
                                    }, 5000L);
                                }
                                Unit unit15 = Unit.INSTANCE;
                                throw th;
                            }
                        }
                    }
                } catch (Exception unused4) {
                } catch (Throwable th7) {
                    th = th7;
                }
            } catch (Throwable th8) {
                th = th8;
            }
        } catch (Exception unused5) {
            r5 = null;
        } catch (Throwable th9) {
            th = th9;
            r5 = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void listen$lambda$10(long j, Context context) {
        if (j == generation) {
            INSTANCE.logout(context);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void listen$lambda$17$lambda$16(long j, Context context) {
        if (j == generation) {
            NativeNotifications nativeNotifications = INSTANCE;
            if (nativeNotifications.enabled(context)) {
                nativeNotifications.kick(context);
            }
        }
    }

    private final void show(Context c, JSONObject data, boolean sound) {
        long j = data.getLong("revendedor_id");
        long j2 = data.getLong("id");
        boolean areEqual = Intrinsics.areEqual(data.optString("type"), "SIM_CHANGED");
        String str = "vendaauto_banner_v2_" + (areEqual ? "cartoes" : "vendas") + (sound ? "_som" : "_silencio");
        Object systemService = c.getSystemService("notification");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.NotificationManager");
        NotificationManager notificationManager = (NotificationManager) systemService;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel notificationChannel = new NotificationChannel(str, (areEqual ? "Troca de cartão" : "Vendas concluídas").concat(sound ? "" : " · sem som"), 4);
            notificationChannel.setDescription("Avisos do LACOSTE AUTO no topo do ecrã");
            notificationChannel.setLockscreenVisibility(0);
            if (!sound) {
                notificationChannel.setSound(null, null);
            }
            notificationManager.createNotificationChannel(notificationChannel);
        }
        Intent launchIntentForPackage = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (launchIntentForPackage == null) {
            launchIntentForPackage = new Intent();
        }
        int i = (int) (j2 % Integer.MAX_VALUE);
        PendingIntent activity = PendingIntent.getActivity(c, i, launchIntentForPackage, 201326592);
        Integer valueOf = Integer.valueOf(c.getResources().getIdentifier("ic_stat_venda_auto", "drawable", c.getPackageName()));
        Integer num = valueOf.intValue() != 0 ? valueOf : null;
        int intValue = num != null ? num.intValue() : android.R.drawable.stat_notify_more;
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, str) : new Notification.Builder(c);
        builder.setSmallIcon(intValue).setColor(Color.rgb(255, 96, 107)).setContentTitle(data.optString("title")).setContentText(data.optString("body")).setStyle(new Notification.BigTextStyle().bigText(data.optString("body"))).setContentIntent(activity).setAutoCancel(true).setOnlyAlertOnce(true).setVisibility(0);
        if (Build.VERSION.SDK_INT < 26 && sound) {
            builder.setDefaults(1);
        }
        if (Build.VERSION.SDK_INT < 26) {
            builder.setPriority(1);
        }
        notificationManager.notify("VendaAuto:" + j + ":" + j2, i, builder.build());
        JSONArray jSONArray = new JSONArray(prefs(c).getString("history." + j, "[]"));
        IntRange until = RangesKt.until(0, jSONArray.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator<Integer> it = until.iterator();
        while (it.hasNext()) {
            arrayList.add(jSONArray.getJSONObject(((IntIterator) it).nextInt()));
        }
        ArrayList arrayList2 = new ArrayList();
        for (Object obj : arrayList) {
            if (((JSONObject) obj).optLong("id") != j2) {
                arrayList2.add(obj);
            }
        }
        prefs(c).edit().putString("history." + j, new JSONArray((Collection) CollectionsKt.plus((Collection<? extends JSONObject>) CollectionsKt.takeLast(arrayList2, 99), data)).toString()).apply();
        JSONObject optJSONObject = data.optJSONObject("payload");
        if (areEqual && optJSONObject != null) {
            ReceiptSpeech.announce$default(ReceiptSpeech.INSTANCE, c, "sim:" + j + ":" + j2, "SIM_CHANGED", "", null, Integer.valueOf(optJSONObject.optInt("sim")), 16, null);
        }
        if (areEqual || optJSONObject == null) {
            return;
        }
        ReceiptSpeech receiptSpeech = ReceiptSpeech.INSTANCE;
        String str2 = "receipt:" + optJSONObject.optLong("receiptId");
        String optString = optJSONObject.isNull("name") ? "" : optJSONObject.optString("name");
        Intrinsics.checkNotNull(optString);
        ReceiptSpeech.announce$default(receiptSpeech, c, str2, "COMPLETED", optString, "CONCLUIDO", null, 32, null);
    }
}
