package expo.modules.mozussd;

import com.google.android.libraries.barhopper.RecognitionOptions;
import kotlin.Metadata;
import kotlin.collections.SetsKt;
import kotlin.io.ConstantsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000 \n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\b\n\u0002\b\n\n\u0002\u0010\u000b\n\u0002\bD\b\u0086\b\u0018\u00002\u00020\u0001Bµ\u0001\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0003\u0012\u0006\u0010\u0007\u001a\u00020\u0003\u0012\b\u0010\b\u001a\u0004\u0018\u00010\u0003\u0012\b\u0010\t\u001a\u0004\u0018\u00010\u0003\u0012\b\u0010\n\u001a\u0004\u0018\u00010\u0003\u0012\u0006\u0010\u000b\u001a\u00020\u0003\u0012\u0006\u0010\f\u001a\u00020\u0003\u0012\u0006\u0010\r\u001a\u00020\u0003\u0012\u0006\u0010\u000e\u001a\u00020\u0003\u0012\u0006\u0010\u000f\u001a\u00020\u0010\u0012\b\b\u0002\u0010\u0011\u001a\u00020\u0003\u0012\n\b\u0002\u0010\u0012\u001a\u0004\u0018\u00010\u0003\u0012\b\b\u0002\u0010\u0013\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0014\u001a\u00020\u0010\u0012\b\b\u0002\u0010\u0015\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0016\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0017\u001a\u00020\u0010¢\u0006\u0004\b\u0018\u0010\u0019J\t\u0010<\u001a\u00020\u0003HÆ\u0003J\t\u0010=\u001a\u00020\u0005HÆ\u0003J\t\u0010>\u001a\u00020\u0003HÆ\u0003J\t\u0010?\u001a\u00020\u0003HÆ\u0003J\u000b\u0010@\u001a\u0004\u0018\u00010\u0003HÆ\u0003J\u000b\u0010A\u001a\u0004\u0018\u00010\u0003HÆ\u0003J\u000b\u0010B\u001a\u0004\u0018\u00010\u0003HÆ\u0003J\t\u0010C\u001a\u00020\u0003HÆ\u0003J\t\u0010D\u001a\u00020\u0003HÆ\u0003J\t\u0010E\u001a\u00020\u0003HÆ\u0003J\t\u0010F\u001a\u00020\u0003HÆ\u0003J\t\u0010G\u001a\u00020\u0010HÆ\u0003J\t\u0010H\u001a\u00020\u0003HÆ\u0003J\u000b\u0010I\u001a\u0004\u0018\u00010\u0003HÆ\u0003J\t\u0010J\u001a\u00020\u0003HÆ\u0003J\t\u0010K\u001a\u00020\u0010HÆ\u0003J\t\u0010L\u001a\u00020\u0003HÆ\u0003J\t\u0010M\u001a\u00020\u0003HÆ\u0003J\t\u0010N\u001a\u00020\u0010HÆ\u0003JÏ\u0001\u0010O\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\b\b\u0002\u0010\u0004\u001a\u00020\u00052\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u00032\n\b\u0002\u0010\b\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\t\u001a\u0004\u0018\u00010\u00032\n\b\u0002\u0010\n\u001a\u0004\u0018\u00010\u00032\b\b\u0002\u0010\u000b\u001a\u00020\u00032\b\b\u0002\u0010\f\u001a\u00020\u00032\b\b\u0002\u0010\r\u001a\u00020\u00032\b\b\u0002\u0010\u000e\u001a\u00020\u00032\b\b\u0002\u0010\u000f\u001a\u00020\u00102\b\b\u0002\u0010\u0011\u001a\u00020\u00032\n\b\u0002\u0010\u0012\u001a\u0004\u0018\u00010\u00032\b\b\u0002\u0010\u0013\u001a\u00020\u00032\b\b\u0002\u0010\u0014\u001a\u00020\u00102\b\b\u0002\u0010\u0015\u001a\u00020\u00032\b\b\u0002\u0010\u0016\u001a\u00020\u00032\b\b\u0002\u0010\u0017\u001a\u00020\u0010HÆ\u0001J\u0013\u0010P\u001a\u00020\u00102\b\u0010Q\u001a\u0004\u0018\u00010\u0001HÖ\u0003J\t\u0010R\u001a\u00020\u0005HÖ\u0001J\t\u0010S\u001a\u00020\u0003HÖ\u0001R\u0011\u0010\u0002\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u001a\u0010\u001bR\u0011\u0010\u0004\u001a\u00020\u0005¢\u0006\b\n\u0000\u001a\u0004\b\u001c\u0010\u001dR\u0011\u0010\u0006\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u001e\u0010\u001bR\u0011\u0010\u0007\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u001f\u0010\u001bR\u0013\u0010\b\u001a\u0004\u0018\u00010\u0003¢\u0006\b\n\u0000\u001a\u0004\b \u0010\u001bR\u0013\u0010\t\u001a\u0004\u0018\u00010\u0003¢\u0006\b\n\u0000\u001a\u0004\b!\u0010\u001bR\u0013\u0010\n\u001a\u0004\u0018\u00010\u0003¢\u0006\b\n\u0000\u001a\u0004\b\"\u0010\u001bR\u0011\u0010\u000b\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b#\u0010\u001bR\u0011\u0010\f\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b$\u0010\u001bR\u0011\u0010\r\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b%\u0010\u001bR\u0011\u0010\u000e\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b&\u0010\u001bR\u0011\u0010\u000f\u001a\u00020\u0010¢\u0006\b\n\u0000\u001a\u0004\b'\u0010(R\u0011\u0010\u0011\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b)\u0010\u001bR\u0013\u0010\u0012\u001a\u0004\u0018\u00010\u0003¢\u0006\b\n\u0000\u001a\u0004\b*\u0010\u001bR\u0011\u0010\u0013\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b+\u0010\u001bR\u0011\u0010\u0014\u001a\u00020\u0010¢\u0006\b\n\u0000\u001a\u0004\b,\u0010(R\u0011\u0010\u0015\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b-\u0010\u001bR\u0011\u0010\u0016\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b.\u0010\u001bR\u0011\u0010\u0017\u001a\u00020\u0010¢\u0006\b\n\u0000\u001a\u0004\b/\u0010(R\u0011\u00100\u001a\u00020\u00038F¢\u0006\u0006\u001a\u0004\b1\u0010\u001bR\u0011\u00102\u001a\u00020\u00038F¢\u0006\u0006\u001a\u0004\b3\u0010\u001bR\u0011\u00104\u001a\u00020\u00108F¢\u0006\u0006\u001a\u0004\b5\u0010(R\u0011\u00106\u001a\u00020\u00108F¢\u0006\u0006\u001a\u0004\b7\u0010(R\u0013\u00108\u001a\u0004\u0018\u00010\u00038F¢\u0006\u0006\u001a\u0004\b9\u0010\u001bR\u0011\u0010:\u001a\u00020\u00038F¢\u0006\u0006\u001a\u0004\b;\u0010\u001b¨\u0006T"}, d2 = {"Lexpo/modules/mozussd/UssdPopup;", "", "packageName", "", "windowId", "", "containerPath", "prompt", "inputPath", "sendPath", "cancelPath", "inputValue", "inputId", "sendId", "sendLabel", "busy", "", "content", "dismissPath", "dismissLabel", "hasInput", "cancelLabel", "cancelId", "acknowledgeSuccess", "<init>", "(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;ZLjava/lang/String;Ljava/lang/String;Ljava/lang/String;ZLjava/lang/String;Ljava/lang/String;Z)V", "getPackageName", "()Ljava/lang/String;", "getWindowId", "()I", "getContainerPath", "getPrompt", "getInputPath", "getSendPath", "getCancelPath", "getInputValue", "getInputId", "getSendId", "getSendLabel", "getBusy", "()Z", "getContent", "getDismissPath", "getDismissLabel", "getHasInput", "getCancelLabel", "getCancelId", "getAcknowledgeSuccess", "fingerprint", "getFingerprint", "identity", "getIdentity", "ready", "getReady", "readOnly", "getReadOnly", "closePath", "getClosePath", "closeLabel", "getCloseLabel", "component1", "component2", "component3", "component4", "component5", "component6", "component7", "component8", "component9", "component10", "component11", "component12", "component13", "component14", "component15", "component16", "component17", "component18", "component19", "copy", "equals", "other", "hashCode", "toString", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final /* data */ class UssdPopup {
    private final boolean acknowledgeSuccess;
    private final boolean busy;
    private final String cancelId;
    private final String cancelLabel;
    private final String cancelPath;
    private final String containerPath;
    private final String content;
    private final String dismissLabel;
    private final String dismissPath;
    private final boolean hasInput;
    private final String inputId;
    private final String inputPath;
    private final String inputValue;
    private final String packageName;
    private final String prompt;
    private final String sendId;
    private final String sendLabel;
    private final String sendPath;
    private final int windowId;

    public static /* synthetic */ UssdPopup copy$default(UssdPopup ussdPopup, String str, int i, String str2, String str3, String str4, String str5, String str6, String str7, String str8, String str9, String str10, boolean z, String str11, String str12, String str13, boolean z2, String str14, String str15, boolean z3, int i2, Object obj) {
        boolean z4;
        String str16;
        String str17 = (i2 & 1) != 0 ? ussdPopup.packageName : str;
        int i3 = (i2 & 2) != 0 ? ussdPopup.windowId : i;
        String str18 = (i2 & 4) != 0 ? ussdPopup.containerPath : str2;
        String str19 = (i2 & 8) != 0 ? ussdPopup.prompt : str3;
        String str20 = (i2 & 16) != 0 ? ussdPopup.inputPath : str4;
        String str21 = (i2 & 32) != 0 ? ussdPopup.sendPath : str5;
        String str22 = (i2 & 64) != 0 ? ussdPopup.cancelPath : str6;
        String str23 = (i2 & 128) != 0 ? ussdPopup.inputValue : str7;
        String str24 = (i2 & 256) != 0 ? ussdPopup.inputId : str8;
        String str25 = (i2 & 512) != 0 ? ussdPopup.sendId : str9;
        String str26 = (i2 & 1024) != 0 ? ussdPopup.sendLabel : str10;
        boolean z5 = (i2 & 2048) != 0 ? ussdPopup.busy : z;
        String str27 = (i2 & 4096) != 0 ? ussdPopup.content : str11;
        String str28 = (i2 & ConstantsKt.DEFAULT_BUFFER_SIZE) != 0 ? ussdPopup.dismissPath : str12;
        String str29 = str17;
        String str30 = (i2 & 16384) != 0 ? ussdPopup.dismissLabel : str13;
        boolean z6 = (i2 & RecognitionOptions.TEZ_CODE) != 0 ? ussdPopup.hasInput : z2;
        String str31 = (i2 & 65536) != 0 ? ussdPopup.cancelLabel : str14;
        String str32 = (i2 & 131072) != 0 ? ussdPopup.cancelId : str15;
        if ((i2 & 262144) != 0) {
            str16 = str32;
            z4 = ussdPopup.acknowledgeSuccess;
        } else {
            z4 = z3;
            str16 = str32;
        }
        return ussdPopup.copy(str29, i3, str18, str19, str20, str21, str22, str23, str24, str25, str26, z5, str27, str28, str30, z6, str31, str16, z4);
    }

    /* renamed from: component1, reason: from getter */
    public final String getPackageName() {
        return this.packageName;
    }

    /* renamed from: component10, reason: from getter */
    public final String getSendId() {
        return this.sendId;
    }

    /* renamed from: component11, reason: from getter */
    public final String getSendLabel() {
        return this.sendLabel;
    }

    /* renamed from: component12, reason: from getter */
    public final boolean getBusy() {
        return this.busy;
    }

    /* renamed from: component13, reason: from getter */
    public final String getContent() {
        return this.content;
    }

    /* renamed from: component14, reason: from getter */
    public final String getDismissPath() {
        return this.dismissPath;
    }

    /* renamed from: component15, reason: from getter */
    public final String getDismissLabel() {
        return this.dismissLabel;
    }

    /* renamed from: component16, reason: from getter */
    public final boolean getHasInput() {
        return this.hasInput;
    }

    /* renamed from: component17, reason: from getter */
    public final String getCancelLabel() {
        return this.cancelLabel;
    }

    /* renamed from: component18, reason: from getter */
    public final String getCancelId() {
        return this.cancelId;
    }

    /* renamed from: component19, reason: from getter */
    public final boolean getAcknowledgeSuccess() {
        return this.acknowledgeSuccess;
    }

    /* renamed from: component2, reason: from getter */
    public final int getWindowId() {
        return this.windowId;
    }

    /* renamed from: component3, reason: from getter */
    public final String getContainerPath() {
        return this.containerPath;
    }

    /* renamed from: component4, reason: from getter */
    public final String getPrompt() {
        return this.prompt;
    }

    /* renamed from: component5, reason: from getter */
    public final String getInputPath() {
        return this.inputPath;
    }

    /* renamed from: component6, reason: from getter */
    public final String getSendPath() {
        return this.sendPath;
    }

    /* renamed from: component7, reason: from getter */
    public final String getCancelPath() {
        return this.cancelPath;
    }

    /* renamed from: component8, reason: from getter */
    public final String getInputValue() {
        return this.inputValue;
    }

    /* renamed from: component9, reason: from getter */
    public final String getInputId() {
        return this.inputId;
    }

    public final UssdPopup copy(String packageName, int windowId, String containerPath, String prompt, String inputPath, String sendPath, String cancelPath, String inputValue, String inputId, String sendId, String sendLabel, boolean busy, String content, String dismissPath, String dismissLabel, boolean hasInput, String cancelLabel, String cancelId, boolean acknowledgeSuccess) {
        Intrinsics.checkNotNullParameter(packageName, "packageName");
        Intrinsics.checkNotNullParameter(containerPath, "containerPath");
        Intrinsics.checkNotNullParameter(prompt, "prompt");
        Intrinsics.checkNotNullParameter(inputValue, "inputValue");
        Intrinsics.checkNotNullParameter(inputId, "inputId");
        Intrinsics.checkNotNullParameter(sendId, "sendId");
        Intrinsics.checkNotNullParameter(sendLabel, "sendLabel");
        Intrinsics.checkNotNullParameter(content, "content");
        Intrinsics.checkNotNullParameter(dismissLabel, "dismissLabel");
        Intrinsics.checkNotNullParameter(cancelLabel, "cancelLabel");
        Intrinsics.checkNotNullParameter(cancelId, "cancelId");
        return new UssdPopup(packageName, windowId, containerPath, prompt, inputPath, sendPath, cancelPath, inputValue, inputId, sendId, sendLabel, busy, content, dismissPath, dismissLabel, hasInput, cancelLabel, cancelId, acknowledgeSuccess);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UssdPopup)) {
            return false;
        }
        UssdPopup ussdPopup = (UssdPopup) other;
        return Intrinsics.areEqual(this.packageName, ussdPopup.packageName) && this.windowId == ussdPopup.windowId && Intrinsics.areEqual(this.containerPath, ussdPopup.containerPath) && Intrinsics.areEqual(this.prompt, ussdPopup.prompt) && Intrinsics.areEqual(this.inputPath, ussdPopup.inputPath) && Intrinsics.areEqual(this.sendPath, ussdPopup.sendPath) && Intrinsics.areEqual(this.cancelPath, ussdPopup.cancelPath) && Intrinsics.areEqual(this.inputValue, ussdPopup.inputValue) && Intrinsics.areEqual(this.inputId, ussdPopup.inputId) && Intrinsics.areEqual(this.sendId, ussdPopup.sendId) && Intrinsics.areEqual(this.sendLabel, ussdPopup.sendLabel) && this.busy == ussdPopup.busy && Intrinsics.areEqual(this.content, ussdPopup.content) && Intrinsics.areEqual(this.dismissPath, ussdPopup.dismissPath) && Intrinsics.areEqual(this.dismissLabel, ussdPopup.dismissLabel) && this.hasInput == ussdPopup.hasInput && Intrinsics.areEqual(this.cancelLabel, ussdPopup.cancelLabel) && Intrinsics.areEqual(this.cancelId, ussdPopup.cancelId) && this.acknowledgeSuccess == ussdPopup.acknowledgeSuccess;
    }

    public int hashCode() {
        int hashCode = ((((((this.packageName.hashCode() * 31) + Integer.hashCode(this.windowId)) * 31) + this.containerPath.hashCode()) * 31) + this.prompt.hashCode()) * 31;
        String str = this.inputPath;
        int hashCode2 = (hashCode + (str == null ? 0 : str.hashCode())) * 31;
        String str2 = this.sendPath;
        int hashCode3 = (hashCode2 + (str2 == null ? 0 : str2.hashCode())) * 31;
        String str3 = this.cancelPath;
        int hashCode4 = (((((((((((((hashCode3 + (str3 == null ? 0 : str3.hashCode())) * 31) + this.inputValue.hashCode()) * 31) + this.inputId.hashCode()) * 31) + this.sendId.hashCode()) * 31) + this.sendLabel.hashCode()) * 31) + Boolean.hashCode(this.busy)) * 31) + this.content.hashCode()) * 31;
        String str4 = this.dismissPath;
        return ((((((((((hashCode4 + (str4 != null ? str4.hashCode() : 0)) * 31) + this.dismissLabel.hashCode()) * 31) + Boolean.hashCode(this.hasInput)) * 31) + this.cancelLabel.hashCode()) * 31) + this.cancelId.hashCode()) * 31) + Boolean.hashCode(this.acknowledgeSuccess);
    }

    public String toString() {
        return "UssdPopup(packageName=" + this.packageName + ", windowId=" + this.windowId + ", containerPath=" + this.containerPath + ", prompt=" + this.prompt + ", inputPath=" + this.inputPath + ", sendPath=" + this.sendPath + ", cancelPath=" + this.cancelPath + ", inputValue=" + this.inputValue + ", inputId=" + this.inputId + ", sendId=" + this.sendId + ", sendLabel=" + this.sendLabel + ", busy=" + this.busy + ", content=" + this.content + ", dismissPath=" + this.dismissPath + ", dismissLabel=" + this.dismissLabel + ", hasInput=" + this.hasInput + ", cancelLabel=" + this.cancelLabel + ", cancelId=" + this.cancelId + ", acknowledgeSuccess=" + this.acknowledgeSuccess + ")";
    }

    public UssdPopup(String packageName, int i, String containerPath, String prompt, String str, String str2, String str3, String inputValue, String inputId, String sendId, String sendLabel, boolean z, String content, String str4, String dismissLabel, boolean z2, String cancelLabel, String cancelId, boolean z3) {
        Intrinsics.checkNotNullParameter(packageName, "packageName");
        Intrinsics.checkNotNullParameter(containerPath, "containerPath");
        Intrinsics.checkNotNullParameter(prompt, "prompt");
        Intrinsics.checkNotNullParameter(inputValue, "inputValue");
        Intrinsics.checkNotNullParameter(inputId, "inputId");
        Intrinsics.checkNotNullParameter(sendId, "sendId");
        Intrinsics.checkNotNullParameter(sendLabel, "sendLabel");
        Intrinsics.checkNotNullParameter(content, "content");
        Intrinsics.checkNotNullParameter(dismissLabel, "dismissLabel");
        Intrinsics.checkNotNullParameter(cancelLabel, "cancelLabel");
        Intrinsics.checkNotNullParameter(cancelId, "cancelId");
        this.packageName = packageName;
        this.windowId = i;
        this.containerPath = containerPath;
        this.prompt = prompt;
        this.inputPath = str;
        this.sendPath = str2;
        this.cancelPath = str3;
        this.inputValue = inputValue;
        this.inputId = inputId;
        this.sendId = sendId;
        this.sendLabel = sendLabel;
        this.busy = z;
        this.content = content;
        this.dismissPath = str4;
        this.dismissLabel = dismissLabel;
        this.hasInput = z2;
        this.cancelLabel = cancelLabel;
        this.cancelId = cancelId;
        this.acknowledgeSuccess = z3;
    }

    /*  JADX ERROR: NullPointerException in pass: InitCodeVariables
        java.lang.NullPointerException: Cannot invoke "jadx.core.dex.instructions.args.SSAVar.getPhiList()" because "resultVar" is null
        	at jadx.core.dex.visitors.InitCodeVariables.collectConnectedVars(InitCodeVariables.java:119)
        	at jadx.core.dex.visitors.InitCodeVariables.setCodeVar(InitCodeVariables.java:82)
        	at jadx.core.dex.visitors.InitCodeVariables.initCodeVar(InitCodeVariables.java:74)
        	at jadx.core.dex.visitors.InitCodeVariables.initCodeVars(InitCodeVariables.java:48)
        	at jadx.core.dex.visitors.InitCodeVariables.visit(InitCodeVariables.java:29)
        */
    public /* synthetic */ UssdPopup(java.lang.String r23, int r24, java.lang.String r25, java.lang.String r26, java.lang.String r27, java.lang.String r28, java.lang.String r29, java.lang.String r30, java.lang.String r31, java.lang.String r32, java.lang.String r33, boolean r34, java.lang.String r35, java.lang.String r36, java.lang.String r37, boolean r38, java.lang.String r39, java.lang.String r40, boolean r41, int r42, kotlin.jvm.internal.DefaultConstructorMarker r43) {
        /*
            r22 = this;
            r0 = r42
            r1 = r0 & 4096(0x1000, float:5.74E-42)
            if (r1 == 0) goto L9
            r15 = r26
            goto Lb
        L9:
            r15 = r35
        Lb:
            r1 = r0 & 8192(0x2000, float:1.148E-41)
            if (r1 == 0) goto L13
            r1 = 0
            r16 = r1
            goto L15
        L13:
            r16 = r36
        L15:
            r1 = r0 & 16384(0x4000, float:2.2959E-41)
            java.lang.String r2 = ""
            if (r1 == 0) goto L1e
            r17 = r2
            goto L20
        L1e:
            r17 = r37
        L20:
            r1 = 32768(0x8000, float:4.5918E-41)
            r1 = r1 & r0
            r3 = 0
            if (r1 == 0) goto L2f
            if (r27 == 0) goto L2b
            r1 = 1
            goto L2c
        L2b:
            r1 = r3
        L2c:
            r18 = r1
            goto L31
        L2f:
            r18 = r38
        L31:
            r1 = 65536(0x10000, float:9.1835E-41)
            r1 = r1 & r0
            if (r1 == 0) goto L39
            r19 = r2
            goto L3b
        L39:
            r19 = r39
        L3b:
            r1 = 131072(0x20000, float:1.83671E-40)
            r1 = r1 & r0
            if (r1 == 0) goto L43
            r20 = r2
            goto L45
        L43:
            r20 = r40
        L45:
            r1 = 262144(0x40000, float:3.67342E-40)
            r0 = r0 & r1
            if (r0 == 0) goto L67
            r21 = r3
            r2 = r22
            r4 = r24
            r5 = r25
            r6 = r26
            r7 = r27
            r8 = r28
            r9 = r29
            r10 = r30
            r11 = r31
            r12 = r32
            r13 = r33
            r14 = r34
            r3 = r23
            goto L83
        L67:
            r21 = r41
            r2 = r22
            r3 = r23
            r4 = r24
            r5 = r25
            r6 = r26
            r7 = r27
            r8 = r28
            r9 = r29
            r10 = r30
            r11 = r31
            r12 = r32
            r13 = r33
            r14 = r34
        L83:
            r2.<init>(r3, r4, r5, r6, r7, r8, r9, r10, r11, r12, r13, r14, r15, r16, r17, r18, r19, r20, r21)
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: expo.modules.mozussd.UssdPopup.<init>(java.lang.String, int, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, java.lang.String, boolean, java.lang.String, java.lang.String, java.lang.String, boolean, java.lang.String, java.lang.String, boolean, int, kotlin.jvm.internal.DefaultConstructorMarker):void");
    }

    public final String getPackageName() {
        return this.packageName;
    }

    public final int getWindowId() {
        return this.windowId;
    }

    public final String getContainerPath() {
        return this.containerPath;
    }

    public final String getPrompt() {
        return this.prompt;
    }

    public final String getInputPath() {
        return this.inputPath;
    }

    public final String getSendPath() {
        return this.sendPath;
    }

    public final String getCancelPath() {
        return this.cancelPath;
    }

    public final String getInputValue() {
        return this.inputValue;
    }

    public final String getInputId() {
        return this.inputId;
    }

    public final String getSendId() {
        return this.sendId;
    }

    public final String getSendLabel() {
        return this.sendLabel;
    }

    public final boolean getBusy() {
        return this.busy;
    }

    public final String getContent() {
        return this.content;
    }

    public final String getDismissPath() {
        return this.dismissPath;
    }

    public final String getDismissLabel() {
        return this.dismissLabel;
    }

    public final boolean getHasInput() {
        return this.hasInput;
    }

    public final String getCancelLabel() {
        return this.cancelLabel;
    }

    public final String getCancelId() {
        return this.cancelId;
    }

    public final boolean getAcknowledgeSuccess() {
        return this.acknowledgeSuccess;
    }

    public final String getFingerprint() {
        return UssdFlowPolicyKt.normalized(this.content);
    }

    public final String getIdentity() {
        return this.packageName + "|" + this.windowId + "|" + this.containerPath;
    }

    public final boolean getReady() {
        return (this.inputPath == null || this.sendPath == null || this.busy) ? false : true;
    }

    public final boolean getReadOnly() {
        String str;
        if (this.busy || this.hasInput || this.inputPath != null || (str = this.dismissPath) == null) {
            return false;
        }
        String str2 = this.cancelPath;
        return str2 == null || Intrinsics.areEqual(str2, str);
    }

    public final String getClosePath() {
        String str;
        String str2;
        if (this.busy) {
            return null;
        }
        if (this.acknowledgeSuccess && !this.hasInput && (str2 = this.dismissPath) != null) {
            return str2;
        }
        String str3 = this.cancelPath;
        if (str3 != null) {
            if (!SetsKt.setOf((Object[]) new String[]{"cancelar", "cancel", "fechar", "close", "dismiss", "dispensar", "sair", "exit", "nao", "no"}).contains(StringsKt.trimEnd(UssdFlowPolicyKt.normalized(this.cancelLabel), new char[]{'.', '!', ':'})) && (!StringsKt.isBlank(this.cancelLabel) || !StringsKt.endsWith$default(this.cancelId, "/button2", false, 2, (Object) null))) {
                str3 = null;
            }
            if (str3 != null) {
                return str3;
            }
        }
        String str4 = this.dismissPath;
        if (str4 == null || this.hasInput || !((str = this.cancelPath) == null || Intrinsics.areEqual(str, str4))) {
            return null;
        }
        return str4;
    }

    public final String getCloseLabel() {
        if (!Intrinsics.areEqual(getClosePath(), this.cancelPath) || this.cancelPath == null) {
            return this.dismissLabel;
        }
        String str = this.cancelLabel;
        if (StringsKt.isBlank(str)) {
            str = "Cancelar";
        }
        return str;
    }
}
