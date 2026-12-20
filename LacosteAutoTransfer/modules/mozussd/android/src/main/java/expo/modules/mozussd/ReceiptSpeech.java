package expo.modules.mozussd;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import expo.modules.interfaces.permissions.PermissionsResponse;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import kotlin.Deprecated;
import kotlin.Metadata;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.collections.MapsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import org.json.JSONArray;
import org.json.JSONObject;

/* compiled from: ReceiptSpeech.kt */
@Metadata(d1 = {"\u0000Y\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\t\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u0002\n\u0002\b\u0002\n\u0002\b\u0007\n\u0002\u0010\b\n\u0002\b\u0006*\u0001\u001a\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0010\u001a\n \u0012*\u0004\u0018\u00010\u00110\u00112\u0006\u0010\u0013\u001a\u00020\u0014H\u0002J\u0010\u0010\u0015\u001a\u0004\u0018\u00010\b2\u0006\u0010\u0013\u001a\u00020\u0014J\u0018\u0010\u0016\u001a\u00020\u00172\u0006\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u0018\u001a\u00020\bH\u0002JA\u0010\u001c\u001a\u00020\u00172\u0006\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u001d\u001a\u00020\b2\u0006\u0010\u001e\u001a\u00020\b2\u0006\u0010\u001f\u001a\u00020\b2\b\b\u0002\u0010\u0015\u001a\u00020\b2\n\b\u0002\u0010 \u001a\u0004\u0018\u00010!¢\u0006\u0002\u0010\"J\u0018\u0010#\u001a\u00020\u00172\u0006\u0010\u0013\u001a\u00020\u00142\u0006\u0010$\u001a\u00020!H\u0002J\u0010\u0010%\u001a\u00020\u00172\u0006\u0010\u0013\u001a\u00020\u0014H\u0002J\u0006\u0010&\u001a\u00020\u0017R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R*\u0010\u0006\u001a\u001e\u0012\u0004\u0012\u00020\b\u0012\u0004\u0012\u00020\b0\u0007j\u000e\u0012\u0004\u0012\u00020\b\u0012\u0004\u0012\u00020\b`\tX\u0082\u0004¢\u0006\u0002\n\u0000R\u0010\u0010\n\u001a\u0004\u0018\u00010\u000bX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\f\u001a\u00020\rX\u0082\u000e¢\u0006\u0002\n\u0000R\u000e\u0010\u000e\u001a\u00020\u000fX\u0082\u000e¢\u0006\u0002\n\u0000R\u0010\u0010\u0019\u001a\u00020\u001aX\u0082\u0004¢\u0006\u0004\n\u0002\u0010\u001b¨\u0006'"}, d2 = {"Lexpo/modules/mozussd/ReceiptSpeech;", "", "<init>", "()V", "main", "Landroid/os/Handler;", "pending", "Ljava/util/LinkedHashMap;", "", "Lkotlin/collections/LinkedHashMap;", "engine", "Landroid/speech/tts/TextToSpeech;", "ready", "", "nextInit", "", "prefs", "Landroid/content/SharedPreferences;", "kotlin.jvm.PlatformType", "context", "Landroid/content/Context;", PermissionsResponse.STATUS_KEY, "note", "", ReactTextInputShadowNode.PROP_TEXT, "release", "expo/modules/mozussd/ReceiptSpeech$release$1", "Lexpo/modules/mozussd/ReceiptSpeech$release$1;", "announce", "receiptKey", "event", "name", "sim", "", "(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Integer;)V", "initialized", "result", "drain", "settingsChanged", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class ReceiptSpeech {
    private static TextToSpeech engine;
    private static long nextInit;
    private static boolean ready;
    public static final ReceiptSpeech INSTANCE = new ReceiptSpeech();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final LinkedHashMap<String, String> pending = new LinkedHashMap<>();
    private static final ReceiptSpeech$release$1 release = new Runnable() { // from class: expo.modules.mozussd.ReceiptSpeech$release$1
        @Override // java.lang.Runnable
        public void run() {
            TextToSpeech textToSpeech;
            LinkedHashMap linkedHashMap;
            TextToSpeech textToSpeech2;
            Handler handler;
            textToSpeech = ReceiptSpeech.engine;
            if (textToSpeech == null || !textToSpeech.isSpeaking()) {
                linkedHashMap = ReceiptSpeech.pending;
                if (linkedHashMap.isEmpty()) {
                    textToSpeech2 = ReceiptSpeech.engine;
                    if (textToSpeech2 != null) {
                        textToSpeech2.shutdown();
                    }
                    ReceiptSpeech receiptSpeech = ReceiptSpeech.INSTANCE;
                    ReceiptSpeech.engine = null;
                    ReceiptSpeech receiptSpeech2 = ReceiptSpeech.INSTANCE;
                    ReceiptSpeech.ready = false;
                    return;
                }
            }
            handler = ReceiptSpeech.main;
            handler.postDelayed(this, 15000L);
        }
    };

    private ReceiptSpeech() {
    }

    private final SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences("mozusd.clientesmb.v1", 0);
    }

    public final String status(Context context) {
        Intrinsics.checkNotNullParameter(context, "context");
        return prefs(context).getString("speechStatus", "Avisos em português: pagamento e transferência concluída");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void note(Context context, String text) {
        prefs(context).edit().putString("speechStatus", text).apply();
    }

    public static /* synthetic */ void announce$default(ReceiptSpeech receiptSpeech, Context context, String str, String str2, String str3, String str4, Integer num, int i, Object obj) {
        if ((i & 16) != 0) {
            str4 = "";
        }
        String str5 = str4;
        if ((i & 32) != 0) {
            num = null;
        }
        receiptSpeech.announce(context, str, str2, str3, str5, num);
    }

    public final void announce(Context context, String receiptKey, String event, String name, String status, Integer sim) {
        final String text;
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(receiptKey, "receiptKey");
        Intrinsics.checkNotNullParameter(event, "event");
        Intrinsics.checkNotNullParameter(name, "name");
        Intrinsics.checkNotNullParameter(status, "status");
        if (ReceiptVoiceSettings.INSTANCE.raw(context).optBoolean("enabled", true) && (text = ReceiptSpeechPolicy.INSTANCE.text(event, name, status, sim)) != null) {
            final Context applicationContext = context.getApplicationContext();
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = (receiptKey + ":" + event).getBytes(Charsets.UTF_8);
            Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
            byte[] digest = messageDigest.digest(bytes);
            Intrinsics.checkNotNullExpressionValue(digest, "digest(...)");
            final String joinToString$default = ArraysKt.joinToString$default(digest, (CharSequence) "", (CharSequence) null, (CharSequence) null, 0, (CharSequence) null, new Function1() { // from class: expo.modules.mozussd.ReceiptSpeech$$ExternalSyntheticLambda0
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object obj) {
                    CharSequence announce$lambda$0;
                    announce$lambda$0 = ReceiptSpeech.announce$lambda$0(((Byte) obj).byteValue());
                    return announce$lambda$0;
                }
            }, 30, (Object) null);
            main.post(new Runnable() { // from class: expo.modules.mozussd.ReceiptSpeech$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    ReceiptSpeech.announce$lambda$4(applicationContext, joinToString$default, text);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final CharSequence announce$lambda$0(byte b) {
        String format = String.format("%02x", Arrays.copyOf(new Object[]{Byte.valueOf(b)}, 1));
        Intrinsics.checkNotNullExpressionValue(format, "format(...)");
        return format;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void announce$lambda$4(final Context context, String str, String str2) {
        try {
            ReceiptSpeech receiptSpeech = INSTANCE;
            Intrinsics.checkNotNull(context);
            JSONArray jSONArray = new JSONArray(receiptSpeech.prefs(context).getString("speechEvents", "[]"));
            Iterable until = RangesKt.until(0, jSONArray.length());
            if (!(until instanceof Collection) || !((Collection) until).isEmpty()) {
                Iterator it = until.iterator();
                while (it.hasNext()) {
                    if (Intrinsics.areEqual(jSONArray.optString(((IntIterator) it).nextInt()), str)) {
                        return;
                    }
                }
            }
            LinkedHashMap<String, String> linkedHashMap = pending;
            if (!linkedHashMap.containsKey(str) && linkedHashMap.size() >= 20) {
                INSTANCE.note(context, "Fila de avisos de voz ocupada");
                return;
            }
            linkedHashMap.put(str, str2);
            if (ready) {
                INSTANCE.drain(context);
            } else {
                if (engine != null || SystemClock.elapsedRealtime() < nextInit) {
                    return;
                }
                engine = new TextToSpeech(context, new TextToSpeech.OnInitListener() { // from class: expo.modules.mozussd.ReceiptSpeech$$ExternalSyntheticLambda4
                    @Override // android.speech.tts.TextToSpeech.OnInitListener
                    public final void onInit(int i) {
                        ReceiptSpeech.announce$lambda$4$lambda$3(context, i);
                    }
                });
            }
        } catch (Exception unused) {
            ReceiptSpeech receiptSpeech2 = INSTANCE;
            Intrinsics.checkNotNull(context);
            receiptSpeech2.note(context, "Voz indisponível; a transferência continua normalmente");
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void announce$lambda$4$lambda$3(final Context context, final int i) {
        main.post(new Runnable() { // from class: expo.modules.mozussd.ReceiptSpeech$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                ReceiptSpeech.announce$lambda$4$lambda$3$lambda$2(context, i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void announce$lambda$4$lambda$3$lambda$2(Context context, int i) {
        ReceiptSpeech receiptSpeech = INSTANCE;
        Intrinsics.checkNotNull(context);
        receiptSpeech.initialized(context, i);
    }

    private final void initialized(final Context context, int result) {
        String str;
        Object obj;
        Object obj2;
        TextToSpeech textToSpeech = engine;
        if (textToSpeech == null) {
            return;
        }
        try {
            JSONObject raw = ReceiptVoiceSettings.INSTANCE.raw(context);
            List distinct = CollectionsKt.distinct(CollectionsKt.plus((Collection) CollectionsKt.listOf(raw.optString("language", "pt-BR")), (Iterable) ReceiptSpeechPolicy.INSTANCE.getLanguageTags()));
            if (result == 0) {
                Iterator it = distinct.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        obj2 = null;
                        break;
                    }
                    obj2 = it.next();
                    Locale forLanguageTag = Locale.forLanguageTag((String) obj2);
                    if (textToSpeech.isLanguageAvailable(forLanguageTag) >= 0 && textToSpeech.setLanguage(forLanguageTag) >= 0) {
                        break;
                    }
                }
                str = (String) obj2;
            } else {
                str = null;
            }
            if (str == null) {
                note(context, "Instale uma voz em português (Brasil ou Portugal) nas definições de voz do Android");
                textToSpeech.shutdown();
                engine = null;
                ready = false;
                pending.clear();
                nextInit = SystemClock.elapsedRealtime() + 60000;
                return;
            }
            Locale forLanguageTag2 = Locale.forLanguageTag(str);
            Set<Voice> voices = textToSpeech.getVoices();
            if (voices != null) {
                Iterator<T> it2 = voices.iterator();
                while (true) {
                    if (!it2.hasNext()) {
                        obj = null;
                        break;
                    }
                    obj = it2.next();
                    Voice voice = (Voice) obj;
                    if (!voice.isNetworkConnectionRequired() && Intrinsics.areEqual(voice.getLocale().getLanguage(), "pt") && Intrinsics.areEqual(voice.getLocale().getCountry(), forLanguageTag2.getCountry())) {
                        break;
                    }
                }
                Voice voice2 = (Voice) obj;
                if (voice2 != null) {
                    textToSpeech.setVoice(voice2);
                }
            }
            textToSpeech.setAudioAttributes(new AudioAttributes.Builder().setUsage(1).setContentType(1).build());
            textToSpeech.setSpeechRate((float) raw.optDouble("rate", 1.0d));
            textToSpeech.setPitch((float) raw.optDouble("pitch", 1.0d));
            textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() { // from class: expo.modules.mozussd.ReceiptSpeech$initialized$3
                @Override // android.speech.tts.UtteranceProgressListener
                public void onDone(String utteranceId) {
                }

                @Override // android.speech.tts.UtteranceProgressListener
                public void onStart(String utteranceId) {
                }

                @Override // android.speech.tts.UtteranceProgressListener
                @Deprecated(message = "Android compatibility callback")
                public void onError(String utteranceId) {
                    ReceiptSpeech.INSTANCE.note(context, "Não foi possível reproduzir a voz; verifique a voz portuguesa instalada");
                }

                @Override // android.speech.tts.UtteranceProgressListener
                public void onError(String utteranceId, int errorCode) {
                    ReceiptSpeech.INSTANCE.note(context, "Não foi possível reproduzir a voz; verifique a voz portuguesa instalada");
                }
            });
            ready = true;
            note(context, "Voz em português ativa (" + (Intrinsics.areEqual(str, "pt-BR") ? "Brasil" : "Portugal") + ")");
            drain(context);
        } catch (Exception unused) {
            textToSpeech.shutdown();
            engine = null;
            ready = false;
            pending.clear();
            nextInit = SystemClock.elapsedRealtime() + 60000;
            note(context, "Voz indisponível; a transferência continua normalmente");
        }
    }

    private final void drain(Context context) {
        TextToSpeech textToSpeech = engine;
        if (textToSpeech == null) {
            return;
        }
        JSONObject raw = ReceiptVoiceSettings.INSTANCE.raw(context);
        if (!raw.optBoolean("enabled", true)) {
            pending.clear();
            textToSpeech.stop();
            return;
        }
        for (Map.Entry entry : MapsKt.toMap(pending).entrySet()) {
            String str = (String) entry.getKey();
            String str2 = (String) entry.getValue();
            JSONArray jSONArray = new JSONArray(prefs(context).getString("speechEvents", "[]"));
            IntRange until = RangesKt.until(0, jSONArray.length());
            ArrayList arrayList = new ArrayList(CollectionsKt.collectionSizeOrDefault(until, 10));
            Iterator<Integer> it = until.iterator();
            while (it.hasNext()) {
                arrayList.add(jSONArray.getString(((IntIterator) it).nextInt()));
            }
            if (prefs(context).edit().putString("speechEvents", new JSONArray((Collection) CollectionsKt.plus((Collection<? extends String>) CollectionsKt.takeLast(arrayList, 399), str)).toString()).commit()) {
                pending.remove(str);
                Bundle bundle = new Bundle();
                bundle.putFloat("volume", (float) raw.optDouble("volume", 1.0d));
                if (textToSpeech.speak(str2, 1, bundle, str) != 0) {
                    note(context, "O Android não conseguiu reproduzir o aviso de voz");
                }
            }
        }
        Handler handler = main;
        ReceiptSpeech$release$1 receiptSpeech$release$1 = release;
        handler.removeCallbacks(receiptSpeech$release$1);
        handler.postDelayed(receiptSpeech$release$1, ClientesMbTransferPolicy.CARRIER_TIMEOUT_MS);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void settingsChanged$lambda$10() {
        TextToSpeech textToSpeech = engine;
        if (textToSpeech != null) {
            textToSpeech.stop();
        }
        TextToSpeech textToSpeech2 = engine;
        if (textToSpeech2 != null) {
            textToSpeech2.shutdown();
        }
        engine = null;
        ready = false;
        pending.clear();
        nextInit = 0L;
        main.removeCallbacks(release);
    }

    public final void settingsChanged() {
        main.post(new Runnable() { // from class: expo.modules.mozussd.ReceiptSpeech$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                ReceiptSpeech.settingsChanged$lambda$10();
            }
        });
    }
}
