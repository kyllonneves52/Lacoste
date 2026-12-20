package expo.modules.mozussd;

import android.app.Activity;
import android.app.KeyguardManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.TextView;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: AutomationWakeActivity.kt */
@Metadata(d1 = {"\u0000-\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\t\n\u0000\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002*\u0001\t\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0012\u0010\u000b\u001a\u00020\f2\b\u0010\r\u001a\u0004\u0018\u00010\u000eH\u0014J\b\u0010\u000f\u001a\u00020\fH\u0014R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0007X\u0082\u0004¢\u0006\u0002\n\u0000R\u0010\u0010\b\u001a\u00020\tX\u0082\u0004¢\u0006\u0004\n\u0002\u0010\n¨\u0006\u0010"}, d2 = {"Lexpo/modules/mozussd/AutomationWakeActivity;", "Landroid/app/Activity;", "<init>", "()V", "handler", "Landroid/os/Handler;", "started", "", "check", "expo/modules/mozussd/AutomationWakeActivity$check$1", "Lexpo/modules/mozussd/AutomationWakeActivity$check$1;", "onCreate", "", "savedInstanceState", "Landroid/os/Bundle;", "onDestroy", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class AutomationWakeActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final long started = SystemClock.elapsedRealtime();
    private final AutomationWakeActivity$check$1 check = new Runnable() { // from class: expo.modules.mozussd.AutomationWakeActivity$check$1
        @Override // java.lang.Runnable
        public void run() {
            Handler handler;
            long j;
            if (!UssdSession.INSTANCE.active() && !ClientesMbAgent.INSTANCE.hasWork(AutomationWakeActivity.this)) {
                long elapsedRealtime = SystemClock.elapsedRealtime();
                j = AutomationWakeActivity.this.started;
                if (elapsedRealtime - j >= 20000) {
                    AutomationWakeActivity.this.finish();
                    return;
                }
            }
            handler = AutomationWakeActivity.this.handler;
            handler.postDelayed(this, 1000L);
        }
    };

    @Override // android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setTurnScreenOn(true);
            setShowWhenLocked(true);
        } else {
            getWindow().addFlags(2621440);
        }
        getWindow().addFlags(128);
        Object systemService = getSystemService("keyguard");
        Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.KeyguardManager");
        KeyguardManager keyguardManager = (KeyguardManager) systemService;
        if (Build.VERSION.SDK_INT >= 26 && !keyguardManager.isKeyguardSecure()) {
            keyguardManager.requestDismissKeyguard(this, null);
        }
        AutomationWakeActivity automationWakeActivity = this;
        LinearLayout linearLayout = new LinearLayout(automationWakeActivity);
        linearLayout.setOrientation(1);
        linearLayout.setPadding(40, 100, 40, 40);
        linearLayout.setBackgroundColor(-16777216);
        TextView textView = new TextView(automationWakeActivity);
        textView.setTextSize(22.0f);
        textView.setTextColor(Color.rgb(240, 240, 242));
        textView.setText(getIntent().getBooleanExtra("receipt", false) ? "Recibo ClientesMB disponível" : getIntent().getBooleanExtra("webhook", false) ? "Pedido USSD recebido" : "SMS recebido");
        linearLayout.addView(textView);
        TextView textView2 = new TextView(automationWakeActivity);
        textView2.setTextSize(16.0f);
        textView2.setTextColor(Color.rgb(148, 150, 159));
        textView2.setText("A automação está ativa. Se o telefone estiver protegido, desbloqueie para executar USSD. O envio de SMS usa a ligação de dados.");
        textView2.setPadding(0, 24, 0, 0);
        linearLayout.addView(textView2);
        setContentView(linearLayout);
        this.handler.post(this.check);
    }

    @Override // android.app.Activity
    protected void onDestroy() {
        this.handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
