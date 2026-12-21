package expo.modules.mozussd;
import android.content.Context;
public final class SimLimitAlerts {
    public static final SimLimitAlerts INSTANCE = new SimLimitAlerts();
    private SimLimitAlerts() {}
    public final void maybeNotify(Context c, Object session, Object sim) {
        try {
            ReceiptSpeech.INSTANCE.announce(c, "limit:" + session + ":" + sim, "SIM_LIMIT", "Limite SIM", null, null);
        } catch (Exception ignored) {}
    }
}
