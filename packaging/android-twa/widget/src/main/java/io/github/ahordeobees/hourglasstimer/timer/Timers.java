package io.github.ahordeobees.hourglasstimer.timer;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

/**
 * The countdowns themselves: one for each placed widget, and one for the timer in the app. Each is a
 * few saved numbers, so nothing has to stay running: a countdown is the moment it ends.
 *
 * The end is given to Android as an alarm clock (AlarmManager.setAlarmClock), the call made for alarms
 * and timers. Android wakes the app then, even from deep sleep, and TimerReceiver rings. That is what
 * the USE_EXACT_ALARM permission is for; a timer is one of the uses Google Play allows it.
 *
 * The end is kept two ways. The time on the clock is what the alarm is set by and what survives a
 * restart of the phone. The time since the phone started does not jump when the clock is changed, so it
 * is what the countdown is measured by until the phone is next restarted.
 */
final class Timers {
    static final int IDLE = 0, RUNNING = 1, PAUSED = 2, DONE = 3;
    static final String APP = "app";                    // the timer in the app itself, handed over by HandoffActivity
    static final long MAX = (24 * 3600 - 1) * 1000L;    // the longest a countdown can be, as in the app
    private static final String PREFS = "timers";

    static final class T {
        String key;
        long total = 300_000, endWall, endElapsed, left;   // milliseconds
        int state = IDLE, boot, colour = TimerRenderer.Palette.DEFAULT;
        boolean blink = true, vibrate = true, sound = true; // what the end does besides its notification; each can be switched off by itself
    }

    private Timers() {}

    static String key(int widgetId) { return "w" + widgetId; }

    /** The widget a key belongs to, or -1 for the app's own timer. */
    static int widgetOf(String key) {
        try { return key != null && key.startsWith("w") ? Integer.parseInt(key.substring(1)) : -1; } catch (NumberFormatException e) { return -1; }
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    static T load(Context c, String key) {
        SharedPreferences s = prefs(c);
        T t = new T();
        t.key = key;
        t.total = Math.max(0, Math.min(MAX, s.getLong(key + ".total", t.total)));
        t.state = s.getInt(key + ".state", IDLE);
        t.endWall = s.getLong(key + ".endWall", 0);
        t.endElapsed = s.getLong(key + ".endElapsed", 0);
        t.left = s.getLong(key + ".left", 0);
        t.boot = s.getInt(key + ".boot", 0);
        t.colour = s.getInt(key + ".colour", t.colour);
        // (a widget saved when there was only a Sound switch has no word on the other two, and keeps them on: it buzzed then too)
        t.blink = s.getBoolean(key + ".blink", true);
        t.vibrate = s.getBoolean(key + ".vibrate", true);
        t.sound = s.getBoolean(key + ".sound", true);
        return t;
    }

    static void save(Context c, T t) {
        prefs(c).edit().putLong(t.key + ".total", t.total).putInt(t.key + ".state", t.state).putLong(t.key + ".endWall", t.endWall)
                .putLong(t.key + ".endElapsed", t.endElapsed).putLong(t.key + ".left", t.left).putInt(t.key + ".boot", t.boot)
                .putInt(t.key + ".colour", t.colour).putBoolean(t.key + ".blink", t.blink).putBoolean(t.key + ".vibrate", t.vibrate).putBoolean(t.key + ".sound", t.sound).apply();
    }

    static boolean exists(Context c, String key) { return prefs(c).contains(key + ".total"); }

    /** A widget has been taken off the home screen: its countdown goes with it. */
    static void forget(Context c, String key) {
        cancelAlarm(c, key);
        TimerReceiver.silence(c, key);
        SharedPreferences.Editor e = prefs(c).edit();
        for (String f : new String[]{"total", "state", "endWall", "endElapsed", "left", "boot", "colour", "lay", "blink", "vibrate", "sound"}) e.remove(key + "." + f);
        e.apply();
    }

    /** Every countdown there is a record of. */
    static List<String> keys(Context c) {
        List<String> out = new ArrayList<>();
        for (String k : prefs(c).getAll().keySet()) if (k.endsWith(".total")) out.add(k.substring(0, k.length() - 6));
        return out;
    }

    /** How many times the phone has been started; the time since it started only means anything within one. */
    private static int boot(Context c) {
        try { return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0); } catch (RuntimeException e) { return 0; }
    }

    /** Milliseconds still to run: all of it before a start, none of it at the end. */
    static long left(Context c, T t) {
        if (t.state == IDLE) return t.total;
        if (t.state == PAUSED) return Math.max(0, Math.min(t.total, t.left));
        if (t.state == DONE) return 0;
        long ms = t.boot == boot(c) ? t.endElapsed - SystemClock.elapsedRealtime() : t.endWall - System.currentTimeMillis();
        return Math.max(0, Math.min(t.total, ms));
    }

