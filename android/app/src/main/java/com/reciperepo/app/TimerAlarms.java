package com.reciperepo.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/**
 * Cooking-timer alarms that go off when the app is closed or the phone is locked.
 *
 * Each running timer is an AlarmManager alarm. When it fires, TimerAlarmReceiver calls ring(),
 * which starts TimerRingService (loud beeping, full alarm volume, until stopped). If Android
 * won't start the service, a repeating alarm-sound notification is posted instead.
 */
final class TimerAlarms {

    /** Silent channel for the ringing notification: TimerRingService plays the sound itself. */
    static final String CHANNEL_RINGING = "kitchen_timer_ringing";
    /**
     * Fallback channel, used when Android won't start the ringing service: with the app closed it
     * only allows that from an exact alarm, i.e. when "Alarms & reminders" is allowed. Plays the
     * same beeping (once per notification, repeating) at the phone's own alarm volume.
     */
    static final String CHANNEL_FALLBACK = "kitchen_timer_beeps";
    /** Earlier fallback channel with the phone's soft default alarm tone; removed. */
    private static final String CHANNEL_OLD = "kitchen_timer_alarm";
    static final String TAG = "timer";
    static final String ACTION_FIRE = "com.reciperepo.app.TIMER_FIRE";
    static final String ACTION_STOP = "com.reciperepo.app.TIMER_STOP";
    private static final String PREFS = "timer_alarms";

    private TimerAlarms() {}

    /** Exact alarms need "Alarms & reminders" access on Android 12+; without it the alarm may be late. */
    static boolean canExact(Context c) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return am != null && am.canScheduleExactAlarms();
    }

    static boolean notificationsEnabled(Context c) {
        return NotificationManagerCompat.from(c).areNotificationsEnabled();
    }

    /** Schedules (or moves) the alarm for timer {@code id}, and silences it if it is ringing. */
    static void schedule(Context c, int id, long at, String title, String body) {
        silence(c, id);
        setFired(c, id, false);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        PendingIntent fire = fireIntent(c, id, title, body, PendingIntent.FLAG_UPDATE_CURRENT);
        if (canExact(c)) {
            // An alarm clock is exact and is never deferred by battery saving (Doze).
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, openAppIntent(c, id)), fire);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire);
        }
    }

    /** Removes the alarm for timer {@code id} and stops it if it is ringing. */
    static void cancel(Context c, int id) {
        silence(c, id);
        setFired(c, id, false);
        cancelPending(c, id);
    }

    /**
     * Rings timer {@code id} now: from the alarm when the app is closed, or from the page when a
     * timer finishes while the app is open. Each timer rings once, so reopening the app after
     * stopping an alarm doesn't start it again.
     */
    static void ring(Context c, int id, String title, String body) {
        if (isFired(c, id)) return;
        setFired(c, id, true);
        cancelPending(c, id);
        try {
            TimerRingService.ring(c, id, title, body);
        } catch (RuntimeException e) {
            // ForegroundServiceStartNotAllowedException and similar: fall back to an alarm-sound notification.
            ringWithNotification(c, id, title, body);
        }
    }

    /** Stop button on the notification. */
    /** Silences every ringing timer: the loud ring and any backup notifications. */
    static void stopAllRinging(Context c) {
        TimerRingService.stopAll(c);
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        for (android.service.notification.StatusBarNotification sbn : nm.getActiveNotifications()) {
            if (TAG.equals(sbn.getTag())) nm.cancel(TAG, sbn.getId());
        }
    }

    static void stopFromNotification(Context c, int id) {
        TimerRingService.stopAll(c);
        NotificationManagerCompat.from(c).cancel(TAG, id);
    }

    private static void silence(Context c, int id) {
        TimerRingService.stopOne(c, id);
        NotificationManagerCompat.from(c).cancel(TAG, id);
    }

    private static void cancelPending(Context c, int id) {
        PendingIntent fire = fireIntent(c, id, null, null, PendingIntent.FLAG_NO_CREATE);
        if (fire != null) {
            AlarmManager am = c.getSystemService(AlarmManager.class);
            if (am != null) am.cancel(fire);
            fire.cancel();
        }
    }

    private static boolean isFired(Context c, int id) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("fired_" + id, false);
    }

    private static void setFired(Context c, int id, boolean fired) {
        if (fired) c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("fired_" + id, true).apply();
        else c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("fired_" + id).apply();
    }

    static Notification ringingNotification(Context c, String title, String body) {
        ensureChannels(c);
        Intent stop = new Intent(c, TimerAlarmReceiver.class).setAction(ACTION_STOP).putExtra("id", 0);
        PendingIntent stopPi = PendingIntent.getBroadcast(c, 0, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(c, CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(0xFF2F6B4F)
            .setContentTitle(title == null || title.isEmpty() ? "Timer done" : title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openAppIntent(c, 0))
            .addAction(0, "Stop", stopPi)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build();
    }

    private static void ringWithNotification(Context c, int id, String title, String body) {
        if (!notificationsEnabled(c)) return;
        ensureChannels(c);
        Intent stop = new Intent(c, TimerAlarmReceiver.class).setAction(ACTION_STOP).putExtra("id", id);
        PendingIntent stopPi = PendingIntent.getBroadcast(c, id, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new NotificationCompat.Builder(c, CHANNEL_FALLBACK)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(0xFF2F6B4F)
            .setContentTitle(title == null || title.isEmpty() ? "Timer done" : title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(c, id))
            .setAutoCancel(true)
            .addAction(0, "Stop", stopPi)
            .build();
        n.flags |= Notification.FLAG_INSISTENT; // keep sounding until the user responds
        try {
            NotificationManagerCompat.from(c).notify(TAG, id, n);
        } catch (SecurityException ignored) {
            // Notification permission was revoked after the timer started.
        }
    }

    private static void ensureChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        if (nm.getNotificationChannel(CHANNEL_OLD) != null) nm.deleteNotificationChannel(CHANNEL_OLD);
        if (nm.getNotificationChannel(CHANNEL_RINGING) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_RINGING, "Cooking timers", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Shows a finished cooking timer while it rings");
            ch.setSound(null, null);          // the ringing service plays the sound
            ch.enableVibration(false);        // ...and vibrates
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
        if (nm.getNotificationChannel(CHANNEL_FALLBACK) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_FALLBACK, "Cooking timers (backup)", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Used when the timer can't ring the usual way (Alarms & reminders not allowed)");
            Uri sound = Uri.parse("android.resource://" + c.getPackageName() + "/" + R.raw.timer_beeps);
            ch.setSound(sound, new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build());
            ch.enableVibration(true);
            ch.setVibrationPattern(new long[] { 0, 600, 300, 600, 300, 600 });
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
    }

    private static PendingIntent fireIntent(Context c, int id, String title, String body, int flags) {
        Intent i = new Intent(c, TimerAlarmReceiver.class).setAction(ACTION_FIRE).putExtra("id", id);
        if (title != null) i.putExtra("title", title);
        if (body != null) i.putExtra("body", body);
        return PendingIntent.getBroadcast(c, id, i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    private static PendingIntent openAppIntent(Context c, int id) {
        Intent open = new Intent(c, MainActivity.class)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }
}
