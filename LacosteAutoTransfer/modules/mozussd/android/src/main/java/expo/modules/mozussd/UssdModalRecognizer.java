package expo.modules.mozussd;

import com.facebook.react.views.textinput.ReactEditTextInputConnectionWrapper;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;
import kotlin.text.StringsKt;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u00008\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\"\n\u0002\u0010\u000e\n\u0002\b\u0004\n\u0002\u0010\u000b\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\b\n\u0002\b\u0007\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u001e\u0010\n\u001a\u00020\u000b2\u0006\u0010\f\u001a\u00020\u00062\f\u0010\r\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005H\u0002J\u0010\u0010\u000e\u001a\u00020\u000b2\u0006\u0010\u000f\u001a\u00020\u0010H\u0002J\u0010\u0010\u0007\u001a\u00020\u000b2\u0006\u0010\u000f\u001a\u00020\u0010H\u0002J\u0010\u0010\u0011\u001a\u00020\u000b2\u0006\u0010\u000f\u001a\u00020\u0010H\u0002JJ\u0010\u0012\u001a\u0004\u0018\u00010\u00132\u0006\u0010\u0014\u001a\u00020\u00102\u0006\u0010\u0015\u001a\u00020\u00062\u0006\u0010\u0016\u001a\u00020\u00172\f\u0010\u0018\u001a\b\u0012\u0004\u0012\u00020\u00060\u00052\u0006\u0010\u0019\u001a\u00020\u000b2\b\b\u0002\u0010\u001a\u001a\u00020\u000b2\b\b\u0002\u0010\u001b\u001a\u00020\u000bJ\u000e\u0010\u001c\u001a\u00020\u000b2\u0006\u0010\u001d\u001a\u00020\u0006R\u0014\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\b\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u0014\u0010\t\u001a\b\u0012\u0004\u0012\u00020\u00060\u0005X\u0082\u0004¢\u0006\u0002\n\u0000¨\u0006\u001e"}, d2 = {"Lexpo/modules/mozussd/UssdModalRecognizer;", "", "<init>", "()V", "ownPackages", "", "", "positive", "negative", "acknowledgements", "matches", "", "label", "words", "cancel", "node", "Lexpo/modules/mozussd/ScreenNode;", "dialogAnchor", "recognize", "Lexpo/modules/mozussd/UssdPopup;", "root", "packageName", "windowId", "", "trustedPackages", "dialogWindow", "ussdWindow", "receiptResponseWindow", "forbiddenInput", "resourceId", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdModalRecognizer {
    public static final UssdModalRecognizer INSTANCE = new UssdModalRecognizer();
    private static final Set<String> ownPackages = SetsKt.setOf((Object[]) new String[]{com.lacoste.auto.BuildConfig.APPLICATION_ID, "com.mozchats.vendaauto", "com.mozchats.mozussd"});
    private static final Set<String> positive = SetsKt.setOf((Object[]) new String[]{"enviar", "send", "ok", "okay", "continuar", "continue", "confirmar", "confirm", "responder", "reply", "submit", "submeter", "next", "seguinte", "done", "concluir"});
    private static final Set<String> negative = SetsKt.setOf((Object[]) new String[]{"cancelar", "cancel", "fechar", "close", "voltar", "back", "dismiss", "dispensar", "sair"});
    private static final Set<String> acknowledgements = SetsKt.setOf((Object[]) new String[]{"ok", "okay", "done", "concluir", "fechar", "close", "dismiss", "dispensar", "sair", "exit"});

    private UssdModalRecognizer() {
    }

    private final boolean matches(String label, Set<String> words) {
        List split = new Regex("[^a-z]+").split(label, 0);
        if ((split instanceof Collection) && split.isEmpty()) {
            return false;
        }
        Iterator it = split.iterator();
        while (it.hasNext()) {
            if (words.contains((String) it.next())) {
                return true;
            }
        }
        return false;
    }

    private final boolean cancel(ScreenNode node) {
        return matches(node.label(), negative) || StringsKt.endsWith$default(node.getResourceId(), "/button2", false, 2, (Object) null);
    }

    private final boolean positive(ScreenNode node) {
        if (!node.getVisible() || !node.getEnabled() || !node.getClickable() || cancel(node)) {
            return false;
        }
        String substringAfterLast$default = StringsKt.substringAfterLast$default(node.getResourceId(), '/', (String) null, 2, (Object) null);
        Locale ROOT = Locale.ROOT;
        Intrinsics.checkNotNullExpressionValue(ROOT, "ROOT");
        String lowerCase = substringAfterLast$default.toLowerCase(ROOT);
        Intrinsics.checkNotNullExpressionValue(lowerCase, "toLowerCase(...)");
        return (node.button() && matches(node.label(), positive)) || Intrinsics.areEqual(lowerCase, "button1") || SetsKt.setOf((Object[]) new String[]{"send", "send_button", "sendbutton", "positive", "positive_button"}).contains(lowerCase);
    }

    private final boolean dialogAnchor(ScreenNode node) {
        String substringAfterLast$default = StringsKt.substringAfterLast$default(node.getResourceId(), '/', (String) null, 2, (Object) null);
        Locale ROOT = Locale.ROOT;
        Intrinsics.checkNotNullExpressionValue(ROOT, "ROOT");
        String lowerCase = substringAfterLast$default.toLowerCase(ROOT);
        Intrinsics.checkNotNullExpressionValue(lowerCase, "toLowerCase(...)");
        return StringsKt.contains(node.getClassName(), "Dialog", true) || StringsKt.contains$default(lowerCase, "ussd", false, 2, (Object) null) || SetsKt.setOf((Object[]) new String[]{"parentpanel", "alert_dialog", "alertdialog", "dialog", "dialog_root", "dialog_layout", "ussd_dialog", "ussd_dialog_container", "ussdalert"}).contains(lowerCase);
    }

    public static /* synthetic */ UssdPopup recognize$default(UssdModalRecognizer ussdModalRecognizer, ScreenNode screenNode, String str, int i, Set set, boolean z, boolean z2, boolean z3, int i2, Object obj) {
        if ((i2 & 32) != 0) {
            z2 = false;
        }
        if ((i2 & 64) != 0) {
            z3 = false;
        }
        return ussdModalRecognizer.recognize(screenNode, str, i, set, z, z2, z3);
    }

    /* JADX WARN: Removed duplicated region for block: B:161:0x036e A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:172:0x038f A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:181:0x03ae  */
    /* JADX WARN: Removed duplicated region for block: B:191:0x03e9 A[LOOP:13: B:189:0x03e3->B:191:0x03e9, LOOP_END] */
    /* JADX WARN: Removed duplicated region for block: B:196:0x0424 A[LOOP:14: B:194:0x041e->B:196:0x0424, LOOP_END] */
    /* JADX WARN: Removed duplicated region for block: B:201:0x044d  */
    /* JADX WARN: Removed duplicated region for block: B:211:0x046c  */
    /* JADX WARN: Removed duplicated region for block: B:215:0x049c A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:223:0x04b0  */
    /* JADX WARN: Removed duplicated region for block: B:227:0x04be  */
    /* JADX WARN: Removed duplicated region for block: B:229:0x04c7  */
    /* JADX WARN: Removed duplicated region for block: B:231:0x04d5  */
    /* JADX WARN: Removed duplicated region for block: B:233:0x04dd  */
    /* JADX WARN: Removed duplicated region for block: B:236:0x04e7  */
    /* JADX WARN: Removed duplicated region for block: B:238:0x04ea  */
    /* JADX WARN: Removed duplicated region for block: B:240:0x04f2  */
    /* JADX WARN: Removed duplicated region for block: B:242:0x04f5  */
    /* JADX WARN: Removed duplicated region for block: B:244:0x04fd  */
    /* JADX WARN: Removed duplicated region for block: B:246:0x0500  */
    /* JADX WARN: Removed duplicated region for block: B:253:0x051a  */
    /* JADX WARN: Removed duplicated region for block: B:256:0x0537  */
    /* JADX WARN: Removed duplicated region for block: B:258:0x0549  */
    /* JADX WARN: Removed duplicated region for block: B:265:0x0563  */
    /* JADX WARN: Removed duplicated region for block: B:268:0x0572  */
    /* JADX WARN: Removed duplicated region for block: B:275:0x058b  */
    /* JADX WARN: Removed duplicated region for block: B:277:0x0592  */
    /* JADX WARN: Removed duplicated region for block: B:279:0x059c  */
    /* JADX WARN: Removed duplicated region for block: B:281:0x05a0  */
    /* JADX WARN: Removed duplicated region for block: B:291:0x0597  */
    /* JADX WARN: Removed duplicated region for block: B:292:0x058e  */
    /* JADX WARN: Removed duplicated region for block: B:295:0x0543  */
    /* JADX WARN: Removed duplicated region for block: B:297:0x04fa  */
    /* JADX WARN: Removed duplicated region for block: B:298:0x04ef  */
    /* JADX WARN: Removed duplicated region for block: B:299:0x04e2  */
    /* JADX WARN: Removed duplicated region for block: B:300:0x04da  */
    /* JADX WARN: Removed duplicated region for block: B:301:0x04d1  */
    /* JADX WARN: Removed duplicated region for block: B:302:0x04c4  */
    /* JADX WARN: Removed duplicated region for block: B:307:0x04a8 A[ADDED_TO_REGION, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:311:0x0482  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
    */
    public final UssdPopup recognize(ScreenNode root, String packageName, int windowId, Set<String> trustedPackages, boolean dialogWindow, boolean ussdWindow, boolean receiptResponseWindow) {
        Object obj;
        Object obj2;
        char c;
        Object obj3;
        int i;
        int i2;
        boolean z;
        ScreenNode screenNode;
        List list;
        String str;
        Iterator it;
        Iterator it2;
        Iterator<T> it3;
        boolean z2;
        ScreenNode screenNode2;
        ArrayList arrayList;
        String str2;
        String text;
        String resourceId;
        String resourceId2;
        String str3;
        String joinToString$default;
        ScreenNode screenNode3;
        String str4;
        String str5;
        String str6;
        String str7;
        String str8;
        boolean z3;
        String text2;
        String text3;
        String text4;
        String resourceId3;
        char c2;
        String packageName2 = packageName;
        Intrinsics.checkNotNullParameter(root, "root");
        Intrinsics.checkNotNullParameter(packageName2, "packageName");
        Intrinsics.checkNotNullParameter(trustedPackages, "trustedPackages");
        if (ownPackages.contains(packageName2) || !trustedPackages.contains(packageName2)) {
            return null;
        }
        List<ScreenNode> ownedDescendants = root.ownedDescendants(packageName);
        ArrayList arrayList2 = new ArrayList();
        for (Object obj4 : ownedDescendants) {
            ScreenNode screenNode4 = (ScreenNode) obj4;
            if (!screenNode4.getChildren().isEmpty() && INSTANCE.dialogAnchor(screenNode4)) {
                arrayList2.add(obj4);
            }
        }
        List sortedWith = CollectionsKt.sortedWith(arrayList2, new Comparator() { // from class: expo.modules.mozussd.UssdModalRecognizer$recognize$$inlined$sortedByDescending$1
            /* JADX WARN: Multi-variable type inference failed */
            @Override // java.util.Comparator
            public final int compare(T t, T t2) {
                return ComparisonsKt.compareValues(Integer.valueOf(((ScreenNode) t2).getPath().length()), Integer.valueOf(((ScreenNode) t).getPath().length()));
            }
        });
        List plus = CollectionsKt.plus((Collection) sortedWith, (Iterable) (dialogWindow ? CollectionsKt.listOf(root) : CollectionsKt.emptyList()));
        HashSet hashSet = new HashSet();
        ArrayList<ScreenNode> arrayList3 = new ArrayList();
        for (Object obj5 : plus) {
            if (hashSet.add(((ScreenNode) obj5).getPath())) {
                arrayList3.add(obj5);
            }
        }
        for (ScreenNode screenNode5 : arrayList3) {
            List<ScreenNode> ownedDescendants2 = screenNode5.ownedDescendants(packageName2);
            ArrayList arrayList4 = new ArrayList();
            for (Object obj6 : ownedDescendants2) {
                if (((ScreenNode) obj6).input()) {
                    arrayList4.add(obj6);
                }
            }
            ArrayList arrayList5 = arrayList4;
            if (arrayList5.size() <= 1) {
                ArrayList arrayList6 = arrayList5;
                if (!(arrayList6 instanceof Collection) || !arrayList6.isEmpty()) {
                    Iterator it4 = arrayList6.iterator();
                    while (it4.hasNext()) {
                        if (INSTANCE.forbiddenInput(((ScreenNode) it4.next()).getResourceId())) {
                            break;
                        }
                    }
                }
                Iterator<T> it5 = ownedDescendants2.iterator();
                while (true) {
                    if (!it5.hasNext()) {
                        obj = null;
                        break;
                    }
                    obj = it5.next();
                    if (INSTANCE.positive((ScreenNode) obj)) {
                        break;
                    }
                }
                ScreenNode screenNode6 = (ScreenNode) obj;
                Iterator<T> it6 = ownedDescendants2.iterator();
                while (true) {
                    if (!it6.hasNext()) {
                        obj2 = null;
                        break;
                    }
                    obj2 = it6.next();
                    ScreenNode screenNode7 = (ScreenNode) obj2;
                    if (screenNode7.getClickable() && screenNode7.getEnabled() && INSTANCE.cancel(screenNode7)) {
                        break;
                    }
                }
                ScreenNode screenNode8 = (ScreenNode) obj2;
                Iterator<T> it7 = ownedDescendants2.iterator();
                while (true) {
                    c = 3;
                    if (!it7.hasNext()) {
                        obj3 = null;
                        break;
                    }
                    obj3 = it7.next();
                    ScreenNode screenNode9 = (ScreenNode) obj3;
                    if (screenNode9.button() && screenNode9.getClickable() && screenNode9.getEnabled()) {
                        Set<String> set = acknowledgements;
                        String text5 = screenNode9.getText();
                        if (StringsKt.isBlank(text5)) {
                            text5 = screenNode9.getDescription();
                        }
                        if (set.contains(StringsKt.trimEnd(UssdFlowPolicyKt.normalized(text5), new char[]{'.', '!', ':'}))) {
                            break;
                        }
                    }
                }
                ScreenNode screenNode10 = (ScreenNode) obj3;
                ArrayList arrayList7 = new ArrayList();
                for (Object obj7 : ownedDescendants2) {
                    ScreenNode screenNode11 = (ScreenNode) obj7;
                    if (screenNode11.input() || screenNode11.button() || screenNode11.getClickable()) {
                        c2 = c;
                    } else {
                        List<ScreenNode> children = screenNode11.getChildren();
                        c2 = c;
                        if (!(children instanceof Collection) || !children.isEmpty()) {
                            Iterator<T> it8 = children.iterator();
                            while (it8.hasNext()) {
                                if (((ScreenNode) it8.next()).getVisible()) {
                                    break;
                                }
                            }
                        }
                        arrayList7.add(obj7);
                    }
                    c = c2;
                }
                char c3 = c;
                ArrayList arrayList8 = arrayList7;
                ArrayList arrayList9 = new ArrayList();
                Iterator it9 = arrayList8.iterator();
                while (true) {
                    i = 2;
                    if (!it9.hasNext()) {
                        break;
                    }
                    ScreenNode screenNode12 = (ScreenNode) it9.next();
                    CollectionsKt.addAll(arrayList9, CollectionsKt.listOf((Object[]) new String[]{screenNode12.getText(), screenNode12.getDescription()}));
                }
                ArrayList arrayList10 = arrayList9;
                ArrayList arrayList11 = new ArrayList(CollectionsKt.collectionSizeOrDefault(arrayList10, 10));
                Iterator it10 = arrayList10.iterator();
                while (it10.hasNext()) {
                    arrayList11.add(StringsKt.trim((String) it10.next()).toString());
                }
                ArrayList arrayList12 = new ArrayList();
                for (Object obj8 : arrayList11) {
                    if (((String) obj8).length() > 0) {
                        arrayList12.add(obj8);
                    }
                }
                String joinToString$default2 = CollectionsKt.joinToString$default(CollectionsKt.distinct(arrayList12), ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE, null, null, 0, null, null, 62, null);
                if (!ussdWindow) {
                    if (!(ownedDescendants2 instanceof Collection) || !ownedDescendants2.isEmpty()) {
                        for (ScreenNode screenNode13 : ownedDescendants2) {
                            i2 = i;
                            if (!StringsKt.contains(screenNode13.getResourceId(), "ussd", true) && !StringsKt.contains(screenNode13.getClassName(), "ussd", true)) {
                                i = i2;
                            }
                        }
                    }
                    i2 = i;
                    z = false;
                    String[] strArr = new String[6];
                    strArr[0] = "input_field";
                    strArr[1] = "ussd_input";
                    strArr[i2] = "ussd_input_field";
                    strArr[c3] = "ussd_response";
                    strArr[4] = "ussd_response_input";
                    strArr[5] = "ussdinput";
                    Set of = SetsKt.setOf((Object[]) strArr);
                    screenNode = (ScreenNode) CollectionsKt.singleOrNull((List) arrayList5);
                    if (screenNode != null || (resourceId3 = screenNode.getResourceId()) == null) {
                        list = sortedWith;
                    } else {
                        list = sortedWith;
                        String substringAfterLast$default = StringsKt.substringAfterLast$default(resourceId3, '/', (String) null, i2, (Object) null);
                        if (substringAfterLast$default != null) {
                            Locale ROOT = Locale.ROOT;
                            Intrinsics.checkNotNullExpressionValue(ROOT, "ROOT");
                            str = substringAfterLast$default.toLowerCase(ROOT);
                            Intrinsics.checkNotNullExpressionValue(str, "toLowerCase(...)");
                            boolean contains = CollectionsKt.contains(of, str);
                            boolean z4 = !receiptResponseWindow && (dialogWindow || !list.isEmpty()) && arrayList5.isEmpty() && !StringsKt.isBlank(joinToString$default2) && !(screenNode10 == null && screenNode8 == null);
                            if (!z || z4 || (contains && screenNode8 != null && screenNode6 != null)) {
                                ArrayList<ScreenNode> arrayList13 = new ArrayList();
                                it = arrayList8.iterator();
                                while (it.hasNext()) {
                                    Object next = it.next();
                                    Iterator it11 = it;
                                    if (!StringsKt.contains(StringsKt.substringAfterLast$default(((ScreenNode) next).getResourceId(), '/', (String) null, 2, (Object) null), "title", true)) {
                                        arrayList13.add(next);
                                    }
                                    it = it11;
                                }
                                ArrayList arrayList14 = new ArrayList();
                                for (ScreenNode screenNode14 : arrayList13) {
                                    CollectionsKt.addAll(arrayList14, CollectionsKt.listOf((Object[]) new String[]{screenNode14.getText(), screenNode14.getDescription()}));
                                }
                                ArrayList arrayList15 = arrayList14;
                                ArrayList arrayList16 = new ArrayList(CollectionsKt.collectionSizeOrDefault(arrayList15, 10));
                                it2 = arrayList15.iterator();
                                while (it2.hasNext()) {
                                    arrayList16.add(StringsKt.trim((String) it2.next()).toString());
                                }
                                ArrayList arrayList17 = new ArrayList();
                                for (Object obj9 : arrayList16) {
                                    if (!StringsKt.isBlank((String) obj9)) {
                                        arrayList17.add(obj9);
                                    }
                                }
                                List distinct = CollectionsKt.distinct(arrayList17);
                                if ((ownedDescendants2 instanceof Collection) || !ownedDescendants2.isEmpty()) {
                                    it3 = ownedDescendants2.iterator();
                                    while (it3.hasNext()) {
                                        if (StringsKt.contains(((ScreenNode) it3.next()).getClassName(), "ProgressBar", true)) {
                                            z2 = true;
                                            break;
                                        }
                                    }
                                }
                                z2 = false;
                                if (screenNode6 != null || screenNode8 != null || z2 || !arrayList5.isEmpty() || z) {
                                    screenNode2 = (ScreenNode) CollectionsKt.singleOrNull((List) arrayList5);
                                    if (screenNode2 != null || !screenNode2.getEnabled()) {
                                        screenNode2 = null;
                                    }
                                    String path = screenNode5.getPath();
                                    String path2 = screenNode2 != null ? screenNode2.getPath() : null;
                                    if (screenNode6 != null) {
                                        str2 = screenNode6.getPath();
                                        arrayList = arrayList5;
                                    } else {
                                        arrayList = arrayList5;
                                        str2 = null;
                                    }
                                    String path3 = screenNode8 != null ? screenNode8.getPath() : null;
                                    text = screenNode2 != null ? screenNode2.getText() : null;
                                    if (text == null) {
                                        text = "";
                                    }
                                    resourceId = screenNode2 != null ? screenNode2.getResourceId() : null;
                                    if (resourceId == null) {
                                        resourceId = "";
                                    }
                                    resourceId2 = screenNode6 != null ? screenNode6.getResourceId() : null;
                                    if (resourceId2 == null) {
                                        resourceId2 = "";
                                    }
                                    if (screenNode6 != null || (text4 = screenNode6.getText()) == null) {
                                        str3 = null;
                                    } else {
                                        String str9 = text4;
                                        if (StringsKt.isBlank(str9)) {
                                            str9 = screenNode6.getDescription();
                                        }
                                        str3 = str9;
                                    }
                                    if (str3 == null) {
                                        str3 = "";
                                    }
                                    List list2 = distinct;
                                    joinToString$default = CollectionsKt.joinToString$default(list2, ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE, null, null, 0, null, null, 62, null);
                                    if (screenNode10 != null) {
                                        screenNode3 = screenNode8;
                                        str4 = resourceId2;
                                        str5 = screenNode10.getPath();
                                    } else {
                                        screenNode3 = screenNode8;
                                        str4 = resourceId2;
                                        str5 = null;
                                    }
                                    if (screenNode10 != null || (text3 = screenNode10.getText()) == null) {
                                        str6 = null;
                                    } else {
                                        String str10 = text3;
                                        if (StringsKt.isBlank(str10)) {
                                            str10 = screenNode10.getDescription();
                                        }
                                        str6 = str10;
                                    }
                                    if (str6 == null) {
                                        str6 = "";
                                    }
                                    boolean z5 = !arrayList.isEmpty();
                                    if (screenNode3 != null || (text2 = screenNode3.getText()) == null) {
                                        str7 = null;
                                    } else {
                                        String str11 = text2;
                                        if (StringsKt.isBlank(str11)) {
                                            str11 = screenNode3.getDescription();
                                        }
                                        str7 = str11;
                                    }
                                    String str12 = str7 == null ? "" : str7;
                                    String resourceId4 = screenNode3 != null ? screenNode3.getResourceId() : null;
                                    String str13 = resourceId4 != null ? resourceId4 : "";
                                    if (receiptResponseWindow || !arrayList.isEmpty()) {
                                        str8 = joinToString$default;
                                    } else {
                                        str8 = joinToString$default;
                                        if (ClientesMbTransferPolicy.INSTANCE.carrierOutcome(CollectionsKt.joinToString$default(list2, ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE, null, null, 0, null, null, 62, null), true) == CarrierOutcome.CONFIRMED) {
                                            z3 = true;
                                            return new UssdPopup(packageName, windowId, path, joinToString$default2, path2, str2, path3, text, resourceId, str4, str3, z2, str8, str5, str6, z5, str12, str13, z3);
                                        }
                                    }
                                    z3 = false;
                                    return new UssdPopup(packageName, windowId, path, joinToString$default2, path2, str2, path3, text, resourceId, str4, str3, z2, str8, str5, str6, z5, str12, str13, z3);
                                }
                            }
                            packageName2 = packageName;
                            sortedWith = list;
                        }
                    }
                    str = null;
                    boolean contains2 = CollectionsKt.contains(of, str);
                    if (receiptResponseWindow) {
                    }
                    if (!z) {
                    }
                    ArrayList<ScreenNode> arrayList132 = new ArrayList();
                    it = arrayList8.iterator();
                    while (it.hasNext()) {
                    }
                    ArrayList arrayList142 = new ArrayList();
                    while (r0.hasNext()) {
                    }
                    ArrayList arrayList152 = arrayList142;
                    ArrayList arrayList162 = new ArrayList(CollectionsKt.collectionSizeOrDefault(arrayList152, 10));
                    it2 = arrayList152.iterator();
                    while (it2.hasNext()) {
                    }
                    ArrayList arrayList172 = new ArrayList();
                    while (r0.hasNext()) {
                    }
                    List distinct2 = CollectionsKt.distinct(arrayList172);
                    if (ownedDescendants2 instanceof Collection) {
                    }
                    it3 = ownedDescendants2.iterator();
                    while (it3.hasNext()) {
                    }
                    z2 = false;
                    if (screenNode6 != null) {
                    }
                    screenNode2 = (ScreenNode) CollectionsKt.singleOrNull((List) arrayList5);
                    if (screenNode2 != null) {
                    }
                    screenNode2 = null;
                    String path4 = screenNode5.getPath();
                    if (screenNode2 != null) {
                    }
                    if (screenNode6 != null) {
                    }
                    if (screenNode8 != null) {
                    }
                    if (screenNode2 != null) {
                    }
                    if (text == null) {
                    }
                    if (screenNode2 != null) {
                    }
                    if (resourceId == null) {
                    }
                    if (screenNode6 != null) {
                    }
                    if (resourceId2 == null) {
                    }
                    if (screenNode6 != null) {
                    }
                    str3 = null;
                    if (str3 == null) {
                    }
                    List list22 = distinct2;
                    joinToString$default = CollectionsKt.joinToString$default(list22, ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE, null, null, 0, null, null, 62, null);
                    if (screenNode10 != null) {
                    }
                    if (screenNode10 != null) {
                    }
                    str6 = null;
                    if (str6 == null) {
                    }
                    boolean z52 = !arrayList.isEmpty();
                    if (screenNode3 != null) {
                    }
                    str7 = null;
                    if (str7 == null) {
                    }
                    if (screenNode3 != null) {
                    }
                    if (resourceId4 != null) {
                    }
                    if (receiptResponseWindow) {
                    }
                    str8 = joinToString$default;
                    z3 = false;
                    return new UssdPopup(packageName, windowId, path4, joinToString$default2, path2, str2, path3, text, resourceId, str4, str3, z2, str8, str5, str6, z52, str12, str13, z3);
                }
                i2 = 2;
                z = true;
                String[] strArr2 = new String[6];
                strArr2[0] = "input_field";
                strArr2[1] = "ussd_input";
                strArr2[i2] = "ussd_input_field";
                strArr2[c3] = "ussd_response";
                strArr2[4] = "ussd_response_input";
                strArr2[5] = "ussdinput";
                Set of2 = SetsKt.setOf((Object[]) strArr2);
                screenNode = (ScreenNode) CollectionsKt.singleOrNull((List) arrayList5);
                if (screenNode != null) {
                }
                list = sortedWith;
                str = null;
                boolean contains22 = CollectionsKt.contains(of2, str);
                if (receiptResponseWindow) {
                }
                if (!z) {
                }
                ArrayList<ScreenNode> arrayList1322 = new ArrayList();
                it = arrayList8.iterator();
                while (it.hasNext()) {
                }
                ArrayList arrayList1422 = new ArrayList();
                while (r0.hasNext()) {
                }
                ArrayList arrayList1522 = arrayList1422;
                ArrayList arrayList1622 = new ArrayList(CollectionsKt.collectionSizeOrDefault(arrayList1522, 10));
                it2 = arrayList1522.iterator();
                while (it2.hasNext()) {
                }
                ArrayList arrayList1722 = new ArrayList();
                while (r0.hasNext()) {
                }
                List distinct22 = CollectionsKt.distinct(arrayList1722);
                if (ownedDescendants2 instanceof Collection) {
                }
                it3 = ownedDescendants2.iterator();
                while (it3.hasNext()) {
                }
                z2 = false;
                if (screenNode6 != null) {
                }
                screenNode2 = (ScreenNode) CollectionsKt.singleOrNull((List) arrayList5);
                if (screenNode2 != null) {
                }
                screenNode2 = null;
                String path42 = screenNode5.getPath();
                if (screenNode2 != null) {
                }
                if (screenNode6 != null) {
                }
                if (screenNode8 != null) {
                }
                if (screenNode2 != null) {
                }
                if (text == null) {
                }
                if (screenNode2 != null) {
                }
                if (resourceId == null) {
                }
                if (screenNode6 != null) {
                }
                if (resourceId2 == null) {
                }
                if (screenNode6 != null) {
                }
                str3 = null;
                if (str3 == null) {
                }
                List list222 = distinct22;
                joinToString$default = CollectionsKt.joinToString$default(list222, ReactEditTextInputConnectionWrapper.NEWLINE_RAW_VALUE, null, null, 0, null, null, 62, null);
                if (screenNode10 != null) {
                }
                if (screenNode10 != null) {
                }
                str6 = null;
                if (str6 == null) {
                }
                boolean z522 = !arrayList.isEmpty();
                if (screenNode3 != null) {
                }
                str7 = null;
                if (str7 == null) {
                }
                if (screenNode3 != null) {
                }
                if (resourceId4 != null) {
                }
                if (receiptResponseWindow) {
                }
                str8 = joinToString$default;
                z3 = false;
                return new UssdPopup(packageName, windowId, path42, joinToString$default2, path2, str2, path3, text, resourceId, str4, str3, z2, str8, str5, str6, z522, str12, str13, z3);
            }
            packageName2 = packageName;
        }
        return null;
    }

    public final boolean forbiddenInput(String resourceId) {
        Intrinsics.checkNotNullParameter(resourceId, "resourceId");
        Set of = SetsKt.setOf((Object[]) new String[]{"digits", "dialpad", "dialpad_input", "dialpad_digits", "dialpad_edit_text", "search_src_text", "search_view", "search_box", "search_field", "phone_number", "phone_number_input"});
        String substringAfterLast$default = StringsKt.substringAfterLast$default(resourceId, '/', (String) null, 2, (Object) null);
        Locale ROOT = Locale.ROOT;
        Intrinsics.checkNotNullExpressionValue(ROOT, "ROOT");
        String lowerCase = substringAfterLast$default.toLowerCase(ROOT);
        Intrinsics.checkNotNullExpressionValue(lowerCase, "toLowerCase(...)");
        return of.contains(lowerCase);
    }
}
