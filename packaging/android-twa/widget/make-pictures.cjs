// Writes the pictures the timer widget steps through, and the widget's layout.
//   node packaging/android-twa/widget/make-pictures.cjs
// They are drawn at build time and are not committed: apply.sh runs this before it copies the widget
// into app/, and .gitignore leaves out what it writes in both places.
// A widget is a still picture, and the one part of it that moves between redraws is the box of the
// minute in progress, which drains. It is shipped as six pictures, one for every ten seconds, for each
// of the sixty places the box can have on the ring; TimerWidget shows the one the clock calls for.
// A countdown drains: what is left of the box is in the now colour. Each picture is drawn in white and
// tinted by the widget.
//
// Everything is drawn for a timer of under an hour, where the minutes ring is at the edge. A timer of
// an hour or more has an hours ring outside it, and the widget shrinks these same pictures to fit
// inside (TimerRenderer.Sizes), which is exact because every size here is a share of the ring's radius.
//
// (Up to version 1.0.4 this also wrote sand for an Hourglass timer widget and a ring of seconds, sixty
// pictures each, which the home screen stepped through once a second. See TimerWidget for why they went.)
const fs = require('fs'), path = require('path');
const res = path.join(__dirname, 'src', 'main', 'res');

// The picture is 1000 units square. These are TimerRenderer's sizes for a picture that big; keep them the same.
const C = 500, D = 500 - 1000 * 0.012, TAU = Math.PI * 2, K60 = TAU / 60 * 0.76, GP = D * 0.052;
const RM = (D - GP) / (1 + K60 / 2), SM = K60 * RM;            // the minutes ring and its boxes
const n = v => +v.toFixed(1), two = k => String(k).padStart(2, '0');

// A rounded square centred on (x, y), w across, corner radius r, turned by a (radians)
function square(x, y, w, r, a = 0) {
  const h = w / 2, cos = Math.cos(a), sin = Math.sin(a), at = (px, py) => `${n(x + px * cos - py * sin)},${n(y + px * sin + py * cos)}`;
  const arc = (px, py) => `A${n(r)},${n(r)} 0 0 1 ${at(px, py)}`;
  return `M${at(-h + r, -h)}L${at(h - r, -h)}${arc(h, -h + r)}L${at(h, h - r)}${arc(h - r, h)}L${at(-h + r, h)}${arc(-h, h - r)}L${at(-h, -h + r)}${arc(-h + r, -h)}z`;
}
// The right-hand part of that square, from the share f across: what is left of a box as it drains
function rest(x, y, w, r, a, f) {
  const h = w / 2, cos = Math.cos(a), sin = Math.sin(a), at = (px, py) => `${n(x + px * cos - py * sin)},${n(y + px * sin + py * cos)}`;
  const x0 = Math.min(h - r, -h + f * w), arc = (px, py) => `A${n(r)},${n(r)} 0 0 1 ${at(px, py)}`;
  return `M${at(x0, -h)}L${at(h - r, -h)}${arc(h, -h + r)}L${at(h, h - r)}${arc(h - r, h)}L${at(x0, h)}z`;
}
const part = (d, attrs) => d ? `    <path android:pathData="${d}" ${attrs} />\n` : '';
const WHITE = 'android:fillColor="#FFFFFF"', line = w => `android:strokeColor="#FFFFFF" android:strokeWidth="${n(w)}" android:strokeLineJoin="round"`;
const drawable = (name, what, body) => fs.writeFileSync(path.join(res, 'drawable', name + '.xml'),
  `<?xml version="1.0" encoding="utf-8"?>\n<!-- Made by make-pictures.cjs: ${what}. -->\n` +
  `<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="200dp" android:height="200dp" android:viewportWidth="1000" android:viewportHeight="1000">\n` + body + `</vector>\n`);

fs.mkdirSync(path.join(res, 'drawable'), { recursive: true });
for (const f of fs.readdirSync(path.join(res, 'drawable'))) if (/^tw_/.test(f)) fs.unlinkSync(path.join(res, 'drawable', f));

