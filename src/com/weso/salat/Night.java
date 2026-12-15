package com.weso.salat;

import android.content.Context;

import java.util.Calendar;

/** Night calculation: the last third of the night and the sahr window. */
public final class Night {

    private Night() {
    }

    /** {start of last third, Fajr} for the night that is running now. */
    public static long[] lastThird(Context ctx) {
        long now = System.currentTimeMillis();
        PrayerCalc.Times today = NextPrayer.timesFor(ctx, 0);
        PrayerCalc.Times tomorrow = NextPrayer.timesFor(ctx, 1);
        PrayerCalc.Times yesterday = NextPrayer.timesFor(ctx, -1);

        long fajr = today.millis[PrayerCalc.FAJR];
        long maghrib = today.millis[PrayerCalc.MAGHRIB];
        if (now < fajr) {
            // still in the night that started yesterday evening
            maghrib = yesterday.millis[PrayerCalc.MAGHRIB];
        } else {
            fajr = tomorrow.millis[PrayerCalc.FAJR];
        }
        long night = fajr - maghrib;
        if (night <= 0) {
            return new long[]{fajr, fajr};
        }
        long third = night / 3L;
        return new long[]{maghrib + 2L * third, fajr};
    }

    public static String format(long ms) {
        return NextPrayer.formatTime(ms);
    }

    public static String remaining(long target) {
        long left = target - System.currentTimeMillis();
        if (left <= 0) {
            return "";
        }
        long minutes = left / 60000L;
        long h = minutes / 60L;
        long m = minutes % 60L;
        if (h > 0) {
            return h + " س " + m + " د";
        }
        return m + " د";
    }

    public static Calendar today() {
        return Calendar.getInstance();
    }
}
