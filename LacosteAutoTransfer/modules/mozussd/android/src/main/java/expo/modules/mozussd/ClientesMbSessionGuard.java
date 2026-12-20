package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import kotlin.Metadata;
import kotlin.TuplesKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: ClientesMbTransferPolicy.kt */
@Metadata(d1 = {"\u0000D\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\t\n\u0002\b\r\n\u0002\u0010\u0006\n\u0002\b\n\n\u0002\u0010\u000b\n\u0002\b\u0010\n\u0002\u0010!\n\u0002\u0010$\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0002\b\u0004\n\u0002\u0010\b\n\u0002\b\t\u0018\u00002\u00020\u0001B3\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0005\u0012\b\b\u0002\u0010\u0007\u001a\u00020\u0003\u0012\b\b\u0002\u0010\b\u001a\u00020\u0003¢\u0006\u0004\b\t\u0010\nJ\u0016\u00103\u001a\u0002042\u0006\u00105\u001a\u00020\u00032\u0006\u00106\u001a\u00020\u0005J\u0016\u00107\u001a\u0002042\u0006\u00108\u001a\u0002092\u0006\u00106\u001a\u00020\u0005J\u0016\u0010:\u001a\u00020\u001e2\u0006\u0010;\u001a\u0002092\u0006\u0010<\u001a\u00020\u0003J\u0010\u0010=\u001a\u0004\u0018\u00010\u00032\u0006\u00106\u001a\u00020\u0005J\u001e\u0010>\u001a\u00020\u001e2\u0006\u0010?\u001a\u00020\u00032\u0006\u0010@\u001a\u00020\u001e2\u0006\u0010A\u001a\u000209R\u0011\u0010\u0002\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u000b\u0010\fR\u0011\u0010\u0004\u001a\u00020\u0005¢\u0006\b\n\u0000\u001a\u0004\b\r\u0010\u000eR\u0011\u0010\u0006\u001a\u00020\u0005¢\u0006\b\n\u0000\u001a\u0004\b\u000f\u0010\u000eR\u0011\u0010\u0007\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0010\u0010\fR\u0011\u0010\b\u001a\u00020\u0003¢\u0006\b\n\u0000\u001a\u0004\b\u0011\u0010\fR\u001e\u0010\u0012\u001a\u0004\u0018\u00010\u0013X\u0086\u000e¢\u0006\u0010\n\u0002\u0010\u0018\u001a\u0004\b\u0014\u0010\u0015\"\u0004\b\u0016\u0010\u0017R\u001a\u0010\u0019\u001a\u00020\u0003X\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b\u001a\u0010\f\"\u0004\b\u001b\u0010\u001cR\u001a\u0010\u001d\u001a\u00020\u001eX\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b\u001f\u0010 \"\u0004\b!\u0010\"R\u001a\u0010#\u001a\u00020\u0003X\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b$\u0010\f\"\u0004\b%\u0010\u001cR\u001a\u0010&\u001a\u00020\u0003X\u0086\u000e¢\u0006\u000e\n\u0000\u001a\u0004\b'\u0010\f\"\u0004\b(\u0010\u001cR\u001e\u0010*\u001a\u00020\u00032\u0006\u0010)\u001a\u00020\u0003@BX\u0086\u000e¢\u0006\b\n\u0000\u001a\u0004\b+\u0010\fR\u001e\u0010,\u001a\u00020\u00052\u0006\u0010)\u001a\u00020\u0005@BX\u0086\u000e¢\u0006\b\n\u0000\u001a\u0004\b-\u0010\u000eR#\u0010.\u001a\u0014\u0012\u0010\u0012\u000e\u0012\u0004\u0012\u00020\u0003\u0012\u0004\u0012\u00020\u0001000/¢\u0006\b\n\u0000\u001a\u0004\b1\u00102¨\u0006B"}, d2 = {"Lexpo/modules/mozussd/ClientesMbSessionGuard;", "", "mode", "", "mb", "", "started", "balanceLabel", "balanceUnit", "<init>", "(Ljava/lang/String;JJLjava/lang/String;Ljava/lang/String;)V", "getMode", "()Ljava/lang/String;", "getMb", "()J", "getStarted", "getBalanceLabel", "getBalanceUnit", "balance", "", "getBalance", "()Ljava/lang/Double;", "setBalance", "(Ljava/lang/Double;)V", "Ljava/lang/Double;", "balanceText", "getBalanceText", "setBalanceText", "(Ljava/lang/String;)V", "recipientMayHaveBeenSent", "", "getRecipientMayHaveBeenSent", "()Z", "setRecipientMayHaveBeenSent", "(Z)V", "stopReason", "getStopReason", "setStopReason", "stoppedStage", "getStoppedStage", "setStoppedStage", "value", "stage", "getStage", "stageStarted", "getStageStarted", "timings", "", "", "getTimings", "()Ljava/util/List;", "transition", "", "next", "now", "sent", "count", "", "beforeReply", "index", "content", "timeout", "safeToRetry", "state", "closed", "attempts", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class ClientesMbSessionGuard {
    private Double balance;
    private final String balanceLabel;
    private String balanceText;
    private final String balanceUnit;
    private final long mb;
    private final String mode;
    private boolean recipientMayHaveBeenSent;
    private String stage;
    private long stageStarted;
    private final long started;
    private String stopReason;
    private String stoppedStage;
    private final List<Map<String, Object>> timings;

    public ClientesMbSessionGuard(String mode, long j, long j2, String balanceLabel, String balanceUnit) {
        String str;
        Intrinsics.checkNotNullParameter(mode, "mode");
        Intrinsics.checkNotNullParameter(balanceLabel, "balanceLabel");
        Intrinsics.checkNotNullParameter(balanceUnit, "balanceUnit");
        this.mode = mode;
        this.mb = j;
        this.started = j2;
        this.balanceLabel = balanceLabel;
        this.balanceUnit = balanceUnit;
        this.balanceText = "";
        this.stopReason = "";
        this.stoppedStage = "";
        int hashCode = mode.hashCode();
        if (hashCode == 378796732) {
            if (mode.equals("BALANCE")) {
                str = "CONSULTAR_INTERNET_100";
            }
            str = "ABRIR_MENU_162";
        } else if (hashCode != 1128061859) {
            if (hashCode == 1999208305 && mode.equals("CUSTOM")) {
                str = "ABRIR_PACOTE_PERSONALIZADO";
            }
            str = "ABRIR_MENU_162";
        } else {
            if (mode.equals("PACKAGE_BALANCE")) {
                str = "CONSULTAR_SALDO_PACOTE";
            }
            str = "ABRIR_MENU_162";
        }
        this.stage = str;
        this.stageStarted = j2;
        this.timings = new ArrayList();
    }

    public /* synthetic */ ClientesMbSessionGuard(String str, long j, long j2, String str2, String str3, int i, DefaultConstructorMarker defaultConstructorMarker) {
        this(str, j, j2, (i & 8) != 0 ? "Internet" : str2, (i & 16) != 0 ? "MB" : str3);
    }

    public final String getBalanceLabel() {
        return this.balanceLabel;
    }

    public final String getBalanceUnit() {
        return this.balanceUnit;
    }

    public final long getMb() {
        return this.mb;
    }

    public final String getMode() {
        return this.mode;
    }

    public final long getStarted() {
        return this.started;
    }

    public final Double getBalance() {
        return this.balance;
    }

    public final void setBalance(Double d) {
        this.balance = d;
    }

    public final String getBalanceText() {
        return this.balanceText;
    }

    public final void setBalanceText(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.balanceText = str;
    }

    public final boolean getRecipientMayHaveBeenSent() {
        return this.recipientMayHaveBeenSent;
    }

    public final void setRecipientMayHaveBeenSent(boolean z) {
        this.recipientMayHaveBeenSent = z;
    }

    public final String getStopReason() {
        return this.stopReason;
    }

    public final void setStopReason(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.stopReason = str;
    }

    public final String getStoppedStage() {
        return this.stoppedStage;
    }

    public final void setStoppedStage(String str) {
        Intrinsics.checkNotNullParameter(str, "<set-?>");
        this.stoppedStage = str;
    }

    public final String getStage() {
        return this.stage;
    }

    public final long getStageStarted() {
        return this.stageStarted;
    }

    public final List<Map<String, Object>> getTimings() {
        return this.timings;
    }

    public final void transition(String next, long now) {
        Intrinsics.checkNotNullParameter(next, "next");
        if (Intrinsics.areEqual(next, this.stage)) {
            return;
        }
        this.timings.add(MapsKt.mapOf(TuplesKt.to("etapa", this.stage), TuplesKt.to("inicio", Long.valueOf(this.stageStarted)), TuplesKt.to("fim", Long.valueOf(now)), TuplesKt.to("duracao_ms", Long.valueOf(now - this.stageStarted))));
        this.stage = next;
        this.stageStarted = now;
    }

    public final void sent(int count, long now) {
        String str;
        StringBuilder sb;
        if (Intrinsics.areEqual(this.mode, "CUSTOM")) {
            sb = new StringBuilder("RESPOSTA_PACOTE_");
        } else {
            if (!Intrinsics.areEqual(this.mode, "PACKAGE_BALANCE")) {
                str = count != 1 ? count != 2 ? count != 3 ? "AGUARDAR_RESPOSTA_OPERADORA" : "ENVIAR_DESTINATARIO" : "LER_SALDO_INICIAL" : "SELECIONAR_TRANSFERENCIA";
                transition(str, now);
            }
            sb = new StringBuilder("CONSULTA_SALDO_");
        }
        str = sb.append(count).toString();
        transition(str, now);
    }

    public final boolean beforeReply(int index, String content) {
        Intrinsics.checkNotNullParameter(content, "content");
        if (Intrinsics.areEqual(this.mode, "TRANSFER") && index == 2) {
            Double initialBalance = ClientesMbTransferPolicy.INSTANCE.initialBalance(content);
            if (initialBalance == null) {
                return false;
            }
            this.balance = initialBalance;
            this.balanceText = content;
            Intrinsics.checkNotNull(initialBalance);
            if (initialBalance.doubleValue() < this.mb) {
                this.stopReason = "SALDO_INSUFICIENTE";
                this.stoppedStage = this.stage;
                return false;
            }
        }
        return true;
    }

    public final String timeout(long now) {
        if (Intrinsics.areEqual(this.stage, "FECHAR_SESSAO") && now - this.stageStarted >= ClientesMbTransferPolicy.CLEANUP_TIMEOUT_MS) {
            return "TIMEOUT_FECHO";
        }
        if (!Intrinsics.areEqual(this.stage, "FECHAR_SESSAO") && now - this.started >= ClientesMbTransferPolicy.SESSION_TIMEOUT_MS) {
            return "TIMEOUT_SESSAO";
        }
        if (Intrinsics.areEqual(this.stage, "AGUARDAR_RESPOSTA_OPERADORA") && now - this.stageStarted >= ClientesMbTransferPolicy.CARRIER_TIMEOUT_MS) {
            return "TIMEOUT_ETAPA";
        }
        if (CollectionsKt.listOf((Object[]) new String[]{"FECHAR_SESSAO", "AGUARDAR_RESPOSTA_OPERADORA"}).contains(this.stage) || now - this.stageStarted < ClientesMbTransferPolicy.STEP_TIMEOUT_MS) {
            return null;
        }
        return "TIMEOUT_ETAPA";
    }

    public final boolean safeToRetry(String state, boolean closed, int attempts) {
        Intrinsics.checkNotNullParameter(state, "state");
        return Intrinsics.areEqual(this.mode, "TRANSFER") && ClientesMbTransferPolicy.INSTANCE.canRetryTransfer(state, this.recipientMayHaveBeenSent, closed, attempts, this.stopReason);
    }
}
