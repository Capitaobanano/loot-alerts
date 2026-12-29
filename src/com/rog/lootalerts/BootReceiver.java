package com.rog.lootalerts;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i == null ? null : i.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
        if (Scanner.any(c)) Scanner.start(c.getApplicationContext());
        Scanner.planLoads(c.getApplicationContext());
    }
}
