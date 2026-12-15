package com.weso.salat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/**
 * Schedules the adhan alarms, the pre-prayer alerts, the adhkar reminders and the
 * widget refresh tick. Everything is re-queued whenever a prayer fires, after a
 * reboot, after a clock or timezone change, and when settings change.
 */
public final class AdhanScheduler {

    private static final int DAYS_AHEAD = 8;
    private static final int PRE_BASE = 200;
    private static final int ADHKAR_M = 500;
    private static final int ADHKAR_E = 501;
    private static final int SLEEP = 510;
    private static final int WAKE = 511;
    private static final int KAHF = 520;
    private static final int NUDGE_M = 521;
    private static final int NUDGE_E = 522;
    private static final int WIDGET_TICK = 600;
    private static final int FAST_CHECK = 530;
    private static final int AFTER_BASE = 700;

    private AdhanScheduler() {
    }

    public static void reschedule(Context context) {
        Context ctx = context.getApplicationContext();
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        cancelAll(am, ctx);

        Method m = Prefs.method(ctx);
        double lat = Prefs.lat(ctx);
        double lon = Prefs.lon(ctx);
        long now = System.currentTimeMillis();
        int preMin = Prefs.preAlertMinutes(ctx);
        boolean preOn = Prefs.preAlert(ctx);
        boolean afterOn = Prefs.afterAdhkar(ctx);
        int afterMin = Prefs.afterAdhkarMinutes(ctx);

        Calendar day = Calendar.getInstance();
        day.set(Calendar.HOUR_OF_DAY, 0);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);

