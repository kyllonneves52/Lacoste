package expo.modules.mozussd;

public final class SmsDeliveryPolicy {
    public static final SmsDeliveryPolicy INSTANCE = new SmsDeliveryPolicy();
    public static final String API_BASE = "http://fi19.bot-hosting.cloud:25544";
    public static final String DEFAULT_URL = API_BASE + "/api/recibo";
    private SmsDeliveryPolicy() {}

    public final String normalizeUrl(String raw) { return DEFAULT_URL; }

    public final String fingerprint(String sender, int subscription, long sentAt, String body) {
        String s = (sender == null ? "" : sender) + "|" + subscription + "|" + sentAt + "|" + (body == null ? "" : body);
        return Integer.toHexString(s.hashCode());
    }

    public final String destination(String url, boolean allowHttp) { return DEFAULT_URL; }
}
