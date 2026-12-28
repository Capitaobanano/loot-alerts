package com.rog.lootalerts;
import android.app.job.*;
import android.content.Context;
/** Runs a check if the phone skipped the planned one. */
public class BackupJob extends JobService {
    @Override public boolean onStartJob(final JobParameters params) {
        final Context app = getApplicationContext();
        long now = System.currentTimeMillis();
        if (!Scanner.on(app) || now < Scanner.prefs(app).getLong("next", 0) + 2 * Scanner.MIN) return false;
        new Thread(new Runnable() { public void run() {
            try { Scanner.run(app, false); } finally { jobFinished(params, false); }
        } }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params) { return true; }
}
