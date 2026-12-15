// Hourglass Timer in headless Chrome: setting a time with the saved times, the + and − buttons and the number pad; a
// countdown that pauses, resumes and runs out; Reset; counting up; and a countdown carrying on across a reload. The
// page's clock stands still until a test moves it on, so every time on screen is known in advance.
import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { serve, launch, openPage } from './browser.mjs';

const NOW = new Date('2026-06-15T12:00:00Z');
let server, browser;
before(async () => { server = await serve(); browser = await launch(); });
after(async () => { await browser?.close(); await server?.close(); });

const time = page => page.evaluate(() => ['dH', 'dM', 'dS'].map(id => document.getElementById(id).textContent).join(':'));
const waitForTime = (page, t) => page.waitForFunction(t => ['dH', 'dM', 'dS'].map(id => document.getElementById(id).textContent).join(':') === t, t);
const text = (page, sel) => page.evaluate(s => document.querySelector(s).textContent, sel);
const bubbles = page => page.locator('#presets .bub').allTextContents();
// Moves the clock on by ms and one frame more: the display changes on the page's next frame, and the last frame
// before the exact moment falls a few milliseconds short of it
const run = (page, ms) => page.clock.runFor(ms + 20);

async function open(t) {
  const o = await openPage(browser, server.url, { now: NOW });
  t.after(() => o.context.close());
  return o;
}

test('a fresh install is a five-minute countdown with four saved times', async t => {
  const { page, errors } = await open(t);
  assert.equal(await time(page), '00:05:00');
  assert.equal(await text(page, '#go'), 'Start');
  assert.ok(await page.isEnabled('#go'));
  assert.ok(await page.isDisabled('#reset'));
  assert.equal(await text(page, '#sub'), 'tap the time to type it');
  assert.deepEqual(await bubbles(page), ['01:00', '05:00', '15:00', '1:00:00', 'Edit']);
  assert.deepEqual(errors, []);
});

test('a time is set with a saved time, the + and − buttons, and the number pad', async t => {
  const { page, errors } = await open(t);
  await page.click('#presets .bub >> text="15:00"');
  assert.equal(await time(page), '00:15:00');
  await page.click('[aria-label="One hour more"]');
  await page.click('[aria-label="One minute less"]');
  await page.click('[aria-label="One second less"]');
  assert.equal(await time(page), '01:13:59');

  await page.click('#dM');
  await page.locator('#sheet').waitFor({ state: 'visible' });
  for (const k of ['2', '5', '0', '0']) await page.click(`#keys button >> text="${k}"`);
  assert.equal(await page.evaluate(() => ['tH', 'tM', 'tS'].map(id => document.getElementById(id).textContent).join(':')), '00:25:00');
  await page.click('#sheetOk');
  await page.locator('#sheet').waitFor({ state: 'hidden' });
  assert.equal(await time(page), '00:25:00');

  await page.reload();
  assert.equal(await time(page), '00:25:00');
  assert.deepEqual(errors, []);
});

test('a countdown runs, pauses, resumes, runs out and resets', async t => {
  const { page, errors } = await open(t);
  await page.click('#presets .bub >> text="01:00"');
  await page.click('#go');
  assert.equal(await text(page, '#go'), 'Pause');
  assert.ok(await page.isEnabled('#reset'));
  assert.equal(await text(page, '#sub'), 'remaining of 00:01:00');

  await run(page, 10_000);
  await waitForTime(page, '00:00:50');
  await page.click('#go');
  assert.equal(await text(page, '#go'), 'Resume');
  await run(page, 30_000);
  assert.equal(await time(page), '00:00:50');

  await page.click('#go');
  assert.equal(await text(page, '#go'), 'Pause');
  await run(page, 49_000);
  await waitForTime(page, '00:00:01');
  await run(page, 1_500);
  await waitForTime(page, '00:00:00');
  assert.equal(await text(page, '#go'), 'Start again');
  assert.equal(await text(page, '#sub'), "time's up · 00:01:00");
  assert.equal(await text(page, '#said'), "Time's up");
  assert.ok(await page.evaluate(() => document.getElementById('clock').classList.contains('done')));

  await page.click('#reset');
  assert.equal(await time(page), '00:01:00');
  assert.equal(await text(page, '#go'), 'Start');
  assert.ok(await page.isDisabled('#reset'));
  assert.deepEqual(errors, []);
});

test('a countdown carries on across a reload', async t => {
  const { page, errors } = await open(t);
  await page.click('#presets .bub >> text="05:00"');
  await page.click('#go');
  await run(page, 20_000);
  await waitForTime(page, '00:04:40');
  await page.reload();
  await run(page, 10_000);
  await waitForTime(page, '00:04:30');
  assert.equal(await text(page, '#go'), 'Pause');
  assert.deepEqual(errors, []);
});

test('Count-up, chosen in the settings, counts up from zero with no saved times', async t => {
  const { page, errors } = await open(t);
  await page.click('#menuBtn');
  await page.locator('#settings').waitFor({ state: 'visible' });
  assert.match(await text(page, '#appVersion'), /^\d+\.\d+\.\d+$/);
  await page.click('[data-setting="mode"] [data-value="up"]');
  await page.keyboard.press('Escape');
  await page.locator('#settings').waitFor({ state: 'hidden' });

  assert.equal(await time(page), '00:00:00');
  assert.equal(await text(page, '#sub'), 'counts up from zero');
  assert.ok(await page.locator('#presets').isHidden());
  await page.click('#go');
  await run(page, 75_000);
  await waitForTime(page, '00:01:15');
  assert.equal(await text(page, '#sub'), 'counting up');
  assert.deepEqual(errors, []);
});

test('the privacy policy and the not-found page are served', async t => {
  const { page, errors } = await open(t);
  await page.goto(server.url + 'privacy');
  assert.match(await text(page, 'h1'), /privacy/i);
  const res = await page.goto(server.url + 'no-such-page');
  assert.equal(res.status(), 404);
  assert.deepEqual(errors, []);
});
