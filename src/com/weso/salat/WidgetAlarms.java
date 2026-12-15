package com.weso.salat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * The widget's countdown is written in words, so it has to be rewritten when the words
 * change and at no other time: one hour, thirty minutes, ten minutes and one minute
 * before the next prayer, and once just after it. These are inexact alarms, so the
 * system batches them with other work and they cost almost nothing; the prayer itself
 * keeps its exact alarm. Request codes 700 and up belong to these and never overlap
 * the prayer or reminder alarms.
 */
public final class WidgetAlarms {

    public static final String ACTION_REFRESH = "com.weso.salat.WIDGET_REFRESH";

    private static final int BASE = 800;   // 500s are the reminders, 700s the after-prayer adhkar
    private static final long[] BEFORE = {3600000L, 1800000L, 600000L, 60000L};

    private WidgetAlarms() {
    }

    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        for (int i = 0; i < BEFORE.length + 1; i++) {
            am.cancel(intent(ctx, i));
        }
        NextPrayer np = NextPrayer.compute(ctx);
        long now = System.currentTimeMillis();
        int slot = 0;
        for (long off : BEFORE) {
            long at = np.at - off;
            if (at > now + 30000L) {
                am.set(AlarmManager.RTC, at, intent(ctx, slot));
                slot++;
            }
        }
        if (np.at > now) {
            am.set(AlarmManager.RTC, np.at + 30000L, intent(ctx, BEFORE.length));
        }
    }

    private static PendingIntent intent(Context ctx, int index) {
        Intent i = new Intent(ctx, AdhanReceiver.class);
        i.setAction(ACTION_REFRESH);
        i.setData(Uri.parse("salat://widget/" + index));
        return PendingIntent.getBroadcast(ctx, BASE + index, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
