package expo.modules.mozussd;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.json.JSONObject;

public final class SmsStore extends SQLiteOpenHelper {
    public static final Companion INSTANCE = new Companion();
    private static volatile SmsStore instance;

    private SmsStore(Context context) {
        super(context.getApplicationContext(), "sms_store.db", null, 4);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sms(id TEXT PRIMARY KEY,fingerprint TEXT UNIQUE NOT NULL,sender TEXT NOT NULL,body TEXT NOT NULL,received_at INTEGER NOT NULL,sent_at INTEGER NOT NULL,sim INTEGER,subscription_id INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS deliveries(id INTEGER PRIMARY KEY AUTOINCREMENT,sms_id TEXT NOT NULL,channel TEXT NOT NULL,url TEXT NOT NULL,key_sealed TEXT,status TEXT NOT NULL,attempts INTEGER DEFAULT 0,next_at INTEGER DEFAULT 0,last_error TEXT,last_http INTEGER)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {
        if (o < 4) {
            try { db.execSQL("ALTER TABLE deliveries ADD COLUMN last_error TEXT"); } catch (Exception ignored) {}
            try { db.execSQL("ALTER TABLE deliveries ADD COLUMN last_http INTEGER"); } catch (Exception ignored) {}
        }
        onCreate(db);
    }

    public static final class Companion {
        public final SmsStore get(Context context) {
            if (instance == null) {
                synchronized (SmsStore.class) {
                    if (instance == null) instance = new SmsStore(context);
                }
            }
            return instance;
        }
    }

    public final synchronized String receive(String sender, String body, long sentAt, int subscription, Integer sim, JSONObject config, Map<String, ? extends Object> remote) {
        if (sender == null) sender = "";
        if (body == null) body = "";
        long now = System.currentTimeMillis();
        String fp = SmsDeliveryPolicy.INSTANCE.fingerprint(sender, subscription, sentAt, body);
        String id = UUID.randomUUID().toString();
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("id", id);
            cv.put("fingerprint", fp);
            cv.put("sender", sender);
            cv.put("body", body);
            cv.put("received_at", now);
            cv.put("sent_at", sentAt);
            if (sim != null) cv.put("sim", sim);
            cv.put("subscription_id", subscription);
            try {
                db.insertOrThrow("sms", null, cv);
            } catch (Exception e) {
                return null; // duplicate fingerprint
            }
            boolean payments = config != null && config.optBoolean("paymentEnabled", false);
            // O URL configurado para pagamentos aponta a /api/recibo; não enviar
            // também o payload genérico {texto} para esse mesmo endpoint.
            boolean receipts = config != null && config.optBoolean("enabled", false) && !payments;
            if (receipts) {
                String url = config.optString("url", SmsDeliveryPolicy.DEFAULT_URL);
                String key = config.optString("encryptedKey", "");
                insertDelivery(db, id, "recibo", url, key);
            }
            if (payments) {
                // Sempre cria delivery na outbox. URL default se vazia.
                // Token vazio: marca FAILED com erro claro (não perde o SMS local).
                String url = config == null ? "" : config.optString("url", "").trim();
                if (url.isEmpty() && remote != null) {
                    Object base = remote.get("baseUrl");
                    if (base != null) url = String.valueOf(base).replaceAll("/$", "") + "/api/recibo";
                }
                if (url.isEmpty()) url = SmsDeliveryPolicy.DEFAULT_URL;
                String key = config == null ? "" : config.optString("encryptedKey", "");
                insertDelivery(db, id, "pagamento", url, key);
                if (key == null || key.isEmpty()) {
                    try {
                        db.execSQL(
                            "UPDATE deliveries SET status='FAILED', last_error=? WHERE sms_id=? AND status='PENDING'",
                            new Object[]{"Token SMS em falta. Guarda o token no ecrã SMS.", id});
                    } catch (Exception ignored) {}
                }
            }
            return id;
        } catch (Exception e) {
            return null;
        }
    }

    private void insertDelivery(SQLiteDatabase db, String smsId, String channel, String url, String key) {
        ContentValues cv = new ContentValues();
        cv.put("sms_id", smsId);
        cv.put("channel", channel);
        cv.put("url", url);
        cv.put("key_sealed", key == null ? "" : key);
        cv.put("status", "PENDING");
        cv.put("attempts", 0);
        cv.put("next_at", System.currentTimeMillis());
        db.insert("deliveries", null, cv);
    }

    /** Reabre deliveries FAILED por token/config em falta (após guardar token). */
    public final int requeueFailedToken() {
        try {
            return getWritableDatabase().compileStatement(
                "UPDATE deliveries SET status='PENDING', attempts=0, next_at=0, last_error=NULL WHERE status='FAILED' AND (last_error LIKE '%Token%' OR last_error LIKE '%token%' OR last_error LIKE '%401%' OR last_error LIKE '%403%')"
            ).executeUpdateDelete();
        } catch (Exception e) {
            try {
                getWritableDatabase().execSQL(
                    "UPDATE deliveries SET status='PENDING', attempts=0, next_at=0 WHERE status='FAILED'");
                return -1;
            } catch (Exception ignored) { return 0; }
        }
    }

    public final void recover() {
        try {
            getWritableDatabase().execSQL("UPDATE deliveries SET status='PENDING', next_at=0 WHERE status='SENDING'");
        } catch (Exception ignored) {}
    }

    public final Map<String, Object> next(boolean receipts, boolean payments) {
        String r = receipts ? "1" : "0";
        String p = payments ? "1" : "0";
        long now = System.currentTimeMillis();
        try (Cursor c = getReadableDatabase().rawQuery(
            "SELECT d.id,d.sms_id,d.channel,d.url,d.key_sealed,d.attempts,s.body,s.sender,s.received_at,s.sent_at,s.sim FROM deliveries d JOIN sms s ON s.id=d.sms_id WHERE d.status IN ('PENDING','RETRY') AND d.next_at<=? AND ((d.channel='recibo' AND ?='1') OR (d.channel='pagamento' AND ?='1')) ORDER BY d.id LIMIT 1",
            new String[]{String.valueOf(now), r, p})) {
            if (!c.moveToFirst()) return null;
            Map<String, Object> m = new HashMap<>();
            m.put("id", c.getLong(0));
            m.put("sms_id", c.getString(1));
            m.put("channel", c.getString(2));
            m.put("url", c.getString(3));
            m.put("key", c.getString(4));
            m.put("attempts", c.getInt(5));
            m.put("body", c.getString(6));
            m.put("sender", c.getString(7));
            m.put("received_at", c.getLong(8));
            m.put("sent_at", c.getLong(9));
            m.put("sim", c.isNull(10) ? null : c.getInt(10));
            return m;
        } catch (Exception e) {
            return null;
        }
    }

    public final boolean markSending(long id) {
        try {
            getWritableDatabase().execSQL("UPDATE deliveries SET status='SENDING' WHERE id=?", new Object[]{id});
            return true;
        } catch (Exception e) { return false; }
    }

    public final void finish(long id, SmsHttpResult result, int attempts) {
        try {
            String status = result != null ? result.getStatus() : "FAILED";
            long nextAt = System.currentTimeMillis();
            // Máximo 12 tentativas (~backoff até 15 min). Depois marca FAILED e desiste.
            final int MAX_ATTEMPTS = 12;
            if (("RETRY".equals(status) || "UNCERTAIN".equals(status)) && attempts < MAX_ATTEMPTS) {
                nextAt += OutgoingSmsPolicy.INSTANCE.backoffMs(attempts);
                status = "RETRY";
            } else if ("RETRY".equals(status) || "UNCERTAIN".equals(status)) {
                status = "FAILED";
            }
            String err = result != null ? (result.getDetail() != null ? result.getDetail() : result.getResponse()) : "FAILED";
            Integer http = result != null ? result.getHttp() : null;
            getWritableDatabase().execSQL(
                "UPDATE deliveries SET status=?, attempts=?, next_at=?, last_error=?, last_http=? WHERE id=?",
                new Object[]{status, attempts, nextAt, err, http, id});
        } catch (Exception ignored) {}
    }

    public final List<Map<String, Object>> history() {
        List<Map<String, Object>> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
            "SELECT s.id,s.sender,s.body,s.received_at,s.sent_at,s.sim," +
            " (SELECT d.status FROM deliveries d WHERE d.sms_id=s.id ORDER BY d.id DESC LIMIT 1)," +
            " (SELECT d.attempts FROM deliveries d WHERE d.sms_id=s.id ORDER BY d.id DESC LIMIT 1)," +
            " (SELECT d.last_error FROM deliveries d WHERE d.sms_id=s.id ORDER BY d.id DESC LIMIT 1)," +
            " (SELECT d.last_http FROM deliveries d WHERE d.sms_id=s.id ORDER BY d.id DESC LIMIT 1)" +
            " FROM sms s ORDER BY s.received_at DESC LIMIT 100", null)) {
            while (c.moveToNext()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", c.getString(0));
                m.put("sender", c.getString(1));
                m.put("body", c.getString(2));
                m.put("receivedAt", c.getLong(3));
                m.put("sentAt", c.getLong(4));
                m.put("sim", c.isNull(5) ? null : c.getInt(5));
                String st = c.isNull(6) ? "LOCAL" : c.getString(6);
                m.put("deliveryStatus", st);
                m.put("status", st); // alias for UI
                m.put("attempts", c.isNull(7) ? 0 : c.getInt(7));
                m.put("lastError", c.isNull(8) ? "" : c.getString(8));
                m.put("lastHttp", c.isNull(9) ? null : c.getInt(9));
                out.add(m);
            }
        } catch (Exception ignored) {}
        return out;
    }

    public final Object clearFinished() {
        try {
            getWritableDatabase().execSQL("DELETE FROM deliveries WHERE status IN ('SENT','FAILED')");
        } catch (Exception ignored) {}
        return null;
    }
}
