package expo.modules.mozussd;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

public final class SmsDeliveryJob extends JobService {
    public static final Companion INSTANCE = new Companion();

    @Override public boolean onStartJob(JobParameters params) {
        try {
            Context c = getApplicationContext();
            if (SmsSettings.INSTANCE.enabled(c) && SmsSettings.INSTANCE.smsPermission(c)) {
                SmsForwarder.INSTANCE.kick(c, new Runnable() {
                    @Override public void run() { jobFinished(params, false); }
                });
                return true;
            }
        } catch (Exception ignored) {}
        return false;
    }
    @Override public boolean onStopJob(JobParameters params) { return true; }

    public static final class Companion {
        public final void schedule(Context context) {
            try {
                JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if (js == null) return;
                js.schedule(new JobInfo.Builder(9044, new ComponentName(context, SmsDeliveryJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPersisted(true)
                    .setMinimumLatency(15000L)
                    .build());
            } catch (Exception ignored) {}
        }
    }
}
