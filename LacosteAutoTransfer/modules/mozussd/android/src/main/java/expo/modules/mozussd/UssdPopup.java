package expo.modules.mozussd;

import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

public final class UssdPopup {
    private final String content;
    private final boolean hasInput;
    private final boolean busy;
    private final boolean ussdWindow;

    public UssdPopup(String content, boolean hasInput, boolean busy) {
        this.content = content == null ? "" : content;
        this.hasInput = hasInput;
        this.busy = busy;
        this.ussdWindow = true;
    }

    public String getContent() { return content; }
    public boolean getHasInput() { return hasInput; }
    public boolean getBusy() { return busy; }
    public boolean isUssdWindow() { return ussdWindow; }
    public String getPrompt() { return content; }

    public static UssdPopup fromRoot(AccessibilityNodeInfo root) {
        if (root == null) return null;
        StringBuilder sb = new StringBuilder();
        boolean hasInput = false;
        collect(root, sb, new boolean[]{false});
        hasInput = sb.length() > 0 && (root.getClassName() != null);
        // detect editable
        hasInput = hasEditable(root);
        String text = sb.toString().trim();
        if (text.isEmpty() && !hasInput) return null;
        return new UssdPopup(text, hasInput, false);
    }

    private static void collect(AccessibilityNodeInfo n, StringBuilder sb, boolean[] flag) {
        if (n == null) return;
        CharSequence t = n.getText();
        if (t != null && t.length() > 0) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(t);
        }
        CharSequence d = n.getContentDescription();
        if (d != null && d.length() > 0 && (t == null || !d.toString().equals(t.toString()))) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(d);
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) {
                collect(c, sb, flag);
                c.recycle();
            }
        }
    }

    private static boolean hasEditable(AccessibilityNodeInfo n) {
        if (n == null) return false;
        if (n.isEditable()) return true;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) {
                boolean h = hasEditable(c);
                c.recycle();
                if (h) return true;
            }
        }
        return false;
    }
}
