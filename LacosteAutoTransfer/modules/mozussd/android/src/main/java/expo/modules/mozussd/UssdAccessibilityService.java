package expo.modules.mozussd;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

/**
 * Accessibility service for USSD dialog automation.
 * Rewritten clean from DEX classes3 (expo.modules.mozussd.UssdAccessibilityService).
 */
public final class UssdAccessibilityService extends AccessibilityService {
    public static final UssdAccessibilityService INSTANCE = new UssdAccessibilityService();
    public static volatile UssdAccessibilityService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable scan = this::scanOnce;

    public final boolean isEnabled(Context c) {
        try {
            String enabled = android.provider.Settings.Secure.getString(
                c.getContentResolver(), android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            String pkg = c.getPackageName();
            return enabled != null && (enabled.contains(pkg) || enabled.contains("UssdAccessibilityService"));
        } catch (Exception e) {
            return false;
        }
    }

    public final UssdAccessibilityService getInstance() {
        return instance;
    }

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
        info.notificationTimeout = 100;
        setServiceInfo(info);
        handler.post(scan);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        handler.removeCallbacks(scan);
        handler.post(scan);
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (instance == this) instance = null;
        super.onDestroy();
    }

    private void scanOnce() {
        try {
            if (!UssdSession.INSTANCE.active()) return;
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root == null) return;
            try {
                CharSequence pkg = root.getPackageName();
                String packageName = pkg == null ? "" : pkg.toString().toLowerCase(java.util.Locale.ROOT);
                // Android USSD dialogs are hosted by telephony/system UI. Never
                // inspect or type into an arbitrary app window.
                boolean telephonyWindow = packageName.contains("phone")
                    || packageName.contains("telecom")
                    || packageName.contains("systemui");
                UssdPopup popup = telephonyWindow ? UssdPopup.fromRoot(root) : null;
                if (popup != null) UssdSession.INSTANCE.onPopup(popup);
            } finally {
                root.recycle();
            }
        } catch (Exception ignored) {
        } finally {
            if (UssdSession.INSTANCE.active()) {
                handler.postDelayed(scan, 400L);
            }
        }
    }

    public final boolean clickByText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try {
            CharSequence pkg = root.getPackageName();
            String packageName = pkg == null ? "" : pkg.toString().toLowerCase(java.util.Locale.ROOT);
            if (!(packageName.contains("phone") || packageName.contains("telecom") || packageName.contains("systemui"))) return false;
            List<AccessibilityNodeInfo> nodes = new ArrayList<>();
            collectMatching(root, text, nodes);
            for (AccessibilityNodeInfo n : nodes) {
                if (n != null && n.isClickable()) {
                    boolean ok = n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    n.recycle();
                    if (ok) return true;
                }
                if (n != null) n.recycle();
            }
        } finally {
            root.recycle();
        }
        return false;
    }

    public final boolean setInputText(String value) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        try {
            CharSequence pkg = root.getPackageName();
            String packageName = pkg == null ? "" : pkg.toString().toLowerCase(java.util.Locale.ROOT);
            if (!(packageName.contains("phone") || packageName.contains("telecom") || packageName.contains("systemui"))) return false;
            List<AccessibilityNodeInfo> edits = findEditable(root, new ArrayList<>());
            for (AccessibilityNodeInfo n : edits) {
                android.os.Bundle args = new android.os.Bundle();
                args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
                if (n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                    n.recycle();
                    return true;
                }
                n.recycle();
            }
        } finally {
            root.recycle();
        }
        return false;
    }

    private void collectMatching(AccessibilityNodeInfo node, String wanted, List<AccessibilityNodeInfo> out) {
        if (node == null) return;
        CharSequence t = node.getText();
        CharSequence d = node.getContentDescription();
        String w = wanted == null ? "" : wanted.trim();
        if (node.isClickable() && ((t != null && t.toString().trim().equalsIgnoreCase(w)) || (d != null && d.toString().trim().equalsIgnoreCase(w)))) {
            out.add(AccessibilityNodeInfo.obtain(node));
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) { collectMatching(child, wanted, out); child.recycle(); }
        }
    }

    private List<AccessibilityNodeInfo> findEditable(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> out) {
        if (node == null) return out;
        if (node.isEditable()) out.add(AccessibilityNodeInfo.obtain(node));
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                findEditable(child, out);
                child.recycle();
            }
        }
        return out;
    }
}
