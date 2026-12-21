package expo.modules.mozussd;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class OutgoingSmsStore extends SQLiteOpenHelper {
    public static final Companion INSTANCE = new Companion();
    private static volatile OutgoingSmsStore instance;

    private OutgoingSmsStore(Context context) {
        super(context.getApplicationContext(), "outgoing_sms.db", null, 2);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS jobs(id INTEGER PRIMARY KEY, owner INTEGER, numero TEXT, mensagem TEXT, message_hash TEXT, claim_token TEXT, sim INTEGER, tipo TEXT, status TEXT, attempts INTEGER DEFAULT 0)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) { onCreate(db); }
    @Override public void onConfigure(SQLiteDatabase db) { db.enableWriteAheadLogging(); }

    public static final class Companion {
        public final OutgoingSmsStore get(Context c) {
            if (instance == null) {
                synchronized (OutgoingSmsStore.class) {
                    if (instance == null) instance = new OutgoingSmsStore(c);
                }
            }
            return instance;
        }
    }

    public final boolean sending() {
        try {
            return getReadableDatabase().rawQuery(
                "SELECT 1 FROM jobs WHERE status='SENDING' LIMIT 1", null).moveToFirst();
        } catch (Exception e) { return false; }
    }

    public final void defer(JSONObject job, String message, boolean force) {}
    public final void callback(long id, String token, int attempt, int result) {}
    public final List<JSONObject> rows(String sql, String[] args) { return Collections.emptyList(); }
    public final JSONArray known(long owner) { return new JSONArray(); }
    public final Map<String, Object> counts(long owner) { return new HashMap<>(); }
}
