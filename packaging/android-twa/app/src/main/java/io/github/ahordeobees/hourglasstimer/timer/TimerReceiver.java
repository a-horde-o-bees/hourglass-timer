package io.github.ahordeobees.hourglasstimer.timer;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;

import io.github.ahordeobees.hourglasstimer.R;

/**
 * Everything that reaches the timers from outside: a tap on a widget, the alarm at the end of a
 * countdown, the redraw once a minute, the buttons on the "time's up" notification, and the phone
 * being restarted or its clock changed.
 *
 * When a countdown ends it rings by posting a notification. The notification is marked as an alarm
 * and its channel plays the phone's alarm sound as alarm audio, so it follows the alarm volume and is
 * treated as an alarm by Do Not Disturb. It keeps sounding until it is dismissed, opened or five
 * minutes have passed.
 */
public class TimerReceiver extends BroadcastReceiver {
    static final String ACTION_DONE = "io.github.ahordeobees.hourglasstimer.timer.DONE";
    static final String ACTION_TICK = "io.github.ahordeobees.hourglasstimer.timer.TICK";
    static final String ACTION_TAP = "io.github.ahordeobees.hourglasstimer.timer.TAP";
    static final String ACTION_RESET = "io.github.ahordeobees.hourglasstimer.timer.RESET";
    static final String ACTION_DISMISS = "io.github.ahordeobees.hourglasstimer.timer.DISMISS";
    static final String ACTION_AGAIN = "io.github.ahordeobees.hourglasstimer.timer.AGAIN";
    // One channel for each pairing of Sound and Vibrate: Android fixes a channel's sound and buzz when it is made.
    // Both; the sound alone; the buzz alone; neither.
    static final String CHANNEL = "timer_done", CHANNEL_SOUND = "timer_done_sound", CHANNEL_QUIET = "timer_done_quiet", CHANNEL_SILENT = "timer_done_silent";
    private static final long[] BUZZ = {0, 400, 200, 400, 200, 800};
    private static final long RING_FOR = 5 * 60 * 1000L;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction(), key = intent.getData() == null ? null : intent.getData().getSchemeSpecificPart();
        if (action == null) return;
        switch (action) {
            case ACTION_DONE: {
                if (key == null) return;
                Timers.T t = Timers.load(context, key);
                if (t.state != Timers.RUNNING) return;
                // an alarm that comes early (the clock was changed under it) is set again by reconcile
                if (Timers.left(context, t) > 1500) Timers.reconcile(context); else Timers.finish(context, key, false);
                return;
            }
            case ACTION_TICK:
                tick(context);
                return;
            case ACTION_TAP:
                if (key != null) Timers.tap(context, key);
                return;
            case ACTION_RESET:
                if (key != null) Timers.reset(context, key);
                return;
            case ACTION_DISMISS:
                if (key != null) silence(context, key);
                return;
            case ACTION_AGAIN:
                if (key != null) Timers.start(context, key);
                return;
            default:
                // restarted, clock or time zone changed, or the app was updated
                Timers.reconcile(context);
        }
    }

    /* ---------- every ten seconds ---------- */

    private static final long STEP = 10_000, MINUTE = 60_000, LATE = 1500;

    /**
     * Puts the running widgets back in step, and ends any that the alarm has not ended. Most calls are
     * a step, which only says which picture each moving part should be on. When a whole minute has just
     * passed the rings have changed, so the widget is redrawn afresh; and so it is when this call comes
     * late (the phone was asleep), since everything is then out of date.
     */
    private static void tick(Context c) {
        for (String key : Timers.keys(c)) {
            Timers.T t = Timers.load(c, key);
            int id = Timers.widgetOf(key);
            if (t.state != Timers.RUNNING || id < 0) continue;
            long left = Timers.left(c, t);
            if (left <= 0) { Timers.finish(c, key, false); continue; }
            long intoMinute = (MINUTE - left % MINUTE) % MINUTE, late = (STEP - left % STEP) % STEP;
            TimerWidget.tick(c, id, intoMinute < LATE || late > LATE);
        }
        scheduleTick(c);
    }

    /**
     * Asks to be called when the next running widget next has a whole ten seconds left. Not a wake-up
     * alarm: with the screen off there is nothing to redraw, and it arrives as soon as the phone wakes.
     */
    static void scheduleTick(Context c) {
        AlarmManager alarms = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        long next = Long.MAX_VALUE;
        for (String key : Timers.keys(c)) {
            Timers.T t = Timers.load(c, key);
            if (t.state != Timers.RUNNING || Timers.widgetOf(key) < 0) continue;
            long left = Timers.left(c, t), step = left - (left - 1) / STEP * STEP;   // to the next whole ten seconds left
            if (left > STEP) next = Math.min(next, step);
        }
        PendingIntent tick = Timers.intent(c, ACTION_TICK, "all");
        if (next == Long.MAX_VALUE) { alarms.cancel(tick); return; }
        long at = SystemClock.elapsedRealtime() + next;
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExact(AlarmManager.ELAPSED_REALTIME, at, tick);
        else alarms.setWindow(AlarmManager.ELAPSED_REALTIME, at, STEP, tick);
    }

    /* ---------- the sound at the end ---------- */

    private static int noteId(String key) { return 1000 + Math.max(0, Timers.widgetOf(key) + 1); }

    /** Takes the "time's up" notification away, which stops its sound. */
    static void silence(Context c, String key) {
        NotificationManager notes = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notes != null) notes.cancel(noteId(key));
    }

    private static void channels(Context c, NotificationManager notes) {
        if (Build.VERSION.SDK_INT < 26) return;
        AudioAttributes alarm = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        NotificationChannel loud = new NotificationChannel(CHANNEL, c.getString(R.string.alarm_channel), NotificationManager.IMPORTANCE_HIGH);
        loud.setDescription(c.getString(R.string.alarm_channel_about));
        loud.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarm);
        loud.enableVibration(true);
        loud.setVibrationPattern(BUZZ);
        loud.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        NotificationChannel quiet = new NotificationChannel(CHANNEL_QUIET, c.getString(R.string.alarm_channel_quiet), NotificationManager.IMPORTANCE_HIGH);
        quiet.setDescription(c.getString(R.string.alarm_channel_quiet_about));
        quiet.setSound(null, null);
        quiet.enableVibration(true);
        quiet.setVibrationPattern(BUZZ);
        quiet.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        NotificationChannel silent = new NotificationChannel(CHANNEL_SILENT, c.getString(R.string.alarm_channel_silent), NotificationManager.IMPORTANCE_HIGH);
        silent.setDescription(c.getString(R.string.alarm_channel_silent_about));
        silent.setSound(null, null);
        silent.enableVibration(false);
        silent.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        NotificationChannel sound = new NotificationChannel(CHANNEL_SOUND, c.getString(R.string.alarm_channel_sound), NotificationManager.IMPORTANCE_HIGH);
        sound.setDescription(c.getString(R.string.alarm_channel_sound_about));
        sound.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarm);
        sound.enableVibration(false);
        sound.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        notes.createNotificationChannel(loud);
        notes.createNotificationChannel(sound);
        notes.createNotificationChannel(quiet);
        notes.createNotificationChannel(silent);
    }

    /** Time's up. */
    @SuppressWarnings("deprecation")
    static void ring(Context c, Timers.T t) {
        NotificationManager notes = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notes == null) return;
        channels(c, notes);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, t.sound ? (t.vibrate ? CHANNEL : CHANNEL_SOUND) : t.vibrate ? CHANNEL_QUIET : CHANNEL_SILENT) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.widget_notify)
                .setContentTitle(c.getString(R.string.alarm_title))
                .setContentText(c.getString(R.string.alarm_text, TimerWidget.format(t.total)))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setColor(new TimerRenderer.Palette(false, t.colour).now)
                .setWhen(System.currentTimeMillis()).setShowWhen(true)
                .setAutoCancel(true)
                .setDeleteIntent(Timers.intent(c, ACTION_DISMISS, t.key));
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (open != null) b.setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        b.addAction(new Notification.Action.Builder(null, c.getString(R.string.alarm_dismiss), Timers.intent(c, ACTION_DISMISS, t.key)).build());
        // The app's own timer is started from inside the app; a widget's can be started again from here
        if (Timers.widgetOf(t.key) >= 0) {
            b.addAction(new Notification.Action.Builder(null, c.getString(R.string.alarm_again), Timers.intent(c, ACTION_AGAIN, t.key)).build());
        }
        if (Build.VERSION.SDK_INT >= 26) b.setTimeoutAfter(RING_FOR);
        else {
            // before channels, the sound and the buzz belong to the notification itself
            b.setPriority(Notification.PRIORITY_HIGH);
            if (t.vibrate) b.setVibrate(BUZZ);
            if (t.sound) {
                Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                b.setSound(sound, new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            }
        }
        Notification note = b.build();
        if (t.sound) note.flags |= Notification.FLAG_INSISTENT;      // keeps sounding until it is dealt with
        notes.notify(noteId(t.key), note);
    }
}
