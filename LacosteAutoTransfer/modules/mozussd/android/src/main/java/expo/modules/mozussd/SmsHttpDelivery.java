package expo.modules.mozussd;
import java.io.*; import java.net.*; import java.nio.charset.StandardCharsets;
public final class SmsHttpDelivery {
 public static final SmsHttpDelivery INSTANCE=new SmsHttpDelivery(); private SmsHttpDelivery(){}
 public SmsHttpResult send(String endpoint,String token,String eventId,byte[] body,int timeoutMs,boolean idempotent) {
  HttpURLConnection c=null; boolean wrote=false; URL url;
  try { url=new URL(endpoint); for(int redirects=0;redirects<4;redirects++) {
   c=(HttpURLConnection)url.openConnection(); c.setConnectTimeout(timeoutMs<=0?600000:timeoutMs); c.setReadTimeout(30000); c.setInstanceFollowRedirects(false); c.setRequestMethod("POST"); c.setDoOutput(true); c.setFixedLengthStreamingMode(body.length);
   c.setRequestProperty("Authorization","Bearer "+token); c.setRequestProperty("Content-Type","application/json; charset=utf-8"); c.setRequestProperty("Accept","application/json"); c.setRequestProperty("Idempotency-Key",eventId);
   try(OutputStream os=c.getOutputStream()){os.write(body); wrote=true;}
   int code=c.getResponseCode(); InputStream is=code>=400?c.getErrorStream():c.getInputStream(); String response="";
   if(is!=null) try(BufferedReader br=new BufferedReader(new InputStreamReader(is,StandardCharsets.UTF_8))){StringBuilder b=new StringBuilder();String line;while((line=br.readLine())!=null&&b.length()<65536)b.append(line).append('\n');response=b.toString();}
   if(code==307||code==308){String loc=c.getHeaderField("Location"); URL next=loc==null?null:new URL(url,loc); if(next==null||!SmsDeliveryPolicy.INSTANCE.safeRedirect(url,next)) return new SmsHttpResult("REJECTED",code,response,"Redirecionamento bloqueado"); c.disconnect();url=next;continue;}
   if(code>=200&&code<300)return new SmsHttpResult("SENT",code,response,"API respondeu HTTP "+code);
   if(code>=500)return new SmsHttpResult(idempotent?"RETRY":"UNCERTAIN",code,response,"Servidor indisponível; reenvio protegido por idempotência");
   return new SmsHttpResult("REJECTED",code,response,"API recusou o envio; HTTP "+code);
  } return new SmsHttpResult("REJECTED",null,"","Limite de redirecionamentos excedido");
  } catch(Exception e){return new SmsHttpResult(wrote&&!idempotent?"UNCERTAIN":"RETRY",null,"", "Falha HTTP: "+e.getClass().getSimpleName());}
  finally{if(c!=null)c.disconnect();}
 }
}
