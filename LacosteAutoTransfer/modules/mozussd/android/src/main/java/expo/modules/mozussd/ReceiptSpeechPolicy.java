package expo.modules.mozussd;
public final class ReceiptSpeechPolicy {
    public static final ReceiptSpeechPolicy INSTANCE = new ReceiptSpeechPolicy();
    private ReceiptSpeechPolicy() {}
    public final String phrase(String type, String text, String status) {
        if (text != null && !text.isEmpty()) return text;
        return type == null ? "" : type;
    }
}