    /* ---------- what can be done to a countdown ---------- */

    /** A tap on a widget: start it, pause it, carry on, or once it has finished start it again. */
    static void tap(Context c, String key) {
        T t = load(c, key);
        if (t.state == RUNNING) pause(c, key);
        else if (t.state == PAUSED) run(c, t, left(c, t));
        else start(c, key);
    }

    static void start(Context c, String key) {
        T t = load(c, key);
        if (t.total > 0) run(c, t, t.total);
    }

    private static void run(Context c, T t, long ms) {
        t.state = RUNNING;
        t.endElapsed = SystemClock.elapsedRealtime() + ms;
        t.endWall = System.currentTimeMillis() + ms;
        t.boot = boot(c);
        save(c, t);
        TimerReceiver.silence(c, t.key);
        setAlarm(c, t);
        changed(c, t.key);
    }

    static void pause(Context c, String key) {
        T t = load(c, key);
        if (t.state != RUNNING) return;
        t.left = left(c, t);
        t.state = PAUSED;
        save(c, t);
        cancelAlarm(c, key);
        changed(c, key);
    }

    static void reset(Context c, String key) {
        T t = load(c, key);
        t.state = IDLE;
        save(c, t);
        cancelAlarm(c, key);
        TimerReceiver.silence(c, key);
        changed(c, key);
    }

    /** The countdown has reached its end. quiet: nobody was waiting on it (it ended while the phone was off). */
    static void finish(Context c, String key, boolean quiet) {
        T t = load(c, key);
        t.state = DONE;
        save(c, t);
        cancelAlarm(c, key);
        if (!quiet) TimerReceiver.ring(c, t);
        changed(c, key);
    }

    /** The app's own countdown, as the app describes it: when it ends by the clock, how long it is, and whether the end should sound and buzz. */
    static void setApp(Context c, long endWall, long total, boolean sound, boolean vibrate) {
        long ms = endWall - System.currentTimeMillis();
        if (total <= 0 || total > MAX || ms <= 0 || ms > MAX) { reset(c, APP); return; }
        T t = load(c, APP);
        t.total = total;
        t.sound = sound;
        t.vibrate = vibrate;
        save(c, t);
        run(c, t, ms);
    }

    private static void changed(Context c, String key) {
        int id = widgetOf(key);
        if (id >= 0) TimerWidget.refresh(c, id);
        TimerReceiver.scheduleTick(c);
    }

    /**
     * After the phone has been restarted, the clock changed, or the app updated: work out afresh when
     * each running countdown ends and set its alarm again. One that ran out while the phone was off is
     * marked finished without a sound.
     */
    static void reconcile(Context c) {
        // A record whose widget is no longer on a home screen is dropped, alarm and all. A widget taken off
        // by hand is forgotten as it goes (TimerWidget.onDeleted); this is for one that went without a word,
        // as the Hourglass timer widgets did when version 1.0.5 took that widget out.
        java.util.Set<Integer> placed = new java.util.HashSet<>();
        for (int id : TimerWidget.placed(c)) placed.add(id);
        for (String key : keys(c)) { int id = widgetOf(key); if (id >= 0 && !placed.contains(id)) forget(c, key); }
        int boot = boot(c);
        long wall = System.currentTimeMillis(), elapsed = SystemClock.elapsedRealtime();
        for (String key : keys(c)) {
            T t = load(c, key);
            if (t.state != RUNNING) continue;
            if (t.boot == boot) t.endWall = wall + (t.endElapsed - elapsed);       // the clock moved; the countdown did not
            else { t.endElapsed = elapsed + (t.endWall - wall); t.boot = boot; }   // a new start of the phone
            save(c, t);
            if (t.endWall <= wall) finish(c, key, true); else setAlarm(c, t);
        }
        TimerWidget.refreshAll(c);
        TimerReceiver.scheduleTick(c);
    }

    /* ---------- the alarm ---------- */

    static PendingIntent intent(Context c, String action, String key) {
        Intent i = new Intent(c, TimerReceiver.class).setAction(action).setData(Uri.parse("timer:" + key));
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void setAlarm(Context c, T t) {
        AlarmManager alarms = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (alarms == null) return;
        PendingIntent fire = intent(c, TimerReceiver.ACTION_DONE, t.key);
        if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            // Tapping the alarm where Android lists it opens the app
            Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            PendingIntent show = open == null ? null : PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            alarms.setAlarmClock(new AlarmManager.AlarmClockInfo(t.endWall, show), fire);
        } else {
            // Exact alarms have been refused. This is the nearest thing allowed; it can be some minutes late.
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.endWall, fire);
        }
    }

    private static void cancelAlarm(Context c, String key) {
        AlarmManager alarms = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (alarms != null) alarms.cancel(intent(c, TimerReceiver.ACTION_DONE, key));
    }
}
