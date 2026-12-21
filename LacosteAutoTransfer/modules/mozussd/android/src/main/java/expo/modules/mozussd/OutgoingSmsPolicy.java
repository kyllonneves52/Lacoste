package expo.modules.mozussd;

import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import kotlin.text.Charsets;
import kotlin.text.Regex;

public final class OutgoingSmsPolicy {
    public static final long CALLBACK_TIMEOUT = 600000L;
    public static final OutgoingSmsPolicy INSTANCE = new OutgoingSmsPolicy();

    private OutgoingSmsPolicy() {
    }

    public final long retryDelay(int attempts) {
        return Math.min(900000L, (1L << RangesKt.coerceIn(attempts - 1, 0, 5)) * ClientesMbTransferPolicy.STEP_TIMEOUT_MS);
    }

    public final boolean number(String value) {
        Intrinsics.checkNotNullParameter(value, "value");
        return new Regex("2588[2-8][0-9]{7}").matches(value);
    }

    /** True when every part has reported a result (no null pending). */
    public final boolean complete(List<Integer> results) {
        Intrinsics.checkNotNullParameter(results, "results");
        if (results.isEmpty()) return false;
        for (Integer r : results) {
            if (r == null) return false;
        }
        return true;
    }

    /** True when complete and at least one part failed (not RESULT_OK / -1). */
    public final boolean failed(List<Integer> results) {
        Intrinsics.checkNotNullParameter(results, "results");
        if (!complete(results)) return false;
        for (Integer r : results) {
            if (r != null && r.intValue() != -1) return true;
        }
        return false;
    }

    public final String hash(String text) {
        Intrinsics.checkNotNullParameter(text, "text");
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(text.getBytes(Charsets.UTF_8)));
        } catch (Exception e) {
            return "";
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder out = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            out.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        }
        return out.toString();
    }
}
