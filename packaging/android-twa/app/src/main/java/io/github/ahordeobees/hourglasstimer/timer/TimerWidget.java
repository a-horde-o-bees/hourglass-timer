package io.github.ahordeobees.hourglasstimer.timer;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Locale;

import io.github.ahordeobees.hourglasstimer.R;

/**
 * A countdown on the home screen. There are two widgets, GlassTimerWidget with the seconds as sand and
 * DigitsTimerWidget with the time large in the middle; they differ only in what sits inside the rings,
 * and all the work is here. Each placed widget holds one saved time (Timers). A tap starts it, pauses
 * it or carries on; the mark in the corner sends it back to the start.
 *
 * A widget is a still picture that the app sends, so a running countdown is made of parts that move by
 * themselves between sendings: the time is a Chronometer counting down, and the sand, the seconds ring
 * and the box of the minute in progress are sets of pictures the home screen steps through
 * (make-pictures.cjs). When nothing is running everything stands still.
 *
 * Keeping the moving parts in step. The home screen steps through a set of pictures by counting: one
 * more picture each second, starting from whenever it began. It does not look at the clock. So it
 * falls behind whenever it is not counting (the home screen is covered by another app, or the screen
 * is off), and its seconds begin at a moment of its own, not on the countdown's. Two things put that
 * right, both asked for by TimerReceiver:
 *   - every ten seconds, a step: the pictures are told which one the clock says they should be on;
 *   - at a start, a resume and each whole minute, the widget is sent afresh in the other of two
 *     identical layouts. A different layout makes the home screen build the widget anew, so that its
 *     counting, and the Chronometer's, begin together at that moment, which is a second's boundary.
 */
