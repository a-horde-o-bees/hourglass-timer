package io.github.ahordeobees.hourglasstimer.timer;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

/**
 * How the app's own timer gets a real alarm. The app is a web page shown by this package, and a web
 * page cannot ring once the phone is locked or the app closed. So when a countdown is started, paused
 * or reset there, the page opens a link of the form hourglasstimer://timer/..., which Android brings
 * here. This screen shows nothing: it sets or clears the alarm (Timers.setApp) and closes at once,
 * leaving the app where it was.
 *
 *   hourglasstimer://timer/set?end=<when it ends, in milliseconds by the clock>&total=<its length in seconds>&alert=<silent, vibrate or sound>
 *   (and sound=<1 or 0>, which is all a page from before the three-way choice sends: 0 meant a buzz without the sound)
 *   hourglasstimer://timer/clear
 *
 * Anything on the phone can open such a link, so nothing is trusted beyond what is checked here, and
 * the worst a stray one can do is set or clear this one alarm.
 */
public class HandoffActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean ask = false;
        try {
            Uri link = getIntent() == null ? null : getIntent().getData();
            if (link != null && "hourglasstimer".equals(link.getScheme()) && "timer".equals(link.getHost())) {
                if ("/set".equals(link.getPath())) {
                    long end = Long.parseLong(link.getQueryParameter("end")), total = Long.parseLong(link.getQueryParameter("total"));
                    if (total > 0 && total <= Timers.MAX / 1000) {
                        String how = link.getQueryParameter("alert");
                        int alert = "silent".equals(how) ? Timers.SILENT : "vibrate".equals(how) ? Timers.VIBRATE : "sound".equals(how) ? Timers.SOUND
                                : "0".equals(link.getQueryParameter("sound")) ? Timers.VIBRATE : Timers.SOUND;
                        Timers.setApp(this, end, total * 1000, alert);
                        // The sound at the end is a notification's, and from Android 13 the app has to ask to show them
                        ask = Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                && !getPreferences(MODE_PRIVATE).getBoolean("asked", false);
                    }
                } else if ("/clear".equals(link.getPath())) {
                    Timers.reset(this, Timers.APP);
                }
            }
        } catch (RuntimeException e) {
            // a link that makes no sense is ignored
        }
        if (ask) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("asked", true).apply();     // asked once; after that it is in the phone's settings
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        } else close();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        close();
    }

    private void close() {
        finish();
        overridePendingTransition(0, 0);
    }
}
