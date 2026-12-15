package com.weso.salat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.util.Log;

/** Handles the adhan alarms, the pre-prayer alerts, the adhkar reminders and the widget tick. */
public class AdhanReceiver extends BroadcastReceiver {

    private static final String TAG = "AdhanReceiver";

    public static final String ACTION_ADHAN = "com.weso.salat.ADHAN";
    public static final String ACTION_PRE = "com.weso.salat.PRE";
    public static final String ACTION_ADHKAR_M = "com.weso.salat.ADHKAR_M";
    public static final String ACTION_ADHKAR_E = "com.weso.salat.ADHKAR_E";
    public static final String ACTION_AFTER_ADHKAR = "com.weso.salat.AFTER_ADHKAR";
    public static final String ACTION_DISMISS = "com.weso.salat.DISMISS";
    public static final String ACTION_STOP_ALL = "com.weso.salat.STOP_ALL";
    public static final String ACTION_SLEEP = "com.weso.salat.SLEEP";
    public static final String ACTION_WAKE = "com.weso.salat.WAKE";
    public static final String ACTION_KAHF = "com.weso.salat.KAHF";
    public static final String ACTION_NUDGE_M = "com.weso.salat.NUDGE_M";
    public static final String ACTION_NUDGE_E = "com.weso.salat.NUDGE_E";
    public static final String ACTION_FAST = "com.weso.salat.FAST";

    public static final String EXTRA_PRAYER = "prayer";
    public static final String EXTRA_AT = "at";
    public static final String EXTRA_NOTIF_ID = "notif_id";
    public static final String EXTRA_DAY = "day";

    private static final String CH_PRE = "prealert";
    private static final String CH_ADHKAR = "adhkar";

