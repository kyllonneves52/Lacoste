package expo.modules.mozussd;
import android.content.*; import android.provider.Telephony; import android.telephony.*; import java.util.*; import java.util.concurrent.*; import org.json.JSONObject;
public final class IncomingSmsReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context context, Intent intent) {
  if(intent==null||!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction()))return;
  Context app=context.getApplicationContext(); if(!SmsSettings.INSTANCE.enabled(app)||!SmsSettings.INSTANCE.smsPermission(app))return;
  SmsMessage[] parts=Telephony.Sms.Intents.getMessagesFromIntent(intent); if(parts==null||parts.length==0)return;
  String sender=parts[0].getOriginatingAddress(); if(sender==null)sender=""; StringBuilder body=new StringBuilder(); for(SmsMessage m:parts)if(m!=null&&m.getMessageBody()!=null)body.append(m.getMessageBody()); if(body.length()==0)return;
  long sent=parts[0].getTimestampMillis(); int sub=intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX",intent.getIntExtra("subscription",-1)); int slot=intent.getIntExtra("android.telephony.extra.SLOT_INDEX",intent.getIntExtra("slot",-1)); Integer sim=null;
  try { SubscriptionManager sm=(SubscriptionManager)app.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE); if(sm!=null&&sub>=0){List<SubscriptionInfo> active=sm.getActiveSubscriptionInfoList();if(active!=null)for(SubscriptionInfo si:active)if(si.getSubscriptionId()==sub){sim=si.getSimSlotIndex()+1;break;}} }catch(Exception ignored){}
  if(sim==null&&slot>=0&&slot<2)sim=slot+1;
  final Integer finalSim=sim; final String finalSender=sender, finalBody=body.toString(); final int finalSub=sub; final BroadcastReceiver.PendingResult pending=goAsync();
  ExecutorService ex=Executors.newSingleThreadExecutor(); ex.execute(()->{try{JSONObject cfg=SmsSettings.INSTANCE.raw(app);String id=SmsStore.INSTANCE.get(app).receive(finalSender,finalBody,sent,finalSub,finalSim,cfg,UssdRemoteAgent.INSTANCE.config(app));if(id!=null){SmsSettings.INSTANCE.note(app,"SMS detetado e guardado na fila local");if(cfg.optBoolean("wakeOnSms"))AutomationWake.INSTANCE.request(app,"sms:"+id,false);AutomationService.INSTANCE.reconcile(app);SmsForwarder.INSTANCE.kick(app,null);SmsDeliveryJob.INSTANCE.schedule(app);}}catch(Exception e){SmsSettings.INSTANCE.note(app,"Não foi possível guardar o SMS: "+e.getClass().getSimpleName());}finally{pending.finish();ex.shutdown();}});
 }
}
