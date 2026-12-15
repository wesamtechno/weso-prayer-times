package com.weso.salat;

import android.content.Context;

/** A short list of cities the app can switch to, and the distance helper for travel mode. */
public final class Cities {

    public static final String[] NAMES = {
            "القاهرة", "الجيزة", "الإسكندرية", "المنصورة", "أسيوط", "أسوان", "بورسعيد",
            "الغردقة", "شرم الشيخ", "مكة المكرمة", "المدينة المنورة", "جدة", "الرياض",
            "دبي", "الدوحة", "الكويت", "المنامة", "مسقط", "عمان", "بيروت", "القاهرة الجديدة"
    };

    public static final double[][] COORDS = {
            {30.0444, 31.2357}, {30.0131, 31.2089}, {31.2001, 29.9187}, {31.0409, 31.3785},
            {27.1809, 31.1837}, {24.0889, 32.8998}, {31.2653, 32.3019}, {27.2579, 33.8116},
            {27.9158, 34.3300}, {21.4225, 39.8262}, {24.4672, 39.6111}, {21.4858, 39.1925},
            {24.7136, 46.6753}, {25.2048, 55.2708}, {25.2854, 51.5310}, {29.3759, 47.9774},
            {26.2285, 50.5860}, {23.5880, 58.3829}, {31.9454, 35.9284}, {33.8938, 35.5018},
            {30.0300, 31.4700}
    };

    private Cities() {
    }

    public static String nearest(double lat, double lon) {
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < NAMES.length; i++) {
            double d = distanceKm(lat, lon, COORDS[i][0], COORDS[i][1]);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return NAMES[best];
    }

    public static int indexOf(String name) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(name)) {
                return i;
            }
        }
        return 0;
    }

    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }

    /** Where the app is currently calculating for, for display. */
    public static String currentLabel(Context ctx) {
        String city = Prefs.city(ctx);
        if (city != null && city.length() > 0) {
            return city;
        }
        return nearest(Prefs.lat(ctx), Prefs.lon(ctx));
    }
}
