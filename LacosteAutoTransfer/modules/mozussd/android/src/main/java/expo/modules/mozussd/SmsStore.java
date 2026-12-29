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
        super(context.getApplicationContext(), "sms_store.db", null, 3);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sms(id TEXT PRIMARY KEY,fingerprint TEXT UNIQUE NOT NULL,sender TEXT NOT NULL,body TEXT NOT NULL,received_at INTEGER NOT NULL,sent_at INTEGER NOT NULL,sim INTEGER,subscription_id INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS deliveries(id INTEGER PRIMARY KEY AUTOINCREMENT,sms_id TEXT NOT NULL,channel TEXT NOT NULL,url TEXT NOT NULL,key_sealed TEXT,status TEXT NOT NULL,attempts INTEGER DEFAULT 0,next_at INTEGER DEFAULT 0)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) { onCreate(db); }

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
                // O endpoint real da API é POST /api/recibo e autentica com o
                // token individual devolvido por /v1/device/sms/register.
                // O endpoint /devices/{id}/sms não existe nesta API.
                String url = config == null ? "" : config.optString("url", "").trim();
                if (url.isEmpty() && remote != null) {
                    Object base = remote.get("baseUrl");
                    if (base != null) url = String.valueOf(base).replaceAll("/$", "") + "/api/recibo";
                }
                String key = config == null ? "" : config.optString("encryptedKey", "");
                if (!url.isEmpty() && !key.isEmpty()) {
                    insertDelivery(db, id, "pagamento", url, key);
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
            getWritableDatabase().execSQL(
                "UPDATE deliveries SET status=?, attempts=?, next_at=? WHERE id=?",
                new Object[]{status, attempts, nextAt, id});
        } catch (Exception ignored) {}
    }

    public final List<Map<String, Object>> history() {
        List<Map<String, Object>> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
            "SELECT id,sender,body,received_at,sent_at,sim FROM sms ORDER BY received_at DESC LIMIT 100", null)) {
            while (c.moveToNext()) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", c.getString(0));
                m.put("sender", c.getString(1));
                m.put("body", c.getString(2));
                m.put("receivedAt", c.getLong(3));
                m.put("sentAt", c.getLong(4));
                m.put("sim", c.isNull(5) ? null : c.getInt(5));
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
