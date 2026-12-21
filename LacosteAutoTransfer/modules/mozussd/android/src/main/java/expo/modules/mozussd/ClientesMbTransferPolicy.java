package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Regras de segurança e confirmação do fluxo de transferência USSD. */
public final class ClientesMbTransferPolicy {
    public static final long CARRIER_TIMEOUT_MS = 60000L;
    public static final long CLEANUP_TIMEOUT_MS = 10000L;
    public static final long SESSION_TIMEOUT_MS = 150000L;
    public static final long STEP_TIMEOUT_MS = 30000L;
    public static final long WORKFLOW_TIMEOUT_MS = 240000L;
    public static final ClientesMbTransferPolicy INSTANCE = new ClientesMbTransferPolicy();
    private static final Pattern SUCCESS = Pattern.compile("(?:transferiste|transferiu|transferid[oa]|transferencia).{0,100}com sucesso", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern NEGATIVE = Pattern.compile("nao|\\bsem\\b|insuficiente|invalido|falhou|recusad|rejeitad|cancelad|aguarde|aguardar|processa|pendente|recebera|sera|\\bse\\b|\\bcaso\\b|\\bquando\\b", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern WAITING = Pattern.compile("aguarde|a aguardar|a processar|em processamento|a ser processad|esta a processar|em curso|please wait|pending|processing|awaiting|being processed", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private ClientesMbTransferPolicy() {}
    public boolean canFinishAfterAbsence(boolean required, boolean finalSeen) { return !required || finalSeen; }
    public boolean shouldPoll(long now,long last,boolean ready,boolean wakePending) { return now-last >= STEP_TIMEOUT_MS || (ready && wakePending); }
    public boolean waitForFinal(boolean readOnly, CarrierOutcome outcome) { return !readOnly; }
    private Double readLine(String content,String label) {
        Matcher m=Pattern.compile("(?im)^\\s*"+Pattern.quote(label)+"\\s*:\\s*([0-9]+(?:[ .,\\u00a0][0-9]+)*)\\s*MB\\b").matcher(content);
        if(!m.find()) return null; String value=m.group(1).replaceAll("[ \\u00a0]", "");
        if(m.find()) return null;
        if(value.matches("[0-9]{1,3}(?:[.,][0-9]{3})+")) value=value.replace(".","").replace(",",""); else value=value.replace(',', '.');
        try { double d=Double.parseDouble(value); return d>=0 && d<=1.0E8 ? d : null; } catch(Exception e) { return null; }
    }
    public Double initialBalance(String content) { return readLine(content,"Saldo de dados"); }
    public Double finalBalance(String content) { return readLine(content,"Internet"); }
    public boolean messageMatches(String content,long mb,String number) {
        String normalized=UssdFlowPolicyKt.normalized(content);
        Matcher sizes=Pattern.compile("\\b([0-9]+)\\s*mb\\b",Pattern.CASE_INSENSITIVE).matcher(normalized);
        boolean sawSize=false; while(sizes.find()){ sawSize=true; try { if(Long.parseLong(sizes.group(1))!=mb) return false; } catch(Exception e){return false;} }
        if(!sawSize) return false;
        String expected=number.replaceAll("[^0-9]",""); if(expected.startsWith("258")) expected=expected.substring(3);
        Matcher nums=Pattern.compile("(?<![0-9])(?:\\+?258)?(8[2-7][0-9]{7})(?![0-9])").matcher(content);
        boolean sawNumber=false; while(nums.find()){ sawNumber=true; String found=nums.group(1); if(!expected.equals(found)) return false; }
        return !sawNumber || expected.length()==9;
    }
    public CarrierOutcome carrierOutcome(String content,boolean finalWindow) {
        CarrierOutcome result=UssdCarrierConfirmation.INSTANCE.classify(content,finalWindow);
        String normalized=UssdFlowPolicyKt.normalized(content);
        if(result==CarrierOutcome.UNCONFIRMED && finalWindow && !NEGATIVE.matcher(normalized).find() && SUCCESS.matcher(normalized).find()) return CarrierOutcome.CONFIRMED;
        return result;
    }
    public List<UssdStep> steps(String mb,String number,int sim) {
        long amount; try { amount=Long.parseLong(mb); } catch(Exception e){throw new IllegalArgumentException("Quantidade de MB inválida");}
        if(amount<1 || amount>500000 || sim<1 || sim>2) throw new IllegalArgumentException("Quantidade de MB ou SIM inválido no recibo");
        String dest=number.replaceAll("[\\s()+-]",""); if(dest.startsWith("258")) dest=dest.substring(3);
        if(!dest.matches("8[2-7][0-9]{7}")) throw new IllegalArgumentException("Número de destino inválido no recibo");
        List<UssdStep> out=new ArrayList<>(); out.add(new UssdStep("8",null)); out.add(new UssdStep("2",null)); out.add(new UssdStep(String.valueOf(amount),null)); out.add(new UssdStep(dest,null)); return out;
    }
    public boolean isTransferResponse(UssdPopup current,String sentFingerprint) {
        String content=current.getContent()==null?"":current.getContent(); String fingerprint=current.getFingerprint()==null?"":current.getFingerprint();
        return !current.getBusy() && !content.trim().isEmpty() && !fingerprint.equals(sentFingerprint) && !WAITING.matcher(fingerprint).find();
    }
    public boolean confirmed(String state,boolean operatorConfirmed,boolean popupClosed,boolean resultReady) { return "SUCCESS".equals(state)&&operatorConfirmed&&popupClosed&&resultReady; }
    public boolean canRetryTransfer(String state,boolean possibleRecipient,boolean closed,int attempts,String reason) { return !possibleRecipient&&closed&&attempts<2&&"FAILED".equals(state)&&reason!=null&&reason.startsWith("TIMEOUT"); }
}
