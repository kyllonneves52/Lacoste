package expo.modules.mozussd;

import com.facebook.react.views.textinput.ReactTextInputShadowNode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000*\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0005\n\u0002\u0010\u000b\n\u0002\b\u0004\n\u0002\u0010 \n\u0002\b&\n\u0002\u0010\b\n\u0002\b\u0002\b\u0086\b\u0018\u00002\u00020\u0001By\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0004\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0005\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0006\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0007\u001a\u00020\u0003\u0012\b\b\u0002\u0010\b\u001a\u00020\t\u0012\b\b\u0002\u0010\n\u001a\u00020\t\u0012\b\b\u0002\u0010\u000b\u001a\u00020\t\u0012\b\b\u0002\u0010\f\u001a\u00020\t\u0012\u000e\b\u0002\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00000\u000e\u0012\b\b\u0002\u0010\u000f\u001a\u00020\u0003¢\u0006\u0004\b\u0010\u0010\u0011J\f\u0010 \u001a\b\u0012\u0004\u0012\u00020\u00000\u000eJ\u0014\u0010!\u001a\b\u0012\u0004\u0012\u00020\u00000\u000e2\u0006\u0010\"\u001a\u00020\u0003J\u0006\u0010#\u001a\u00020\tJ\u0006\u0010$\u001a\u00020\tJ\u0006\u0010%\u001a\u00020\u0003J\t\u0010&\u001a\u00020\u0003HÆ\u0003J\t\u0010'\u001a\u00020\u0003HÆ\u0003J\t\u0010(\u001a\u00020\u0003HÆ\u0003J\t\u0010)\u001a\u00020\u0003HÆ\u0003J\t\u0010*\u001a\u00020\u0003HÆ\u0003J\t\u0010+\u001a\u00020\tHÆ\u0003J\t\u0010,\u001a\u00020\tHÆ\u0003J\t\u0010-\u001a\u00020\tHÆ\u0003J\t\u0010.\u001a\u00020\tHÆ\u0003J\u000f\u0010/\u001a\b\u0012\u0004\u0012\u00020\u00000\u000eHÆ\u0003J\t\u00100\u001a\u00020\u0003HÆ\u0003J}\u00101\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00032\b\b\u0002\u0010\u0005\u001a\u00020\u00032\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u00032\b\b\u0002\u0010\b\u001a\u00020\t2\b\b\u0002\u0010\n\u001a\u00020\t2\b\b\u0002\u0010\u000b\u001a\u00020\t2\b\b\u0002\u0010\f\u001a\u00020\t2\u000e\b\u0002\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00000\u000e2\b\b\u0002\u0010\u000f\u001a\u00020\u0003HÆ\u0001J\u0013\u00102\u001a\u00020\t2\b\u00103\u001a\u0004\u0018\u00010\u0001HÖ\u0003J\t\u00104\u001a\u000205HÖ\u0001J\t\u00106\u001a\u00020\u0003HÖ\u0001R\u0011\u0010\u0002\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0012\u0010\u0013R\u0011\u0010\u0004\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0014\u0010\u0013R\u0011\u0010\u0005\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0015\u0010\u0013R\u0011\u0010\u0006\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0016\u0010\u0013R\u0011\u0010\u0007\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0017\u0010\u0013R\u0011\u0010\b\u001a\u00020\t¢\u0006\b\n\u0000\u001a\u0004\b\u0018\u0010\u0019R\u0011\u0010\n\u001a\u00020\t¢\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u0019R\u0011\u0010\u000b\u001a\u00020\t¢\u0006\b\n\u0000\u001a\u0004\b\u001b\u0010\u0019R\u0011\u0010\f\u001a\u00020\t¢\u0006\b\n\u0000\u001a\u0004\b\u001c\u0010\u0019R\u0017\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00000\u000e¢\u0006\b\n\u0000\u001a\u0004\b\u001d\u0010\u001eR\u0011\u0010\u000f\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u001f\u0010\u0013¨\u00067"}, d2 = {"Lexpo/modules/mozussd/ScreenNode;", "", "path", "", ReactTextInputShadowNode.PROP_TEXT, "description", "resourceId", "className", "editable", "", "clickable", "enabled", "visible", "children", "", "sourcePackage", "<init>", "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ZZZZLjava/util/List;Ljava/lang/String;)V", "getPath", "()Ljava/lang/String;", "getText", "getDescription", "getResourceId", "getClassName", "getEditable", "()Z", "getClickable", "getEnabled", "getVisible", "getChildren", "()Ljava/util/List;", "getSourcePackage", "descendants", "ownedDescendants", "owner", "input", "button", "label", "component1", "component2", "component3", "component4", "component5", "component6", "component7", "component8", "component9", "component10", "component11", "copy", "equals", "other", "hashCode", "", "toString", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final /* data */ class ScreenNode {
    private final List<ScreenNode> children;
    private final String className;
    private final boolean clickable;
    private final String description;
    private final boolean editable;
    private final boolean enabled;
    private final String path;
    private final String resourceId;
    private final String sourcePackage;
    private final String text;
    private final boolean visible;

    public static /* synthetic */ ScreenNode copy$default(ScreenNode screenNode, String str, String str2, String str3, String str4, String str5, boolean z, boolean z2, boolean z3, boolean z4, List list, String str6, int i, Object obj) {
        if ((i & 1) != 0) {
            str = screenNode.path;
        }
        if ((i & 2) != 0) {
            str2 = screenNode.text;
        }
        if ((i & 4) != 0) {
            str3 = screenNode.description;
        }
        if ((i & 8) != 0) {
            str4 = screenNode.resourceId;
        }
        if ((i & 16) != 0) {
            str5 = screenNode.className;
        }
        if ((i & 32) != 0) {
            z = screenNode.editable;
        }
        if ((i & 64) != 0) {
            z2 = screenNode.clickable;
        }
        if ((i & 128) != 0) {
            z3 = screenNode.enabled;
        }
        if ((i & 256) != 0) {
            z4 = screenNode.visible;
        }
        if ((i & 512) != 0) {
            list = screenNode.children;
        }
        if ((i & 1024) != 0) {
            str6 = screenNode.sourcePackage;
        }
        List list2 = list;
        String str7 = str6;
        boolean z5 = z3;
        boolean z6 = z4;
        boolean z7 = z;
        boolean z8 = z2;
        String str8 = str5;
        String str9 = str3;
        return screenNode.copy(str, str2, str9, str4, str8, z7, z8, z5, z6, list2, str7);
    }

    /* renamed from: component1, reason: from getter */
    public final String getPath() {
        return this.path;
    }

    public final List<ScreenNode> component10() {
        return this.children;
    }

    /* renamed from: component11, reason: from getter */
    public final String getSourcePackage() {
        return this.sourcePackage;
    }

    /* renamed from: component2, reason: from getter */
    public final String getText() {
        return this.text;
    }

    /* renamed from: component3, reason: from getter */
    public final String getDescription() {
        return this.description;
    }

    /* renamed from: component4, reason: from getter */
    public final String getResourceId() {
        return this.resourceId;
    }

    /* renamed from: component5, reason: from getter */
    public final String getClassName() {
        return this.className;
    }

    /* renamed from: component6, reason: from getter */
    public final boolean getEditable() {
        return this.editable;
    }

    /* renamed from: component7, reason: from getter */
    public final boolean getClickable() {
        return this.clickable;
    }

    /* renamed from: component8, reason: from getter */
    public final boolean getEnabled() {
        return this.enabled;
    }

    /* renamed from: component9, reason: from getter */
    public final boolean getVisible() {
        return this.visible;
    }

    public final ScreenNode copy(String path, String text, String description, String resourceId, String className, boolean editable, boolean clickable, boolean enabled, boolean visible, List<ScreenNode> children, String sourcePackage) {
        Intrinsics.checkNotNullParameter(path, "path");
        Intrinsics.checkNotNullParameter(text, "text");
        Intrinsics.checkNotNullParameter(description, "description");
        Intrinsics.checkNotNullParameter(resourceId, "resourceId");
        Intrinsics.checkNotNullParameter(className, "className");
        Intrinsics.checkNotNullParameter(children, "children");
        Intrinsics.checkNotNullParameter(sourcePackage, "sourcePackage");
        return new ScreenNode(path, text, description, resourceId, className, editable, clickable, enabled, visible, children, sourcePackage);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ScreenNode)) {
            return false;
        }
        ScreenNode screenNode = (ScreenNode) other;
        return Intrinsics.areEqual(this.path, screenNode.path) && Intrinsics.areEqual(this.text, screenNode.text) && Intrinsics.areEqual(this.description, screenNode.description) && Intrinsics.areEqual(this.resourceId, screenNode.resourceId) && Intrinsics.areEqual(this.className, screenNode.className) && this.editable == screenNode.editable && this.clickable == screenNode.clickable && this.enabled == screenNode.enabled && this.visible == screenNode.visible && Intrinsics.areEqual(this.children, screenNode.children) && Intrinsics.areEqual(this.sourcePackage, screenNode.sourcePackage);
    }

    public int hashCode() {
        return (((((((((((((((((((this.path.hashCode() * 31) + this.text.hashCode()) * 31) + this.description.hashCode()) * 31) + this.resourceId.hashCode()) * 31) + this.className.hashCode()) * 31) + Boolean.hashCode(this.editable)) * 31) + Boolean.hashCode(this.clickable)) * 31) + Boolean.hashCode(this.enabled)) * 31) + Boolean.hashCode(this.visible)) * 31) + this.children.hashCode()) * 31) + this.sourcePackage.hashCode();
    }

    public String toString() {
        return "ScreenNode(path=" + this.path + ", text=" + this.text + ", description=" + this.description + ", resourceId=" + this.resourceId + ", className=" + this.className + ", editable=" + this.editable + ", clickable=" + this.clickable + ", enabled=" + this.enabled + ", visible=" + this.visible + ", children=" + this.children + ", sourcePackage=" + this.sourcePackage + ")";
    }

    public ScreenNode(String path, String text, String description, String resourceId, String className, boolean z, boolean z2, boolean z3, boolean z4, List<ScreenNode> children, String sourcePackage) {
        Intrinsics.checkNotNullParameter(path, "path");
        Intrinsics.checkNotNullParameter(text, "text");
        Intrinsics.checkNotNullParameter(description, "description");
        Intrinsics.checkNotNullParameter(resourceId, "resourceId");
        Intrinsics.checkNotNullParameter(className, "className");
        Intrinsics.checkNotNullParameter(children, "children");
        Intrinsics.checkNotNullParameter(sourcePackage, "sourcePackage");
        this.path = path;
        this.text = text;
        this.description = description;
        this.resourceId = resourceId;
        this.className = className;
        this.editable = z;
        this.clickable = z2;
        this.enabled = z3;
        this.visible = z4;
        this.children = children;
        this.sourcePackage = sourcePackage;
    }

    public /* synthetic */ ScreenNode(String str, String str2, String str3, String str4, String str5, boolean z, boolean z2, boolean z3, boolean z4, List list, String str6, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, (i & 2) != 0 ? "" : str2, (i & 4) != 0 ? "" : str3, (i & 8) != 0 ? "" : str4, (i & 16) != 0 ? "" : str5, (i & 32) != 0 ? false : z, (i & 64) != 0 ? false : z2, (i & 128) != 0 ? true : z3, (i & 256) != 0 ? true : z4, (i & 512) != 0 ? CollectionsKt.emptyList() : list, (i & 1024) != 0 ? "" : str6);
    }

    public final String getPath() {
        return this.path;
    }

    public final String getText() {
        return this.text;
    }

    public final String getDescription() {
        return this.description;
    }

    public final String getResourceId() {
        return this.resourceId;
    }

    public final String getClassName() {
        return this.className;
    }

    public final boolean getEditable() {
        return this.editable;
    }

    public final boolean getClickable() {
        return this.clickable;
    }

    public final boolean getEnabled() {
        return this.enabled;
    }

    public final boolean getVisible() {
        return this.visible;
    }

    public final List<ScreenNode> getChildren() {
        return this.children;
    }

    public final String getSourcePackage() {
        return this.sourcePackage;
    }

    public final List<ScreenNode> descendants() {
        if (!this.visible) {
            return CollectionsKt.emptyList();
        }
        List listOf = CollectionsKt.listOf(this);
        List<ScreenNode> list = this.children;
        ArrayList arrayList = new ArrayList();
        Iterator<T> it = list.iterator();
        while (it.hasNext()) {
            CollectionsKt.addAll(arrayList, ((ScreenNode) it.next()).descendants());
        }
        return CollectionsKt.plus((Collection) listOf, (Iterable) arrayList);
    }

    public final List<ScreenNode> ownedDescendants(String owner) {
        Intrinsics.checkNotNullParameter(owner, "owner");
        if (!this.visible || (!StringsKt.isBlank(this.sourcePackage) && !Intrinsics.areEqual(this.sourcePackage, owner) && !Intrinsics.areEqual(this.sourcePackage, "android"))) {
            return CollectionsKt.emptyList();
        }
        List listOf = CollectionsKt.listOf(this);
        List<ScreenNode> list = this.children;
        ArrayList arrayList = new ArrayList();
        Iterator<T> it = list.iterator();
        while (it.hasNext()) {
            CollectionsKt.addAll(arrayList, ((ScreenNode) it.next()).ownedDescendants(owner));
        }
        return CollectionsKt.plus((Collection) listOf, (Iterable) arrayList);
    }

    public final boolean input() {
        return this.editable || StringsKt.contains(this.className, "EditText", true);
    }

    public final boolean button() {
        if (!StringsKt.contains(this.className, "Button", true)) {
            if (!new Regex("button[123]").matches(StringsKt.substringAfterLast$default(this.resourceId, '/', (String) null, 2, (Object) null))) {
                return false;
            }
        }
        return true;
    }

    public final String label() {
        return UssdFlowPolicyKt.normalized(this.text + " " + this.description);
    }
}
