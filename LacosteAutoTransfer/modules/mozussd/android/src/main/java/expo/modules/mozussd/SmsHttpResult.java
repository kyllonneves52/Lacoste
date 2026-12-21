package expo.modules.mozussd;

import expo.modules.interfaces.permissions.PermissionsResponse;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: SmsDeliveryPolicy.kt */
@Metadata(d1 = {"\u0000 \n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\b\n\u0002\b\u0012\n\u0002\u0010\u000b\n\u0002\b\u0004\b\u0086\b\u0018\u00002\u00020\u0001B/\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u0005\u0012\b\b\u0002\u0010\u0006\u001a\u00020\u0003\u0012\b\b\u0002\u0010\u0007\u001a\u00020\u0003¢\u0006\u0004\b\b\u0010\tJ\t\u0010\u0011\u001a\u00020\u0003HÆ\u0003J\u0010\u0010\u0012\u001a\u0004\u0018\u00010\u0005HÆ\u0003¢\u0006\u0002\u0010\rJ\t\u0010\u0013\u001a\u00020\u0003HÆ\u0003J\t\u0010\u0014\u001a\u00020\u0003HÆ\u0003J8\u0010\u0015\u001a\u00020\u00002\b\b\u0002\u0010\u0002\u001a\u00020\u00032\n\b\u0002\u0010\u0004\u001a\u0004\u0018\u00010\u00052\b\b\u0002\u0010\u0006\u001a\u00020\u00032\b\b\u0002\u0010\u0007\u001a\u00020\u0003HÆ\u0001¢\u0006\u0002\u0010\u0016J\u0013\u0010\u0017\u001a\u00020\u00182\b\u0010\u0019\u001a\u0004\u0018\u00010\u0001HÖ\u0003J\t\u0010\u001a\u001a\u00020\u0005HÖ\u0001J\t\u0010\u001b\u001a\u00020\u0003HÖ\u0001R\u0011\u0010\u0002\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\n\u0010\u000bR\u0015\u0010\u0004\u001a\u0004\u0018\u00010\u0005¢\u0006\n\n\u0002\u0010\u000e\u001a\u0004\b\f\u0010\rR\u0011\u0010\u0006\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u000bR\u0011\u0010\u0007\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\u000b¨\u0006\u001c"}, d2 = {"Lexpo/modules/mozussd/SmsHttpResult;", "", PermissionsResponse.STATUS_KEY, "", "http", "", "response", "detail", "<init>", "(Ljava/lang/String;Ljava/lang/Integer;Ljava/lang/String;Ljava/lang/String;)V", "getStatus", "()Ljava/lang/String;", "getHttp", "()Ljava/lang/Integer;", "Ljava/lang/Integer;", "getResponse", "getDetail", "component1", "component2", "component3", "component4", "copy", "(Ljava/lang/String;Ljava/lang/Integer;Ljava/lang/String;Ljava/lang/String;)Lexpo/modules/mozussd/SmsHttpResult;", "equals", "", "other", "hashCode", "toString", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final /* data */ class SmsHttpResult {
    private final String detail;
    private final Integer http;
    private final String response;
    private final String status;

    public static /* synthetic */ SmsHttpResult copy$default(SmsHttpResult smsHttpResult, String str, Integer num, String str2, String str3, int i, Object obj) {
        if ((i & 1) != 0) {
            str = smsHttpResult.status;
        }
        if ((i & 2) != 0) {
            num = smsHttpResult.http;
        }
        if ((i & 4) != 0) {
            str2 = smsHttpResult.response;
        }
        if ((i & 8) != 0) {
            str3 = smsHttpResult.detail;
        }
        return smsHttpResult.copy(str, num, str2, str3);
    }

    /* renamed from: component1, reason: from getter */
    public final String getStatus() {
        return this.status;
    }

    /* renamed from: component2, reason: from getter */
    public final Integer getHttp() {
        return this.http;
    }

    /* renamed from: component3, reason: from getter */
    public final String getResponse() {
        return this.response;
    }

    /* renamed from: component4, reason: from getter */
    public final String getDetail() {
        return this.detail;
    }

    public final SmsHttpResult copy(String status, Integer http, String response, String detail) {
        Intrinsics.checkNotNullParameter(status, "status");
        Intrinsics.checkNotNullParameter(response, "response");
        Intrinsics.checkNotNullParameter(detail, "detail");
        return new SmsHttpResult(status, http, response, detail);
    }

    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SmsHttpResult)) {
            return false;
        }
        SmsHttpResult smsHttpResult = (SmsHttpResult) other;
        return Intrinsics.areEqual(this.status, smsHttpResult.status) && Intrinsics.areEqual(this.http, smsHttpResult.http) && Intrinsics.areEqual(this.response, smsHttpResult.response) && Intrinsics.areEqual(this.detail, smsHttpResult.detail);
    }

    public int hashCode() {
        int hashCode = this.status.hashCode() * 31;
        Integer num = this.http;
        return ((((hashCode + (num == null ? 0 : num.hashCode())) * 31) + this.response.hashCode()) * 31) + this.detail.hashCode();
    }

    public String toString() {
        return "SmsHttpResult(status=" + this.status + ", http=" + this.http + ", response=" + this.response + ", detail=" + this.detail + ")";
    }

    public SmsHttpResult(String status, Integer num, String response, String detail) {
        Intrinsics.checkNotNullParameter(status, "status");
        Intrinsics.checkNotNullParameter(response, "response");
        Intrinsics.checkNotNullParameter(detail, "detail");
        this.status = status;
        this.http = num;
        this.response = response;
        this.detail = detail;
    }

    public /* synthetic */ SmsHttpResult(String str, Integer num, String str2, String str3, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, (i & 2) != 0 ? null : num, (i & 4) != 0 ? "" : str2, (i & 8) != 0 ? "" : str3);
    }

    public final String getDetail() {
        return this.detail;
    }

    public final Integer getHttp() {
        return this.http;
    }

    public final String getResponse() {
        return this.response;
    }

    public final String getStatus() {
        return this.status;
    }
}
