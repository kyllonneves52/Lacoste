package com.lacoste.auto;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import org.json.JSONObject;

/**
 * Auto-envio antes da hora de expiração dos MB.
 * - 20 min antes: regista aviso no log
 * - 3 min antes: se enabled, pede transferência (saldo-10MB) via UssdTransferManager
 */
public final class AutoSendScheduler {
    private static final String TAG = "AutoSend";
    private static long lastWarnAt = 0;
    private static long lastSendAt = 0;

    private AutoSendScheduler() {}

    public static void tick(Context ctx) {
        try {
            SharedPreferences remote = ctx.getSharedPreferences("mozussd_remote", Context.MODE_PRIVATE);
            // settings also from Prefs device - app_settings synced is server-side; local mirror:
            SharedPreferences app = ctx.getSharedPreferences("lacoste_app", Context.MODE_PRIVATE);
            boolean enabled = app.getBoolean("auto_send_enabled", false);
            String hour = app.getString("auto_send_hour", "17:00");
            String dest = app.getString("auto_send_dest", "");
            int keep = app.getInt("auto_send_keep_mb", 10);
            if (!enabled || dest.length() < 9) return;

            String[] parts = hour.split(":");
            int h = Integer.parseInt(parts[0].trim());
            int m = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 0;
            java.util.Calendar cal = java.util.Calendar.getInstance();
            int nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE);
            int target = h * 60 + m;
            int diff = target - nowMin; // minutes until expiry hour
            if (diff < 0) return;

            long now = System.currentTimeMillis();
            if (diff <= 20 && diff > 3) {
                if (now - lastWarnAt > 60_000L) {
                    lastWarnAt = now;
                    AppLog.add(ctx, TAG, "Aviso: faltam " + diff + " min para " + hour + " — prepare saldo MB.");
                }
            }
            if (diff <= 3 && diff >= 0) {
                if (now - lastSendAt < 120_000L) return;
                lastSendAt = now;
                int sim = Prefs.getSimAtivo(ctx);
                long saldo = Prefs.getSaldo(ctx, sim);
                if (saldo <= keep) {
                    AppLog.add(ctx, TAG, "Auto-envio cancelado: saldo " + saldo + "MB <= keep " + keep + "MB");
                    return;
                }
                int enviar = (int) Math.min(saldo - keep, 10240);
                if (enviar < 100) {
                    AppLog.add(ctx, TAG, "Auto-envio cancelado: quantidade " + enviar + "MB < 100");
                    return;
                }
                AppLog.add(ctx, TAG, "Auto-envio: " + enviar + "MB → " + dest + " (SIM " + sim + ")");
                UssdTransferManager.transferir(ctx, enviar, dest, new UssdTransferManager.ResultadoCallback() {
                    @Override public void onSucesso(int s, int saldoRestanteMB) {
                        AppLog.add(ctx, TAG, "Auto-envio OK via SIM " + s + " saldoRestante=" + saldoRestanteMB);
                    }
                    @Override public void onErro(String motivo) {
                        AppLog.add(ctx, TAG, "Auto-envio falhou: " + motivo);
                    }
                    @Override public void onFalhaSaldoInsuficiente(String detalhes) {
                        AppLog.add(ctx, TAG, "Auto-envio saldo insuficiente: " + detalhes);
                    }
                });
            }
        } catch (Throwable t) {
            Log.w(TAG, "tick: " + t.getMessage());
        }
    }
}
