package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.provider.Telephony;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

/**
 * Polling local da caixa de entrada (1s). Não consulta a API.
 * Baseline: na 1ª execução grava MAX(_id) e não processa histórico antigo.
 * Recuperação: uma passagem pelos SMS dos últimos 30 min após baseline/arranque.
 * Novos SMS: só _id > last_inbox_id (LIMIT 40, ASC) — avança last_id só até ao processado.
 */
public final class SmsInboxPoller {
    public static final SmsInboxPoller INSTANCE = new SmsInboxPoller();
    private static final Uri INBOX = Uri.parse("content://sms/inbox");
    private static final long INTERVAL_MS = 1000L; // 1s (valor anterior do SmsInboxPoller)
    private static final long RECOVERY_WINDOW_MS = 30L * 60L * 1000L;
    private final Object lock = new Object();
    private HandlerThread thread;
    private Handler handler;
    private volatile boolean running;
    private volatile boolean recoveryPassDone;

    private SmsInboxPoller() {}

    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("sms_inbox_poller", Context.MODE_PRIVATE);
    }

    public void start(Context context) {
        final Context app = context.getApplicationContext();
        synchronized (lock) {
            if (running) return;
            running = true;
            recoveryPassDone = prefs(app).getBoolean("recovery_done_session", false);
            ensureBaseline(app);
            // Nova sessão de serviço: permitir uma recuperação de 30 min
            recoveryPassDone = false;
            thread = new HandlerThread("LacosteSmsInboxPoller");
            thread.start();
            handler = new Handler(thread.getLooper());
            handler.post(new Runnable() {
                @Override public void run() {
                    try { tick(app); } catch (Throwable ignored) {}
                    if (running && handler != null) handler.postDelayed(this, INTERVAL_MS);
                }
            });
        }
    }

    public void stop() {
        synchronized (lock) {
            running = false;
            if (handler != null) handler.removeCallbacksAndMessages(null);
            if (thread != null) {
                try { thread.quitSafely(); } catch (Exception ignored) {}
                thread = null;
                handler = null;
            }
        }
    }

    private void ensureBaseline(Context app) {
        SharedPreferences p = prefs(app);
        if (p.contains("last_inbox_id") && p.getLong("last_inbox_id", 0L) > 0) return;
        Cursor c = null;
        try {
            c = app.getContentResolver().query(INBOX, new String[]{"MAX(" + Telephony.Sms._ID + ")"}, null, null, null);
            long max = 0;
            if (c != null && c.moveToFirst() && !c.isNull(0)) max = c.getLong(0);
            p.edit().putLong("last_inbox_id", max).putBoolean("baseline_set", true).apply();
            SmsSettings.INSTANCE.setInboxError(app, "");
            SmsSettings.INSTANCE.note(app, "Baseline inbox id=" + max);
        } catch (SecurityException se) {
            SmsSettings.INSTANCE.setInboxError(app, "sem permissão para ler a caixa de entrada (READ_SMS)");
        } catch (Exception e) {
            SmsSettings.INSTANCE.setInboxError(app, "erro ao ler inbox: " + e.getClass().getSimpleName());
        } finally {
            try { if (c != null) c.close(); } catch (Exception ignored) {}
        }
    }

    private void processCursor(Context app, Cursor c, long lastId, long cutoff, long[] maxProcessedOut) {
        if (c == null) return;
        JSONObject cfg = SmsSettings.INSTANCE.raw(app);
        Map<String, Object> remote = new HashMap<>();
        boolean any = false;
        try {
            while (c.moveToNext()) {
                long id = c.getLong(0);
                String sender = c.isNull(1) ? "" : c.getString(1);
                String body = c.isNull(2) ? "" : c.getString(2);
                long received = c.isNull(3) ? System.currentTimeMillis() : c.getLong(3);
                long sent = c.isNull(4) ? received : c.getLong(4);
                int sub = c.isNull(5) ? -1 : c.getInt(5);
                long smsTime = sent > 0 ? sent : received;
                if (smsTime < cutoff) continue;
                if (body == null || body.length() < 8) continue;
                String lower = body.toLowerCase();
                boolean looksPayment = lower.contains("mt") && (
                    lower.contains("recebeste") || lower.contains("recebeu") || lower.contains("recebido")
                    || lower.contains("confirmado") || lower.contains("id da trans")
                    || lower.contains("mpesa") || lower.contains("emola") || lower.contains("m-pesa")
                );
                if (!looksPayment) continue;
                // receive() dedupe por fingerprint — null se já existe
                String stored = SmsStore.INSTANCE.get(app).receive(
                    sender, body, smsTime, sub, null, cfg, remote);
                if (stored != null) any = true;
                if (id > maxProcessedOut[0]) maxProcessedOut[0] = id;
            }
            SmsSettings.INSTANCE.setInboxError(app, "");
        } finally {
            try { c.close(); } catch (Exception ignored) {}
        }
        if (any) {
            try { SmsForwarder.INSTANCE.kick(app, null); } catch (Exception ignored) {}
            try { SmsDeliveryJob.INSTANCE.schedule(app); } catch (Exception ignored) {}
        }
    }

    public void tick(Context app) {
        if (!SmsSettings.INSTANCE.enabled(app)) return;
        if (!SmsSettings.INSTANCE.readSmsPermission(app)) {
            SmsSettings.INSTANCE.setInboxError(app, "sem permissão para ler a caixa de entrada (READ_SMS)");
            return;
        }
        long lastId = prefs(app).getLong("last_inbox_id", 0L);
        long cutoff = System.currentTimeMillis() - RECOVERY_WINDOW_MS;
        long[] maxProcessed = new long[]{lastId};
        Cursor c = null;
        try {
            // 1) Só SMS novos por _id (não mistura com recuperação) — não esconde novos
            c = app.getContentResolver().query(
                INBOX,
                new String[]{Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
                    Telephony.Sms.DATE, Telephony.Sms.DATE_SENT, "sub_id"},
                Telephony.Sms._ID + ">?",
                new String[]{String.valueOf(lastId)},
                Telephony.Sms._ID + " ASC LIMIT 40"
            );
        } catch (SecurityException se) {
            SmsSettings.INSTANCE.setInboxError(app, "sem permissão para ler a caixa de entrada");
            return;
        } catch (Exception e) {
            SmsSettings.INSTANCE.setInboxError(app, "erro inbox: " + e.getClass().getSimpleName());
            return;
        }
        boolean hadNew = c != null && c.getCount() > 0;
        processCursor(app, c, lastId, cutoff, maxProcessed);

        // 2) Uma passagem de recuperação (30 min) se ainda não feita nesta sessão
        if (!hadNew && !recoveryPassDone) {
            Cursor c2 = null;
            try {
                c2 = app.getContentResolver().query(
                    INBOX,
                    new String[]{Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
                        Telephony.Sms.DATE, Telephony.Sms.DATE_SENT, "sub_id"},
                    Telephony.Sms.DATE + ">? AND " + Telephony.Sms._ID + "<=?",
                    new String[]{String.valueOf(cutoff), String.valueOf(lastId)},
                    Telephony.Sms._ID + " ASC LIMIT 40"
                );
            } catch (Exception ignored) {}
            processCursor(app, c2, lastId, cutoff, maxProcessed);
            recoveryPassDone = true;
        }

        // last_inbox_id NUNCA recua: max(anterior, maior _id visto nesta passagem)
        long nextLast = Math.max(lastId, maxProcessed[0]);
        if (nextLast != lastId) {
            prefs(app).edit().putLong("last_inbox_id", nextLast).apply();
        } else if (maxProcessed[0] < lastId) {
            // defesa: nunca gravar valor menor
            prefs(app).edit().putLong("last_inbox_id", lastId).apply();
        }
    }
}
