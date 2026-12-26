package com.lacoste.auto;

import android.content.Context;
import android.content.SharedPreferences;
import expo.modules.mozussd.MozUssdFacade;
import java.util.Map;

/**
 * Gate de licença real:
 * - token + baseUrl ativos
 * - data de expiração (Prefs + sessão) ainda no futuro
 * Sem isto, discar USSD e processar fila ficam bloqueados.
 */
public final class LicenseManager {
    private LicenseManager() {}

    private static boolean expired(String expiresAt) {
        if (expiresAt == null || expiresAt.trim().isEmpty()) return false;
        String s = expiresAt.trim();
        try {
            long exp = java.time.Instant.parse(s).toEpochMilli();
            return System.currentTimeMillis() > exp;
        } catch (Exception ignored) {}
        try {
            long exp = java.time.OffsetDateTime.parse(s).toInstant().toEpochMilli();
            return System.currentTimeMillis() > exp;
        } catch (Exception ignored) {}
        // epoch millis as string
        try {
            long exp = Long.parseLong(s);
            if (exp > 1_000_000_000_000L) return System.currentTimeMillis() > exp;
        } catch (Exception ignored) {}
        return false;
    }

    public static boolean estaAtivado(Context context) {
        try {
            Context app = context.getApplicationContext();

            // 1) Sessão gravada pelo React (activate.tsx → SharedPreferences via native bridge ou Prefs)
            try {
                String exp1 = Prefs.getDeviceExpiresAt(app);
                if (expired(exp1)) return false;
            } catch (Throwable ignored) {}

            SharedPreferences session = app.getSharedPreferences("lacoste_session", Context.MODE_PRIVATE);
            if (expired(session.getString("license_expires_at", ""))) return false;

            // 2) Remote config (token + API)
            Map<String, Object> cfg = MozUssdFacade.remoteConfig(app);
            String token = String.valueOf(cfg.get("deviceToken") == null ? "" : cfg.get("deviceToken")).trim();
            String base = String.valueOf(cfg.get("baseUrl") == null ? "" : cfg.get("baseUrl")).trim();
            if (token.isEmpty() || base.isEmpty()) return false;
            if (!Boolean.TRUE.equals(cfg.get("enabled"))) return false;

            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
