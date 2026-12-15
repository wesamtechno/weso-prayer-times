package com.weso.salat;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.PowerManager;
import android.util.Log;

/**
 * Last-resort playback straight from a broadcast receiver, used when the system
 * refuses to let the app start a foreground service.
 */
public final class Player {

    private static final String TAG = "Player";
    private static MediaPlayer player;
    private static PowerManager.WakeLock wakeLock;

    private Player() {
    }

    public static synchronized void playDirect(final Context ctx, int prayer) {
        release();
        int res = AdhanService.resFor(ctx, prayer);
        try {
            AssetFileDescriptor afd = ctx.getResources().openRawResourceFd(res);
            if (afd == null) {
                return;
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
                    release();
                    refresh(ctx);
                }
            });
            player.prepare();
            player.start();
            AdhanService.playing = true;
            AdhanService.playingSlot = prayer;
            refresh(ctx);
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "salat:adhan-direct");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire(10 * 60 * 1000L);
            }
        } catch (Throwable t) {
            Log.w(TAG, "direct playback failed", t);
            release();
        }
    }

    /** Keep the one notification in step with what is actually playing. */
    private static void refresh(Context ctx) {
        try {
            Notifier.updateLock(ctx);
        } catch (Throwable ignored) {
        }
    }

    public static synchronized void release() {
        AdhanService.playing = false;
        AdhanService.playingSlot = -1;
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
}
