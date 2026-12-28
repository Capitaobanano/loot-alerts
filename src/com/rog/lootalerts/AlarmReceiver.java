package com.rog.lootalerts;
import android.content.*;
public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Scanner.on(c)) return;
        final Context app = c.getApplicationContext();
        final PendingResult r = goAsync();
        new Thread(new Runnable() { public void run() {
            try { Scanner.run(app, false); } finally { r.finish(); }
        } }).start();
    }
}
