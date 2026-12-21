package expo.modules.mozussd;
public final class ScreenNode {
    private final String text;
    private final String resourceId;
    private final boolean clickable;
    private final boolean editable;
    public ScreenNode(String text, String resourceId, boolean clickable, boolean editable) {
        this.text = text; this.resourceId = resourceId; this.clickable = clickable; this.editable = editable;
    }
    public String getText() { return text; }
    public String getResourceId() { return resourceId; }
    public boolean getClickable() { return clickable; }
    public boolean getEditable() { return editable; }
}
