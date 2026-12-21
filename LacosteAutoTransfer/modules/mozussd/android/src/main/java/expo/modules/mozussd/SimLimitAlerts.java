package expo.modules.mozussd;

import android.content.Context;

public final class SimLimitAlerts {
    public static final SimLimitAlerts INSTANCE = new SimLimitAlerts();
    private SimLimitAlerts() {}
    public final void maybeNotify(Context c, Object session, Object sim) {
        try {
            String id = "limit:" + String.valueOf(session) + ":" + String.valueOf(sim);
            ReceiptSpeech.INSTANCE.announce(c, id, "SIM_LIMIT", "Limite de SIM", null, null);
        } catch (Exception ignored) {}
    }
}
