package com.reciperepo.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Rings a finished cooking timer, or stops one from the notification's Stop button. */
public class TimerAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int id = intent.getIntExtra("id", 0);
        if (TimerAlarms.ACTION_STOP.equals(intent.getAction())) {
            TimerAlarms.stopFromNotification(context, id);
        } else if (TimerAlarms.ACTION_FIRE.equals(intent.getAction())) {
            TimerAlarms.ring(context, id, intent.getStringExtra("title"), intent.getStringExtra("body"));
        }
    }
}
