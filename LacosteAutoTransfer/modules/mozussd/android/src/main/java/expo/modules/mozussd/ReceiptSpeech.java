package expo.modules.mozussd;

import android.content.Context;

public final class ReceiptSpeech {
    public static final ReceiptSpeech INSTANCE = new ReceiptSpeech();
    private ReceiptSpeech() {}
    public final void announce(Context c, String id, String type, String text, String status, String extra) {}
    public final void settingsChanged() {}
    public static void announce$default(ReceiptSpeech self, Context c, String id, String type, String text, String status, String extra, int mask, Object marker) {
        (self != null ? self : INSTANCE).announce(c, id, type, text, status, extra);
    }
}
