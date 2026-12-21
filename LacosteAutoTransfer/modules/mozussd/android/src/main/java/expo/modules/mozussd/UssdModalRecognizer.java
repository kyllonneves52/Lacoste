package expo.modules.mozussd;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Detecta janelas USSD e os controlos de resposta através da árvore de acessibilidade. */
public final class UssdModalRecognizer {
    public static final UssdModalRecognizer INSTANCE = new UssdModalRecognizer();
    private static final Set<String> OWN = new HashSet<>(Arrays.asList("com.lacoste.auto","com.mozchats.vendaauto","com.mozchats.mozussd"));
    private static final Set<String> POSITIVE = new HashSet<>(Arrays.asList("enviar","send","ok","okay","continuar","continue","confirmar","confirm","responder","reply","submit","submeter","next","seguinte","done","concluir"));
    private static final Set<String> NEGATIVE = new HashSet<>(Arrays.asList("cancelar","cancel","fechar","close","voltar","back","dismiss","dispensar","sair","exit"));
    private static final Set<String> ACK = new HashSet<>(Arrays.asList("ok","okay","done","concluir","fechar","close","dismiss","dispensar","sair","exit"));
    private UssdModalRecognizer() {}
    private static String safe(String s){return s==null?"":s;}
    private static String leaf(String s){s=safe(s); int i=s.lastIndexOf('/'); return i<0?s:s.substring(i+1);}
    private static boolean has(Set<String> words,String text){for(String token:safe(text).toLowerCase(Locale.ROOT).split("[^a-z]+")) if(words.contains(token)) return true; return false;}
    private boolean cancel(ScreenNode n){return has(NEGATIVE,n.label())||leaf(n.getResourceId()).equalsIgnoreCase("button2");}
    private boolean positive(ScreenNode n){String id=leaf(n.getResourceId()).toLowerCase(Locale.ROOT); return n.getVisible()&&n.getEnabled()&&n.getClickable()&&!cancel(n)&&(n.button()&&has(POSITIVE,n.label())||id.equals("button1")||id.contains("send")||id.contains("positive"));}
    private boolean dialogAnchor(ScreenNode n){String c=safe(n.getClassName()).toLowerCase(Locale.ROOT),id=leaf(n.getResourceId()).toLowerCase(Locale.ROOT);return c.contains("dialog")||id.contains("ussd")||id.contains("dialog")||id.equals("parentpanel");}
    public static UssdPopup recognize$default(UssdModalRecognizer self,ScreenNode root,String pkg,int win,Set<String> trusted,boolean dialog,boolean ussd,boolean receipt,int mask,Object marker){return self.recognize(root,pkg,win,trusted,dialog,ussd,receipt);}
    public UssdPopup recognize(ScreenNode root,String packageName,int windowId,Set<String> trustedPackages,boolean dialogWindow,boolean ussdWindow,boolean receiptResponseWindow){
        if(root==null||packageName==null||trustedPackages==null||OWN.contains(packageName)||!trustedPackages.contains(packageName)) return null;
        List<ScreenNode> nodes=root.ownedDescendants(packageName); if(nodes==null||nodes.isEmpty()) nodes=root.descendants();
        ScreenNode input=null,send=null,cancel=null,dismiss=null,anchor=null; List<String> lines=new ArrayList<>();
        for(ScreenNode n:nodes){ if(n==null||!n.getVisible()) continue; String text=safe(n.getText()).trim(),desc=safe(n.getDescription()).trim(); if(!text.isEmpty()) lines.add(text); if(!desc.isEmpty()&&!desc.equals(text)) lines.add(desc);
            if(anchor==null&&dialogAnchor(n)) anchor=n;
            if(input==null&&n.input()&&n.getEnabled()) input=n;
            if(n.getClickable()&&n.getEnabled()){ if(cancel(n)){if(cancel==null)cancel=n;} else if(positive(n)){if(send==null)send=n;} else if(dismiss==null&&has(ACK,n.label()))dismiss=n; }
        }
        StringBuilder content=new StringBuilder(); for(String line:lines){if(content.length()>0)content.append('\n');content.append(line);} String body=content.toString();
        boolean looksUssd=dialogWindow||ussdWindow||receiptResponseWindow||body.matches("(?is).*(saldo|mb|internet|transfer|menu|op[cç][aã]o|digite|responda|aguarde|confirm).* ");
        if(!looksUssd&&anchor==null) return null;
        String container=anchor==null?root.getPath():anchor.getPath(); String prompt=body;
        String inputPath=input==null?null:input.getPath(),inputValue=input==null?null:input.getText(),inputId=input==null?null:input.getResourceId();
        String sendPath=send==null?null:send.getPath(),sendId=send==null?null:send.getResourceId(),sendLabel=send==null?null:send.label();
        String cancelPath=cancel==null?null:cancel.getPath(),cancelId=cancel==null?null:cancel.getResourceId(),cancelLabel=cancel==null?null:cancel.label();
        String dismissPath=dismiss==null?null:dismiss.getPath(),dismissLabel=dismiss==null?null:dismiss.label();
        String low=body.toLowerCase(Locale.ROOT); boolean busy=low.contains("aguarde")||low.contains("a processar")||low.contains("em processamento")||low.contains("please wait")||low.contains("processing");
        boolean ack=receiptResponseWindow&&ClientesMbTransferPolicy.INSTANCE.carrierOutcome(body,true)==CarrierOutcome.CONFIRMED;
        return new UssdPopup(packageName,windowId,safe(container),prompt,inputPath,sendPath,cancelPath,inputValue,inputId,sendId,sendLabel,busy,body,dismissPath,dismissLabel,input!=null,cancelLabel,cancelId,ack);
    }
    public boolean forbiddenInput(String resourceId){String id=leaf(resourceId).toLowerCase(Locale.ROOT);return Arrays.asList("digits","dialpad","dialpad_input","dialpad_digits","dialpad_edit_text","search_src_text","search_view","search_box","search_field","phone_number","phone_number_input").contains(id);}
}
