package expo.modules.mozussd;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: AutomationService.kt */
@Metadata(d1 = {"\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\u0018\u0000 \t2\u00020\u0001:\u0001\tB\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0010\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007H\u0016J\u0010\u0010\b\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007H\u0016¨\u0006\n"}, d2 = {"Lexpo/modules/mozussd/SmsDeliveryJob;", "Landroid/app/job/JobService;", "<init>", "()V", "onStartJob", "", "params", "Landroid/app/job/JobParameters;", "onStopJob", "Companion", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class SmsDeliveryJob extends JobService {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);

    @Override // android.app.job.JobService
    public boolean onStartJob(final JobParameters params) {
        Intrinsics.checkNotNullParameter(params, "params");
        final SmsDeliveryJob service = this;
        SmsDeliveryJob smsDeliveryJob = this;
        if (!SmsSettings.INSTANCE.enabled(smsDeliveryJob) || !SmsSettings.INSTANCE.smsPermission(smsDeliveryJob)) {
            return false;
        }
        SmsForwarder.INSTANCE.kick(smsDeliveryJob, new Function0() { // from class: expo.modules.mozussd.SmsDeliveryJob$$ExternalSyntheticLambda0
            @Override // kotlin.jvm.functions.Function0
            public final Object invoke() {
                Unit onStartJob$lambda$1;
                onStartJob$lambda$1 = SmsDeliveryJob.onStartJob$lambda$1(service, params);
                return onStartJob$lambda$1;
            }
        });
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final Unit onStartJob$lambda$1(final SmsDeliveryJob smsDeliveryJob, final JobParameters jobParameters) {
        new Handler(Looper.getMainLooper()).post(new Runnable() { // from class: expo.modules.mozussd.SmsDeliveryJob$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                SmsDeliveryJob.onStartJob$lambda$1$lambda$0(smsDeliveryJob, jobParameters);
            }
        });
        return Unit.INSTANCE;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onStartJob$lambda$1$lambda$0(SmsDeliveryJob smsDeliveryJob, JobParameters jobParameters) {
        SmsDeliveryJob smsDeliveryJob2 = smsDeliveryJob;
        smsDeliveryJob.jobFinished(jobParameters, SmsSettings.INSTANCE.enabled(smsDeliveryJob2) && SmsSettings.INSTANCE.smsPermission(smsDeliveryJob2) && SmsStore.INSTANCE.get(smsDeliveryJob2).hasPending(SmsSettings.INSTANCE.raw(smsDeliveryJob2)));
    }

    /* compiled from: AutomationService.kt */
    @Metadata(d1 = {"\u0000\u0018\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007¨\u0006\b"}, d2 = {"Lexpo/modules/mozussd/SmsDeliveryJob$Companion;", "", "<init>", "()V", "schedule", "", "context", "Landroid/content/Context;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final void schedule(Context context) {
            Intrinsics.checkNotNullParameter(context, "context");
            if (SmsSettings.INSTANCE.enabled(context) && SmsSettings.INSTANCE.smsPermission(context) && SmsStore.INSTANCE.get(context).hasPending(SmsSettings.INSTANCE.raw(context))) {
                Object systemService = context.getSystemService("jobscheduler");
                Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.job.JobScheduler");
                JobScheduler jobScheduler = (JobScheduler) systemService;
                if (jobScheduler.getPendingJob(9044) != null) {
                    return;
                }
                jobScheduler.schedule(new JobInfo.Builder(9044, new ComponentName(context, (Class<?>) SmsDeliveryJob.class)).setRequiredNetworkType(1).setPersisted(true).setMinimumLatency(15000L).setBackoffCriteria(ClientesMbTransferPolicy.STEP_TIMEOUT_MS, 1).build());
            }
        }
    }

    @Override // android.app.job.JobService
    public boolean onStopJob(JobParameters params) {
        Intrinsics.checkNotNullParameter(params, "params");
        return SmsSettings.INSTANCE.enabled(this);
    }
}
