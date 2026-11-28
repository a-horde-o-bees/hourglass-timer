// Writes the pictures the timer widgets step through, and the two widget layouts that show them.
//   node packaging/android-twa/widget/make-pictures.cjs
// A widget cannot animate, but the home screen will step through a fixed set of pictures by itself, so
// everything that moves between the widget's own redraws is shipped as pictures:
//   - the sand: sixty pictures, one for each second of a minute (the Hourglass timer);
//   - the seconds ring: sixty pictures likewise (the Digital timer);
//   - the box of the minute in progress, draining: six pictures, one every ten seconds, for each
//     place on the ring.
// The sand is the app's own (the SAND table in public/index.html) and the glass is drawn by the app's
// rules (drawHourglass), so rerun this if either changes. A countdown drains: time ahead is full, time
// passed is empty and faint, and what is in progress is in the now colour. Each picture is drawn in
// white and tinted by the widget, one set for the ink and one for the now colour.
//
// Everything is drawn for a timer of under an hour, where the minutes ring is at the edge. A timer of
// an hour or more has an hours ring outside it, and the widget shrinks these same pictures to fit
// inside (TimerRenderer.scale), which is exact because every size here is a share of the ring's radius.
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..', '..', '..'), res = path.join(__dirname, 'src', 'main', 'res');
const html = fs.readFileSync(path.join(root, 'public', 'index.html'), 'utf8');
const from = html.indexOf('  const SHW = 4'), sand = html.indexOf('const SAND = (() => {'), to = html.indexOf('\n  })();', sand) + 8;
const { SAND, SHW, SROWS } = new Function(html.slice(from, to) + '; return { SAND, SHW, SROWS };')();

// The picture is 1000 units square. These are TimerRenderer's sizes for a picture that big; keep them the same.
const C = 500, D = 500 - 1000 * 0.012, TAU = Math.PI * 2, K60 = TAU / 60 * 0.76, GP = D * 0.052, G = D * 0.062;
const RM = (D - GP) / (1 + K60 / 2), SM = K60 * RM;            // the minutes ring and its boxes
const INNER = RM - SM / 2 - GP * 1.3;                          // the room inside it
const RS = (RM - SM / 2 - G) / (1 + 0.9 * K60 / 2), SS = 0.9 * K60 * RS;   // the seconds ring and its boxes
const GLASS_UP = 0.16, GLASS_ROOM = 0.78;                      // the glass sits a little high and small, to leave room for the time beneath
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
const WHITE = 'android:fillColor="#FFFFFF"', line = w => `android:strokeColor="#FFFFFF" android:strokeWidth="${n(w)}" android:strokeLineJoin="round"`, FAINT = ' android:strokeAlpha="0.42"';
const drawable = (name, what, body) => fs.writeFileSync(path.join(res, 'drawable', name + '.xml'),
  `<?xml version="1.0" encoding="utf-8"?>\n<!-- Made by make-pictures.cjs: ${what}. -->\n` +
  `<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="200dp" android:height="200dp" android:viewportWidth="1000" android:viewportHeight="1000">\n` + body + `</vector>\n`);

fs.mkdirSync(path.join(res, 'drawable'), { recursive: true });
for (const f of fs.readdirSync(path.join(res, 'drawable'))) if (/^tw_/.test(f)) fs.unlinkSync(path.join(res, 'drawable', f));

