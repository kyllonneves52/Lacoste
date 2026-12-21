package expo.modules.mozussd;

import android.content.Context;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

public final class UssdSession {
    public static final UssdSession INSTANCE = new UssdSession();
    public enum State { IDLE, RUNNING, COMPLETED, SUCCESS, FAILED, UNKNOWN, CANCELLED }

    private State state = State.IDLE;
    private UssdSession() {}

    public final void restoreInterrupted(Context c) {}
    public final boolean active() { return state == State.RUNNING; }
    public final Map<String, Object> snapshot() {
        Map<String, Object> m = new HashMap<>();
        m.put("state", state.name());
        return m;
    }
    public final Map<String, Object> start(Context c, String code, int sim, List steps, String mode, String jobId, boolean awaitCarrier) {
        state = State.RUNNING;
        Map<String, Object> m = new HashMap<>();
        m.put("state", "RUNNING");
        m.put("sessionId", jobId);
        return m;
    }
    public final Map<String, Object> start(Context c, String code, int sim, List steps, String mode, String jobId, boolean awaitCarrier, boolean requireExpected, String expect) {
        return start(c, code, sim, steps, mode, jobId, awaitCarrier);
    }
    public final Map finish(State s, String detail) {
        state = s == null ? State.COMPLETED : s;
        Map<String, Object> m = new HashMap<>();
        m.put("state", state.name());
        return m;
    }
    public final Object cancel() {
        state = State.CANCELLED;
        return snapshot();
    }
    public final void onPopup(Object popup) {}
    public final boolean hasSession() { return active(); }
}
