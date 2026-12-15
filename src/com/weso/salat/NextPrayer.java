package com.weso.salat;

import android.content.Context;

import java.util.Calendar;
import java.util.Locale;

/** Computes the next prayer and formats times and dates the same way everywhere. */
public final class NextPrayer {

    /** prayer slots in alarm order: 0 Fajr, 1 Dhuhr, 2 Asr, 3 Maghrib, 4 Isha */
    public static final int[] SLOT_TO_PC = {
            PrayerCalc.FAJR, PrayerCalc.DHUHR, PrayerCalc.ASR, PrayerCalc.MAGHRIB, PrayerCalc.ISHA
    };
    public static final int[] SLOT_LABEL = {
            R.string.fajr, R.string.dhuhr, R.string.asr, R.string.maghrib, R.string.isha
    };

    public static final String[] WEEKDAYS = {
            "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"
    };
    public static final String[] MONTHS = {
            "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
            "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    };

    public long at = Long.MAX_VALUE;
    /** index into PrayerCalc (0..5, includes sunrise) */
    public int pcIndex = PrayerCalc.FAJR;
    /** alarm slot 0..4, or -1 */
    public int slot = 0;
    public boolean tomorrow;

    public static PrayerCalc.Times timesFor(Context ctx, int dayOffset) {
        Method m = Prefs.method(ctx);
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, dayOffset);
        return PrayerCalc.compute(Prefs.lat(ctx), Prefs.lon(ctx),
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                m.fajrAngle, m.ishaAngle, m.ishaMinutes);
    }

    public static NextPrayer compute(Context ctx) {
        PrayerCalc.Times today = timesFor(ctx, 0);
        NextPrayer out = new NextPrayer();
        long now = System.currentTimeMillis();
        for (int slot = 0; slot < 5; slot++) {
            long t = today.millis[SLOT_TO_PC[slot]];
            if (t > now) {
                out.at = t;
                out.pcIndex = SLOT_TO_PC[slot];
                out.slot = slot;
                out.tomorrow = false;
                return out;
            }
        }
        PrayerCalc.Times tm = timesFor(ctx, 1);
        out.at = tm.millis[PrayerCalc.FAJR];
        out.pcIndex = PrayerCalc.FAJR;
        out.slot = 0;
        out.tomorrow = true;
        return out;
    }

    public String label(Context ctx) {
        return ctx.getString(SLOT_LABEL[slot]);
    }

    /**
     * The minute the time belongs to, rounded up. A time of 4:56:43 is shown as 4:57, so
     * the clock on the card is never up to a minute earlier than the adhan itself.
     */
    public static String formatTime(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms + 59999L);
        int h = c.get(Calendar.HOUR_OF_DAY);
        int mi = c.get(Calendar.MINUTE);
        int h12 = h % 12;
        if (h12 == 0) {
            h12 = 12;
        }
        return String.format(Locale.US, "%d:%02d %s", h12, mi, h < 12 ? "ص" : "م");
    }

    public static String formatDate(Calendar c) {
        int wd = c.get(Calendar.DAY_OF_WEEK) - 1;
        int mo = c.get(Calendar.MONTH);
        if (wd < 0 || wd > 6) {
            wd = 0;
        }
        if (mo < 0 || mo > 11) {
            mo = 0;
        }
        return WEEKDAYS[wd] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[mo];
    }

    public static String countdown(long millis) {
        long left = Math.max(0L, millis) / 1000L;
        return String.format(Locale.US, "%02d:%02d:%02d",
                left / 3600L, (left % 3600L) / 60L, left % 60L);
    }
}
