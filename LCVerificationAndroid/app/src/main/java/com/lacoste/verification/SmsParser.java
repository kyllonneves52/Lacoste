package com.lacoste.verification;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser de SMS de RECEBIMENTO (dinheiro a entrar).
 * Não usa comprovativo de envio (Transferiste).
 *
 * M-Pesa / Vodacom MZ (receber):
 *   Confirmado CI24H3X8Y9.
 *   Recebeste 150.00MT de JOAO SILVA 841234567.
 *
 * E-Mola / Movitel (receber) – variantes oficiais e de SMS reais:
 *   Recebeste 100.00 MT de MARIA.
 *   ID da transacao CI24.H3.X8Y9.
 *   Recebeste 20.00MT de ESSINETA FILIPE SIMBINE. ID da transacao PP261214.1218.c37727.
 *   Recebeu 175.00 MT de CLIENTE. ID da transaccao PP261214.2142.X77031.
 *   ID da transação / transacção / transacao / transaccao
 */
public final class SmsParser {

    // e-Mola: transacao | transação | transaccao | transacção
    private static final Pattern P_EMOLA_ID = Pattern.compile(
            "ID\\s+da\\s+transa(?:cc?|ç)[aã]?o\\s*[:#.-]?\\s*([A-Z0-9.]+)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_VODA_ID = Pattern.compile(
            "Confirmado\\s+([A-Z0-9.]+)",
            Pattern.CASE_INSENSITIVE);
    // Fallback IDs no padrão PP/CI/EM + data
    private static final Pattern P_FALLBACK_ID = Pattern.compile(
            "\\b((?:PP|CI|EM)[0-9]{6}\\.?[0-9]{0,4}\\.?[A-Za-z0-9]+)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_RECEBEU = Pattern.compile(
            "\\b(recebeste|recebeu|recebido|recebesteu|you have received|received)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_ENVIO = Pattern.compile(
            "\\btransferiste\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_VALOR_RECEBEU = Pattern.compile(
            "\\b(?:recebeste|recebeu|recebido|you have received)\\b[^\\d]{0,80}([0-9]+(?:[.,][0-9]+)?)\\s*MT",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_VALOR_ANTES = Pattern.compile(
            "([0-9]+(?:[.,][0-9]+)?)\\s*MT[^\\n]{0,80}\\b(?:recebeste|recebeu|recebido)\\b",
            Pattern.CASE_INSENSITIVE);

    private SmsParser() {}

    public static boolean isIncoming(String t) {
        if (t == null || t.trim().isEmpty()) return false;
        if (!P_RECEBEU.matcher(t).find()) return false;
        // Nunca tratar um SMS que descreve uma transferência enviada como recebimento.
        return !P_ENVIO.matcher(t).find();
    }

    public static String provider(String t) {
        if (!isIncoming(t)) return null;
        if (P_VODA_ID.matcher(t).find()) return "vodacom";
        if (P_EMOLA_ID.matcher(t).find()) return "emola";
        String low = t.toLowerCase();
        if (low.contains("m-pesa") || low.contains("mpesa") || low.contains("vodacom")) return "vodacom";
        if (low.contains("e-mola") || low.contains("emola") || low.contains("movitel")) return "emola";
        // Se tem ID de e-Mola no padrão PP/EM e valor, assume emola
        if (P_FALLBACK_ID.matcher(t).find() && (low.contains("id da trans") || low.contains("recebeste") || low.contains("recebeu")))
            return "emola";
        return null;
    }

    public static String id(String t) {
        if (t == null) return "";
        Matcher m = P_EMOLA_ID.matcher(t);
        if (m.find()) return clean(m.group(1));
        m = P_VODA_ID.matcher(t);
        if (m.find()) return clean(m.group(1));
        m = P_FALLBACK_ID.matcher(t);
        return m.find() ? clean(m.group(1)) : "";
    }

    public static String normalizeId(String id) {
        return id == null ? "" : id.replaceAll("[.\\s-]", "").trim().toUpperCase();
    }

    public static double value(String t) {
        if (t == null) return -1;
        Matcher m = P_VALOR_RECEBEU.matcher(t);
        boolean found = m.find();
        if (!found) {
            m = P_VALOR_ANTES.matcher(t);
            found = m.find();
        }
        if (!found) return -1;
        try {
            return Double.parseDouble(m.group(1).replace(',', '.'));
        } catch (Exception e) {
            return -1;
        }
    }

    private static String clean(String s) {
        if (s == null) return "";
        return s.replaceAll("[.\\s]+$", "").trim();
    }
}
