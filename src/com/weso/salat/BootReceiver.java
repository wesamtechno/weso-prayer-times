package com.weso.salat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Re-queues alarms after a reboot, an app update, or a clock/timezone change. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null && intent.getAction() != null ? intent.getAction() : "";
        Log.i("BootReceiver", "rescheduling after " + action);
        try {
            AdhanScheduler.reschedule(context.getApplicationContext());
        } catch (Throwable t) {
            Log.w("BootReceiver", "reschedule failed", t);
        }
    }
}
