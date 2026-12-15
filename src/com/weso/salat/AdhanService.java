package com.weso.salat;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

/** Plays the adhan as a foreground service so it keeps playing with the app closed. */
public class AdhanService extends Service {

    private static final String TAG = "AdhanService";
    public static final String ACTION_PLAY = "com.weso.salat.PLAY";
    public static final String ACTION_STOP = "com.weso.salat.STOP";
    public static final String EXTRA_TEST = "test";

    private static final String CHANNEL_ID = "adhan";
    private static final int NOTIF_ID = 1420;

    /** read by the UI to show the big stop button */
    public static volatile boolean playing;
    public static volatile int playingSlot = -1;

    private MediaPlayer player;
    private PowerManager.WakeLock wakeLock;
    private int savedRing = -1;
    private int savedNotif = -1;
    private int savedMode = -1;

    /** Which sound belongs to this prayer slot: Fajr has its own recording. */
    public static int resFor(Context ctx, int slot) {
        int s = slot < 0 ? 0 : slot;
        if (Prefs.adhanMode(ctx, s) == Prefs.ADHAN_TAKBIR) {
            return R.raw.adhan_takbir;
        }
        int muezzin = Prefs.muezzin(ctx, s);
        if (muezzin == 2) {
            return R.raw.adhan_egypt;
        }
        if (muezzin == 1) {
            // the Kuwaiti recording is the Fajr form, so it only plays at Fajr
            return s == 0 ? R.raw.adhan_kuwait : R.raw.adhan_makkah;
        }
        return R.raw.adhan_makkah;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        int prayer = intent != null ? intent.getIntExtra(AdhanReceiver.EXTRA_PRAYER, -1) : -1;
        boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST, false);

        createChannel(this);
        try {
            startForeground(Notif.ID, Notif.build(this, Notif.ADHAN, prayer, 0L, test));
        } catch (Throwable t) {
            Log.w(TAG, "startForeground failed", t);
        }

        if (player != null) {
            release();
        }
        if (!play(this, prayer)) {
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private boolean play(Context ctx, int prayer) {
        int res = resFor(ctx, prayer);
        try {
            AssetFileDescriptor afd = ctx.getResources().openRawResourceFd(res);
            if (afd == null) {
                Log.w(TAG, "no audio resource");
                return false;
            }
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            afd.close();
            player.setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK);
            player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer mp) {
                    stopSelf();
                }
            });
            player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer mp, int what, int extra) {
                    Log.w(TAG, "player error " + what + "/" + extra);
                    stopSelf();
                    return true;
                }
            });
            player.prepare();
            muteWhileAdhan(ctx);
            player.start();
            playing = true;
            playingSlot = prayer;
            acquireWakeLock(ctx);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "playback failed", t);
            release();
            return false;
        }
    }

    private void acquireWakeLock(Context ctx) {
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "salat:adhan");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire(10 * 60 * 1000L);
            }
        } catch (Throwable ignored) {
        }
    }

    private void muteWhileAdhan(Context ctx) {
        if (!Prefs.silentDuringAdhan(ctx)) {
            return;
        }
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) {
                return;
            }
            savedMode = am.getRingerMode();
            savedRing = am.getStreamVolume(android.media.AudioManager.STREAM_RING);
            savedNotif = am.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION);
            am.setStreamVolume(android.media.AudioManager.STREAM_RING, 0, 0);
            am.setStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION, 0, 0);
        } catch (Throwable ignored) {
        }
    }

    private void restoreAfterAdhan(Context ctx) {
        if (savedRing < 0 && savedNotif < 0) {
            return;
        }
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                if (savedRing >= 0) {
                    am.setStreamVolume(android.media.AudioManager.STREAM_RING, savedRing, 0);
                }
                if (savedNotif >= 0) {
                    am.setStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION, savedNotif, 0);
                }
                if (savedMode >= 0) {
                    am.setRingerMode(savedMode);
                }
            }
        } catch (Throwable ignored) {
        }
        savedRing = -1;
        savedNotif = -1;
        savedMode = -1;
    }

    private void release() {
        playing = false;
        playingSlot = -1;
        restoreAfterAdhan(this);
        if (player != null) {
            try {
                player.stop();
            } catch (Throwable ignored) {
            }
            try {
                player.release();
            } catch (Throwable ignored) {
            }
            player = null;
        }
        if (wakeLock != null) {
            try {
                if (wakeLock.isHeld()) {
                    wakeLock.release();
                }
            } catch (Throwable ignored) {
            }
            wakeLock = null;
        }
    }

    @Override
    public void onDestroy() {
        release();
        // the same card goes back to counting down the next prayer
        try {
            Notifier.updateLock(this);
        } catch (Throwable ignored) {
        }
        try {
            stopForeground(true);
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    static void createChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID,
                ctx.getString(R.string.channel_adhan), NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setShowBadge(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    static Notification buildNotification(Context ctx, int prayer, boolean test) {
        String name = prayer >= 0 && prayer < 5
                ? ctx.getString(NextPrayer.SLOT_LABEL[prayer]) : "";
        String title = test ? ctx.getString(R.string.test_adhan)
                : ctx.getString(R.string.adhan_now, name);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(ctx, 5, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent stop = new Intent(ctx, AdhanService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(ctx, 6, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(ctx, CHANNEL_ID);
        } else {
            b = new Notification.Builder(ctx);
            b.setPriority(Notification.PRIORITY_HIGH);
        }
        String sunnah = prayer >= 0 && prayer < 5 ? Sunan.line(ctx, prayer) : "";
        String playing = ctx.getString(R.string.adhan_playing);
        b.setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle(title)
                .setContentText(sunnah.length() > 0 ? sunnah : playing)
                .setStyle(new Notification.BigTextStyle().bigText(sunnah.length() > 0
                        ? title + "\n" + playing + "\n" + sunnah : title + "\n" + playing))
                .setContentIntent(openPi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(ctx, R.drawable.ic_stat_adhan),
                        ctx.getString(R.string.stop_adhan), stopPi).build());
        return b.build();
    }
}
