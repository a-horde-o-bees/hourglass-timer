# Google Play packaging (Trusted Web Activity)

The same approach as [Time Alive](https://github.com/a-horde-o-bees/time-alive/tree/main/packaging/android-twa), which this folder was copied from: a [Trusted Web Activity](https://developer.chrome.com/docs/android/trusted-web-activity) is Chrome showing the live site full-screen under a Play Store listing. Changes deployed to the Worker reach the app on its next launch, with no store review. On top of that the package carries native code for two home-screen widgets and for the alarm at the end of a countdown.

The app is served from `https://hourglasstimer.ahordeobees.com`, on the developer's own domain. It has moved twice, both times in December 2026 and before any public release: from its first address, `https://hourglass-timer.a-horde-o-bees.workers.dev`, to `https://hourglass-timer.ahordeobees.com`, and then to the undashed `https://hourglasstimer.ahordeobees.com`, since app addresses on ahordeobees.com have no dashes. Packages up to 1.0.5 open the workers.dev address, 1.0.6 opened `hourglass-timer.ahordeobees.com`, and later packages open `hourglasstimer.ahordeobees.com`. The workers.dev address still answers from the same Worker with the same files and asset-links file. `hourglass-timer.ahordeobees.com` was dropped, so packages that open it stop loading until they are updated from Play. The times and settings a user saves live in browser storage, which belongs to one address: anything saved at an earlier address does not appear at the new one, and has to be set again there.

**Where this stands.** The project builds (`./gradlew bundleRelease`), and the widgets, the settings screen, the alarm and the hand-off from the page have been checked in a simulated Android (Robolectric) and a desktop browser. Nothing here had run on a phone when this was written.

## Steps the owner does once

Nothing below can be done from the repo. Until the secrets in step 4 exist, both workflows do nothing and say so.

1. **Create the app in Play Console** (Create app; name Hourglass Timer; app, free). The package id is `io.github.ahordeobees.hourglasstimer`, set in `twa-manifest.json` and `wrangler.toml`, and is permanent once a package is uploaded. Fill in the store settings, the data safety form and the declarations from [`packaging/store/listing.md`](../store/listing.md), which includes the text for the exact alarm declaration.
2. **Upload the first package by hand,** to internal testing. Google's API refuses an app that has never had one. Build it as under "Build" below, with `android.keystore` and its password put back in this folder, or take the signed bundle from a run of the release workflow started by hand once the two keystore secrets are set (it stops before the upload if Play's secret is missing, so for this one build all three would have to be there; building locally is simpler).
3. **Give the service account access.** In Play Console → Users and permissions, open the service account already used for Time Alive (or invite a new one, see "The service account"), and under App permissions add Hourglass Timer with **Release apps to testing tracks** and **Manage store presence**. While the app is still a draft that has not passed its first review it also needs the account-level **Edit and delete draft apps**, or every listing change is refused with a bare permission error. The owner keeps that permission switched on, since each new app on the account starts as a draft.
4. **Add the three repository secrets,** under the repo's Settings → Secrets and variables → Actions. A personal GitHub account cannot share secrets between repos, so they are pasted in again here, with the same values as Time Alive's if the same key and service account are used:

   | Secret | Value |
   |---|---|
   | `ANDROID_KEYSTORE_BASE64` | `android.keystore` as base64 text (`base64 -w 0 android.keystore`) |
   | `ANDROID_KEYSTORE_PASSWORD` | The keystore password (the key password is the same) |
   | `PLAY_SERVICE_ACCOUNT_JSON` | The whole JSON key file of the service account |

5. **Add Play's signing fingerprint.** Google signs the app people install with a key of its own, different for each app, and the site has to name it or the installed app opens with an address bar. Once a package is on Play, start the Play store listing workflow by hand with **certs** ticked; its log prints the fingerprint. Put it first in `ANDROID_FINGERPRINTS` in `wrangler.toml`, before the upload key's, separated by a comma, and push to `main`. Do not copy it from Play Console by hand: on Time Alive the one copied that way was not the signing certificate. Allow up to an hour before testing, since Google's link service caches its answer; if the address bar is still there after that, clear Chrome's storage for the site.
6. **Try it on a phone,** from internal testing. What to look at is under "What only a phone can show".

