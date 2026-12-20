package expo.modules.mozussd;

import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import com.facebook.react.views.textinput.ReactEditTextInputConnectionWrapper;
import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import expo.modules.interfaces.permissions.PermissionsResponse;
import expo.modules.mozussd.UssdSession;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import kotlin.Metadata;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import org.json.JSONObject;

/* compiled from: MozUssdModule.kt */
@Metadata(d1 = {"\u0000\u0094\u0001\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0010\t\n\u0002\b\u0004\n\u0002\u0010\b\n\u0000\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010$\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010!\n\u0002\b\u0003\n\u0002\u0010%\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0006\n\u0002\u0010\u0002\n\u0002\b\u0016\n\u0002\u0018\u0002\n\u0002\b!\bÆ\u0002\u0018\u00002\u00020\u0001:\u0001zB\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0006\u0010=\u001a\u00020.J\u0006\u0010>\u001a\u00020.J\u000e\u0010?\u001a\u00020.2\u0006\u0010@\u001a\u00020\u0007J\u0006\u0010A\u001a\u00020.J\u000e\u0010B\u001a\u00020C2\u0006\u0010D\u001a\u00020\u0019Jx\u0010E\u001a\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b2\u0006\u0010D\u001a\u00020\u00192\u0006\u0010F\u001a\u00020\u00072\u0006\u0010G\u001a\u00020\u000f2\f\u0010H\u001a\b\u0012\u0004\u0012\u00020\u00120\u00112\u0006\u0010I\u001a\u00020\u00072\n\b\u0002\u0010J\u001a\u0004\u0018\u00010\u00072\b\b\u0002\u0010K\u001a\u00020.2\n\b\u0002\u0010L\u001a\u0004\u0018\u00010\u00072\b\b\u0002\u0010M\u001a\u00020\u00072\b\b\u0002\u0010N\u001a\u00020\u0007J\u000e\u0010O\u001a\u00020C2\u0006\u0010P\u001a\u00020\u001dJ0\u0010Q\u001a\u00020C2\u0006\u0010R\u001a\u00020\u001d2\u0006\u0010S\u001a\u00020\u00072\u0006\u0010T\u001a\u00020\u00072\u0006\u0010U\u001a\u00020\u000f2\u0006\u0010V\u001a\u00020\u000fH\u0002J\u0012\u0010W\u001a\u00020C2\b\b\u0002\u0010X\u001a\u00020.H\u0002J\u0018\u0010Y\u001a\u00020Z2\u0006\u0010[\u001a\u00020\u00072\u0006\u0010\\\u001a\u00020.H\u0002J\u0010\u0010]\u001a\u00020C2\u0006\u0010P\u001a\u00020\u001dH\u0002J\u001a\u0010^\u001a\u00020C2\u0006\u0010_\u001a\u00020\u00052\b\u0010`\u001a\u0004\u0018\u00010\u0007H\u0002J\b\u0010a\u001a\u00020CH\u0002J \u0010b\u001a\u00020C2\u0006\u0010P\u001a\u00020\u001d2\u0006\u0010_\u001a\u00020\u00052\u0006\u0010c\u001a\u00020\u0007H\u0002J\u001c\u0010d\u001a\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b2\u0006\u0010e\u001a\u00020.J\u0006\u0010f\u001a\u00020CJ\u000e\u0010g\u001a\u00020C2\u0006\u0010c\u001a\u00020\u0007J\u000e\u0010h\u001a\u00020C2\u0006\u0010i\u001a\u00020\u000fJ\u000e\u0010j\u001a\u00020C2\u0006\u0010c\u001a\u00020\u0007J\u000e\u0010k\u001a\u00020C2\u0006\u0010c\u001a\u00020\u0007J\u000e\u0010l\u001a\u00020C2\u0006\u0010m\u001a\u00020\u0007J*\u0010n\u001a\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b2\u0006\u0010_\u001a\u00020\u00052\n\b\u0002\u0010`\u001a\u0004\u0018\u00010\u0007H\u0002J*\u0010o\u001a\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b2\u0006\u0010_\u001a\u00020\u00052\n\b\u0002\u0010`\u001a\u0004\u0018\u00010\u0007H\u0002J*\u0010p\u001a\u00020C2\u0006\u0010c\u001a\u00020\u00072\u0006\u0010[\u001a\u00020\u00072\u0006\u0010q\u001a\u00020\u00072\b\u0010P\u001a\u0004\u0018\u00010\u001dH\u0002J\b\u0010r\u001a\u00020CH\u0002J\u0010\u0010s\u001a\u00020C2\u0006\u0010c\u001a\u00020\u0007H\u0002J\u0012\u0010t\u001a\u00020C2\b\b\u0002\u0010u\u001a\u00020.H\u0002J\u0014\u0010v\u001a\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001bJ$\u0010w\u001a\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b2\u0006\u0010D\u001a\u00020\u00192\u0006\u0010G\u001a\u00020\u000fJ\u0018\u0010x\u001a\u00020\u00072\u0006\u0010D\u001a\u00020\u00192\u0006\u0010y\u001a\u00020\u000fH\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\b\u001a\u0004\u0018\u00010\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\nX\u0082\u000e¢\u0006\u0002\n\u0000R\u0012\u0010\u000b\u001a\u0004\u0018\u00010\nX\u0082\u000e¢\u0006\u0004\n\u0002\u0010\fR\u000e\u0010\r\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\u000fX\u0082\u000e¢\u0006\u0002\n\u0000R\u0014\u0010\u0010\u001a\b\u0012\u0004\u0012\u00020\u00120\u0011X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0013\u001a\u00020\u000fX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0014\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0015\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0016\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u0017\u001a\u0004\u0018\u00010\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u0018\u001a\u0004\u0018\u00010\u0019X\u0082\u000e¢\u0006\u0002\n\u0000R\u001e\u0010\u001a\u001a\u0012\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u0001\u0018\u00010\u001bX\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u001c\u001a\u0004\u0018\u00010\u001dX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u001e\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u001f\u001a\u00020\nX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010 \u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010!\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\"\u001a\u00020\u0007X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010#\u001a\u0004\u0018\u00010$X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010%\u001a\u00020&X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010'\u001a\u00020(X\u0082\u0004¢\u0006\u0002\n\u0000R\u0012\u0010)\u001a\u0004\u0018\u00010\nX\u0082\u000e¢\u0006\u0004\n\u0002\u0010\fR\u001e\u0010*\u001a\u0012\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u0001\u0018\u00010\u001bX\u0082\u000e¢\u0006\u0002\n\u0000R\u0012\u0010+\u001a\u0004\u0018\u00010\nX\u0082\u000e¢\u0006\u0004\n\u0002\u0010\fR\u000e\u0010,\u001a\u00020\u0005X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010-\u001a\u00020.X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010/\u001a\u00020.X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u00100\u001a\u0004\u0018\u000101X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u00102\u001a\u00020.X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u00103\u001a\u0004\u0018\u00010$X\u0082\u000e¢\u0006\u0002\n\u0000R\"\u00104\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b05X\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u00106\u001a\b\u0012\u0004\u0012\u00020\u000705X\u0082\u0004¢\u0006\u0002\n\u0000R\"\u00107\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010\u001b05X\u0082\u0004¢\u0006\u0002\n\u0000R\"\u00108\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u00010905X\u0082\u0004¢\u0006\u0002\n\u0000R\u001e\u0010:\u001a\u0012\u0012\u0004\u0012\u00020\u0007\u0012\u0006\u0012\u0004\u0018\u00010\u0001\u0018\u00010\u001bX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010;\u001a\u00020<X\u0082\u0004¢\u0006\u0002\n\u0000¨\u0006{"}, d2 = {"Lexpo/modules/mozussd/UssdSession;", "", "<init>", "()V", "state", "Lexpo/modules/mozussd/UssdSession$State;", "sessionId", "", "jobId", "startedAt", "", "finishedAt", "Ljava/lang/Long;", "code", "simSlot", "", "steps", "", "Lexpo/modules/mozussd/UssdStep;", "answerIndex", "selectedSim", "transport", "menuText", "lastError", "context", "Landroid/content/Context;", "restored", "", "popup", "Lexpo/modules/mozussd/UssdPopup;", "stableKey", "stableSince", "observedKey", "pauseKey", "lastDiagnostic", "reminder", "Ljava/lang/Runnable;", "gate", "Lexpo/modules/mozussd/UssdFlowGate;", "completion", "Lexpo/modules/mozussd/UssdCompletionTracker;", "flowCompletedAt", "finalDialog", "popupClosedAt", "pendingOutcome", "awaitCarrierFinal", "", "carrierFinalSeen", "receiptGuard", "Lexpo/modules/mozussd/ClientesMbSessionGuard;", "receiptForcedCleanup", "receiptTimer", "closeActions", "", "logs", "menus", "sends", "", "operatorConfirmation", "handler", "Landroid/os/Handler;", "active", "shouldInspect", "canReadReceiptResponse", "packageName", "canCloseCompletedPopup", "restoreInterrupted", "", "app", "start", "requestedCode", "slot", "requestedSteps", "requestedTransport", "remoteJobId", "requireCarrierFinal", "receiptMode", "balanceLabel", "balanceUnit", "onPopup", "current", "verify", "expected", "value", "expectedSession", "expectedStep", "attempt", "completeFlow", "queryReceived", "classifyCarrier", "Lexpo/modules/mozussd/CarrierOutcome;", "content", "finalWindow", "inspectAfterCompletion", "beginReceiptCleanup", "next", "error", "armReceiptTimer", "pause", "message", "confirm", "accepted", "onNoPopup", "onPopupBlocked", "onWindowRemoved", "windowId", "diagnostic", "interrupted", "cancel", "reason", "finish", "finishActual", "confirmOperator", "source", "armReminder", "log", "persist", "terminal", "snapshot", "diagnostics", "networkSummary", "subId", "State", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdSession {
    private static int answerIndex;
    private static boolean awaitCarrierFinal;
    private static boolean carrierFinalSeen;
    private static Context context;
    private static Map<String, ? extends Object> finalDialog;
    private static Long finishedAt;
    private static Long flowCompletedAt;
    private static String jobId;
    private static String lastError;
    private static Map<String, ? extends Object> operatorConfirmation;
    private static UssdPopup popup;
    private static Long popupClosedAt;
    private static boolean receiptForcedCleanup;
    private static ClientesMbSessionGuard receiptGuard;
    private static Runnable receiptTimer;
    private static Runnable reminder;
    private static Map<String, ? extends Object> restored;
    private static int simSlot;
    private static long stableSince;
    private static long startedAt;
    public static final UssdSession INSTANCE = new UssdSession();
    private static State state = State.IDLE;
    private static String sessionId = "";
    private static String code = "";
    private static List<UssdStep> steps = CollectionsKt.emptyList();
    private static String selectedSim = "";
    private static String transport = "DIALER";
    private static String menuText = "";
    private static String stableKey = "";
    private static String observedKey = "";
    private static String pauseKey = "";
    private static String lastDiagnostic = "";
    private static final UssdFlowGate gate = new UssdFlowGate();
    private static final UssdCompletionTracker completion = new UssdCompletionTracker();
    private static State pendingOutcome = State.COMPLETED;
    private static final List<Map<String, Object>> closeActions = new ArrayList();
    private static final List<String> logs = new ArrayList();
    private static final List<Map<String, Object>> menus = new ArrayList();
    private static final List<Map<String, Object>> sends = new ArrayList();
    private static final Handler handler = new Handler(Looper.getMainLooper());

    /* compiled from: MozUssdModule.kt */
    @Metadata(k = 3, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public /* synthetic */ class WhenMappings {
        public static final /* synthetic */ int[] $EnumSwitchMapping$0;
        public static final /* synthetic */ int[] $EnumSwitchMapping$1;

        static {
            int[] iArr = new int[CarrierOutcome.values().length];
            try {
                iArr[CarrierOutcome.CONFIRMED.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                iArr[CarrierOutcome.REJECTED.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
            $EnumSwitchMapping$0 = iArr;
            int[] iArr2 = new int[UssdCompletionAction.values().length];
            try {
                iArr2[UssdCompletionAction.WAIT.ordinal()] = 1;
            } catch (NoSuchFieldError unused3) {
            }
            try {
                iArr2[UssdCompletionAction.RECORD_ONLY.ordinal()] = 2;
            } catch (NoSuchFieldError unused4) {
            }
            try {
                iArr2[UssdCompletionAction.DISMISS.ordinal()] = 3;
            } catch (NoSuchFieldError unused5) {
            }
            $EnumSwitchMapping$1 = iArr2;
        }
    }

    /* JADX WARN: Failed to restore enum class, 'enum' modifier and super class removed */
    /* JADX WARN: Unknown enum class pattern. Please report as an issue! */
    /* compiled from: MozUssdModule.kt */
    @Metadata(d1 = {"\u0000\f\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0002\b\u0012\b\u0086\u0081\u0002\u0018\u00002\b\u0012\u0004\u0012\u00020\u00000\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003j\u0002\b\u0004j\u0002\b\u0005j\u0002\b\u0006j\u0002\b\u0007j\u0002\b\bj\u0002\b\tj\u0002\b\nj\u0002\b\u000bj\u0002\b\fj\u0002\b\rj\u0002\b\u000ej\u0002\b\u000fj\u0002\b\u0010j\u0002\b\u0011j\u0002\b\u0012¨\u0006\u0013"}, d2 = {"Lexpo/modules/mozussd/UssdSession$State;", "", "<init>", "(Ljava/lang/String;I)V", "IDLE", "DIALING", "WAITING_MENU", "MENU_DETECTED", "SENDING_RESPONSE", "WAITING_RESULT", "WAITING_CONFIRMATION", "CLOSING_MODAL", "PAUSED_MENU", "PAUSED_SENSITIVE", "COMPLETED", "SUCCESS", "FAILED", "UNKNOWN", "CANCELLED", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class State {
        private static final /* synthetic */ EnumEntries $ENTRIES;
        private static final /* synthetic */ State[] $VALUES;
        public static final State IDLE = new State("IDLE", 0);
        public static final State DIALING = new State("DIALING", 1);
        public static final State WAITING_MENU = new State("WAITING_MENU", 2);
        public static final State MENU_DETECTED = new State("MENU_DETECTED", 3);
        public static final State SENDING_RESPONSE = new State("SENDING_RESPONSE", 4);
        public static final State WAITING_RESULT = new State("WAITING_RESULT", 5);
        public static final State WAITING_CONFIRMATION = new State("WAITING_CONFIRMATION", 6);
        public static final State CLOSING_MODAL = new State("CLOSING_MODAL", 7);
        public static final State PAUSED_MENU = new State("PAUSED_MENU", 8);
        public static final State PAUSED_SENSITIVE = new State("PAUSED_SENSITIVE", 9);
        public static final State COMPLETED = new State("COMPLETED", 10);
        public static final State SUCCESS = new State("SUCCESS", 11);
        public static final State FAILED = new State("FAILED", 12);
        public static final State UNKNOWN = new State("UNKNOWN", 13);
        public static final State CANCELLED = new State("CANCELLED", 14);

        private static final /* synthetic */ State[] $values() {
            return new State[]{IDLE, DIALING, WAITING_MENU, MENU_DETECTED, SENDING_RESPONSE, WAITING_RESULT, WAITING_CONFIRMATION, CLOSING_MODAL, PAUSED_MENU, PAUSED_SENSITIVE, COMPLETED, SUCCESS, FAILED, UNKNOWN, CANCELLED};
        }

        public static EnumEntries<State> getEntries() {
            return $ENTRIES;
        }

        static {
            State[] $values = $values();
            $VALUES = $values;
            $ENTRIES = EnumEntriesKt.enumEntries($values);
        }

        private State(String str, int i) {
        }

        public static State valueOf(String str) {
            return (State) Enum.valueOf(State.class, str);
        }

        public static State[] values() {
            return (State[]) $VALUES.clone();
        }
    }

    private UssdSession() {
    }

    public final synchronized boolean active() {
        return !SetsKt.setOf((Object[]) new State[]{State.IDLE, State.COMPLETED, State.SUCCESS, State.FAILED, State.UNKNOWN, State.CANCELLED}).contains(state);
    }

    public final synchronized boolean shouldInspect() {
        boolean z;
        if (!active()) {
            z = completion.getWatching();
        }
        return z;
    }

    public final synchronized boolean canReadReceiptResponse(String packageName) {
        boolean z;
        Intrinsics.checkNotNullParameter(packageName, "packageName");
        if (shouldInspect() && receiptGuard != null) {
            Context context2 = context;
            z = Intrinsics.areEqual(packageName, context2 != null ? context2.getPackageName() : null) ? false : true;
        }
        return z;
    }

    public final synchronized boolean canCloseCompletedPopup() {
        boolean z;
        if (state == State.CLOSING_MODAL) {
            UssdCompletionTracker ussdCompletionTracker = completion;
            if (ussdCompletionTracker.getCompleted()) {
                z = ussdCompletionTracker.getClosed() ? false : true;
            }
        }
        return z;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public final synchronized void restoreInterrupted(Context app) {
        ArrayList arrayList;
        ArrayList arrayList2;
        String input;
        Long longOrNull;
        Intrinsics.checkNotNullParameter(app, "app");
        if (context == null) {
            context = app.getApplicationContext();
        }
        if (state == State.IDLE && restored == null) {
            String str = null;
            String string = UssdStorage.INSTANCE.prefs(app).getString("session", null);
            if (string == null) {
                return;
            }
            Map<String, ? extends Object> mutableMap = MapsKt.toMutableMap(UssdStorage.INSTANCE.toMap(new JSONObject(string)));
            int i = 2;
            boolean contains = CollectionsKt.contains(CollectionsKt.listOf((Object[]) new String[]{"COMPLETED", "SUCCESS", "FAILED", "UNKNOWN", "CANCELLED"}), mutableMap.get("state"));
            if (!contains) {
                mutableMap.put("state", "UNKNOWN");
                mutableMap.put("error", "O processo Android reiniciou durante o fluxo; o USSD não foi repetido");
                mutableMap.put("finishedAt", Long.valueOf(System.currentTimeMillis()));
                mutableMap.put("resultReady", true);
                UssdStorage.INSTANCE.save(app, mutableMap, true);
            }
            Object obj = mutableMap.get("modo_recibo");
            String str2 = obj instanceof String ? (String) obj : null;
            if (!contains && CollectionsKt.contains(CollectionsKt.listOf((Object[]) new String[]{"TRANSFER", "BALANCE", "CUSTOM", "PACKAGE_BALANCE"}), str2)) {
                Object obj2 = mutableMap.get("sessionId");
                String str3 = obj2 instanceof String ? (String) obj2 : null;
                if (str3 == null) {
                    str3 = UUID.randomUUID().toString();
                    Intrinsics.checkNotNullExpressionValue(str3, "toString(...)");
                }
                sessionId = str3;
                Object obj3 = mutableMap.get("jobId");
                jobId = obj3 instanceof String ? (String) obj3 : null;
                Object obj4 = mutableMap.get("code");
                String str4 = obj4 instanceof String ? (String) obj4 : null;
                if (str4 == null) {
                    str4 = "";
                }
                code = str4;
                Object obj5 = mutableMap.get("sim");
                Number number = obj5 instanceof Number ? (Number) obj5 : null;
                simSlot = (number != null ? number.intValue() : 1) - 1;
                Object obj6 = mutableMap.get("startedAt");
                Number number2 = obj6 instanceof Number ? (Number) obj6 : null;
                startedAt = number2 != null ? number2.longValue() : System.currentTimeMillis();
                finishedAt = null;
                Object obj7 = mutableMap.get("receiptExpectedSteps");
                List list = obj7 instanceof List ? (List) obj7 : null;
                if (list != null) {
                    List list2 = list;
                    ArrayList arrayList3 = new ArrayList(CollectionsKt.collectionSizeOrDefault(list2, 10));
                    Iterator it = list2.iterator();
                    while (it.hasNext()) {
                        arrayList3.add(new UssdStep(String.valueOf(it.next()), str, i, null == true ? 1 : 0));
                    }
                    arrayList = arrayList3;
                } else {
                    arrayList = null;
                }
                if (arrayList == null) {
                    arrayList = CollectionsKt.emptyList();
                }
                steps = arrayList;
                Object obj8 = mutableMap.get("stepsCompleted");
                Number number3 = obj8 instanceof Number ? (Number) obj8 : null;
                answerIndex = number3 != null ? number3.intValue() : 0;
                transport = "DIALER";
                Object obj9 = mutableMap.get("lastModalResponse");
                String str5 = obj9 instanceof String ? (String) obj9 : null;
                if (str5 == null) {
                    str5 = "";
                }
                menuText = str5;
                List<String> list3 = logs;
                list3.clear();
                Object obj10 = mutableMap.get("logs");
                List list4 = obj10 instanceof List ? (List) obj10 : null;
                if (list4 != null) {
                    List list5 = list4;
                    ArrayList arrayList4 = new ArrayList(CollectionsKt.collectionSizeOrDefault(list5, 10));
                    Iterator it2 = list5.iterator();
                    while (it2.hasNext()) {
                        arrayList4.add(String.valueOf(it2.next()));
                    }
                    arrayList2 = arrayList4;
                } else {
                    arrayList2 = null;
                }
                if (arrayList2 == null) {
                    arrayList2 = CollectionsKt.emptyList();
                }
                list3.addAll(arrayList2);
                sends.clear();
                Object obj11 = mutableMap.get("sends");
                List list6 = obj11 instanceof List ? (List) obj11 : null;
                if (list6 != null) {
                    for (Object obj12 : list6) {
                        Map map = obj12 instanceof Map ? (Map) obj12 : null;
                        if (map != null) {
                            List<Map<String, Object>> list7 = sends;
                            Set<Map.Entry> entrySet = map.entrySet();
                            LinkedHashMap linkedHashMap = new LinkedHashMap(RangesKt.coerceAtLeast(MapsKt.mapCapacity(CollectionsKt.collectionSizeOrDefault(entrySet, 10)), 16));
                            for (Map.Entry entry : entrySet) {
                                Pair pair = TuplesKt.to(String.valueOf(entry.getKey()), entry.getValue());
                                linkedHashMap.put(pair.getFirst(), pair.getSecond());
                            }
                            list7.add(MapsKt.toMutableMap(linkedHashMap));
                        }
                    }
                }
                Intrinsics.checkNotNull(str2);
                UssdStep ussdStep = (UssdStep) CollectionsKt.getOrNull(steps, 2);
                long longValue = (ussdStep == null || (input = ussdStep.getInput()) == null || (longOrNull = StringsKt.toLongOrNull(input)) == null) ? 0L : longOrNull.longValue();
                long elapsedRealtime = SystemClock.elapsedRealtime();
                Object obj13 = mutableMap.get("balanceLabel");
                String str6 = obj13 instanceof String ? (String) obj13 : null;
                if (str6 == null) {
                    str6 = "Internet";
                }
                String str7 = str6;
                Object obj14 = mutableMap.get("balanceUnit");
                String str8 = obj14 instanceof String ? (String) obj14 : null;
                if (str8 == null) {
                    str8 = "MB";
                }
                String str9 = str2;
                ClientesMbSessionGuard clientesMbSessionGuard = new ClientesMbSessionGuard(str9, longValue, elapsedRealtime, str7, str8);
                Object obj15 = mutableMap.get("saldo_lido");
                Number number4 = obj15 instanceof Number ? (Number) obj15 : null;
                clientesMbSessionGuard.setBalance(number4 != null ? Double.valueOf(number4.doubleValue()) : null);
                Object obj16 = mutableMap.get("texto_saldo_lido");
                String str10 = obj16 instanceof String ? (String) obj16 : null;
                if (str10 == null) {
                    str10 = "";
                }
                clientesMbSessionGuard.setBalanceText(str10);
                Object obj17 = mutableMap.get("destinatario_pode_ter_sido_enviado");
                Boolean bool = obj17 instanceof Boolean ? (Boolean) obj17 : null;
                clientesMbSessionGuard.setRecipientMayHaveBeenSent(bool != null ? bool.booleanValue() : true);
                clientesMbSessionGuard.setStopReason("REINICIO");
                Object obj18 = mutableMap.get("etapa_ussd");
                String str11 = obj18 instanceof String ? (String) obj18 : null;
                if (str11 == null) {
                    str11 = "";
                }
                clientesMbSessionGuard.setStoppedStage(str11);
                receiptGuard = clientesMbSessionGuard;
                receiptForcedCleanup = false;
                awaitCarrierFinal = CollectionsKt.listOf((Object[]) new String[]{"TRANSFER", "CUSTOM"}).contains(str9);
                state = State.WAITING_RESULT;
                completion.reset();
                gate.reset();
                restored = null;
                beginReceiptCleanup(State.UNKNOWN, "Processo reiniciou; fecha a sessão e verifica o saldo sem repetir a transferência");
                armReceiptTimer();
                return;
            }
            restored = mutableMap;
        }
    }

    public static /* synthetic */ Map start$default(UssdSession ussdSession, Context context2, String str, int i, List list, String str2, String str3, boolean z, String str4, String str5, String str6, int i2, Object obj) {
        if ((i2 & 32) != 0) {
            str3 = null;
        }
        if ((i2 & 64) != 0) {
            z = false;
        }
        if ((i2 & 128) != 0) {
            str4 = null;
        }
        if ((i2 & 256) != 0) {
            str5 = "Internet";
        }
        if ((i2 & 512) != 0) {
            str6 = "MB";
        }
        return ussdSession.start(context2, str, i, list, str2, str3, z, str4, str5, str6);
    }

    private static final Map<String, Object> start$rejected(String str, String str2) {
        return MapsKt.mapOf(TuplesKt.to("state", "FAILED"), TuplesKt.to("error", str2), TuplesKt.to("startedAt", Long.valueOf(System.currentTimeMillis())), TuplesKt.to("finishedAt", Long.valueOf(System.currentTimeMillis())), TuplesKt.to("jobId", str));
    }

    /* JADX WARN: Code restructure failed: missing block: B:126:0x03e8, code lost:
    
        r12 = r6;
     */
    /* JADX WARN: Code restructure failed: missing block: B:134:0x03e6, code lost:
    
        if (r9 == false) goto L133;
     */
    /* JADX WARN: Type inference failed for: r28v1 */
    /* JADX WARN: Type inference failed for: r28v2, types: [int, boolean] */
    /* JADX WARN: Type inference failed for: r28v3 */
    /* JADX WARN: Type inference failed for: r6v3 */
    /* JADX WARN: Type inference failed for: r6v4, types: [java.util.Map<java.lang.String, ? extends java.lang.Object>, java.lang.Long, kotlin.jvm.internal.DefaultConstructorMarker, expo.modules.mozussd.UssdPopup, java.lang.Object, java.lang.String] */
    /* JADX WARN: Type inference failed for: r6v5 */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final synchronized Map<String, Object> start(Context app, String requestedCode, int slot, List<UssdStep> requestedSteps, String requestedTransport, String remoteJobId, boolean requireCarrierFinal, String receiptMode, String balanceLabel, String balanceUnit) {
        ClientesMbSessionGuard clientesMbSessionGuard;
        Object obj;
        boolean z;
        ?? r6;
        Object obj2;
        String input;
        Long longOrNull;
        Intrinsics.checkNotNullParameter(app, "app");
        Intrinsics.checkNotNullParameter(requestedCode, "requestedCode");
        Intrinsics.checkNotNullParameter(requestedSteps, "requestedSteps");
        Intrinsics.checkNotNullParameter(requestedTransport, "requestedTransport");
        Intrinsics.checkNotNullParameter(balanceLabel, "balanceLabel");
        Intrinsics.checkNotNullParameter(balanceUnit, "balanceUnit");
        if (active()) {
            return start$rejected(remoteJobId, "Já existe uma sessão USSD ativa");
        }
        if (ClientesMbAgent.INSTANCE.hasWork(app) && !ClientesMbAgent.INSTANCE.ownsSession(app, remoteJobId)) {
            return start$rejected(remoteJobId, "Aguarde a verificação de saldo e o retorno do recibo ClientesMB atual");
        }
        if (new Regex("[*#][0-9*#]+#").matches(StringsKt.trim(requestedCode).toString()) && requestedCode.length() <= 100) {
            if (requestedSteps.size() <= 40) {
                List<UssdStep> list = requestedSteps;
                if (!(list instanceof Collection) || !list.isEmpty()) {
                    for (UssdStep ussdStep : list) {
                        if (!StringsKt.isBlank(ussdStep.getInput()) && ussdStep.getInput().length() <= 160) {
                            String input2 = ussdStep.getInput();
                            for (int i = 0; i < input2.length(); i++) {
                                if (!Character.isISOControl(input2.charAt(i))) {
                                }
                            }
                        }
                    }
                }
                if (app.checkSelfPermission("android.permission.CALL_PHONE") == 0 && app.checkSelfPermission("android.permission.READ_PHONE_STATE") == 0) {
                    UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
                    if (!Intrinsics.areEqual(requestedTransport, "DIRECT") && companion == null) {
                        return start$rejected(remoteJobId, "Ative o serviço de Acessibilidade Automação de menus");
                    }
                    if (companion != null && companion.hasOpenPhonePopup()) {
                        return start$rejected(remoteJobId, "Feche o popup anterior do telefone antes de iniciar outra sessão");
                    }
                    Object systemService = app.getSystemService("telephony_subscription_service");
                    Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telephony.SubscriptionManager");
                    List<SubscriptionInfo> activeSubscriptionInfoList = ((SubscriptionManager) systemService).getActiveSubscriptionInfoList();
                    if (activeSubscriptionInfoList == null) {
                        activeSubscriptionInfoList = CollectionsKt.emptyList();
                    }
                    Iterator<T> it = activeSubscriptionInfoList.iterator();
                    while (true) {
                        clientesMbSessionGuard = null;
                        if (!it.hasNext()) {
                            obj = null;
                            break;
                        }
                        obj = it.next();
                        if (((SubscriptionInfo) obj).getSimSlotIndex() == slot) {
                            break;
                        }
                    }
                    SubscriptionInfo subscriptionInfo = (SubscriptionInfo) obj;
                    if (subscriptionInfo == null) {
                        return start$rejected(remoteJobId, "SIM " + (slot + 1) + " não está disponível; nada foi enviado");
                    }
                    if (Intrinsics.areEqual(requestedTransport, "DIRECT") && (Build.VERSION.SDK_INT < 26 || !requestedSteps.isEmpty())) {
                        return start$rejected(remoteJobId, "Use Discador / MMI para sequências interativas; a API direta é apenas para consulta única");
                    }
                    context = app.getApplicationContext();
                    restored = null;
                    String uuid = UUID.randomUUID().toString();
                    Intrinsics.checkNotNullExpressionValue(uuid, "toString(...)");
                    sessionId = uuid;
                    jobId = remoteJobId;
                    awaitCarrierFinal = requireCarrierFinal;
                    Runnable runnable = receiptTimer;
                    if (runnable != null) {
                        handler.removeCallbacks(runnable);
                    }
                    receiptTimer = null;
                    if (receiptMode != null) {
                        UssdStep ussdStep2 = (UssdStep) CollectionsKt.getOrNull(requestedSteps, 2);
                        z = 0;
                        r6 = 0;
                        clientesMbSessionGuard = new ClientesMbSessionGuard(receiptMode, (ussdStep2 == null || (input = ussdStep2.getInput()) == null || (longOrNull = StringsKt.toLongOrNull(input)) == null) ? 0L : longOrNull.longValue(), SystemClock.elapsedRealtime(), balanceLabel, balanceUnit);
                    } else {
                        z = 0;
                        r6 = 0;
                    }
                    receiptGuard = clientesMbSessionGuard;
                    receiptForcedCleanup = z;
                    startedAt = System.currentTimeMillis();
                    finishedAt = r6;
                    code = StringsKt.trim(requestedCode).toString();
                    simSlot = slot;
                    List<UssdStep> list2 = requestedSteps;
                    ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(list2, 10));
                    Iterator<T> it2 = list2.iterator();
                    while (it2.hasNext()) {
                        arrayList.add(new UssdStep(((UssdStep) it2.next()).getInput(), r6, 2, r6));
                    }
                    steps = arrayList;
                    answerIndex = z;
                    transport = requestedTransport;
                    selectedSim = "SIM " + (slot + 1) + " · " + ((Object) subscriptionInfo.getCarrierName());
                    menuText = "";
                    lastError = r6;
                    popup = r6;
                    stableKey = "";
                    observedKey = "";
                    pauseKey = "";
                    lastDiagnostic = "";
                    logs.clear();
                    menus.clear();
                    sends.clear();
                    operatorConfirmation = r6;
                    gate.reset();
                    completion.reset();
                    flowCompletedAt = r6;
                    finalDialog = r6;
                    popupClosedAt = r6;
                    pendingOutcome = State.COMPLETED;
                    carrierFinalSeen = z;
                    closeActions.clear();
                    state = State.DIALING;
                    log(selectedSim + ": a iniciar " + code + " pelo motor " + transport);
                    log("Resposta exclusivamente no modal USSD; " + steps.size() + " etapas; espera da operadora sem expiração automática");
                    log("Modo SEQUENCE_ONLY: sem texto esperado, sem validação de opções ou filtros semânticos; responde apenas na ordem configurada, uma vez por novo modal/campo pronto");
                    log(awaitCarrierFinal ? "ClientesMB: aguardar o resultado final da operadora antes de fechar o popup" : "Modo CLOSE_THEN_CALLBACK: após a última etapa, fechar Cancelar/OK e confirmar a ausência do modal antes do JSON final");
                    log(networkSummary(app, subscriptionInfo.getSubscriptionId()));
                    persist$default(this, z, 1, r6);
                    armReminder();
                    armReceiptTimer();
                    try {
                        if (Intrinsics.areEqual(transport, "DIRECT")) {
                            state = State.WAITING_RESULT;
                            final String str = sessionId;
                            Object systemService2 = app.getSystemService("phone");
                            Intrinsics.checkNotNull(systemService2, "null cannot be cast to non-null type android.telephony.TelephonyManager");
                            ((TelephonyManager) systemService2).createForSubscriptionId(subscriptionInfo.getSubscriptionId()).sendUssdRequest(code, new TelephonyManager.UssdResponseCallback() { // from class: expo.modules.mozussd.UssdSession$start$5

                                /* compiled from: MozUssdModule.kt */
                                @Metadata(k = 3, mv = {2, 1, 0}, xi = 48)
                                /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
                                public /* synthetic */ class WhenMappings {
                                    public static final /* synthetic */ int[] $EnumSwitchMapping$0;

                                    static {
                                        int[] iArr = new int[CarrierOutcome.values().length];
                                        try {
                                            iArr[CarrierOutcome.CONFIRMED.ordinal()] = 1;
                                        } catch (NoSuchFieldError unused) {
                                        }
                                        try {
                                            iArr[CarrierOutcome.REJECTED.ordinal()] = 2;
                                        } catch (NoSuchFieldError unused2) {
                                        }
                                        $EnumSwitchMapping$0 = iArr;
                                    }
                                }

                                @Override // android.telephony.TelephonyManager.UssdResponseCallback
                                public void onReceiveUssdResponse(TelephonyManager manager, String request, CharSequence response) {
                                    String str2;
                                    String str3;
                                    String str4;
                                    String str5;
                                    String str6;
                                    String str7;
                                    String str8;
                                    Intrinsics.checkNotNullParameter(manager, "manager");
                                    Intrinsics.checkNotNullParameter(request, "request");
                                    Intrinsics.checkNotNullParameter(response, "response");
                                    UssdSession ussdSession = UssdSession.INSTANCE;
                                    String str9 = str;
                                    synchronized (ussdSession) {
                                        if (UssdSession.INSTANCE.active()) {
                                            str2 = UssdSession.sessionId;
                                            if (Intrinsics.areEqual(str2, str9)) {
                                                str3 = UssdSession.transport;
                                                if (Intrinsics.areEqual(str3, "DIRECT")) {
                                                    UssdSession ussdSession2 = UssdSession.INSTANCE;
                                                    UssdSession.menuText = response.toString();
                                                    UssdSession ussdSession3 = UssdSession.INSTANCE;
                                                    str4 = UssdSession.menuText;
                                                    ussdSession3.log("Resposta da API Android:\n" + str4);
                                                    UssdCarrierConfirmation ussdCarrierConfirmation = UssdCarrierConfirmation.INSTANCE;
                                                    str5 = UssdSession.menuText;
                                                    int i2 = WhenMappings.$EnumSwitchMapping$0[ussdCarrierConfirmation.classify(str5, true).ordinal()];
                                                    if (i2 == 1) {
                                                        UssdSession ussdSession4 = UssdSession.INSTANCE;
                                                        str6 = UssdSession.menuText;
                                                        str7 = UssdSession.menuText;
                                                        ussdSession4.confirmOperator(str6, str7, "ANDROID_USSD_CALLBACK", null);
                                                        UssdSession.finish$default(UssdSession.INSTANCE, UssdSession.State.SUCCESS, null, 2, null);
                                                    } else if (i2 != 2) {
                                                        UssdSession.INSTANCE.finish(UssdSession.State.UNKNOWN, "Resposta recebida, mas sem mensagem final que confirme a operação");
                                                    } else {
                                                        UssdSession ussdSession5 = UssdSession.INSTANCE;
                                                        UssdSession.State state2 = UssdSession.State.FAILED;
                                                        str8 = UssdSession.menuText;
                                                        ussdSession5.finish(state2, "A operadora rejeitou a operação: " + str8);
                                                    }
                                                }
                                            }
                                        }
                                        Unit unit = Unit.INSTANCE;
                                    }
                                }

                                @Override // android.telephony.TelephonyManager.UssdResponseCallback
                                public void onReceiveUssdResponseFailed(TelephonyManager manager, String request, int failureCode) {
                                    String str2;
                                    String str3;
                                    Intrinsics.checkNotNullParameter(manager, "manager");
                                    Intrinsics.checkNotNullParameter(request, "request");
                                    UssdSession ussdSession = UssdSession.INSTANCE;
                                    String str4 = str;
                                    synchronized (ussdSession) {
                                        if (UssdSession.INSTANCE.active()) {
                                            str2 = UssdSession.sessionId;
                                            if (Intrinsics.areEqual(str2, str4)) {
                                                str3 = UssdSession.transport;
                                                if (Intrinsics.areEqual(str3, "DIRECT")) {
                                                    UssdSession.INSTANCE.finish(UssdSession.State.FAILED, "Falha da API USSD Android (" + failureCode + "); a rede não devolveu resposta");
                                                }
                                            }
                                        }
                                        Unit unit = Unit.INSTANCE;
                                    }
                                }
                            }, handler);
                        } else {
                            Object systemService3 = app.getSystemService("telecom");
                            Intrinsics.checkNotNull(systemService3, "null cannot be cast to non-null type android.telecom.TelecomManager");
                            TelecomManager telecomManager = (TelecomManager) systemService3;
                            List<PhoneAccountHandle> callCapablePhoneAccounts = telecomManager.getCallCapablePhoneAccounts();
                            if (callCapablePhoneAccounts == null) {
                                callCapablePhoneAccounts = CollectionsKt.emptyList();
                            }
                            Iterator<T> it3 = callCapablePhoneAccounts.iterator();
                            while (true) {
                                if (!it3.hasNext()) {
                                    obj2 = r6;
                                    break;
                                }
                                obj2 = it3.next();
                                if (Intrinsics.areEqual(((PhoneAccountHandle) obj2).getId(), String.valueOf(subscriptionInfo.getSubscriptionId()))) {
                                    break;
                                }
                            }
                            PhoneAccountHandle phoneAccountHandle = (PhoneAccountHandle) obj2;
                            if (phoneAccountHandle == null) {
                                Iterator<T> it4 = callCapablePhoneAccounts.iterator();
                                Object obj3 = r6;
                                boolean z2 = false;
                                while (true) {
                                    if (it4.hasNext()) {
                                        Object next = it4.next();
                                        Regex regex = new Regex("(^|\\D)" + subscriptionInfo.getSubscriptionId() + "(\\D|$)");
                                        String id = ((PhoneAccountHandle) next).getId();
                                        Intrinsics.checkNotNullExpressionValue(id, "getId(...)");
                                        if (regex.containsMatchIn(id)) {
                                            if (z2) {
                                                break;
                                            }
                                            obj3 = next;
                                            z2 = true;
                                        }
                                    }
                                }
                                phoneAccountHandle = (PhoneAccountHandle) obj3;
                                if (phoneAccountHandle == null) {
                                    return finish(State.FAILED, "O Android não expôs a conta de chamadas correspondente ao " + selectedSim);
                                }
                            }
                            state = State.WAITING_MENU;
                            Uri parse = Uri.parse("tel:" + Uri.encode(code));
                            Bundle bundle = new Bundle();
                            bundle.putParcelable("android.telecom.extra.PHONE_ACCOUNT_HANDLE", phoneAccountHandle);
                            Unit unit = Unit.INSTANCE;
                            telecomManager.placeCall(parse, bundle);
                            log("USSD enviado para a conta de chamadas " + phoneAccountHandle.getId() + "; a aguardar o modal");
                            if (companion != null) {
                                UssdAccessibilityService.requestScan$default(companion, 0L, 1, r6);
                            }
                        }
                        persist$default(this, false, 1, r6);
                    } catch (Exception e) {
                        finish(State.FAILED, "Não foi possível iniciar o USSD: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                    }
                    return snapshot();
                }
                return start$rejected(remoteJobId, "Conceda as permissões de telefone e de chamada");
            }
            return start$rejected(remoteJobId, "Sequência inválida");
        }
        return start$rejected(remoteJobId, "Código USSD inválido");
    }

    public final synchronized void onPopup(UssdPopup current) {
        char c;
        char c2;
        char c3;
        char c4;
        char c5;
        Context context2;
        Intrinsics.checkNotNullParameter(current, "current");
        if (shouldInspect() && !Intrinsics.areEqual(transport, "DIRECT")) {
            String packageName = current.getPackageName();
            Context context3 = context;
            if (Intrinsics.areEqual(packageName, context3 != null ? context3.getPackageName() : null)) {
                diagnostic("Janela do próprio aplicativo ignorada; nenhuma etapa será executada");
                return;
            }
            String str = current.getIdentity() + "|" + current.getFingerprint();
            String str2 = str + "|" + current.getReady() + "|" + current.getBusy() + "|" + current.getInputPath() + "|" + current.getSendPath() + "|" + current.getDismissPath() + "|" + current.getHasInput() + "|" + current.getCancelPath() + "|" + current.getCancelLabel();
            if (Intrinsics.areEqual(observedKey, str2)) {
                c = 4;
                c2 = 3;
                c3 = 7;
                c4 = 6;
                c5 = 5;
            } else {
                observedKey = str2;
                menuText = current.getPrompt();
                List<Map<String, Object>> list = menus;
                c3 = 7;
                Pair[] pairArr = new Pair[11];
                c4 = 6;
                c5 = 5;
                pairArr[0] = TuplesKt.to("at", Long.valueOf(System.currentTimeMillis()));
                pairArr[1] = TuplesKt.to("step", Integer.valueOf(answerIndex));
                pairArr[2] = TuplesKt.to(ReactTextInputShadowNode.PROP_TEXT, menuText);
                pairArr[3] = TuplesKt.to("content", current.getContent());
                pairArr[4] = TuplesKt.to("packageName", current.getPackageName());
                pairArr[5] = TuplesKt.to("windowId", Integer.valueOf(current.getWindowId()));
                pairArr[6] = TuplesKt.to("ready", Boolean.valueOf(current.getReady()));
                pairArr[7] = TuplesKt.to("busy", Boolean.valueOf(current.getBusy()));
                pairArr[8] = TuplesKt.to("hasInput", Boolean.valueOf(current.getHasInput()));
                pairArr[9] = TuplesKt.to("inputId", current.getInputId());
                String sendLabel = current.getSendLabel();
                if (StringsKt.isBlank(sendLabel)) {
                    sendLabel = current.getDismissLabel();
                }
                pairArr[10] = TuplesKt.to("button", sendLabel);
                list.add(MapsKt.mapOf(pairArr));
                String packageName2 = current.getPackageName();
                int windowId = current.getWindowId();
                String inputId = current.getInputId();
                if (StringsKt.isBlank(inputId) && (inputId = current.getInputPath()) == null) {
                    inputId = "";
                }
                String sendLabel2 = current.getSendLabel();
                if (StringsKt.isBlank(sendLabel2)) {
                    sendLabel2 = current.getDismissLabel();
                }
                c = 4;
                c2 = 3;
                log("Modal USSD lido: pacote=" + packageName2 + ", janela=" + windowId + ", campo=" + ((Object) inputId) + ", botão=" + ((Object) sendLabel2) + ", pronto=" + current.getReady() + ", ocupado=" + current.getBusy() + ", temCampo=" + current.getHasInput() + ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE + menuText);
                persist$default(this, false, 1, null);
            }
            if (!current.getBusy() && (context2 = context) != null) {
                SimLimitAlerts.INSTANCE.observe(context2, sessionId, simSlot + 1, current.getContent());
            }
            if (state == State.SENDING_RESPONSE) {
                return;
            }
            popup = current;
            if (receiptGuard != null && !receiptForcedCleanup && operatorConfirmation == null && !current.getBusy() && classifyCarrier(current.getContent(), true) == CarrierOutcome.REJECTED) {
                beginReceiptCleanup(State.FAILED, "A operadora apresentou erro: " + menuText);
                return;
            }
            UssdCompletionTracker ussdCompletionTracker = completion;
            if (ussdCompletionTracker.getCompleted()) {
                ussdCompletionTracker.present();
                if (!current.getBusy() && (current.getReady() || current.getClosePath() != null)) {
                    if (!Intrinsics.areEqual(stableKey, str2)) {
                        stableKey = str2;
                        stableSince = SystemClock.uptimeMillis();
                        return;
                    } else {
                        if (SystemClock.uptimeMillis() - stableSince < 180) {
                            return;
                        }
                        inspectAfterCompletion(current);
                        return;
                    }
                }
                gate.unavailable(current);
                stableKey = "";
                return;
            }
            if (current.getBusy()) {
                gate.unavailable(current);
                stableKey = "";
                diagnostic("Modal com indicador de processamento; aguarda campo e botão prontos, sem limite de tempo");
                return;
            }
            if (!current.getReady() && !current.getReadOnly()) {
                ClientesMbSessionGuard clientesMbSessionGuard = receiptGuard;
                if (!Intrinsics.areEqual(clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null, "BALANCE") || current.getHasInput() || current.getClosePath() == null) {
                    gate.unavailable(current);
                    stableKey = "";
                    state = State.MENU_DETECTED;
                    diagnostic("Modal identificado; a aguardar campo/botão: campo=" + (current.getInputPath() != null) + ", Enviar/OK=" + (current.getSendPath() != null));
                    return;
                }
            }
            if (!Intrinsics.areEqual(stableKey, str2)) {
                stableKey = str2;
                stableSince = SystemClock.uptimeMillis();
                return;
            }
            if (SystemClock.uptimeMillis() - stableSince < 180) {
                return;
            }
            if (Intrinsics.areEqual(pauseKey, str)) {
                return;
            }
            CarrierOutcome classify = current.getReadOnly() ? UssdCarrierConfirmation.INSTANCE.classify(current.getContent(), true) : CarrierOutcome.PENDING;
            if (answerIndex >= steps.size()) {
                completeFlow(true);
                inspectAfterCompletion(current);
                return;
            }
            if (current.getReadOnly() && classify == CarrierOutcome.REJECTED) {
                finish(State.FAILED, "A janela final da operadora informou erro: " + menuText);
                return;
            }
            if (receiptGuard != null && current.getReadOnly()) {
                finish(State.UNKNOWN, "Resposta sem campo antes de terminar as etapas: " + menuText);
                return;
            }
            if (current.getReadOnly()) {
                if (classify == CarrierOutcome.PENDING) {
                    diagnostic("Janela sem campo de resposta; aguarda o próximo modal editável ou resultado final");
                    return;
                } else {
                    finish(State.UNKNOWN, "O modal terminou antes de executar todas as opções (" + answerIndex + "/" + steps.size() + "); resultado não confirmado");
                    return;
                }
            }
            UssdStep ussdStep = steps.get(answerIndex);
            ClientesMbSessionGuard clientesMbSessionGuard2 = receiptGuard;
            if (clientesMbSessionGuard2 != null && !clientesMbSessionGuard2.beforeReply(answerIndex, current.getContent())) {
                if (Intrinsics.areEqual(clientesMbSessionGuard2.getStopReason(), "SALDO_INSUFICIENTE")) {
                    INSTANCE.beginReceiptCleanup(State.FAILED, "Saldo de dados insuficiente: " + clientesMbSessionGuard2.getBalance() + " MB; pedido de " + clientesMbSessionGuard2.getMb() + " MB");
                } else {
                    INSTANCE.diagnostic("Aguarda a linha Saldo de dados antes de introduzir os MB");
                }
                return;
            }
            UssdFlowGate ussdFlowGate = gate;
            if (!ussdFlowGate.canAccept(current)) {
                diagnostic("Etapa " + (answerIndex + 1) + ": aguarda novo modal/atualização da operadora; não repete o envio na janela " + current.getWindowId());
                return;
            }
            if (ussdFlowGate.reserve(current)) {
                state = State.SENDING_RESPONSE;
                lastError = null;
                log("Menu recebido antes do envio da etapa " + (answerIndex + 1) + ":\n" + current.getPrompt());
                List<Map<String, Object>> list2 = sends;
                Pair[] pairArr2 = new Pair[10];
                pairArr2[0] = TuplesKt.to("step", Integer.valueOf(answerIndex + 1));
                pairArr2[1] = TuplesKt.to("input", ussdStep.getInput());
                pairArr2[2] = TuplesKt.to("sequenceOnly", true);
                pairArr2[c2] = TuplesKt.to("menu", current.getPrompt());
                pairArr2[c] = TuplesKt.to("content", current.getContent());
                pairArr2[c5] = TuplesKt.to("packageName", current.getPackageName());
                pairArr2[c4] = TuplesKt.to("windowId", Integer.valueOf(current.getWindowId()));
                pairArr2[c3] = TuplesKt.to("at", Long.valueOf(System.currentTimeMillis()));
                pairArr2[8] = TuplesKt.to("elapsedMs", Long.valueOf(SystemClock.elapsedRealtime()));
                pairArr2[9] = TuplesKt.to(PermissionsResponse.STATUS_KEY, "FILLING");
                list2.add(MapsKt.mutableMapOf(pairArr2));
                log("Etapa " + (answerIndex + 1) + "/" + steps.size() + ": escrever «" + ussdStep.getInput() + "» apenas no campo do modal " + current.getWindowId());
                UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
                String fill = companion == null ? "Serviço de Acessibilidade desligado" : companion.fill(current, ussdStep.getInput());
                if (fill != null) {
                    ussdFlowGate.release(current);
                    ((Map) CollectionsKt.last((List) list2)).put(PermissionsResponse.STATUS_KEY, "NOT_SENT");
                    pause(current, State.PAUSED_MENU, fill);
                } else {
                    persist$default(this, false, 1, null);
                    verify(current, ussdStep.getInput(), sessionId, answerIndex, 0);
                }
            }
        }
    }

    private final void verify(final UssdPopup expected, final String value, final String expectedSession, final int expectedStep, final int attempt) {
        handler.postDelayed(new Runnable() { // from class: expo.modules.mozussd.UssdSession$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                UssdSession.verify$lambda$21(expectedSession, expectedStep, expected, value, attempt);
            }
        }, 120L);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Code restructure failed: missing block: B:58:0x0040, code lost:
    
        if (kotlin.jvm.internal.Intrinsics.areEqual(r3 != null ? r3.getMode() : null, "CUSTOM") != false) goto L23;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public static final void verify$lambda$21(String str, int i, UssdPopup ussdPopup, String str2, int i2) {
        String str3;
        UssdSession ussdSession = INSTANCE;
        synchronized (ussdSession) {
            if (Intrinsics.areEqual(sessionId, str) && state == State.SENDING_RESPONSE && answerIndex == i) {
                ClientesMbSessionGuard clientesMbSessionGuard = receiptGuard;
                if (!Intrinsics.areEqual(clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null, "TRANSFER") || i != 3) {
                }
                if (!clientesMbSessionGuard.getRecipientMayHaveBeenSent()) {
                    clientesMbSessionGuard.setRecipientMayHaveBeenSent(true);
                    Context context2 = context;
                    if (context2 == null || !UssdStorage.INSTANCE.prefs(context2).edit().putString("session", new JSONObject(ussdSession.snapshot()).toString()).commit()) {
                        ussdSession.finish(State.UNKNOWN, "Não foi possível guardar a intenção de envio do destinatário; não clicou em Enviar");
                    }
                }
                UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
                if (companion == null || (str3 = companion.verifyAndSend(ussdPopup, str2)) == null) {
                    str3 = "SERVICE_UNAVAILABLE";
                }
                if (Intrinsics.areEqual(str3, "SENT")) {
                    gate.sent(ussdPopup);
                    answerIndex++;
                    state = State.WAITING_RESULT;
                    ClientesMbSessionGuard clientesMbSessionGuard2 = receiptGuard;
                    if (clientesMbSessionGuard2 != null) {
                        clientesMbSessionGuard2.sent(answerIndex, SystemClock.elapsedRealtime());
                    }
                    stableKey = "";
                    List<Map<String, Object>> list = sends;
                    ((Map) CollectionsKt.last((List) list)).put(PermissionsResponse.STATUS_KEY, "SENT");
                    ((Map) CollectionsKt.last((List) list)).put("verified", true);
                    ((Map) CollectionsKt.last((List) list)).put("clickedAt", Long.valueOf(System.currentTimeMillis()));
                    ((Map) CollectionsKt.last((List) list)).put("clickedElapsedMs", Long.valueOf(SystemClock.elapsedRealtime()));
                    ussdSession.log("Campo relido: «" + str2 + "» confirmado. Botão «" + ussdPopup.getSendLabel() + "» clicado uma vez; etapa " + answerIndex + " enviada");
                    if (Intrinsics.areEqual(clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null, "CUSTOM") && answerIndex >= steps.size()) {
                        clientesMbSessionGuard.transition("AGUARDAR_RESPOSTA_OPERADORA", SystemClock.elapsedRealtime());
                    }
                    if (answerIndex >= steps.size()) {
                        completeFlow$default(ussdSession, false, 1, null);
                    } else {
                        persist$default(ussdSession, false, 1, null);
                        ussdSession.armReminder();
                    }
                } else if (SetsKt.setOf((Object[]) new String[]{"VALUE_NOT_CONFIRMED", "FIELD_NOT_READY", "BUTTON_NOT_READY", "STALE_NODES"}).contains(str3) && i2 < 4) {
                    ussdSession.verify(ussdPopup, str2, str, i, 1 + i2);
                } else if (Intrinsics.areEqual(str3, "CLICK_UNCERTAIN")) {
                    ((Map) CollectionsKt.last((List) sends)).put(PermissionsResponse.STATUS_KEY, "UNKNOWN");
                    ussdSession.finish(State.UNKNOWN, "O Android não confirmou o clique; envio não repetido para evitar duplicação");
                } else {
                    gate.release(ussdPopup);
                    ((Map) CollectionsKt.last((List) sends)).put(PermissionsResponse.STATUS_KEY, "NOT_SENT");
                    ussdSession.pause(ussdPopup, State.PAUSED_MENU, "Resposta não enviada: " + str3 + "; nenhuma etapa foi consumida");
                }
            }
            Unit unit = Unit.INSTANCE;
        }
    }

    static /* synthetic */ void completeFlow$default(UssdSession ussdSession, boolean z, int i, Object obj) {
        if ((i & 1) != 0) {
            z = false;
        }
        ussdSession.completeFlow(z);
    }

    private final void completeFlow(boolean queryReceived) {
        if (completion.complete(answerIndex, steps.size(), queryReceived)) {
            flowCompletedAt = Long.valueOf(System.currentTimeMillis());
            state = State.CLOSING_MODAL;
            lastError = null;
            log(answerIndex + "/" + steps.size() + " respostas enviadas. A encerrar o modal: Cancelar tem prioridade; OK apenas sem campo. JSON final bloqueado até confirmar o fecho");
            persist$default(this, false, 1, null);
            armReminder();
            UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
            if (companion != null) {
                UssdAccessibilityService.requestScan$default(companion, 0L, 1, null);
            }
        }
    }

    private final CarrierOutcome classifyCarrier(String content, boolean finalWindow) {
        return awaitCarrierFinal ? ClientesMbTransferPolicy.INSTANCE.carrierOutcome(content, finalWindow) : UssdCarrierConfirmation.INSTANCE.classify(content, finalWindow);
    }

    private final void inspectAfterCompletion(UssdPopup current) {
        String str;
        Object obj;
        String obj2;
        Object obj3;
        String obj4;
        ClientesMbSessionGuard clientesMbSessionGuard = receiptGuard;
        if (Intrinsics.areEqual(clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null, "PACKAGE_BALANCE") && !receiptForcedCleanup) {
            Map map = (Map) CollectionsKt.lastOrNull((List) sends);
            String normalized = (map == null || (obj3 = map.get("content")) == null || (obj4 = obj3.toString()) == null) ? null : UssdFlowPolicyKt.normalized(obj4);
            if (normalized == null) {
                normalized = "";
            }
            if (!steps.isEmpty() && !ClientesMbTransferPolicy.INSTANCE.isTransferResponse(current, normalized)) {
                return;
            }
            clientesMbSessionGuard.setBalance(PackageFlowPolicy.INSTANCE.readBalance(current.getContent(), clientesMbSessionGuard.getBalanceLabel(), clientesMbSessionGuard.getBalanceUnit()));
            clientesMbSessionGuard.setBalanceText(current.getContent());
            if (clientesMbSessionGuard.getBalance() == null) {
                clientesMbSessionGuard.setStopReason("SALDO_PACOTE_NAO_LIDO");
            }
            beginReceiptCleanup(clientesMbSessionGuard.getBalance() != null ? State.COMPLETED : State.UNKNOWN, clientesMbSessionGuard.getBalance() == null ? "Não foi possível ler a linha de saldo configurada" : null);
        }
        if (Intrinsics.areEqual(clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null, "BALANCE") && !receiptForcedCleanup) {
            clientesMbSessionGuard.setBalance(ClientesMbTransferPolicy.INSTANCE.finalBalance(current.getContent()));
            clientesMbSessionGuard.setBalanceText(current.getContent());
            if (clientesMbSessionGuard.getBalance() == null) {
                clientesMbSessionGuard.setStopReason("SALDO_FINAL_NAO_LIDO");
            }
            beginReceiptCleanup(clientesMbSessionGuard.getBalance() != null ? State.COMPLETED : State.UNKNOWN, clientesMbSessionGuard.getBalance() == null ? "Não foi possível ler a linha Internet no modal *100#" : null);
        }
        Map map2 = (Map) CollectionsKt.lastOrNull((List) sends);
        String normalized2 = (map2 == null || (obj = map2.get("content")) == null || (obj2 = obj.toString()) == null) ? null : UssdFlowPolicyKt.normalized(obj2);
        boolean z = CollectionsKt.contains(CollectionsKt.listOf((Object[]) new String[]{"TRANSFER", "CUSTOM"}), clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null) && ClientesMbTransferPolicy.INSTANCE.isTransferResponse(current, normalized2 != null ? normalized2 : "");
        boolean readOnly = CollectionsKt.contains(CollectionsKt.listOf((Object[]) new String[]{"TRANSFER", "CUSTOM"}), clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null) ? z : current.getReadOnly();
        if (!receiptForcedCleanup && awaitCarrierFinal && !carrierFinalSeen && ClientesMbTransferPolicy.INSTANCE.waitForFinal(readOnly, classifyCarrier(current.getContent(), readOnly))) {
            completion.present();
            diagnostic("Todas as respostas enviadas; a aguardar o popup final da operadora, sem encerrar o processamento");
            return;
        }
        if (awaitCarrierFinal) {
            carrierFinalSeen = true;
        }
        if (!current.getReady()) {
            gate.unavailable(current);
        }
        UssdCompletionTracker ussdCompletionTracker = completion;
        int i = WhenMappings.$EnumSwitchMapping$1[ussdCompletionTracker.observe(current, receiptForcedCleanup || z || (clientesMbSessionGuard != null && carrierFinalSeen) || gate.canAccept(current)).ordinal()];
        if (i != 1) {
            if (i == 2) {
                log("Etapas enviadas; modal lido sem botão seguro de fecho. Não escreve nem clica em Enviar/OK com campo; JSON final continua pendente");
            } else {
                if (i != 3) {
                    throw new NoWhenBranchMatchedException();
                }
                if (clientesMbSessionGuard != null) {
                    clientesMbSessionGuard.transition("FECHAR_SESSAO", SystemClock.elapsedRealtime());
                }
                int i2 = WhenMappings.$EnumSwitchMapping$0[((!readOnly || receiptForcedCleanup) ? CarrierOutcome.UNCONFIRMED : classifyCarrier(current.getContent(), true)).ordinal()];
                if (i2 != 1) {
                    if (i2 != 2) {
                        if (CollectionsKt.contains(CollectionsKt.listOf((Object[]) new String[]{"TRANSFER", "CUSTOM"}), clientesMbSessionGuard != null ? clientesMbSessionGuard.getMode() : null) && !receiptForcedCleanup && operatorConfirmation == null) {
                            pendingOutcome = State.UNKNOWN;
                        }
                        log("Modal final registado sem confirmação de sucesso da operadora");
                    } else {
                        if (clientesMbSessionGuard == null || operatorConfirmation == null) {
                            pendingOutcome = State.FAILED;
                            operatorConfirmation = null;
                            lastError = "A operadora informou erro após os envios: " + menuText;
                        }
                        log("Resposta adicional da operadora: " + menuText);
                    }
                } else if (clientesMbSessionGuard == null || !Intrinsics.areEqual(clientesMbSessionGuard.getMode(), "TRANSFER") || ClientesMbTransferPolicy.INSTANCE.messageMatches(current.getContent(), clientesMbSessionGuard.getMb(), ((UssdStep) CollectionsKt.last((List) steps)).getInput())) {
                    confirmOperator(menuText, current.getContent(), "USSD_MODAL", current);
                    pendingOutcome = State.SUCCESS;
                    log("Mensagem final da operadora confirmou a operação");
                } else {
                    pendingOutcome = State.UNKNOWN;
                    lastError = "Mensagem da operadora não corresponde ao número ou aos MB do recibo";
                }
                log("Encerramento após " + answerIndex + "/" + steps.size() + ": clicar uma vez em «" + current.getCloseLabel() + "», janela " + current.getWindowId() + ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE + current.getPrompt());
                UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
                if (companion == null || (str = companion.closeCompletedModal(current)) == null) {
                    str = "SERVICE_UNAVAILABLE";
                }
                Pair[] pairArr = new Pair[11];
                pairArr[0] = TuplesKt.to("packageName", current.getPackageName());
                pairArr[1] = TuplesKt.to("windowId", Integer.valueOf(current.getWindowId()));
                pairArr[2] = TuplesKt.to(ReactTextInputShadowNode.PROP_TEXT, current.getPrompt());
                pairArr[3] = TuplesKt.to("content", current.getContent());
                pairArr[4] = TuplesKt.to("button", current.getCloseLabel());
                pairArr[5] = TuplesKt.to("buttonId", Intrinsics.areEqual(current.getClosePath(), current.getCancelPath()) ? current.getCancelId() : current.getSendId());
                pairArr[6] = TuplesKt.to("action", Intrinsics.areEqual(current.getClosePath(), current.getCancelPath()) ? "CANCEL" : "ACKNOWLEDGE");
                pairArr[7] = TuplesKt.to("hasInput", Boolean.valueOf(current.getHasInput()));
                pairArr[8] = TuplesKt.to(PermissionsResponse.STATUS_KEY, str);
                pairArr[9] = TuplesKt.to("clickStatus", str);
                pairArr[10] = TuplesKt.to("at", Long.valueOf(System.currentTimeMillis()));
                Map<String, ? extends Object> mapOf = MapsKt.mapOf(pairArr);
                finalDialog = mapOf;
                List<Map<String, Object>> list = closeActions;
                Intrinsics.checkNotNull(mapOf);
                list.add(mapOf);
                if (!SetsKt.setOf((Object[]) new String[]{"CLOSE_CLICKED", "CLICK_UNCERTAIN"}).contains(str)) {
                    ussdCompletionTracker.notClicked(current);
                }
                log(Intrinsics.areEqual(str, "CLOSE_CLICKED") ? "«" + current.getCloseLabel() + "» clicado; aguarda comprovar que o modal desapareceu antes de enviar o resultado" : "Fecho do modal: " + str + "; sem confirmação de fecho e sem resultado final antecipado");
            }
            persist$default(this, false, 1, null);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void beginReceiptCleanup(State next, String error) {
        ClientesMbSessionGuard clientesMbSessionGuard = receiptGuard;
        if (clientesMbSessionGuard == null || receiptForcedCleanup) {
            return;
        }
        String stoppedStage = clientesMbSessionGuard.getStoppedStage();
        if (StringsKt.isBlank(stoppedStage)) {
            stoppedStage = clientesMbSessionGuard.getStage();
        }
        clientesMbSessionGuard.setStoppedStage(stoppedStage);
        String stopReason = clientesMbSessionGuard.getStopReason();
        if (StringsKt.isBlank(stopReason)) {
            stopReason = next == State.CANCELLED ? "CANCELADO" : error != null ? "ERRO_SESSAO" : "";
        }
        clientesMbSessionGuard.setStopReason(stopReason);
        clientesMbSessionGuard.transition("FECHAR_SESSAO", SystemClock.elapsedRealtime());
        receiptForcedCleanup = true;
        carrierFinalSeen = true;
        pendingOutcome = next;
        lastError = error;
        UssdCompletionTracker ussdCompletionTracker = completion;
        ussdCompletionTracker.reset();
        int i = answerIndex;
        ussdCompletionTracker.complete(i, i, true);
        ussdCompletionTracker.windowRemoved();
        state = State.CLOSING_MODAL;
        stableKey = "";
        if (error != null) {
            INSTANCE.log(error);
        }
        persist$default(this, false, 1, null);
        UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
        if (companion != null) {
            UssdAccessibilityService.requestScan$default(companion, 0L, 1, null);
        }
    }

    private final void armReceiptTimer() {
        if (receiptGuard == null) {
            return;
        }
        final String str = sessionId;
        Runnable runnable = new Runnable() { // from class: expo.modules.mozussd.UssdSession$armReceiptTimer$1
            @Override // java.lang.Runnable
            public void run() {
                String str2;
                ClientesMbSessionGuard clientesMbSessionGuard;
                Handler handler2;
                UssdSession ussdSession = UssdSession.INSTANCE;
                String str3 = str;
                synchronized (ussdSession) {
                    str2 = UssdSession.sessionId;
                    if (Intrinsics.areEqual(str2, str3) && UssdSession.INSTANCE.active()) {
                        clientesMbSessionGuard = UssdSession.receiptGuard;
                        if (clientesMbSessionGuard == null) {
                            return;
                        }
                        String timeout = clientesMbSessionGuard.timeout(SystemClock.elapsedRealtime());
                        if (timeout != null) {
                            if (Intrinsics.areEqual(timeout, "TIMEOUT_FECHO")) {
                                clientesMbSessionGuard.setStopReason(timeout);
                                UssdSession.INSTANCE.finishActual(UssdSession.State.UNKNOWN, "Não foi possível confirmar o fecho da sessão USSD; nenhum outro fluxo será iniciado sobre este popup");
                            } else {
                                clientesMbSessionGuard.setStopReason(timeout);
                                clientesMbSessionGuard.setStoppedStage(clientesMbSessionGuard.getStage());
                                UssdSession.INSTANCE.beginReceiptCleanup(clientesMbSessionGuard.getRecipientMayHaveBeenSent() ? UssdSession.State.UNKNOWN : UssdSession.State.FAILED, timeout + " na etapa " + clientesMbSessionGuard.getStage());
                            }
                        }
                        if (UssdSession.INSTANCE.active()) {
                            handler2 = UssdSession.handler;
                            handler2.postDelayed(this, 250L);
                        }
                        Unit unit = Unit.INSTANCE;
                    }
                }
            }
        };
        receiptTimer = runnable;
        Handler handler2 = handler;
        Intrinsics.checkNotNull(runnable);
        handler2.postDelayed(runnable, 250L);
    }

    private final void pause(UssdPopup current, State next, String message) {
        state = next;
        pauseKey = current.getIdentity() + "|" + current.getFingerprint();
        lastError = message;
        log(message);
        persist$default(this, false, 1, null);
    }

    public final synchronized Map<String, Object> confirm(boolean accepted) {
        if (!accepted) {
            cancel("Cancelado pelo utilizador");
            return snapshot();
        }
        if (state == State.CLOSING_MODAL) {
            UssdAccessibilityService companion = UssdAccessibilityService.INSTANCE.getInstance();
            if (companion != null) {
                UssdAccessibilityService.requestScan$default(companion, 0L, 1, null);
            }
            return snapshot();
        }
        if (!SetsKt.setOf((Object[]) new State[]{State.MENU_DETECTED, State.PAUSED_MENU}).contains(state)) {
            return snapshot();
        }
        pauseKey = "";
        state = State.WAITING_MENU;
        lastError = null;
        UssdAccessibilityService companion2 = UssdAccessibilityService.INSTANCE.getInstance();
        if (companion2 != null) {
            UssdAccessibilityService.requestScan$default(companion2, 0L, 1, null);
        }
        return snapshot();
    }

    public final synchronized void onNoPopup() {
        if (shouldInspect() && state != State.SENDING_RESPONSE) {
            stableKey = "";
            if (state == State.CLOSING_MODAL) {
                if (!ClientesMbTransferPolicy.INSTANCE.canFinishAfterAbsence(awaitCarrierFinal, carrierFinalSeen)) {
                    diagnostic("A janela anterior desapareceu; ainda aguarda o popup final da transferência");
                    return;
                }
                if (completion.absent(SystemClock.uptimeMillis())) {
                    popupClosedAt = Long.valueOf(System.currentTimeMillis());
                    Map<String, ? extends Object> map = finalDialog;
                    if (map == null) {
                        Pair[] pairArr = new Pair[6];
                        pairArr[0] = TuplesKt.to("button", "");
                        pairArr[1] = TuplesKt.to("action", "OPERATOR_CLOSED");
                        UssdPopup ussdPopup = popup;
                        pairArr[2] = TuplesKt.to("packageName", ussdPopup != null ? ussdPopup.getPackageName() : null);
                        UssdPopup ussdPopup2 = popup;
                        pairArr[3] = TuplesKt.to("windowId", ussdPopup2 != null ? Integer.valueOf(ussdPopup2.getWindowId()) : null);
                        pairArr[4] = TuplesKt.to(ReactTextInputShadowNode.PROP_TEXT, menuText);
                        pairArr[5] = TuplesKt.to("at", popupClosedAt);
                        map = MapsKt.mapOf(pairArr);
                    }
                    Map<String, ? extends Object> mutableMap = MapsKt.toMutableMap(map);
                    mutableMap.put(PermissionsResponse.STATUS_KEY, "CLOSED");
                    mutableMap.put("closedAt", popupClosedAt);
                    mutableMap.put("verified", true);
                    finalDialog = mutableMap;
                    log("Modal USSD ausente em leituras consecutivas, inclusive janelas cobertas. Fecho confirmado; JSON final pronto para o webhook");
                    finish(pendingOutcome, lastError);
                }
                return;
            }
            diagnostic("A aguardar um modal USSD do telefone; nenhum outro campo será alterado");
        }
    }

    public final synchronized void onPopupBlocked(String message) {
        Intrinsics.checkNotNullParameter(message, "message");
        if (shouldInspect()) {
            completion.present();
            stableKey = "";
            diagnostic(message);
        }
    }

    public final synchronized void onWindowRemoved(int windowId) {
        UssdPopup ussdPopup;
        if (shouldInspect()) {
            gate.removed(windowId);
            stableKey = "";
            if (state == State.CLOSING_MODAL && (ussdPopup = popup) != null && windowId == ussdPopup.getWindowId() && ClientesMbTransferPolicy.INSTANCE.canFinishAfterAbsence(awaitCarrierFinal, carrierFinalSeen)) {
                completion.windowRemoved();
            }
            if (active()) {
                diagnostic("Janela USSD " + windowId + " removida; verifica se há outro modal antes de concluir");
            }
        }
    }

    public final synchronized void diagnostic(String message) {
        Intrinsics.checkNotNullParameter(message, "message");
        if (active() && !Intrinsics.areEqual(lastDiagnostic, message)) {
            lastDiagnostic = message;
            log(message);
        }
    }

    public final synchronized void interrupted(String message) {
        Intrinsics.checkNotNullParameter(message, "message");
        completion.stop();
        if (active()) {
            if (receiptGuard != null) {
                finishActual(State.UNKNOWN, message);
            } else {
                finish(State.UNKNOWN, message);
            }
        }
    }

    public final synchronized void cancel(String reason) {
        UssdPopup ussdPopup;
        UssdAccessibilityService companion;
        Intrinsics.checkNotNullParameter(reason, "reason");
        if (active()) {
            if (receiptGuard == null && (ussdPopup = popup) != null && (companion = UssdAccessibilityService.INSTANCE.getInstance()) != null) {
                companion.dismiss(ussdPopup, true);
            }
            finish(State.CANCELLED, reason);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ Map finish$default(UssdSession ussdSession, State state2, String str, int i, Object obj) {
        if ((i & 2) != 0) {
            str = null;
        }
        return ussdSession.finish(state2, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final Map<String, Object> finish(State next, String error) {
        if (receiptGuard == null || completion.getClosed() || !active()) {
            return finishActual(next, error);
        }
        beginReceiptCleanup(next, error);
        return snapshot();
    }

    static /* synthetic */ Map finishActual$default(UssdSession ussdSession, State state2, String str, int i, Object obj) {
        if ((i & 2) != 0) {
            str = null;
        }
        return ussdSession.finishActual(state2, str);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final Map<String, Object> finishActual(State next, String error) {
        ClientesMbSessionGuard clientesMbSessionGuard = receiptGuard;
        if (clientesMbSessionGuard != null) {
            clientesMbSessionGuard.transition("TERMINADO", SystemClock.elapsedRealtime());
        }
        Runnable runnable = receiptTimer;
        if (runnable != null) {
            handler.removeCallbacks(runnable);
        }
        receiptTimer = null;
        if (next != State.COMPLETED) {
            completion.stop();
        }
        state = next;
        lastError = error;
        finishedAt = Long.valueOf(System.currentTimeMillis());
        if (error != null) {
            INSTANCE.log(error);
        }
        Runnable runnable2 = reminder;
        if (runnable2 != null) {
            handler.removeCallbacks(runnable2);
        }
        reminder = null;
        persist(true);
        return snapshot();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void confirmOperator(String message, String content, String source, UssdPopup current) {
        Pair[] pairArr = new Pair[8];
        pairArr[0] = TuplesKt.to("message", message);
        pairArr[1] = TuplesKt.to("content", content);
        pairArr[2] = TuplesKt.to("source", source);
        pairArr[3] = TuplesKt.to("packageName", current != null ? current.getPackageName() : null);
        pairArr[4] = TuplesKt.to("windowId", current != null ? Integer.valueOf(current.getWindowId()) : null);
        pairArr[5] = TuplesKt.to("receivedAt", Long.valueOf(System.currentTimeMillis()));
        pairArr[6] = TuplesKt.to("finalWindow", true);
        pairArr[7] = TuplesKt.to("rule", "EXPLICIT_CARRIER_SUCCESS");
        operatorConfirmation = MapsKt.mapOf(pairArr);
    }

    private final void armReminder() {
        Runnable runnable = reminder;
        if (runnable != null) {
            handler.removeCallbacks(runnable);
        }
        Runnable runnable2 = new Runnable() { // from class: expo.modules.mozussd.UssdSession$armReminder$2
            @Override // java.lang.Runnable
            public void run() {
                int i;
                List list;
                Handler handler2;
                synchronized (UssdSession.INSTANCE) {
                    if (UssdSession.INSTANCE.active()) {
                        UssdSession ussdSession = UssdSession.INSTANCE;
                        i = UssdSession.answerIndex;
                        list = UssdSession.steps;
                        ussdSession.log("Ainda a aguardar a operadora; sessão ativa, etapa " + i + "/" + list.size());
                        UssdSession.persist$default(UssdSession.INSTANCE, false, 1, null);
                        handler2 = UssdSession.handler;
                        handler2.postDelayed(this, ClientesMbTransferPolicy.CARRIER_TIMEOUT_MS);
                    }
                    Unit unit = Unit.INSTANCE;
                }
            }
        };
        reminder = runnable2;
        Handler handler2 = handler;
        Intrinsics.checkNotNull(runnable2);
        handler2.postDelayed(runnable2, ClientesMbTransferPolicy.CARRIER_TIMEOUT_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void log(String message) {
        logs.add(new SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(new Date()) + "  " + message);
    }

    private final void persist(boolean terminal) {
        Context context2 = context;
        if (context2 != null) {
            UssdStorage.INSTANCE.save(context2, INSTANCE.snapshot(), terminal);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void persist$default(UssdSession ussdSession, boolean z, int i, Object obj) {
        if ((i & 1) != 0) {
            z = false;
        }
        ussdSession.persist(z);
    }

    public final synchronized Map<String, Object> snapshot() {
        Object obj;
        ArrayList arrayList;
        boolean z;
        List<Map<String, Object>> timings;
        Map<String, ? extends Object> map;
        Map<String, ? extends Object> map2 = restored;
        if (map2 != null) {
            if (state != State.IDLE) {
                map2 = null;
            }
            if (map2 != null) {
                return map2;
            }
        }
        Pair[] pairArr = new Pair[44];
        pairArr[0] = TuplesKt.to("sessionId", sessionId);
        pairArr[1] = TuplesKt.to("jobId", jobId);
        pairArr[2] = TuplesKt.to("state", state.name());
        pairArr[3] = TuplesKt.to("code", code);
        pairArr[4] = TuplesKt.to("sim", Integer.valueOf(simSlot + 1));
        pairArr[5] = TuplesKt.to("selectedSim", selectedSim);
        pairArr[6] = TuplesKt.to("executionMode", "SEQUENCE_ONLY");
        if (state != State.SUCCESS || (map = operatorConfirmation) == null) {
            obj = menuText;
        } else {
            Intrinsics.checkNotNull(map);
            obj = map.get("message");
        }
        pairArr[7] = TuplesKt.to("response", obj);
        pairArr[8] = TuplesKt.to("lastModalResponse", menuText);
        pairArr[9] = TuplesKt.to("error", lastError);
        pairArr[10] = TuplesKt.to("logs", CollectionsKt.toList(logs));
        pairArr[11] = TuplesKt.to("menus", CollectionsKt.toList(menus));
        List take = CollectionsKt.take(steps, answerIndex);
        ArrayList arrayList2 = new ArrayList(CollectionsKt.collectionSizeOrDefault(take, 10));
        Iterator it = take.iterator();
        while (it.hasNext()) {
            arrayList2.add(((UssdStep) it.next()).getInput());
        }
        pairArr[12] = TuplesKt.to("optionsExecuted", arrayList2);
        pairArr[13] = TuplesKt.to("stepsCompleted", Integer.valueOf(answerIndex));
        pairArr[14] = TuplesKt.to("stepsTotal", Integer.valueOf(steps.size()));
        pairArr[15] = TuplesKt.to("startedAt", Long.valueOf(startedAt));
        pairArr[16] = TuplesKt.to("finishedAt", finishedAt);
        pairArr[17] = TuplesKt.to("transactionConfirmed", false);
        UssdCompletionTracker ussdCompletionTracker = completion;
        pairArr[18] = TuplesKt.to("flowCompleted", Boolean.valueOf(ussdCompletionTracker.getCompleted() && answerIndex == steps.size()));
        pairArr[19] = TuplesKt.to("flowCompletedAt", flowCompletedAt);
        pairArr[20] = TuplesKt.to("completionReason", (ussdCompletionTracker.getCompleted() && answerIndex == steps.size()) ? "CONFIGURED_STEPS_SENT" : null);
        pairArr[21] = TuplesKt.to("completionMode", awaitCarrierFinal ? "CARRIER_FINAL_THEN_CALLBACK" : "CLOSE_THEN_CALLBACK");
        pairArr[22] = TuplesKt.to("popupClosed", Boolean.valueOf(ussdCompletionTracker.getClosed()));
        pairArr[23] = TuplesKt.to("popupClosedAt", popupClosedAt);
        pairArr[24] = TuplesKt.to("awaitingCarrierFinal", Boolean.valueOf(awaitCarrierFinal && ussdCompletionTracker.getCompleted() && !carrierFinalSeen && active()));
        pairArr[25] = TuplesKt.to("resultReady", Boolean.valueOf(UssdResultDeliveryPolicy.INSTANCE.terminal(state.name(), Boolean.valueOf((receiptGuard == null && SetsKt.setOf((Object[]) new State[]{State.COMPLETED, State.SUCCESS}).contains(state) && ussdCompletionTracker.getCompleted()) ? ussdCompletionTracker.getClosed() : true))));
        ClientesMbSessionGuard clientesMbSessionGuard = receiptGuard;
        pairArr[26] = TuplesKt.to("balanceLabel", clientesMbSessionGuard != null ? clientesMbSessionGuard.getBalanceLabel() : null);
        ClientesMbSessionGuard clientesMbSessionGuard2 = receiptGuard;
        pairArr[27] = TuplesKt.to("balanceUnit", clientesMbSessionGuard2 != null ? clientesMbSessionGuard2.getBalanceUnit() : null);
        ClientesMbSessionGuard clientesMbSessionGuard3 = receiptGuard;
        pairArr[28] = TuplesKt.to("modo_recibo", clientesMbSessionGuard3 != null ? clientesMbSessionGuard3.getMode() : null);
        ClientesMbSessionGuard clientesMbSessionGuard4 = receiptGuard;
        pairArr[29] = TuplesKt.to("saldo_lido", clientesMbSessionGuard4 != null ? clientesMbSessionGuard4.getBalance() : null);
        if (receiptGuard != null) {
            List<UssdStep> list = steps;
            ArrayList arrayList3 = new ArrayList(CollectionsKt.collectionSizeOrDefault(list, 10));
            Iterator<T> it2 = list.iterator();
            while (it2.hasNext()) {
                arrayList3.add(((UssdStep) it2.next()).getInput());
            }
            arrayList = arrayList3;
        } else {
            arrayList = null;
        }
        pairArr[30] = TuplesKt.to("receiptExpectedSteps", arrayList);
        ClientesMbSessionGuard clientesMbSessionGuard5 = receiptGuard;
        pairArr[31] = TuplesKt.to("texto_saldo_lido", clientesMbSessionGuard5 != null ? clientesMbSessionGuard5.getBalanceText() : null);
        ClientesMbSessionGuard clientesMbSessionGuard6 = receiptGuard;
        if (Intrinsics.areEqual(clientesMbSessionGuard6 != null ? clientesMbSessionGuard6.getMode() : null, "TRANSFER")) {
            List<Map<String, Object>> list2 = sends;
            if (!(list2 instanceof Collection) || !list2.isEmpty()) {
                Iterator<T> it3 = list2.iterator();
                while (it3.hasNext()) {
                    Map map3 = (Map) it3.next();
                    if (Intrinsics.areEqual(map3.get("step"), (Object) 4) && Intrinsics.areEqual(map3.get(PermissionsResponse.STATUS_KEY), "SENT") && Intrinsics.areEqual(map3.get("verified"), (Object) true)) {
                        z = true;
                        break;
                    }
                }
            }
        }
        z = false;
        pairArr[32] = TuplesKt.to("destinatario_enviado_verificado", Boolean.valueOf(z));
        ClientesMbSessionGuard clientesMbSessionGuard7 = receiptGuard;
        pairArr[33] = TuplesKt.to("destinatario_pode_ter_sido_enviado", clientesMbSessionGuard7 != null ? Boolean.valueOf(clientesMbSessionGuard7.getRecipientMayHaveBeenSent()) : null);
        ClientesMbSessionGuard clientesMbSessionGuard8 = receiptGuard;
        pairArr[34] = TuplesKt.to("motivo_paragem", clientesMbSessionGuard8 != null ? clientesMbSessionGuard8.getStopReason() : null);
        ClientesMbSessionGuard clientesMbSessionGuard9 = receiptGuard;
        pairArr[35] = TuplesKt.to("etapa_ussd", clientesMbSessionGuard9 != null ? clientesMbSessionGuard9.getStage() : null);
        ClientesMbSessionGuard clientesMbSessionGuard10 = receiptGuard;
        pairArr[36] = TuplesKt.to("etapa_paragem", clientesMbSessionGuard10 != null ? clientesMbSessionGuard10.getStoppedStage() : null);
        ClientesMbSessionGuard clientesMbSessionGuard11 = receiptGuard;
        pairArr[37] = TuplesKt.to("tempos_etapas", (clientesMbSessionGuard11 == null || (timings = clientesMbSessionGuard11.getTimings()) == null) ? null : CollectionsKt.toList(timings));
        pairArr[38] = TuplesKt.to("finalDialog", finalDialog);
        pairArr[39] = TuplesKt.to("closeActions", CollectionsKt.toList(closeActions));
        pairArr[40] = TuplesKt.to("operatorConfirmed", Boolean.valueOf(operatorConfirmation != null));
        pairArr[41] = TuplesKt.to("operatorConfirmation", operatorConfirmation);
        List<Map<String, Object>> list3 = sends;
        ArrayList arrayList4 = new ArrayList(CollectionsKt.collectionSizeOrDefault(list3, 10));
        Iterator<T> it4 = list3.iterator();
        while (it4.hasNext()) {
            arrayList4.add(MapsKt.toMap((Map) it4.next()));
        }
        pairArr[42] = TuplesKt.to("sends", arrayList4);
        UssdPopup ussdPopup = popup;
        pairArr[43] = TuplesKt.to("popup", ussdPopup != null ? MapsKt.mapOf(TuplesKt.to("packageName", ussdPopup.getPackageName()), TuplesKt.to("windowId", Integer.valueOf(ussdPopup.getWindowId())), TuplesKt.to("container", ussdPopup.getContainerPath()), TuplesKt.to("inputId", ussdPopup.getInputId()), TuplesKt.to("buttonId", ussdPopup.getSendId()), TuplesKt.to("button", ussdPopup.getSendLabel())) : null);
        return MapsKt.mapOf(pairArr);
    }

    public final Map<String, Object> diagnostics(Context app, int slot) {
        Object obj;
        ArrayList emptyList;
        Intrinsics.checkNotNullParameter(app, "app");
        if (app.checkSelfPermission("android.permission.READ_PHONE_STATE") != 0) {
            return MapsKt.mapOf(TuplesKt.to("error", "Permissão de telefone pendente"));
        }
        Object systemService = app.getSystemService("telephony_subscription_service");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telephony.SubscriptionManager");
        List<SubscriptionInfo> activeSubscriptionInfoList = ((SubscriptionManager) systemService).getActiveSubscriptionInfoList();
        if (activeSubscriptionInfoList == null) {
            activeSubscriptionInfoList = CollectionsKt.emptyList();
        }
        Iterator<T> it = activeSubscriptionInfoList.iterator();
        while (true) {
            if (!it.hasNext()) {
                obj = null;
                break;
            }
            obj = it.next();
            if (((SubscriptionInfo) obj).getSimSlotIndex() == slot) {
                break;
            }
        }
        SubscriptionInfo subscriptionInfo = (SubscriptionInfo) obj;
        if (subscriptionInfo == null) {
            return MapsKt.mapOf(TuplesKt.to("error", "SIM " + (slot + 1) + " não disponível"));
        }
        Object systemService2 = app.getSystemService("phone");
        Intrinsics.checkNotNull(systemService2, "null cannot be cast to non-null type android.telephony.TelephonyManager");
        TelephonyManager createForSubscriptionId = ((TelephonyManager) systemService2).createForSubscriptionId(subscriptionInfo.getSubscriptionId());
        Object systemService3 = app.getSystemService("telecom");
        Intrinsics.checkNotNull(systemService3, "null cannot be cast to non-null type android.telecom.TelecomManager");
        TelecomManager telecomManager = (TelecomManager) systemService3;
        Pair[] pairArr = new Pair[12];
        pairArr[0] = TuplesKt.to("sim", "SIM " + (slot + 1) + " · " + ((Object) subscriptionInfo.getCarrierName()));
        pairArr[1] = TuplesKt.to("subscriptionId", Integer.valueOf(subscriptionInfo.getSubscriptionId()));
        pairArr[2] = TuplesKt.to("network", networkSummary(app, subscriptionInfo.getSubscriptionId()));
        pairArr[3] = TuplesKt.to("simState", Integer.valueOf(createForSubscriptionId.getSimState()));
        pairArr[4] = TuplesKt.to("phoneType", Integer.valueOf(createForSubscriptionId.getPhoneType()));
        try {
            List<PhoneAccountHandle> callCapablePhoneAccounts = telecomManager.getCallCapablePhoneAccounts();
            Intrinsics.checkNotNullExpressionValue(callCapablePhoneAccounts, "getCallCapablePhoneAccounts(...)");
            List<PhoneAccountHandle> list = callCapablePhoneAccounts;
            ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(list, 10));
            Iterator<T> it2 = list.iterator();
            while (it2.hasNext()) {
                arrayList.add(((PhoneAccountHandle) it2.next()).getId());
            }
            emptyList = arrayList;
        } catch (Exception unused) {
            emptyList = CollectionsKt.emptyList();
        }
        pairArr[5] = TuplesKt.to("dialerAccounts", emptyList);
        pairArr[6] = TuplesKt.to("trustedPhonePackages", CollectionsKt.toList(UssdAccessibilityService.INSTANCE.phonePackages(app)));
        pairArr[7] = TuplesKt.to("manufacturer", Build.MANUFACTURER);
        pairArr[8] = TuplesKt.to("model", Build.MODEL);
        pairArr[9] = TuplesKt.to("androidVersion", Build.VERSION.RELEASE);
        pairArr[10] = TuplesKt.to("accessibilityConnected", Boolean.valueOf(UssdAccessibilityService.INSTANCE.getInstance() != null));
        pairArr[11] = TuplesKt.to("waitTimeout", "sem expiração automática");
        return MapsKt.mapOf(pairArr);
    }

    private final String networkSummary(Context app, int subId) {
        Object systemService = app.getSystemService("phone");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telephony.TelephonyManager");
        TelephonyManager createForSubscriptionId = ((TelephonyManager) systemService).createForSubscriptionId(subId);
        try {
            return "Rede: " + createForSubscriptionId.getNetworkOperatorName() + " (" + createForSubscriptionId.getNetworkOperator() + "), roaming=" + createForSubscriptionId.isNetworkRoaming();
        } catch (Exception unused) {
            return "Rede: diagnóstico indisponível";
        }
    }
}
