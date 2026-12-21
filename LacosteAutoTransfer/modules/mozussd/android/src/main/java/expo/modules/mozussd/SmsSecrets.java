package expo.modules.mozussd;

public final class SmsSecrets {
    public static final SmsSecrets INSTANCE = new SmsSecrets();
    private SmsSecrets() {}
    public final String open(String encrypted) {
        return encrypted == null ? "" : encrypted;
    }
    public final String seal(String plain) {
        return plain == null ? "" : plain;
    }
}
