package expo.modules.mozussd;

public final class OutgoingSmsPolicy {
    public static final OutgoingSmsPolicy INSTANCE = new OutgoingSmsPolicy();
    private OutgoingSmsPolicy() {}
    public final long backoffMs(int attempts) {
        int a = Math.max(0, Math.min(attempts - 1, 5));
        return Math.min(900000L, (1L << a) * ClientesMbTransferPolicy.STEP_TIMEOUT_MS);
    }
    public final String fingerprint(String numero, String mensagem) {
        String n = numero == null ? "" : numero.trim();
        String m = mensagem == null ? "" : mensagem.trim();
        return Integer.toHexString((n + "|" + m).hashCode());
    }
}
