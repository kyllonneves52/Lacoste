package expo.modules.mozussd;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.ComponentName;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.StringsKt;

/* compiled from: UssdAccessibilityService.kt */
@Metadata(d1 = {"\u0000i\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010#\n\u0002\u0010\b\n\u0002\b\u0002\n\u0002\u0010\u000b\n\u0000\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\t\n\u0002\b\u0004\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\"\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\t*\u0001\r\u0018\u0000 12\u00020\u0001:\u000212B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\b\u0010\u000f\u001a\u00020\u0010H\u0014J\b\u0010\u0011\u001a\u00020\u0010H\u0016J\b\u0010\u0012\u001a\u00020\u0010H\u0016J\u0010\u0010\u0013\u001a\u00020\u00102\u0006\u0010\u0014\u001a\u00020\u0015H\u0016J\u0010\u0010\u0016\u001a\u00020\u00102\b\b\u0002\u0010\u0017\u001a\u00020\u0018J\u0006\u0010\u0019\u001a\u00020\u000bJ\u0006\u0010\u001a\u001a\u00020\u000bJ\b\u0010\u001b\u001a\u00020\u0010H\u0002J\u0018\u0010\u001c\u001a\b\u0012\u0004\u0012\u00020\u001e0\u001d2\b\b\u0002\u0010\u001f\u001a\u00020\u000bH\u0002J0\u0010 \u001a\u0004\u0018\u00010\u001e2\u0006\u0010!\u001a\u00020\"2\f\u0010#\u001a\b\u0012\u0004\u0012\u00020%0$2\u0006\u0010&\u001a\u00020\u000b2\u0006\u0010'\u001a\u00020\u000bH\u0002J\u0012\u0010(\u001a\u0004\u0018\u00010\u001e2\u0006\u0010)\u001a\u00020*H\u0002J\u0018\u0010+\u001a\u0004\u0018\u00010%2\u0006\u0010)\u001a\u00020*2\u0006\u0010,\u001a\u00020%J\u0016\u0010-\u001a\u00020%2\u0006\u0010)\u001a\u00020*2\u0006\u0010,\u001a\u00020%J\u0016\u0010.\u001a\u00020\u000b2\u0006\u0010)\u001a\u00020*2\u0006\u0010/\u001a\u00020\u000bJ\u000e\u00100\u001a\u00020%2\u0006\u0010)\u001a\u00020*R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\b0\u0007X\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\t\u001a\b\u0012\u0004\u0012\u00020\b0\u0007X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\n\u001a\u00020\u000bX\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\f\u001a\u00020\rX\u0082\u0004¢\u0006\u0004\n\u0002\u0010\u000e¨\u00063"}, d2 = {"Lexpo/modules/mozussd/UssdAccessibilityService;", "Landroid/accessibilityservice/AccessibilityService;", "<init>", "()V", "handler", "Landroid/os/Handler;", "dialogWindows", "", "", "ussdWindows", "scanQueued", "", "scan", "expo/modules/mozussd/UssdAccessibilityService$scan$1", "Lexpo/modules/mozussd/UssdAccessibilityService$scan$1;", "onServiceConnected", "", "onDestroy", "onInterrupt", "onAccessibilityEvent", "event", "Landroid/view/accessibility/AccessibilityEvent;", "requestScan", "delay", "", "hasOpenPhonePopup", "canConfirmNoPhonePopup", "inspect", "captures", "", "Lexpo/modules/mozussd/UssdAccessibilityService$Capture;", "includeCovered", "capture", "root", "Landroid/view/accessibility/AccessibilityNodeInfo;", "trusted", "", "", "dialogWindow", "ussdWindow", "current", "expected", "Lexpo/modules/mozussd/UssdPopup;", "fill", "value", "verifyAndSend", "dismiss", "cancel", "closeCompletedModal", "Companion", "Capture", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdAccessibilityService extends AccessibilityService {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    private static volatile UssdAccessibilityService instance;
    private boolean scanQueued;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<Integer> dialogWindows = new LinkedHashSet();
    private final Set<Integer> ussdWindows = new LinkedHashSet();
    private final UssdAccessibilityService$scan$1 scan = new Runnable() { // from class: expo.modules.mozussd.UssdAccessibilityService$scan$1
        @Override // java.lang.Runnable
        public void run() {
            UssdAccessibilityService.this.scanQueued = false;
            if (UssdSession.INSTANCE.shouldInspect()) {
                UssdAccessibilityService.this.inspect();
                UssdAccessibilityService.this.requestScan(250L);
            }
        }
    };

    /* compiled from: UssdAccessibilityService.kt */
    @Metadata(d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\"\n\u0002\u0010\u000e\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\rJ\u0014\u0010\u000e\u001a\b\u0012\u0004\u0012\u00020\u00100\u000f2\u0006\u0010\f\u001a\u00020\rR\u001c\u0010\u0004\u001a\u0004\u0018\u00010\u0005X\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b\u0006\u0010\u0007\"\u0004\b\b\u0010\t¨\u0006\u0011"}, d2 = {"Lexpo/modules/mozussd/UssdAccessibilityService$Companion;", "", "<init>", "()V", "instance", "Lexpo/modules/mozussd/UssdAccessibilityService;", "getInstance", "()Lexpo/modules/mozussd/UssdAccessibilityService;", "setInstance", "(Lexpo/modules/mozussd/UssdAccessibilityService;)V", "isEnabled", "", "context", "Landroid/content/Context;", "phonePackages", "", "", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final UssdAccessibilityService getInstance() {
            return UssdAccessibilityService.instance;
        }

        public final void setInstance(UssdAccessibilityService ussdAccessibilityService) {
            UssdAccessibilityService.instance = ussdAccessibilityService;
        }

        public final boolean isEnabled(Context context) {
            List split$default;
            Intrinsics.checkNotNullParameter(context, "context");
            ComponentName componentName = new ComponentName(context, (Class<?>) UssdAccessibilityService.class);
            String string = Settings.Secure.getString(context.getContentResolver(), "enabled_accessibility_services");
            if (string != null && (split$default = StringsKt.split$default(string, new char[]{':'}, false, 0, 6, (Object) null)) != null) {
                List list = split$default;
                if (!(list instanceof Collection) || !list.isEmpty()) {
                    Iterator it = list.iterator();
                    while (it.hasNext()) {
                        if (Intrinsics.areEqual(ComponentName.unflattenFromString((String) it.next()), componentName)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        public final Set<String> phonePackages(Context context) {
            Intrinsics.checkNotNullParameter(context, "context");
            Object systemService = context.getSystemService("telecom");
            Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telecom.TelecomManager");
            TelecomManager telecomManager = (TelecomManager) systemService;
            Set<String> mutableSetOf = SetsKt.mutableSetOf("com.android.phone", "com.android.server.telecom", "com.android.dialer", "com.google.android.dialer", "com.android.incallui", "com.samsung.android.dialer", "com.samsung.android.incallui", "com.transsion.dialer", "com.transsion.incallui", "com.android.contacts", "com.huawei.contacts");
            try {
                String defaultDialerPackage = telecomManager.getDefaultDialerPackage();
                if (defaultDialerPackage != null) {
                    mutableSetOf.add(defaultDialerPackage);
                }
            } catch (Exception unused) {
            }
            try {
                List<PhoneAccountHandle> callCapablePhoneAccounts = telecomManager.getCallCapablePhoneAccounts();
                if (callCapablePhoneAccounts == null) {
                    callCapablePhoneAccounts = CollectionsKt.emptyList();
                }
                Iterator<T> it = callCapablePhoneAccounts.iterator();
                while (it.hasNext()) {
                    String packageName = ((PhoneAccountHandle) it.next()).getComponentName().getPackageName();
                    Intrinsics.checkNotNullExpressionValue(packageName, "getPackageName(...)");
                    mutableSetOf.add(packageName);
                }
            } catch (Exception unused2) {
            }
            mutableSetOf.remove(context.getPackageName());
            return mutableSetOf;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* compiled from: UssdAccessibilityService.kt */
    @Metadata(d1 = {"\u00000\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0002\u0018\u0002\n\u0002\b\n\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\b\u0082\b\u0018\u00002\u00020\u0001B#\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0012\u0010\u0004\u001a\u000e\u0012\u0004\u0012\u00020\u0006\u0012\u0004\u0012\u00020\u00070\u0005¢\u0006\u0004\b\b\u0010\tJ\t\u0010\u000e\u001a\u00020\u0003HÆ\u0003J\u0015\u0010\u000f\u001a\u000e\u0012\u0004\u0012\u00020\u0006\u0012\u0004\u0012\u00020\u00070\u0005HÆ\u0003J)\u0010\u0010\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\u0014\b\u0002\u0010\u0004\u001a\u000e\u0012\u0004\u0012\u00020\u0006\u0012\u0004\u0012\u00020\u00070\u0005HÆ\u0001J\u0013\u0010\u0011\u001a\u00020\u00122\b\u0010\u0013\u001a\u0004\u0018\u00010\u0001HÖ\u0003J\t\u0010\u0014\u001a\u00020\u0015HÖ\u0001J\t\u0010\u0016\u001a\u00020\u0006HÖ\u0001R\u0011\u0010\u0002\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u001d\u0010\u0004\u001a\u000e\u0012\u0004\u0012\u00020\u0006\u0012\u0004\u0012\u00020\u00070\u0005¢\u0006\b\n\u0000\u001a\u0004\b\f\u0010\r¨\u0006\u0017"}, d2 = {"Lexpo/modules/mozussd/UssdAccessibilityService$Capture;", "", "popup", "Lexpo/modules/mozussd/UssdPopup;", "nodes", "", "", "Landroid/view/accessibility/AccessibilityNodeInfo;", "<init>", "(Lexpo/modules/mozussd/UssdPopup;Ljava/util/Map;)V", "getPopup", "()Lexpo/modules/mozussd/UssdPopup;", "getNodes", "()Ljava/util/Map;", "component1", "component2", "copy", "equals", "", "other", "hashCode", "", "toString", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final /* data */ class Capture {
        private final Map<String, AccessibilityNodeInfo> nodes;
        private final UssdPopup popup;

        /* JADX WARN: Multi-variable type inference failed */
        public static /* synthetic */ Capture copy$default(Capture capture, UssdPopup ussdPopup, Map map, int i, Object obj) {
            if ((i & 1) != 0) {
                ussdPopup = capture.popup;
            }
            if ((i & 2) != 0) {
                map = capture.nodes;
            }
            return capture.copy(ussdPopup, map);
        }

        /* renamed from: component1, reason: from getter */
        public final UssdPopup getPopup() {
            return this.popup;
        }

        public final Map<String, AccessibilityNodeInfo> component2() {
            return this.nodes;
        }

        public final Capture copy(UssdPopup popup, Map<String, ? extends AccessibilityNodeInfo> nodes) {
            Intrinsics.checkNotNullParameter(popup, "popup");
            Intrinsics.checkNotNullParameter(nodes, "nodes");
            return new Capture(popup, nodes);
        }

        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Capture)) {
                return false;
            }
            Capture capture = (Capture) other;
            return Intrinsics.areEqual(this.popup, capture.popup) && Intrinsics.areEqual(this.nodes, capture.nodes);
        }

        public int hashCode() {
            return (this.popup.hashCode() * 31) + this.nodes.hashCode();
        }

        public String toString() {
            return "Capture(popup=" + this.popup + ", nodes=" + this.nodes + ")";
        }

        /* JADX WARN: Multi-variable type inference failed */
        public Capture(UssdPopup popup, Map<String, ? extends AccessibilityNodeInfo> nodes) {
            Intrinsics.checkNotNullParameter(popup, "popup");
            Intrinsics.checkNotNullParameter(nodes, "nodes");
            this.popup = popup;
            this.nodes = nodes;
        }

        public final Map<String, AccessibilityNodeInfo> getNodes() {
            return this.nodes;
        }

        public final UssdPopup getPopup() {
            return this.popup;
        }
    }

    @Override // android.accessibilityservice.AccessibilityService
    protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo serviceInfo = getServiceInfo();
        serviceInfo.flags |= 80;
        serviceInfo.packageNames = (String[]) INSTANCE.phonePackages(this).toArray(new String[0]);
        serviceInfo.eventTypes = 4196384;
        setServiceInfo(serviceInfo);
        instance = this;
        UssdSession ussdSession = UssdSession.INSTANCE;
        Context applicationContext = getApplicationContext();
        Intrinsics.checkNotNullExpressionValue(applicationContext, "getApplicationContext(...)");
        ussdSession.restoreInterrupted(applicationContext);
        UssdRemoteAgent ussdRemoteAgent = UssdRemoteAgent.INSTANCE;
        Context applicationContext2 = getApplicationContext();
        Intrinsics.checkNotNullExpressionValue(applicationContext2, "getApplicationContext(...)");
        UssdRemoteAgent.attach$default(ussdRemoteAgent, applicationContext2, null, 2, null);
        requestScan$default(this, 0L, 1, null);
    }

    @Override // android.app.Service
    public void onDestroy() {
        this.handler.removeCallbacksAndMessages(null);
        if (instance == this) {
            instance = null;
        }
        UssdRemoteAgent.detach$default(UssdRemoteAgent.INSTANCE, null, 1, null);
        UssdSession.INSTANCE.interrupted("O serviço de Acessibilidade foi desligado durante o fluxo");
        super.onDestroy();
    }

    @Override // android.accessibilityservice.AccessibilityService
    public void onInterrupt() {
        UssdSession.INSTANCE.diagnostic("Acessibilidade interrompida; a aguardar o modal USSD");
    }

    /* JADX WARN: Code restructure failed: missing block: B:20:0x006a, code lost:
    
        if (kotlin.collections.CollectionsKt.contains(r2, r5 != null ? r5.toString() : null) != false) goto L26;
     */
    @Override // android.accessibilityservice.AccessibilityService
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public void onAccessibilityEvent(AccessibilityEvent event) {
        Intrinsics.checkNotNullParameter(event, "event");
        CharSequence packageName = event.getPackageName();
        if (!Intrinsics.areEqual(packageName != null ? packageName.toString() : null, getPackageName()) && UssdSession.INSTANCE.shouldInspect()) {
            Set<String> phonePackages = INSTANCE.phonePackages(this);
            if (event.getEventType() == 4194304 && (event.getWindowChanges() & 2) != 0 && this.ussdWindows.contains(Integer.valueOf(event.getWindowId()))) {
                if (event.getPackageName() != null) {
                    Set<String> set = phonePackages;
                    CharSequence packageName2 = event.getPackageName();
                }
                UssdSession.INSTANCE.onWindowRemoved(event.getWindowId());
                this.dialogWindows.remove(Integer.valueOf(event.getWindowId()));
                this.ussdWindows.remove(Integer.valueOf(event.getWindowId()));
            }
            Set<String> set2 = phonePackages;
            CharSequence packageName3 = event.getPackageName();
            if (CollectionsKt.contains(set2, packageName3 != null ? packageName3.toString() : null) && event.getEventType() != 16) {
                CharSequence className = event.getClassName();
                String obj = className != null ? className.toString() : null;
                if (obj == null) {
                    obj = "";
                }
                CharSequence packageName4 = event.getPackageName();
                if (CollectionsKt.contains(set2, packageName4 != null ? packageName4.toString() : null)) {
                    String str = obj;
                    if (StringsKt.contains(str, "Dialog", true) || StringsKt.contains(str, "Ussd", true) || StringsKt.contains(str, "Mmi", true)) {
                        this.dialogWindows.add(Integer.valueOf(event.getWindowId()));
                    }
                }
                CharSequence packageName5 = event.getPackageName();
                if (CollectionsKt.contains(set2, packageName5 != null ? packageName5.toString() : null)) {
                    String str2 = obj;
                    if (StringsKt.contains(str2, "Ussd", true) || StringsKt.contains(str2, "Mmi", true)) {
                        this.ussdWindows.add(Integer.valueOf(event.getWindowId()));
                    }
                }
                UssdSession ussdSession = UssdSession.INSTANCE;
                CharSequence packageName6 = event.getPackageName();
                String obj2 = packageName6 != null ? packageName6.toString() : null;
                if (ussdSession.canReadReceiptResponse(obj2 != null ? obj2 : "") && event.getEventType() == 32 && StringsKt.endsWith$default(obj, "Activity", false, 2, (Object) null)) {
                    String str3 = obj;
                    if (!StringsKt.contains(str3, "Ussd", true) && !StringsKt.contains(str3, "Mmi", true)) {
                        this.dialogWindows.remove(Integer.valueOf(event.getWindowId()));
                        this.ussdWindows.remove(Integer.valueOf(event.getWindowId()));
                    }
                }
                if (event.getEventType() == 4194304 && (event.getWindowChanges() & 2) != 0) {
                    this.dialogWindows.remove(Integer.valueOf(event.getWindowId()));
                    this.ussdWindows.remove(Integer.valueOf(event.getWindowId()));
                }
                requestScan$default(this, 0L, 1, null);
            }
        }
    }

    public static /* synthetic */ void requestScan$default(UssdAccessibilityService ussdAccessibilityService, long j, int i, Object obj) {
        if ((i & 1) != 0) {
            j = 0;
        }
        ussdAccessibilityService.requestScan(j);
    }

    public final void requestScan(long delay) {
        if (this.scanQueued || !UssdSession.INSTANCE.shouldInspect()) {
            return;
        }
        this.scanQueued = true;
        this.handler.postDelayed(this.scan, delay);
    }

    public final boolean hasOpenPhonePopup() {
        return true ^ captures(true).isEmpty();
    }

    public final boolean canConfirmNoPhonePopup() {
        List<AccessibilityWindowInfo> windows = getWindows();
        if (windows == null) {
            windows = CollectionsKt.emptyList();
        }
        if (!windows.isEmpty() && getRootInActiveWindow() != null && captures(true).isEmpty()) {
            List<AccessibilityWindowInfo> list = windows;
            if (!(list instanceof Collection) || !list.isEmpty()) {
                for (AccessibilityWindowInfo accessibilityWindowInfo : list) {
                    if (!this.ussdWindows.contains(Integer.valueOf(accessibilityWindowInfo.getId())) && !this.dialogWindows.contains(Integer.valueOf(accessibilityWindowInfo.getId()))) {
                    }
                }
            }
            return true;
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void inspect() {
        List<AccessibilityWindowInfo> windows;
        boolean z = false;
        try {
            List captures$default = captures$default(this, false, 1, null);
            if (captures$default.isEmpty()) {
                List<AccessibilityWindowInfo> windows2 = getWindows();
                if (windows2 == null) {
                    windows2 = CollectionsKt.emptyList();
                }
                if (!windows2.isEmpty()) {
                    List<AccessibilityWindowInfo> list = windows2;
                    ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(list, 10));
                    Iterator<T> it = list.iterator();
                    while (it.hasNext()) {
                        arrayList.add(Integer.valueOf(((AccessibilityWindowInfo) it.next()).getId()));
                    }
                    Set set = CollectionsKt.toSet(arrayList);
                    Set<Integer> set2 = this.ussdWindows;
                    ArrayList arrayList2 = new ArrayList();
                    for (Object obj : set2) {
                        if (!set.contains(Integer.valueOf(((Number) obj).intValue()))) {
                            arrayList2.add(obj);
                        }
                    }
                    Iterator it2 = arrayList2.iterator();
                    while (it2.hasNext()) {
                        int intValue = ((Number) it2.next()).intValue();
                        UssdSession.INSTANCE.onWindowRemoved(intValue);
                        this.ussdWindows.remove(Integer.valueOf(intValue));
                        this.dialogWindows.remove(Integer.valueOf(intValue));
                    }
                }
                List<AccessibilityWindowInfo> list2 = windows2;
                if (!(list2 instanceof Collection) || !list2.isEmpty()) {
                    for (AccessibilityWindowInfo accessibilityWindowInfo : list2) {
                        if (this.ussdWindows.contains(Integer.valueOf(accessibilityWindowInfo.getId())) || this.dialogWindows.contains(Integer.valueOf(accessibilityWindowInfo.getId()))) {
                            z = true;
                            break;
                        }
                    }
                }
                if (captures(true).isEmpty() && !z && (((windows = getWindows()) != null && !windows.isEmpty()) || getRootInActiveWindow() != null)) {
                    UssdSession.INSTANCE.onNoPopup();
                    return;
                }
                UssdSession.INSTANCE.onPopupBlocked("Modal coberto ou leitura indisponível; não confirma fecho nem envia JSON final");
                return;
            }
            if (captures$default.size() != 1) {
                UssdSession.INSTANCE.onPopupBlocked("Mais de um modal de telefonia visível; nenhum campo será escolhido por adivinhação");
            } else {
                UssdSession.INSTANCE.onPopup(((Capture) CollectionsKt.single(captures$default)).getPopup());
            }
        } catch (Exception e) {
            UssdSession.INSTANCE.onPopupBlocked("Leitura do modal indisponível: " + e.getClass().getSimpleName());
        }
    }

    static /* synthetic */ List captures$default(UssdAccessibilityService ussdAccessibilityService, boolean z, int i, Object obj) {
        if ((i & 1) != 0) {
            z = false;
        }
        return ussdAccessibilityService.captures(z);
    }

    private final List<Capture> captures(boolean includeCovered) {
        boolean z;
        AccessibilityNodeInfo accessibilityNodeInfo;
        Capture capture;
        CharSequence packageName;
        Set<String> phonePackages = INSTANCE.phonePackages(this);
        ArrayList arrayList = new ArrayList();
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        List<AccessibilityWindowInfo> windows = getWindows();
        if (windows == null) {
            windows = CollectionsKt.emptyList();
        }
        ArrayList arrayList2 = new ArrayList();
        Iterator<T> it = windows.iterator();
        while (true) {
            z = true;
            if (!it.hasNext()) {
                break;
            }
            Object next = it.next();
            AccessibilityWindowInfo accessibilityWindowInfo = (AccessibilityWindowInfo) next;
            if (accessibilityWindowInfo.getType() == 1 || (accessibilityWindowInfo.getType() == 3 && (accessibilityWindowInfo.isActive() || accessibilityWindowInfo.isFocused() || this.dialogWindows.contains(Integer.valueOf(accessibilityWindowInfo.getId()))))) {
                arrayList2.add(next);
            }
        }
        List<AccessibilityWindowInfo> sortedWith = CollectionsKt.sortedWith(arrayList2, new Comparator() { // from class: expo.modules.mozussd.UssdAccessibilityService$captures$$inlined$sortedByDescending$1
            /* JADX WARN: Multi-variable type inference failed */
            @Override // java.util.Comparator
            public final int compare(T t, T t2) {
                return ComparisonsKt.compareValues(Integer.valueOf(((AccessibilityWindowInfo) t2).getLayer()), Integer.valueOf(((AccessibilityWindowInfo) t).getLayer()));
            }
        });
        Iterator it2 = sortedWith.iterator();
        while (true) {
            if (!it2.hasNext()) {
                accessibilityNodeInfo = null;
                break;
            }
            accessibilityNodeInfo = ((AccessibilityWindowInfo) it2.next()).getRoot();
            if (accessibilityNodeInfo != null) {
                break;
            }
        }
        UssdSession ussdSession = UssdSession.INSTANCE;
        String obj = (accessibilityNodeInfo == null || (packageName = accessibilityNodeInfo.getPackageName()) == null) ? null : packageName.toString();
        if (obj == null) {
            obj = "";
        }
        boolean canReadReceiptResponse = ussdSession.canReadReceiptResponse(obj);
        if (!includeCovered && accessibilityNodeInfo != null) {
            Set<String> set = phonePackages;
            CharSequence packageName2 = accessibilityNodeInfo.getPackageName();
            if (!CollectionsKt.contains(set, packageName2 != null ? packageName2.toString() : null)) {
                return CollectionsKt.emptyList();
            }
        }
        Integer num = null;
        for (AccessibilityWindowInfo accessibilityWindowInfo2 : sortedWith) {
            if (!includeCovered && canReadReceiptResponse && num != null && accessibilityWindowInfo2.getLayer() < num.intValue()) {
                break;
            }
            AccessibilityNodeInfo root = accessibilityWindowInfo2.getRoot();
            if (root != null) {
                Set<String> set2 = phonePackages;
                CharSequence packageName3 = root.getPackageName();
                if (CollectionsKt.contains(set2, packageName3 != null ? packageName3.toString() : null)) {
                    linkedHashSet.add(Integer.valueOf(accessibilityWindowInfo2.getId()));
                    CharSequence title = accessibilityWindowInfo2.getTitle();
                    String obj2 = title != null ? title.toString() : null;
                    if (obj2 == null) {
                        obj2 = "";
                    }
                    String normalized = UssdFlowPolicyKt.normalized(obj2);
                    boolean z2 = (StringsKt.contains$default(normalized, "ussd", false, 2, (Object) null) || StringsKt.contains$default(normalized, "mmi", false, 2, (Object) null)) ? z : false;
                    Capture capture2 = capture(root, phonePackages, (this.dialogWindows.contains(Integer.valueOf(accessibilityWindowInfo2.getId())) || z2) ? z : false, this.ussdWindows.contains(Integer.valueOf(accessibilityWindowInfo2.getId())) || z2);
                    if (capture2 != null) {
                        arrayList.add(capture2);
                        num = Integer.valueOf(accessibilityWindowInfo2.getLayer());
                        this.ussdWindows.add(Integer.valueOf(accessibilityWindowInfo2.getId()));
                    }
                }
            }
            z = true;
        }
        AccessibilityNodeInfo rootInActiveWindow = getRootInActiveWindow();
        if ((includeCovered || !canReadReceiptResponse || arrayList.isEmpty()) && rootInActiveWindow != null && !linkedHashSet.contains(Integer.valueOf(rootInActiveWindow.getWindowId()))) {
            Set<String> set3 = phonePackages;
            CharSequence packageName4 = rootInActiveWindow.getPackageName();
            if (CollectionsKt.contains(set3, packageName4 != null ? packageName4.toString() : null) && (capture = capture(rootInActiveWindow, phonePackages, this.dialogWindows.contains(Integer.valueOf(rootInActiveWindow.getWindowId())), this.ussdWindows.contains(Integer.valueOf(rootInActiveWindow.getWindowId())))) != null) {
                arrayList.add(capture);
                this.ussdWindows.add(Integer.valueOf(rootInActiveWindow.getWindowId()));
            }
        }
        return arrayList;
    }

    private final Capture capture(AccessibilityNodeInfo root, Set<String> trusted, boolean dialogWindow, boolean ussdWindow) {
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        CharSequence packageName = root.getPackageName();
        String obj = packageName != null ? packageName.toString() : null;
        if (obj == null) {
            obj = "";
        }
        String str = obj;
        UssdPopup recognize = UssdModalRecognizer.INSTANCE.recognize(capture$read(this, linkedHashMap, root, "0", 0), str, root.getWindowId(), trusted, dialogWindow, ussdWindow, UssdSession.INSTANCE.canReadReceiptResponse(str));
        if (recognize == null) {
            return null;
        }
        return new Capture(recognize, linkedHashMap);
    }

    private static final ScreenNode capture$read(UssdAccessibilityService ussdAccessibilityService, LinkedHashMap<String, AccessibilityNodeInfo> linkedHashMap, AccessibilityNodeInfo accessibilityNodeInfo, String str, int i) {
        ArrayList emptyList;
        CharSequence packageName = accessibilityNodeInfo.getPackageName();
        if (Intrinsics.areEqual(packageName != null ? packageName.toString() : null, ussdAccessibilityService.getPackageName())) {
            String packageName2 = ussdAccessibilityService.getPackageName();
            Intrinsics.checkNotNullExpressionValue(packageName2, "getPackageName(...)");
            return new ScreenNode(str, null, null, null, null, false, false, false, false, null, packageName2, 766, null);
        }
        linkedHashMap.put(str, accessibilityNodeInfo);
        if (i >= 30 || linkedHashMap.size() > 700) {
            emptyList = CollectionsKt.emptyList();
        } else {
            IntRange until = RangesKt.until(0, accessibilityNodeInfo.getChildCount());
            ArrayList arrayList = new ArrayList();
            Iterator<Integer> it = until.iterator();
            while (it.hasNext()) {
                int nextInt = ((IntIterator) it).nextInt();
                AccessibilityNodeInfo child = accessibilityNodeInfo.getChild(nextInt);
                ScreenNode capture$read = child != null ? capture$read(ussdAccessibilityService, linkedHashMap, child, str + "/" + nextInt, i + 1) : null;
                if (capture$read != null) {
                    arrayList.add(capture$read);
                }
            }
            emptyList = arrayList;
        }
        List list = emptyList;
        CharSequence text = accessibilityNodeInfo.getText();
        String obj = text != null ? text.toString() : null;
        if (obj == null) {
            obj = "";
        }
        CharSequence contentDescription = accessibilityNodeInfo.getContentDescription();
        String obj2 = contentDescription != null ? contentDescription.toString() : null;
        if (obj2 == null) {
            obj2 = "";
        }
        String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
        if (viewIdResourceName == null) {
            viewIdResourceName = "";
        }
        CharSequence className = accessibilityNodeInfo.getClassName();
        String obj3 = className != null ? className.toString() : null;
        if (obj3 == null) {
            obj3 = "";
        }
        boolean isEditable = accessibilityNodeInfo.isEditable();
        boolean isClickable = accessibilityNodeInfo.isClickable();
        boolean isEnabled = accessibilityNodeInfo.isEnabled();
        boolean isVisibleToUser = accessibilityNodeInfo.isVisibleToUser();
        CharSequence packageName3 = accessibilityNodeInfo.getPackageName();
        String obj4 = packageName3 != null ? packageName3.toString() : null;
        return new ScreenNode(str, obj, obj2, viewIdResourceName, obj3, isEditable, isClickable, isEnabled, isVisibleToUser, list, obj4 == null ? "" : obj4);
    }

    private final Capture current(UssdPopup expected) {
        Capture capture = (Capture) CollectionsKt.singleOrNull(captures$default(this, false, 1, null));
        if (capture != null && !Intrinsics.areEqual(capture.getPopup().getPackageName(), getPackageName()) && Intrinsics.areEqual(capture.getPopup().getIdentity(), expected.getIdentity()) && Intrinsics.areEqual(capture.getPopup().getFingerprint(), expected.getFingerprint()) && Intrinsics.areEqual(capture.getPopup().getInputPath(), expected.getInputPath()) && Intrinsics.areEqual(capture.getPopup().getSendPath(), expected.getSendPath()) && Intrinsics.areEqual(capture.getPopup().getInputId(), expected.getInputId()) && Intrinsics.areEqual(capture.getPopup().getSendId(), expected.getSendId()) && Intrinsics.areEqual(capture.getPopup().getDismissPath(), expected.getDismissPath()) && Intrinsics.areEqual(capture.getPopup().getDismissLabel(), expected.getDismissLabel()) && Intrinsics.areEqual(capture.getPopup().getCancelPath(), expected.getCancelPath()) && Intrinsics.areEqual(capture.getPopup().getCancelLabel(), expected.getCancelLabel()) && Intrinsics.areEqual(capture.getPopup().getCancelId(), expected.getCancelId()) && capture.getPopup().getHasInput() == expected.getHasInput()) {
            return capture;
        }
        return null;
    }

    public final String fill(UssdPopup expected, String value) {
        Intrinsics.checkNotNullParameter(expected, "expected");
        Intrinsics.checkNotNullParameter(value, "value");
        Capture current = current(expected);
        if (current == null) {
            return "O modal mudou antes da escrita; a aguardar uma leitura nova";
        }
        if (!current.getPopup().getReady()) {
            return "O campo/botão do modal ainda não está pronto";
        }
        AccessibilityNodeInfo accessibilityNodeInfo = current.getNodes().get(current.getPopup().getInputPath());
        if (accessibilityNodeInfo == null) {
            return "Campo não encontrado dentro do modal";
        }
        if (!accessibilityNodeInfo.refresh() || accessibilityNodeInfo.getWindowId() != expected.getWindowId()) {
            return "O campo do modal mudou durante a releitura; aguarda uma captura consistente";
        }
        CharSequence packageName = accessibilityNodeInfo.getPackageName();
        if (!Intrinsics.areEqual(packageName != null ? packageName.toString() : null, expected.getPackageName())) {
            return "O campo do modal mudou durante a releitura; aguarda uma captura consistente";
        }
        CharSequence packageName2 = accessibilityNodeInfo.getPackageName();
        if (!Intrinsics.areEqual(packageName2 != null ? packageName2.toString() : null, getPackageName())) {
            UssdModalRecognizer ussdModalRecognizer = UssdModalRecognizer.INSTANCE;
            String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
            if (viewIdResourceName == null) {
                viewIdResourceName = "";
            }
            if (ussdModalRecognizer.forbiddenInput(viewIdResourceName) || !accessibilityNodeInfo.isVisibleToUser() || !accessibilityNodeInfo.isEnabled()) {
                return "O campo do modal mudou durante a releitura; aguarda uma captura consistente";
            }
            CharSequence text = accessibilityNodeInfo.getText();
            String obj = text != null ? text.toString() : null;
            if (!Intrinsics.areEqual(obj != null ? obj : "", current.getPopup().getInputValue())) {
                return "O campo do modal mudou durante a releitura; aguarda uma captura consistente";
            }
            Bundle bundle = new Bundle();
            bundle.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", value);
            if (accessibilityNodeInfo.performAction(2097152, bundle)) {
                return null;
            }
            return "O Android recusou a escrita no campo do modal";
        }
        return "O campo do modal mudou durante a releitura; aguarda uma captura consistente";
    }

    public final String verifyAndSend(UssdPopup expected, String value) {
        AccessibilityNodeInfo accessibilityNodeInfo;
        Intrinsics.checkNotNullParameter(expected, "expected");
        Intrinsics.checkNotNullParameter(value, "value");
        Capture current = current(expected);
        if (current == null) {
            return "POPUP_CHANGED";
        }
        UssdPopup popup = current.getPopup();
        if (popup.getBusy()) {
            return "OPERATOR_BUSY";
        }
        if (!popup.getReady() || (accessibilityNodeInfo = current.getNodes().get(popup.getInputPath())) == null) {
            return "FIELD_NOT_READY";
        }
        AccessibilityNodeInfo accessibilityNodeInfo2 = current.getNodes().get(popup.getSendPath());
        if (accessibilityNodeInfo2 == null) {
            return "BUTTON_NOT_READY";
        }
        if (!accessibilityNodeInfo.refresh() || !accessibilityNodeInfo2.refresh()) {
            return "STALE_NODES";
        }
        if (accessibilityNodeInfo.getWindowId() != expected.getWindowId() || accessibilityNodeInfo2.getWindowId() != expected.getWindowId()) {
            return "WRONG_WINDOW";
        }
        CharSequence packageName = accessibilityNodeInfo.getPackageName();
        if (!Intrinsics.areEqual(packageName != null ? packageName.toString() : null, expected.getPackageName())) {
            return "WRONG_WINDOW";
        }
        CharSequence packageName2 = accessibilityNodeInfo2.getPackageName();
        if (Intrinsics.areEqual(packageName2 != null ? packageName2.toString() : null, expected.getPackageName())) {
            CharSequence packageName3 = accessibilityNodeInfo.getPackageName();
            if (Intrinsics.areEqual(packageName3 != null ? packageName3.toString() : null, getPackageName())) {
                return "WRONG_WINDOW";
            }
            CharSequence packageName4 = accessibilityNodeInfo2.getPackageName();
            if (Intrinsics.areEqual(packageName4 != null ? packageName4.toString() : null, getPackageName())) {
                return "WRONG_WINDOW";
            }
            UssdModalRecognizer ussdModalRecognizer = UssdModalRecognizer.INSTANCE;
            String viewIdResourceName = accessibilityNodeInfo.getViewIdResourceName();
            if (viewIdResourceName == null) {
                viewIdResourceName = "";
            }
            if (ussdModalRecognizer.forbiddenInput(viewIdResourceName)) {
                return "WRONG_WINDOW";
            }
            CharSequence text = accessibilityNodeInfo.getText();
            return !Intrinsics.areEqual(text != null ? text.toString() : null, value) ? "VALUE_NOT_CONFIRMED" : (accessibilityNodeInfo2.isEnabled() && accessibilityNodeInfo2.isVisibleToUser()) ? accessibilityNodeInfo2.performAction(16) ? "SENT" : "CLICK_UNCERTAIN" : "BUTTON_NOT_READY";
        }
        return "WRONG_WINDOW";
    }

    public final boolean dismiss(UssdPopup expected, boolean cancel) {
        String dismissPath;
        Intrinsics.checkNotNullParameter(expected, "expected");
        Capture current = current(expected);
        if (current == null) {
            return false;
        }
        if (cancel) {
            dismissPath = current.getPopup().getCancelPath();
        } else {
            dismissPath = current.getPopup().getReadOnly() ? current.getPopup().getDismissPath() : null;
        }
        AccessibilityNodeInfo accessibilityNodeInfo = current.getNodes().get(dismissPath);
        if (accessibilityNodeInfo != null && accessibilityNodeInfo.refresh() && accessibilityNodeInfo.isVisibleToUser() && accessibilityNodeInfo.isEnabled() && accessibilityNodeInfo.getWindowId() == expected.getWindowId()) {
            CharSequence packageName = accessibilityNodeInfo.getPackageName();
            if (Intrinsics.areEqual(packageName != null ? packageName.toString() : null, expected.getPackageName())) {
                CharSequence packageName2 = accessibilityNodeInfo.getPackageName();
                if (!Intrinsics.areEqual(packageName2 != null ? packageName2.toString() : null, getPackageName())) {
                    return accessibilityNodeInfo.performAction(16);
                }
            }
        }
        return false;
    }

    public final String closeCompletedModal(UssdPopup expected) {
        Intrinsics.checkNotNullParameter(expected, "expected");
        if (!UssdSession.INSTANCE.canCloseCompletedPopup()) {
            return "FLOW_NOT_COMPLETED";
        }
        Capture current = current(expected);
        if (current == null) {
            return "POPUP_CHANGED";
        }
        UssdPopup popup = current.getPopup();
        String closePath = popup.getClosePath();
        if (closePath == null) {
            return "NO_SAFE_CLOSE_BUTTON";
        }
        if (popup.getBusy() || !Intrinsics.areEqual(closePath, expected.getClosePath())) {
            return "CLOSE_CONTROL_CHANGED";
        }
        AccessibilityNodeInfo accessibilityNodeInfo = current.getNodes().get(closePath);
        if (accessibilityNodeInfo != null && accessibilityNodeInfo.refresh() && accessibilityNodeInfo.isVisibleToUser() && accessibilityNodeInfo.isEnabled() && accessibilityNodeInfo.getWindowId() == expected.getWindowId()) {
            CharSequence packageName = accessibilityNodeInfo.getPackageName();
            if (Intrinsics.areEqual(packageName != null ? packageName.toString() : null, expected.getPackageName())) {
                CharSequence packageName2 = accessibilityNodeInfo.getPackageName();
                if (!Intrinsics.areEqual(packageName2 != null ? packageName2.toString() : null, getPackageName())) {
                    String cancelLabel = Intrinsics.areEqual(closePath, popup.getCancelPath()) ? popup.getCancelLabel() : popup.getDismissLabel();
                    CharSequence text = accessibilityNodeInfo.getText();
                    String obj = text != null ? text.toString() : null;
                    if (obj == null) {
                        obj = "";
                    }
                    String str = obj;
                    if (StringsKt.isBlank(str)) {
                        CharSequence contentDescription = accessibilityNodeInfo.getContentDescription();
                        String obj2 = contentDescription != null ? contentDescription.toString() : null;
                        str = obj2 != null ? obj2 : "";
                    }
                    return !Intrinsics.areEqual(UssdFlowPolicyKt.normalized(str), UssdFlowPolicyKt.normalized(cancelLabel)) ? "CLOSE_CONTROL_CHANGED" : accessibilityNodeInfo.performAction(16) ? "CLOSE_CLICKED" : "CLICK_UNCERTAIN";
                }
            }
        }
        return "BUTTON_NOT_READY";
    }
}