/* ---------- the sand ---------- */
const BOXK = 0.8, NECKK = 0.6, CLEARK = 2 * (1 - BOXK), CORNERK = 0.15, edgeK = (1 - BOXK) / 2;
const wallK = SHW + BOXK / 2 + CLEARK, endK = NECKK / 2 + SROWS - edgeK + CLEARK;
const waistK = BOXK / 2 - (NECKK / 2 + edgeK) - 2 * CORNERK + (CLEARK + CORNERK) * Math.SQRT2;
const GY = C - INNER * GLASS_UP, cs = INNER * GLASS_ROOM / Math.hypot(wallK, endK), s = cs * BOXK, corner = cs * CORNERK, neck = cs * NECKK, sline = cs * 0.075;
const top = (r, c) => [C + c * cs, GY - (neck / 2 + (r + 0.5) * cs)], bottom = (r, c) => [C + c * cs, GY + (neck / 2 + (r + 0.5) * cs)];
const full = p => square(p[0], p[1], s + sline, corner + sline / 2), hollow = p => square(p[0], p[1], s, corner);
const xs = wallK * cs, yt = endK * cs, xw = waistK * cs, ys = xs - xw, bend = (CLEARK + CORNERK) * cs;
const pts = [[-xs, -yt], [xs, -yt], [xs, -ys], [xw, 0], [xs, ys], [xs, yt], [-xs, yt], [-xs, ys], [-xw, 0], [-xs, -ys]];
let glass = '';
pts.forEach((b, i) => {
  const a = pts[(i + 9) % 10], e = pts[(i + 1) % 10];
  let ux = a[0] - b[0], uy = a[1] - b[1], vx = e[0] - b[0], vy = e[1] - b[1];
  const lu = Math.hypot(ux, uy), lv = Math.hypot(vx, vy); ux /= lu; uy /= lu; vx /= lv; vy /= lv;
  const phi = Math.acos(ux * vx + uy * vy), t = Math.min(bend / Math.tan(phi / 2), lu / 2, lv / 2), r = t * Math.tan(phi / 2);
  const sweep = (b[0] - a[0]) * (e[1] - b[1]) - (b[1] - a[1]) * (e[0] - b[0]) > 0 ? 1 : 0;
  glass += `${i ? 'L' : 'M'}${n(C + b[0] + ux * t)},${n(GY + b[1] + uy * t)}A${n(r)},${n(r)} 0 0 ${sweep} ${n(C + b[0] + vx * t)},${n(GY + b[1] + vy * t)}`;
});
glass += 'z';
const glassPath = part(glass, line(1000 / 320 * 1.25));
const fallenBy = k => SAND.drops.slice(0, k).map(d => hollow(bottom(...d.rest))).join('');
// Where the sand above sits in second k once it has come to rest against the neck. At second 0 the
// sand table starts with the heap still at the far end, as it is the instant the glass turns over, and
// slumps to the neck within the second. A still picture of that instant looks like sand stuck to the
// top of the glass, so the pictures show it after the slump, as the app's glass at rest does.
const resting = sec => sec.start.map(q => {
  let r = q.r, c = q.c;
  for (const m of sec.moves.get(q.id) || []) if (m.it < sec.slump) { r = m.to[0]; c = m.to[1]; }
  return { id: q.id, r, c };
});
for (let k = 0; k < 60; k++) {
  const sec = SAND.seconds[k];
  // while a countdown runs: the sand still to fall, less the square falling now, and the sand fallen
  drawable(`tw_sand_ink_${two(k)}`, `the glass and its sand at second ${k}`,
    glassPath + part(resting(sec).filter(q => q.id !== sec.dropId).map(q => full(top(q.r, q.c))).join(''), WHITE) + part(fallenBy(k), line(sline) + FAINT));
  // this second's square, shown where it comes to rest
  drawable(`tw_sand_now_${two(k)}`, `the square that falls in second ${k}`, part(full(bottom(...SAND.drops[k].rest)), WHITE));
}
// at rest, before a start or at the end: all the sand, with k squares of it fallen
for (let k = 0; k <= 60; k++) {
  const above = k < 60 ? resting(SAND.seconds[k]).map(q => full(top(q.r, q.c))).join('') : '';
  drawable(`tw_sand_rest_${two(k)}`, `the glass at rest with ${k} fallen`, glassPath + part(above, WHITE) + part(fallenBy(k), line(sline) + FAINT));
}
// when a finished countdown blinks: all sixty squares, fallen and full
drawable('tw_sand_lit', 'the fallen sand, every square full', part(SAND.drops.map(d => full(bottom(...d.rest))).join(''), WHITE));

/* ---------- the seconds ring ---------- */
// The seconds run clockwise from the top and are taken away anticlockwise, as the minutes are: second j
// of the minute sits at place 59 - j, so the last second is at the top. Each box faces back along the
// ring, so that what is left of the one in progress is on its anticlockwise side.
const secAt = j => { const a = -Math.PI / 2 + (59 - j) / 60 * TAU; return [C + RS * Math.cos(a), C + RS * Math.sin(a), a - Math.PI / 2]; };
const sr = SS * 0.1875, sw = Math.max(1000 / 320, SS * 0.09375);
for (let k = 0; k < 60; k++) {
  let ahead = '', passed = '';
  for (let j = 0; j < 60; j++) { const [x, y, a] = secAt(j); if (j < k) passed += square(x, y, SS, sr, a); else if (j > k) ahead += square(x, y, SS + sw, sr + sw / 2, a); }
  drawable(`tw_secs_ink_${two(k)}`, `the seconds ring at second ${k}`, part(ahead, WHITE) + part(passed, line(sw) + FAINT));
  const [x, y, a] = secAt(k);
  // the second in progress is a whole box, in the now colour: it marks where the count is, and a second is too short to watch drain
  drawable(`tw_secs_now_${two(k)}`, `second ${k} on the seconds ring`, part(square(x, y, SS + sw, sr + sw / 2, a), WHITE));
}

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

