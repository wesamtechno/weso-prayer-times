package com.weso.salat;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Stored settings, the last known location, and the daily adhkar ticks. */
public final class Prefs {

    public static final int ADHAN_FULL = 0;
    public static final int ADHAN_TAKBIR = 1;
    public static final int ADHAN_OFF = 2;

    public static final double DEFAULT_LAT = 30.0444;
    public static final double DEFAULT_LON = 31.2357;

    private static final String FILE = "salat_prefs";

    private Prefs() {
    }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------- times

    public static Method method(Context c) {
        return Method.fromKey(sp(c).getString("method", Method.EGYPT.name()));
    }

    public static void setMethod(Context c, Method m) {
        sp(c).edit().putString("method", m.name()).apply();
    }

    // ------------------------------------------------------------ adhan type

    /** prayer slot: 0 Fajr, 1 Dhuhr, 2 Asr, 3 Maghrib, 4 Isha */
    public static int adhanMode(Context c, int prayer) {
        SharedPreferences p = sp(c);
        String key = "adhan_" + prayer;
        if (p.contains(key)) {
            return p.getInt(key, ADHAN_FULL);
        }
        return p.getInt("adhan_mode", ADHAN_FULL);
    }

    public static void setAdhanMode(Context c, int prayer, int mode) {
        sp(c).edit().putInt("adhan_" + prayer, mode).apply();
    }

    public static boolean anyAdhan(Context c) {
        for (int i = 0; i < 5; i++) {
            if (adhanMode(c, i) != ADHAN_OFF) {
                return true;
            }
        }
        return false;
    }

    /** 0 = Masjid al-Haram, 1 = the Prophet's Mosque, 2 = Al-Aqsa */
    public static int muezzin(Context c, int prayer) {
        // Fajr opens on the Kuwaiti recording, the only one that carries
        // «الصلاة خير من النوم». Everything else opens on the Makkah one.
        int fallback = prayer == 0 ? 1 : 0;
        int id = sp(c).getInt("muezzin_" + prayer, fallback);
        // the Kuwaiti file is a Fajr adhan, so it never answers for another prayer
        if (prayer != 0 && id == 1) {
            return 0;
        }
        return id;
    }

    public static void setMuezzin(Context c, int prayer, int id) {
        sp(c).edit().putInt("muezzin_" + prayer, id).apply();
    }

    /** Which Flow artwork the shared cards are drawn on: 1, 2 or 3. */
    public static int cardStyle(Context c) {
        int v = sp(c).getInt("card_style", 1);
        return v < 1 || v > 3 ? 1 : v;
    }

    public static void setCardStyle(Context c, int style) {
        sp(c).edit().putInt("card_style", style).apply();
    }

    public static boolean silentDuringAdhan(Context c) {
        return sp(c).getBoolean("silent_adhan", false);
    }

    public static void setSilentDuringAdhan(Context c, boolean on) {
        sp(c).edit().putBoolean("silent_adhan", on).apply();
    }

    // ------------------------------------------------------------- pre-alert

    public static boolean preAlert(Context c) {
        return sp(c).getBoolean("pre_alert", true);
    }

    public static int preAlertMinutes(Context c) {
        return sp(c).getInt("pre_alert_min", 15);
    }

    public static void setPreAlert(Context c, boolean on, int minutes) {
        sp(c).edit().putBoolean("pre_alert", on).putInt("pre_alert_min", minutes).apply();
    }

    // --------------------------------------------------------------- adhkar

    public static boolean adhkarReminder(Context c, boolean morning) {
        return sp(c).getBoolean(morning ? "adhkar_m_on" : "adhkar_e_on", true);
    }

    public static int adhkarMinutes(Context c, boolean morning) {
        return sp(c).getInt(morning ? "adhkar_m_time" : "adhkar_e_time", morning ? 390 : 1110);
    }

    public static void setAdhkarReminder(Context c, boolean morning, boolean on, int minutes) {
        sp(c).edit()
                .putBoolean(morning ? "adhkar_m_on" : "adhkar_e_on", on)
                .putInt(morning ? "adhkar_m_time" : "adhkar_e_time", minutes)
                .apply();
    }

    /** The adhkar said right after each of the five prayers. */
    public static boolean afterAdhkar(Context c) {
        return sp(c).getBoolean("after_adhkar_on", true);
    }

