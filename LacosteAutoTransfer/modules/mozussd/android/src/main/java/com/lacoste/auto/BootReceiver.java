package com.lacoste.auto;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import expo.modules.mozussd.MozUssdFacade;

/** Restarts the configured Lacoste order and SMS agents after reboot/update. */
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        try {
            Class<?> poller = Class.forName("expo.modules.mozussd.SmsInboxPoller");
            Object inst = poller.getField("INSTANCE").get(null);
            poller.getMethod("start", Context.class).invoke(inst, context.getApplicationContext());
        } catch (Throwable ignored) {}
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) return;
        try { MozUssdFacade.boot(context.getApplicationContext()); } catch (Throwable ignored) {}
    }
}
