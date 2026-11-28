package io.github.ahordeobees.hourglasstimer.timer;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Draws a timer widget's rings, by the rules the app draws its own with (scene and draw in
 * public/index.html). A countdown drains: time ahead is full, time passed is empty and faint, and the
 * unit in progress is part full, in the now colour. Its boxes start at the top of a ring and run
 * clockwise, and are taken away anticlockwise, so the last one left is at the top. Places the timer
 * does not use are marked with a dot each, so the ring is whole however short the timer.
 *
 * What moves between the widget's own redraws is not drawn here while a countdown runs: the box of the
 * minute in progress, the sand and the seconds ring are pictures the home screen steps through by
 * itself (make-pictures.cjs). When nothing is running they stand still, and are drawn here or shown as
 * one still picture.
 */
final class TimerRenderer {
    static final int GLASS = 0, DIGITS = 1;            // the Hourglass timer and the Digital timer

    private static final double TAU = Math.PI * 2, K24 = TAU / 24 * 0.7, K60 = TAU / 60 * 0.76;
    private static final float HOUR_CELL = 0.76f;      // an hour box's size as a share of the largest that fits
    // The dot in a place the timer does not use: its radius as a share of a box, and how strongly it is drawn.
    // Larger than the app's (0.15), because a widget is small and the dots have to read at that size.
    private static final float GHOST = 0.2f, GHOST_ALPHA = 0.3f;
    static final float GLASS_UP = 0.16f, TIME_DOWN = 0.78f, TIME_SIZE = 0.105f;   // the glass a little high, the time beneath it

    private TimerRenderer() {}

    /** The app's colours: greys, and one of eight now colours, each with a light and a dark version (COLOURS in public/index.html). */
    static final class Palette {
        static final int[] LIGHT = {0xFA001C, 0xDC6700, 0xBB9700, 0x009C00, 0x0095A1, 0x0072F6, 0x8A38FF, 0xF50088};
        static final int[] DARK = {0xFF413C, 0xFF7800, 0xFECF00, 0x00FF00, 0x00E5F7, 0x4390FF, 0xA37AFF, 0xFF4298};
        static final int COUNT = 8, DEFAULT = 0;     // red is the default, as in the app
        final int bg, ink, muted, now;

        Palette(boolean dark, int colour) {
            bg = dark ? 0xFF171717 : 0xFFEFEFEF;
            ink = dark ? 0xFFE9E9E9 : 0xFF2A2A2A;
            muted = dark ? 0xFF9E9E9E : 0xFF6A6A6A;
            now = 0xFF000000 | (dark ? DARK : LIGHT)[colour >= 0 && colour < COUNT ? colour : DEFAULT];
        }

        Palette(int bg, int ink, int muted, int now) { this.bg = bg; this.ink = ink; this.muted = muted; this.now = now; }
    }

    /**
     * Where everything sits in a picture `size` pixels square. The pictures the home screen steps
     * through are drawn for a timer of under an hour, with the minutes ring at the edge (the same
     * sums as make-pictures.cjs). With an hours ring outside it, all of that is shrunk by `q` to fit inside.
     */
    static final class Sizes {
        final float c, d, gp, rh, sh, q;
        private final float rm0, sm0, inner0, rs0, ss0, free0;

        Sizes(int size, boolean hours) {
            c = size / 2f;
            d = size / 2f - size * 0.012f;
            gp = d * 0.052f;
            float g = d * 0.062f;
            rm0 = (float) ((d - gp) / (1 + K60 / 2));
            sm0 = (float) (K60 * rm0);
            inner0 = rm0 - sm0 / 2 - gp * 1.3f;
            rs0 = (float) ((rm0 - sm0 / 2 - g) / (1 + 0.9 * K60 / 2));
            ss0 = (float) (0.9 * K60 * rs0);
            free0 = rs0 - ss0 / 2 - g;
            rh = (float) ((d - gp) / (1 + HOUR_CELL * K24 / 2));
            sh = (float) (HOUR_CELL * K24 * rh);
            q = hours ? (float) ((rh - sh / 2 - g) / (1 + K60 / 2)) / rm0 : 1;
        }

