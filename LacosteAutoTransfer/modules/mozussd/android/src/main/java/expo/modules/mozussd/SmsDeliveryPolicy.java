package expo.modules.mozussd;
public final class SmsDeliveryPolicy {
    public static final SmsDeliveryPolicy INSTANCE = new SmsDeliveryPolicy();
    public static final String DEFAULT_URL = "https://automacao.mozchats.com/api/recibo";
    private SmsDeliveryPolicy() {}
    public final String normalizeUrl(String raw) {
        if (raw == null || raw.trim().isEmpty()) return DEFAULT_URL;
        String u = raw.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
        return u;
    }
    public final String fingerprint(String sender, int subscription, long sentAt, String body) {
        String s = (sender == null ? "" : sender) + "|" + subscription + "|" + sentAt + "|" + (body == null ? "" : body);
        return Integer.toHexString(s.hashCode());
    }
    public final String destination(String url, boolean allowHttp) {
        try { return normalizeUrl(url); } catch (Exception e) { return DEFAULT_URL; }
    }
}
