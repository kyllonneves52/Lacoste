package com.lacoste.auto;

import android.content.Context;
import expo.modules.mozussd.MozUssdFacade;
import java.util.Map;

/** Compatibility gate: uses the current Lacoste device pairing/token, not the example's licence system. */
public final class LicenseManager {
    private LicenseManager() {}
    public static boolean estaAtivado(Context context) {
        try {
            Map<String, Object> cfg = MozUssdFacade.remoteConfig(context);
            String token = String.valueOf(cfg.get("deviceToken") == null ? "" : cfg.get("deviceToken")).trim();
            String base = String.valueOf(cfg.get("baseUrl") == null ? "" : cfg.get("baseUrl")).trim();
            return Boolean.TRUE.equals(cfg.get("enabled")) && !token.isEmpty() && !base.isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }
}
