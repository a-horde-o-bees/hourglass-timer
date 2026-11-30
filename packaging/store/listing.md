# Google Play listing

Everything the Play Console asks for when creating the listing. The images are generated from the app by `make-assets.cjs`, so rerun it whenever the app's look changes.

**The text and images below are sent to Play by a workflow** (`.github/workflows/play-listing.yml`) whenever they change on `main`, or when it is started by hand from the Actions tab. Play's copy is replaced by the repo's, so edit them here rather than in Play Console. Everything from Store settings down is entered in Play Console by hand. Google's API could set the contact details and the Data safety answers, but the workflow does not, and it cannot set the category, tags or the other declarations at all. Until the repository secret `PLAY_SERVICE_ACCOUNT_JSON` is set, the workflow sends nothing and says so.

## Text

The words live in `text/`, one file per field, so there is one copy and the workflow can send it to Play:

| Field | Limit | File |
|---|---|---|
| App name | 30 | `text/title.txt` |
| Short description | 80 | `text/short-description.txt` |
| Full description | 4,000 | `text/full-description.txt` |

The full description says the timer blinks, vibrates or rings when the time is up, whichever is switched on. That is what the Android package is built to do, and it has not yet been heard on a phone; check it there before the listing is published.

## Images

| Asset | Play's requirement | File |
|---|---|---|
| App icon | 512 × 512 PNG | `public/icons/icon-512.png`, drawn by `make-icon.cjs` |
| Feature graphic | 1024 × 500 PNG or JPEG | `feature-graphic.png` |
| Phone screenshots | 2 to 8, 9:16, at least 1080 px on the short side | The five in `screenshots/` (1080 × 1920): a 25-minute countdown ready, the same running, and a timer of an hour and a half with its hours ring, in light appearance; then counting up and the saved times being edited, in dark. All in the default colour |

The screenshots show the app. None shows a home-screen widget, because a widget can only be photographed on a phone; add one or two from a phone once the package is installed.

## Store settings

| Field | Value |
|---|---|
| Category | Tools |
| Privacy policy | https://hourglass-timer.a-horde-o-bees.workers.dev/privacy |
| Ads | No |
| In-app purchases | No |
| Target audience | 13–15, 16–17 and 18+. The app is safe for children but not designed for them, and ticking any group under 13 would put it under Play's Families Policy |
| Tags | Not chosen. They are picked in Play Console from Play's fixed list (Grow users → Store presence → Store settings); the workflow cannot set them |
| Contact email | Set in Play Console. Play shows it publicly on the listing. |

The answers to the other tasks and declarations Play Console asks for (app access, content rating, government, financial features, health, advertising ID, news and the rest) are in `play-console-setup.md`.

## Data safety form

- Does the app collect or share any of the required user data types? **No.**
- The times and settings are stored only on the device and are never transmitted, so they do not count as collected.
- No data is shared with third parties. The app makes no requests to any other site. Cloudflare, which serves the app's files, receives the device's IP address when it downloads or updates them, as the privacy policy says; the developer does not log or use it.
- The package allows Android's backup (`allowBackup`), so the widgets' saved state can be backed up to the user's Google account. That backup is end-to-end encrypted and the developer cannot read it.

## Permissions Play asks about

The package's manifest asks for these. The first needs a declaration in Play Console (Policy → App content) before a release that carries it can be sent for review.

| Permission | Why the app has it | What Play Console wants |
|---|---|---|
| `USE_EXACT_ALARM` | To ring at the moment a countdown ends, with the phone asleep or the app closed. Android grants it without asking the user, and Play only allows it for apps whose main purpose needs it | The **Exact alarm** declaration. Choose the alarm, clock or timer purpose and give the text below. Play's policy, effective 29 October 2026, names alarm and timer apps and calendar apps as the ones that qualify, and asks that the core function be clearly described in the store description. Whether this app is accepted is still Google's decision at review. If it is refused, the app has to change to the permission the user switches on themselves (`SCHEDULE_EXACT_ALARM`), which is a change to the package |
| `SCHEDULE_EXACT_ALARM`, on Android 12 only | The same, on the one Android version that has no `USE_EXACT_ALARM` | Covered by the same declaration |
| `POST_NOTIFICATIONS` | The alarm at the end is a notification with the alarm sound. Android 13 and later ask the user to allow notifications; the app asks when a widget's settings are saved, or the first time a countdown is started in the app | Nothing to declare |
| `RECEIVE_BOOT_COMPLETED` | To set a running countdown's alarm again after the phone restarts | Nothing to declare |
| `VIBRATE` | The alarm vibrates, when Vibrate is switched on | Nothing to declare |

**Text for the exact alarm declaration:**

> Hourglass Timer is a countdown timer. Its core function is to alert the user at the exact moment a countdown they started reaches zero, from the app or its home-screen widget, including when the phone is locked or idle. It sets one alarm clock for the end of each running countdown and cancels it when the user pauses or resets. While a widget countdown is running it also uses a non-waking exact alarm to keep the widget's display in step. Nothing else uses exact alarms.

The earlier text ended "Exact alarms are used for nothing else", which was untrue: the widget's ten-second redraw (`TimerReceiver.scheduleTick`) uses an exact alarm too. The text above says so. The other way out, making the redraw inexact, is a change to the package; see `play-console-setup.md`.

The package does not ask to show a full-screen alert over the lock screen (`USE_FULL_SCREEN_INTENT`), so there is nothing to declare for that. The alarm is a sounding notification with Dismiss and Start again.

## Decided for later

- **Money:** a tip jar through Google Play's billing, unlocking nothing; no outside donation links and no paid extras. See "Planned" in the top-level README. When it is built, In-app purchases above becomes Yes.
