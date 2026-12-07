// Regenerates the Play Store images from the app as it is now.
//   1. In the repo root, start the app:   npm run dev
//   2. In another terminal:               node packaging/store/make-assets.cjs
// Needs Playwright (npm i -D playwright, then npx playwright install chromium).
// The clock is fixed and stands still: each picture is taken at a set moment, so a square of sand can be
// caught in mid-fall and the pictures come out the same every time.
//
// Screenshot 2, the widgets on a home screen, is home-screen.html with three pictures the widget's own
// code drew (widget-renders/). This script only lays it out; the widget pictures are made separately,
// as listing.md says, and have to be drawn again if the widget's look changes.
const { chromium } = require('playwright');
const path = require('path');
const APP = process.env.APP_URL || 'http://localhost:8787/';
const OUT = path.join(__dirname, 'screenshots');
const NOW = [2026, 10, 27, 10, 15, 0];
// a count of `total` seconds that has been running for `gone` seconds, in the now colour `colour`
const running = (total, gone, colour, up = false) => ({ dur: total, countUp: up, colour, run: { up, total, base: gone * 1000, since: 'now', done: false } });
// name, appearance, saved state, moments to show (ms after NOW; the last is the picture), open the settings?
// Play shows them in name order and takes 2 to 8.
const SHOTS = [
  // 25:00 with 16:35 left: a square 0.22 s into its fall, with sand in both halves of the glass
  ['1-falling', 'light', running(1500, 8 * 60 + 25, 'red'), [1220]],
  // 1:30:00 with 1:17:23 left: the hours ring
  ['3-hours', 'dark', running(5400, 12 * 60 + 37, 'blue'), [1260]],
  // 10:00 half a second from the end. At 0.6 s the app sees it has run out and starts the blink; 0.3 s
  // later every ring and the sand are lit in the now colour.
  ['4-alarm', 'dark', running(600, 599.5, 'orange'), [600, 900]],
  // counting up, 1:23:41 in: the hours ring appears and the boxes fill
  ['5-count-up', 'light', running(0, 1 * 3600 + 23 * 60 + 41, 'green', true), [1260]],
  // the settings open over a running countdown: the eight colours, the alarm's three switches, the typefaces
  ['6-settings', 'light', running(1500, 8 * 60 + 52, 'cyan'), [1260], true],
];
async function open(browser, viewport, scale, scheme, saved) {
  const ctx = await browser.newContext({ viewport, deviceScaleFactor: scale, isMobile: true, hasTouch: true, colorScheme: scheme });
  const page = await ctx.newPage();
  await page.addInitScript(([now, settings]) => {
    const Real = Date, base = +new Real(...now);
    window.__t = 0;                                       // the clock stands at NOW + __t
    class Fake extends Real { constructor(...a) { if (a.length) super(...a); else super(base + window.__t); } static now() { return base + window.__t; } }
    window.Date = Fake;
    if (settings.run && settings.run.since === 'now') settings.run.since = base;
    localStorage.setItem('hourglass-timer-v1', JSON.stringify(settings));
  }, [NOW, saved]);
  await page.goto(APP, { waitUntil: 'load' });
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(400);
  return page;
}
// moves the clock and waits for the app to draw two frames at the new time
const at = (page, ms) => page.evaluate(t => new Promise(done => { window.__t = t; requestAnimationFrame(() => requestAnimationFrame(done)); }), ms);
(async () => {
  const browser = await chromium.launch();
  for (const [name, scheme, saved, moments, menu] of SHOTS) {
    // 405 × 720 at this scale gives exactly 1080 × 1920, the 9:16 size Play asks for
    const page = await open(browser, { width: 405, height: 720 }, 1080 / 405, scheme, saved);
    for (const ms of moments) await at(page, ms);
    if (menu) { await page.locator('#menuBtn').click(); await page.waitForTimeout(300); await at(page, moments[moments.length - 1]); }
    await page.screenshot({ path: path.join(OUT, name + '.png') });
    await page.context().close();
  }
  // The widgets on a home screen: 360 × 640 at three times the scale, the scale the widgets were drawn at
  {
    const ctx = await browser.newContext({ viewport: { width: 360, height: 640 }, deviceScaleFactor: 3 });
    const page = await ctx.newPage();
    await page.goto('file://' + path.join(__dirname, 'home-screen.html'));
    await page.evaluate(() => document.fonts.ready); await page.waitForTimeout(300);
    await page.screenshot({ path: path.join(OUT, '2-widgets.png') });
    await ctx.close();
  }
  // The feature graphic's picture is the app's own, taken from a running countdown
  const app = await open(browser, { width: 405, height: 720 }, 3, 'dark', running(1500, 8 * 60 + 52, 'red'));
  await at(app, 1600);
  const picture = await app.locator('#cv').evaluate(cv => cv.toDataURL('image/png'));
  await app.context().close();
  const ctx = await browser.newContext({ viewport: { width: 1024, height: 500 }, deviceScaleFactor: 1 });
  const page = await ctx.newPage();
  await page.goto('file://' + path.join(__dirname, 'feature-graphic.html'));
  await page.evaluate(src => new Promise(done => { const img = document.getElementById('picture'); img.onload = done; img.src = src; }), picture);
  await page.evaluate(() => document.fonts.ready); await page.waitForTimeout(300);
  await page.screenshot({ path: path.join(__dirname, 'feature-graphic.png') });
  await browser.close();
  console.log('Wrote', SHOTS.length + 1, 'screenshots and the feature graphic.');
})();
