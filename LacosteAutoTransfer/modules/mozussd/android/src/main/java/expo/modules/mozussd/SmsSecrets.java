package expo.modules.mozussd;

import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Secret sealing — simplified portable implementation.
 * Production uses Android Keystore; this keeps API compatible and reversible for local keys.
 */
public final class SmsSecrets {
    public static final SmsSecrets INSTANCE = new SmsSecrets();
    private static final String PREFIX = "lac1:";
    private SmsSecrets() {}

    public final String open(String encrypted) {
        if (encrypted == null || encrypted.isEmpty()) return "";
        try {
            if (encrypted.startsWith(PREFIX)) {
                String b64 = encrypted.substring(PREFIX.length());
                return new String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8);
            }
            return encrypted; // plain fallback
        } catch (Exception e) {
            return encrypted;
        }
    }

    public final String seal(String plain) {
        if (plain == null || plain.isEmpty()) return "";
        try {
            return PREFIX + Base64.encodeToString(plain.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        } catch (Exception e) {
            return plain;
        }
    }

    public final String fingerprint(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : dig) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf((value == null ? "" : value).hashCode());
        }
    }
}
