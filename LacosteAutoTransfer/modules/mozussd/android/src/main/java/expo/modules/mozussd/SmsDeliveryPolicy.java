package expo.modules.mozussd;

import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import kotlin.Metadata;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;

/* compiled from: SmsDeliveryPolicy.kt */
@Metadata(d1 = {"\u00002\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0010\u000b\n\u0002\b\u0003\n\u0002\u0010\b\n\u0000\n\u0002\u0010\t\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0004\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0016\u0010\u0007\u001a\u00020\u00052\u0006\u0010\b\u001a\u00020\u00052\u0006\u0010\t\u001a\u00020\nJ&\u0010\u000b\u001a\u00020\u00052\u0006\u0010\f\u001a\u00020\u00052\u0006\u0010\r\u001a\u00020\u000e2\u0006\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0011\u001a\u00020\u0005J\u0016\u0010\u0012\u001a\u00020\n2\u0006\u0010\u0013\u001a\u00020\u00142\u0006\u0010\u0015\u001a\u00020\u0014J\u000e\u0010\u0016\u001a\u00020\u00102\u0006\u0010\u0017\u001a\u00020\u000eR\u000e\u0010\u0004\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0005X\u0086T¢\u0006\u0002\n\u0000¨\u0006\u0018"}, d2 = {"Lexpo/modules/mozussd/SmsDeliveryPolicy;", "", "<init>", "()V", "DEFAULT_URL", "", "HTTPS_URL", "destination", "value", "allowHttp", "", "fingerprint", "sender", "subscription", "", "sentAt", "", "body", "safeRedirect", "from", "Ljava/net/URL;", "to", "retryDelay", "attempt", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SmsDeliveryPolicy {
    public static final String DEFAULT_URL = "http://51.91.110.173:5069/api/recibo";
    public static final String HTTPS_URL = "https://automacao.mozchats.com/api/recibo";
    public static final SmsDeliveryPolicy INSTANCE = new SmsDeliveryPolicy();

    private SmsDeliveryPolicy() {
    }

    public final String destination(String value, boolean allowHttp) {
        Intrinsics.checkNotNullParameter(value, "value");
        URL url = new URL(StringsKt.trim(value).toString());
        if (url.getUserInfo() == null && url.getRef() == null) {
            String host = url.getHost();
            Intrinsics.checkNotNullExpressionValue(host, "getHost(...)");
            if (!StringsKt.isBlank(host)) {
                if (!Intrinsics.areEqual(url.getProtocol(), "https") && (!allowHttp || !Intrinsics.areEqual(url.getProtocol(), "http") || !Intrinsics.areEqual(url.getHost(), "51.91.110.173") || url.getPort() != 5069)) {
                    throw new IllegalArgumentException("Use HTTPS; HTTP só é permitido para o endereço original, após confirmação".toString());
                }
                String url2 = url.toString();
                Intrinsics.checkNotNullExpressionValue(url2, "toString(...)");
                return url2;
            }
        }
        throw new IllegalArgumentException("URL inválida; não inclua credenciais no endereço".toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final CharSequence fingerprint$lambda$2(byte b) {
        String format = String.format("%02x", Arrays.copyOf(new Object[]{Byte.valueOf(b)}, 1));
        Intrinsics.checkNotNullExpressionValue(format, "format(...)");
        return format;
    }

    public final String fingerprint(String sender, int subscription, long sentAt, String body) {
        Intrinsics.checkNotNullParameter(sender, "sender");
        Intrinsics.checkNotNullParameter(body, "body");
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = (sender + "\u0000" + subscription + "\u0000" + sentAt + "\u0000" + body).getBytes(Charsets.UTF_8);
        Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
        byte[] digest = messageDigest.digest(bytes);
        Intrinsics.checkNotNullExpressionValue(digest, "digest(...)");
        return ArraysKt.joinToString$default(digest, (CharSequence) "", (CharSequence) null, (CharSequence) null, 0, (CharSequence) null, new Function1() { // from class: expo.modules.mozussd.SmsDeliveryPolicy$$ExternalSyntheticLambda0
            @Override // kotlin.jvm.functions.Function1
            public final Object invoke(Object obj) {
                CharSequence fingerprint$lambda$2;
                fingerprint$lambda$2 = SmsDeliveryPolicy.fingerprint$lambda$2(((Byte) obj).byteValue());
                return fingerprint$lambda$2;
            }
        }, 30, (Object) null);
    }

    public final boolean safeRedirect(URL from, URL to) {
        Intrinsics.checkNotNullParameter(from, "from");
        Intrinsics.checkNotNullParameter(to, "to");
        return StringsKt.equals(from.getHost(), to.getHost(), true) && to.getUserInfo() == null && to.getRef() == null && ((Intrinsics.areEqual(from.getProtocol(), to.getProtocol()) && from.getPort() == to.getPort()) || (Intrinsics.areEqual(from.getProtocol(), "http") && Intrinsics.areEqual(to.getProtocol(), "https") && CollectionsKt.listOf((Object[]) new Integer[]{-1, 443}).contains(Integer.valueOf(to.getPort()))));
    }

    public final long retryDelay(int attempt) {
        return Math.min(3600000L, (1 << RangesKt.coerceIn(attempt, 0, 8)) * 15000);
    }
}