        float rm() { return rm0 * q; }        // the minutes ring, and its boxes
        float sm() { return sm0 * q; }
        float inner() { return inner0 * q; }  // the room inside the minutes ring, where the glass goes
        float rs() { return rs0 * q; }        // the seconds ring, and its boxes
        float ss() { return ss0 * q; }
        float free() { return free0 * q; }    // the room inside the seconds ring, where the time goes
    }

    /**
     * A countdown at one moment, cut into the boxes that show it. An odd part comes first, the way a
     * countdown runs: 1:30:20 is twenty seconds, then thirty minutes, then an hour. A ring shows the unit
     * in progress and the whole ones still to come.
     */
    static final class Scene {
        final int hours, hourNow, minutes, minuteNow;   // how many boxes on each ring, and which is in progress
        final float hourGone, minuteGone;               // how much of the one in progress has gone
        final int second;                               // seconds gone in the minute in progress, 0 to 59
        final int state;

        /** total and gone in milliseconds; state is one of Timers.IDLE, RUNNING, PAUSED and DONE. */
        Scene(long total, long gone, int state) {
            this.state = state;
            long whole = total / 1000;
            double e = Math.max(0, Math.min(gone, total)) / 1000.0;
            hours = whole >= 3600 ? (int) ((whole + 3599) / 3600) : 0;
            long firstHour = whole % 3600 != 0 ? whole % 3600 : 3600;
            int blocks = Math.max(1, (int) ((whole + 3599) / 3600)), hi = 0;
            double t = e;
            long len = blocks > 1 || whole >= 3600 ? firstHour : whole;
            while (hi < blocks - 1 && t >= len) { t -= len; hi++; len = 3600; }
            hourNow = hi;
            hourGone = (float) ((3600 - len + t) / 3600);
            minutes = (int) ((len + 59) / 60);
            long min = len % 60 != 0 ? len % 60 : 60;
            int mi = 0;
            double s = t;
            while (mi < minutes - 1 && s >= min) { s -= min; mi++; min = 60; }
            minuteNow = mi;
            minuteGone = (float) ((60 - min + s) / 60);
            second = whole == 0 ? 0 : (int) Math.min(59, Math.floor(60 - min + s));
        }

        /** Where box i of n sits, counting clockwise from the top: the first to go is the furthest round, the last is at the top. */
        static int place(int i, int n) { return n - 1 - i; }

        /** -1 for a box that has passed, 0 for the one in progress, 1 for one still to come. */
        int kind(int i, int now) { return state == Timers.DONE ? -1 : state == Timers.IDLE ? 1 : Integer.signum(i - now); }
    }