        boolean allExact = true;
        boolean recorded = false;
        for (int d = 0; d < DAYS_AHEAD; d++) {
            PrayerCalc.Times t = PrayerCalc.compute(lat, lon,
                    day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
                    m.fajrAngle, m.ishaAngle, m.ishaMinutes);
            for (int slot = 0; slot < 5; slot++) {
                long at = t.millis[NextPrayer.SLOT_TO_PC[slot]];
                if (at <= now + 2000L) {
                    continue;
                }
                if (Prefs.adhanMode(ctx, slot) != Prefs.ADHAN_OFF) {
                    // setAlarmClock is the strongest alarm Android has: exact, exempt from
                    // Doze and app standby, and the only one a frozen app still gets on
                    // time. A prayer time must not be handed to an inexact alarm.
                    if (!setAlarmClock(am, ctx, adhanIntent(ctx, slot), d * 10 + slot, at)) {
                        allExact = false;
                    }
                    if (!recorded && at > now) {
                        Prefs.setAdhanScheduled(ctx, slot, at);
                        recorded = true;
                    }
                }
                if (preOn && preMin > 0) {
                    long pre = at - preMin * 60000L;
                    if (pre > now + 2000L) {
                        if (!setExact(am, ctx, preIntent(ctx, slot, at), PRE_BASE + d * 10 + slot, pre)) {
                            allExact = false;
                        }
                    }
                }
                // the adhkar after the prayer. Inexact on purpose: a few minutes late
                // costs nothing, and it keeps the exact alarms for the prayer itself.
                // It follows his adhan setting: no adhan for a prayer, no adhkar after it.
                if (afterOn && Prefs.adhanMode(ctx, slot) != Prefs.ADHAN_OFF) {
                    long after = at + afterMin * 60000L;
                    if (after > now + 2000L) {
                        setInexactWindow(am, ctx, afterIntent(ctx, slot),
                                AFTER_BASE + d * 10 + slot, after);
                    }
                }
            }
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
        Prefs.setExactDenied(ctx, !allExact);

        if (Prefs.adhkarReminder(ctx, true)) {
            scheduleAdhkar(am, ctx, true);
        }
        if (Prefs.adhkarReminder(ctx, false)) {
            scheduleAdhkar(am, ctx, false);
        }
        if (Prefs.sleepReminder(ctx)) {
            Calendar sc = Prefs.atMinutesToday(Prefs.sleepMinutes(ctx));
            if (sc.getTimeInMillis() <= now + 2000L) {
                sc.add(Calendar.DAY_OF_MONTH, 1);
            }
            setInexact(am, ctx, simple(ctx, AdhanReceiver.ACTION_SLEEP), SLEEP, sc.getTimeInMillis());
        }
        if (Prefs.wakeReminder(ctx)) {
            // wake adhkar: twenty minutes after Fajr
            PrayerCalc.Times ft = PrayerCalc.compute(lat, lon,
                    Calendar.getInstance().get(Calendar.YEAR),
                    Calendar.getInstance().get(Calendar.MONTH) + 1,
                    Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
                    m.fajrAngle, m.ishaAngle, m.ishaMinutes);
            long wakeAt = ft.millis[PrayerCalc.FAJR] + 20L * 60000L;
            if (wakeAt <= now + 2000L) {
                Calendar tc = Calendar.getInstance();
                tc.add(Calendar.DAY_OF_MONTH, 1);
                PrayerCalc.Times f2 = PrayerCalc.compute(lat, lon, tc.get(Calendar.YEAR),
                        tc.get(Calendar.MONTH) + 1, tc.get(Calendar.DAY_OF_MONTH),
                        m.fajrAngle, m.ishaAngle, m.ishaMinutes);
                wakeAt = f2.millis[PrayerCalc.FAJR] + 20L * 60000L;
            }
            setInexact(am, ctx, simple(ctx, AdhanReceiver.ACTION_WAKE), WAKE, wakeAt);
        }

        if (Prefs.kahfReminder(ctx)) {
            Calendar k = Calendar.getInstance();
            k.set(Calendar.HOUR_OF_DAY, 8);
            k.set(Calendar.MINUTE, 0);
            k.set(Calendar.SECOND, 0);
            k.set(Calendar.MILLISECOND, 0);
            while (k.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY
                    || k.getTimeInMillis() <= now + 2000L) {
                k.add(Calendar.DAY_OF_MONTH, 1);
            }
            setInexact(am, ctx, simple(ctx, AdhanReceiver.ACTION_KAHF), KAHF, k.getTimeInMillis());
        }
        if (Prefs.adhkarNudge(ctx)) {
            Calendar nm1 = Prefs.atMinutesToday(11 * 60);
            if (nm1.getTimeInMillis() <= now + 2000L) {
                nm1.add(Calendar.DAY_OF_MONTH, 1);
            }
            setInexact(am, ctx, simple(ctx, AdhanReceiver.ACTION_NUDGE_M), NUDGE_M, nm1.getTimeInMillis());
            Calendar ne = Prefs.atMinutesToday(21 * 60);
            if (ne.getTimeInMillis() <= now + 2000L) {
                ne.add(Calendar.DAY_OF_MONTH, 1);
            }
            setInexact(am, ctx, simple(ctx, AdhanReceiver.ACTION_NUDGE_E), NUDGE_E, ne.getTimeInMillis());
        }

        if (Prefs.fastReminder(ctx)) {
            Calendar fc = Calendar.getInstance();
            fc.set(Calendar.HOUR_OF_DAY, 20);
            fc.set(Calendar.MINUTE, 30);
            fc.set(Calendar.SECOND, 0);
            fc.set(Calendar.MILLISECOND, 0);
            if (fc.getTimeInMillis() <= now + 2000L) {
                fc.add(Calendar.DAY_OF_MONTH, 1);
            }
            setInexact(am, ctx, simple(ctx, AdhanReceiver.ACTION_FAST), FAST_CHECK,
                    fc.getTimeInMillis());
        }

        WidgetProvider.render(ctx);
        WidgetLarge.render(ctx);
        WidgetAlarms.schedule(ctx);
        Notifier.updateLock(ctx);
    }

    private static void cancelAll(AlarmManager am, Context ctx) {
        for (int d = 0; d < DAYS_AHEAD; d++) {
            for (int slot = 0; slot < 5; slot++) {
                try {
                    am.cancel(pi(ctx, adhanIntent(ctx, slot), d * 10 + slot));
                    am.cancel(pi(ctx, preIntent(ctx, slot, 0L), PRE_BASE + d * 10 + slot));
                    am.cancel(pi(ctx, afterIntent(ctx, slot), AFTER_BASE + d * 10 + slot));
                } catch (Throwable ignored) {
                }
            }
        }
        try {
            am.cancel(pi(ctx, adhkarIntent(ctx, true), ADHKAR_M));
            am.cancel(pi(ctx, adhkarIntent(ctx, false), ADHKAR_E));
            am.cancel(pi(ctx, simple(ctx, AdhanReceiver.ACTION_SLEEP), SLEEP));
            am.cancel(pi(ctx, simple(ctx, AdhanReceiver.ACTION_WAKE), WAKE));
            am.cancel(pi(ctx, simple(ctx, AdhanReceiver.ACTION_KAHF), KAHF));
            am.cancel(pi(ctx, simple(ctx, AdhanReceiver.ACTION_NUDGE_M), NUDGE_M));
            am.cancel(pi(ctx, simple(ctx, AdhanReceiver.ACTION_NUDGE_E), NUDGE_E));
            am.cancel(pi(ctx, simple(ctx, AdhanReceiver.ACTION_FAST), FAST_CHECK));
        } catch (Throwable ignored) {
        }
    }

