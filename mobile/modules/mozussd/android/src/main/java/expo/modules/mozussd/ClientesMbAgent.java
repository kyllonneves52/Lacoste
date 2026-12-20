package expo.modules.mozussd;

import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import com.google.android.gms.dynamite.descriptors.com.google.mlkit.dynamite.barcode.ModuleDescriptor;
import com.google.android.material.internal.ViewUtils;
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
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IndexedValue;
import kotlin.collections.IntIterator;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.io.CloseableKt;
import kotlin.io.ConstantsKt;
import kotlin.io.TextStreamsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: ClientesMbAgent.kt */
@Metadata(d1 = {"\u0000\u0080\u0001\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0010\t\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010%\n\u0000\n\u0002\u0010#\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0005\n\u0002\u0010 \n\u0002\u0010$\n\u0002\b\u0006\n\u0002\u0010\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0018\n\u0002\u0010\b\n\u0002\b\r\bÆ\u0002\u0018\u00002\u00020\u0001:\u0001[B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u001c\u0010\u0012\u001a\n \u0013*\u0004\u0018\u00010\u00050\u00052\n\u0010\u0014\u001a\u00060\u0015j\u0002`\u0016H\u0002J\u0018\u0010\u0018\u001a\n \u0013*\u0004\u0018\u00010\u00190\u00192\u0006\u0010\u001a\u001a\u00020\u001bH\u0002J\u0010\u0010\u001c\u001a\u00020\u001d2\u0006\u0010\u001a\u001a\u00020\u001bH\u0002J\u000e\u0010\u001e\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001bJ\u000e\u0010 \u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001bJ\u0018\u0010!\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001b2\b\u0010\"\u001a\u0004\u0018\u00010\u0005J\u000e\u0010#\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001bJ\"\u0010$\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0005\u0012\u0006\u0012\u0004\u0018\u00010\u00010&0%2\u0006\u0010\u001a\u001a\u00020\u001bJ\u001c\u0010'\u001a\u0010\u0012\u0004\u0012\u00020\u0005\u0012\u0006\u0012\u0004\u0018\u00010\u00010&2\u0006\u0010\u001a\u001a\u00020\u001bJ\u0010\u0010(\u001a\u00020\u00052\u0006\u0010)\u001a\u00020\u0005H\u0002J*\u0010*\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0005\u0012\u0006\u0012\u0004\u0018\u00010\u00010&0%2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010+\u001a\u00020\u001dJ\u000e\u0010,\u001a\u00020-2\u0006\u0010\u001a\u001a\u00020\u001bJ!\u0010.\u001a\u0002H/\"\u0004\b\u0000\u0010/2\f\u00100\u001a\b\u0012\u0004\u0012\u0002H/01H\u0002¢\u0006\u0002\u00102J\u0010\u00103\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001bH\u0002J\u0018\u00104\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u00105\u001a\u000206H\u0002J\"\u00107\u001a\u00020-2\u0006\u00108\u001a\u00020\u00052\u0006\u00109\u001a\u00020\u00052\b\b\u0002\u0010:\u001a\u00020\u001fH\u0002J\u0010\u0010;\u001a\u00020\u00052\u0006\u0010\u001a\u001a\u00020\u001bH\u0002J\u0018\u0010<\u001a\u00020-2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010=\u001a\u000206H\u0002J\u0010\u0010>\u001a\u00020\u001f2\u0006\u0010)\u001a\u000206H\u0002J\u0018\u0010?\u001a\u0002062\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010\"\u001a\u00020\u0005H\u0002J \u0010@\u001a\u00020-2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010=\u001a\u0002062\u0006\u0010A\u001a\u00020\u001fH\u0002J\u0010\u0010B\u001a\u0002062\u0006\u0010=\u001a\u000206H\u0002J\u0010\u0010C\u001a\u0002062\u0006\u0010=\u001a\u000206H\u0002J\u0018\u0010D\u001a\n \u0013*\u0004\u0018\u000106062\u0006\u0010=\u001a\u000206H\u0002J\u0010\u0010E\u001a\u0002062\u0006\u0010=\u001a\u000206H\u0002J\u0016\u0010F\u001a\b\u0012\u0004\u0012\u00020\u00050%2\u0006\u0010G\u001a\u000206H\u0002J\u001a\u0010H\u001a\u00020\u001f2\b\u0010I\u001a\u0004\u0018\u0001062\u0006\u0010J\u001a\u000206H\u0002J.\u0010K\u001a\u00020\u001f2\u0006\u0010I\u001a\u0002062\u0006\u0010L\u001a\u00020\u00052\f\u0010M\u001a\b\u0012\u0004\u0012\u00020\u00050%2\u0006\u0010N\u001a\u00020OH\u0002J\u0010\u0010P\u001a\u00020\u001f2\u0006\u0010=\u001a\u000206H\u0002J \u0010Q\u001a\u00020-2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010=\u001a\u0002062\u0006\u0010R\u001a\u00020\u0005H\u0002J(\u0010S\u001a\u00020-2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010=\u001a\u0002062\u0006\u0010R\u001a\u00020\u00052\u0006\u0010T\u001a\u000206H\u0002J\u0018\u0010U\u001a\u00020-2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010=\u001a\u000206H\u0002J\u0018\u0010V\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010=\u001a\u000206H\u0002J\u000e\u0010W\u001a\u00020\u001f2\u0006\u0010\u001a\u001a\u00020\u001bJ6\u0010X\u001a\u0002062\u0006\u0010\u001a\u001a\u00020\u001b2\u0006\u0010$\u001a\u0002062\u0006\u0010Y\u001a\u00020\u00052\n\b\u0002\u0010Z\u001a\u0004\u0018\u0001062\b\b\u0002\u00103\u001a\u00020\u001fH\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082T¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0005X\u0082T¢\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\bX\u0082T¢\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u0004¢\u0006\u0002\n\u0000R\u001a\u0010\u000b\u001a\u000e\u0012\u0004\u0012\u00020\u0005\u0012\u0004\u0012\u00020\b0\fX\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00050\u000eX\u0082\u0004¢\u0006\u0002\n\u0000R\u001a\u0010\u000f\u001a\u000e\u0012\u0004\u0012\u00020\u0005\u0012\u0004\u0012\u00020\u00050\fX\u0082\u0004¢\u0006\u0002\n\u0000R\u001a\u0010\u0010\u001a\u000e\u0012\u0004\u0012\u00020\u0005\u0012\u0004\u0012\u00020\b0\fX\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\bX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0017\u001a\u00020\u0005X\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006\\"}, d2 = {"Lexpo/modules/mozussd/ClientesMbAgent;", "", "<init>", "()V", "CONFIG", "", "ACTIVE", "INTERVAL", "", "main", "Landroid/os/Handler;", "lastPoll", "", "wakePending", "", "messages", "contacts", "nextDelivery", "failureDetail", "kotlin.jvm.PlatformType", "error", "Ljava/lang/Exception;", "Lkotlin/Exception;", "activeName", "prefs", "Landroid/content/SharedPreferences;", "context", "Landroid/content/Context;", "raw", "Lorg/json/JSONArray;", "enabled", "", "hasWork", "ownsSession", "jobId", "running", "config", "", "", PermissionsResponse.STATUS_KEY, "destination", "value", "configure", "input", "pause", "", "onMain", "T", "action", "Lkotlin/Function0;", "(Lkotlin/jvm/functions/Function0;)Ljava/lang/Object;", "ready", "stillEnabled", "expected", "Lorg/json/JSONObject;", "note", "id", ReactTextInputShadowNode.PROP_TEXT, "contact", "device", "saveWork", "work", "terminal", "current", "launch", "balance", "resultBody", "packageProof", "packageOp", "packageBody", "packageSteps", "json", "packageQueryValid", "session", "op", "packageSessionValid", "code", "steps", "sim", "", "packageOperationVerified", "packageLaunch", "part", "packageStoreSession", "snapshot", "executePackage", "executePending", "tick", "request", "claimId", "payload", "ApiFailure", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class ClientesMbAgent {
    private static final String ACTIVE = "clientesmb.active";
    private static final String CONFIG = "clientesmb.config";
    private static final long INTERVAL = 30000;
    private static long nextDelivery;
    public static final ClientesMbAgent INSTANCE = new ClientesMbAgent();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Map<String, Long> lastPoll = new LinkedHashMap();
    private static final Set<String> wakePending = new LinkedHashSet();
    private static final Map<String, String> messages = new LinkedHashMap();
    private static final Map<String, Long> contacts = new LinkedHashMap();
    private static volatile String activeName = "";

    private ClientesMbAgent() {
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* compiled from: ClientesMbAgent.kt */
    @Metadata(d1 = {"\u0000\u0016\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\b\n\u0002\b\u0005\b\u0002\u0018\u00002\u00060\u0001j\u0002`\u0002B\u000f\u0012\u0006\u0010\u0003\u001a\u00020\u0004¢\u0006\u0004\b\u0005\u0010\u0006R\u0011\u0010\u0003\u001a\u00020\u0004¢\u0006\b\n\u0000\u001a\u0004\b\u0007\u0010\b¨\u0006\t"}, d2 = {"Lexpo/modules/mozussd/ClientesMbAgent$ApiFailure;", "Ljava/lang/Exception;", "Lkotlin/Exception;", "statusCode", "", "<init>", "(I)V", "getStatusCode", "()I", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class ApiFailure extends Exception {
        private final int statusCode;

        public ApiFailure(int i) {
            this.statusCode = i;
        }

        public final int getStatusCode() {
            return this.statusCode;
        }
    }

    private final String failureDetail(Exception error) {
        if (!(error instanceof ApiFailure)) {
            return error.getClass().getSimpleName();
        }
        return "HTTP " + ((ApiFailure) error).getStatusCode();
    }

    private final SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences("mozusd.clientesmb.v1", 0);
    }

    private final JSONArray raw(Context context) {
        String string = prefs(context).getString(CONFIG, "[]");
        return new JSONArray(string != null ? string : "[]");
    }

    public final boolean enabled(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        JSONArray raw = raw(context);
        Iterable until = RangesKt.until(0, raw.length());
        if ((until instanceof Collection) && ((Collection) until).isEmpty()) {
            return false;
        }
        Iterator it = until.iterator();
        while (it.hasNext()) {
            if (raw.getJSONObject(((IntIterator) it).nextInt()).optBoolean("enabled")) {
                return true;
            }
        }
        return false;
    }

    public final boolean hasWork(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        return prefs(context).contains(ACTIVE);
    }

    public final boolean ownsSession(Context context, String jobId) {
        String string;
        Intrinsics.checkNotNullParameter(context, "context");
        return (jobId == null || (string = prefs(context).getString(ACTIVE, null)) == null || !Intrinsics.areEqual(new JSONObject(string).optString("nativeJobId"), jobId)) ? false : true;
    }

    public final boolean running(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        return enabled(context) || hasWork(context);
    }

    public final List<Map<String, Object>> config(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        JSONArray raw = raw(context);
        IntRange until = RangesKt.until(0, raw.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator<Integer> it = until.iterator();
        while (it.hasNext()) {
            JSONObject jSONObject = new JSONObject(raw.getJSONObject(((IntIterator) it).nextInt()).toString());
            Intrinsics.checkNotNullExpressionValue(jSONObject.optString("encryptedKey"), "optString(...)");
            jSONObject.put("hasApiKey", !StringsKt.isBlank(r4));
            jSONObject.remove("encryptedKey");
            arrayList.add(UssdStorage.INSTANCE.toMap(jSONObject));
        }
        return arrayList;
    }

    /* JADX WARN: Code restructure failed: missing block: B:64:0x01b0, code lost:
    
        if (r5 != null) goto L88;
     */
    /* JADX WARN: Removed duplicated region for block: B:102:0x0178 A[Catch: all -> 0x0281, TryCatch #0 {, blocks: (B:3:0x0001, B:5:0x0013, B:6:0x001a, B:8:0x0028, B:9:0x0030, B:12:0x0038, B:14:0x0044, B:15:0x0051, B:17:0x0059, B:19:0x0061, B:21:0x006b, B:24:0x00a3, B:26:0x00d0, B:28:0x00d8, B:29:0x00e0, B:31:0x00eb, B:35:0x00f8, B:36:0x0105, B:38:0x0110, B:40:0x0118, B:42:0x0120, B:43:0x012a, B:45:0x0136, B:46:0x0142, B:48:0x014e, B:50:0x0156, B:51:0x0162, B:53:0x016e, B:55:0x0180, B:57:0x0196, B:59:0x019e, B:61:0x01a6, B:65:0x01cc, B:67:0x01d8, B:69:0x01e0, B:71:0x01e8, B:74:0x01f1, B:75:0x0210, B:77:0x0216, B:80:0x0240, B:82:0x0258, B:84:0x025f, B:88:0x0271, B:95:0x01b4, B:97:0x01bc, B:102:0x0178, B:111:0x0069), top: B:2:0x0001 }] */
    /* JADX WARN: Removed duplicated region for block: B:103:0x017f  */
    /* JADX WARN: Removed duplicated region for block: B:105:0x0141  */
    /* JADX WARN: Removed duplicated region for block: B:45:0x0136 A[Catch: all -> 0x0281, TryCatch #0 {, blocks: (B:3:0x0001, B:5:0x0013, B:6:0x001a, B:8:0x0028, B:9:0x0030, B:12:0x0038, B:14:0x0044, B:15:0x0051, B:17:0x0059, B:19:0x0061, B:21:0x006b, B:24:0x00a3, B:26:0x00d0, B:28:0x00d8, B:29:0x00e0, B:31:0x00eb, B:35:0x00f8, B:36:0x0105, B:38:0x0110, B:40:0x0118, B:42:0x0120, B:43:0x012a, B:45:0x0136, B:46:0x0142, B:48:0x014e, B:50:0x0156, B:51:0x0162, B:53:0x016e, B:55:0x0180, B:57:0x0196, B:59:0x019e, B:61:0x01a6, B:65:0x01cc, B:67:0x01d8, B:69:0x01e0, B:71:0x01e8, B:74:0x01f1, B:75:0x0210, B:77:0x0216, B:80:0x0240, B:82:0x0258, B:84:0x025f, B:88:0x0271, B:95:0x01b4, B:97:0x01bc, B:102:0x0178, B:111:0x0069), top: B:2:0x0001 }] */
    /* JADX WARN: Removed duplicated region for block: B:63:0x01ae  */
    /* JADX WARN: Removed duplicated region for block: B:77:0x0216 A[Catch: all -> 0x0281, TryCatch #0 {, blocks: (B:3:0x0001, B:5:0x0013, B:6:0x001a, B:8:0x0028, B:9:0x0030, B:12:0x0038, B:14:0x0044, B:15:0x0051, B:17:0x0059, B:19:0x0061, B:21:0x006b, B:24:0x00a3, B:26:0x00d0, B:28:0x00d8, B:29:0x00e0, B:31:0x00eb, B:35:0x00f8, B:36:0x0105, B:38:0x0110, B:40:0x0118, B:42:0x0120, B:43:0x012a, B:45:0x0136, B:46:0x0142, B:48:0x014e, B:50:0x0156, B:51:0x0162, B:53:0x016e, B:55:0x0180, B:57:0x0196, B:59:0x019e, B:61:0x01a6, B:65:0x01cc, B:67:0x01d8, B:69:0x01e0, B:71:0x01e8, B:74:0x01f1, B:75:0x0210, B:77:0x0216, B:80:0x0240, B:82:0x0258, B:84:0x025f, B:88:0x0271, B:95:0x01b4, B:97:0x01bc, B:102:0x0178, B:111:0x0069), top: B:2:0x0001 }] */
    /* JADX WARN: Removed duplicated region for block: B:93:0x01af  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final synchronized Map<String, Object> status(Context context) {
        Pair[] pairArr;
        String str;
        Integer num;
        Object optString;
        Object obj;
        Iterator<T> it;
        JSONObject optJSONObject;
        Object opt;
        JSONObject optJSONObject2;
        JSONObject optJSONObject3;
        JSONObject optJSONObject4;
        JSONArray optJSONArray;
        JSONObject optJSONObject5;
        JSONObject optJSONObject6;
        Intrinsics.checkNotNullParameter(context, "context");
        Object obj2 = null;
        String string = prefs(context).getString(ACTIVE, null);
        JSONObject jSONObject = string != null ? new JSONObject(string) : null;
        Map<String, Object> snapshot = UssdSession.INSTANCE.snapshot();
        if (!Intrinsics.areEqual(snapshot.get("jobId"), jSONObject != null ? jSONObject.optString("nativeJobId") : null)) {
            snapshot = null;
        }
        String string2 = prefs(context).getString("lastResult", null);
        Map<String, Object> map = string2 != null ? UssdStorage.INSTANCE.toMap(new JSONObject(string2)) : null;
        pairArr = new Pair[16];
        if (jSONObject == null || (optJSONObject6 = jSONObject.optJSONObject("config")) == null || (str = optJSONObject6.optString("name")) == null) {
            str = activeName;
        }
        pairArr[0] = TuplesKt.to("activeReseller", str);
        pairArr[1] = TuplesKt.to("pendingResult", Boolean.valueOf(hasWork(context)));
        pairArr[2] = TuplesKt.to("serviceRunning", Boolean.valueOf(AutomationService.INSTANCE.getRunning()));
        pairArr[3] = TuplesKt.to("accessibilityConnected", Boolean.valueOf(UssdAccessibilityService.INSTANCE.getInstance() != null));
        pairArr[4] = TuplesKt.to("intervalSeconds", 30);
        pairArr[5] = TuplesKt.to("voiceStatus", ReceiptSpeech.INSTANCE.status(context));
        pairArr[6] = TuplesKt.to("currentPackage", (jSONObject == null || (optJSONObject5 = jSONObject.optJSONObject("packageProgram")) == null) ? null : optJSONObject5.optString("name"));
        if (jSONObject != null) {
            JSONObject jSONObject2 = jSONObject.has("packageProgram") ? jSONObject : null;
            if (jSONObject2 != null) {
                num = Integer.valueOf(jSONObject2.optInt("packageIndex") + 1);
                pairArr[7] = TuplesKt.to("currentOperation", num);
                pairArr[8] = TuplesKt.to("operationsTotal", (jSONObject != null || (optJSONObject4 = jSONObject.optJSONObject("packageProgram")) == null || (optJSONArray = optJSONObject4.optJSONArray("operations")) == null) ? null : Integer.valueOf(optJSONArray.length()));
                pairArr[9] = TuplesKt.to("currentReceiptId", jSONObject == null ? Long.valueOf(jSONObject.optLong("receiptId")) : null);
                pairArr[10] = TuplesKt.to("currentSim", (jSONObject != null || (optJSONObject3 = jSONObject.optJSONObject("receipt")) == null) ? null : Integer.valueOf(optJSONObject3.optInt("cartao_a_usar")));
                if (snapshot != null || (optString = snapshot.get("etapa_ussd")) == null) {
                    optString = jSONObject == null ? jSONObject.optString("phase") : null;
                }
                pairArr[11] = TuplesKt.to("currentStage", optString);
                pairArr[12] = TuplesKt.to("lastResult", map);
                if (jSONObject != null && (optJSONObject2 = jSONObject.optJSONObject("transfer")) != null && (obj = optJSONObject2.opt("saldo_lido")) != null) {
                    if (!Intrinsics.areEqual(obj, JSONObject.NULL)) {
                        obj = null;
                    }
                }
                if (snapshot != null || (obj = snapshot.get("saldo_lido")) == null || !Intrinsics.areEqual(snapshot.get("modo_recibo"), "TRANSFER")) {
                    obj = null;
                }
                pairArr[13] = TuplesKt.to("saldoInicial", obj);
                if (jSONObject != null && (optJSONObject = jSONObject.optJSONObject("balance")) != null && (opt = optJSONObject.opt("saldo_lido")) != null && !Intrinsics.areEqual(opt, JSONObject.NULL)) {
                    obj2 = opt;
                }
                pairArr[14] = TuplesKt.to("saldoFinal", obj2);
                List<Map<String, Object>> config = config(context);
                ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(config, 10));
                it = config.iterator();
                while (it.hasNext()) {
                    Map map2 = (Map) it.next();
                    Pair[] pairArr2 = new Pair[3];
                    pairArr2[0] = TuplesKt.to("id", map2.get("id"));
                    String str2 = messages.get(map2.get("id"));
                    if (str2 == null) {
                        str2 = "A aguardar consulta";
                    }
                    pairArr2[1] = TuplesKt.to("message", str2);
                    Long l = contacts.get(map2.get("id"));
                    pairArr2[2] = TuplesKt.to("lastContact", Long.valueOf(l != null ? l.longValue() : 0L));
                    arrayList.add(MapsKt.mapOf(pairArr2));
                }
                pairArr[15] = TuplesKt.to("resellers", arrayList);
            }
        }
        num = null;
        pairArr[7] = TuplesKt.to("currentOperation", num);
        pairArr[8] = TuplesKt.to("operationsTotal", (jSONObject != null || (optJSONObject4 = jSONObject.optJSONObject("packageProgram")) == null || (optJSONArray = optJSONObject4.optJSONArray("operations")) == null) ? null : Integer.valueOf(optJSONArray.length()));
        pairArr[9] = TuplesKt.to("currentReceiptId", jSONObject == null ? Long.valueOf(jSONObject.optLong("receiptId")) : null);
        pairArr[10] = TuplesKt.to("currentSim", (jSONObject != null || (optJSONObject3 = jSONObject.optJSONObject("receipt")) == null) ? null : Integer.valueOf(optJSONObject3.optInt("cartao_a_usar")));
        if (snapshot != null) {
        }
        if (jSONObject == null) {
        }
        pairArr[11] = TuplesKt.to("currentStage", optString);
        pairArr[12] = TuplesKt.to("lastResult", map);
        if (jSONObject != null) {
            if (!Intrinsics.areEqual(obj, JSONObject.NULL)) {
            }
        }
        if (snapshot != null) {
        }
        obj = null;
        pairArr[13] = TuplesKt.to("saldoInicial", obj);
        if (jSONObject != null) {
            obj2 = opt;
        }
        pairArr[14] = TuplesKt.to("saldoFinal", obj2);
        List<Map<String, Object>> config2 = config(context);
        ArrayList arrayList2 = new ArrayList(CollectionsKt.collectionSizeOrDefault(config2, 10));
        it = config2.iterator();
        while (it.hasNext()) {
        }
        pairArr[15] = TuplesKt.to("resellers", arrayList2);
        return MapsKt.mapOf(pairArr);
    }

    private final String destination(String value) {
        URL url = new URL(StringsKt.trim(value).toString());
        if (Intrinsics.areEqual(url.getProtocol(), "https")) {
            String host = url.getHost();
            Intrinsics.checkNotNullExpressionValue(host, "getHost(...)");
            if (!StringsKt.isBlank(host) && url.getUserInfo() == null && url.getQuery() == null && url.getRef() == null) {
                String path = url.getPath();
                Intrinsics.checkNotNullExpressionValue(path, "getPath(...)");
                if (!StringsKt.endsWith$default(path, "/ativos", false, 2, (Object) null)) {
                    throw new IllegalArgumentException("O link GET deve terminar em /ativos".toString());
                }
                String externalForm = url.toExternalForm();
                Intrinsics.checkNotNullExpressionValue(externalForm, "toExternalForm(...)");
                return externalForm;
            }
        }
        throw new IllegalArgumentException("Use um link HTTPS sem chave na URL".toString());
    }

    /* JADX WARN: Removed duplicated region for block: B:104:0x0319 A[Catch: all -> 0x03f9, TryCatch #0 {, blocks: (B:4:0x0007, B:6:0x0019, B:7:0x0047, B:9:0x004d, B:11:0x0072, B:13:0x007b, B:14:0x0088, B:16:0x00a2, B:18:0x00bf, B:20:0x00c5, B:23:0x0111, B:25:0x011a, B:26:0x012f, B:28:0x0138, B:30:0x016a, B:33:0x019e, B:36:0x01cf, B:38:0x01f8, B:39:0x0200, B:41:0x0206, B:43:0x0212, B:49:0x0230, B:50:0x023b, B:47:0x023c, B:57:0x0254, B:58:0x025f, B:60:0x0260, B:61:0x026b, B:63:0x0123, B:67:0x00ec, B:71:0x00f8, B:72:0x00fe, B:74:0x0104, B:76:0x010e, B:78:0x026c, B:79:0x0277, B:84:0x0278, B:85:0x0283, B:90:0x028b, B:93:0x0298, B:94:0x02a3, B:95:0x02a4, B:97:0x02b3, B:101:0x02fd, B:102:0x0313, B:104:0x0319, B:105:0x0347, B:107:0x034d, B:109:0x035c, B:110:0x0364, B:112:0x036a, B:116:0x037f, B:118:0x0383, B:120:0x0395, B:123:0x03bd, B:133:0x03d5, B:135:0x03db, B:138:0x03e1, B:139:0x03ec, B:140:0x02bd, B:141:0x02c1, B:143:0x02c7, B:147:0x02da, B:149:0x02e0, B:152:0x02eb, B:153:0x02f6, B:156:0x03ed, B:157:0x03f8), top: B:3:0x0007 }] */
    /* JADX WARN: Removed duplicated region for block: B:135:0x03db A[Catch: all -> 0x03f9, TRY_LEAVE, TryCatch #0 {, blocks: (B:4:0x0007, B:6:0x0019, B:7:0x0047, B:9:0x004d, B:11:0x0072, B:13:0x007b, B:14:0x0088, B:16:0x00a2, B:18:0x00bf, B:20:0x00c5, B:23:0x0111, B:25:0x011a, B:26:0x012f, B:28:0x0138, B:30:0x016a, B:33:0x019e, B:36:0x01cf, B:38:0x01f8, B:39:0x0200, B:41:0x0206, B:43:0x0212, B:49:0x0230, B:50:0x023b, B:47:0x023c, B:57:0x0254, B:58:0x025f, B:60:0x0260, B:61:0x026b, B:63:0x0123, B:67:0x00ec, B:71:0x00f8, B:72:0x00fe, B:74:0x0104, B:76:0x010e, B:78:0x026c, B:79:0x0277, B:84:0x0278, B:85:0x0283, B:90:0x028b, B:93:0x0298, B:94:0x02a3, B:95:0x02a4, B:97:0x02b3, B:101:0x02fd, B:102:0x0313, B:104:0x0319, B:105:0x0347, B:107:0x034d, B:109:0x035c, B:110:0x0364, B:112:0x036a, B:116:0x037f, B:118:0x0383, B:120:0x0395, B:123:0x03bd, B:133:0x03d5, B:135:0x03db, B:138:0x03e1, B:139:0x03ec, B:140:0x02bd, B:141:0x02c1, B:143:0x02c7, B:147:0x02da, B:149:0x02e0, B:152:0x02eb, B:153:0x02f6, B:156:0x03ed, B:157:0x03f8), top: B:3:0x0007 }] */
    /* JADX WARN: Removed duplicated region for block: B:138:0x03e1 A[Catch: all -> 0x03f9, TRY_ENTER, TryCatch #0 {, blocks: (B:4:0x0007, B:6:0x0019, B:7:0x0047, B:9:0x004d, B:11:0x0072, B:13:0x007b, B:14:0x0088, B:16:0x00a2, B:18:0x00bf, B:20:0x00c5, B:23:0x0111, B:25:0x011a, B:26:0x012f, B:28:0x0138, B:30:0x016a, B:33:0x019e, B:36:0x01cf, B:38:0x01f8, B:39:0x0200, B:41:0x0206, B:43:0x0212, B:49:0x0230, B:50:0x023b, B:47:0x023c, B:57:0x0254, B:58:0x025f, B:60:0x0260, B:61:0x026b, B:63:0x0123, B:67:0x00ec, B:71:0x00f8, B:72:0x00fe, B:74:0x0104, B:76:0x010e, B:78:0x026c, B:79:0x0277, B:84:0x0278, B:85:0x0283, B:90:0x028b, B:93:0x0298, B:94:0x02a3, B:95:0x02a4, B:97:0x02b3, B:101:0x02fd, B:102:0x0313, B:104:0x0319, B:105:0x0347, B:107:0x034d, B:109:0x035c, B:110:0x0364, B:112:0x036a, B:116:0x037f, B:118:0x0383, B:120:0x0395, B:123:0x03bd, B:133:0x03d5, B:135:0x03db, B:138:0x03e1, B:139:0x03ec, B:140:0x02bd, B:141:0x02c1, B:143:0x02c7, B:147:0x02da, B:149:0x02e0, B:152:0x02eb, B:153:0x02f6, B:156:0x03ed, B:157:0x03f8), top: B:3:0x0007 }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final synchronized List<Map<String, Object>> configure(Context context, JSONArray input) {
        SharedPreferences.Editor putString;
        List<Map<String, Object>> config;
        Object obj;
        SharedPreferences sharedPreferences;
        String optString;
        JSONArray input2 = input;
        synchronized (this) {
            Intrinsics.checkNotNullParameter(context, "context");
            Intrinsics.checkNotNullParameter(input2, "input");
            if (input2.length() > 50) {
                throw new IllegalArgumentException("Pode configurar até 50 revendedores por telefone".toString());
            }
            SharedPreferences prefs = prefs(context);
            JSONArray raw = raw(context);
            IntRange until = RangesKt.until(0, raw.length());
            LinkedHashMap linkedHashMap = new LinkedHashMap(RangesKt.coerceAtLeast(MapsKt.mapCapacity(CollectionsKt.collectionSizeOrDefault(until, 10)), 16));
            Iterator<Integer> it = until.iterator();
            while (it.hasNext()) {
                int nextInt = ((IntIterator) it).nextInt();
                Pair pair = TuplesKt.to(raw.getJSONObject(nextInt).getString("id"), raw.getJSONObject(nextInt));
                linkedHashMap.put(pair.getFirst(), pair.getSecond());
            }
            Object obj2 = null;
            String string = prefs.getString(ACTIVE, null);
            JSONObject jSONObject = string != null ? new JSONObject(string).getJSONObject("config") : null;
            LinkedHashSet linkedHashSet = new LinkedHashSet();
            LinkedHashSet linkedHashSet2 = new LinkedHashSet();
            JSONArray jSONArray = new JSONArray();
            int length = input2.length();
            int i = 0;
            while (i < length) {
                JSONObject jSONObject2 = input2.getJSONObject(i);
                String string2 = jSONObject2.getString("id");
                Intrinsics.checkNotNull(string2);
                if (!new Regex("[a-zA-Z0-9_-]{1,100}").matches(string2) || !linkedHashSet.add(string2)) {
                    throw new IllegalArgumentException("Identificador de revendedor inválido ou repetido".toString());
                }
                JSONObject jSONObject3 = (JSONObject) linkedHashMap.get(string2);
                String optString2 = jSONObject2.optString("apiKey");
                Intrinsics.checkNotNullExpressionValue(optString2, "optString(...)");
                String obj3 = StringsKt.trim(optString2).toString();
                if (obj3.length() != 0) {
                    int length2 = obj3.length();
                    if (8 <= length2 && length2 < 2049) {
                        String str = obj3;
                        sharedPreferences = prefs;
                        for (int i2 = 0; i2 < str.length(); i2++) {
                            if (!Character.isISOControl(str.charAt(i2))) {
                            }
                        }
                    }
                    throw new IllegalArgumentException("Introduza a API key individual do revendedor".toString());
                }
                sharedPreferences = prefs;
                if (obj3.length() > 0) {
                    optString = SmsSecrets.INSTANCE.seal(obj3);
                } else {
                    optString = jSONObject3 != null ? jSONObject3.optString("encryptedKey") : null;
                    if (optString == null) {
                        optString = "";
                    }
                }
                if (StringsKt.isBlank(optString)) {
                    throw new IllegalArgumentException("Introduza a API key individual do revendedor".toString());
                }
                String string3 = jSONObject2.getString("pullUrl");
                Intrinsics.checkNotNullExpressionValue(string3, "getString(...)");
                String destination = destination(string3);
                if (!linkedHashSet2.add(destination + "|" + SmsSecrets.INSTANCE.open(optString))) {
                    throw new IllegalArgumentException("Este revendedor já está configurado neste link".toString());
                }
                JSONObject put = new JSONObject().put("id", string2);
                String optString3 = jSONObject2.optString("name");
                LinkedHashMap linkedHashMap2 = linkedHashMap;
                Intrinsics.checkNotNullExpressionValue(optString3, "optString(...)");
                String take = StringsKt.take(StringsKt.trim(optString3).toString(), 100);
                if (StringsKt.isBlank(take)) {
                    take = "Revendedor";
                }
                LinkedHashSet linkedHashSet3 = linkedHashSet2;
                int i3 = length;
                int i4 = i;
                JSONObject put2 = put.put("name", take).put("pullUrl", destination).put("resultUrl", StringsKt.removeSuffix(destination, "/ativos") + (StringsKt.contains$default(destination, "/api/mozusd/", false, 2, (Object) null) ? "/resultado" : "/concluir")).put("encryptedKey", optString).put("enabled", jSONObject2.optBoolean("enabled"));
                if (Intrinsics.areEqual(jSONObject != null ? jSONObject.optString("id") : null, string2)) {
                    if (Intrinsics.areEqual(jSONObject.optString("pullUrl"), destination)) {
                        SmsSecrets smsSecrets = SmsSecrets.INSTANCE;
                        String optString4 = jSONObject.optString("encryptedKey");
                        Intrinsics.checkNotNullExpressionValue(optString4, "optString(...)");
                        if (Intrinsics.areEqual(smsSecrets.open(optString4), SmsSecrets.INSTANCE.open(optString))) {
                        }
                    }
                    throw new IllegalArgumentException("Aguarde a entrega do pedido atual antes de trocar o link ou a chave".toString());
                }
                jSONArray.put(put2);
                input2 = input;
                obj2 = null;
                prefs = sharedPreferences;
                linkedHashMap = linkedHashMap2;
                length = i3;
                linkedHashSet2 = linkedHashSet3;
                i = i4 + 1;
            }
            SharedPreferences sharedPreferences2 = prefs;
            Object obj4 = obj2;
            LinkedHashMap linkedHashMap3 = linkedHashMap;
            if (jSONObject != null && !linkedHashSet.contains(jSONObject.getString("id"))) {
                throw new IllegalArgumentException("Aguarde a entrega do resultado antes de remover este revendedor".toString());
            }
            Iterable until2 = RangesKt.until(0, jSONArray.length());
            if (!(until2 instanceof Collection) || !((Collection) until2).isEmpty()) {
                Iterator it2 = until2.iterator();
                while (true) {
                    if (!it2.hasNext()) {
                        break;
                    }
                    if (jSONArray.getJSONObject(((IntIterator) it2).nextInt()).optBoolean("enabled")) {
                        if (Build.VERSION.SDK_INT >= 33) {
                            if (context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                                throw new IllegalArgumentException("Permita notificações para manter a automação visível".toString());
                            }
                        }
                    }
                }
                putString = sharedPreferences2.edit().putString(CONFIG, jSONArray.toString());
                for (Map.Entry entry : linkedHashMap3.entrySet()) {
                    String str2 = (String) entry.getKey();
                    JSONObject jSONObject4 = (JSONObject) entry.getValue();
                    IntRange until3 = RangesKt.until(0, jSONArray.length());
                    ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until3, 10));
                    Iterator<Integer> it3 = until3.iterator();
                    while (it3.hasNext()) {
                        arrayList.add(jSONArray.getJSONObject(((IntIterator) it3).nextInt()));
                    }
                    Iterator it4 = arrayList.iterator();
                    while (true) {
                        if (!it4.hasNext()) {
                            obj = obj4;
                            break;
                        }
                        obj = it4.next();
                        if (Intrinsics.areEqual(((JSONObject) obj).optString("id"), str2)) {
                            break;
                        }
                    }
                    JSONObject jSONObject5 = (JSONObject) obj;
                    if (jSONObject5 != null && Intrinsics.areEqual(jSONObject5.optString("pullUrl"), jSONObject4.optString("pullUrl"))) {
                        SmsSecrets smsSecrets2 = SmsSecrets.INSTANCE;
                        String optString5 = jSONObject5.optString("encryptedKey");
                        Intrinsics.checkNotNullExpressionValue(optString5, "optString(...)");
                        String open = smsSecrets2.open(optString5);
                        SmsSecrets smsSecrets3 = SmsSecrets.INSTANCE;
                        String optString6 = jSONObject4.optString("encryptedKey");
                        Intrinsics.checkNotNullExpressionValue(optString6, "optString(...)");
                        if (!Intrinsics.areEqual(open, smsSecrets3.open(optString6))) {
                        }
                    }
                    putString.remove("clientesmb.pull." + str2);
                }
                if (putString.commit()) {
                    throw new IllegalStateException("Não foi possível guardar os revendedores".toString());
                }
                config = config(context);
            }
            putString = sharedPreferences2.edit().putString(CONFIG, jSONArray.toString());
            while (r3.hasNext()) {
            }
            if (putString.commit()) {
            }
        }
        return config;
    }

    public final void pause(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        JSONArray raw = raw(context);
        int length = raw.length();
        for (int i = 0; i < length; i++) {
            raw.getJSONObject(i).put("enabled", false);
        }
        prefs(context).edit().putString(CONFIG, raw.toString()).commit();
    }

    private final <T> T onMain(final Function0<? extends T> action) {
        final CompletableFuture completableFuture = new CompletableFuture();
        main.post(new Runnable() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ClientesMbAgent.onMain$lambda$33(completableFuture, action);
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
    public static final void onMain$lambda$33(CompletableFuture completableFuture, Function0 function0) {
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
        return ((Boolean) onMain(new Function0() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda3
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                boolean ready$lambda$34;
                ready$lambda$34 = ClientesMbAgent.ready$lambda$34(context);
                return Boolean.valueOf(ready$lambda$34);
            }
        })).booleanValue();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final boolean ready$lambda$34(Context context) {
        UssdAccessibilityService companion;
        Object systemService = context.getSystemService("keyguard");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.KeyguardManager");
        if (((KeyguardManager) systemService).isDeviceLocked()) {
            return false;
        }
        Object systemService2 = context.getSystemService("power");
        Intrinsics.checkNotNull(systemService2, "null cannot be cast to non-null type android.os.PowerManager");
        return ((PowerManager) systemService2).isInteractive() && !UssdSession.INSTANCE.active() && context.checkSelfPermission("android.permission.CALL_PHONE") == 0 && context.checkSelfPermission("android.permission.READ_PHONE_STATE") == 0 && (companion = UssdAccessibilityService.INSTANCE.getInstance()) != null && companion.canConfirmNoPhonePopup();
    }

    private final boolean stillEnabled(Context context, JSONObject expected) {
        Object obj;
        JSONArray raw = raw(context);
        IntRange until = RangesKt.until(0, raw.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator<Integer> it = until.iterator();
        while (it.hasNext()) {
            arrayList.add(raw.getJSONObject(((IntIterator) it).nextInt()));
        }
        Iterator it2 = arrayList.iterator();
        while (true) {
            if (!it2.hasNext()) {
                obj = null;
                break;
            }
            obj = it2.next();
            if (Intrinsics.areEqual(((JSONObject) obj).optString("id"), expected.optString("id"))) {
                break;
            }
        }
        JSONObject jSONObject = (JSONObject) obj;
        if (jSONObject != null && jSONObject.optBoolean("enabled") && Intrinsics.areEqual(jSONObject.optString("pullUrl"), expected.optString("pullUrl"))) {
            SmsSecrets smsSecrets = SmsSecrets.INSTANCE;
            String optString = jSONObject.optString("encryptedKey");
            Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
            String open = smsSecrets.open(optString);
            SmsSecrets smsSecrets2 = SmsSecrets.INSTANCE;
            String optString2 = expected.optString("encryptedKey");
            Intrinsics.checkNotNullExpressionValue(optString2, "optString(...)");
            if (Intrinsics.areEqual(open, smsSecrets2.open(optString2))) {
                return true;
            }
        }
        return false;
    }

    static /* synthetic */ void note$default(ClientesMbAgent clientesMbAgent, String str, String str2, boolean z, int i, Object obj) {
        if ((i & 4) != 0) {
            z = false;
        }
        clientesMbAgent.note(str, str2, z);
    }

    private final synchronized void note(String id, String text, boolean contact) {
        messages.put(id, text);
        if (contact) {
            contacts.put(id, Long.valueOf(System.currentTimeMillis()));
        }
    }

    private final String device(Context context) {
        SharedPreferences prefs = prefs(context);
        String string = prefs.getString("deviceId", null);
        if (string != null) {
            return string;
        }
        String uuid = UUID.randomUUID().toString();
        Intrinsics.checkNotNullExpressionValue(uuid, "toString(...)");
        if (prefs.edit().putString("deviceId", uuid).commit()) {
            return uuid;
        }
        throw new IllegalStateException("Check failed.");
    }

    private final void saveWork(Context context, JSONObject work) {
        if (!prefs(context).edit().putString(ACTIVE, work.toString()).commit()) {
            throw new IllegalStateException("Check failed.");
        }
    }

    private final boolean terminal(JSONObject value) {
        UssdResultDeliveryPolicy ussdResultDeliveryPolicy = UssdResultDeliveryPolicy.INSTANCE;
        String optString = value.optString("state");
        Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
        return ussdResultDeliveryPolicy.terminal(optString, value.has("resultReady") ? Boolean.valueOf(value.optBoolean("resultReady")) : null);
    }

    private final JSONObject current(Context context, String jobId) {
        Object obj;
        JSONObject jSONObject = (JSONObject) onMain(new Function0() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda4
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                JSONObject current$lambda$38;
                current$lambda$38 = ClientesMbAgent.current$lambda$38();
                return current$lambda$38;
            }
        });
        if (Intrinsics.areEqual(jSONObject.optString("jobId"), jobId)) {
            return jSONObject;
        }
        Iterator<T> it = UssdStorage.INSTANCE.history(context).iterator();
        while (true) {
            if (!it.hasNext()) {
                obj = null;
                break;
            }
            obj = it.next();
            if (Intrinsics.areEqual(((Map) obj).get("jobId"), jobId)) {
                break;
            }
        }
        Map map = (Map) obj;
        JSONObject jSONObject2 = map != null ? new JSONObject(map) : new JSONObject().put("state", "UNKNOWN").put("resultReady", true).put("popupClosed", false).put("motivo_paragem", "REINICIO").put("error", "Execução interrompida; a transferência não será repetida. É necessário verificar o saldo final.");
        Intrinsics.checkNotNull(jSONObject2);
        return jSONObject2;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final JSONObject current$lambda$38() {
        return new JSONObject(UssdSession.INSTANCE.snapshot());
    }

    private final void launch(final Context context, final JSONObject work, final boolean balance) {
        Map mapOf;
        List<UssdStep> steps;
        JSONObject jSONObject = work.getJSONObject("receipt");
        int optInt = balance ? work.optInt("attempt", 1) : work.optInt("attempt") + 1;
        final String str = work.getString("jobId") + (balance ? "-balance" : "-transfer-" + optInt);
        work.put("attempt", optInt).put("nativeJobId", str).put("phase", balance ? "BALANCE_WAIT" : "TRANSFER_WAIT");
        saveWork(context, work);
        try {
            final int i = jSONObject.getInt("cartao_a_usar");
            if (!balance) {
                ClientesMbTransferPolicy clientesMbTransferPolicy = ClientesMbTransferPolicy.INSTANCE;
                String string = jSONObject.getString("mb_total");
                Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
                String string2 = jSONObject.getString("numero_receber");
                Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
                steps = clientesMbTransferPolicy.steps(string, string2, i);
            } else {
                steps = CollectionsKt.emptyList();
            }
            final List<UssdStep> list = steps;
            mapOf = (Map) onMain(new Function0() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda5
                @Override // kotlin.jvm.functions.Function0
                public final Object invoke() {
                    Map launch$lambda$41;
                    launch$lambda$41 = ClientesMbAgent.launch$lambda$41(balance, context, work, i, list, str);
                    return launch$lambda$41;
                }
            });
        } catch (Exception e) {
            mapOf = MapsKt.mapOf(TuplesKt.to("state", "UNKNOWN"), TuplesKt.to("resultReady", true), TuplesKt.to("error", "Falha ao preparar a sessão: " + e.getClass().getSimpleName()));
        }
        if (terminal(new JSONObject(mapOf))) {
            work.put(balance ? "balance" : "transfer", new JSONObject(mapOf));
            work.put("phase", balance ? "OUTBOX" : "AFTER_TRANSFER").put("phaseAt", System.currentTimeMillis());
            saveWork(context, work);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Map launch$lambda$41(boolean z, Context context, JSONObject jSONObject, int i, List list, String str) {
        Context context2;
        if (z) {
            context2 = context;
        } else {
            ClientesMbAgent clientesMbAgent = INSTANCE;
            JSONObject jSONObject2 = jSONObject.getJSONObject("config");
            Intrinsics.checkNotNullExpressionValue(jSONObject2, "getJSONObject(...)");
            context2 = context;
            if (!clientesMbAgent.stillEnabled(context2, jSONObject2)) {
                return MapsKt.mapOf(TuplesKt.to("state", "CANCELLED"), TuplesKt.to("resultReady", true), TuplesKt.to("popupClosed", true), TuplesKt.to("code", "*162#"), TuplesKt.to("sim", Integer.valueOf(i)), TuplesKt.to("destinatario_pode_ter_sido_enviado", false), TuplesKt.to("error", "Revendedor pausado durante a consulta; não iniciou USSD"));
            }
        }
        return UssdSession.start$default(UssdSession.INSTANCE, context2, z ? "*100#" : "*162#", i - 1, list, "DIALER", str, !z, z ? "BALANCE" : "TRANSFER", null, null, ViewUtils.EDGE_TO_EDGE_FLAGS, null);
    }

    /* JADX WARN: Code restructure failed: missing block: B:48:0x0147, code lost:
    
        if (r0 == null) goto L48;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final JSONObject resultBody(JSONObject work) {
        String optString;
        if (work.has("packageProgram")) {
            return packageBody(work);
        }
        JSONObject optJSONObject = work.optJSONObject("receipt");
        if (optJSONObject == null) {
            optJSONObject = new JSONObject();
        }
        JSONObject optJSONObject2 = work.optJSONObject("transfer");
        if (optJSONObject2 == null && (optJSONObject2 = work.optJSONObject("result")) == null) {
            optJSONObject2 = new JSONObject().put("state", "UNKNOWN").put("resultReady", true);
        }
        JSONObject optJSONObject3 = work.optJSONObject("balance");
        JSONObject put = new JSONObject(optJSONObject2.toString()).put("consulta_saldo_final", optJSONObject3 == null ? JSONObject.NULL : optJSONObject3);
        if (work.optBoolean("closedAfterTimeout")) {
            put.put("popupClosed", true);
        }
        JSONArray jSONArray = new JSONArray();
        Iterator it = CollectionsKt.listOfNotNull((Object[]) new JSONObject[]{optJSONObject2, optJSONObject3}).iterator();
        while (it.hasNext()) {
            JSONArray optJSONArray = ((JSONObject) it.next()).optJSONArray("tempos_etapas");
            if (optJSONArray != null) {
                int length = optJSONArray.length();
                for (int i = 0; i < length; i++) {
                    jSONArray.put(optJSONArray.get(i));
                }
            }
        }
        put.put("tempos_etapas", jSONArray).put("resultReady", true);
        JSONObject put2 = new JSONObject().put("origem", "mozusd").put("versao_fluxo", 2).put("claim_id", work.getString("claimId")).put("recibo_id", work.getLong("receiptId")).put("device_id", work.optString("deviceId")).put("sim", optJSONObject.optInt("cartao_a_usar", optJSONObject2.optInt("sim"))).put("mb_total", optJSONObject.optString("mb_total")).put("numero_receber", optJSONObject.optString("numero_receber")).put("saldo_inicial", optJSONObject2.has("saldo_lido") ? optJSONObject2.opt("saldo_lido") : JSONObject.NULL).put("saldo_final", (optJSONObject3 == null || !optJSONObject3.has("saldo_lido")) ? JSONObject.NULL : optJSONObject3.opt("saldo_lido"));
        JSONObject optJSONObject4 = optJSONObject2.optJSONObject("operatorConfirmation");
        if (optJSONObject4 != null && (optString = optJSONObject4.optString("content")) != null) {
            if (StringsKt.isBlank(optString)) {
                optString = null;
            }
        }
        optString = optJSONObject2.optString("lastModalResponse", optJSONObject2.optString("response"));
        JSONObject put3 = put2.put("mensagem_operadora", optString).put("resultado", put);
        Intrinsics.checkNotNullExpressionValue(put3, "put(...)");
        return put3;
    }

    private final JSONObject packageProof(JSONObject work) {
        JSONArray optJSONArray = work.optJSONArray("packageProofs");
        if (optJSONArray == null) {
            optJSONArray = new JSONArray();
            work.put("packageProofs", optJSONArray);
        }
        int optInt = work.optInt("packageIndex");
        while (optJSONArray.length() <= optInt) {
            optJSONArray.put(new JSONObject());
        }
        JSONObject jSONObject = optJSONArray.getJSONObject(optInt);
        Intrinsics.checkNotNullExpressionValue(jSONObject, "getJSONObject(...)");
        return jSONObject;
    }

    private final JSONObject packageOp(JSONObject work) {
        return work.getJSONObject("packageProgram").getJSONArray("operations").getJSONObject(work.optInt("packageIndex"));
    }

    private final JSONObject packageBody(JSONObject work) {
        JSONObject jSONObject = work.getJSONObject("receipt");
        JSONObject jSONObject2 = work.getJSONObject("packageProgram");
        JSONObject put = new JSONObject().put("origem", "mozusd").put("versao_fluxo", 3).put("claim_id", work.getString("claimId")).put("device_id", work.getString("deviceId")).put("recibo_id", work.getLong("receiptId")).put("package_id", jSONObject2.getString("planId")).put("sim", jSONObject2.getInt("sim")).put("mb_total", jSONObject.optString("mb_total")).put("numero_receber", jSONObject.getString("numero_receber"));
        JSONObject put2 = new JSONObject().put("state", work.optBoolean("packageComplete") ? "COMPLETED" : "UNKNOWN").put("resultReady", true);
        JSONArray optJSONArray = work.optJSONArray("packageProofs");
        if (optJSONArray == null) {
            optJSONArray = new JSONArray();
        }
        JSONObject put3 = put.put("resultado", put2.put("pacote_operacoes", optJSONArray));
        Intrinsics.checkNotNullExpressionValue(put3, "put(...)");
        return put3;
    }

    private final List<String> packageSteps(JSONObject json) {
        ArrayList arrayList;
        JSONArray optJSONArray = json.optJSONArray("steps");
        if (optJSONArray != null) {
            IntRange until = RangesKt.until(0, optJSONArray.length());
            ArrayList arrayList2 = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
            Iterator<Integer> it = until.iterator();
            while (it.hasNext()) {
                arrayList2.add(optJSONArray.getString(((IntIterator) it).nextInt()));
            }
            arrayList = arrayList2;
        } else {
            arrayList = null;
        }
        return arrayList == null ? CollectionsKt.emptyList() : arrayList;
    }

    private final boolean packageQueryValid(JSONObject session, JSONObject op) {
        if (session == null) {
            return false;
        }
        JSONObject jSONObject = op.getJSONObject("balance");
        String string = jSONObject.getString("ussdCode");
        Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
        Intrinsics.checkNotNull(jSONObject);
        if (packageSessionValid(session, string, packageSteps(jSONObject), op.getInt("sim")) && (session.opt("saldo_lido") instanceof Number)) {
            PackageFlowPolicy packageFlowPolicy = PackageFlowPolicy.INSTANCE;
            String optString = session.optString("texto_saldo_lido");
            Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
            String string2 = jSONObject.getString("label");
            Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
            String string3 = jSONObject.getString("unit");
            Intrinsics.checkNotNullExpressionValue(string3, "getString(...)");
            if (Intrinsics.areEqual(packageFlowPolicy.readBalance(optString, string2, string3), session.optDouble("saldo_lido"))) {
                return true;
            }
        }
        return false;
    }

    private final boolean packageSessionValid(JSONObject session, String code, List<String> steps, int sim) {
        ArrayList arrayList;
        JSONArray optJSONArray = session.optJSONArray("optionsExecuted");
        if (optJSONArray != null) {
            IntRange until = RangesKt.until(0, optJSONArray.length());
            ArrayList arrayList2 = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
            Iterator<Integer> it = until.iterator();
            while (it.hasNext()) {
                arrayList2.add(optJSONArray.optString(((IntIterator) it).nextInt()));
            }
            arrayList = arrayList2;
        } else {
            arrayList = null;
        }
        if (arrayList == null) {
            arrayList = CollectionsKt.emptyList();
        }
        JSONArray optJSONArray2 = session.optJSONArray("sends");
        if (optJSONArray2 == null) {
            optJSONArray2 = new JSONArray();
        }
        if (Intrinsics.areEqual(session.optString("code"), code) && session.optInt("sim") == sim && session.optBoolean("popupClosed") && session.optBoolean("resultReady") && Intrinsics.areEqual(arrayList, steps)) {
            Iterable<IndexedValue> withIndex = CollectionsKt.withIndex(steps);
            if (!(withIndex instanceof Collection) || !((Collection) withIndex).isEmpty()) {
                for (IndexedValue indexedValue : withIndex) {
                    int index = indexedValue.getIndex();
                    String str = (String) indexedValue.component2();
                    Iterable until2 = RangesKt.until(0, optJSONArray2.length());
                    if (!(until2 instanceof Collection) || !((Collection) until2).isEmpty()) {
                        Iterator it2 = until2.iterator();
                        while (it2.hasNext()) {
                            JSONObject optJSONObject = optJSONArray2.optJSONObject(((IntIterator) it2).nextInt());
                            if (optJSONObject == null || optJSONObject.optInt("step") != index + 1 || !Intrinsics.areEqual(optJSONObject.optString("input"), str) || !Intrinsics.areEqual(optJSONObject.optString(PermissionsResponse.STATUS_KEY), "SENT") || !optJSONObject.optBoolean("verified")) {
                            }
                        }
                    }
                }
            }
            return true;
        }
        return false;
    }

    /* JADX WARN: Code restructure failed: missing block: B:19:0x006f, code lost:
    
        if (r10 == null) goto L22;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final boolean packageOperationVerified(JSONObject work) {
        String optString;
        JSONObject optJSONObject;
        JSONObject packageProof = packageProof(work);
        JSONObject packageOp = packageOp(work);
        JSONObject optJSONObject2 = packageProof.optJSONObject("transfer");
        if (optJSONObject2 == null) {
            return false;
        }
        JSONObject optJSONObject3 = packageProof.optJSONObject("before");
        Intrinsics.checkNotNull(packageOp);
        if (!packageQueryValid(optJSONObject3, packageOp) || !packageQueryValid(packageProof.optJSONObject("after"), packageOp)) {
            return false;
        }
        String string = packageOp.getString("ussdCode");
        Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
        if (!packageSessionValid(optJSONObject2, string, packageSteps(packageOp), packageOp.getInt("sim"))) {
            return false;
        }
        JSONObject jSONObject = packageOp.getJSONObject("balance");
        JSONObject optJSONObject4 = optJSONObject2.optJSONObject("operatorConfirmation");
        if (optJSONObject4 != null && (optString = optJSONObject4.optString("content")) != null) {
            if (StringsKt.isBlank(optString)) {
                optString = null;
            }
        }
        optString = optJSONObject2.optString("lastModalResponse", optJSONObject2.optString("response"));
        String str = optString;
        Object opt = jSONObject.opt("expectedDelta");
        if (!(opt instanceof Number)) {
            opt = null;
        }
        Double valueOf = opt != null ? Double.valueOf(((Number) opt).doubleValue()) : null;
        PackageFlowPolicy packageFlowPolicy = PackageFlowPolicy.INSTANCE;
        Double valueOf2 = Double.valueOf(packageProof.getJSONObject("before").optDouble("saldo_lido"));
        Double valueOf3 = Double.valueOf(packageProof.getJSONObject("after").optDouble("saldo_lido"));
        String string2 = jSONObject.getString("direction");
        Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
        boolean z = optJSONObject2.optBoolean("operatorConfirmed") && (optJSONObject = optJSONObject2.optJSONObject("operatorConfirmation")) != null && optJSONObject.optBoolean("finalWindow");
        String optString2 = packageOp.optString("successText");
        Intrinsics.checkNotNullExpressionValue(optString2, "optString(...)");
        Intrinsics.checkNotNull(str);
        String string3 = work.getJSONObject("packageProgram").getString("number");
        Intrinsics.checkNotNullExpressionValue(string3, "getString(...)");
        return packageFlowPolicy.result(valueOf2, valueOf3, string2, valueOf, z, optString2, str, string3, packageOp.optLong("mb"));
    }

    /* JADX WARN: Removed duplicated region for block: B:21:0x0112  */
    /* JADX WARN: Removed duplicated region for block: B:24:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final void packageLaunch(Context context, JSONObject work, String part) {
        List<String> packageSteps;
        int i;
        final Context context2;
        Map mapOf;
        final JSONObject packageOp = packageOp(work);
        boolean areEqual = Intrinsics.areEqual(part, "TRANSFER");
        final boolean z = !areEqual;
        final JSONObject jSONObject = packageOp.getJSONObject("balance");
        final String string = !areEqual ? jSONObject.getString("ussdCode") : packageOp.getString("ussdCode");
        if (areEqual) {
            Intrinsics.checkNotNull(packageOp);
            packageSteps = packageSteps(packageOp);
        } else {
            Intrinsics.checkNotNull(jSONObject);
            packageSteps = packageSteps(jSONObject);
        }
        final List<String> list = packageSteps;
        if (list.size() > 12 || 1 > (i = packageOp.getInt("sim")) || i >= 3) {
            throw new IllegalArgumentException("Fluxo de pacote inválido".toString());
        }
        String string2 = work.getString("jobId");
        int optInt = work.optInt("packageIndex");
        String lowerCase = part.toLowerCase(Locale.ROOT);
        Intrinsics.checkNotNullExpressionValue(lowerCase, "toLowerCase(...)");
        final String str = string2 + "-package-" + optInt + "-" + lowerCase;
        work.put("nativeJobId", str).put("phase", "PACKAGE_" + part + "_WAIT").put("phaseAt", System.currentTimeMillis());
        saveWork(context, work);
        try {
            context2 = context;
        } catch (Exception e) {
            e = e;
            context2 = context;
        }
        try {
            mapOf = (Map) onMain(new Function0() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda6
                @Override // kotlin.jvm.functions.Function0
                public final Object invoke() {
                    Map packageLaunch$lambda$56;
                    packageLaunch$lambda$56 = ClientesMbAgent.packageLaunch$lambda$56(context2, string, packageOp, list, str, z, jSONObject);
                    return packageLaunch$lambda$56;
                }
            });
        } catch (Exception e2) {
            e = e2;
            mapOf = MapsKt.mapOf(TuplesKt.to("state", "UNKNOWN"), TuplesKt.to("resultReady", true), TuplesKt.to("popupClosed", false), TuplesKt.to("error", "Falha ao preparar o pacote: " + e.getClass().getSimpleName()));
            if (terminal(new JSONObject(mapOf))) {
            }
        }
        if (terminal(new JSONObject(mapOf))) {
            return;
        }
        packageStoreSession(context2, work, part, new JSONObject(mapOf));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Multi-variable type inference failed */
    public static final Map packageLaunch$lambda$56(Context context, String str, JSONObject jSONObject, List list, String str2, boolean z, JSONObject jSONObject2) {
        String str3;
        UssdSession ussdSession = UssdSession.INSTANCE;
        Intrinsics.checkNotNull(str);
        int i = jSONObject.getInt("sim") - 1;
        List list2 = list;
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(list2, 10));
        Iterator it = list2.iterator();
        while (it.hasNext()) {
            arrayList.add(new UssdStep((String) it.next(), null, 2, 0 == true ? 1 : 0));
        }
        ArrayList arrayList2 = arrayList;
        boolean z2 = !z;
        if (z) {
            str3 = "PACKAGE_BALANCE";
        } else {
            str3 = Intrinsics.areEqual(jSONObject.getString("kind"), "daily") ? "TRANSFER" : "CUSTOM";
        }
        String str4 = str3;
        String string = jSONObject2.getString("label");
        Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
        String string2 = jSONObject2.getString("unit");
        Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
        return ussdSession.start(context, str, i, arrayList2, "DIALER", str2, z2, str4, string, string2);
    }

    private final void packageStoreSession(Context context, JSONObject work, String part, JSONObject snapshot) {
        JSONObject packageProof = packageProof(work);
        String lowerCase = part.toLowerCase(Locale.ROOT);
        Intrinsics.checkNotNullExpressionValue(lowerCase, "toLowerCase(...)");
        packageProof.put(lowerCase, snapshot);
        String str = "OUTBOX";
        if (Intrinsics.areEqual(part, "BEFORE")) {
            JSONObject packageOp = packageOp(work);
            Intrinsics.checkNotNullExpressionValue(packageOp, "packageOp(...)");
            if (packageQueryValid(snapshot, packageOp) && !work.optBoolean("workflowTimedOut")) {
                str = "PACKAGE_TRANSFER_START";
            }
        } else if (Intrinsics.areEqual(part, "TRANSFER")) {
            str = "PACKAGE_AFTER_START";
        } else if (packageOperationVerified(work) && !work.optBoolean("workflowTimedOut")) {
            if (work.optInt("packageIndex") + 1 < work.getJSONObject("packageProgram").getJSONArray("operations").length()) {
                work.put("packageIndex", work.optInt("packageIndex") + 1);
                str = "PACKAGE_BEFORE_START";
            } else {
                work.put("packageComplete", true);
            }
        }
        work.put("phase", str).put("phaseAt", System.currentTimeMillis());
        saveWork(context, work);
    }

    private final void executePackage(Context context, JSONObject work) {
        String string = work.getString("phase");
        Intrinsics.checkNotNull(string);
        String removeSuffix = StringsKt.removeSuffix(StringsKt.removeSuffix(StringsKt.removePrefix(string, "PACKAGE_"), "_START"), "_WAIT");
        JSONObject packageOp = packageOp(work);
        String string2 = work.getJSONObject("config").getString("id");
        long currentTimeMillis = System.currentTimeMillis();
        Intrinsics.checkNotNull(string2);
        note$default(this, string2, "Recibo " + work.getLong("receiptId") + " · " + work.getJSONObject("packageProgram").getString("name") + " · envio " + (work.optInt("packageIndex") + 1) + " · " + removeSuffix + " · SIM " + packageOp.getInt("sim"), false, 4, null);
        if (StringsKt.endsWith$default(string, "_WAIT", false, 2, (Object) null)) {
            String string3 = work.getString("nativeJobId");
            Intrinsics.checkNotNullExpressionValue(string3, "getString(...)");
            JSONObject current = current(context, string3);
            if (terminal(current)) {
                packageStoreSession(context, work, removeSuffix, current);
                return;
            }
            return;
        }
        if (Intrinsics.areEqual(removeSuffix, "TRANSFER")) {
            JSONObject jSONObject = work.getJSONObject("config");
            Intrinsics.checkNotNullExpressionValue(jSONObject, "getJSONObject(...)");
            if (!stillEnabled(context, jSONObject) || work.optBoolean("workflowTimedOut")) {
                work.put("phase", "OUTBOX");
                saveWork(context, work);
                return;
            }
        }
        if (ready(context)) {
            if (Intrinsics.areEqual(removeSuffix, "AFTER")) {
                long optLong = work.optLong("packageClearSince");
                if (optLong == 0) {
                    work.put("packageClearSince", currentTimeMillis);
                    saveWork(context, work);
                    return;
                } else {
                    if (currentTimeMillis - optLong < 500) {
                        return;
                    }
                    work.remove("packageClearSince");
                    JSONObject optJSONObject = packageProof(work).optJSONObject("transfer");
                    if (optJSONObject != null) {
                        optJSONObject.put("popupClosed", true);
                    }
                }
            }
            packageLaunch(context, work, removeSuffix);
            return;
        }
        work.remove("packageClearSince");
        if (currentTimeMillis - work.optLong("phaseAt", currentTimeMillis) > 15000) {
            work.put("phase", "OUTBOX");
            saveWork(context, work);
        }
    }

    /* JADX WARN: Can't fix incorrect switch cases order, some code will duplicate */
    /* JADX WARN: Code restructure failed: missing block: B:211:0x02a9, code lost:
    
        if (r8.equals("BALANCE_WAIT") == false) goto L102;
     */
    /* JADX WARN: Failed to find 'out' block for switch in B:68:0x017b. Please report as an issue. */
    /* JADX WARN: Removed duplicated region for block: B:174:0x047b A[Catch: Exception -> 0x03fa, TRY_ENTER, TRY_LEAVE, TryCatch #5 {Exception -> 0x03fa, blocks: (B:193:0x03f6, B:174:0x047b), top: B:192:0x03f6 }] */
    /* JADX WARN: Removed duplicated region for block: B:181:0x048a A[Catch: Exception -> 0x0344, TRY_LEAVE, TryCatch #10 {Exception -> 0x0344, blocks: (B:88:0x02f5, B:172:0x040a, B:179:0x0484, B:181:0x048a), top: B:67:0x017b }] */
    /* JADX WARN: Removed duplicated region for block: B:185:0x04bf A[Catch: Exception -> 0x04d2, TryCatch #11 {Exception -> 0x04d2, blocks: (B:90:0x033c, B:146:0x034d, B:149:0x035f, B:152:0x0368, B:154:0x0375, B:155:0x0383, B:183:0x04b5, B:185:0x04bf, B:186:0x04ca), top: B:67:0x017b }] */
    /* JADX WARN: Removed duplicated region for block: B:36:0x04e7 A[Catch: Exception -> 0x0545, TryCatch #9 {Exception -> 0x0545, blocks: (B:34:0x04dd, B:36:0x04e7, B:38:0x04f1, B:39:0x04f8, B:41:0x0500), top: B:33:0x04dd }] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    private final boolean executePending(Context context, final JSONObject work) {
        Context context2;
        String str;
        String str2;
        String str3;
        String str4;
        String str5;
        String str6;
        JSONObject jSONObject;
        String str7;
        String str8;
        String str9;
        String str10;
        String str11;
        String optString;
        String str12;
        long j;
        String str13;
        Object obj;
        String str14;
        String str15;
        JSONObject request$default;
        String str16;
        String str17;
        String str18;
        JSONObject jSONObject2;
        String str19;
        SharedPreferences.Editor putString;
        ClientesMbAgent clientesMbAgent = this;
        JSONObject jSONObject3 = work.getJSONObject("config");
        String string = jSONObject3.getString("id");
        long currentTimeMillis = System.currentTimeMillis();
        JSONObject jSONObject4 = work.getJSONObject("receipt");
        String optString2 = jSONObject4.optString("nome", jSONObject4.optString("name"));
        String str20 = "receipt:" + work.getLong("receiptId");
        if (jSONObject4.optBoolean("envio_manual") || jSONObject4.optDouble("value", 0.0d) <= 0.0d) {
            context2 = context;
            str = optString2;
            str2 = str20;
            str3 = string;
            str4 = "receipt";
            str5 = "name";
            str6 = "receiptId";
        } else {
            ReceiptSpeech receiptSpeech = ReceiptSpeech.INSTANCE;
            Intrinsics.checkNotNull(optString2);
            str4 = "receipt";
            str6 = "receiptId";
            str3 = string;
            str5 = "name";
            ReceiptSpeech.announce$default(receiptSpeech, context, str20, "PAYMENT", optString2, null, null, 48, null);
            context2 = context;
            str2 = str20;
            str = optString2;
        }
        String string2 = jSONObject3.getString(str5);
        Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
        activeName = string2;
        String str21 = "phase";
        if (work.has("phase")) {
            jSONObject = jSONObject3;
        } else {
            jSONObject = jSONObject3;
            work.put("phase", work.has("result") ? "OUTBOX" : "TRANSFER_WAIT").put("nativeJobId", work.getString("jobId"));
        }
        String str22 = str;
        if (currentTimeMillis - work.optLong("startedAt", currentTimeMillis) < (work.has("packageProgram") ? 720000L : ClientesMbTransferPolicy.WORKFLOW_TIMEOUT_MS) || Intrinsics.areEqual(work.optString("phase"), "OUTBOX") || work.optBoolean("workflowTimedOut")) {
            str7 = "getString(...)";
            str8 = str2;
            str9 = str5;
            str10 = str6;
        } else {
            work.put("workflowTimedOut", true);
            clientesMbAgent.onMain(new Function0() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda1
                @Override // kotlin.jvm.functions.Function0
                public final Object invoke() {
                    Unit executePending$lambda$57;
                    executePending$lambda$57 = ClientesMbAgent.executePending$lambda$57(work);
                    return executePending$lambda$57;
                }
            });
            str8 = str2;
            if (CollectionsKt.listOf((Object[]) new String[]{"TRANSFER_WAIT", "BALANCE_WAIT"}).contains(work.optString("phase"))) {
                str7 = "getString(...)";
                str9 = str5;
                str10 = str6;
            } else {
                String optString3 = work.optString("phase");
                Intrinsics.checkNotNullExpressionValue(optString3, "optString(...)");
                str9 = str5;
                str7 = "getString(...)";
                str10 = str6;
                if (!StringsKt.startsWith$default(optString3, "PACKAGE_", false, 2, (Object) null)) {
                    work.put("phase", "OUTBOX");
                }
            }
            saveWork(context, work);
        }
        try {
            optString = work.optString("phase");
            Intrinsics.checkNotNullExpressionValue(optString, "optString(...)");
            str12 = "descartado";
        } catch (Exception e) {
            e = e;
        }
        try {
            if (StringsKt.startsWith$default(optString, "PACKAGE_", false, 2, (Object) null)) {
                executePackage(context, work);
            } else {
                String string3 = work.getString("phase");
                if (string3 != null) {
                    try {
                        j = 0;
                        try {
                            try {
                                switch (string3.hashCode()) {
                                    case -1952196675:
                                        str13 = "phase";
                                        obj = "OUTBOX";
                                        str14 = "workflowTimedOut";
                                        String str23 = str3;
                                        String str24 = str10;
                                        str15 = str7;
                                        if (!string3.equals(obj)) {
                                            str11 = str23;
                                            str12 = "descartado";
                                            if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                                Map<String, Long> map = lastPoll;
                                                Long l = map.get(str11);
                                                if (currentTimeMillis - (l != null ? l.longValue() : j) >= 30000) {
                                                    map.put(str11, Long.valueOf(currentTimeMillis));
                                                    Intrinsics.checkNotNull(jSONObject);
                                                    String string4 = work.getString("claimId");
                                                    Intrinsics.checkNotNullExpressionValue(string4, str15);
                                                    clientesMbAgent = this;
                                                    try {
                                                        JSONObject request$default2 = request$default(clientesMbAgent, context, jSONObject, string4, null, false, 8, null);
                                                        if (!request$default2.optBoolean(str12) && !request$default2.optBoolean("encerrado")) {
                                                            return true;
                                                        }
                                                        work.put(str14, true);
                                                        clientesMbAgent.onMain(new Function0() { // from class: expo.modules.mozussd.ClientesMbAgent$$ExternalSyntheticLambda2
                                                            @Override // kotlin.jvm.functions.Function0
                                                            public final Object invoke() {
                                                                Unit executePending$lambda$60;
                                                                executePending$lambda$60 = ClientesMbAgent.executePending$lambda$60(work);
                                                                return executePending$lambda$60;
                                                            }
                                                        });
                                                        saveWork(context, work);
                                                        return true;
                                                    } catch (Exception e2) {
                                                        e = e2;
                                                        Intrinsics.checkNotNull(str11);
                                                        note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                                        return true;
                                                    }
                                                }
                                            }
                                            return true;
                                        }
                                        if (currentTimeMillis < nextDelivery) {
                                            return true;
                                        }
                                        nextDelivery = currentTimeMillis + 30000;
                                        JSONObject optJSONObject = work.optJSONObject("delivery");
                                        if (optJSONObject == null) {
                                            optJSONObject = clientesMbAgent.resultBody(work);
                                            work.put("delivery", optJSONObject);
                                            INSTANCE.saveWork(context2, work);
                                        }
                                        JSONObject jSONObject5 = optJSONObject;
                                        Intrinsics.checkNotNull(jSONObject);
                                        String string5 = work.getString("claimId");
                                        Intrinsics.checkNotNullExpressionValue(string5, str15);
                                        JSONObject jSONObject6 = jSONObject;
                                        try {
                                            request$default = request$default(clientesMbAgent, context, jSONObject6, string5, jSONObject5, false, 16, null);
                                        } catch (Exception e3) {
                                            e = e3;
                                        }
                                        try {
                                            if (request$default.optBoolean("recebido")) {
                                                str16 = "descartado";
                                            } else {
                                                str16 = "descartado";
                                                try {
                                                    if (!request$default.optBoolean(str16)) {
                                                        throw new IllegalArgumentException("Resultado ainda não aceite".toString());
                                                    }
                                                } catch (Exception e4) {
                                                    e = e4;
                                                    clientesMbAgent = this;
                                                    str11 = str23;
                                                    Intrinsics.checkNotNull(str11);
                                                    note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                                    return true;
                                                }
                                            }
                                            if (request$default.optBoolean("recebido")) {
                                                try {
                                                    if (!request$default.optBoolean(str16)) {
                                                        ReceiptSpeech receiptSpeech2 = ReceiptSpeech.INSTANCE;
                                                        Intrinsics.checkNotNull(str22);
                                                        String optString4 = request$default.optString(PermissionsResponse.STATUS_KEY);
                                                        Intrinsics.checkNotNullExpressionValue(optString4, "optString(...)");
                                                        str17 = PermissionsResponse.STATUS_KEY;
                                                        str3 = str23;
                                                        str18 = "Recibo ";
                                                        jSONObject2 = jSONObject5;
                                                        str19 = str16;
                                                        try {
                                                            ReceiptSpeech.announce$default(receiptSpeech2, context, str8, "COMPLETED", str22, optString4, null, 32, null);
                                                            putString = prefs(context).edit().remove(ACTIVE).putString("lastResult", new JSONObject().put("recibo_id", work.getLong(str24)).put("revendedor", jSONObject6.getString(str9)).put(str17, request$default.optString(str17)).put("confirmacao_origem", request$default.optString("confirmacao_origem")).put("saldo_inicial", jSONObject2.opt("saldo_inicial")).put("saldo_final", jSONObject2.opt("saldo_final")).put("mensagem_operadora", jSONObject2.optString("mensagem_operadora")).toString());
                                                            if (request$default.optBoolean(str19)) {
                                                                putString.putString("clientesmb.lastUndelivered", work.toString());
                                                            }
                                                            if (putString.commit()) {
                                                                throw new IllegalStateException("Check failed.");
                                                            }
                                                            Intrinsics.checkNotNull(str3);
                                                            note(str3, str18 + work.getLong(str24) + ": " + request$default.optString(str17, "resultado anterior arquivado"), true);
                                                            nextDelivery = 0L;
                                                            activeName = "";
                                                            return true;
                                                        } catch (Exception e5) {
                                                            e = e5;
                                                            clientesMbAgent = this;
                                                            str11 = str3;
                                                            Intrinsics.checkNotNull(str11);
                                                            note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                                            return true;
                                                        }
                                                    }
                                                } catch (Exception e6) {
                                                    e = e6;
                                                    str3 = str23;
                                                    clientesMbAgent = this;
                                                    str11 = str3;
                                                    Intrinsics.checkNotNull(str11);
                                                    note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                                    return true;
                                                }
                                            }
                                            str17 = PermissionsResponse.STATUS_KEY;
                                            str3 = str23;
                                            str18 = "Recibo ";
                                            str19 = str16;
                                            jSONObject2 = jSONObject5;
                                            putString = prefs(context).edit().remove(ACTIVE).putString("lastResult", new JSONObject().put("recibo_id", work.getLong(str24)).put("revendedor", jSONObject6.getString(str9)).put(str17, request$default.optString(str17)).put("confirmacao_origem", request$default.optString("confirmacao_origem")).put("saldo_inicial", jSONObject2.opt("saldo_inicial")).put("saldo_final", jSONObject2.opt("saldo_final")).put("mensagem_operadora", jSONObject2.optString("mensagem_operadora")).toString());
                                            if (request$default.optBoolean(str19)) {
                                            }
                                            if (putString.commit()) {
                                            }
                                        } catch (Exception e7) {
                                            e = e7;
                                            clientesMbAgent = this;
                                            str21 = str23;
                                            str11 = str21;
                                            Intrinsics.checkNotNull(str11);
                                            note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                            return true;
                                        }
                                        break;
                                    case -284517096:
                                        try {
                                            break;
                                        } catch (Exception e8) {
                                            e = e8;
                                            str21 = str3;
                                            str11 = str21;
                                            Intrinsics.checkNotNull(str11);
                                            note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                            return true;
                                        }
                                    case -233231105:
                                        if (!string3.equals("BALANCE_START")) {
                                            str13 = "phase";
                                            obj = "OUTBOX";
                                            str14 = "workflowTimedOut";
                                            str11 = str3;
                                            str15 = str7;
                                            str12 = "descartado";
                                            if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                            }
                                            return true;
                                        }
                                        if (ready(context)) {
                                            clientesMbAgent.launch(context2, work, true);
                                        } else if (currentTimeMillis - work.optLong("phaseAt", currentTimeMillis) > 15000) {
                                            work.put("phase", "OUTBOX");
                                            saveWork(context, work);
                                        }
                                        str13 = "phase";
                                        obj = "OUTBOX";
                                        str14 = "workflowTimedOut";
                                        str11 = str3;
                                        str15 = str7;
                                        str12 = "descartado";
                                        if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                        }
                                        return true;
                                    case -117670130:
                                        boolean z = false;
                                        if (string3.equals("AFTER_TRANSFER")) {
                                            JSONObject jSONObject7 = work.getJSONObject("transfer");
                                            if (jSONObject7.has("destinatario_pode_ter_sido_enviado")) {
                                                ClientesMbTransferPolicy clientesMbTransferPolicy = ClientesMbTransferPolicy.INSTANCE;
                                                String optString5 = jSONObject7.optString("state");
                                                Intrinsics.checkNotNullExpressionValue(optString5, "optString(...)");
                                                boolean optBoolean = jSONObject7.optBoolean("destinatario_pode_ter_sido_enviado");
                                                boolean optBoolean2 = jSONObject7.optBoolean("popupClosed");
                                                int optInt = work.optInt("attempt");
                                                String optString6 = jSONObject7.optString("motivo_paragem");
                                                Intrinsics.checkNotNullExpressionValue(optString6, "optString(...)");
                                                if (clientesMbTransferPolicy.canRetryTransfer(optString5, optBoolean, optBoolean2, optInt, optString6)) {
                                                    z = true;
                                                }
                                            }
                                            ClientesMbTransferPolicy clientesMbTransferPolicy2 = ClientesMbTransferPolicy.INSTANCE;
                                            String optString7 = jSONObject7.optString("state");
                                            Intrinsics.checkNotNullExpressionValue(optString7, "optString(...)");
                                            boolean z2 = z;
                                            if (clientesMbTransferPolicy2.confirmed(optString7, jSONObject7.optBoolean("operatorConfirmed"), jSONObject7.optBoolean("popupClosed"), jSONObject7.optBoolean("resultReady"))) {
                                                work.put("phase", "OUTBOX");
                                            } else if (z2 && !work.optBoolean("workflowTimedOut")) {
                                                work.put("phase", "TRANSFER_START");
                                            } else if (Intrinsics.areEqual(jSONObject7.optString("motivo_paragem"), "SALDO_INSUFICIENTE")) {
                                                work.put("phase", "OUTBOX");
                                            } else if (ready(context)) {
                                                long optLong = work.optLong("clearSince");
                                                if (optLong == 0) {
                                                    work.put("clearSince", currentTimeMillis);
                                                } else if (currentTimeMillis - optLong >= 500) {
                                                    work.put("closedAfterTimeout", true);
                                                    work.put("phase", "BALANCE_START");
                                                }
                                                Unit unit = Unit.INSTANCE;
                                            } else {
                                                work.remove("clearSince");
                                            }
                                            if (currentTimeMillis - work.optLong("phaseAt", currentTimeMillis) > 15000 && Intrinsics.areEqual(work.getString("phase"), "AFTER_TRANSFER")) {
                                                work.put("phase", "OUTBOX");
                                            }
                                            saveWork(context, work);
                                        }
                                        str13 = "phase";
                                        obj = "OUTBOX";
                                        str14 = "workflowTimedOut";
                                        str11 = str3;
                                        str15 = str7;
                                        str12 = "descartado";
                                        if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                        }
                                        return true;
                                    case 726858478:
                                        if (!string3.equals("TRANSFER_START")) {
                                            str13 = "phase";
                                            obj = "OUTBOX";
                                            str14 = "workflowTimedOut";
                                            str11 = str3;
                                            str15 = str7;
                                            str12 = "descartado";
                                            if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                            }
                                            return true;
                                        }
                                        if (ready(context)) {
                                            clientesMbAgent.launch(context2, work, false);
                                        }
                                        str13 = "phase";
                                        obj = "OUTBOX";
                                        str14 = "workflowTimedOut";
                                        str11 = str3;
                                        str15 = str7;
                                        str12 = "descartado";
                                        if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                        }
                                        return true;
                                    case 1131926857:
                                        if (!string3.equals("TRANSFER_WAIT")) {
                                            str13 = "phase";
                                            obj = "OUTBOX";
                                            str14 = "workflowTimedOut";
                                            str11 = str3;
                                            str15 = str7;
                                            str12 = "descartado";
                                            if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                            }
                                            return true;
                                        }
                                        boolean areEqual = Intrinsics.areEqual(work.getString("phase"), "BALANCE_WAIT");
                                        String string6 = work.getString("nativeJobId");
                                        String str25 = str7;
                                        Intrinsics.checkNotNullExpressionValue(string6, str25);
                                        JSONObject current = clientesMbAgent.current(context2, string6);
                                        if (clientesMbAgent.terminal(current)) {
                                            work.put(areEqual ? "balance" : "transfer", current).put("phase", (areEqual || work.optBoolean("workflowTimedOut")) ? "OUTBOX" : "AFTER_TRANSFER").put("phaseAt", currentTimeMillis);
                                            saveWork(context, work);
                                            str13 = "phase";
                                            obj = "OUTBOX";
                                            str14 = "workflowTimedOut";
                                            str15 = str25;
                                            str11 = str3;
                                        } else {
                                            Intrinsics.checkNotNull(str3);
                                            obj = "OUTBOX";
                                            str14 = "workflowTimedOut";
                                            String str26 = str3;
                                            note$default(this, str26, "Recibo " + work.getLong(str10) + " · SIM " + work.getJSONObject(str4).getInt("cartao_a_usar") + " · " + current.optString("etapa_ussd", current.optString("state")), false, 4, null);
                                            str13 = "phase";
                                            str11 = str26;
                                            str15 = str25;
                                        }
                                        str12 = "descartado";
                                        if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                        }
                                        return true;
                                    default:
                                        str13 = "phase";
                                        obj = "OUTBOX";
                                        str14 = "workflowTimedOut";
                                        str11 = str3;
                                        str15 = str7;
                                        str12 = "descartado";
                                        if (!Intrinsics.areEqual(work.getString(str13), obj)) {
                                        }
                                        return true;
                                }
                            } catch (Exception e9) {
                                e = e9;
                                clientesMbAgent = this;
                            }
                        } catch (Exception e10) {
                            e = e10;
                        }
                    } catch (Exception e11) {
                        e = e11;
                        str11 = str3;
                        clientesMbAgent = this;
                        Intrinsics.checkNotNull(str11);
                        note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                        return true;
                    }
                }
            }
            if (!Intrinsics.areEqual(work.getString(str13), obj)) {
            }
            return true;
        } catch (Exception e12) {
            e = e12;
            clientesMbAgent = this;
            Intrinsics.checkNotNull(str11);
            note$default(clientesMbAgent, str11, "Pedido conservado no telefone; retoma HTTP em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
            return true;
        }
        str13 = "phase";
        obj = "OUTBOX";
        str14 = "workflowTimedOut";
        str11 = str3;
        str15 = str7;
        j = 0;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit executePending$lambda$57(JSONObject jSONObject) {
        if (Intrinsics.areEqual(UssdSession.INSTANCE.snapshot().get("jobId"), jSONObject.optString("nativeJobId"))) {
            UssdSession.INSTANCE.cancel("TIMEOUT_FLUXO_COMPLETO");
        }
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit executePending$lambda$60(JSONObject jSONObject) {
        if (Intrinsics.areEqual(UssdSession.INSTANCE.snapshot().get("jobId"), jSONObject.optString("nativeJobId"))) {
            UssdSession.INSTANCE.cancel("Recibo encerrado ou reativado no servidor");
        }
        return Unit.INSTANCE;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public final boolean tick(Context context) {
        String str;
        Context context2;
        String str2;
        SharedPreferences sharedPreferences;
        String str3;
        ClientesMbAgent clientesMbAgent;
        int length;
        Context context3 = context;
        String str4 = "ussd";
        Intrinsics.checkNotNullParameter(context3, "context");
        SharedPreferences prefs = prefs(context);
        String str5 = ACTIVE;
        String str6 = null;
        String string = prefs.getString(ACTIVE, null);
        if (string != null) {
            return INSTANCE.executePending(context3, new JSONObject(string));
        }
        activeName = "";
        JSONArray raw = raw(context);
        String str7 = null;
        IntRange until = RangesKt.until(0, raw.length());
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
        Iterator<Integer> it = until.iterator();
        while (it.hasNext()) {
            arrayList.add(raw.getJSONObject(((IntIterator) it).nextInt()));
        }
        ArrayList arrayList2 = new ArrayList();
        for (Object obj : arrayList) {
            if (((JSONObject) obj).optBoolean("enabled")) {
                arrayList2.add(obj);
            }
        }
        for (JSONObject jSONObject : CollectionsKt.sortedWith(arrayList2, new Comparator() { // from class: expo.modules.mozussd.ClientesMbAgent$tick$$inlined$sortedBy$1
            /* JADX WARN: Multi-variable type inference failed */
            @Override // java.util.Comparator
            public final int compare(T t, T t2) {
                Map map;
                Map map2;
                map = ClientesMbAgent.lastPoll;
                Long l = (Long) map.get(((JSONObject) t).getString("id"));
                Long valueOf = Long.valueOf(l != null ? l.longValue() : 0L);
                map2 = ClientesMbAgent.lastPoll;
                Long l2 = (Long) map2.get(((JSONObject) t2).getString("id"));
                return ComparisonsKt.compareValues(valueOf, Long.valueOf(l2 != null ? l2.longValue() : 0L));
            }
        })) {
            String string2 = jSONObject.getString("id");
            long currentTimeMillis = System.currentTimeMillis();
            boolean ready = ready(context);
            ClientesMbTransferPolicy clientesMbTransferPolicy = ClientesMbTransferPolicy.INSTANCE;
            Map<String, Long> map = lastPoll;
            Long l = map.get(string2);
            long longValue = l != null ? l.longValue() : 0L;
            Set<String> set = wakePending;
            if (clientesMbTransferPolicy.shouldPoll(currentTimeMillis, longValue, ready, set.contains(string2))) {
                map.put(string2, Long.valueOf(currentTimeMillis));
                String str8 = "clientesmb.pull." + string2;
                String string3 = prefs.getString(str8, str6);
                if (string3 == null) {
                    string3 = UUID.randomUUID().toString();
                    if (!prefs.edit().putString(str8, string3).commit()) {
                        throw new IllegalStateException("Check failed.");
                    }
                    Intrinsics.checkNotNullExpressionValue(string3, "also(...)");
                }
                try {
                    Intrinsics.checkNotNull(jSONObject);
                    str2 = null;
                    String str9 = str4;
                    sharedPreferences = prefs;
                    str3 = str7;
                    String str10 = string3;
                    clientesMbAgent = this;
                    String str11 = str5;
                    try {
                        JSONObject request$default = request$default(clientesMbAgent, context3, jSONObject, str10, null, ready, 8, null);
                        context2 = context3;
                        if (ready) {
                            str = string2;
                            set.remove(str);
                            if (request$default.optBoolean("encontrado")) {
                                try {
                                    if (!Intrinsics.areEqual(request$default.getString("claim_id"), str10)) {
                                        throw new IllegalArgumentException("Reserva de outro pedido".toString());
                                    }
                                    JSONObject jSONObject2 = request$default.getJSONObject("recibo");
                                    JSONObject put = new JSONObject().put("config", jSONObject).put("claimId", str10).put("deviceId", device(context)).put("receiptId", jSONObject2.getLong("recibo_id")).put("jobId", "clientesmb-" + str + "-" + str10).put("receipt", jSONObject2).put("phase", "TRANSFER_START").put("attempt", 0).put("startedAt", currentTimeMillis).put("phaseAt", currentTimeMillis);
                                    str2 = str9;
                                    try {
                                        JSONObject optJSONObject = request$default.optJSONObject(str2);
                                        if (Intrinsics.areEqual(optJSONObject != null ? optJSONObject.optString("kind") : null, "package")) {
                                            JSONObject jSONObject3 = request$default.getJSONObject(str2);
                                            if (jSONObject3.optInt("version") != 1 || 1 > (length = jSONObject3.getJSONArray("operations").length()) || length >= 4) {
                                                throw new IllegalArgumentException("Versão de fluxo de pacote não suportada".toString());
                                            }
                                            put.put("packageProgram", jSONObject3).put("packageIndex", 0).put("packageProofs", new JSONArray()).put("phase", "PACKAGE_BEFORE_START");
                                        }
                                        if (!sharedPreferences.edit().putString(str11, put.toString()).remove(str8).commit()) {
                                            throw new IllegalStateException("Check failed.");
                                        }
                                        Intrinsics.checkNotNull(str);
                                        clientesMbAgent.note(str, "Recibo " + jSONObject2.getLong("recibo_id") + " reservado ao telefone", true);
                                        Intrinsics.checkNotNull(put);
                                        return clientesMbAgent.executePending(context2, put);
                                    } catch (Exception e) {
                                        e = e;
                                        str3 = str11;
                                        Intrinsics.checkNotNull(str);
                                        note$default(clientesMbAgent, str, "Consulta falhou; nova tentativa em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                        context3 = context2;
                                        str4 = str2;
                                        str5 = str3;
                                        prefs = sharedPreferences;
                                        str7 = null;
                                        str6 = null;
                                    }
                                } catch (Exception e2) {
                                    e = e2;
                                }
                            } else {
                                if (!sharedPreferences.edit().remove(str8).commit()) {
                                    throw new IllegalStateException("Check failed.");
                                }
                                Intrinsics.checkNotNull(str);
                                clientesMbAgent.note(str, "Ligado; sem recibos elegíveis", true);
                            }
                        } else {
                            try {
                                if (request$default.optLong("pendente_recibo_id") > 0) {
                                    Intrinsics.checkNotNull(string2);
                                    str = string2;
                                    try {
                                        set.add(str);
                                        AutomationWake.INSTANCE.requestForReceipt(context2, "clientesmb:" + str + ":" + request$default.optLong("pendente_recibo_id"));
                                        clientesMbAgent.note(str, "Recibo na fila; a ligar o ecrã. Se houver PIN/padrão, desbloqueie para executar", true);
                                    } catch (Exception e3) {
                                        e = e3;
                                        str3 = str11;
                                        str2 = str9;
                                        Intrinsics.checkNotNull(str);
                                        note$default(clientesMbAgent, str, "Consulta falhou; nova tentativa em 30 segundos (" + clientesMbAgent.failureDetail(e) + ")", false, 4, null);
                                        context3 = context2;
                                        str4 = str2;
                                        str5 = str3;
                                        prefs = sharedPreferences;
                                        str7 = null;
                                        str6 = null;
                                    }
                                } else {
                                    set.remove(string2);
                                    Intrinsics.checkNotNull(string2);
                                    clientesMbAgent.note(string2, "Ligado; aguarda telefone desbloqueado, permissões e sessão anterior fechada", true);
                                }
                            } catch (Exception e4) {
                                e = e4;
                                str = string2;
                            }
                        }
                        context3 = context2;
                        str7 = str3;
                        prefs = sharedPreferences;
                        str5 = str11;
                        str4 = str9;
                    } catch (Exception e5) {
                        e = e5;
                        context2 = context3;
                        str3 = str11;
                        str2 = str9;
                        str = string2;
                    }
                } catch (Exception e6) {
                    e = e6;
                    str = string2;
                    context2 = context3;
                    str2 = str4;
                    sharedPreferences = prefs;
                    str3 = str5;
                    clientesMbAgent = this;
                }
                str6 = null;
            }
        }
        return str7;
    }

    static /* synthetic */ JSONObject request$default(ClientesMbAgent clientesMbAgent, Context context, JSONObject jSONObject, String str, JSONObject jSONObject2, boolean z, int i, Object obj) {
        if ((i & 8) != 0) {
            jSONObject2 = null;
        }
        JSONObject jSONObject3 = jSONObject2;
        if ((i & 16) != 0) {
            z = true;
        }
        return clientesMbAgent.request(context, jSONObject, str, jSONObject3, z);
    }

    private final JSONObject request(Context context, JSONObject config, String claimId, JSONObject payload, boolean ready) {
        BufferedReader bufferedReader;
        String str = "1";
        URLConnection openConnection = new URL(config.getString(payload == null ? "pullUrl" : "resultUrl")).openConnection();
        Intrinsics.checkNotNull(openConnection, "null cannot be cast to non-null type java.net.HttpURLConnection");
        HttpURLConnection httpURLConnection = (HttpURLConnection) openConnection;
        try {
            httpURLConnection.setConnectTimeout(ModuleDescriptor.MODULE_VERSION);
            httpURLConnection.setReadTimeout(15000);
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setUseCaches(false);
            httpURLConnection.setRequestMethod(payload == null ? "GET" : "POST");
            SmsSecrets smsSecrets = SmsSecrets.INSTANCE;
            String string = config.getString("encryptedKey");
            Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
            httpURLConnection.setRequestProperty("Authorization", "Bearer " + smsSecrets.open(string));
            httpURLConnection.setRequestProperty("X-MozUSSD-Claim", claimId);
            httpURLConnection.setRequestProperty("X-MozUSSD-Device", device(context));
            httpURLConnection.setRequestProperty("X-MozUSSD-Package-Flows", "1");
            if (!ready) {
                str = "0";
            }
            httpURLConnection.setRequestProperty("X-MozUSSD-Ready", str);
            httpURLConnection.setRequestProperty("Accept", "application/json");
            String str2 = null;
            if (payload != null) {
                httpURLConnection.setDoOutput(true);
                httpURLConnection.setRequestProperty("Content-Type", "application/json");
                bufferedReader = httpURLConnection.getOutputStream();
                try {
                    String jSONObject = payload.toString();
                    Intrinsics.checkNotNullExpressionValue(jSONObject, "toString(...)");
                    byte[] bytes = jSONObject.getBytes(Charsets.UTF_8);
                    Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
                    bufferedReader.write(bytes);
                    Unit unit = Unit.INSTANCE;
                    CloseableKt.closeFinally(bufferedReader, null);
                } finally {
                }
            }
            int responseCode = httpURLConnection.getResponseCode();
            InputStream errorStream = (200 > responseCode || responseCode >= 300) ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream();
            if (errorStream != null) {
                Reader inputStreamReader = new InputStreamReader(errorStream, Charsets.UTF_8);
                bufferedReader = inputStreamReader instanceof BufferedReader ? (BufferedReader) inputStreamReader : new BufferedReader(inputStreamReader, ConstantsKt.DEFAULT_BUFFER_SIZE);
                try {
                    String readText = TextStreamsKt.readText(bufferedReader);
                    CloseableKt.closeFinally(bufferedReader, null);
                    str2 = readText;
                } finally {
                    try {
                        throw th;
                    } finally {
                    }
                }
            }
            if (str2 == null) {
                str2 = "";
            }
            if (str2.length() > 1000000) {
                throw new IllegalArgumentException("Resposta demasiado grande".toString());
            }
            JSONObject jSONObject2 = !StringsKt.isBlank(str2) ? new JSONObject(str2) : new JSONObject();
            if ((200 > responseCode || responseCode >= 300) && (!SetsKt.setOf((Object[]) new Integer[]{404, 409}).contains(Integer.valueOf(responseCode)) || !jSONObject2.optBoolean("descartado"))) {
                throw new ApiFailure(responseCode);
            }
            if (!jSONObject2.optBoolean("success") && !jSONObject2.optBoolean("descartado")) {
                throw new IllegalArgumentException("Resposta incompatível com ClientesMB".toString());
            }
            return jSONObject2;
        } finally {
            httpURLConnection.disconnect();
        }
    }
}