## Build

The Android project Bubblewrap generates from `twa-manifest.json` is committed here (`app/`, the Gradle files), so a build is:

```bash
cd packaging/android-twa
bubblewrap update --skipVersionUpgrade   # only after editing twa-manifest.json
widget/apply.sh                          # always, after a fresh checkout or an update
bubblewrap build
```

`bubblewrap build` asks for the keystore password, or reads it from `BUBBLEWRAP_KEYSTORE_PASSWORD` and `BUBBLEWRAP_KEY_PASSWORD`. It writes `app-release-bundle.aab` (for Play) and `app-release-signed.apk` (for installing straight onto a phone); neither is committed. `./gradlew bundleRelease` builds the unsigned bundle without the key, which is what the release workflow does before signing it.

Tools: Node, JDK 17, the Android SDK and [Bubblewrap](https://github.com/GoogleChromeLabs/bubblewrap) (`npm i -g @bubblewrap/cli`). The app needs Android 7 or later (`minSdkVersion` 24), the lowest the Trusted Web Activity library supports.

For every later upload, raise `appVersionCode` by one in `twa-manifest.json` (Play rejects a repeated code), set `appVersion` to the version people see, put the same version in the About section of `public/index.html`, and run `bubblewrap update` and `widget/apply.sh` before building.

`bubblewrap update` reads the icons and the web manifest from the addresses in `twa-manifest.json`. Version 1.0.0 was generated in a cloud session that could not reach the live site, so those addresses were pointed at a local copy (`npx wrangler dev`) for the run and put back afterwards, with `manifest-checksum.txt` (the SHA-1 of `twa-manifest.json`) written by hand. Version 1.0.6 was generated the same way, because its new address did not answer yet; the `webManifestUrl` line in `app/build.gradle` was then set back by hand too, and the licence comment the newer Bubblewrap adds to `app/src/main/res/xml/shortcuts.xml` was left out. What else a cloud session needs is in Time Alive's copy of this README, under "Building in a Claude cloud session".

## Publishing from GitHub

The outline of the whole route, from a push to a phone, is in the top-level README under "How a change reaches people". This section is the detail of the Android part.

Web changes never need this: a push to `main` reaches the installed app through Cloudflare. A new upload to Play is only needed when the package itself changes, which means the widgets, the alarm, the name, icon, colours or splash screen, or the yearly rise in the Android version Play requires apps to target.

`.github/workflows/android-release.yml` does those uploads. It runs on a push to `main` that touches this folder (README changes aside), or by hand from the repo's Actions tab, where the track can be chosen. Each run:

1. Stops, with a warning naming them, if any of the three secrets is missing.
2. Checks that the project matches `twa-manifest.json` and `widget/`, and that the About section shows the package's version.
3. Reads the version code from the project and asks Play whether it already has it. If it does, a run started by a push fails and says the version was not raised, because a push that touches this folder is by definition a new package; a run started by hand just stops.
4. Otherwise builds the bundle with Gradle, signs it with the upload key and releases it to the internal testing track (or closed testing, `alpha`, when started by hand and chosen).
5. Keeps the signed bundle with the run for 30 days, in case the upload fails and it has to be uploaded by hand.

**Whatever is on `main` is the version people should have.** So any change to this folder goes to `main` together with a new version, in the same push. There is no separate step for shipping, and a push that forgets the version fails loudly instead of leaving phones on the old package. Internal testing has no review. Moving a release on to closed testing or production is done in Play Console, and Google reviews it there.

Until the app has passed its first review, the API only takes draft releases, so the workflow falls back to a draft and says so, and the release is rolled out in Play Console.

**The store listing** goes the same way. `.github/workflows/play-listing.yml` sends the name, descriptions, icon, feature graphic and screenshots in `packaging/store/` to Play whenever they change on `main`, replacing Play's copy. If the listing is refused, start it by hand with **probe** ticked: it saves nothing, then the text, then each set of images, each on its own, and reports which Play accepts.

Every run of the release workflow also compares the certificate Play signs the app with against the fingerprints the live site publishes, and warns if the site is missing it. Every run of either workflow prints what each Play track currently holds.

The publishing itself is `.github/scripts/play-publish.mjs`, a short script with no dependencies, so the Play credentials are never handed to third-party code.

### The service account

A robot Google account that may upload on the developer's behalf. Time Alive's can be used for this app as well; it only needs the app added to its permissions (step 3 above). To make a new one:

1. In [Google Cloud console](https://console.cloud.google.com), create a project, and enable the **Google Play Android Developer API** in it (APIs & Services → Library).
2. IAM & Admin → Service accounts → Create service account. It needs no roles in the Cloud project. Open it → Keys → Add key → Create new key → JSON. The file that downloads is the secret.
3. In Play Console → Users and permissions → Invite new users, enter the service account's email address, and give it the app permissions in step 3 above. Leave production off; promoting to production stays a decision made in Play Console.

## The signing key

`android.keystore` (alias `android`) is the **upload key**, the same one Time Alive is uploaded with. It is never committed (`.gitignore` excludes it); it and its password are kept privately by the developer and have to be put back in this folder to build.

Play App Signing, the default for new apps, means Google holds the key the installed app is really signed with, and the upload key only proves an upload comes from the developer. If it is lost or exposed, Play support can replace it ([Google's steps](https://support.google.com/googleplay/android-developer/answer/9842756)); the listing is not lost.

## Asset links

Chrome only hides the URL bar if the site publishes `/.well-known/assetlinks.json` naming the app. The Worker (`src/worker.js`) builds that file from two values in `wrangler.toml`:

```toml
[vars]
ANDROID_PACKAGE = "io.github.ahordeobees.hourglasstimer"
ANDROID_FINGERPRINTS = "AB:CD:...,EF:01:..."   # comma-separated SHA-256 fingerprints
```

**Only the upload key's fingerprint is there now.** It covers an APK installed straight onto a phone. Play's app-signing fingerprint, which covers the app people install from Play, does not exist until the app has been created in Play Console and given its first package; adding it is step 5 above. Until then an install from Play opens with a slim address bar across the top.

## Widgets

The package carries one widget, **Timer**. Each one placed holds one saved time. It is two cells by two at the least and can be stretched.

It shows the minutes as a ring, the hours as a ring outside it when the time is an hour or more, and the time large in the middle, with the length it was set to beneath once it is running ("of 25:00").

It follows the app's rules for a countdown: the boxes run clockwise from the top and are taken away anticlockwise, so the last one left is at the top; places the timer does not use are marked with a dot each (a little larger than the app's, to read at a widget's size); and a timer of 01:30:20 counts off its odd 20 seconds first.

**Using one.** The mark at the bottom left starts the countdown, pauses it and carries on; it shows which (play or pause). The mark at the bottom right resets it to its full time, running or not. Nothing else on the widget answers a touch. At first a touch anywhere started or paused it, and on a phone that was too easy to do by accident; each mark is a full-size touch target with its picture drawn small inside. When the countdown reaches zero the time turns to the now colour and stays there until the play mark starts it again, or it is reset. No touch opens the app.

**Settings.** Placing a widget opens a short screen, which comes back from the widget's edit button: a picture of the result, boxes for hours, minutes and seconds, the app's eight now colours in the same order with red as the default, three switches for what the end does (Blink, Vibrate and Sound, all on for a new widget), and Done. The boxes work as Time Alive's date boxes do: the number keyboard opens, typing a box's second digit moves on to the next, and backspace in an empty box goes back to the one before (`TimeBox.java`). A settings screen is an ordinary Android screen, so it can do whatever an app's screen can; only the widget itself is limited. A new widget starts at 05:00. Saving the settings resets the widget's countdown. The screen follows the phone's light or dark appearance, as the widget does.

**It is separate from the app.** The widget is native code, plain Java with no libraries, and cannot read anything the web app has saved (that lives in Chrome's storage). A widget's time and colour are therefore its own, and its countdown does not appear in the app.

**How it keeps time.** A widget is a still picture that the app redraws, and Android does not let one be redrawn every second. Two things move between redraws:

- The digits are a `Chronometer`, a view of Android's made for this, which counts down by the clock. It is always right and needs nothing from the package.
- The box of the minute in progress drains in six steps. Every ten seconds while a countdown runs, the package tells the widget which of six pictures to show. That is asked for with an exact alarm that does not wake the phone, so a widget on a sleeping phone costs nothing and is put right when the phone wakes. When a whole minute has passed the rings have changed, and the widget is redrawn. The alarm for the end is separate, and does wake the phone.

**Why there is no sand and no ring of seconds.** Up to version 1.0.4 there were two widgets. The Hourglass timer had the glass with its sand, and the Digital timer had a ring of seconds round the time: sixty pictures each, which the home screen showed one a second. A home screen steps through pictures by counting, one more each second from whenever it began. It does not look at the clock. So the pictures fell behind whenever the home screen stopped counting (another app in front, the screen off), their seconds began at a moment of their own, and on a phone they drifted visibly from the digits beside them. Version 1.0.4 put them back in step every ten seconds and rebuilt the widget each minute so that the counting began on a second; it was still noticeably off. Nothing a widget can show goes by the clock every second except text, so the seconds are now only the digits, and the Hourglass timer widget, which was nothing without its sand, is gone. A widget of that kind already on a home screen disappears when the app updates, and what was kept for it is cleared (`Timers.reconcile`).

The minute box's six steps exist once for each of the ring's sixty places (360 small pictures). Time Alive's widgets use one set and turn it to the right place; here that went wrong when two widgets were on screen at different minutes, because a turned picture's angle is shared between every widget showing it. The pictures and the layout are written by `widget/make-pictures.cjs` at build time, and are not committed.

## The alarm

The standard way for a timer on Android, in three parts.

1. **When a countdown starts,** `AlarmManager.setAlarmClock` is given the moment it ends. This is the call alarm clocks use: it fires at the exact time with the phone idle or in battery saver, and Android shows its alarm indicator in the status bar while it is pending. Pausing or resetting cancels it. The permission for it is `USE_EXACT_ALARM`, which Android grants by itself to apps whose purpose is alarms or timers (see `packaging/store/listing.md` for what Play asks); on Android 12, which has no such permission, it is `SCHEDULE_EXACT_ALARM`, granted by default there. If exact alarms are ever refused, the end is still scheduled, with a call that Android may delay by some minutes.
2. **When it fires,** `TimerReceiver` marks the countdown finished and posts a notification, "Time's up" with the timer's length, on a high-importance channel. It has two buttons, **Dismiss** and **Start again**, and removes itself after five minutes if left. There are four channels, one for each pairing of Sound and Vibrate (both, the sound alone, the buzz alone, neither), because Android fixes a channel's sound and vibration when the channel is made and an app cannot change them afterwards. The sound is the phone's alarm tone, played as an alarm (so at the alarm volume, which is separate from the ringer's, and treated as an alarm by Do Not Disturb), and it repeats until the notification is answered. Because channels belong to the user once created, each can be changed in the phone's settings, under the app's notifications. With Blink on, the widget flashes once the countdown is over: a picture of every ring full of boxes in the now colour is shown and taken away a second at a time by the home screen itself, until the widget is started again or reset. (Here the home screen's counting does no harm: a blink has nothing to be in step with.)
3. **After a restart of the phone,** or a change to its clock or time zone, the same receiver sets every running countdown's alarm again, since Android forgets alarms on a restart. A countdown that ran out while the phone was off is marked finished without sounding, as the moment has passed.

Android 13 and later only show notifications from an app the user has allowed. The settings screen asks when a widget is saved, and the hand-off below asks the first time a countdown is started in the app. If the user says no, the countdown still ends and the widget shows it, in silence.

There is no full-screen "time's up" page over the lock screen. That needs a further permission (`USE_FULL_SCREEN_INTENT`) with its own declaration to Play, and the notification does the job.

### A countdown started in the app

The app is a web page, and a page cannot set an alarm. So when the page is running inside this package and a countdown is started, carries on, or changes length, it opens a link only this package answers, `hourglasstimer://timer/set` with the end time, the length and whether Sound and Vibrate are on, and `HandoffActivity`, which shows nothing and closes at once, sets the same alarm. Pausing or resetting opens `hourglasstimer://timer/clear`. The notification for the app's countdown has Dismiss only, since native code cannot restart the page's timer.

The page knows it is inside the package because the package opened it (the first page's referrer is `android-app://` and the package id). In a browser, or installed from a browser, none of this runs. The code is one block in `public/index.html`, under "the Android app's alarm", with every step guarded so that a failure cannot stop the timer.

**This is the least certain part of the package.** It was checked in a desktop browser (the right links are produced, and none in an ordinary browser) and, separately, in a simulated Android (the links set and cancel the alarm). The two have never met on a phone. What could differ there: whether Chrome inside a Trusted Web Activity follows such a link without showing anything, whether the handing-over is visible as a flicker, and whether the app's own sound and the alarm both play when the app is open at the end.

## Files

`bubblewrap update` deletes and regenerates `app/`, so the native code lives in `widget/`, laid out like `app/src`, and `widget/apply.sh` copies it in. Both copies are committed, except the minute-box pictures and the widget's layout: `apply.sh` draws those with `make-pictures.cjs` before copying, and `.gitignore` leaves them out in both places. The release workflow, and the checks that run on every branch, refuse a project in which they differ. The manifest entries are in `widget/src/release/AndroidManifest.xml`, which Gradle merges into Bubblewrap's manifest for the release build.

| Path under `widget/` | Purpose |
|---|---|
| `src/main/java/.../timer/Timers.java` | What a countdown is and what is kept of it; start, pause, reset and finish; sets and cancels the alarm |
| `src/main/java/.../timer/TimerReceiver.java` | Receives touches on a widget's marks, the alarm at the end, the ten-second step, restarts and clock changes; posts the notification |
| `src/main/java/.../timer/TimerRenderer.java` | Draws the rings, following the web app's rules for a countdown |
| `src/main/java/.../timer/TimerWidget.java` | Builds a widget from its countdown. `DigitsTimerWidget` is the class Android knows the widget by; it keeps the name it had when there were two |
| `src/main/java/.../timer/TimerConfigActivity.java` | The settings screen shown when a widget is placed |
| `src/main/java/.../timer/TimeBox.java` | A box of that screen's time: on to the next at its second digit, back at backspace when empty |
| `src/main/java/.../timer/HandoffActivity.java` | Answers the page's links and sets or clears the app's alarm |
| `make-pictures.cjs` | Writes the minute-box pictures and the widget's layout |
| `apply.sh` | Runs `make-pictures.cjs`, then copies all of it into `app/`, clearing the last copy first |

The typeface for the digits is the app's default, Roboto, cut down to plain Latin at medium weight (`res/font/widget_digits.ttf`).

## What was checked, and what only a phone can show

**Checked in a simulated Android (Robolectric, with its native graphics),** which builds the widgets from their real layouts and lets a test read the alarms and notifications the code asks for: both widgets ready, running, paused and finished, at 25:00, 01:30:20 and 00:45, in light and dark; two widgets running at once; the settings screen typed into, a colour picked, saved and opened again; the alarm set for the right moment on start, cancelled on pause and reset, set again on resume; the notification's title, text, channel, alarm sound and buttons; Dismiss and Start again; sound switched off; the alarms set again after a restart; a clock change; a widget removed; the page's links setting and clearing the app's alarm; the notifications permission asked for.

**What only a phone can show:**

- Whether the alarm sounds, at what volume, and how it behaves on a locked phone and under Do Not Disturb. The simulation shows the notification was asked for, with the right settings; it makes no sound.
- Whether the minute box's ten-second steps arrive on time, and whether the two marks are easy to hit and the rest of the widget easy not to.
- Whether a widget's redraw keeps up on a phone that restricts apps in the background, as some makers' phones do.
- How the widgets look when stretched, and beside other widgets.
- The hand-off from the page, as said above.
- The size of the download. The 666 small pictures the widgets are made of add about two megabytes to the bundle.
