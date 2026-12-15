package com.weso.salat;

import android.content.Context;
import android.os.Build;

import java.util.Calendar;
import java.util.Locale;

/** Hijri date, Umm al-Qura by default, with the user's day adjustment applied. */
public final class HijriDate {

    private static final String[] MONTHS = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    private HijriDate() {
    }

    public static String format(Context ctx, Calendar greg) {
        // one Hijri date for the whole app: the manual adjustment plus the moon
        // sighting shift set on the imsakiya screen
        int[] ymdShifted = ymdShifted(ctx, greg);
        int[] ymd = new int[]{ymdShifted[0], ymdShifted[1] - 1, ymdShifted[2]};
        return String.format(Locale.US, "%d %s %d هـ", ymd[2], MONTHS[ymd[1]], ymd[0]);
    }

    /** {year, month 1..12, day} for a Gregorian instant, with the user's day adjustment. */
    public static int[] ymd(Context ctx, Calendar greg) {
        Calendar g = Calendar.getInstance();
        g.setTimeInMillis(greg.getTimeInMillis());
        g.add(Calendar.DAY_OF_MONTH, Prefs.hijriAdjust(ctx));
        int[] y = toHijri(g);
        return new int[]{y[0], y[1] + 1, y[2]};
    }

    /** Hijri date with both the user's day adjustment and the moon sighting shift. */
    public static int[] ymdShifted(Context ctx, Calendar greg) {
        Calendar g = Calendar.getInstance();
        g.setTimeInMillis(greg.getTimeInMillis());
        g.add(Calendar.DAY_OF_MONTH, Prefs.ramadanShift(ctx));
        return ymd(ctx, g);
    }

    public static String monthName(int m) {
        if (m < 1 || m > 12) {
            return "";
        }
        return MONTHS[m - 1];
    }

    private static int[] toHijri(Calendar g) {
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                android.icu.util.IslamicCalendar ic = new android.icu.util.IslamicCalendar();
                ic.setCalculationType(android.icu.util.IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
                ic.setTimeInMillis(g.getTimeInMillis());
                int y = ic.get(android.icu.util.Calendar.YEAR);
                int m = ic.get(android.icu.util.Calendar.MONTH);
                int d = ic.get(android.icu.util.Calendar.DAY_OF_MONTH);
                if (m < 0 || m > 11) {
                    m = 0;
                }
                return new int[]{y, m, d};
            } catch (Throwable ignored) {
            }
        }
        return tabular(g);
    }

    /** Kuwaiti algorithm, used only on very old Android versions. */
    private static int[] tabular(Calendar g) {
        int day = g.get(Calendar.DAY_OF_MONTH);
        int month = g.get(Calendar.MONTH) + 1;
        int year = g.get(Calendar.YEAR);
        int jd;
        if ((year > 1582) || (year == 1582 && month > 10) || (year == 1582 && month == 10 && day > 14)) {
            jd = (1461 * (year + 4800 + (month - 14) / 12)) / 4
                    + (367 * (month - 2 - 12 * ((month - 14) / 12))) / 12
                    - (3 * ((year + 4900 + (month - 14) / 12) / 100)) / 4 + day - 32075;
        } else {
            jd = 367 * year - (7 * (year + 5001 + (month - 9) / 7)) / 4
                    + (275 * month) / 9 + day + 1729777;
        }
        int l = jd - 1948440 + 10632;
        int n = (l - 1) / 10631;
        l = l - 10631 * n + 354;
        int j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238);
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29;
        int m = (24 * l) / 709;
        int d = l - (709 * m) / 24;
        int y = 30 * n + j - 30;
        if (m < 1) {
            m = 1;
        }
        if (m > 12) {
            m = 12;
        }
        return new int[]{y, m - 1, d};
    }
}
