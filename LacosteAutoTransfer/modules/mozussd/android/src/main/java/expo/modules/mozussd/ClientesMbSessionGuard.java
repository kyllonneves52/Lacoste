package expo.modules.mozussd;

public final class ClientesMbSessionGuard {
    public static final ClientesMbSessionGuard INSTANCE = new ClientesMbSessionGuard();
    private String stage = "IDLE";
    private long stageStarted = 0L;
    private String mode = "";
    private ClientesMbSessionGuard() {}
    public final String getStage() { return stage; }
    public final String getMode() { return mode; }
    public final void begin(String mode, String stage) {
        this.mode = mode == null ? "" : mode;
        this.stage = stage == null ? "IDLE" : stage;
        this.stageStarted = System.currentTimeMillis();
    }
    public final void advance(String stage) {
        this.stage = stage == null ? this.stage : stage;
        this.stageStarted = System.currentTimeMillis();
    }
    public final boolean timedOut() {
        return System.currentTimeMillis() - stageStarted > ClientesMbTransferPolicy.STEP_TIMEOUT_MS;
    }
    public final void clear() {
        stage = "IDLE";
        mode = "";
        stageStarted = 0L;
    }
}
