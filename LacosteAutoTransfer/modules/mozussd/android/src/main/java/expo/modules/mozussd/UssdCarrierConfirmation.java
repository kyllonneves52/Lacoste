package expo.modules.mozussd;
public final class UssdCarrierConfirmation {
    public static final UssdCarrierConfirmation INSTANCE = new UssdCarrierConfirmation();
    private UssdCarrierConfirmation() {}
    public final CarrierOutcome classify(String text) {
        return CarrierOutcome.fromText(text);
    }
}
