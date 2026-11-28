package io.github.ahordeobees.hourglasstimer.timer;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;

import java.util.Locale;

import io.github.ahordeobees.hourglasstimer.R;

/**
 * Shown when a timer widget is placed, and again from its edit button: the time it counts down from,
 * typed into hours, minutes and seconds; its now colour, one of the app's eight; and whether the end
 * makes a sound. A picture shows the result. Saving puts the widget back to the start.
 *
 * It is also where the app asks to be allowed to show notifications (Android 13 and later ask), since
 * the "time's up" notification is what makes the sound.
 */
public class TimerConfigActivity extends Activity {
    private static final int[] ALARMS = {R.id.config_alarm_silent, R.id.config_alarm_vibrate, R.id.config_alarm_sound};   // in the order of Timers.SILENT, VIBRATE, SOUND
    private int id = AppWidgetManager.INVALID_APPWIDGET_ID, face, colour = TimerRenderer.Palette.DEFAULT;
    private final View[] blocks = new View[TimerRenderer.Palette.COUNT];
    private EditText hours, minutes, seconds;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setResult(RESULT_CANCELED);        // backing out leaves no widget behind
        Bundle extras = getIntent().getExtras();
        if (extras != null) id = extras.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }
        face = TimerWidget.faceOf(AppWidgetManager.getInstance(this), id);
        Timers.T t = Timers.load(this, Timers.key(id));
        colour = t.colour;

        setContentView(R.layout.widget_timer_config);
        hours = (EditText) findViewById(R.id.config_h);
        minutes = (EditText) findViewById(R.id.config_m);
        seconds = (EditText) findViewById(R.id.config_s);
        long s = t.total / 1000;
        hours.setText(String.format(Locale.US, "%02d", s / 3600));
        minutes.setText(String.format(Locale.US, "%02d", s % 3600 / 60));
        seconds.setText(String.format(Locale.US, "%02d", s % 60));
        TextWatcher typed = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable text) { show(); }
        };
        hours.addTextChangedListener(typed);
        minutes.addTextChangedListener(typed);
        seconds.addTextChangedListener(typed);
        ((RadioGroup) findViewById(R.id.config_alarm)).check(ALARMS[t.alert]);

        float dp = getResources().getDisplayMetrics().density;
        LinearLayout row = (LinearLayout) findViewById(R.id.config_colours);
        String[] names = getResources().getStringArray(R.array.widget_colours);
        for (int i = 0; i < blocks.length; i++) {
            final int which = i;
            View block = new Square(this);
            block.setContentDescription(names[i]);
            block.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { colour = which; show(); }
            });
            row.addView(block, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            blocks[i] = block;
        }
        findViewById(R.id.config_done).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { done(); }
        });
        show();
    }

    private static int number(EditText box) {
        try { return Integer.parseInt(box.getText().toString().trim()); } catch (NumberFormatException e) { return 0; }
    }

    /** The time typed, in milliseconds. Sixty or more minutes or seconds carry over, and a day is the most. */
    private long typed() {
        long s = number(hours) * 3600L + number(minutes) * 60L + number(seconds);
        return Math.max(0, Math.min(Timers.MAX, s * 1000));
    }

    /** Redraws the picture and the colours, each colour in its version for the phone's appearance, the chosen one ringed. */
    private void show() {
        boolean dark = TimerWidget.dark(this);
        TimerRenderer.Palette p = new TimerRenderer.Palette(dark, colour);
        long total = typed();
        ((ImageView) findViewById(R.id.config_preview)).setImageBitmap(picture(this, 510, face, p, total));
        findViewById(R.id.config_error).setVisibility(total > 0 ? View.INVISIBLE : View.VISIBLE);
        findViewById(R.id.config_done).setEnabled(total > 0);
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < blocks.length; i++) {
            GradientDrawable ring = new GradientDrawable();
            ring.setCornerRadius(11 * dp);
            ring.setColor(Color.TRANSPARENT);
            if (i == colour) ring.setStroke(Math.round(2 * dp), p.ink);
            GradientDrawable fill = new GradientDrawable();
            fill.setCornerRadius(8 * dp);
            fill.setColor(new TimerRenderer.Palette(dark, i).now);
            LayerDrawable both = new LayerDrawable(new Drawable[]{ring, fill});
            int inset = Math.round(4 * dp);
            both.setLayerInset(1, inset, inset, inset, inset);
            blocks[i].setBackground(both);
            blocks[i].setSelected(i == colour);
        }
    }

    /** A view as tall as it is wide, so the colours are squares whatever the width of the screen. */
    private static final class Square extends View {
        Square(Context context) { super(context); }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) { super.onMeasure(widthSpec, widthSpec); }
    }

    private void done() {
        long total = typed();
        if (total <= 0) return;
        String key = Timers.key(id);
        Timers.T t = Timers.load(this, key);
        t.total = total;
        t.colour = colour;
        int chosen = ((RadioGroup) findViewById(R.id.config_alarm)).getCheckedRadioButtonId();
        t.alert = chosen == R.id.config_alarm_silent ? Timers.SILENT : chosen == R.id.config_alarm_vibrate ? Timers.VIBRATE : Timers.SOUND;
        Timers.save(this, t);
        Timers.reset(this, key);            // a new time or colour starts the widget afresh, and redraws it
        setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
        // The sound at the end is a notification's, and from Android 13 the app has to ask to show them
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        } else finish();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        finish();                           // allowed or not, the widget is placed; without it the end is shown but silent
    }

    /** The widget as it will look before it is started, drawn from the same pictures the widget itself shows. */
    static Bitmap picture(Context context, int size, int face, TimerRenderer.Palette p, long total) {
        int pad = size / 16, inner = size - 2 * pad;
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(p.bg);
        canvas.drawRoundRect(new RectF(0, 0, size, size), size * 0.14f, size * 0.14f, paint);
        TimerRenderer.Scene sc = new TimerRenderer.Scene(total, 0, Timers.IDLE);
        TimerRenderer.Sizes z = new TimerRenderer.Sizes(inner, sc.hours > 0);
        canvas.drawBitmap(TimerRenderer.draw(inner, face, p, sc), pad, pad, null);
        float c = size / 2f;
        float[] box = TimerWidget.timeBox(context, paint, total);
        float big = TimerWidget.timeSize(face, z, inner, box);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(big);
        paint.setColor(p.ink);
        if (face == TimerRenderer.GLASS) {
            int squeeze = Math.round(inner * (1 - z.q) / 2);
            layer(context, canvas, TimerWidget.drawableOf(context, "tw_sand_rest_%02d", sc.second), p.ink, pad + squeeze, inner - 2 * squeeze);
            canvas.drawText(TimerWidget.format(total), c, c + z.inner() * TimerRenderer.TIME_DOWN + box[1] * big / 2, paint);
        } else {
            canvas.drawText(TimerWidget.format(total), c, c + box[1] * big / 2, paint);
            float small = big * 0.36f;
            paint.setTextSize(small);
            paint.setColor(p.muted);
            canvas.drawText(context.getString(R.string.widget_tap_start), c, c + box[1] * big / 2 + 0.22f * big + box[1] * small, paint);
        }
        int mark = Math.round(size * 0.075f);
        layer(context, canvas, R.drawable.widget_play, p.muted, Math.round(size * 0.07f), size - Math.round(size * 0.07f) - mark, mark);
        return out;
    }

    private static void layer(Context context, Canvas canvas, int res, int colour, int at, int across) { layer(context, canvas, res, colour, at, at, across); }

    private static void layer(Context context, Canvas canvas, int res, int colour, int x, int y, int across) {
        if (res == 0) return;
        Drawable d = context.getDrawable(res);
        if (d == null) return;
        d = d.mutate();
        d.setColorFilter(colour, PorterDuff.Mode.SRC_ATOP);
        d.setBounds(x, y, x + across, y + across);
        d.draw(canvas);
    }
}
