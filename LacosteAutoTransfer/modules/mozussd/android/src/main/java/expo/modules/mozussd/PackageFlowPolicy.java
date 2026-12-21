package expo.modules.mozussd;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PackageFlowPolicy {
    public static final PackageFlowPolicy INSTANCE = new PackageFlowPolicy();
    private PackageFlowPolicy() {}

    public final Double readBalance(String text, String label, String unit) {
        if (text == null || label == null || unit == null) return null;
        try {
            Pattern p = Pattern.compile("(?im)^\\s*" + Pattern.quote(label) + "\\s*:\\s*([0-9]+(?:[ .,\\u00a0][0-9]+)*)\\s*" + Pattern.quote(unit) + "\\b");
            Matcher m = p.matcher(text);
            if (!m.find()) return null;
            String raw = m.group(1).replace(" ", "").replace("\u00a0", "");
            if ("MB".equals(unit) && raw.matches("[0-9]{1,3}(?:[.,][0-9]{3})+")) {
                raw = raw.replace(".", "").replace(",", "");
            } else {
                raw = raw.replace(',', '.');
            }
            double v = Double.parseDouble(raw);
            if (v >= 0 && v <= 1e8) return v;
        } catch (Exception ignored) {}
        return null;
    }

    public final boolean result(String message, String number, double mb) {
        if (message == null) return false;
        return message.toLowerCase().contains("sucesso") || message.toLowerCase().contains("activado")
            || message.toLowerCase().contains("ativado");
    }
}
