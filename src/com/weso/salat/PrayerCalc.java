package com.weso.salat;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Prayer time calculation. Pure Java, no Android dependencies, so it can be
 * checked against published tables on a desktop JVM.
 *
 * Times are returned as epoch milliseconds (UTC instants), so daylight saving
 * is handled by the device time zone at display time.
 */
public final class PrayerCalc {

    public static final int FAJR = 0;
    public static final int SUNRISE = 1;
    public static final int DHUHR = 2;
    public static final int ASR = 3;
    public static final int MAGHRIB = 4;
    public static final int ISHA = 5;

    private static final double DEG = Math.PI / 180.0;
    private static final int ITERATIONS = 2;

    public static final class Times {
        /** epoch millis, index 0..5 */
        public final long[] millis = new long[6];
        /** UTC hours of day, kept for verification */
        public final double[] hours = new double[6];
    }

    private PrayerCalc() {
    }

    /**
     * @param lat     latitude in degrees, north positive
     * @param lng     longitude in degrees, east positive
     * @param year    local calendar year of the day being calculated
     * @param month   1..12
     * @param day     1..31
     * @param fajrAngle  sun depression at Fajr, degrees (positive)
     * @param ishaAngle  sun depression at Isha, degrees (positive), ignored when ishaMinutes > 0
     * @param ishaMinutes when > 0, Isha is this many minutes after Maghrib
     */
    public static Times compute(double lat, double lng, int year, int month, int day,
                                double fajrAngle, double ishaAngle, int ishaMinutes) {
        double jdBase = julian(year, month, day) - lng / (15.0 * 24.0);
        Times out = new Times();

        // initial pass
        double[] h = new double[6];
        for (int i = 0; i < 6; i++) {
            h[i] = timeFor(i, lat, lng, jdBase, fajrAngle, ishaAngle, ishaMinutes, Double.NaN);
        }
        // refine with the sun position at the estimated moment
        for (int it = 0; it < ITERATIONS; it++) {
            for (int i = 0; i < 6; i++) {
                double t = timeFor(i, lat, lng, jdBase, fajrAngle, ishaAngle, ishaMinutes, h[i]);
                if (!Double.isNaN(t)) {
                    h[i] = t;
                }
            }
        }

        long utcMidnight = utcMidnight(year, month, day);
        for (int i = 0; i < 6; i++) {
            out.hours[i] = h[i];
            out.millis[i] = utcMidnight + Math.round(h[i] * 3600000.0);
        }
        return out;
    }

    /** One prayer time in UTC hours; prevTime is the previous estimate for the same prayer, or NaN. */
    private static double timeFor(int index, double lat, double lng, double jdBase,
                                  double fajrAngle, double ishaAngle, int ishaMinutes,
                                  double prevTime) {
        double jd = Double.isNaN(prevTime) ? jdBase : jdBase + prevTime / 24.0;
        double[] sun = sunPosition(jd);
        double decl = sun[0];
        double eqT = sun[1];
        double noon = 12.0 - eqT - lng / 15.0;

        switch (index) {
            case FAJR:
                return noon - hourAngle(lat, decl, -fajrAngle);
            case SUNRISE:
                return noon - hourAngle(lat, decl, -0.833);
            case DHUHR:
                return noon;
            case ASR: {
                double alt = darccot(1.0 + dtan(Math.abs(lat - decl)));
                return noon + hourAngle(lat, decl, alt);
            }
            case MAGHRIB:
                return noon + hourAngle(lat, decl, -0.833);
            case ISHA: {
                if (ishaMinutes > 0) {
                    double maghrib = noon + hourAngle(lat, decl, -0.833);
                    return maghrib + ishaMinutes / 60.0;
                }
                return noon + hourAngle(lat, decl, -ishaAngle);
            }
            default:
                return Double.NaN;
        }
    }

    /** Hours from solar noon for the sun to reach the given altitude (degrees, negative below horizon). */
    private static double hourAngle(double lat, double decl, double altitude) {
        double cosH = (dsin(altitude) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        if (cosH > 1.0) {
            cosH = 1.0;
        } else if (cosH < -1.0) {
            cosH = -1.0;
        }
        return darccos(cosH) / 15.0;
    }

    /** {declination degrees, equation of time hours} */
    static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2.0 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0;
        ra = fixHour(ra);
        double eqT = q / 15.0 - ra;
        if (eqT > 12.0) {
            eqT -= 24.0;
        } else if (eqT < -12.0) {
            eqT += 24.0;
        }
        double decl = darcsin(dsin(e) * dsin(l));
        return new double[]{decl, eqT};
    }

    static long utcMidnight(int year, int month, int day) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year, month - 1, day, 0, 0, 0);
        return c.getTimeInMillis();
    }

    /** Julian date for the given calendar date. */
    static double julian(int year, int month, int day) {
        int y = year;
        int m = month;
        if (m <= 2) {
            y -= 1;
            m += 12;
        }
        double a = Math.floor(y / 100.0);
        double b = 2.0 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
    }

    private static double dsin(double d) {
        return Math.sin(d * DEG);
    }

    private static double dcos(double d) {
        return Math.cos(d * DEG);
    }

    private static double dtan(double d) {
        return Math.tan(d * DEG);
    }

    private static double darcsin(double x) {
        if (x > 1.0) {
            x = 1.0;
        } else if (x < -1.0) {
            x = -1.0;
        }
        return Math.asin(x) / DEG;
    }

    private static double darccos(double x) {
        if (x > 1.0) {
            x = 1.0;
        } else if (x < -1.0) {
            x = -1.0;
        }
        return Math.acos(x) / DEG;
    }

    private static double darctan2(double y, double x) {
        return Math.atan2(y, x) / DEG;
    }

    private static double darccot(double x) {
        return Math.atan2(1.0, x) / DEG;
    }

    private static double fixAngle(double a) {
        return a - 360.0 * Math.floor(a / 360.0);
    }

    private static double fixHour(double a) {
        return a - 24.0 * Math.floor(a / 24.0);
    }
}
