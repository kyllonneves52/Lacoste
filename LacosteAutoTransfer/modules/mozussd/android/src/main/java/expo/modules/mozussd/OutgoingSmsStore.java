package expo.modules.mozussd;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class OutgoingSmsStore extends SQLiteOpenHelper {
    public static final Companion INSTANCE = new Companion();
    private static volatile OutgoingSmsStore instance;

    private OutgoingSmsStore(Context context) {
        super(context.getApplicationContext(), "outgoing_sms.db", null, 1);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS jobs(id INTEGER PRIMARY KEY, status TEXT)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    public static final class Companion {
        public final OutgoingSmsStore get(Context c) {
            if (instance == null) {
                synchronized (OutgoingSmsStore.class) {
                    if (instance == null) instance = new OutgoingSmsStore(c);
                }
            }
            return instance;
        }
        public final void schedule(Context c) { /* no-op */ }
    }

    public final boolean sending() { return false; }
    public final void defer(JSONObject job, String message, boolean force) {}
    public final void callback(long id, String token, int attempt, int result) {}
    public final List<JSONObject> rows(String sql, String[] args) { return Collections.emptyList(); }
    public final JSONArray known(long owner) { return new JSONArray(); }
    public final Map<String, Object> counts(long owner) { return Collections.emptyMap(); }
}
