package expo.modules.mozussd;

import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import kotlin.Metadata;
import kotlin.collections.ArraysKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.Regex;

/* compiled from: OutgoingSmsPolicy.kt */
@Metadata(d1 = {"\u00000\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\t\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000b\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\b\u0004\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u0006\u001a\u00020\u00052\u0006\u0010\u0007\u001a\u00020\bJ\u000e\u0010\t\u001a\u00020\n2\u0006\u0010\u000b\u001a\u00020\fJ\u0016\u0010\r\u001a\u00020\n2\u000e\u0010\u000e\u001a\n\u0012\u0006\u0012\u0004\u0018\u00010\b0\u000fJ\u0016\u0010\u0010\u001a\u00020\n2\u000e\u0010\u000e\u001a\n\u0012\u0006\u0012\u0004\u0018\u00010\b0\u000fJ\u000e\u0010\u0011\u001a\u00020\f2\u0006\u0010\u0012\u001a\u00020\fR\u000e\u0010\u0004\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000¨\u0006\u0013"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsPolicy;", "", "<init>", "()V", "CALLBACK_TIMEOUT", "", "retryDelay", "attempts", "", "number", "", "value", "", "complete", "results", "", "failed", "hash", ReactTextInputShadowNode.PROP_TEXT, "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class OutgoingSmsPolicy {
    public static final long CALLBACK_TIMEOUT = 600000;
    public static final OutgoingSmsPolicy INSTANCE = new OutgoingSmsPolicy();

    private OutgoingSmsPolicy() {
    }

    public final long retryDelay(int attempts) {
        return Math.min(900000L, (1 << RangesKt.coerceIn(attempts - 1, 0, 5)) * ClientesMbTransferPolicy.STEP_TIMEOUT_MS);
    }

    public final boolean number(String value) {
        Intrinsics.checkNotNullParameter(value, "value");
        return new Regex("2588[2-8][0-9]{7}").matches(value);
    }

    public final boolean complete(List<Integer> results) {
        Intrinsics.checkNotNullParameter(results, "results");
        if (results.isEmpty()) {
            return false;
        }
        List<Integer> list = results;
        if ((list instanceof Collection) && list.isEmpty()) {
            return true;
        }
        for (Integer num : list) {
            if (num == null || num.intValue() != -1) {
                return false;
            }
        }
        return true;
    }

    public final boolean failed(List<Integer> results) {
        Intrinsics.checkNotNullParameter(results, "results");
        if (results.isEmpty()) {
            return false;
        }
        List<Integer> list = results;
        boolean z = list instanceof Collection;
        if (!z || !list.isEmpty()) {
            Iterator<T> it = list.iterator();
            while (it.hasNext()) {
                if (((Integer) it.next()) == null) {
                    return false;
                }
            }
        }
        if (z && list.isEmpty()) {
            return false;
        }
        for (Integer num : list) {
            if (num == null || num.intValue() != -1) {
                return true;
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final CharSequence hash$lambda$3(byte b) {
        String format = String.format("%02x", Arrays.copyOf(new Object[]{Byte.valueOf(b)}, 1));
        Intrinsics.checkNotNullExpressionValue(format, "format(...)");
        return format;
    }

    public final String hash(String text) {
        Intrinsics.checkNotNullParameter(text, "text");
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = text.getBytes(Charsets.UTF_8);
        Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
        byte[] digest = messageDigest.digest(bytes);
        Intrinsics.checkNotNullExpressionValue(digest, "digest(...)");
        return ArraysKt.joinToString$default(digest, (CharSequence) "", (CharSequence) null, (CharSequence) null, 0, (CharSequence) null, new Function1() { // from class: expo.modules.mozussd.OutgoingSmsPolicy$$ExternalSyntheticLambda0
            @Override // kotlin.jvm.functions.Function1
            public final Object invoke(Object obj) {
                CharSequence hash$lambda$3;
                hash$lambda$3 = OutgoingSmsPolicy.hash$lambda$3(((Byte) obj).byteValue());
                return hash$lambda$3;
            }
        }, 30, (Object) null);
    }
}
