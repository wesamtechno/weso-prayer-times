package com.weso.salat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;

/**
 * One notification for the whole app. Every state re-posts the same id on the same
 * channel, so the system replaces the card instead of stacking another one on top:
 * the next prayer counting down, the same card fifteen minutes before it, the same
 * card with the adhan stop button while it plays, and the same card with the
 * after-prayer adhkar right after it.
 */
public final class Notif {

    public static final String CHANNEL = "salat_live";
    public static final int ID = 4100;

    public static final int REST = 0;
    public static final int BEFORE = 1;
    public static final int ADHAN = 2;
    public static final int AFTER = 3;

    private Notif() {
    }

    static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL,
                ctx.getString(R.string.channel_live), NotificationManager.IMPORTANCE_DEFAULT);
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setShowBadge(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    /** Post the single card in the given state. Slot and at describe the next prayer, or the one playing. */
    public static void post(Context ctx, int state, int slot, long at) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        if (state != ADHAN && !Prefs.lockNotification(ctx)) {
            nm.cancel(ID);
            return;
        }
        ensureChannel(ctx);
        try {
            nm.notify(ID, build(ctx, state, slot, at, false));
        } catch (Throwable t) {
            CrashLog.soft(ctx, "الإشعار", t);
        }
    }

    public static Notification build(Context ctx, int state, int slot, long at, boolean test) {
        ensureChannel(ctx);
        String name = slot >= 0 && slot < 5 ? ctx.getString(NextPrayer.SLOT_LABEL[slot]) : "";
        String time = at > 0L ? NextPrayer.formatTime(at) : "";
        String sunnah = slot >= 0 && slot < 5 ? Sunan.line(ctx, slot) : "";

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(ctx, 30, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, CHANNEL) : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentIntent(openPi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setShowWhen(false);

        if (state == ADHAN) {
            Intent stop = new Intent(ctx, AdhanReceiver.class);
            stop.setAction(AdhanReceiver.ACTION_STOP_ALL);
            PendingIntent stopPi = PendingIntent.getBroadcast(ctx, 6, stop,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            String title = ctx.getString(test ? R.string.test_adhan : R.string.adhan_now, name);
            String playing = ctx.getString(R.string.adhan_playing);
            b.setContentTitle(title)
                    .setContentText(playing)
                    .setStyle(new Notification.BigTextStyle().bigText(sunnah.length() > 0
                            ? title + "\n" + playing + "\n" + sunnah : title + "\n" + playing))
                    .setCategory(Notification.CATEGORY_ALARM)
                    .addAction(new Notification.Action.Builder(
                            Icon.createWithResource(ctx, R.drawable.ic_stat_adhan),
                            ctx.getString(R.string.stop_adhan), stopPi).build());
            if (Build.VERSION.SDK_INT < 26) {
                b.setPriority(Notification.PRIORITY_HIGH);
            }
            return b.build();
        }

        String title = ctx.getString(R.string.lock_title, name, time);
        String body;
        if (state == BEFORE) {
            body = ctx.getString(R.string.live_before, Arab.digits(Prefs.preAlertMinutes(ctx)));
        } else if (state == AFTER) {
            body = ctx.getString(R.string.adhkar_after_body);
        } else {
            body = ctx.getString(R.string.lock_body);
        }
        String big = sunnah.length() > 0 ? title + "\n" + body + "\n" + sunnah : title + "\n" + body;
        b.setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(big));

        if (at > 0L && Build.VERSION.SDK_INT >= 24) {
            b.setUsesChronometer(true)
                    .setChronometerCountDown(true)
                    .setWhen(at)
                    .setShowWhen(true);
        }
        if (state == AFTER && Prefs.afterAdhkar(ctx)) {
            Intent adh = new Intent(ctx, AdhkarActivity.class);
            int chapter = Adhkar.findChapter(ctx, "بعد السلام");
            if (chapter > 0) {
                adh.putExtra(AdhkarActivity.EXTRA_MODE, AdhkarActivity.MODE_CHAPTER);
                adh.putExtra(AdhkarActivity.EXTRA_CHAPTER, chapter);
            } else {
                adh.putExtra(AdhkarActivity.EXTRA_MODE, AdhkarActivity.MODE_LIST);
            }
            PendingIntent adhPi = PendingIntent.getActivity(ctx, 31, adh,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(
                    Icon.createWithResource(ctx, R.drawable.ic_stat_adhan),
                    ctx.getString(R.string.adhkar_after_action), adhPi).build());
        }
        if (Build.VERSION.SDK_INT < 26) {
            b.setPriority(Notification.PRIORITY_DEFAULT);
        }
        return b.build();
    }
}