    /** The rings as a picture. While a countdown runs, the parts that move are left out. */
    static Bitmap draw(int size, int face, Palette p, Scene sc) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Sizes z = new Sizes(size, sc.hours > 0);
        float hair = Math.max(1f, size / 320f);           // the app's one-pixel line, at this picture's scale
        boolean live = sc.state == Timers.RUNNING;
        // a dot in every place the timer does not use: the boxes take the first places of a ring
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(p.ink);
        dot.setAlpha(Math.round(GHOST_ALPHA * 255));
        for (int place = sc.hours; sc.hours > 0 && place < 24; place++) ringDot(canvas, dot, z.c, z.rh, place, 24, z.sh);
        for (int place = sc.minutes; place < 60; place++) ringDot(canvas, dot, z.c, z.rm(), place, 60, z.sm());
        for (int i = 0; i < sc.hours; i++) ringBox(canvas, p, z.c, z.rh, Scene.place(i, sc.hours), 24, z.sh, sc.kind(i, sc.hourNow), sc.hourGone, hair);
        for (int i = 0; i < sc.minutes; i++) {
            int kind = sc.kind(i, sc.minuteNow);
            if (kind == 0 && live) continue;
            ringBox(canvas, p, z.c, z.rm(), Scene.place(i, sc.minutes), 60, z.sm(), kind, sc.minuteGone, hair);
        }
        if (face == DIGITS && !live) {
            // every second of the minute has a place, the last of them at the top; those before the one it stands at have gone
            for (int j = 0; j < 60; j++) {
                int kind = sc.state == Timers.DONE ? -1 : j < sc.second ? -1 : j > sc.second ? 1 : sc.state == Timers.PAUSED ? 0 : 1;
                ringBox(canvas, p, z.c, z.rs(), 59 - j, 60, z.ss(), kind, 0.5f, hair);
            }
        }
        return bitmap;
    }

    /**
     * The rings lit, for a countdown that has run out: every dot and every box in the now colour. The
     * widget shows this over the rings for a second, takes it away for a second, and so on, so that
     * the end is noticed even with the alarm set to Silent.
     */
    static Bitmap flash(int size, int face, Palette p, Scene sc) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Sizes z = new Sizes(size, sc.hours > 0);
        float hair = Math.max(1f, size / 320f);
        Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        dot.setColor(p.now);
        Palette lit = new Palette(p.bg, p.now, p.muted, p.now);          // a box "still to come" is a full one, so in this palette it is a full one in the now colour
        for (int place = 0; place < (sc.hours > 0 ? 24 : 0); place++) {
            if (place < sc.hours) ringBox(canvas, lit, z.c, z.rh, place, 24, z.sh, 1, 0, hair); else ringDot(canvas, dot, z.c, z.rh, place, 24, z.sh);
        }
        for (int place = 0; place < 60; place++) {
            if (place < sc.minutes) ringBox(canvas, lit, z.c, z.rm(), place, 60, z.sm(), 1, 0, hair); else ringDot(canvas, dot, z.c, z.rm(), place, 60, z.sm());
        }
        if (face == DIGITS) for (int place = 0; place < 60; place++) ringBox(canvas, lit, z.c, z.rs(), place, 60, z.ss(), 1, 0, hair);
        return bitmap;
    }

    private static void ringDot(Canvas canvas, Paint paint, float c, float r, int place, int of, float s) {
        double a = -Math.PI / 2 + place / (double) of * TAU;
        canvas.drawCircle(c + r * (float) Math.cos(a), c + r * (float) Math.sin(a), s * GHOST, paint);
    }

    private static void ringBox(Canvas canvas, Palette p, float c, float r, int place, int of, float s, int kind, float gone, float hair) {
        double a = -Math.PI / 2 + place / (double) of * TAU;
        // turned to face back along the ring, so that what is left of a draining box is on its anticlockwise side
        box(canvas, p, c + r * (float) Math.cos(a), c + r * (float) Math.sin(a), s, (float) Math.toDegrees(a) - 90, kind, gone, hair);
    }

    /** One box, draining: full while ahead, empty and faint once passed, and in between the part time has not reached. */
    static void box(Canvas canvas, Palette p, float x, float y, float s, float degrees, int kind, float gone, float hair) {
        float h = s / 2, corner = s * 0.1875f, line = Math.max(hair, s * 0.09375f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF(-h, -h, h, h);
        canvas.save();
        canvas.translate(x, y);
        canvas.rotate(degrees);
        paint.setColor(kind == 0 ? p.now : p.ink);
        if (kind > 0) {
            // a full box is one shape, the size of the box and its outline together
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRoundRect(new RectF(-h - line / 2, -h - line / 2, h + line / 2, h + line / 2), corner + line / 2, corner + line / 2, paint);
            canvas.restore();
            return;
        }
        if (kind == 0 && gone < 1) {
            Path clip = new Path();
            clip.addRoundRect(r, corner, corner, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawRect(-h + gone * s, -h, h, h, paint);
            canvas.restore();
        }
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(line);
        paint.setStrokeJoin(Paint.Join.ROUND);
        if (kind < 0) paint.setAlpha(107);                // 0.42, as an emptied box is drawn in the app
        canvas.drawRoundRect(r, corner, corner, paint);
        canvas.restore();
    }
}
