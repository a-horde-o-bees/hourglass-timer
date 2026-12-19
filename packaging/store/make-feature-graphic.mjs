// Draws feature-graphic.png, the banner at the top of the Play listing: feature-graphic.html with the title and short
// description from text/, beside the app's own picture of a running countdown in dark appearance. The Play listing
// workflow draws it before every send, so the banner always says what the listing's text says; nothing else keeps a
// copy of either. To see it:   node packaging/store/make-feature-graphic.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { serve, launch } from '../../test/browser.mjs';

const DIR = path.dirname(fileURLToPath(import.meta.url));
// A 55:00 countdown 8:52 in, drawn AT ms later: the minute in progress shows in the now colour on the left of the
// ring, and the square of sand in the now colour is in mid-fall between the neck and the pile
const NOW = new Date('2026-11-27T10:15:00Z'), AT = 1160;
const SAVED = { dur: 3300, countUp: false, colour: 'red', run: { up: false, total: 3300, base: 532000, since: +NOW, done: false } };

export async function makeFeatureGraphic(out = path.join(DIR, 'feature-graphic.png'), at = AT) {
  const text = name => fs.readFileSync(path.join(DIR, 'text', name), 'utf8').trim();
  const [title, tagline] = [text('title.txt'), text('short-description.txt')];
  const server = await serve(), browser = await launch();
  try {
    const app = await browser.newContext({ viewport: { width: 405, height: 720 }, deviceScaleFactor: 3, isMobile: true, hasTouch: true,
      colorScheme: 'dark', locale: 'en-US', timezoneId: 'UTC', serviceWorkers: 'block' });
    const page = await app.newPage();
    await page.addInitScript(saved => localStorage.setItem('hourglass-timer-v1', JSON.stringify(saved)), SAVED);
    await page.clock.install({ time: NOW });
    await page.goto(server.url);
    await page.evaluate(() => document.fonts.ready);
    await page.clock.pauseAt(new Date(+NOW + 1000));
    await page.clock.runFor(at - 1000);
    const picture = await page.locator('#cv').evaluate(cv => cv.toDataURL('image/png'));
    await app.close();

    const ctx = await browser.newContext({ viewport: { width: 1024, height: 500 }, deviceScaleFactor: 1 });
    const banner = await ctx.newPage();
    await banner.goto(pathToFileURL(path.join(DIR, 'feature-graphic.html')).href);
    await banner.evaluate(([title, tagline, src]) => new Promise(done => {
      document.querySelector('h1').textContent = title;
      document.querySelector('p').textContent = tagline;
      const img = document.getElementById('picture'); img.onload = done; img.src = src;
    }), [title, tagline, picture]);
    await banner.evaluate(() => document.fonts.ready);
    await banner.screenshot({ path: out });
    // what the banner shows, and whether the text fits in its height
    const shown = await banner.evaluate(() => { const t = document.querySelector('.text');
      return { title: t.querySelector('h1').textContent, tagline: t.querySelector('p').textContent, fits: t.scrollHeight <= t.clientHeight }; });
    await ctx.close();
    return shown;
  } finally {
    await browser.close();
    await server.close();
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const { title, tagline } = await makeFeatureGraphic();
  console.log(`Wrote feature-graphic.png: "${title}", "${tagline}".`);
}
