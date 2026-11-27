# Hourglass Timer

A timer you can watch run out. The seconds fall as sand through an hourglass, and the minutes and hours are boxes round it, emptied as they pass. It is a sibling of [Time Alive](https://github.com/a-horde-o-bees/time-alive) and draws its picture by the same rules.

This is the first version: a web app that times while its screen is on. It is not deployed anywhere yet.

## The view

- **The time** is at the top, centred over the picture, as hours, minutes and seconds.
- **The glass** is the seconds of the minute in progress. A square of sand falls each second, and the glass turns over when the minute ends.
- **The rings** are minutes and, when the timer is an hour or longer, hours. A countdown's boxes start full and drain as their minute or hour passes; counting up, they start empty and fill. The one in progress is in the now colour.

## Using it

Set a time in any of three ways: press a saved time, press + or − above and below the hours, minutes or seconds (hold to keep going), or tap the time itself and type it on the number pad. Then press Start. Start becomes Pause, then Resume. Reset is always beside it and is greyed out when there is nothing to reset. While a countdown runs, + and − still work, and change what is left.

When the time runs out the digits turn to the now colour, a sound plays and the phone vibrates if it can. Start again runs the same timer once more.

Saved times are bubbles in one row; swipe it sideways for the rest. They are always in order of length. The last bubble is Edit: the bubbles then wrap so all can be seen, each gets an × to remove it, and + Add opens the number pad to type a new one.

Settings are in the ⋯ menu, in this order: timer (Countdown or Count-up), appearance (Auto, Light or Dark), colour (the now colour, one of eight), sound, typeface, motion, and Reset to Defaults. Reset to Defaults returns every setting to a fresh install's; the saved times and the time loaded are kept.

## Design notes

**The units are bucketed as in Time Alive.** The glass tracks seconds and resets each minute; minutes and hours are rings round it. The other way to draw a timer, one glass that holds the whole time, was mocked up and dropped: on a two-hour timer a square would fall every two minutes, and the picture would sit still. The rings already show how much is left, so the glass can keep moving.

**The proportions are Time Alive's.** The hours ring has twenty-four places and the minutes ring sixty, with the same sizes, spacing and frame labels as Time Alive's hourglass display, so the two apps read as one family and evoke a clock.

**The hours ring is only there when there are hours.** For a timer under an hour the minutes take the outer ring and the glass grows into the room that leaves, so the part that matters is larger.

**A countdown's boxes end at the top, like a kitchen timer.** A 25-minute timer fills the last 25 places of the ring and finishes at twelve o'clock. Places the timer does not use are not drawn at all: the length of the arc is then the length of the timer. Ghost boxes in the unused places were mocked up and dropped, because a ghost and a box not yet reached looked alike.

**The odd parts go first, as the digits do.** A timer of 01:30:20 counts off its 20 seconds, then its 30 minutes, then its hour. A ring holds the unit in progress and the whole ones still to come, so that timer shows two hour boxes: the part hour under way and one full hour. A part unit is drawn as an ordinary one already under way: the twenty odd seconds are a sixty-second glass with twenty left in the top.

**Counting up is the Timer setting's other choice.** It runs from zero with no end and no alarm, like a stopwatch. With nothing to set, the + and − buttons are not shown. There is no length to cut up, so every place on the ring is shown and the boxes start at the top. The hours ring appears once an hour has passed, and the count stops at twenty-four hours, where the ring is full.

**The time is centred, with + and − on each unit.** The buttons sit above and below the unit they change, which is where a hand goes to set a time that is not in the saved list. Tapping the digits opens a number pad whose digits fill in from the right, as on Android's own timer: 2, 5, 0, 0 is 25:00.

**The text under the time has no unit words.** While a countdown runs it reads "remaining of 00:25:00", in the format the time was entered in.

**Reset keeps its place.** It is always to the right of Start and is disabled when there is nothing to reset. A button that appeared only once a count had begun would arrive under a thumb that had just pressed Start.

**Saved times stay in order of length.** They cannot be dragged about, so there is no long press. Adding one is its own action: it opens the number pad and neither reads nor changes the timer on screen.

**The count is kept as a moment, not a number.** What is stored is when the clock started and how long it had already run. A count therefore carries on correctly after the page has been closed or the phone has slept, and one that ran out in the meantime is shown as finished.

**The screen is kept on while a count runs.** A timer is no use once the screen has gone dark. A browser only grants this to a page in view, so it is asked for again whenever the page comes back.

**Grey, with one colour; nine typefaces.** These are Time Alive's: eight now colours in spectrum order, each with a light and a dark version, red by default; and three type families in three styles.

**The kind of timer decides how boxes show time passing; there is no Shapes setting.** A countdown drains: time ahead is full, the box in progress empties, time passed is empty, so what is left on screen is what is left of the timer. Counting up fills, the reverse, so what is on screen is what has been counted. Time Alive's third look, crossing boxes off, is left out here. The first version offered all three as a setting, as Time Alive does, with crossing off the default.

## What this version cannot do

- **It cannot ring on a locked phone.** A web page cannot wake a sleeping phone or sound an alarm from the background. That needs the Android package, which is planned.
- **It may end silently after being reopened.** A browser only lets a page make sound once it has been touched. A count that was already running when the page opened plays its sound if the page is touched before the end, and not otherwise.
- **The icons are placeholders.** They are Time Alive's, copied here until this app has its own.

## How it's built

A single static page with no build step and no dependencies at runtime.

| Path | Purpose |
|---|---|
| `public/index.html` | The whole app: page, styles and script |
| `public/sw.js` | Offline support: the app is cached and served cache-first, refreshed in the background |
| `public/manifest.webmanifest` | Lets the app be installed to a home screen |
| `public/privacy.html` | The privacy policy |
| `public/fonts/` | The typefaces, served with the app (SIL Open Font License, see `fonts/OFL.txt`) |
| `public/icons/` | Placeholder icons |
| `wrangler.toml` | Cloudflare Workers config: the files in `public/` are served as they are |

The drawing code for the sand, the glass, the rings and the three shapes is Time Alive's (`public/index.html` there), copied in. If the hourglass changes there, it should change here.

**Run locally:** `npm install`, then `npm run dev` (http://localhost:8787).

**Deploying** is not set up yet. It will follow Time Alive: a Cloudflare Worker connected to this repo, so that a push to `main` goes live.

## Planned

- **An Android package on Google Play,** built the way Time Alive's is, with its release pipeline.
- **An alarm that rings on a locked phone,** which needs native code in that package.
- **Home-screen widgets.**
- **A tip jar** through Google Play's billing, unlocking nothing, with no outside donation links and no paid extras.
