package com.lacoste.auto;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/** Periodically wakes the single order processor. It never reads or executes queue items itself. */
public final class PollingService {
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static volatile boolean running = false;
    private static Runnable runnable;

    private PollingService() {}

    public static synchronized void iniciar(final Context context) {
        if (!Prefs.hasCapability(context, "transfer")) {
            parar();
            AppLog.add(context.getApplicationContext(), "Polling", "Polling de pedidos NÃO iniciado — sem capability transfer");
            return;
        }
        if (running) return;
        running = true;
        final Context app = context.getApplicationContext();
        runnable = new Runnable() {
            @Override public void run() {
                if (!running) return;
                try {
                    Intent i = new Intent(app, MonitorService.class);
                    i.setAction(MonitorService.ACTION_WAKE);
                    if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(i);
                    else app.startService(i);
                } catch (Exception e) {
                    AppLog.add(app, "Polling", "Falha ao acordar processador: " + e.getMessage());
                }
                handler.postDelayed(this, 15000L); // 15s sem spam; WAKE ainda vem do FCM/Monitor
            }
        };
        handler.post(runnable);
        AppLog.add(app, "Polling", "Polling de pedidos ativo; MonitorService é o único consumidor da fila.");
    }

    public static synchronized void parar() {
        running = false;
        if (runnable != null) handler.removeCallbacks(runnable);
        runnable = null;
    }
}
