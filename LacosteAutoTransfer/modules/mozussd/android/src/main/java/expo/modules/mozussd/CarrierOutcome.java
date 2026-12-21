package expo.modules.mozussd;

public enum CarrierOutcome {
    SUCCESS,
    FAILURE,
    UNKNOWN,
    PENDING;

    public static CarrierOutcome fromText(String text) {
        if (text == null) return UNKNOWN;
        String n = text.toLowerCase();
        if (n.contains("sucesso") || n.contains("efectuad") || n.contains("realizada") || n.contains("enviado")) return SUCCESS;
        if (n.contains("erro") || n.contains("falha") || n.contains("insuficiente") || n.contains("cancelad")) return FAILURE;
        return UNKNOWN;
    }
}
