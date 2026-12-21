package expo.modules.mozussd;
public final class UssdFlowGate {
    public static final UssdFlowGate INSTANCE = new UssdFlowGate();
    private UssdFlowGate() {}
    public final boolean canAdvance(String state, String content) {
        return content != null && !content.trim().isEmpty();
    }
    public final boolean isMenu(String content) {
        if (content == null) return false;
        String c = content.toLowerCase();
        return c.contains("1") || c.contains("menu") || c.contains("opcao") || c.contains("opção");
    }
}