    private static Intent adhanIntent(Context ctx, int slot) {
        Intent i = new Intent(ctx, AdhanReceiver.class);
        i.setAction(AdhanReceiver.ACTION_ADHAN);
        i.putExtra(AdhanReceiver.EXTRA_PRAYER, slot);
        return i;
    }

    private static Intent preIntent(Context ctx, int slot, long prayerAt) {
        Intent i = new Intent(ctx, AdhanReceiver.class);
        i.setAction(AdhanReceiver.ACTION_PRE);
        i.putExtra(AdhanReceiver.EXTRA_PRAYER, slot);
        i.putExtra(AdhanReceiver.EXTRA_AT, prayerAt);
        return i;
    }

    private static Intent afterIntent(Context ctx, int slot) {
        Intent i = new Intent(ctx, AdhanReceiver.class);
        i.setAction(AdhanReceiver.ACTION_AFTER_ADHKAR);
        i.putExtra(AdhanReceiver.EXTRA_PRAYER, slot);
        return i;
    }

    private static Intent simple(Context ctx, String action) {
        Intent i = new Intent(ctx, AdhanReceiver.class);
        i.setAction(action);
        return i;
    }

    private static Intent adhkarIntent(Context ctx, boolean morning) {
        Intent i = new Intent(ctx, AdhanReceiver.class);
        i.setAction(morning ? AdhanReceiver.ACTION_ADHKAR_M : AdhanReceiver.ACTION_ADHKAR_E);
        return i;
    }

    private static PendingIntent pi(Context ctx, Intent intent, int requestCode) {
        return PendingIntent.getBroadcast(ctx, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /**
     * The alarm-clock form. Android keeps it exact even in Doze and while the app is in
     * app standby, which is what a prayer time needs. Falls back to the exact alarm, then
     * to the inexact one, if the phone refuses it.
     */
    private static boolean setAlarmClock(AlarmManager am, Context ctx, Intent intent,
                                         int requestCode, long at) {
        PendingIntent p = pi(ctx, intent, requestCode);
        Intent show = new Intent(ctx, MainActivity.class);
        PendingIntent showPi = PendingIntent.getActivity(ctx, 900 + requestCode, show,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, showPi), p);
            return true;
        } catch (Throwable ignored) {
            // no permission for it on this phone
        }
        return setExact(am, ctx, intent, requestCode, at);
    }

    private static boolean setExact(AlarmManager am, Context ctx, Intent intent, int requestCode, long at) {
        PendingIntent p = pi(ctx, intent, requestCode);
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
                return true;
            } catch (Throwable ignored) {
                // no exact alarm permission
            }
            try {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
            } catch (Throwable ignored) {
            }
            return false;
        }
        try {
            am.set(AlarmManager.RTC_WAKEUP, at, p);
        } catch (Throwable ignored) {
        }
        return true;
    }

    /** Inexact on purpose: reminders do not need to the second, and this spares the battery. */
    private static void setInexact(AlarmManager am, Context ctx, Intent intent, int requestCode, long at) {
        PendingIntent p = pi(ctx, intent, requestCode);
        try {
            am.setWindow(AlarmManager.RTC_WAKEUP, at, 15 * 60000L, p);
        } catch (Throwable t) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, at, p);
            } catch (Throwable ignored) {
            }
        }
    }

    /** A reminder that may run a few minutes late: no exact alarm, no wake lock. */
    private static void setInexactWindow(AlarmManager am, Context ctx, Intent intent,
                                        int requestCode, long at) {
        PendingIntent p = pi(ctx, intent, requestCode);
        try {
            am.setWindow(AlarmManager.RTC_WAKEUP, at, 5 * 60000L, p);
        } catch (Throwable t) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, at, p);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void scheduleAdhkar(AlarmManager am, Context ctx, boolean morning) {
        Calendar c = Prefs.atMinutesToday(Prefs.adhkarMinutes(ctx, morning));
        if (c.getTimeInMillis() <= System.currentTimeMillis() + 2000L) {
            c.add(Calendar.DAY_OF_MONTH, 1);
        }
        setExact(am, ctx, adhkarIntent(ctx, morning), morning ? ADHKAR_M : ADHKAR_E,
                c.getTimeInMillis());
    }

    public static boolean canScheduleExact(Context ctx) {
        if (Build.VERSION.SDK_INT < 31) {
            return true;
        }
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return false;
        }
        try {
            return am.canScheduleExactAlarms();
        } catch (Throwable t) {
            return false;
        }
    }
}
