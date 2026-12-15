package com.weso.salat;

import android.content.Context;
import android.hardware.GeomagneticField;

/**
 * The sensors report a heading measured from magnetic north; the qibla bearing is
 * measured from true north. This converts one to the other for the current place,
 * using the geomagnetic model that ships with Android.
 */
public final class Declination {

    /** Rough fallback for Egypt, used only if the model call fails. */
    private static final float FALLBACK = 4.8f;

    private static float cachedDeg = FALLBACK;
    private static double cachedLat = 1.0e9;
    private static double cachedLon = 1.0e9;

    private Declination() {
    }

    /** Degrees east of true north, for the stored location. */
    public static synchronized float degrees(Context c) {
        double lat = Prefs.lat(c);
        double lon = Prefs.lon(c);
        if (Math.abs(lat - cachedLat) < 0.005 && Math.abs(lon - cachedLon) < 0.005) {
            return cachedDeg;
        }
        float d = FALLBACK;
        try {
            GeomagneticField f = new GeomagneticField((float) lat, (float) lon, 0f,
                    System.currentTimeMillis());
            d = f.getDeclination();
        } catch (Throwable ignored) {
        }
        cachedDeg = d;
        cachedLat = lat;
        cachedLon = lon;
        return d;
    }

    /** Magnetic heading in, true heading out, both clockwise from north. */
    public static float trueHeading(Context c, float magnetic) {
        return (magnetic + degrees(c) + 360f) % 360f;
    }
}
