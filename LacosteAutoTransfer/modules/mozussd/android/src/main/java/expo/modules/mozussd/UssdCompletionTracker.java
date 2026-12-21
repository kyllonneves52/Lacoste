package expo.modules.mozussd;
public final class UssdCompletionTracker {
    public static final UssdCompletionTracker INSTANCE = new UssdCompletionTracker();
    private boolean completed;
    private String lastContent = "";
    private UssdCompletionTracker() {}
    public final void reset() { completed = false; lastContent = ""; }
    public final void observe(String content) {
        if (content != null) lastContent = content;
        CarrierOutcome o = CarrierOutcome.fromText(content);
        if (o == CarrierOutcome.SUCCESS || o == CarrierOutcome.FAILURE) completed = true;
    }
    public final boolean isCompleted() { return completed; }
    public final String getLastContent() { return lastContent; }
}
