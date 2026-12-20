package expo.modules.mozussd;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
import com.facebook.react.views.textinput.ReactEditTextInputConnectionWrapper;
import java.util.List;
import java.util.Map;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: UssdTestActivity.kt */
@Metadata(d1 = {"\u0000[\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0005\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010$\n\u0002\u0010\u000e\n\u0002\u0010\u0000\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0010\u0002\n\u0000\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\n\n\u0002\u0010\b\n\u0002\b\u0003\n\u0002\u0010\u0007\n\u0002\b\u0003*\u0001\u001a\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0012\u0010\u001c\u001a\u00020\u00182\b\u0010\u001d\u001a\u0004\u0018\u00010\u001eH\u0014J\b\u0010\u001f\u001a\u00020\u0018H\u0014J\b\u0010 \u001a\u00020\u0018H\u0014J\u0010\u0010!\u001a\u00020\u00182\u0006\u0010\"\u001a\u00020\u001eH\u0014J\b\u0010#\u001a\u00020\u0018H\u0014J\b\u0010$\u001a\u00020\u0018H\u0016J\b\u0010%\u001a\u00020\u0018H\u0002J\b\u0010&\u001a\u00020\u0018H\u0002J\b\u0010'\u001a\u00020\u0018H\u0002J\u0010\u0010(\u001a\u00020)2\u0006\u0010*\u001a\u00020)H\u0002J\u0018\u0010+\u001a\u00020\r2\u0006\u0010*\u001a\u00020\u00112\u0006\u0010,\u001a\u00020-H\u0002J\u001e\u0010.\u001a\u00020\u00072\u0006\u0010*\u001a\u00020\u00112\f\u0010/\u001a\b\u0012\u0004\u0012\u00020\u00180\u0017H\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0082.¢\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\u0007X\u0082.¢\u0006\u0002\n\u0000R\u000e\u0010\t\u001a\u00020\u0007X\u0082.¢\u0006\u0002\n\u0000R\u000e\u0010\n\u001a\u00020\u0007X\u0082.¢\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\u0007X\u0082.¢\u0006\u0002\n\u0000R\u000e\u0010\f\u001a\u00020\rX\u0082.¢\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\rX\u0082.¢\u0006\u0002\n\u0000R\u001e\u0010\u000f\u001a\u0012\u0012\u0004\u0012\u00020\u0011\u0012\u0006\u0012\u0004\u0018\u00010\u0012\u0018\u00010\u0010X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u0013\u001a\u0004\u0018\u00010\u0011X\u0082\u000e¢\u0006\u0002\n\u0000R\u001c\u0010\u0014\u001a\u0010\u0012\u0004\u0012\u00020\u0011\u0012\u0006\u0012\u0004\u0018\u00010\u00120\u0010X\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u0015\u001a\u00020\u0011X\u0082\u000e¢\u0006\u0002\n\u0000R\u0016\u0010\u0016\u001a\n\u0012\u0004\u0012\u00020\u0018\u0018\u00010\u0017X\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u0019\u001a\u00020\u001aX\u0082\u0004¢\u0006\u0004\n\u0002\u0010\u001b¨\u00060"}, d2 = {"Lexpo/modules/mozussd/UssdTestActivity;", "Landroid/app/Activity;", "<init>", "()V", "handler", "Landroid/os/Handler;", "executeButton", "Landroid/widget/Button;", "cancelButton", "backButton", "shareButton", "retryButton", "stateText", "Landroid/widget/TextView;", "logText", "lastRejected", "", "", "", "observedSession", "displayedResult", "renderedLog", "clearSystemBack", "Lkotlin/Function0;", "", "refresh", "expo/modules/mozussd/UssdTestActivity$refresh$1", "Lexpo/modules/mozussd/UssdTestActivity$refresh$1;", "onCreate", "savedInstanceState", "Landroid/os/Bundle;", "onResume", "onPause", "onSaveInstanceState", "outState", "onDestroy", "onBackPressed", "runTest", "renderState", "leaveTests", "dp", "", "value", "label", "size", "", "button", "action", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdTestActivity extends Activity {
    private Button backButton;
    private Button cancelButton;
    private Function0<Unit> clearSystemBack;
    private Button executeButton;
    private Map<String, ? extends Object> lastRejected;
    private TextView logText;
    private String observedSession;
    private Button retryButton;
    private Button shareButton;
    private TextView stateText;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Map<String, ? extends Object> displayedResult = MapsKt.mapOf(TuplesKt.to("state", "IDLE"));
    private String renderedLog = "";
    private final UssdTestActivity$refresh$1 refresh = new Runnable() { // from class: expo.modules.mozussd.UssdTestActivity$refresh$1
        @Override // java.lang.Runnable
        public void run() {
            Handler handler;
            UssdTestActivity.this.renderState();
            handler = UssdTestActivity.this.handler;
            handler.postDelayed(this, 1000L);
        }
    };

    @Override // android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UssdSession ussdSession = UssdSession.INSTANCE;
        Context applicationContext = getApplicationContext();
        Intrinsics.checkNotNullExpressionValue(applicationContext, "getApplicationContext(...)");
        ussdSession.restoreInterrupted(applicationContext);
        Button button = null;
        this.observedSession = savedInstanceState != null ? savedInstanceState.getString("test.session") : null;
        getWindow().setSoftInputMode(3);
        UssdTestActivity ussdTestActivity = this;
        LinearLayout linearLayout = new LinearLayout(ussdTestActivity);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(dp(20), dp(16), dp(20), dp(16));
        linearLayout.setBackgroundColor(-16777216);
        linearLayout.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnApplyWindowInsetsListener
            public final WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                WindowInsets onCreate$lambda$1;
                onCreate$lambda$1 = UssdTestActivity.onCreate$lambda$1(UssdTestActivity.this, view, windowInsets);
                return onCreate$lambda$1;
            }
        });
        PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
        long longVersionCode = Build.VERSION.SDK_INT >= 28 ? packageInfo.getLongVersionCode() : packageInfo.versionCode;
        TextView label = label("TESTES ISOLADOS", 23.0f);
        label.setTypeface(label.getTypeface(), 1);
        linearLayout.addView(label);
        linearLayout.addView(label("APK " + packageInfo.versionName + " · build " + longVersionCode, 13.0f));
        linearLayout.addView(label("Sem campos de edição. Segue a sequência sem filtros de texto e regista cada modal. O teste só começa no botão abaixo.", 13.0f));
        Button button2 = button("EXECUTAR TESTE", new Function0() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda1
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit onCreate$lambda$3;
                onCreate$lambda$3 = UssdTestActivity.onCreate$lambda$3(UssdTestActivity.this);
                return onCreate$lambda$3;
            }
        });
        this.executeButton = button2;
        if (button2 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("executeButton");
            button2 = null;
        }
        button2.setBackgroundTintList(new ColorStateList(new int[][]{new int[]{android.R.attr.state_enabled}, new int[0]}, new int[]{Color.rgb(217, 71, 71), Color.rgb(60, 36, 41)}));
        Button button3 = this.executeButton;
        if (button3 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("executeButton");
            button3 = null;
        }
        linearLayout.addView(button3);
        TextView label2 = label("Pronto para testar", 16.0f);
        this.stateText = label2;
        if (label2 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("stateText");
            label2 = null;
        }
        linearLayout.addView(label2);
        Button button4 = button("CANCELAR FLUXO", new Function0() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda2
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit onCreate$lambda$4;
                onCreate$lambda$4 = UssdTestActivity.onCreate$lambda$4(UssdTestActivity.this);
                return onCreate$lambda$4;
            }
        });
        this.cancelButton = button4;
        if (button4 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("cancelButton");
            button4 = null;
        }
        linearLayout.addView(button4);
        Button button5 = button("RELER O MODAL, SEM SALTAR ETAPAS", new Function0() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda3
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit onCreate$lambda$5;
                onCreate$lambda$5 = UssdTestActivity.onCreate$lambda$5(UssdTestActivity.this);
                return onCreate$lambda$5;
            }
        });
        this.retryButton = button5;
        if (button5 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("retryButton");
            button5 = null;
        }
        linearLayout.addView(button5);
        TextView label3 = label("Os menus e os registos aparecerão aqui.", 12.0f);
        label3.setTypeface(Typeface.MONOSPACE);
        label3.setTextColor(Color.rgb(148, 150, 159));
        this.logText = label3;
        ScrollView scrollView = new ScrollView(ussdTestActivity);
        TextView textView = this.logText;
        if (textView == null) {
            Intrinsics.throwUninitializedPropertyAccessException("logText");
            textView = null;
        }
        scrollView.addView(textView);
        linearLayout.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        Button button6 = button("PARTILHAR DIAGNÓSTICO", new Function0() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda4
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit onCreate$lambda$9;
                onCreate$lambda$9 = UssdTestActivity.onCreate$lambda$9(UssdTestActivity.this);
                return onCreate$lambda$9;
            }
        });
        this.shareButton = button6;
        if (button6 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("shareButton");
            button6 = null;
        }
        linearLayout.addView(button6);
        Button button7 = button("VOLTAR AO APLICATIVO", new Function0() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda5
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit onCreate$lambda$10;
                onCreate$lambda$10 = UssdTestActivity.onCreate$lambda$10(UssdTestActivity.this);
                return onCreate$lambda$10;
            }
        });
        this.backButton = button7;
        if (button7 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("backButton");
        } else {
            button = button7;
        }
        linearLayout.addView(button);
        setContentView(linearLayout);
        linearLayout.requestApplyInsets();
        if (Build.VERSION.SDK_INT >= 33) {
            final OnBackInvokedCallback onBackInvokedCallback = new OnBackInvokedCallback() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda6
                @Override // android.window.OnBackInvokedCallback
                public final void onBackInvoked() {
                    UssdTestActivity.this.leaveTests();
                }
            };
            final OnBackInvokedDispatcher onBackInvokedDispatcher = getOnBackInvokedDispatcher();
            Intrinsics.checkNotNullExpressionValue(onBackInvokedDispatcher, "getOnBackInvokedDispatcher(...)");
            onBackInvokedDispatcher.registerOnBackInvokedCallback(0, onBackInvokedCallback);
            this.clearSystemBack = new Function0() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda7
                @Override // kotlin.jvm.functions.Function0
                public final Object invoke() {
                    Unit onCreate$lambda$12;
                    onCreate$lambda$12 = UssdTestActivity.onCreate$lambda$12(onBackInvokedDispatcher, onBackInvokedCallback);
                    return onCreate$lambda$12;
                }
            };
        }
        renderState();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final WindowInsets onCreate$lambda$1(UssdTestActivity ussdTestActivity, View view, WindowInsets insets) {
        Intrinsics.checkNotNullParameter(view, "view");
        Intrinsics.checkNotNullParameter(insets, "insets");
        if (Build.VERSION.SDK_INT >= 30) {
            Insets insets2 = insets.getInsets(WindowInsets.Type.systemBars());
            Intrinsics.checkNotNullExpressionValue(insets2, "getInsets(...)");
            view.setPadding(ussdTestActivity.dp(20) + insets2.left, ussdTestActivity.dp(16) + insets2.top, ussdTestActivity.dp(20) + insets2.right, ussdTestActivity.dp(16) + insets2.bottom);
            return insets;
        }
        view.setPadding(ussdTestActivity.dp(20) + insets.getSystemWindowInsetLeft(), ussdTestActivity.dp(16) + insets.getSystemWindowInsetTop(), ussdTestActivity.dp(20) + insets.getSystemWindowInsetRight(), ussdTestActivity.dp(16) + insets.getSystemWindowInsetBottom());
        return insets;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onCreate$lambda$3(UssdTestActivity ussdTestActivity) {
        ussdTestActivity.runTest();
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onCreate$lambda$4(UssdTestActivity ussdTestActivity) {
        UssdSession.INSTANCE.cancel("Cancelado na tela isolada de testes");
        ussdTestActivity.renderState();
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onCreate$lambda$5(UssdTestActivity ussdTestActivity) {
        UssdSession.INSTANCE.confirm(true);
        ussdTestActivity.renderState();
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onCreate$lambda$9(UssdTestActivity ussdTestActivity) {
        Map<String, ? extends Object> map = ussdTestActivity.displayedResult;
        Intent intent = new Intent("android.intent.action.SEND");
        intent.setType("text/plain");
        intent.putExtra("android.intent.extra.TEXT", new JSONObject(map).toString(2));
        ussdTestActivity.startActivity(Intent.createChooser(intent, "Diagnóstico do teste"));
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onCreate$lambda$10(UssdTestActivity ussdTestActivity) {
        ussdTestActivity.leaveTests();
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onCreate$lambda$12(OnBackInvokedDispatcher onBackInvokedDispatcher, OnBackInvokedCallback onBackInvokedCallback) {
        onBackInvokedDispatcher.unregisterOnBackInvokedCallback(onBackInvokedCallback);
        return Unit.INSTANCE;
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        this.handler.removeCallbacks(this.refresh);
        this.handler.post(this.refresh);
    }

    @Override // android.app.Activity
    protected void onPause() {
        this.handler.removeCallbacks(this.refresh);
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onSaveInstanceState(Bundle outState) {
        Intrinsics.checkNotNullParameter(outState, "outState");
        outState.putString("test.session", this.observedSession);
        super.onSaveInstanceState(outState);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.handler.removeCallbacksAndMessages(null);
        Function0<Unit> function0 = this.clearSystemBack;
        if (function0 != null) {
            function0.invoke();
        }
        this.clearSystemBack = null;
        super.onDestroy();
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        leaveTests();
    }

    private final void runTest() {
        if (UssdSession.INSTANCE.active()) {
            return;
        }
        Button button = this.executeButton;
        Map<String, ? extends Object> map = null;
        if (button == null) {
            Intrinsics.throwUninitializedPropertyAccessException("executeButton");
            button = null;
        }
        button.setEnabled(false);
        try {
            String stringExtra = getIntent().getStringExtra("steps");
            if (stringExtra == null) {
                stringExtra = "[]";
            }
            List<UssdStep> parseSteps = MozUssdModuleKt.parseSteps(new JSONArray(stringExtra));
            UssdStorage.INSTANCE.prefs(this).edit().putBoolean("requireExpectedText", false).commit();
            UssdSession ussdSession = UssdSession.INSTANCE;
            UssdTestActivity ussdTestActivity = this;
            String stringExtra2 = getIntent().getStringExtra("code");
            if (stringExtra2 == null) {
                stringExtra2 = "";
            }
            String str = stringExtra2;
            int intExtra = getIntent().getIntExtra("slot", 0);
            String stringExtra3 = getIntent().getStringExtra("transport");
            if (stringExtra3 == null) {
                stringExtra3 = "DIALER";
            }
            Map<String, ? extends Object> start$default = UssdSession.start$default(ussdSession, ussdTestActivity, str, intExtra, parseSteps, stringExtra3, null, false, null, null, null, 992, null);
            Object obj = start$default.get("sessionId");
            String str2 = obj instanceof String ? (String) obj : null;
            if (str2 == null || StringsKt.isBlank(str2)) {
                str2 = null;
            }
            this.observedSession = str2;
            if (Intrinsics.areEqual(start$default.get("state"), "FAILED") && start$default.get("sessionId") == null) {
                map = start$default;
            }
            this.lastRejected = map;
            UssdSession.INSTANCE.diagnostic("Teste iniciado na janela Android isolada, sem campos editáveis; configuração recebida como cópia imutável");
        } catch (Exception e) {
            Pair[] pairArr = new Pair[2];
            pairArr[0] = TuplesKt.to("state", "FAILED");
            String message = e.getMessage();
            if (message == null) {
                message = e.getClass().getSimpleName();
            }
            pairArr[1] = TuplesKt.to("error", message);
            this.lastRejected = MapsKt.mapOf(pairArr);
        }
        renderState();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void renderState() {
        String str;
        String str2;
        boolean active = UssdSession.INSTANCE.active();
        Map<String, ? extends Object> snapshot = UssdSession.INSTANCE.snapshot();
        TextView textView = null;
        if (active) {
            Object obj = snapshot.get("sessionId");
            this.observedSession = obj instanceof String ? (String) obj : null;
        }
        if (!active && ((this.observedSession == null || !Intrinsics.areEqual(snapshot.get("sessionId"), this.observedSession)) && (snapshot = this.lastRejected) == null)) {
            snapshot = MapsKt.mapOf(TuplesKt.to("state", "IDLE"));
        }
        this.displayedResult = snapshot;
        Button button = this.executeButton;
        if (button == null) {
            Intrinsics.throwUninitializedPropertyAccessException("executeButton");
            button = null;
        }
        button.setEnabled(!active);
        Button button2 = this.executeButton;
        if (button2 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("executeButton");
            button2 = null;
        }
        button2.setText(active ? "TESTE EM CURSO" : "EXECUTAR TESTE");
        Button button3 = this.backButton;
        if (button3 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("backButton");
            button3 = null;
        }
        button3.setEnabled(!active);
        Button button4 = this.shareButton;
        if (button4 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("shareButton");
            button4 = null;
        }
        button4.setEnabled(!active);
        Button button5 = this.cancelButton;
        if (button5 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("cancelButton");
            button5 = null;
        }
        button5.setVisibility(active ? 0 : 8);
        Button button6 = this.retryButton;
        if (button6 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("retryButton");
            button6 = null;
        }
        button6.setVisibility(CollectionsKt.contains(SetsKt.setOf((Object[]) new String[]{"MENU_DETECTED", "PAUSED_MENU"}), snapshot.get("state")) ? 0 : 8);
        Object obj2 = snapshot.get("state");
        if (Intrinsics.areEqual(obj2, "IDLE") || obj2 == null) {
            str = "Pronto para testar";
        } else if (Intrinsics.areEqual(obj2, "DIALING")) {
            str = "A iniciar a chamada";
        } else if (Intrinsics.areEqual(obj2, "WAITING_MENU") || Intrinsics.areEqual(obj2, "MENU_DETECTED")) {
            str = "A aguardar o modal e o campo de resposta";
        } else if (Intrinsics.areEqual(obj2, "SENDING_RESPONSE")) {
            str = "A reler o campo antes de enviar";
        } else if (Intrinsics.areEqual(obj2, "WAITING_RESULT")) {
            str = "A aguardar um novo menu da operadora";
        } else if (Intrinsics.areEqual(obj2, "WAITING_CONFIRMATION")) {
            str = "A aguardar confirmação final da operadora";
        } else if (Intrinsics.areEqual(obj2, "CLOSING_MODAL")) {
            str = "Etapas enviadas; a fechar Cancelar/OK antes do resultado";
        } else if (Intrinsics.areEqual(obj2, "PAUSED_MENU") || Intrinsics.areEqual(obj2, "PAUSED_SENSITIVE")) {
            str = "Pausado por segurança";
        } else if (Intrinsics.areEqual(obj2, "COMPLETED")) {
            str = "Fluxo concluído: todas as etapas enviadas";
        } else if (Intrinsics.areEqual(obj2, "SUCCESS")) {
            str = "Operação confirmada pela operadora";
        } else if (Intrinsics.areEqual(obj2, "FAILED")) {
            str = "Teste interrompido";
        } else {
            str = Intrinsics.areEqual(obj2, "CANCELLED") ? "Teste cancelado" : "Resultado não confirmado";
        }
        TextView textView2 = this.stateText;
        if (textView2 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("stateText");
            textView2 = null;
        }
        Object obj3 = snapshot.get("stepsCompleted");
        if (obj3 == null) {
            obj3 = 0;
        }
        Object obj4 = snapshot.get("stepsTotal");
        if (obj4 == null) {
            obj4 = 0;
        }
        textView2.setText(str + " · " + obj3 + "/" + obj4 + " respostas");
        Object obj5 = snapshot.get("logs");
        List list = obj5 instanceof List ? (List) obj5 : null;
        if (list == null) {
            list = CollectionsKt.emptyList();
        }
        String[] strArr = new String[3];
        Object obj6 = snapshot.get("error");
        strArr[0] = obj6 != null ? obj6.toString() : null;
        Object obj7 = snapshot.get("response");
        if (obj7 == null || (str2 = obj7.toString()) == null || StringsKt.isBlank(str2)) {
            str2 = null;
        }
        strArr[1] = str2;
        String joinToString$default = CollectionsKt.joinToString$default(list, ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE, null, null, 0, null, null, 62, null);
        if (StringsKt.isBlank(joinToString$default)) {
            joinToString$default = null;
        }
        strArr[2] = joinToString$default;
        String joinToString$default2 = CollectionsKt.joinToString$default(CollectionsKt.listOfNotNull((Object[]) strArr), "\n\n", null, null, 0, null, null, 62, null);
        if (Intrinsics.areEqual(joinToString$default2, this.renderedLog)) {
            return;
        }
        this.renderedLog = joinToString$default2;
        TextView textView3 = this.logText;
        if (textView3 == null) {
            Intrinsics.throwUninitializedPropertyAccessException("logText");
        } else {
            textView = textView3;
        }
        String str3 = joinToString$default2;
        if (StringsKt.isBlank(str3)) {
            str3 = "Os menus e os registos aparecerão aqui.";
        }
        textView.setText(str3);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void leaveTests() {
        if (UssdSession.INSTANCE.active()) {
            Toast.makeText(this, "Cancele ou conclua o teste antes de voltar à edição", 0).show();
        } else {
            finish();
        }
    }

    private final int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }

    private final TextView label(String value, float size) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(Color.rgb(240, 240, 242));
        textView.setPadding(0, dp(6), 0, dp(6));
        textView.setTextIsSelectable(false);
        return textView;
    }

    private final Button button(String value, final Function0<Unit> action) {
        Button button = new Button(this);
        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(12.0f);
        button.setTextColor(new ColorStateList(new int[][]{new int[]{android.R.attr.state_enabled}, new int[0]}, new int[]{Color.rgb(240, 240, 242), Color.rgb(148, 150, 159)}));
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(Color.rgb(8, 8, 8));
        gradientDrawable.setCornerRadius(dp(7));
        gradientDrawable.setStroke(dp(1), Color.rgb(39, 40, 45));
        button.setBackground(gradientDrawable);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.topMargin = dp(8);
        button.setLayoutParams(layoutParams);
        button.setMinHeight(dp(46));
        button.setOnClickListener(new View.OnClickListener() { // from class: expo.modules.mozussd.UssdTestActivity$$ExternalSyntheticLambda8
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Function0.this.invoke();
            }
        });
        return button;
    }
}
