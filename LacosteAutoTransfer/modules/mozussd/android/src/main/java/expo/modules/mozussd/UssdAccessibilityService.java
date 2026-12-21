package expo.modules.mozussd;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.view.accessibility.AccessibilityEvent;

public final class UssdAccessibilityService extends AccessibilityService {
    public static final UssdAccessibilityService INSTANCE = new UssdAccessibilityService();
    public static volatile UssdAccessibilityService instance;

    public final boolean isEnabled(Context c) {
        try {
            String enabled = android.provider.Settings.Secure.getString(c.getContentResolver(), android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return enabled != null && enabled.contains(c.getPackageName());
        } catch (Exception e) {
            return false;
        }
    }
    public final UssdAccessibilityService getInstance() { return instance; }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {}
    @Override public void onInterrupt() {}
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }
    @Override public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }
}
