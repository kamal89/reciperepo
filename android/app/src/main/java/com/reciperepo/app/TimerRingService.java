package com.reciperepo.app;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import androidx.core.app.ServiceCompat;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Rings finished cooking timers: the app's own loud beeping on the alarm channel, at full
 * alarm volume, with vibration, until stopped (or for at most 10 minutes). The phone's previous
 * alarm volume is put back when it stops. Runs as a foreground service so Android doesn't
 * silence it while the app is in the background or the phone is locked.
 */
public class TimerRingService extends Service {

    static final String ACTION_RING = "com.reciperepo.app.TIMER_RING";
    static final String ACTION_STOP_ONE = "com.reciperepo.app.TIMER_STOP_ONE";
    static final int NOTIFICATION_ID = 7301;
    private static final long MAX_RING_MS = 10 * 60 * 1000;
    private static final String PREFS = "timer_ring";
    private static final String SAVED_VOLUME = "savedAlarmVolume";

    /** Timer ids currently ringing (same process as the plugin). */
    static final Set<Integer> ringing = Collections.synchronizedSet(new HashSet<>());

    private MediaPlayer player;
    private Vibrator vibrator;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::stopSelf;

    static void ring(Context c, int id, String title, String body) {
        Intent i = new Intent(c, TimerRingService.class).setAction(ACTION_RING)
            .putExtra("id", id).putExtra("title", title).putExtra("body", body);
        c.startForegroundService(i);
    }

    /** Stops timer {@code id} if it is ringing; the service ends when nothing is left ringing. */
    static void stopOne(Context c, int id) {
        if (!ringing.contains(id)) return;
        c.startService(new Intent(c, TimerRingService.class).setAction(ACTION_STOP_ONE).putExtra("id", id));
    }

    static void stopAll(Context c) {
        if (!ringing.isEmpty()) c.stopService(new Intent(c, TimerRingService.class));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP_ONE.equals(action)) {
            ringing.remove(intent.getIntExtra("id", 0));
            if (ringing.isEmpty()) stopSelf();
            return START_NOT_STICKY;
        }
        if (!ACTION_RING.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }
        int id = intent.getIntExtra("id", 0);
        Notification n = TimerAlarms.ringingNotification(this, intent.getStringExtra("title"), intent.getStringExtra("body"));
        ServiceCompat.startForeground(this, NOTIFICATION_ID, n,
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK : 0);
        ringing.add(id);
        startSound();
        handler.removeCallbacks(timeout);
        handler.postDelayed(timeout, MAX_RING_MS);
        return START_NOT_STICKY;
    }

    private void startSound() {
        if (player != null) return; // already ringing for another timer
        AudioManager am = getSystemService(AudioManager.class);
        if (am != null) {
            SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
            if (!p.contains(SAVED_VOLUME)) p.edit().putInt(SAVED_VOLUME, am.getStreamVolume(AudioManager.STREAM_ALARM)).apply();
            try {
                am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
            } catch (SecurityException ignored) {
                // Some Do Not Disturb modes don't let apps change volume; ring at the current volume.
            }
        }
        AudioAttributes alarm = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();
        try (AssetFileDescriptor afd = getResources().openRawResourceFd(R.raw.timer_beeps)) {
            player = new MediaPlayer();
            player.setAudioAttributes(alarm);
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Exception e) {
            if (player != null) player.release();
            player = null;
        }
        vibrator = getSystemService(Vibrator.class);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createWaveform(new long[] { 0, 500, 300, 500, 300, 500, 900 }, 0), alarm);
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(timeout);
        ringing.clear();
        if (player != null) {
            try {
                player.stop();
            } catch (IllegalStateException ignored) {}
            player.release();
            player = null;
        }
        if (vibrator != null) vibrator.cancel();
        restoreVolume(this);
        super.onDestroy();
    }

    /** Puts back the alarm volume the phone had before ringing (also run at startup, in case the service was killed). */
    static void restoreVolume(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!p.contains(SAVED_VOLUME) || !ringing.isEmpty()) return;
        AudioManager am = c.getSystemService(AudioManager.class);
        try {
            if (am != null) am.setStreamVolume(AudioManager.STREAM_ALARM, p.getInt(SAVED_VOLUME, 0), 0);
        } catch (SecurityException ignored) {}
        p.edit().remove(SAVED_VOLUME).apply();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
