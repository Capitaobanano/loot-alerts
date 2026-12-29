package com.rog.lootalerts;
import android.app.job.*;
import android.content.Context;
/** Loads prize lists slowly while the app is closed. */
public class LoadJob extends JobService {
    @Override public boolean onStartJob(final JobParameters params) {
        final Context app = getApplicationContext();
        new Thread(new Runnable() { public void run() {
            try { Scanner.load(app); } finally { jobFinished(params, false); }
        } }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters params) { Scanner.stopLoad = true; return false; }
}