/* ---------- the two layouts ---------- */
const img = 'android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="fitCenter" android:importantForAccessibility="no"';
const flipper = (id, every, count, src) => `            <ViewFlipper android:id="@+id/${id}" android:layout_width="match_parent" android:layout_height="match_parent"
                android:autoStart="true" android:flipInterval="${every}" android:visibility="gone">
${Array.from({ length: count }, (_, k) => `                <ImageView android:id="@+id/${id}_${two(k)}" ${img} android:src="@drawable/${src(k)}" />`).join('\n')}
            </ViewFlipper>`;
// Each layout is written twice, the second as name_b. The two are the same; TimerWidget sends a widget in
// one and then the other, because a change of layout is the only thing that makes the home screen build
// a widget anew, and that is what starts its stepping through the pictures at a moment of our choosing.
const layout = (name, what, moving, text) => { for (const file of [name, name + '_b']) fs.writeFileSync(path.join(res, 'layout', `${file}.xml`), `<?xml version="1.0" encoding="utf-8"?>
<!-- Made by make-pictures.cjs: ${what}
     The rings are one picture, redrawn by TimerWidget. Over it sit the things the home screen keeps
     moving by itself while a countdown runs: the box of the minute in progress, six pictures shown one
     every ten seconds, and sixty pictures shown one a second. The time counts down by itself too (a
     Chronometer). Everything is drawn in white and tinted to the widget's colours. -->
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
${flipper('widget_minute', 60000 / MINUTE_STEPS, MINUTE_STEPS, k => `tw_minute_00_${k}`)}
${moving}
        </FrameLayout>
${text}
    </FrameLayout>
    <!-- What a tap will do next, and a way back to the start. Both sit in the widget's bottom corners. -->
    <ImageView android:id="@+id/widget_mark" android:layout_width="36dp" android:layout_height="36dp" android:layout_gravity="bottom|start"
        android:padding="11dp" android:scaleType="fitCenter" android:importantForAccessibility="no" />
    <ImageView android:id="@+id/widget_reset" android:layout_width="40dp" android:layout_height="40dp" android:layout_gravity="bottom|end"
        android:padding="11dp" android:scaleType="fitCenter" android:src="@drawable/widget_reset"
        android:contentDescription="@string/widget_reset" android:visibility="gone" />
</FrameLayout>
`); };
const time = `        <!-- Centred; TimerWidget sizes it and pads it into place -->
        <Chronometer android:id="@+id/widget_time" android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:layout_gravity="center" android:fontFamily="@font/widget_digits" android:includeFontPadding="false"
            android:textColor="@color/widget_ink" android:countDown="true" />`;
fs.mkdirSync(path.join(res, 'layout'), { recursive: true });
layout('widget_timer_glass', 'the Hourglass timer, with the seconds as sand and the time beneath the glass.',
  flipper('widget_sand_ink', 1000, 60, k => `tw_sand_ink_${two(k)}`) + '\n' + flipper('widget_sand_now', 1000, 60, k => `tw_sand_now_${two(k)}`) + `
            <!-- the sand when nothing is running: one still picture, and the square of the second it was paused in -->
            <ImageView android:id="@+id/widget_still_ink" ${img} />
            <ImageView android:id="@+id/widget_still_now" ${img} android:visibility="gone" />
            <!-- the sand lit, in step with the rings, when a finished countdown blinks -->
            <ViewFlipper android:id="@+id/widget_flash_sand" android:layout_width="match_parent" android:layout_height="match_parent"
                android:autoStart="true" android:flipInterval="1000" android:visibility="gone">
                <ImageView android:id="@+id/widget_flash_sand_on" ${img} android:src="@drawable/tw_sand_lit" />
                <ImageView android:id="@+id/widget_flash_sand_off" ${img} />
            </ViewFlipper>`, time);
layout('widget_timer_digits', 'the Digital timer, with the seconds as a ring and the time in the middle.',
  flipper('widget_secs_ink', 1000, 60, k => `tw_secs_ink_${two(k)}`) + '\n' + flipper('widget_secs_now', 1000, 60, k => `tw_secs_now_${two(k)}`), time + `
        <TextView android:id="@+id/widget_note" android:layout_width="wrap_content" android:layout_height="wrap_content"
            android:layout_gravity="center" android:fontFamily="@font/widget_digits" android:includeFontPadding="false"
            android:textColor="@color/widget_muted" />`);
console.log('Wrote the sand, the seconds ring, the minute box and the two widget layouts.');
