package com.reciperepo.app;

import android.content.Intent;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * Receives text shared into the app from Android's share sheet (for example a recipe
 * page shared from Chrome) and hands it to the web app as {title, text}.
 *
 * A share that launched the app is kept until the page asks for it with getPending();
 * a share that arrives while the app is already open is sent as a "shared" event.
 */
@CapacitorPlugin(name = "ShareIntent")
public class ShareIntentPlugin extends Plugin {

    private JSObject pending;

    @Override
    public void load() {
        pending = read(getActivity().getIntent());
        // Don't hand the same share over again if the activity is recreated.
        if (pending != null) getActivity().setIntent(new Intent(Intent.ACTION_MAIN));
    }

    @Override
    protected void handleOnNewIntent(Intent intent) {
        super.handleOnNewIntent(intent);
        JSObject share = read(intent);
        if (share != null) notifyListeners("shared", share, true);
    }

    @PluginMethod
    public void getPending(PluginCall call) {
        JSObject result = new JSObject();
        if (pending != null) {
            result.put("share", pending);
            pending = null;
        }
        call.resolve(result);
    }

    private static JSObject read(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return null;
        // Reopened from Recents after Android closed the app: this is the old share, already handled.
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null;
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        if (text == null && subject == null) return null;
        JSObject share = new JSObject();
        share.put("title", subject == null ? "" : subject);
        share.put("text", text == null ? "" : text);
        return share;
    }
}
