package com.reciperepo.app;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

/** The web app's bridge to TimerAlarms: schedule, move and cancel cooking-timer alarms. */
@CapacitorPlugin(
    name = "TimerAlarm",
    permissions = { @Permission(alias = "notifications", strings = { Manifest.permission.POST_NOTIFICATIONS }) }
)
public class TimerAlarmPlugin extends Plugin {

    @PluginMethod
    public void schedule(PluginCall call) {
        Integer id = call.getInt("id");
        Long at = call.getLong("at");
        if (id == null || at == null) {
            call.reject("id and at are required");
            return;
        }
        TimerAlarms.schedule(getContext(), id, at, call.getString("title", "Timer done"), call.getString("body", ""));
        call.resolve(status());
    }

    /** A timer finished while the app is open: ring now (once per timer). */
    @PluginMethod
    public void ring(PluginCall call) {
        Integer id = call.getInt("id");
        if (id == null) {
            call.reject("id is required");
            return;
        }
        TimerAlarms.ring(getContext(), id, call.getString("title", "Timer done"), call.getString("body", ""));
        call.resolve();
    }

    @PluginMethod
    public void cancel(PluginCall call) {
        Integer id = call.getInt("id");
        if (id != null) TimerAlarms.cancel(getContext(), id);
        call.resolve();
    }

    /** {notifications: boolean, exact: boolean} */
    @PluginMethod
    public void status(PluginCall call) {
        call.resolve(status());
    }

    /** Asks for notification permission (Android 13+); resolves with status(). */
    @PluginMethod
    public void requestNotifications(PluginCall call) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || TimerAlarms.notificationsEnabled(getContext())) {
            call.resolve(status());
            return;
        }
        requestPermissionForAlias("notifications", call, "notificationsCallback");
    }

    @PermissionCallback
    private void notificationsCallback(PluginCall call) {
        call.resolve(status());
    }

    @PluginMethod
    public void openExactAlarmSettings(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getContext().getPackageName())));
        }
        call.resolve();
    }

    @PluginMethod
    public void openNotificationSettings(PluginCall call) {
        open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getContext().getPackageName()));
        call.resolve();
    }

    private void open(Intent intent) {
        try {
            getActivity().startActivity(intent);
        } catch (Exception e) {
            getActivity().startActivity(
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getContext().getPackageName()))
            );
        }
    }

    private JSObject status() {
        JSObject s = new JSObject();
        s.put("notifications", TimerAlarms.notificationsEnabled(getContext()));
        s.put("exact", TimerAlarms.canExact(getContext()));
        return s;
    }
}