    @Override
    public void onReceive(Context context, Intent intent) {
        Context ctx = context.getApplicationContext();
        String action = intent != null && intent.getAction() != null ? intent.getAction() : "";

        if (ACTION_STOP_ALL.equals(action)) {
            // the adhan may be playing from the service or from the direct fallback,
            // so stopping it means stopping both
            Player.release();
            Intent svc = new Intent(ctx, AdhanService.class);
            svc.setAction(AdhanService.ACTION_STOP);
            try {
                ctx.startService(svc);
            } catch (Throwable ignored) {
            }
            AdhanService.playing = false;
            AdhanService.playingSlot = -1;
            try {
                Notifier.updateLock(ctx);
            } catch (Throwable ignored) {
            }
            return;
        }

        if (ACTION_DISMISS.equals(action)) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(intent.getIntExtra(EXTRA_NOTIF_ID, 0));
            }
            return;
        }

        if (WidgetProvider.ACTION_TICK.equals(action) || WidgetAlarms.ACTION_REFRESH.equals(action)) {
            WidgetProvider.render(ctx);
            WidgetLarge.render(ctx);
            if (WidgetAlarms.ACTION_REFRESH.equals(action)) {
                try {
                    WidgetAlarms.schedule(ctx);
                } catch (Throwable ignored) {
                }
            }
            return;
        }

        int prayer = intent != null ? intent.getIntExtra(EXTRA_PRAYER, -1) : -1;

        if (ACTION_ADHAN.equals(action)) {
            Log.i(TAG, "adhan alarm, slot=" + prayer);
            // the number he can check: when it was due and when it really arrived
            Prefs.setAdhanFired(ctx, System.currentTimeMillis());
            // sound first, housekeeping after: the reschedule below walks eight days of
            // times and redraws both widgets, and none of that should stand in front of
            // the adhan
            if (prayer >= 0 && Prefs.adhanMode(ctx, prayer) != Prefs.ADHAN_OFF) {
                Intent svc = new Intent(ctx, AdhanService.class);
                svc.setAction(AdhanService.ACTION_PLAY);
                svc.putExtra(EXTRA_PRAYER, prayer);
                try {
                    if (Build.VERSION.SDK_INT >= 26) {
                        ctx.startForegroundService(svc);
                    } else {
                        ctx.startService(svc);
                    }
                } catch (Throwable t) {
                    Log.w(TAG, "foreground start refused, playing directly", t);
                    Player.playDirect(ctx, prayer);
                }
            }
            try {
                AdhanScheduler.reschedule(ctx);
            } catch (Throwable t) {
                Log.w(TAG, "reschedule failed", t);
            }
            Notifier.updateLock(ctx);
            return;
        }

        if (ACTION_PRE.equals(action)) {
            long at = intent.getLongExtra(EXTRA_AT, 0L);
            if (at == 0L) {
                at = NextPrayer.compute(ctx).at;
            }
            // the same card changes its line instead of a second notification
            Notifier.updateLock(ctx);
            return;
        }

        if (ACTION_KAHF.equals(action)) {
            simple(ctx, 3100, ctx.getString(R.string.kahf_title), ctx.getString(R.string.kahf_body));
            try {
                AdhanScheduler.reschedule(ctx);
            } catch (Throwable ignored) {
            }
            return;
        }

        if (ACTION_NUDGE_M.equals(action) || ACTION_NUDGE_E.equals(action)) {
            boolean morning = ACTION_NUDGE_M.equals(action);
            if (Prefs.adhkarDone(ctx, morning).isEmpty()) {
                simple(ctx, morning ? 3101 : 3102,
                        ctx.getString(morning ? R.string.adhkar_morning : R.string.adhkar_evening),
                        ctx.getString(R.string.nudge_body));
            }
            try {
                AdhanScheduler.reschedule(ctx);
            } catch (Throwable ignored) {
            }
            return;
        }

        if (ACTION_SLEEP.equals(action) || ACTION_WAKE.equals(action)) {
            boolean sleep = ACTION_SLEEP.equals(action);
            showAdhkarReminderAt(ctx, sleep ? 3003 : 3004,
                    sleep ? R.string.sleep_reminder : R.string.wake_reminder,
                    sleep ? "أذكار النوم" : "أذكار الاستيقاظ");
            try {
                AdhanScheduler.reschedule(ctx);
            } catch (Throwable ignored) {
            }
            return;
        }

        if (ACTION_FAST.equals(action)) {
            showFastReminder(ctx);
            AdhanScheduler.reschedule(ctx);
            return;
        }
        if (ACTION_AFTER_ADHKAR.equals(action)) {
            Notifier.updateLock(ctx);
            try {
                AdhanScheduler.reschedule(ctx);
            } catch (Throwable ignored) {
            }
            return;
        }

        if (ACTION_ADHKAR_M.equals(action) || ACTION_ADHKAR_E.equals(action)) {
            boolean morning = ACTION_ADHKAR_M.equals(action);
            showAdhkarReminder(ctx, morning);
            try {
                AdhanScheduler.reschedule(ctx);
            } catch (Throwable ignored) {
            }
        }
    }

    // ------------------------------------------------------------ notifications

    private static void simple(Context ctx, int id, String title, String body) {
        channel(ctx, CH_PRE, ctx.getString(R.string.channel_pre), NotificationManager.IMPORTANCE_DEFAULT);
        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(ctx, 40 + id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CH_PRE) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(title + "\n" + body))
                .setContentIntent(openPi)
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(id, b.build());
        }
    }

    /**
     * The evening before a voluntary fast: Monday and Thursday, the white days,
     * Tasu'a and Ashura, the first nine of Dhul-Hijjah with Arafah called out,
     * and the six of Shawwal. All on the Hijri calendar with the same moon
     * sighting shift as Ramadan.
     */
    private static void showFastReminder(Context ctx) {
        if (!Prefs.fastReminder(ctx)) {
            return;
        }
        java.util.Calendar tm = java.util.Calendar.getInstance();
        tm.add(java.util.Calendar.DAY_OF_MONTH, 1);
        int dow = tm.get(java.util.Calendar.DAY_OF_WEEK);
        int[] h = HijriDate.ymdShifted(ctx, tm);
        int month = h[1];
        int day = h[2];

        // fasting is not allowed on the two Eids nor on the days of tashreeq
        if ((month == 10 && day == 1) || (month == 12 && day >= 10 && day <= 13)) {
            return;
        }
        java.util.List<String> reasons = new java.util.ArrayList<String>();
        if (month == 1 && day == 9) {
            reasons.add(ctx.getString(R.string.fast_tasua));
        }
        if (month == 1 && day == 10) {
            reasons.add(ctx.getString(R.string.fast_ashura));
        }
        if (month == 12 && day == 9) {
            reasons.add(ctx.getString(R.string.fast_arafah));
        } else if (month == 12 && day >= 1 && day <= 8) {
            reasons.add(ctx.getString(R.string.fast_dhulhijjah));
        }
        if (month == 10 && day >= 2 && day <= 7) {
            reasons.add(ctx.getString(R.string.fast_shawwal));
        }
        if (month != 9 && day >= 13 && day <= 15) {
            reasons.add(ctx.getString(R.string.fast_white, Arab.digits(day)));
        }
        if (dow == java.util.Calendar.MONDAY) {
            reasons.add(ctx.getString(R.string.fast_monday));
        } else if (dow == java.util.Calendar.THURSDAY) {
            reasons.add(ctx.getString(R.string.fast_thursday));
        }
        if (reasons.isEmpty()) {
            return;
        }
        StringBuilder title = new StringBuilder();
        for (int i = 0; i < reasons.size() && i < 2; i++) {
            if (i > 0) {
                title.append(" · ");
            }
            title.append(reasons.get(i));
        }
        channel(ctx, CH_PRE, ctx.getString(R.string.channel_pre),
                NotificationManager.IMPORTANCE_DEFAULT);
        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(ctx, 41, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CH_PRE) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(title.toString())
                .setContentText(ctx.getString(R.string.fast_title))
                .setStyle(new Notification.BigTextStyle().bigText(title.toString()))
                .setContentIntent(openPi)
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
        }
        try {
            NotificationManager nm = (NotificationManager)
                    ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(4200, b.build());
            }
        } catch (Throwable t) {
            CrashLog.soft(ctx, "تذكير الصيام", t);
        }
    }

    private static void channel(Context ctx, String id, CharSequence name, int importance) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(id, name, importance);
        ch.setShowBadge(true);
        nm.createNotificationChannel(ch);
    }

    private static void showPreAlert(Context ctx, int slot, long prayerAt) {
        String prayerName = slot >= 0 && slot < 5
                ? ctx.getString(NextPrayer.SLOT_LABEL[slot]) : "";
        int minutes = Prefs.preAlertMinutes(ctx);
        String time = NextPrayer.formatTime(prayerAt);
        String title = ctx.getString(R.string.pre_alert_title, prayerName, time);
        String body = ctx.getString(R.string.pre_alert_body, String.valueOf(minutes));
        String sunnah = Sunan.line(ctx, slot);
        if (sunnah.length() > 0) {
            body = body + "\n" + sunnah;
        }
        int id = 2000 + (slot < 0 ? 0 : slot);

        channel(ctx, CH_PRE, ctx.getString(R.string.channel_pre), NotificationManager.IMPORTANCE_DEFAULT);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(ctx, 7, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent dismiss = new Intent(ctx, AdhanReceiver.class);
        dismiss.setAction(ACTION_DISMISS);
        dismiss.putExtra(EXTRA_NOTIF_ID, id);
        PendingIntent dismissPi = PendingIntent.getBroadcast(ctx, 8 + id, dismiss,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CH_PRE) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(title + "\n" + body))
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(ctx, R.drawable.ic_stat_adhan),
                        ctx.getString(R.string.dismiss), dismissPi).build());
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(id, b.build());
        }
    }

    private static void showAdhkarReminder(Context ctx, boolean morning) {
        showAdhkarReminder(ctx, morning,
                morning ? R.string.adhkar_morning : R.string.adhkar_evening,
                morning ? "أذكار الصباح" : "أذكار المساء");
    }

    private static void showAdhkarReminder(Context ctx, boolean morning, int titleRes, String chapterKeyword) {
        showAdhkarReminderAt(ctx, morning ? 3001 : 3002, titleRes, chapterKeyword);
    }

    /** The same reminder on a chosen id, so sleep and wake never overwrite morning and evening. */
    private static void showAdhkarReminderAt(Context ctx, int id, int titleRes, String chapterKeyword) {
        String title = ctx.getString(titleRes);
        String body = ctx.getString(R.string.adhkar_reminder_body);
        int chapter = Adhkar.findChapter(ctx, chapterKeyword);
        showChapter(ctx, id, title, body, chapter);
    }

    /** The adhkar said right after a prayer, a few minutes after it. */
    private static void showAfterPrayerAdhkar(Context ctx, int slot) {
        String name = slot >= 0 && slot < 5 ? ctx.getString(NextPrayer.SLOT_LABEL[slot]) : "";
        showChapter(ctx, 3200 + Math.max(0, slot),
                ctx.getString(R.string.adhkar_after_now, name),
                ctx.getString(R.string.adhkar_after_body),
                Adhkar.findChapter(ctx, "بعد السلام"));
    }

    private static void showChapter(Context ctx, int id, String title, String body, int chapter) {
        channel(ctx, CH_ADHKAR, ctx.getString(R.string.channel_adhkar), NotificationManager.IMPORTANCE_DEFAULT);

        Intent open = new Intent(ctx, AdhkarActivity.class);
        if (chapter > 0) {
            open.putExtra(AdhkarActivity.EXTRA_MODE, AdhkarActivity.MODE_CHAPTER);
            open.putExtra(AdhkarActivity.EXTRA_CHAPTER, chapter);
        } else {
            open.putExtra(AdhkarActivity.EXTRA_MODE, AdhkarActivity.MODE_LIST);
        }
        PendingIntent openPi = PendingIntent.getActivity(ctx, id, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent dismiss = new Intent(ctx, AdhanReceiver.class);
        dismiss.setAction(ACTION_DISMISS);
        dismiss.putExtra(EXTRA_NOTIF_ID, id);
        PendingIntent dismissPi = PendingIntent.getBroadcast(ctx, 9 + id, dismiss,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CH_ADHKAR) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(title)
                .setContentText(body)
                .setContentIntent(openPi)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(ctx, R.drawable.ic_stat_adhan),
                        ctx.getString(R.string.dismiss), dismissPi).build());
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(id, b.build());
        }
    }
}
