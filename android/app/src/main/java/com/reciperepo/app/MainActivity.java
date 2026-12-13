package com.reciperepo.app;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Plugins that live in this app (not in npm packages) are registered before the bridge starts.
        registerPlugin(ShareIntentPlugin.class);
        registerPlugin(TimerAlarmPlugin.class);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        TimerRingService.restoreVolume(this); // in case a ringing timer was killed before it could
    }

    @Override
    public void onResume() {
        super.onResume();
        // Opening the app answers a ringing timer; the page still shows it as done.
        TimerAlarms.stopAllRinging(this);
    }
}
