package expo.modules.mozussd;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

public final class OutgoingSmsJob extends JobService {
    public static final Companion INSTANCE = new Companion();

    @Override public boolean onStartJob(final JobParameters params) {
        final OutgoingSmsJob self = this;
        try {
            OutgoingSmsAgent.INSTANCE.tick(getApplicationContext());
        } finally {
            new Handler(Looper.getMainLooper()).post(() -> self.jobFinished(params, false));
        }
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return true; }

    public static final class Companion {
        public final void schedule(Context c) {
            try {
                JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
                if (js == null) return;
                js.schedule(new JobInfo.Builder(9057, new ComponentName(c, OutgoingSmsJob.class))
                    .setPersisted(true)
                    .setMinimumLatency(15000L)
                    .build());
            } catch (Exception ignored) {}
        }
    }
}
