// Regenerates the Play Store images from the app as it is now.
//   1. In the repo root, start the app:   npm run dev
//   2. In another terminal:               node packaging/store/make-assets.cjs
// Needs Playwright (npm i -D playwright, then npx playwright install chromium).
// The clock is fixed and each timer is saved part-way through, so the pictures come out the same
// every time, give or take the second the camera clicks on.
const { chromium } = require('playwright');
const path = require('path');
const APP = process.env.APP_URL || 'http://localhost:8787/';
const OUT = path.join(__dirname, 'screenshots');
const NOW = [2026, 10, 27, 10, 15, 0];
// a countdown of `total` seconds that has been running for `gone` seconds
const running = (total, gone, up = false) => ({ dur: total, countUp: up, run: { up, total, base: gone * 1000, since: 'now', done: false } });
// name, appearance, saved state, press Edit on the saved times?
// Play shows them in name order and takes 2 to 8.
const SHOTS = [
  ['1-ready', 'light', { dur: 1500 }],
  ['2-running', 'light', running(1500, 8 * 60 + 52)],
  ['3-hours', 'light', running(5420, 4)],
  ['4-count-up', 'dark', running(0, 12 * 60 + 39, true)],
  ['5-saved-times', 'dark', { dur: 300 }, true],
];
async function open(browser, viewport, scale, scheme, saved) {
  const ctx = await browser.newContext({ viewport, deviceScaleFactor: scale, isMobile: true, hasTouch: true, colorScheme: scheme });
  const page = await ctx.newPage();
  await page.addInitScript(([now, settings]) => {
    const Real = Date, base = +new Real(...now), t0 = Real.now();
    class Fake extends Real { constructor(...a) { if (a.length) super(...a); else super(base + (Real.now() - t0)); } static now() { return base + (Real.now() - t0); } }
    window.Date = Fake;
    if (settings.run && settings.run.since === 'now') settings.run.since = base;
    localStorage.setItem('hourglass-timer-v1', JSON.stringify(settings));
  }, [NOW, saved]);
  await page.goto(APP, { waitUntil: 'load' });
  await page.evaluate(() => document.fonts.ready);
  return page;
}
(async () => {
  const browser = await chromium.launch();
  for (const [name, scheme, saved, edit] of SHOTS) {
    // 405 × 720 at this scale gives exactly 1080 × 1920, the 9:16 size Play asks for
    const page = await open(browser, { width: 405, height: 720 }, 1080 / 405, scheme, saved);
    if (edit) await page.locator('#presets button', { hasText: 'Edit' }).click();
    await page.waitForTimeout(1600);
    await page.screenshot({ path: path.join(OUT, name + '.png') });
    await page.context().close();
  }
  // The feature graphic's picture is the app's own, taken from a running countdown
  const app = await open(browser, { width: 405, height: 720 }, 3, 'dark', running(1500, 8 * 60 + 52));
  await app.waitForTimeout(1600);
  const picture = await app.locator('#cv').evaluate(cv => cv.toDataURL('image/png'));
  await app.context().close();
  const ctx = await browser.newContext({ viewport: { width: 1024, height: 500 }, deviceScaleFactor: 1 });
  const page = await ctx.newPage();
  await page.goto('file://' + path.join(__dirname, 'feature-graphic.html'));
  await page.evaluate(src => new Promise(done => { const img = document.getElementById('picture'); img.onload = done; img.src = src; }), picture);
  await page.evaluate(() => document.fonts.ready); await page.waitForTimeout(300);
  await page.screenshot({ path: path.join(__dirname, 'feature-graphic.png') });
  await browser.close();
  console.log('Wrote', SHOTS.length, 'screenshots and the feature graphic.');
})();
