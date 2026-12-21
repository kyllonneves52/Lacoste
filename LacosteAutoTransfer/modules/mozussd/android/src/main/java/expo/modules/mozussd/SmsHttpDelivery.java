package expo.modules.mozussd;

public final class SmsHttpDelivery {
    public static final SmsHttpDelivery INSTANCE = new SmsHttpDelivery();
    private SmsHttpDelivery() {}
    public final SmsHttpResult send(String url, String token, String smsId, byte[] body, int timeoutMs, boolean payment) {
        return new SmsHttpResult("UNCERTAIN", null, "", "stub delivery");
    }
}
