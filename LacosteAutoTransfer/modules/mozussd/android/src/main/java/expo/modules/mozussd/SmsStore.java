package expo.modules.mozussd;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

public final class SmsStore extends SQLiteOpenHelper {
    public static final Companion INSTANCE = new Companion();
    private static volatile SmsStore instance;

    private SmsStore(Context context) {
        super(context.getApplicationContext(), "sms_store.db", null, 1);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS sms(id INTEGER PRIMARY KEY, body TEXT)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    public static final class Companion {
        public final SmsStore get(Context c) {
            if (instance == null) {
                synchronized (SmsStore.class) {
                    if (instance == null) instance = new SmsStore(c);
                }
            }
            return instance;
        }
    }

    public final void recover() {}
    public final Map<String, Object> next(boolean enabled, boolean paymentEnabled) { return null; }
    public final boolean markSending(long id) { return false; }
    public final void finish(long id, SmsHttpResult result, int attempts) {}
    public final List<Map<String, Object>> history() { return Collections.emptyList(); }
    public final Object clearFinished() { return null; }
    public final String receive(String sender, String body, long sent, int sub, Integer sim, JSONObject cfg, Object remoteCfg) { return null; }
}
