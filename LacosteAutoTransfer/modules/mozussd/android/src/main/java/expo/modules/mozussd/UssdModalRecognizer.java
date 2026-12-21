package expo.modules.mozussd;
public final class UssdModalRecognizer {
    public static final UssdModalRecognizer INSTANCE = new UssdModalRecognizer();
    private UssdModalRecognizer() {}
    public final boolean isUssdDialog(String content) {
        if (content == null) return false;
        String c = content.toLowerCase();
        return c.contains("ussd") || c.contains("menu") || c.contains("opcao") || c.contains("opção")
            || c.contains("digite") || c.contains("escolha") || c.contains("saldo");
    }
}
