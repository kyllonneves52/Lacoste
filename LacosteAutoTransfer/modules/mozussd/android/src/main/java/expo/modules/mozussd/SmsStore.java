package expo.modules.mozussd;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import com.google.android.gms.common.internal.ImagesContract;
import expo.modules.interfaces.permissions.PermissionsResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.MapsKt;
import kotlin.io.CloseableKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import kotlin.text.Regex;
import kotlin.text.RegexOption;
import kotlin.text.StringsKt;
import org.json.JSONObject;

/* compiled from: SmsStore.kt */
@Metadata(d1 = {"\u0000b\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010$\n\u0002\u0010\u0000\n\u0002\b\u0004\n\u0002\u0010\u000b\n\u0002\b\u0007\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\b\u0004\u0018\u0000 -2\u00020\u0001:\u0001-B\u0011\b\u0002\u0012\u0006\u0010\u0002\u001a\u00020\u0003¢\u0006\u0004\b\u0004\u0010\u0005J\u0010\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\tH\u0016J \u0010\n\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\t2\u0006\u0010\u000b\u001a\u00020\f2\u0006\u0010\r\u001a\u00020\fH\u0016JU\u0010\u000e\u001a\u0004\u0018\u00010\u000f2\u0006\u0010\u0010\u001a\u00020\u000f2\u0006\u0010\u0011\u001a\u00020\u000f2\u0006\u0010\u0012\u001a\u00020\u00132\u0006\u0010\u0014\u001a\u00020\f2\b\u0010\u0015\u001a\u0004\u0018\u00010\f2\u0006\u0010\u0016\u001a\u00020\u00172\u0014\u0010\u0018\u001a\u0010\u0012\u0004\u0012\u00020\u000f\u0012\u0006\u0012\u0004\u0018\u00010\u001a0\u0019¢\u0006\u0002\u0010\u001bJ\u0006\u0010\u001c\u001a\u00020\u0007J&\u0010\u001d\u001a\u0012\u0012\u0004\u0012\u00020\u000f\u0012\u0006\u0012\u0004\u0018\u00010\u001a\u0018\u00010\u00192\u0006\u0010\u001e\u001a\u00020\u001f2\u0006\u0010 \u001a\u00020\u001fJ\u000e\u0010!\u001a\u00020\u001f2\u0006\u0010\"\u001a\u00020\u0013J\u000e\u0010#\u001a\u00020\u001f2\u0006\u0010\u0016\u001a\u00020\u0017J\u0012\u0010$\u001a\u000e\u0012\u0004\u0012\u00020\u000f\u0012\u0004\u0012\u00020\u00130\u0019J\u001e\u0010%\u001a\u00020\u00072\u0006\u0010\"\u001a\u00020\u00132\u0006\u0010&\u001a\u00020'2\u0006\u0010(\u001a\u00020\fJ\u001a\u0010)\u001a\u0016\u0012\u0012\u0012\u0010\u0012\u0004\u0012\u00020\u000f\u0012\u0006\u0012\u0004\u0018\u00010\u001a0\u00190*J\u0006\u0010+\u001a\u00020\u0007J\b\u0010,\u001a\u00020\u0007H\u0002¨\u0006."}, d2 = {"Lexpo/modules/mozussd/SmsStore;", "Landroid/database/sqlite/SQLiteOpenHelper;", "context", "Landroid/content/Context;", "<init>", "(Landroid/content/Context;)V", "onCreate", "", "db", "Landroid/database/sqlite/SQLiteDatabase;", "onUpgrade", "oldVersion", "", "newVersion", "receive", "", "sender", "body", "sentAt", "", "subscription", "sim", "config", "Lorg/json/JSONObject;", "remote", "", "", "(Ljava/lang/String;Ljava/lang/String;JILjava/lang/Integer;Lorg/json/JSONObject;Ljava/util/Map;)Ljava/lang/String;", "recover", "next", "receipts", "", "payments", "markSending", "id", "hasPending", "counts", "finish", "result", "Lexpo/modules/mozussd/SmsHttpResult;", "attempt", "history", "", "clearFinished", "trim", "Companion", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SmsStore extends SQLiteOpenHelper {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);
    private static volatile SmsStore instance;

    public /* synthetic */ SmsStore(Context context, DefaultConstructorMarker defaultConstructorMarker) {
        this(context);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Intrinsics.checkNotNullParameter(db, "db");
    }

    private SmsStore(Context context) {
        super(context.getApplicationContext(), "mozusd-sms.db", (SQLiteDatabase.CursorFactory) null, 1);
    }

    @Override // android.database.sqlite.SQLiteOpenHelper
    public void onCreate(SQLiteDatabase db) {
        Intrinsics.checkNotNullParameter(db, "db");
        db.execSQL("CREATE TABLE sms(id TEXT PRIMARY KEY,fingerprint TEXT UNIQUE NOT NULL,sender TEXT NOT NULL,body TEXT NOT NULL,received_at INTEGER NOT NULL,sent_at INTEGER NOT NULL,sim INTEGER,subscription_id INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE deliveries(id INTEGER PRIMARY KEY AUTOINCREMENT,sms_id TEXT NOT NULL,channel TEXT NOT NULL,url TEXT NOT NULL,key TEXT NOT NULL,status TEXT NOT NULL,attempts INTEGER NOT NULL DEFAULT 0,next_at INTEGER NOT NULL DEFAULT 0,http INTEGER,response TEXT NOT NULL DEFAULT '',detail TEXT NOT NULL DEFAULT '',updated_at INTEGER NOT NULL,UNIQUE(sms_id,channel))");
    }

    public final synchronized String receive(String sender, String body, long sentAt, int subscription, Integer sim, JSONObject config, Map<String, ? extends Object> remote) {
        Intrinsics.checkNotNullParameter(sender, "sender");
        Intrinsics.checkNotNullParameter(body, "body");
        Intrinsics.checkNotNullParameter(config, "config");
        Intrinsics.checkNotNullParameter(remote, "remote");
        SQLiteDatabase writableDatabase = getWritableDatabase();
        String uuid = UUID.randomUUID().toString();
        Intrinsics.checkNotNullExpressionValue(uuid, "toString(...)");
        long currentTimeMillis = System.currentTimeMillis();
        writableDatabase.beginTransaction();
        try {
            ContentValues contentValues = new ContentValues();
            contentValues.put("id", uuid);
            contentValues.put("fingerprint", SmsDeliveryPolicy.INSTANCE.fingerprint(sender, subscription, sentAt, body));
            contentValues.put("sender", sender);
            contentValues.put("body", body);
            contentValues.put("received_at", Long.valueOf(currentTimeMillis));
            contentValues.put("sent_at", Long.valueOf(sentAt));
            contentValues.put("subscription_id", Integer.valueOf(subscription));
            if (sim != null) {
                contentValues.put("sim", sim);
            }
            Unit unit = Unit.INSTANCE;
            if (writableDatabase.insertWithOnConflict("sms", null, contentValues, 4) != -1) {
                if (config.optBoolean("enabled")) {
                    String string = config.getString(ImagesContract.URL);
                    Intrinsics.checkNotNullExpressionValue(string, "getString(...)");
                    String string2 = config.getString("encryptedKey");
                    Intrinsics.checkNotNullExpressionValue(string2, "getString(...)");
                    receive$delivery(writableDatabase, uuid, currentTimeMillis, "recibo", string, string2);
                }
                if (config.optBoolean("paymentEnabled") && new Regex("recebeste\\s+o\\s+pagamento", RegexOption.IGNORE_CASE).containsMatchIn(body)) {
                    Object obj = remote.get("baseUrl");
                    String str = obj instanceof String ? (String) obj : null;
                    if (str == null) {
                        str = "";
                    }
                    String trimEnd = StringsKt.trimEnd(str, new char[]{'/'});
                    Object obj2 = remote.get("deviceId");
                    String str2 = obj2 instanceof String ? (String) obj2 : null;
                    if (str2 == null) {
                        str2 = "";
                    }
                    Object obj3 = remote.get("deviceToken");
                    String str3 = obj3 instanceof String ? (String) obj3 : null;
                    if (str3 == null) {
                        str3 = "";
                    }
                    if (trimEnd.startsWith("https://") && !StringsKt.isBlank(str2) && !StringsKt.isBlank(str3)) {
                        try {
                            receive$delivery(writableDatabase, uuid, currentTimeMillis, "pagamento", trimEnd + "/devices/" + str2 + "/sms", SmsSecrets.INSTANCE.seal(str3));
                            writableDatabase = writableDatabase;
                            uuid = uuid;
                        } catch (Throwable t) {
                            if (writableDatabase.inTransaction()) writableDatabase.endTransaction();
                            trim();
                            throw new IllegalStateException("Falha ao persistir SMS", t);
                        }
                    }
                }
                writableDatabase.setTransactionSuccessful();
                writableDatabase.endTransaction();
                trim();
                return uuid;
            }
            writableDatabase.endTransaction();
            trim();
            return null;
        } catch (Throwable t) {
            if (writableDatabase.inTransaction()) writableDatabase.endTransaction();
            trim();
            if (t instanceof RuntimeException) throw (RuntimeException) t;
            if (t instanceof Error) throw (Error) t;
            throw new IllegalStateException("Falha ao receber SMS", t);
        }
    }

    private static final void receive$delivery(SQLiteDatabase sQLiteDatabase, String str, long j, String str2, String str3, String str4) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("sms_id", str);
        contentValues.put("channel", str2);
        contentValues.put(ImagesContract.URL, str3);
        contentValues.put("key", str4);
        contentValues.put(PermissionsResponse.STATUS_KEY, "PENDING");
        contentValues.put("updated_at", Long.valueOf(j));
        Unit unit = Unit.INSTANCE;
        sQLiteDatabase.insertOrThrow("deliveries", null, contentValues);
    }

    public final synchronized void recover() {
        getWritableDatabase().execSQL("UPDATE deliveries SET status=CASE WHEN channel='pagamento' THEN 'RETRY' ELSE 'UNCERTAIN' END,detail='Processo reiniciado durante o envio; recibos sem confirmação não são repetidos automaticamente',updated_at=? WHERE status='SENDING'", new Long[]{Long.valueOf(System.currentTimeMillis())});
    }

    public final synchronized Map<String, Object> next(boolean receipts, boolean payments) {
        LinkedHashMap linkedHashMap;
        SQLiteDatabase readableDatabase = getReadableDatabase();
        String[] strArr = new String[3];
        strArr[0] = String.valueOf(System.currentTimeMillis());
        strArr[1] = receipts ? "1" : "0";
        strArr[2] = payments ? "1" : "0";
        Cursor rawQuery = readableDatabase.rawQuery("SELECT d.*,s.body,s.sender,s.received_at,s.sent_at,s.sim,s.subscription_id FROM deliveries d JOIN sms s ON s.id=d.sms_id WHERE d.status IN ('PENDING','RETRY') AND d.next_at<=? AND ((d.channel='recibo' AND ?='1') OR (d.channel='pagamento' AND ?='1')) ORDER BY d.id LIMIT 1", strArr);
        try {
            Cursor cursor = rawQuery;
            if (cursor.moveToFirst()) {
                String[] columnNames = cursor.getColumnNames();
                Intrinsics.checkNotNullExpressionValue(columnNames, "getColumnNames(...)");
                String[] strArr2 = columnNames;
                LinkedHashMap linkedHashMap2 = new LinkedHashMap(RangesKt.coerceAtLeast(MapsKt.mapCapacity(strArr2.length), 16));
                for (String str : strArr2) {
                    LinkedHashMap linkedHashMap3 = linkedHashMap2;
                    int columnIndexOrThrow = cursor.getColumnIndexOrThrow(str);
                    linkedHashMap3.put(str, cursor.isNull(columnIndexOrThrow) ? null : cursor.getString(columnIndexOrThrow));
                }
                linkedHashMap = linkedHashMap2;
            } else {
                linkedHashMap = null;
            }
            CloseableKt.closeFinally(rawQuery, null);
        } finally {
        }
        return linkedHashMap;
    }

    public final synchronized boolean markSending(long id) {
        boolean z;
        SQLiteStatement compileStatement = getWritableDatabase().compileStatement("UPDATE deliveries SET status='SENDING',attempts=attempts+1,updated_at=? WHERE id=? AND status IN ('PENDING','RETRY')");
        try {
            SQLiteStatement sQLiteStatement = compileStatement;
            sQLiteStatement.bindLong(1, System.currentTimeMillis());
            sQLiteStatement.bindLong(2, id);
            z = sQLiteStatement.executeUpdateDelete() == 1;
            CloseableKt.closeFinally(compileStatement, null);
        } finally {
        }
        return z;
    }

    public final synchronized boolean hasPending(JSONObject config) {
        boolean moveToFirst;
        Intrinsics.checkNotNullParameter(config, "config");
        SQLiteDatabase readableDatabase = getReadableDatabase();
        String[] strArr = new String[2];
        strArr[0] = config.optBoolean("enabled") ? "1" : "0";
        strArr[1] = config.optBoolean("paymentEnabled") ? "1" : "0";
        Cursor rawQuery = readableDatabase.rawQuery("SELECT 1 FROM deliveries WHERE status IN ('PENDING','RETRY','SENDING') AND ((channel='recibo' AND ?='1') OR (channel='pagamento' AND ?='1')) LIMIT 1", strArr);
        try {
            moveToFirst = rawQuery.moveToFirst();
            CloseableKt.closeFinally(rawQuery, null);
        } finally {
        }
        return moveToFirst;
    }

    public final synchronized Map<String, Long> counts() {
        LinkedHashMap linkedHashMap;
        Cursor rawQuery = getReadableDatabase().rawQuery("SELECT status,COUNT(*) FROM deliveries GROUP BY status", null);
        try {
            Cursor cursor = rawQuery;
            linkedHashMap = new LinkedHashMap();
            while (cursor.moveToNext()) {
                linkedHashMap.put(cursor.getString(0), Long.valueOf(cursor.getLong(1)));
            }
            CloseableKt.closeFinally(rawQuery, null);
        } finally {
        }
        return linkedHashMap;
    }

    public final synchronized void finish(long id, SmsHttpResult result, int attempt) {
        Intrinsics.checkNotNullParameter(result, "result");
        SQLiteDatabase writableDatabase = getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put(PermissionsResponse.STATUS_KEY, result.getStatus());
        if (result.getHttp() != null) {
            contentValues.put("http", result.getHttp());
        } else {
            contentValues.putNull("http");
        }
        contentValues.put("response", result.getResponse());
        contentValues.put("detail", result.getDetail());
        contentValues.put("updated_at", Long.valueOf(System.currentTimeMillis()));
        contentValues.put("next_at", Long.valueOf(Intrinsics.areEqual(result.getStatus(), "RETRY") ? System.currentTimeMillis() + SmsDeliveryPolicy.INSTANCE.retryDelay(attempt) : 0L));
        Unit unit = Unit.INSTANCE;
        writableDatabase.update("deliveries", contentValues, "id=?", new String[]{String.valueOf(id)});
        trim();
    }

    public final synchronized List<Map<String, Object>> history() {
        ArrayList arrayList;
        Throwable th = null;
        Cursor rawQuery = getReadableDatabase().rawQuery("SELECT * FROM sms WHERE id IN (SELECT id FROM sms ORDER BY received_at DESC LIMIT 200) OR id IN (SELECT sms_id FROM deliveries WHERE status IN ('PENDING','RETRY','SENDING','UNCERTAIN')) ORDER BY received_at DESC", null);
        try {
            Cursor cursor = rawQuery;
            arrayList = new ArrayList();
            while (cursor.moveToNext()) {
                int i = 0;
                String string = cursor.getString(0);
                rawQuery = getReadableDatabase().rawQuery("SELECT id,channel,status,attempts,http,response,detail,updated_at,url FROM deliveries WHERE sms_id=? ORDER BY id", new String[]{string});
                try {
                    Cursor cursor2 = rawQuery;
                    ArrayList arrayList2 = new ArrayList();
                    while (cursor2.moveToNext()) {
                        Pair[] pairArr = new Pair[9];
                        int i2 = i;
                        pairArr[i2] = TuplesKt.to("id", Long.valueOf(cursor2.getLong(i)));
                        pairArr[1] = TuplesKt.to("channel", cursor2.getString(1));
                        pairArr[2] = TuplesKt.to(PermissionsResponse.STATUS_KEY, cursor2.getString(2));
                        pairArr[3] = TuplesKt.to("attempts", Integer.valueOf(cursor2.getInt(3)));
                        pairArr[4] = TuplesKt.to("http", cursor2.isNull(4) ? null : Integer.valueOf(cursor2.getInt(4)));
                        pairArr[5] = TuplesKt.to("response", cursor2.getString(5));
                        pairArr[6] = TuplesKt.to("detail", cursor2.getString(6));
                        pairArr[7] = TuplesKt.to("updatedAt", Long.valueOf(cursor2.getLong(7)));
                        pairArr[8] = TuplesKt.to(ImagesContract.URL, cursor2.getString(8));
                        arrayList2.add(MapsKt.mapOf(pairArr));
                        i = i2;
                    }
                    int i3 = i;
                    CloseableKt.closeFinally(rawQuery, null);
                    Pair[] pairArr2 = new Pair[7];
                    pairArr2[i3] = TuplesKt.to("id", string);
                    pairArr2[1] = TuplesKt.to("sender", cursor.getString(2));
                    pairArr2[2] = TuplesKt.to("body", cursor.getString(3));
                    pairArr2[3] = TuplesKt.to("receivedAt", Long.valueOf(cursor.getLong(4)));
                    pairArr2[4] = TuplesKt.to("sentAt", Long.valueOf(cursor.getLong(5)));
                    pairArr2[5] = TuplesKt.to("sim", cursor.isNull(6) ? null : Integer.valueOf(cursor.getInt(6)));
                    pairArr2[6] = TuplesKt.to("deliveries", arrayList2);
                    arrayList.add(MapsKt.mapOf(pairArr2));
                    th = null;
                } finally {
                }
            }
            CloseableKt.closeFinally(rawQuery, th);
        } finally {
        }
        return arrayList;
    }

    public final synchronized void clearFinished() {
        getWritableDatabase().execSQL("DELETE FROM sms WHERE id NOT IN (SELECT sms_id FROM deliveries WHERE status IN ('PENDING','RETRY','SENDING'))");
        getWritableDatabase().execSQL("DELETE FROM deliveries WHERE sms_id NOT IN (SELECT id FROM sms)");
    }

    private final void trim() {
        getWritableDatabase().execSQL("DELETE FROM sms WHERE id NOT IN (SELECT id FROM sms ORDER BY received_at DESC LIMIT 200) AND id NOT IN (SELECT sms_id FROM deliveries WHERE status IN ('PENDING','RETRY','SENDING','UNCERTAIN'))");
        getWritableDatabase().execSQL("DELETE FROM deliveries WHERE sms_id NOT IN (SELECT id FROM sms)");
    }

    /* compiled from: SmsStore.kt */
    @Metadata(d1 = {"\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u0006\u001a\u00020\u00052\u0006\u0010\u0007\u001a\u00020\bR\u0010\u0010\u0004\u001a\u0004\u0018\u00010\u0005X\u0082\u000e¢\u0006\u0002\n\u0000¨\u0006\t"}, d2 = {"Lexpo/modules/mozussd/SmsStore$Companion;", "", "<init>", "()V", "instance", "Lexpo/modules/mozussd/SmsStore;", "get", "context", "Landroid/content/Context;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final SmsStore get(Context context) {
            SmsStore smsStore;
            Intrinsics.checkNotNullParameter(context, "context");
            SmsStore smsStore2 = SmsStore.instance;
            if (smsStore2 != null) {
                return smsStore2;
            }
            synchronized (this) {
                smsStore = SmsStore.instance;
                if (smsStore == null) {
                    smsStore = new SmsStore(context, null);
                    Companion companion = SmsStore.INSTANCE;
                    SmsStore.instance = smsStore;
                }
            }
            return smsStore;
        }
    }
}
