package com.lacoste.verification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Como o Lacoste Auto: ao arrancar ou actualizar o pacote, o app re-regista-se
 * no servidor, recupera token + associação mainMB e fica pronto a verificar SMS
 * mesmo depois de limpar cache ou reiniciar o telefone.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }
        final Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                FirebaseConfig.init(app);
                String fcm = "";
                try {
                    fcm = com.google.android.gms.tasks.Tasks.await(
                            com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken());
                } catch (Exception ignored) {}
                // Registo restaura token + mbAndroidId a partir do sistema
                VerificationApi.register(app, fcm);
                try {
                    VerificationApi.heartbeat(app, fcm);
                } catch (Exception ignored) {}
                VerificationProcessor.retryQueued(app);
            } catch (Exception ignored) {}
        }, "LCV-BootRestore").start();
    }
}