/* ---------- the minute in progress ---------- */
// The box of the minute in progress, draining, at each of the sixty places it can have on the ring.
// (Time Alive's widgets draw theirs once and turn it with a <rotate> drawable's level. That turn is kept
// in a part of the drawable which every widget showing the same picture shares, so two timers at
// different places would turn each other's box. A picture for each place cannot go wrong that way.)
const MINUTE_STEPS = 6;                                        // as TimerWidget.MINUTE_STEPS: one every ten seconds
const mr = SM * 0.1875, mw = Math.max(1000 / 320, SM * 0.09375);
for (let place = 0; place < 60; place++) {
  const a = -Math.PI / 2 + place / 60 * TAU, x = C + RM * Math.cos(a), y = C + RM * Math.sin(a), turn = a - Math.PI / 2;   // facing back along the ring, as TimerRenderer.ringBox
  for (let k = 0; k < MINUTE_STEPS; k++) {
    const f = (k + 0.5) / MINUTE_STEPS;
    drawable(`tw_minute_${two(place)}_${k}`, `the minute in progress at place ${place}, ${Math.round(f * 100)}% gone`, part(rest(x, y, SM, mr, turn, f), WHITE) + part(square(x, y, SM, mr, turn), line(mw)));
  }
}

/* ---------- the layout ---------- */
const img = 'android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="fitCenter" android:importantForAccessibility="no"';
fs.mkdirSync(path.join(res, 'layout'), { recursive: true });
fs.writeFileSync(path.join(res, 'layout', 'widget_timer_digits.xml'), `<?xml version="1.0" encoding="utf-8"?>
<!-- Made by make-pictures.cjs: the timer widget.
     The rings are one picture, redrawn by TimerWidget. Over it sits the box of the minute in progress,
     one of six pictures, which TimerWidget changes every ten seconds; it does not step by itself. The
     time counts down by itself (a Chronometer, which goes by the clock). Everything is drawn in white
     and tinted to the widget's colours. -->
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/widget_root" android:layout_width="match_parent" android:layout_height="match_parent">
    <ImageView android:id="@+id/widget_bg" android:layout_width="match_parent" android:layout_height="match_parent"
        android:scaleType="fitXY" android:src="@drawable/widget_bg" android:importantForAccessibility="no" />
    <FrameLayout android:layout_width="match_parent" android:layout_height="match_parent" android:padding="@dimen/widget_padding">
        <ImageView android:id="@+id/widget_rings" android:layout_width="match_parent" android:layout_height="match_parent"
            android:scaleType="fitCenter" android:importantForAccessibility="no" />
        <!-- When the countdown has run out: every ring full of boxes in the now colour, shown and taken away a second at a time -->
        <ViewFlipper android:id="@+id/widget_flash" android:layout_width="match_parent" android:layout_height="match_parent"
            android:autoStart="true" android:flipInterval="1000" android:visibility="gone">
            <ImageView android:id="@+id/widget_flash_on" ${img} />
            <ImageView android:id="@+id/widget_flash_off" ${img} />
        </ViewFlipper>
        <!-- Padded by TimerWidget when there is an hours ring, which shrinks everything in it to fit inside -->
        <FrameLayout android:id="@+id/widget_scaled" android:layout_width="match_parent" android:layout_height="match_parent">
            <!-- Shows one of its pictures at a time, the one TimerWidget names. It is never set going. -->
            <ViewFlipper android:id="@+id/widget_minute" android:layout_width="match_parent" android:layout_height="match_parent"
                android:autoStart="false" android:visibility="gone">
${Array.from({ length: MINUTE_STEPS }, (_, k) => `                <ImageView android:id="@+id/widget_minute_${two(k)}" ${img} android:src="@drawable/tw_minute_00_${k}" />`).join('\n')}
            </ViewFlipper>
        </FrameLayout>
        <!-- Centred; TimerWidget sizes them and pads them into place -->
        <Chronometer android:id="@+id/widget_time" android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:layout_gravity="center" android:fontFamily="@font/widget_digits" android:includeFontPadding="false"
            android:textColor="@color/widget_ink" android:countDown="true" />
        <TextView android:id="@+id/widget_note" android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:layout_gravity="center" android:fontFamily="@font/widget_digits" android:includeFontPadding="false"
            android:textColor="@color/widget_muted" />
    </FrameLayout>
    <!-- The only two parts that answer a touch: start, pause or carry on, and back to the start. Each is a
         full-size touch target in a bottom corner, with its mark drawn small inside it. -->
    <ImageView android:id="@+id/widget_mark" android:layout_width="48dp" android:layout_height="48dp" android:layout_gravity="bottom|start"
        android:padding="15dp" android:scaleType="fitCenter" />
    <ImageView android:id="@+id/widget_reset" android:layout_width="48dp" android:layout_height="48dp" android:layout_gravity="bottom|end"
        android:padding="15dp" android:scaleType="fitCenter" android:src="@drawable/widget_reset"
        android:contentDescription="@string/widget_reset" android:visibility="gone" />
</FrameLayout>
`);
console.log('Wrote the minute box and the widget layout.');
