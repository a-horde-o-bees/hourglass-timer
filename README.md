# Hourglass Timer

A timer you can watch run out. The seconds fall as sand through an hourglass, and the minutes and hours are boxes round it, emptied as they pass. It is a sibling of [Time Alive](https://github.com/a-horde-o-bees/time-alive) and draws its picture by the same rules.

**Live:** https://hourglasstimer.ahordeobees.com

It is a web app, and an Android package round it for Google Play that adds what a web page cannot do: a home-screen widget, and an alarm that rings when the time is up with the phone locked. The Android package has been built and checked in a simulated Android; it has not yet run on a phone.

## The view

- **The time** is at the top, centred over the picture, as hours, minutes and seconds.
- **The glass** is the seconds of the minute in progress. A square of sand falls each second, and the glass turns over when the minute ends.
- **The rings** are minutes and, when the timer is an hour or longer, hours. The boxes run clockwise from the top. A countdown's boxes start full and are taken away anticlockwise, so the last one left is at the top; counting up, they start empty and fill clockwise. The one in progress is in the now colour. The places a countdown does not use are marked with a small dot each, so the ring is always whole.

## Using it

Set a time in any of three ways: press a saved time, press + or − above and below the hours, minutes or seconds (hold to keep going), or tap the time itself and type it on the number pad. Then press Start. Start becomes Pause, then Resume. Reset is always beside it and is greyed out when there is nothing to reset. While a countdown runs, + and − still work, and change what is left.

When the time runs out the digits turn to the now colour, and three things happen, each with its own switch under Alarm in the settings, all on to begin with. **Blink:** for a second every ring on show is full of boxes in the now colour, and the fallen sand with them; for the next everything is as the countdown left it; and so on until Reset or Start again. **Vibrate:** the phone buzzes, if it can. **Sound:** a sound plays. Start again runs the same timer once more.

Saved times are bubbles in one row; swipe it sideways for the rest. A fresh install has four: one, five and fifteen minutes, and an hour. When there are more than fit, an arrow at an end of the row says there are more that way; the arrows are signs, not buttons. They are always in order of length. The last bubble is Edit: the bubbles then wrap so all can be seen, each gets an × to remove it, and + Add opens the number pad to type a new one.

Settings are in the ⋯ menu, in this order: timer (Countdown or Count-up), appearance (Auto, Light or Dark), colour (the now colour, one of eight), alarm (switches for Blink, Vibrate and Sound), typeface, motion, and Reset to Defaults. Reset to Defaults returns every setting to a fresh install's; the saved times and the time loaded are kept.

## Design notes

**The units are bucketed as in Time Alive.** The glass tracks seconds and resets each minute; minutes and hours are rings round it. The other way to draw a timer, one glass that holds the whole time, was mocked up and dropped: on a two-hour timer a square would fall every two minutes, and the picture would sit still. The rings already show how much is left, so the glass can keep moving.

**The icon is the hourglass.** It is the glass with its sand, five squares across instead of nine, drawn by the same rules as the glass in the app, with the square about to fall in the now colour. It was Time Alive's icon first; that app took a grid of crossed-off boxes when this one was made, since an hourglass says timer.

**The proportions are Time Alive's.** The hours ring has twenty-four places and the minutes ring sixty, with the same sizes and spacing as Time Alive's hourglass display, so the two apps read as one family and evoke a clock.

**One frame, the circle, with no labels.** The rings and the glass sit inside a single circle. The digits above already name the units, so the picture carries no words; Time Alive's label for its circle, Today, means nothing on a timer.

**Lines are thin and one weight per kind.** Boxes are outlined at 1.25 px and the circle at 1 px. The glass is 1 px too but dark, as the centre of the picture. The lines are not snapped to whole pixels, so the picture moves smoothly as it turns.

**The gap sets the size of the boxes.** On every screen the minutes' squares sit exactly 2 px apart at their nearest corners, and the squares are as large as that leaves. The hours' larger boxes keep their share of each place, never closer than 2 px. The sand is a dense pile, 1 px apart, and the glass is drawn round it.

**The hours ring is only there when there are hours.** For a timer under an hour the minutes take the outer ring and the glass grows into the room that leaves, so the part that matters is larger.

**The boxes run clockwise from the top, and a countdown takes them away anticlockwise.** A 25-minute timer fills the first 25 places of the ring, the way a clock's numbers run; the box furthest round goes first and the last one left is at twelve o'clock. Counting up adds them in the same direction they were laid out. (The first version ended the run at the top instead, so the boxes stretched back anticlockwise from twelve; it read as a ring wound the wrong way.) The length of the arc of boxes is the length of the timer.

**Blink, Vibrate and Sound are three switches.** They are not alternatives: a phone's own alarm has a sound and a vibration that are set separately, and the blink is a third thing. It was a Sound switch at first, and then a choice of Silent, Vibrate or Sound, which could not say "buzz and blink but no sound". All three are on to begin with. A save from when there was only the Sound switch keeps its choice for Sound and has the other two on, as it buzzed then whatever the switch said.

**The blink fills every ring.** Lit, each ring on show holds a full box in the now colour in every one of its places, used by the countdown or not, and the sixty squares of fallen sand are full too. Unlit, everything is as the countdown left it: emptied boxes, dots, hollow sand. It changes once a second, which is slow enough to be calm and far below the rate that can trouble people sensitive to flashing; with Motion set to Reduced it stays lit and does not blink.

**The places a countdown does not use are dots.** A short timer has one or two boxes, and on their own they floated above the glass with nothing to say they were part of a ring. A small faint dot in every unused place makes the ring whole. Two other ways were tried first. Ghost boxes, a faint outline in each unused place, were dropped because a drained box is also an empty outline and the two ran together. A track, a thin circle either side of each ring, was built and dropped because the extra lines and the room they needed made the glass smaller. A dot cannot be mistaken for a box and takes no room. Counting up shows every place as a box, so it has no dots.

**The odd parts go first, as the digits do.** A timer of 01:30:20 counts off its 20 seconds, then its 30 minutes, then its hour. A ring holds the unit in progress and the whole ones still to come, so that timer shows two hour boxes: the part hour under way and one full hour. A part unit is drawn as an ordinary one already under way: the twenty odd seconds are a sixty-second glass with twenty left in the top.

**Counting up is the Timer setting's other choice.** It runs from zero with no end and no alarm, like a stopwatch. With nothing to set, the + and − buttons are not shown. There is no length to cut up, so every place on the ring is shown and the boxes fill clockwise from the top. The hours ring appears once an hour has passed, and the count stops at twenty-four hours, where the ring is full.

**The time is centred, with + and − on each unit.** The buttons sit above and below the unit they change, which is where a hand goes to set a time that is not in the saved list. Tapping the digits opens a number pad whose digits fill in from the right, as on Android's own timer: 2, 5, 0, 0 is 25:00.

**The text under the time has no unit words.** While a countdown runs it reads "remaining of 00:25:00", in the format the time was entered in.

**Reset keeps its place.** It is always to the right of Start and is disabled when there is nothing to reset. A button that appeared only once a count had begun would arrive under a thumb that had just pressed Start.

**The menu and the saved times share one height.** Every control in the menu and every saved-time bubble is 38 px tall, and the colours are one row of swatches in a group, so the menu is 376 px wide. The + and − buttons are smaller and Start and Reset larger on purpose: + and − sit on the digits, and Start is the one control used every time.

**Saved times stay in order of length.** They cannot be dragged about, so there is no long press. Adding one is its own action: it opens the number pad and neither reads nor changes the timer on screen.

**The count is kept as a moment, not a number.** What is stored is when the clock started and how long it had already run. A count therefore carries on correctly after the page has been closed or the phone has slept, and one that ran out in the meantime is shown as finished.

**The screen is kept on while a count runs.** A timer is no use once the screen has gone dark. A browser only grants this to a page in view, so it is asked for again whenever the page comes back.

**Grey, with one colour; nine typefaces.** These are Time Alive's: eight now colours in spectrum order, each with a light and a dark version, red by default; and three type families in three styles.

**The kind of timer decides how boxes show time passing; there is no Shapes setting.** A countdown drains: time ahead is full, the box in progress empties, time passed is empty, so what is left on screen is what is left of the timer. Counting up fills, the reverse, so what is on screen is what has been counted. Time Alive's third look, crossing boxes off, is left out here. The first version offered all three as a setting, as Time Alive does, with crossing off the default.

## The Android app

The package for Google Play is the web app shown full-screen, plus native code for two things. The detail is in [`packaging/android-twa/README.md`](packaging/android-twa/README.md).

- **A widget,** which can be placed as many times as wanted, each holding one saved time. It shows the rings with the time large in the middle. The mark in its bottom left corner starts the countdown, pauses it and carries on; the one in the bottom right resets it; nothing else on it answers a touch, so it is not set off by accident. Each one's time, colour and alarm are set on a short screen when it is placed. (There was a second widget with the hourglass, and a ring of seconds on this one. Both were taken out: a home screen cannot keep pictures in step with the clock second by second. The Android README says more.)
- **An alarm at the end.** When a widget's countdown reaches zero, the phone shows a notification with Dismiss and Start again, locked or not. Each widget has the same three switches as the app, all on for a new widget: Blink (the widget's rings flash until it is started again or reset), Vibrate, and Sound (the phone's alarm tone). A countdown started in the app does the same: the page hands its end time to the native code, which sets the alarm.

## What it cannot do

- **In a browser, it cannot ring on a locked phone.** A web page cannot wake a sleeping phone or sound an alarm from the background. Only the Android app can, and only its native part.
- **In a browser, it may end silently after being reopened.** A browser only lets a page make sound once it has been touched. A count that was already running when the page opened plays its sound if the page is touched before the end, and not otherwise.
- **The widget and the app do not share timers.** A widget cannot read what the web app has saved, so a widget's countdown is its own and does not appear in the app, nor the app's in a widget.
- **This version's widget has not run on a phone yet.** Each version is checked in a simulated Android and a desktop browser before it goes out, and then tried on a phone from internal testing; what the phone showed has shaped it since (the sand and the seconds ring went that way).

## How it's built

A single static page with no build step and no dependencies at runtime.

| Path | Purpose |
|---|---|
| `public/index.html` | The whole app: page, styles and script |
| `public/sw.js` | Offline support. Opening the app asks the network first, so a deploy shows on the next launch; the saved copy answers when the network fails or takes over three seconds |
| `public/manifest.webmanifest` | Lets the app be installed to a home screen |
| `public/privacy.html` | The privacy policy |
| `public/fonts/` | The typefaces, served with the app (SIL Open Font License, see `fonts/OFL.txt`) |
| `public/icons/` | App icons, including a maskable one for Android, drawn by `packaging/store/make-icon.cjs` |
| `src/worker.js` | Serves `/.well-known/assetlinks.json` for the Play app; everything else is plain files |
| `wrangler.toml` | Cloudflare Worker config |
| `packaging/android-twa/` | Google Play packaging, the home-screen widgets and the alarm |
| `.github/workflows/android-release.yml` | Builds, signs and uploads the Android package to Play's internal testing track when it changes |
| `.github/workflows/play-listing.yml` | Sends the store listing's text and images to Google Play when they change |
| `.github/workflows/checks.yml` | Runs the tests, and fails if the version in the app's About section is not the Android package's or the Android project is out of step with its sources; on every push and pull request |
| `test/` | Browser tests: the app in headless Chrome, run with `npm test` |
| `packaging/store/` | The store listing: its text, screenshots and feature graphic, and the script that makes the images |

The drawing code for the sand, the glass, the rings and the three shapes, with its line weights and gaps, is Time Alive's (`public/index.html` there), copied in. If the hourglass changes there, it should change here.

## How a change reaches people

Work happens on a branch. Nothing reaches anyone until it is pushed to `main`, and one push to `main` is the whole release: each part of the project has its own route out, and the push starts whichever routes its files belong to.

| What changed | What runs | Where it ends up |
|---|---|---|
| The app itself (`public/`, the Worker) | Cloudflare builds and deploys the site | The live site, within a minute. The installed Android app is a shell round the site, so it picks the change up by itself, usually on its second opening, since the first still shows the saved copy |
| The store listing (`packaging/store/text/`, the screenshots, the banner's page and script, the icon) | `.github/workflows/play-listing.yml` | The app's page on Google Play |
| The Android package (`packaging/android-twa/`, READMEs aside): widgets, the alarm, launcher icon, splash colours, name | `.github/workflows/android-release.yml` checks the version is new, builds the bundle, signs it and uploads it | Play's internal testing track |

**The two Play routes are not open yet.** They need the app to exist in Play Console and three secrets in this repo, which are steps for the owner, listed in [`packaging/android-twa/README.md`](packaging/android-twa/README.md) under "Steps the owner does once". Until then both workflows run, do nothing, and say which secrets are missing.

**Whatever is on `main` is the version people should have.** A change to the Android package therefore goes to `main` with its version already raised, in the same push. If it does not, the release workflow fails and says so, instead of quietly leaving phones on the old package. A change to the app alone needs no version and no upload.

**The pipeline stops at internal testing. Moving a build further is done by hand in Play Console**, so each one can be tried on a phone first. The same bundle moves up; it is never rebuilt on the way.

1. **Internal testing.** Automatic, no review, on testers' phones within minutes.
2. **Closed testing.** Promoted by hand (Internal testing → Promote release). Google reviews each release. On a personal developer account opened after November 2023 this is also the gate to production: 12 testers must have been opted in continuously for 14 days before production access can be applied for. New releases do not restart that count; a tester leaving does.
3. **Production.** Open once Google has granted production access, which is applied for once for each app. Promoted by hand, and reviewed like any app update.

**`npm test`** opens the app in headless Chrome with its clock standing still until the test moves it on, and checks setting a time with a saved time, the + and − buttons and the number pad; a countdown that pauses, resumes, runs out and resets; a countdown carrying on across a reload; and counting up. It needs `npm install` first and a Chrome on the machine (Playwright's own, or Google Chrome); it downloads none. The **Tests** check runs it on every push and pull request.

**Before a merge**, the app is tested in a browser and the widgets and the alarm in a simulated Android (Robolectric), which builds them from their real layouts and lets a test see which alarms are set and which notifications are shown. Neither is a phone, so what was checked that way is said, and the phone is the last check.

**The version in the app's About section is the Android package's.** The app has no build step and cannot read the package's version, so it carries the number itself, and `.github/workflows/checks.yml` fails on any branch where the two differ. The release workflow runs the same check before it builds.

**After a merge**, the live site is checked for the change and the workflows for a green finish.

What is in the store listing, and what Play Console has to be told by hand, is in [`packaging/store/listing.md`](packaging/store/listing.md).

## Hosting

It runs on [Cloudflare Workers](https://developers.cloudflare.com/workers/static-assets/), the same setup as Time Alive. Static files are free and unlimited on the free plan; the Worker script only runs for the asset-links file. The Worker is connected to this repo, so a push to `main` updates the live site.

**The address** is `hourglasstimer.ahordeobees.com`, a Custom Domain named under `routes` in `wrangler.toml`; Cloudflare makes its DNS record and certificate when the Worker is deployed. It is the only address: the earlier ones, `hourglass-timer.a-horde-o-bees.workers.dev` and `hourglass-timer.ahordeobees.com`, were dropped when app addresses on ahordeobees.com lost their dashes (`workers_dev = false`; branch previews keep their own workers.dev addresses through `preview_urls = true`). See the top of [`packaging/android-twa/README.md`](packaging/android-twa/README.md).

**Run locally:** `npm install`, then `npm run dev` (http://localhost:8787).

**If a push doesn't deploy:** check that Cloudflare's GitHub app can see this repo. On GitHub, go to Settings → Applications → Installed GitHub Apps → Cloudflare Workers and Pages → Configure, and under Repository access include `hourglass-timer` or all repositories.

## Planned

- **A tip jar** through Google Play's billing, unlocking nothing, with no outside donation links and no paid extras.
