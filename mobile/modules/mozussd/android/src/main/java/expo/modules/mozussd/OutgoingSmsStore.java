package expo.modules.mozussd;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import expo.modules.interfaces.permissions.PermissionsResponse;
import expo.modules.kotlin.activityresult.DataPersistorKt;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.io.CloseableKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: OutgoingSmsStore.kt */
@Metadata(d1 = {"\u0000d\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\b\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u0011\n\u0002\b\u0003\n\u0002\u0010\t\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0010\u000b\n\u0002\b\u0011\n\u0002\u0010$\n\u0002\u0010\u0000\n\u0002\b\u0004\u0018\u0000 72\u00020\u0001:\u00017B\u0011\b\u0002\u0012\u0006\u0010\u0002\u001a\u00020\u0003¢\u0006\u0004\b\u0004\u0010\u0005J\u0010\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\tH\u0016J\u0010\u0010\n\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\tH\u0016J \u0010\u000b\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\t2\u0006\u0010\f\u001a\u00020\r2\u0006\u0010\u000e\u001a\u00020\rH\u0016J+\u0010\u000f\u001a\b\u0012\u0004\u0012\u00020\u00110\u00102\u0006\u0010\u0012\u001a\u00020\u00132\u000e\b\u0002\u0010\u0014\u001a\b\u0012\u0004\u0012\u00020\u00130\u0015H\u0002¢\u0006\u0002\u0010\u0016J\u0016\u0010\u0017\u001a\u00020\u00072\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001a\u001a\u00020\u0011J\u000e\u0010\u001b\u001a\u00020\u001c2\u0006\u0010\u0018\u001a\u00020\u0019J\u0014\u0010\u001d\u001a\b\u0012\u0004\u0012\u00020\u00110\u00102\u0006\u0010\u0018\u001a\u00020\u0019J\u0018\u0010\u001e\u001a\u0004\u0018\u00010\u00112\u0006\u0010\u0018\u001a\u00020\u00192\u0006\u0010\u001f\u001a\u00020\u0019J\u0006\u0010 \u001a\u00020!J\u001e\u0010\"\u001a\u00020\u00132\u0006\u0010#\u001a\u00020\u00112\u0006\u0010$\u001a\u00020\r2\u0006\u0010\u001f\u001a\u00020\u0019J&\u0010%\u001a\u00020\u00072\u0006\u0010&\u001a\u00020\u00192\u0006\u0010'\u001a\u00020\u00132\u0006\u0010(\u001a\u00020\r2\u0006\u0010)\u001a\u00020\rJ \u0010*\u001a\u00020\u00072\u0006\u0010#\u001a\u00020\u00112\u0006\u0010+\u001a\u00020\u00132\b\b\u0002\u0010,\u001a\u00020!J\u000e\u0010-\u001a\u00020\u00072\u0006\u0010\u001f\u001a\u00020\u0019J\u000e\u0010.\u001a\u00020\u001c2\u0006\u0010#\u001a\u00020\u0011J\u0016\u0010/\u001a\u00020\u00072\u0006\u0010&\u001a\u00020\u00192\u0006\u00100\u001a\u00020!J\u000e\u00101\u001a\u00020\u00072\u0006\u0010&\u001a\u00020\u0019J\"\u00102\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u0013\u0012\u0006\u0012\u0004\u0018\u000104030\u00102\u0006\u0010\u0018\u001a\u00020\u0019J\"\u00105\u001a\u0016\u0012\f\u0012\n 6*\u0004\u0018\u00010\u00130\u0013\u0012\u0004\u0012\u00020\u0019032\u0006\u0010\u0018\u001a\u00020\u0019¨\u00068"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsStore;", "Landroid/database/sqlite/SQLiteOpenHelper;", "c", "Landroid/content/Context;", "<init>", "(Landroid/content/Context;)V", "onConfigure", "", "db", "Landroid/database/sqlite/SQLiteDatabase;", "onCreate", "onUpgrade", "oldVersion", "", "newVersion", "rows", "", "Lorg/json/JSONObject;", "sql", "", "args", "", "(Ljava/lang/String;[Ljava/lang/String;)Ljava/util/List;", "add", "owner", "", "input", "known", "Lorg/json/JSONArray;", "reports", "ready", "now", "sending", "", "begin", "job", "total", "callback", "id", "attempt", "index", "result", "defer", "error", "preflight", DataPersistorKt.EXPIRE_KEY, "proof", "reported", "sent", "cancel", "history", "", "", "counts", "kotlin.jvm.PlatformType", "Companion", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class OutgoingSmsStore extends SQLiteOpenHelper {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    private static volatile OutgoingSmsStore instance;

    public /* synthetic */ OutgoingSmsStore(Context context, DefaultConstructorMarker defaultConstructorMarker) {
        this(context);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Intrinsics.checkNotNullParameter(db, "db");
    }

    private OutgoingSmsStore(Context context) {
        super(context, "vendaauto-outgoing-sms.db", (SQLiteDatabase.CursorFactory) null, 1);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onConfigure(SQLiteDatabase db) {
        Intrinsics.checkNotNullParameter(db, "db");
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onCreate(SQLiteDatabase db) {
        Intrinsics.checkNotNullParameter(db, "db");
        db.execSQL("CREATE TABLE jobs(id INTEGER PRIMARY KEY,owner INTEGER NOT NULL,numero TEXT NOT NULL,mensagem TEXT NOT NULL,message_hash TEXT NOT NULL,claim_token TEXT NOT NULL,sim INTEGER NOT NULL,tipo TEXT NOT NULL,status TEXT NOT NULL DEFAULT 'READY',attempts INTEGER NOT NULL DEFAULT 0,next_at INTEGER NOT NULL DEFAULT 0,active_attempt TEXT,attempt_started INTEGER NOT NULL DEFAULT 0,error TEXT NOT NULL DEFAULT '',report_pending INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE attempts(id TEXT PRIMARY KEY,job_id INTEGER NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,total INTEGER NOT NULL,started INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE parts(attempt_id TEXT NOT NULL REFERENCES attempts(id) ON DELETE CASCADE,part_index INTEGER NOT NULL,result INTEGER,PRIMARY KEY(attempt_id,part_index))");
    }

    private final List<JSONObject> rows(String sql, String[] args) {
        Cursor rawQuery = getReadableDatabase().rawQuery(sql, args);
        try {
            Cursor cursor = rawQuery;
            List createListBuilder = CollectionsKt.createListBuilder();
            while (cursor.moveToNext()) {
                JSONObject jSONObject = new JSONObject();
                int columnCount = cursor.getColumnCount();
                for (int i = 0; i < columnCount; i++) {
                    String columnName = cursor.getColumnName(i);
                    int type = cursor.getType(i);
                    jSONObject.put(columnName, type != 0 ? type != 1 ? cursor.getString(i) : Long.valueOf(cursor.getLong(i)) : JSONObject.NULL);
                }
                createListBuilder.add(jSONObject);
            }
            List<JSONObject> build = CollectionsKt.build(createListBuilder);
            CloseableKt.closeFinally(rawQuery, null);
            return build;
        } finally {
        }
    }

    static /* synthetic */ List rows$default(OutgoingSmsStore outgoingSmsStore, String str, String[] strArr, int i, Object obj) {
        if ((i & 2) != 0) {
            strArr = new String[0];
        }
        return outgoingSmsStore.rows(str, strArr);
    }

    public final synchronized void add(long owner, JSONObject input) {
        Intrinsics.checkNotNullParameter(input, "input");
        if (input.getLong("revendedor_id") == owner) {
            OutgoingSmsPolicy outgoingSmsPolicy = OutgoingSmsPolicy.INSTANCE;
            String string = input.getString("numero");
            Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
            if (outgoingSmsPolicy.number(string)) {
                int length = input.getString("mensagem").length();
                if (1 <= length && length < 8001) {
                    OutgoingSmsPolicy outgoingSmsPolicy2 = OutgoingSmsPolicy.INSTANCE;
                    String string2 = input.getString("mensagem");
                    Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
                    if (Intrinsics.areEqual(outgoingSmsPolicy2.hash(string2), input.getString("message_hash"))) {
                        JSONObject jSONObject = (JSONObject) CollectionsKt.firstOrNull((List) rows("SELECT * FROM jobs WHERE id=?", new String[]{String.valueOf(input.getLong("sms_id"))}));
                        if (jSONObject == null) {
                            getWritableDatabase().execSQL("INSERT INTO jobs(id,owner,numero,mensagem,message_hash,claim_token,sim,tipo) VALUES(?,?,?,?,?,?,?,?)", new Object[]{Long.valueOf(input.getLong("sms_id")), Long.valueOf(owner), input.getString("numero"), input.getString("mensagem"), input.getString("message_hash"), input.getString("claim_token"), Integer.valueOf(input.getInt("sim")), input.getString("tipo")});
                            return;
                        } else {
                            if (jSONObject.getLong("owner") != owner || !Intrinsics.areEqual(jSONObject.getString("message_hash"), input.getString("message_hash")) || !Intrinsics.areEqual(jSONObject.getString("claim_token"), input.getString("claim_token")) || !Intrinsics.areEqual(jSONObject.getString("numero"), input.getString("numero")) || jSONObject.getInt("sim") != input.getInt("sim")) {
                                throw new IllegalArgumentException("Identidade SMS alterada".toString());
                            }
                            return;
                        }
                    }
                }
                throw new IllegalArgumentException("Texto do SMS diferente do servidor".toString());
            }
        }
        throw new IllegalArgumentException("SMS de outra conta ou destino inválido".toString());
    }

    public final JSONArray known(long owner) {
        List<JSONObject> rows = rows("SELECT id FROM jobs WHERE owner=? AND status NOT IN ('ACKED','CANCELLED') ORDER BY id LIMIT 100", new String[]{String.valueOf(owner)});
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(rows, 10));
        Iterator<T> it = rows.iterator();
        while (it.hasNext()) {
            arrayList.add(Long.valueOf(((JSONObject) it.next()).getLong("id")));
        }
        return new JSONArray((Collection) arrayList);
    }

    public final List<JSONObject> reports(long owner) {
        return rows("SELECT * FROM jobs WHERE owner=? AND report_pending=1 ORDER BY CASE WHEN status='SENT' THEN 0 ELSE 1 END,id LIMIT 5", new String[]{String.valueOf(owner)});
    }

    public final JSONObject ready(long owner, long now) {
        return (JSONObject) CollectionsKt.firstOrNull((List) rows("SELECT * FROM jobs WHERE owner=? AND status IN ('READY','RETRY') AND next_at<=? ORDER BY CASE WHEN tipo='RECIBO' THEN 0 WHEN tipo='LEMBRETE' THEN 1 ELSE 2 END,id LIMIT 1", new String[]{String.valueOf(owner), String.valueOf(now)}));
    }

    public final boolean sending() {
        return !rows$default(this, "SELECT id FROM jobs WHERE status='SENDING' LIMIT 1", null, 2, null).isEmpty();
    }

    public final synchronized String begin(JSONObject job, int total, long now) {
        String uuid;
        Intrinsics.checkNotNullParameter(job, "job");
        JSONObject jSONObject = (JSONObject) CollectionsKt.firstOrNull((List) rows("SELECT status FROM jobs WHERE id=?", new String[]{String.valueOf(job.getLong("id"))}));
        if (!CollectionsKt.contains(CollectionsKt.listOf((Object[]) new String[]{"READY", "RETRY"}), jSONObject != null ? jSONObject.optString(PermissionsResponse.STATUS_KEY) : null)) {
            throw new IllegalStateException("Este SMS já está a enviar ou foi confirmado.".toString());
        }
        uuid = UUID.randomUUID().toString();
        Intrinsics.checkNotNullExpressionValue(uuid, "toString(...)");
        SQLiteDatabase writableDatabase = getWritableDatabase();
        writableDatabase.beginTransaction();
        try {
            writableDatabase.execSQL("INSERT INTO attempts(id,job_id,total,started) VALUES(?,?,?,?)", new Object[]{uuid, Long.valueOf(job.getLong("id")), Integer.valueOf(total), Long.valueOf(now)});
            for (int i = 0; i < total; i++) {
                writableDatabase.execSQL("INSERT INTO parts(attempt_id,part_index) VALUES(?,?)", new Object[]{uuid, Integer.valueOf(i)});
            }
            writableDatabase.execSQL("UPDATE jobs SET status='SENDING',active_attempt=?,attempt_started=?,attempts=attempts+1,error='',report_pending=0 WHERE id=? AND status IN ('READY','RETRY')", new Object[]{uuid, Long.valueOf(now), Long.valueOf(job.getLong("id"))});
            writableDatabase.setTransactionSuccessful();
        } finally {
            writableDatabase.endTransaction();
        }
        return uuid;
    }

    public final synchronized void callback(long id, String attempt, int index, int result) {
        Intrinsics.checkNotNullParameter(attempt, "attempt");
        SQLiteDatabase writableDatabase = getWritableDatabase();
        writableDatabase.beginTransaction();
        try {
            JSONObject jSONObject = (JSONObject) CollectionsKt.firstOrNull((List) rows("SELECT * FROM attempts WHERE id=? AND job_id=?", new String[]{attempt, String.valueOf(id)}));
            if (jSONObject == null) {
                return;
            }
            if (index < 0 || index >= jSONObject.getInt("total")) {
                return;
            }
            writableDatabase.execSQL("UPDATE parts SET result=? WHERE attempt_id=? AND part_index=? AND (result IS NULL OR result<>-1)", new Object[]{Integer.valueOf(result), attempt, Integer.valueOf(index)});
            List<JSONObject> rows = rows("SELECT result FROM parts WHERE attempt_id=? ORDER BY part_index", new String[]{attempt});
            ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(rows, 10));
            for (JSONObject jSONObject2 : rows) {
                arrayList.add(jSONObject2.isNull("result") ? null : Integer.valueOf(jSONObject2.getInt("result")));
            }
            ArrayList arrayList2 = arrayList;
            JSONObject jSONObject3 = (JSONObject) CollectionsKt.first((List) rows("SELECT * FROM jobs WHERE id=?", new String[]{String.valueOf(id)}));
            if (OutgoingSmsPolicy.INSTANCE.complete(arrayList2)) {
                writableDatabase.execSQL("UPDATE jobs SET status='SENT',active_attempt=?,error='',report_pending=1 WHERE id=? AND status<>'ACKED'", new Object[]{attempt, Long.valueOf(id)});
            } else if (OutgoingSmsPolicy.INSTANCE.failed(arrayList2) && Intrinsics.areEqual(jSONObject3.optString("active_attempt"), attempt) && Intrinsics.areEqual(jSONObject3.optString(PermissionsResponse.STATUS_KEY), "SENDING")) {
                ArrayList arrayList3 = new ArrayList();
                for (Object obj : arrayList2) {
                    Integer num = (Integer) obj;
                    if (num != null && num.intValue() == -1) {
                    }
                    arrayList3.add(obj);
                }
                defer(jSONObject3, "Android informou falha SMS (" + CollectionsKt.joinToString$default(arrayList3, ",", null, null, 0, null, null, 62, null) + "). Nova tentativa automática.", false);
            }
            writableDatabase.setTransactionSuccessful();
        } finally {
            writableDatabase.endTransaction();
        }
    }

    public static /* synthetic */ void defer$default(OutgoingSmsStore outgoingSmsStore, JSONObject jSONObject, String str, boolean z, int i, Object obj) {
        if ((i & 4) != 0) {
            z = true;
        }
        outgoingSmsStore.defer(jSONObject, str, z);
    }

    public final synchronized void defer(JSONObject job, String error, boolean preflight) {
        Intrinsics.checkNotNullParameter(job, "job");
        Intrinsics.checkNotNullParameter(error, "error");
        int optInt = job.optInt("attempts") + (preflight ? 1 : 0);
        getWritableDatabase().execSQL("UPDATE jobs SET status='RETRY',attempts=?,next_at=?,error=?,report_pending=1 WHERE id=? AND status NOT IN ('SENT','ACKED','CANCELLED')", new Object[]{Integer.valueOf(optInt), Long.valueOf(System.currentTimeMillis() + OutgoingSmsPolicy.INSTANCE.retryDelay(optInt)), error, Long.valueOf(job.getLong("id"))});
    }

    public final synchronized void expire(long now) {
        Iterator<T> it = rows("SELECT * FROM jobs WHERE status='SENDING' AND attempt_started<=?", new String[]{String.valueOf(now - OutgoingSmsPolicy.CALLBACK_TIMEOUT)}).iterator();
        while (it.hasNext()) {
            defer((JSONObject) it.next(), "Sem confirmação Android após 10 minutos; SMS completo volta à fila.", false);
        }
    }

    public final JSONArray proof(JSONObject job) {
        Intrinsics.checkNotNullParameter(job, "job");
        List<JSONObject> rows = rows("SELECT part_index,result FROM parts WHERE attempt_id=? ORDER BY part_index", new String[]{job.getString("active_attempt")});
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(rows, 10));
        for (JSONObject jSONObject : rows) {
            arrayList.add(new JSONObject().put("index", jSONObject.getInt("part_index")).put("android_result", jSONObject.opt("result")));
        }
        return new JSONArray((Collection) arrayList);
    }

    public final synchronized void reported(long id, boolean sent) {
        getWritableDatabase().execSQL("UPDATE jobs SET report_pending=0" + (sent ? ",status='ACKED'" : "") + " WHERE id=?" + (sent ? "" : " AND status='RETRY'"), new Object[]{Long.valueOf(id)});
    }

    public final synchronized void cancel(long id) {
        getWritableDatabase().execSQL("UPDATE jobs SET status='CANCELLED',report_pending=0,error='Cancelado no ClientesMB' WHERE id=? AND status NOT IN ('ACKED','SENT')", new Object[]{Long.valueOf(id)});
    }

    public final List<Map<String, Object>> history(long owner) {
        List<JSONObject> rows = rows("SELECT id,numero,mensagem,sim,tipo,status,attempts,error,next_at FROM jobs WHERE owner=? ORDER BY id DESC LIMIT 30", new String[]{String.valueOf(owner)});
        ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(rows, 10));
        Iterator<T> it = rows.iterator();
        while (it.hasNext()) {
            arrayList.add(UssdStorage.INSTANCE.toMap((JSONObject) it.next()));
        }
        return arrayList;
    }

    /* compiled from: OutgoingSmsStore.kt */
    @Metadata(d1 = {"\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u0006\u001a\u00020\u00052\u0006\u0010\u0007\u001a\u00020\bR\u0010\u0010\u0004\u001a\u0004\u0018\u00010\u0005X\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006\t"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsStore$Companion;", "", "<init>", "()V", "instance", "Lexpo/modules/mozussd/OutgoingSmsStore;", "get", "c", "Landroid/content/Context;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final synchronized OutgoingSmsStore get(Context c) {
            OutgoingSmsStore outgoingSmsStore;
            Intrinsics.checkNotNullParameter(c, "c");
            outgoingSmsStore = OutgoingSmsStore.instance;
            if (outgoingSmsStore == null) {
                Context applicationContext = c.getApplicationContext();
                Intrinsics.checkNotNullExpressionValue(applicationContext, "getApplicationContext(...)");
                outgoingSmsStore = new OutgoingSmsStore(applicationContext, null);
                Companion companion = OutgoingSmsStore.INSTANCE;
                OutgoingSmsStore.instance = outgoingSmsStore;
            }
            return outgoingSmsStore;
        }
    }

    public final Map<String, Long> counts(long owner) {
        List<JSONObject> rows = rows("SELECT status,COUNT(*) total FROM jobs WHERE owner=? GROUP BY status", new String[]{String.valueOf(owner)});
        LinkedHashMap linkedHashMap = new LinkedHashMap(RangesKt.coerceAtLeast(MapsKt.mapCapacity(CollectionsKt.collectionSizeOrDefault(rows, 10)), 16));
        for (JSONObject jSONObject : rows) {
            Pair pair = TuplesKt.to(jSONObject.getString(PermissionsResponse.STATUS_KEY), Long.valueOf(jSONObject.getLong("total")));
            linkedHashMap.put(pair.getFirst(), pair.getSecond());
        }
        return linkedHashMap;
    }
}
