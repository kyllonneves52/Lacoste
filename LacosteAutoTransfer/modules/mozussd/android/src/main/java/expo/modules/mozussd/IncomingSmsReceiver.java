package expo.modules.mozussd;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import kotlin.Metadata;
import kotlin.Result;
import kotlin.ResultKt;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import org.json.JSONObject;

/* compiled from: SmsForwarder.kt */
@Metadata(d1 = {"\u0000\u001e\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\u0018\u00002\u00020\u0001B\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0018\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0006\u0010\b\u001a\u00020\tH\u0016¨\u0006\n"}, d2 = {"Lexpo/modules/mozussd/IncomingSmsReceiver;", "Landroid/content/BroadcastReceiver;", "<init>", "()V", "onReceive", "", "context", "Landroid/content/Context;", "intent", "Landroid/content/Intent;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class IncomingSmsReceiver extends BroadcastReceiver {
    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        SmsMessage[] messagesFromIntent;
        Object m468constructorimpl;
        final Integer num;
        Object obj;
        Intrinsics.checkNotNullParameter(context, "context");
        Intrinsics.checkNotNullParameter(intent, "intent");
        if (Intrinsics.areEqual(intent.getAction(), "android.provider.Telephony.SMS_RECEIVED") && SmsSettings.INSTANCE.enabled(context) && SmsSettings.INSTANCE.smsPermission(context) && (messagesFromIntent = Telephony.Sms.Intents.getMessagesFromIntent(intent)) != null && messagesFromIntent.length != 0) {
            String originatingAddress = messagesFromIntent[0].getOriginatingAddress();
            String str = originatingAddress == null ? "" : originatingAddress;
            final String joinToString$default = ArraysKt.joinToString$default(messagesFromIntent, "", (CharSequence) null, (CharSequence) null, 0, (CharSequence) null, new Function1() { // from class: expo.modules.mozussd.IncomingSmsReceiver$$ExternalSyntheticLambda0
                @Override // kotlin.jvm.functions.Function1
                public final Object invoke(Object obj2) {
                    CharSequence onReceive$lambda$0;
                    onReceive$lambda$0 = IncomingSmsReceiver.onReceive$lambda$0((SmsMessage) obj2);
                    return onReceive$lambda$0;
                }
            }, 30, (Object) null);
            if (joinToString$default.length() == 0) {
                return;
            }
            final long timestampMillis = messagesFromIntent[0].getTimestampMillis();
            final int intExtra = intent.getIntExtra("android.telephony.extra.SUBSCRIPTION_INDEX", intent.getIntExtra("subscription", -1));
            int intExtra2 = intent.getIntExtra("android.telephony.extra.SLOT_INDEX", intent.getIntExtra("slot", intent.getIntExtra("phone", -1)));
            try {
                Result.Companion companion = Result.INSTANCE;
                IncomingSmsReceiver incomingSmsReceiver = this;
                Object systemService = context.getSystemService("telephony_subscription_service");
                Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.telephony.SubscriptionManager");
                List<SubscriptionInfo> activeSubscriptionInfoList = ((SubscriptionManager) systemService).getActiveSubscriptionInfoList();
                if (activeSubscriptionInfoList == null) {
                    activeSubscriptionInfoList = CollectionsKt.emptyList();
                }
                Iterator<T> it = activeSubscriptionInfoList.iterator();
                while (true) {
                    if (!it.hasNext()) {
                        obj = null;
                        break;
                    } else {
                        obj = it.next();
                        if (((SubscriptionInfo) obj).getSubscriptionId() == intExtra) {
                            break;
                        }
                    }
                }
                SubscriptionInfo subscriptionInfo = (SubscriptionInfo) obj;
                m468constructorimpl = Result.m468constructorimpl(subscriptionInfo != null ? Integer.valueOf(subscriptionInfo.getSimSlotIndex() + 1) : null);
            } catch (Throwable th) {
                Result.Companion companion2 = Result.INSTANCE;
                m468constructorimpl = Result.m468constructorimpl(ResultKt.createFailure(th));
            }
            if (Result.m474isFailureimpl(m468constructorimpl)) {
                m468constructorimpl = null;
            }
            Integer num2 = (Integer) m468constructorimpl;
            if (num2 == null) {
                Integer valueOf = Integer.valueOf(intExtra2);
                int intValue = valueOf.intValue();
                if (intValue < 0 || intValue >= 2) {
                    valueOf = null;
                }
                num = valueOf != null ? Integer.valueOf(valueOf.intValue() + 1) : null;
            } else {
                num = num2;
            }
            final BroadcastReceiver.PendingResult goAsync = goAsync();
            final Context applicationContext = context.getApplicationContext();
            final ExecutorService newSingleThreadExecutor = Executors.newSingleThreadExecutor();
            final String str2 = str;
            newSingleThreadExecutor.execute(new Runnable() { // from class: expo.modules.mozussd.IncomingSmsReceiver$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    IncomingSmsReceiver.onReceive$lambda$5$lambda$4(applicationContext, str2, joinToString$default, timestampMillis, intExtra, num, goAsync, newSingleThreadExecutor);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final CharSequence onReceive$lambda$0(SmsMessage smsMessage) {
        String messageBody = smsMessage.getMessageBody();
        if (messageBody == null) {
            messageBody = "";
        }
        return messageBody;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onReceive$lambda$5$lambda$4(Context context, String str, String str2, long j, int i, Integer num, BroadcastReceiver.PendingResult pendingResult, ExecutorService executorService) {
        String receive;
        try {
            try {
                SmsSettings smsSettings = SmsSettings.INSTANCE;
                Intrinsics.checkNotNull(context);
                JSONObject raw = smsSettings.raw(context);
                if (SmsSettings.INSTANCE.enabled(context) && SmsSettings.INSTANCE.smsPermission(context) && (receive = SmsStore.INSTANCE.get(context).receive(str, str2, j, i, num, raw, UssdRemoteAgent.INSTANCE.config(context))) != null) {
                    SmsSettings.INSTANCE.note(context, "SMS detetado e guardado na fila local");
                    if (raw.optBoolean("wakeOnSms")) {
                        AutomationWake.INSTANCE.request(context, "sms:" + receive, false);
                    }
                    AutomationService.INSTANCE.reconcile(context);
                    SmsForwarder.kick$default(SmsForwarder.INSTANCE, context, null, 2, null);
                    SmsDeliveryJob.INSTANCE.schedule(context);
                }
            } catch (Exception e) {
                SmsSettings smsSettings2 = SmsSettings.INSTANCE;
                Intrinsics.checkNotNull(context);
                smsSettings2.note(context, "Não foi possível guardar o SMS: " + e.getClass().getSimpleName());
            }
            pendingResult.finish();
            executorService.shutdown();
        } catch (Throwable th) {
            pendingResult.finish();
            executorService.shutdown();
            throw th;
        }
    }
}