public abstract class TimerWidget extends AppWidgetProvider {
    static final int MINUTE_STEPS = 6;           // as MINUTE_STEPS in make-pictures.cjs
    private static final Class<?>[] KINDS = {GlassTimerWidget.class, DigitsTimerWidget.class};

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id, true);
        TimerReceiver.scheduleTick(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        update(context, manager, id, true);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        for (int id : ids) Timers.forget(context, Timers.key(id));
        TimerReceiver.scheduleTick(context);
    }

    /** Sends one widget afresh, after its countdown or its settings have changed. */
    static void refresh(Context context, int id) {
        update(context, AppWidgetManager.getInstance(context), id, true);
    }

    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (Class<?> kind : KINDS) for (int id : manager.getAppWidgetIds(new ComponentName(context, kind))) update(context, manager, id, true);
    }

    /** A running widget's ten-second step, or (afresh) its redraw when a minute has passed. */
    static void tick(Context context, int id, boolean afresh) {
        update(context, AppWidgetManager.getInstance(context), id, afresh);
    }

    /** A step: only which picture each moving part should be on, by the clock. */
    static RemoteViews step(Context context, boolean glass, Timers.T t, TimerRenderer.Scene sc) {
        RemoteViews step = new RemoteViews(context.getPackageName(), layoutOf(glass, t.lay));
        step.setDisplayedChild(R.id.widget_minute, Math.max(0, Math.min(MINUTE_STEPS - 1, (int) (sc.minuteGone * MINUTE_STEPS))));
        step.setDisplayedChild(glass ? R.id.widget_sand_ink : R.id.widget_secs_ink, sc.second);
        step.setDisplayedChild(glass ? R.id.widget_sand_now : R.id.widget_secs_now, sc.second);
        return step;
    }

    private static int layoutOf(boolean glass, int lay) {
        return glass ? (lay == 0 ? R.layout.widget_timer_glass : R.layout.widget_timer_glass_b) : (lay == 0 ? R.layout.widget_timer_digits : R.layout.widget_timer_digits_b);
    }

    /** Which of the two widgets a placed widget is. */
    static int faceOf(AppWidgetManager manager, int id) {
        AppWidgetProviderInfo info = manager.getAppWidgetInfo(id);
        String name = info == null || info.provider == null ? "" : info.provider.getClassName();
        return name.equals(DigitsTimerWidget.class.getName()) ? TimerRenderer.DIGITS : TimerRenderer.GLASS;
    }

    static boolean dark(Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    /** A length of time as a countdown shows it: 05:00, or 1:30:20 from an hour up. */
    static String format(long ms) {
        long s = (ms + 999) / 1000;
        return s >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, s % 3600 / 60, s % 60) : String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }

    static void update(Context context, AppWidgetManager manager, int id, boolean full) {
        Timers.T t = Timers.load(context, Timers.key(id));
        int face = faceOf(manager, id);
        boolean glass = face == TimerRenderer.GLASS, running = t.state == Timers.RUNNING;
        long left = Timers.left(context, t);
        TimerRenderer.Palette p = new TimerRenderer.Palette(dark(context), t.colour);
        TimerRenderer.Scene sc = new TimerRenderer.Scene(t.total, t.total - left, t.state);
        int size = pictureSize(context, manager.getAppWidgetOptions(id));
        TimerRenderer.Sizes z = new TimerRenderer.Sizes(size, sc.hours > 0);

        if (!full) {
            manager.partiallyUpdateAppWidget(id, step(context, glass, t, sc));
            return;
        }
        // Sent afresh in the other layout, so that the home screen builds it anew and starts counting now
        t.lay ^= 1;
        Timers.sentIn(context, t.key, t.lay);
        RemoteViews views = new RemoteViews(context.getPackageName(), layoutOf(glass, t.lay));
        views.setImageViewBitmap(R.id.widget_rings, TimerRenderer.draw(size, face, p, sc));

        // The box of the minute in progress drains through six pictures, one every ten seconds. There is a
        // set of them for each place on the ring; each redraw gives the flipper the set for the box's place
        // and puts it back in step.
        int place = TimerRenderer.Scene.place(sc.minuteNow, sc.minutes);
        for (int k = 0; k < MINUTE_STEPS; k++) {
            int picture = idOf(context, "widget_minute_%02d", k);
            views.setImageViewResource(picture, context.getResources().getIdentifier(String.format(Locale.US, "tw_minute_%02d_%d", place, k), "drawable", context.getPackageName()));
            views.setInt(picture, "setColorFilter", p.now);
        }
        views.setDisplayedChild(R.id.widget_minute, Math.max(0, Math.min(MINUTE_STEPS - 1, (int) (sc.minuteGone * MINUTE_STEPS))));
        // The sand, or the seconds ring: sixty pictures that step on by themselves once a second
        views.setDisplayedChild(glass ? R.id.widget_sand_ink : R.id.widget_secs_ink, sc.second);
        views.setDisplayedChild(glass ? R.id.widget_sand_now : R.id.widget_secs_now, sc.second);
        views.setInt(R.id.widget_bg, "setColorFilter", p.bg);
        // with an hours ring, everything inside the minutes ring is shrunk to fit: padding does that
        int squeeze = Math.round(size * (1 - z.q) / 2);
        views.setViewPadding(R.id.widget_scaled, squeeze, squeeze, squeeze, squeeze);
        views.setViewVisibility(R.id.widget_minute, running ? View.VISIBLE : View.GONE);
        // the pictures are drawn in white and tinted here, so each widget has its own colours
        String moving = glass ? "sand" : "secs";
        for (int k = 0; k < 60; k++) {
            views.setInt(idOf(context, "widget_" + moving + "_ink_%02d", k), "setColorFilter", p.ink);
            views.setInt(idOf(context, "widget_" + moving + "_now_%02d", k), "setColorFilter", p.now);
        }
        views.setViewVisibility(glass ? R.id.widget_sand_ink : R.id.widget_secs_ink, running ? View.VISIBLE : View.GONE);
        views.setViewVisibility(glass ? R.id.widget_sand_now : R.id.widget_secs_now, running ? View.VISIBLE : View.GONE);
        if (glass) {
            // Standing still: the sand as it would be at that second. Paused, the square of that second
            // stays in the now colour; before a start and at the end there is none.
            boolean paused = t.state == Timers.PAUSED;
            int fallen = t.state == Timers.DONE ? 60 : sc.second;
            views.setImageViewResource(R.id.widget_still_ink, drawableOf(context, paused ? "tw_sand_ink_%02d" : "tw_sand_rest_%02d", fallen));
            views.setInt(R.id.widget_still_ink, "setColorFilter", p.ink);
            views.setViewVisibility(R.id.widget_still_ink, running ? View.GONE : View.VISIBLE);
            if (paused) views.setImageViewResource(R.id.widget_still_now, drawableOf(context, "tw_sand_now_%02d", fallen));
            views.setInt(R.id.widget_still_now, "setColorFilter", p.now);
            views.setViewVisibility(R.id.widget_still_now, paused ? View.VISIBLE : View.GONE);
        }

        // The time counts itself down while running, and otherwise stands at what is left. A second is
        // shown until it has wholly gone, as in the app, so a timer starts on its full length.
        views.setChronometerCountDown(R.id.widget_time, true);
        views.setChronometer(R.id.widget_time, SystemClock.elapsedRealtime() + left + (left > 0 ? 999 : 0), null, running);
        views.setTextColor(R.id.widget_time, t.state == Timers.DONE ? p.now : p.ink);
        placeTime(context, views, face, z, size, t.total);
        if (!glass) {
            views.setTextViewText(R.id.widget_note, t.state == Timers.IDLE ? context.getString(R.string.widget_tap_start)
                    : context.getString(R.string.widget_of, format(t.total)));
            views.setTextColor(R.id.widget_note, p.muted);
        }

        // Run out, with Blink on: for a second every ring is full of boxes in the now colour, and the sand
        // with them; for the next everything is as the countdown left it; and so on until the widget is
        // tapped or reset. The home screen does the blinking by itself, as it steps the sand.
        boolean over = t.state == Timers.DONE && t.blink;
        if (over) {
            views.setImageViewBitmap(R.id.widget_flash_on, TimerRenderer.flash(size, face, p, sc));
            views.setDisplayedChild(R.id.widget_flash, 0);
            if (glass) {
                views.setInt(R.id.widget_flash_sand_on, "setColorFilter", p.now);
                views.setDisplayedChild(R.id.widget_flash_sand, 0);
            }
        }
        views.setViewVisibility(R.id.widget_flash, over ? View.VISIBLE : View.GONE);
        if (glass) views.setViewVisibility(R.id.widget_flash_sand, over ? View.VISIBLE : View.GONE);

        views.setImageViewResource(R.id.widget_mark, running ? R.drawable.widget_pause : R.drawable.widget_play);
        views.setInt(R.id.widget_mark, "setColorFilter", p.muted);
        views.setInt(R.id.widget_reset, "setColorFilter", p.muted);
        views.setViewVisibility(R.id.widget_reset, t.state == Timers.IDLE ? View.GONE : View.VISIBLE);
        views.setOnClickPendingIntent(R.id.widget_root, Timers.intent(context, TimerReceiver.ACTION_TAP, t.key));
        views.setOnClickPendingIntent(R.id.widget_reset, Timers.intent(context, TimerReceiver.ACTION_RESET, t.key));
        manager.updateAppWidget(id, views);
    }

    private static int idOf(Context context, String pattern, int k) {
        return context.getResources().getIdentifier(String.format(Locale.US, pattern, k), "id", context.getPackageName());
    }

    static int drawableOf(Context context, String pattern, int k) {
        return context.getResources().getIdentifier(String.format(Locale.US, pattern, k), "drawable", context.getPackageName());
    }

    /**
     * The widest a time of this length can be, and the height of a digit, for a text size of 1 in the
     * widget's typeface. The width is that of the widest digit in every place, so the size chosen from
     * it never has to change as the time counts down.
     */
    static float[] timeBox(Context context, Paint paint, long total) {
        if (Build.VERSION.SDK_INT >= 26) paint.setTypeface(context.getResources().getFont(R.font.widget_digits));
        paint.setTextSize(100);
        float widest = 0;
        for (char d = '0'; d <= '9'; d++) widest = Math.max(widest, paint.measureText(String.valueOf(d)));
        Rect zero = new Rect();
        paint.getTextBounds("0", 0, 1, zero);
        int digits = total >= 36000_000 ? 6 : total >= 3600_000 ? 5 : 4, colons = total >= 3600_000 ? 2 : 1;
        return new float[]{(digits * widest + colons * paint.measureText(":")) / 100, zero.height() / 100f};
    }

    /** The size of the time's digits, in pixels, for a picture `size` across. */
    static float timeSize(int face, TimerRenderer.Sizes z, int size, float[] box) {
        if (face == TimerRenderer.GLASS) return Math.min(size * TimerRenderer.TIME_SIZE * z.q, z.inner() * 1.2f / box[0]);
        return z.free() / (float) Math.hypot(box[0] / 2, box[1] / 2);     // as large as sits inside the seconds ring
    }

    /**
     * Sizes the time and puts it in its place: beneath the glass, or in the middle of the seconds ring
     * with a note under it. The views are centred, and padding one side of a centred view by twice a
     * distance moves its text that distance the other way.
     */
    private static void placeTime(Context context, RemoteViews views, int face, TimerRenderer.Sizes z, int size, long total) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float[] box = timeBox(context, paint, total);
        float big = timeSize(face, z, size, box);
        views.setTextViewTextSize(R.id.widget_time, TypedValue.COMPLEX_UNIT_PX, big);
        // A digit sits a little off the middle of its line of text. `drop` is how far below, per unit of text size.
        Paint.FontMetrics m = paint.getFontMetrics();
        float drop = (-m.ascent - m.descent) / 2 / 100 - box[1] / 2;
        float down = face == TimerRenderer.GLASS ? z.inner() * TimerRenderer.TIME_DOWN : 0;     // from the centre to the middle of the digits
        int shift = Math.round(2 * (down - drop * big));
        views.setViewPadding(R.id.widget_time, 0, Math.max(0, shift), 0, Math.max(0, -shift));
        if (face == TimerRenderer.DIGITS) {
            float small = Math.max(7 * context.getResources().getDisplayMetrics().density, big * 0.36f);
            views.setTextViewTextSize(R.id.widget_note, TypedValue.COMPLEX_UNIT_PX, small);
            float below = box[1] * big / 2 + 0.22f * big + box[1] * small / 2;      // from the centre to the middle of the note
            views.setViewPadding(R.id.widget_note, 0, Math.max(0, Math.round(2 * (below - drop * small))), 0, 0);
        }
    }

    /** The picture is drawn at the size the widget is shown at, so nothing in it is scaled afterwards. */
    static int pictureSize(Context context, Bundle options) {
        Resources res = context.getResources();
        boolean upright = res.getConfiguration().orientation != Configuration.ORIENTATION_LANDSCAPE;
        int w = options.getInt(upright ? AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH : AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH);
        int h = options.getInt(upright ? AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT : AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        int dp = Math.min(w, h);
        if (dp <= 0) dp = 150;
        int padding = res.getDimensionPixelSize(R.dimen.widget_padding);
        return Math.max(120, Math.min(640, Math.round(dp * res.getDisplayMetrics().density) - 2 * padding));
    }
}