    public static int afterAdhkarMinutes(Context c) {
        return sp(c).getInt("after_adhkar_min", 10);
    }

    public static void setAfterAdhkar(Context c, boolean on, int minutes) {
        sp(c).edit().putBoolean("after_adhkar_on", on).putInt("after_adhkar_min", minutes).apply();
    }

    // ------------------------------------------------------------ last adhan

    /** What the app was told to fire, so it can be compared with what really happened. */
    public static void setAdhanScheduled(Context c, int slot, long at) {
        sp(c).edit().putInt("last_slot", slot).putLong("last_sched", at).apply();
    }

    public static void setAdhanFired(Context c, long at) {
        sp(c).edit().putLong("last_fire", at).apply();
    }

    public static int lastAdhanSlot(Context c) {
        return sp(c).getInt("last_slot", -1);
    }

    public static long lastAdhanScheduled(Context c) {
        return sp(c).getLong("last_sched", 0L);
    }

    public static long lastAdhanFired(Context c) {
        return sp(c).getLong("last_fire", 0L);
    }

    // ---------------------------------------------------- sleep and wake adhkar

    public static boolean sleepReminder(Context c) {
        return sp(c).getBoolean("sleep_on", false);
    }

    public static int sleepMinutes(Context c) {
        return sp(c).getInt("sleep_time", 1350);
    }

    public static void setSleepReminder(Context c, boolean on, int minutes) {
        sp(c).edit().putBoolean("sleep_on", on).putInt("sleep_time", minutes).apply();
    }

    public static boolean wakeReminder(Context c) {
        return sp(c).getBoolean("wake_on", false);
    }

    public static void setWakeReminder(Context c, boolean on) {
        sp(c).edit().putBoolean("wake_on", on).apply();
    }

    private static String doneKey(boolean morning) {
        SimpleDateFormat f = new SimpleDateFormat("yyyyMMdd", Locale.US);
        return "done_" + (morning ? "m_" : "e_") + f.format(new Date());
    }

    public static Set<String> adhkarDone(Context c, boolean morning) {
        String raw = sp(c).getString(doneKey(morning), "");
        Set<String> out = new HashSet<String>();
        if (raw != null && raw.length() > 0) {
            for (String s : raw.split(",")) {
                if (s.trim().length() > 0) {
                    out.add(s.trim());
                }
            }
        }
        return out;
    }

