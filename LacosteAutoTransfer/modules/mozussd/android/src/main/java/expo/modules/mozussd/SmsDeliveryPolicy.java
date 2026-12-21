package expo.modules.mozussd;

import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.StringsKt;

public final class SmsDeliveryPolicy {
    public static final SmsDeliveryPolicy INSTANCE = new SmsDeliveryPolicy();
    public static final String DEFAULT_URL = "https://automacao.mozchats.com/api/recibo";

    private SmsDeliveryPolicy() {
    }

    public final String normalizeUrl(String raw) {
        Intrinsics.checkNotNullParameter(raw, "raw");
        String trimmed = StringsKt.trim(raw).toString();
        if (trimmed.length() == 0) {
            throw new IllegalArgumentException("URL vazia".toString());
        }
        final URL url;
        try {
            url = new URL(trimmed);
        } catch (Exception e) {
            throw new IllegalArgumentException("URL inválida", e);
        }
        String protocol = url.getProtocol();
        if (!Intrinsics.areEqual(protocol, "https") && !Intrinsics.areEqual(protocol, "http")) {
            throw new IllegalArgumentException("Apenas HTTP/HTTPS são aceites".toString());
        }
        if (url.getUserInfo() != null || url.getRef() != null) {
            throw new IllegalArgumentException("URL inválida; não inclua credenciais no endereço".toString());
        }
        if (Intrinsics.areEqual(protocol, "http")) {
            // allow http only for explicit non-production use; still valid
        }
        String url2 = url.toString();
        Intrinsics.checkNotNullExpressionValue(url2, "toString(...)");
        return url2;
    }

    public final String fingerprint(String sender, int subscription, long sentAt, String body) {
        Intrinsics.checkNotNullParameter(sender, "sender");
        Intrinsics.checkNotNullParameter(body, "body");
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = (sender + "\u0000" + subscription + "\u0000" + sentAt + "\u0000" + body).getBytes(Charsets.UTF_8);
        Intrinsics.checkNotNullExpressionValue(bytes, "getBytes(...)");
        byte[] digest = messageDigest.digest(bytes);
        Intrinsics.checkNotNullExpressionValue(digest, "digest(...)");
        return toHex(digest);
        } catch (Exception e) {
            return "";
        }
    }

    public final boolean safeRedirect(URL from, URL to) {
        Intrinsics.checkNotNullParameter(from, "from");
        Intrinsics.checkNotNullParameter(to, "to");
        return StringsKt.equals(from.getHost(), to.getHost(), true)
                && to.getUserInfo() == null
                && to.getRef() == null
                && ((Intrinsics.areEqual(from.getProtocol(), to.getProtocol()) && from.getPort() == to.getPort())
                    || (Intrinsics.areEqual(from.getProtocol(), "http")
                        && Intrinsics.areEqual(to.getProtocol(), "https")
                        && java.util.Arrays.asList(-1, 443).contains(Integer.valueOf(to.getPort()))));
    }

    public final long retryDelay(int attempt) {
        return Math.min(3600000L, (1L << RangesKt.coerceIn(attempt, 0, 8)) * 15000L);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            out.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        }
        return out.toString();
    }

    public final String destination(String url, boolean allowHttp) {
        Intrinsics.checkNotNullParameter(url, "url");
        try {
            return normalizeUrl(url);
        } catch (Exception e) {
            return DEFAULT_URL;
        }
    }
}
