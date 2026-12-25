package expo.modules.mozussd;

/** A single input step in a USSD interaction. Java twin for reliable APK inclusion. */
public final class UssdStep {
    public final String input;
    public final String expect;

    public UssdStep(String input) {
        this(input, null);
    }

    public UssdStep(String input, String expect) {
        this.input = input != null ? input : "";
        this.expect = expect;
    }

    public String getInput() { return input; }
    public String getExpect() { return expect; }
}
