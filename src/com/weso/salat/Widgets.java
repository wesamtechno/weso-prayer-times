package com.weso.salat;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

/** Shared pieces for the home screen widgets: the words, the day's times, the tap. */
public final class Widgets {

    private Widgets() {
    }

    /** The countdown in words: «باقي ٣ س و ٢٠ د», «باقي ٢٠ دقيقة», «الآن». */
    public static String countdown(Context c, long ms) {
        long m = Math.max(0L, ms) / 60000L;
        if (m <= 0L) {
            return c.getString(R.string.w_now);
        }
        long h = m / 60L;
        long mm = m % 60L;
        if (h == 0L) {
            return mm == 1L ? c.getString(R.string.w_one_min)
                    : c.getString(R.string.w_min, Arab.digits((int) mm));
        }
        if (mm == 0L) {
            return h == 1L ? c.getString(R.string.w_one_hour)
                    : c.getString(R.string.w_hours, Arab.digits((int) h));
        }
        return c.getString(R.string.w_hm, Arab.digits((int) h), Arab.digits((int) mm));
    }

    public static PendingIntent open(Context ctx, int code) {
        Intent i = new Intent(ctx, MainActivity.class);
        return PendingIntent.getActivity(ctx, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** The five prayers of today, formatted, for the row under the hero. */
    public static String[] dayTimes(Context ctx) {
        PrayerCalc.Times t = NextPrayer.timesFor(ctx, 0);
        String[] out = new String[5];
        for (int i = 0; i < 5; i++) {
            out[i] = NextPrayer.formatTime(t.millis[NextPrayer.SLOT_TO_PC[i]]);
        }
        return out;
    }
}
