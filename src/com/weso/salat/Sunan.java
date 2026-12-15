package com.weso.salat;

import android.content.Context;

/**
 * The sunan rawatib of each prayer, in one short line for the notification.
 *
 * The twelve rak'ah are the ones Umm Habibah reported (Sahih Muslim 728): two
 * before Fajr, four before Dhuhr and two after it, two after Maghrib, two after
 * Isha. The four before Asr are not part of that hadith and are not emphasised
 * the same way, so that line says «إن تيسر».
 */
public final class Sunan {

    private static final int[] LINE = {
            R.string.sunnah_fajr, R.string.sunnah_dhuhr, R.string.sunnah_asr,
            R.string.sunnah_maghrib, R.string.sunnah_isha
    };

    private Sunan() {
    }

    /** The sunnah line for a prayer slot, or "" if the slot is unknown. */
    public static String line(Context ctx, int slot) {
        if (slot < 0 || slot >= LINE.length) {
            return "";
        }
        return ctx.getString(LINE[slot]);
    }
}
