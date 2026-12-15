package com.weso.salat;

import android.app.NotificationManager;
import android.content.Context;

/**
 * Decides which state the single notification is in and posts it. The card itself
 * lives in Notif; the countdown there uses the system chronometer, so it ticks on
 * its own without waking the app.
 */
public final class Notifier {

    private Notifier() {
    }

    public static void updateLock(Context context) {
        Context ctx = context.getApplicationContext();
        if (AdhanService.playing) {
            Notif.post(ctx, Notif.ADHAN, AdhanService.playingSlot, 0L);
            return;
        }
        NextPrayer np = NextPrayer.compute(ctx);
        long now = System.currentTimeMillis();
        long minutes = (np.at - now) / 60000L;
        int pre = Prefs.preAlert(ctx) ? Prefs.preAlertMinutes(ctx) : 0;
        if (pre > 0 && minutes <= pre) {
            Notif.post(ctx, Notif.BEFORE, np.slot, np.at);
            return;
        }
        if (Prefs.afterAdhkar(ctx) && justPrayed(ctx, now)) {
            Notif.post(ctx, Notif.AFTER, np.slot, np.at);
            return;
        }
        Notif.post(ctx, Notif.REST, np.slot, np.at);
    }

    /** True while the after-prayer adhkar window is still open. */
    private static boolean justPrayed(Context ctx, long now) {
        PrayerCalc.Times t = NextPrayer.timesFor(ctx, 0);
        // a little longer than the reminder itself, so the state is still up when
        // the reminder alarm lands a few seconds late
        long window = (Math.max(5, Prefs.afterAdhkarMinutes(ctx)) + 10) * 60000L;
        for (int i = 0; i < NextPrayer.SLOT_TO_PC.length; i++) {
            long at = t.millis[NextPrayer.SLOT_TO_PC[i]];
            if (at <= now && now - at < window) {
                return true;
            }
        }
        return false;
    }

    public static void cancel(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.cancel(Notif.ID);
        }
    }
}
