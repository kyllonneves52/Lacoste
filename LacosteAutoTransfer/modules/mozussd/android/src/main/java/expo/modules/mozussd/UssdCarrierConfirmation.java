package expo.modules.mozussd;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.Regex;

/* compiled from: UssdFlowPolicy.kt */
@Metadata(d1 = {"\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\u000b\n\u0000\bÆ\u0002\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u0016\u0010\t\u001a\u00020\n2\u0006\u0010\u000b\u001a\u00020\f2\u0006\u0010\r\u001a\u00020\u000eR\u000e\u0010\u0004\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000R\u000e\u0010\b\u001a\u00020\u0005X\u0082\u0004¢\u0006\u0002\n\u0000¨\u0006\u000f"}, d2 = {"Lexpo/modules/mozussd/UssdCarrierConfirmation;", "", "<init>", "()V", "menu", "Lkotlin/text/Regex;", "failure", "pending", "success", "classify", "Lexpo/modules/mozussd/CarrierOutcome;", "content", "", "finalWindow", "", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class UssdCarrierConfirmation {
    public static final UssdCarrierConfirmation INSTANCE = new UssdCarrierConfirmation();
    private static final Regex menu = new Regex("(?m)^\\s*\\d{1,3}\\s*[.)\\-:]\\s*\\S");
    private static final Regex failure = new Regex("nao (?:foi |e |esta |se )?(?:possivel|efectuad|efetuad|concluid|activad|ativad|realizad)|sem sucesso|nao.{0,45}(?:sucesso|confirmad)|saldo insuficiente|sem saldo|opcao invalida|invalid (?:option|input)|(?:operacao|transacao|pedido|compra|pagamento|transferencia).{0,35}(?:falhou|recusad|rejeitad|cancelad)|unsuccessful|not successful|transaction failed|operation failed");
    private static final Regex pending = new Regex("aguarde|a aguardar|a processar|em processamento|a ser processad|esta a processar|em curso|pendente|sera.{0,35}(?:activad|ativad|confirmad|processad)|recebera.{0,35}(?:sms|confirmacao)|\\b(?:para|quando|caso|se)\\b.{0,60}(?:activad|ativad|concluid|efetuad|realizad)|\\b(?:seja|ser) (?:activad|ativad|concluid)|please wait|pending|processing|awaiting|being processed");
    private static final Regex success = new Regex("(?:efectuad[oa]|efetuad[oa]|concluid[oa]|realizad[oa]|activad[oa]|ativad[oa]|renovad[oa]|confirmad[oa]).{0,25}com sucesso|(?:pacote|servico|subscricao|assinatura).{0,60}(?:activad[oa]|ativad[oa]|renovad[oa])\\b|bem.sucedid[oa]|successfully (?:completed|activated|processed)|(?:completed|activated|processed) successfully|(?:transaction|operation|payment) successful|^sucesso[!. ]*$");

    private UssdCarrierConfirmation() {
    }

    public final CarrierOutcome classify(String content, boolean finalWindow) {
        Intrinsics.checkNotNullParameter(content, "content");
        String normalized = UssdFlowPolicyKt.normalized(content);
        if (!new UssdFlowGate().carrierError(content)) {
            String str = normalized;
            if (!failure.containsMatchIn(str)) {
                if (finalWindow && new Regex("\\bja (?:esta |se encontra |foi )?(?:activad|ativad)|already (?:active|activated)|ja possui").containsMatchIn(str)) {
                    return CarrierOutcome.UNCONFIRMED;
                }
                if (pending.containsMatchIn(str) || menu.containsMatchIn(str) || !finalWindow) {
                    return CarrierOutcome.PENDING;
                }
                return success.containsMatchIn(str) ? CarrierOutcome.CONFIRMED : CarrierOutcome.UNCONFIRMED;
            }
        }
        return CarrierOutcome.REJECTED;
    }
}
