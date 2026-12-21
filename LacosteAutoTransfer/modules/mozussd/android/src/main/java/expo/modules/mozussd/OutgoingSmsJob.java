package expo.modules.mozussd;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;

/* compiled from: OutgoingSmsAgent.kt */
@Metadata(d1 = {"\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0010\u000b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\u0018\u0000 \t2\u00020\u0001:\u0001\tB\u0007¢\u0006\u0004\b\u0002\u0010\u0003J\u0010\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007H\u0016J\u0010\u0010\b\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007H\u0016¨\u0006\n"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsJob;", "Landroid/app/job/JobService;", "<init>", "()V", "onStartJob", "", "params", "Landroid/app/job/JobParameters;", "onStopJob", "Companion", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
/* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
public final class OutgoingSmsJob extends JobService {

    /* renamed from: Companion, reason: from kotlin metadata */
    public static final Companion INSTANCE = new Companion(null);

    @Override // android.app.job.JobService
    public boolean onStartJob(final JobParameters params) {
        Intrinsics.checkNotNullParameter(params, "params");
        final OutgoingSmsJob service = this;
        if (!OutgoingSmsAgent.INSTANCE.enabled(this)) {
            return false;
        }
        new Thread(new Runnable() { // from class: expo.modules.mozussd.OutgoingSmsJob$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                OutgoingSmsJob.onStartJob$lambda$1(service, params);
            }
        }, "VendaAuto-sms-recovery").start();
        return true;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onStartJob$lambda$1(final OutgoingSmsJob outgoingSmsJob, final JobParameters jobParameters) {
        try {
            OutgoingSmsAgent outgoingSmsAgent = OutgoingSmsAgent.INSTANCE;
            Context applicationContext = outgoingSmsJob.getApplicationContext();
            Intrinsics.checkNotNullExpressionValue(applicationContext, "getApplicationContext(...)");
            outgoingSmsAgent.tick(applicationContext);
        } finally {
            new Handler(outgoingSmsJob.getMainLooper()).post(new Runnable() { // from class: expo.modules.mozussd.OutgoingSmsJob$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    OutgoingSmsJob.onStartJob$lambda$1$lambda$0(outgoingSmsJob, jobParameters);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static final void onStartJob$lambda$1$lambda$0(OutgoingSmsJob outgoingSmsJob, JobParameters jobParameters) {
        outgoingSmsJob.jobFinished(jobParameters, OutgoingSmsAgent.INSTANCE.enabled(outgoingSmsJob));
    }

    /* compiled from: OutgoingSmsAgent.kt */
    @Metadata(d1 = {"\u0000\u0018\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\u000e\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007¨\u0006\b"}, d2 = {"Lexpo/modules/mozussd/OutgoingSmsJob$Companion;", "", "<init>", "()V", "schedule", "", "c", "Landroid/content/Context;", "mozusd_release"}, k = 1, mv = {2, 1, 0}, xi = 48)
    /* loaded from: /home/workdir/artifacts/VendaAuto_Recovered/FINAL_RECOVERY/dex/classes3.dex */
    public static final class Companion {
        public /* synthetic */ Companion(DefaultConstructorMarker defaultConstructorMarker) {
            this();
        }

        private Companion() {
        }

        public final void schedule(Context c) {
            Intrinsics.checkNotNullParameter(c, "c");
            if (OutgoingSmsAgent.INSTANCE.enabled(c)) {
                Object systemService = c.getSystemService("jobscheduler");
                Intrinsics.checkNotNull(systemService, "null cannot be cast to non-null type android.app.job.JobScheduler");
                JobScheduler jobScheduler = (JobScheduler) systemService;
                if (jobScheduler.getPendingJob(9057) != null) {
                    return;
                }
                jobScheduler.schedule(new JobInfo.Builder(9057, new ComponentName(c, (Class<?>) OutgoingSmsJob.class)).setPersisted(true).setMinimumLatency(ClientesMbTransferPolicy.STEP_TIMEOUT_MS).setBackoffCriteria(ClientesMbTransferPolicy.STEP_TIMEOUT_MS, 1).build());
            }
        }
    }

    @Override // android.app.job.JobService
    public boolean onStopJob(JobParameters params) {
        Intrinsics.checkNotNullParameter(params, "params");
        return OutgoingSmsAgent.INSTANCE.enabled(this);
    }
}
