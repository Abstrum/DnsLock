package com.dos.dnslock;

import android.app.job.*;
import android.content.*;
import android.provider.Settings;

// Backup if the service is killed: one job fires on a DNS change, one every 15 minutes
public class WatchJob extends JobService {
    private static final int ON_CHANGE = 1, PERIODIC = 2;

    static void schedule(Context c) {
        JobScheduler js = c.getSystemService(JobScheduler.class);
        ComponentName me = new ComponentName(c, WatchJob.class);
        JobInfo.Builder change = new JobInfo.Builder(ON_CHANGE, me)
                .setTriggerContentUpdateDelay(500).setTriggerContentMaxDelay(2000);
        for (String key : new String[]{Guard.MODE, Guard.HOST})
            change.addTriggerContentUri(new JobInfo.TriggerContentUri(Settings.Global.getUriFor(key), 0));
        js.schedule(change.build());
        if (js.getPendingJob(PERIODIC) == null)
            js.schedule(new JobInfo.Builder(PERIODIC, me).setPeriodic(15 * 60 * 1000).build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        if (!Guard.enabled(this)) return false;
        Guard.enforce(this);
        boolean oneShot = p.getJobId() == ON_CHANGE;
        // Trigger jobs are one-shot: finish this one, then start() re-arms it
        if (oneShot) jobFinished(p, false);
        Guard.start(this);
        return oneShot;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }
}
