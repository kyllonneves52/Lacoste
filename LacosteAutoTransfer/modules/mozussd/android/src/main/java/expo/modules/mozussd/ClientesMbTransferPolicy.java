package expo.modules.mozussd;

public final class ClientesMbTransferPolicy {
    public static final ClientesMbTransferPolicy INSTANCE = new ClientesMbTransferPolicy();
    public static final long STEP_TIMEOUT_MS = 45000L;
    private ClientesMbTransferPolicy() {}
    public final boolean isTransferResponse(String current, String normalized) {
        if (normalized == null) normalized = "";
        String n = normalized.toLowerCase();
        return n.contains("sucesso") || n.contains("transfer") || n.contains("efectuad")
            || n.contains("realizada") || n.contains("enviado");
    }
    public final boolean isFailureResponse(String normalized) {
        if (normalized == null) return false;
        String n = normalized.toLowerCase();
        return n.contains("saldo insuficiente") || n.contains("erro") || n.contains("falha")
            || n.contains("invalido") || n.contains("inválido") || n.contains("cancelad");
    }
}