    public static void setAdhkarDone(Context c, boolean morning, Set<String> done) {
        StringBuilder sb = new StringBuilder();
        for (String s : done) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(s);
        }
        sp(c).edit().putString(doneKey(morning), sb.toString()).apply();
    }


    public static int hijriAdjust(Context c) {
        return sp(c).getInt("hijri_adj", 0);
    }

    public static void setHijriAdjust(Context c, int days) {
        if (days < -2) {
            days = -2;
        }
        if (days > 2) {
            days = 2;
        }
        sp(c).edit().putInt("hijri_adj", days).apply();
    }

    public static Set<Integer> khatmaDone(Context c) {
        String raw = sp(c).getString("khatma", "");
        Set<Integer> out = new HashSet<Integer>();
        if (raw != null && raw.length() > 0) {
            for (String s : raw.split(",")) {
                try {
                    out.add(Integer.parseInt(s.trim()));
                } catch (Throwable ignored) {
                }
            }
        }
        return out;
    }

    public static void setKhatmaDone(Context c, Set<Integer> done) {
        StringBuilder sb = new StringBuilder();
        for (Integer i : done) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(i);
        }
        sp(c).edit().putString("khatma", sb.toString()).apply();
    }


    // ------------------------------------------------------- travel / city

    public static String city(Context c) {
        return sp(c).getString("city", "");
    }

    public static boolean cityMode(Context c) {
        return sp(c).getBoolean("city_mode", false);
    }

    public static void setCity(Context c, String name, double lat, double lon) {
        sp(c).edit().putString("city", name).putBoolean("city_mode", true)
                .putFloat("lat", (float) lat).putFloat("lon", (float) lon).apply();
    }

    public static void clearCity(Context c) {
        sp(c).edit().remove("city").putBoolean("city_mode", false).apply();
    }

    public static boolean hasHome(Context c) {
        return sp(c).getBoolean("has_home", false);
    }

    public static double homeLat(Context c) {
        return sp(c).getFloat("home_lat", (float) DEFAULT_LAT);
    }

    public static double homeLon(Context c) {
        return sp(c).getFloat("home_lon", (float) DEFAULT_LON);
    }

    public static void setHome(Context c, double lat, double lon) {
        sp(c).edit().putFloat("home_lat", (float) lat).putFloat("home_lon", (float) lon)
                .putBoolean("has_home", true).apply();
    }

    // -------------------------------------------------------------- reminders

    public static boolean kahfReminder(Context c) {
        return sp(c).getBoolean("kahf_on", true);
    }

    public static void setKahfReminder(Context c, boolean on) {
        sp(c).edit().putBoolean("kahf_on", on).apply();
    }

    public static int adhkarWidgetIndex(Context c) {
        return sp(c).getInt("adhkar_widget_i", 0);
    }

    public static void setAdhkarWidgetIndex(Context c, int i) {
        sp(c).edit().putInt("adhkar_widget_i", i).apply();
    }

    public static boolean adhkarNudge(Context c) {
        return sp(c).getBoolean("nudge_on", true);
    }

    public static void setAdhkarNudge(Context c, boolean on) {
        sp(c).edit().putBoolean("nudge_on", on).apply();
    }

    public static boolean lockNotification(Context c) {
        return sp(c).getBoolean("lock_notif", true);
    }

    public static void setLockNotification(Context c, boolean on) {
        sp(c).edit().putBoolean("lock_notif", on).apply();
    }

    // -------------------------------------------------------------- location

    public static boolean hasFix(Context c) {
        return sp(c).getBoolean("has_fix", false);
    }

    public static double lat(Context c) {
        return sp(c).getFloat("lat", (float) DEFAULT_LAT);
    }

    public static double lon(Context c) {
        return sp(c).getFloat("lon", (float) DEFAULT_LON);
    }

    public static void setLocation(Context c, double lat, double lon) {
        sp(c).edit()
                .putFloat("lat", (float) lat)
                .putFloat("lon", (float) lon)
                .putBoolean("has_fix", true)
                .apply();
    }


    // ---------------------------------------------------------------- quran

    public static int quranPage(Context c) {
        return sp(c).getInt("quran_page", 1);
    }

    public static void setQuranPage(Context c, int page) {
        sp(c).edit().putInt("quran_page", page).apply();
    }

    public static boolean quranNight(Context c) {
        return sp(c).getBoolean("quran_night", false);
    }

    public static void setQuranNight(Context c, boolean on) {
        sp(c).edit().putBoolean("quran_night", on).apply();
    }

    public static Set<String> quranMarks(Context c) {
        Set<String> out = new HashSet<String>();
        String raw = sp(c).getString("quran_marks", "");
        if (raw != null && raw.length() > 0) {
            for (String s : raw.split(",")) {
                if (s.trim().length() > 0) {
                    out.add(s.trim());
                }
            }
        }
        return out;
    }

    public static void setQuranMarks(Context c, Set<String> marks) {
        StringBuilder sb = new StringBuilder();
        for (String m : marks) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(m);
        }
        sp(c).edit().putString("quran_marks", sb.toString()).apply();
    }

    // ------------------------------------------------------------- reminders

    public static boolean fastReminder(Context c) {
        return sp(c).getBoolean("fast_reminder", true);
    }

    public static void setFastReminder(Context c, boolean on) {
        sp(c).edit().putBoolean("fast_reminder", on).apply();
    }

    public static int ramadanShift(Context c) {
        return sp(c).getInt("ramadan_shift", 0);
    }

    public static void setRamadanShift(Context c, int n) {
        sp(c).edit().putInt("ramadan_shift", n).apply();
    }

    // ---------------------------------------------------------------- alarms

    public static boolean exactDenied(Context c) {
        return sp(c).getBoolean("exact_denied", false);
    }

    public static void setExactDenied(Context c, boolean denied) {
        sp(c).edit().putBoolean("exact_denied", denied).apply();
    }

    public static String formatMinutes(int minutes) {
        int h = (minutes / 60) % 24;
        int m = minutes % 60;
        int h12 = h % 12;
        if (h12 == 0) {
            h12 = 12;
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, h < 12 ? "ص" : "م");
    }

    public static java.util.Calendar atMinutesToday(int minutes) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(java.util.Calendar.HOUR_OF_DAY, (minutes / 60) % 24);
        c.set(java.util.Calendar.MINUTE, minutes % 60);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c;
    }
}
