# Google Play listing

Everything the Play Console asks for when creating the listing. The images are generated from the app by `make-assets.cjs`, so rerun it whenever the app's look changes.

**The text and images below are sent to Play by a workflow** (`.github/workflows/play-listing.yml`) whenever they change on `main`, or when it is started by hand from the Actions tab. Play's copy is replaced by the repo's, so edit them here rather than in Play Console. Everything from Store settings down has to be entered in Play Console by hand; Google's API does not cover it. Until the repository secret `PLAY_SERVICE_ACCOUNT_JSON` is set, the workflow sends nothing and says so.

## Text

The words live in `text/`, one file per field, so there is one copy and the workflow can send it to Play:

| Field | Limit | File |
|---|---|---|
| App name | 30 | `text/title.txt` |
| Short description | 80 | `text/short-description.txt` |
| Full description | 4,000 | `text/full-description.txt` |

The full description says the timer rings when the time is up. That is what the Android package is built to do, and it has not yet been heard on a phone; check it there before the listing is published.

## Images

| Asset | Play's requirement | File |
|---|---|---|
| App icon | 512 × 512 PNG | `public/icons/icon-512.png`. **A placeholder: it is Time Alive's icon**, and has to be replaced before the listing is published |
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

## Data safety form

- Does the app collect or share any of the required user data types? **No.**
- The times and settings are stored only on the device and are never transmitted, so they do not count as collected.
- No data is shared with third parties. The app makes no requests to any other site.

## Permissions Play asks about

The package's manifest asks for these. The first needs a declaration in Play Console (Policy and programs → App content) before a release that carries it can be sent for review.

| Permission | Why the app has it | What Play Console wants |
|---|---|---|
| `USE_EXACT_ALARM` | To ring at the moment a countdown ends, with the phone asleep or the app closed. Android grants it without asking the user, and Play only allows it for apps whose main purpose needs it | The **Exact alarm** declaration. Choose the alarm, clock or timer purpose and give the text below. Android's own pages name alarm clocks and calendars as the apps that qualify; a timer is the same kind of app, but whether Play accepts it is Google's decision at review. If it is refused, the app has to change to the permission the user switches on themselves (`SCHEDULE_EXACT_ALARM`), which is a change to the package |
| `SCHEDULE_EXACT_ALARM`, on Android 12 only | The same, on the one Android version that has no `USE_EXACT_ALARM` | Covered by the same declaration |
| `POST_NOTIFICATIONS` | The alarm at the end is a notification with the alarm sound. Android 13 and later ask the user to allow notifications; the app asks when a widget's settings are saved, or the first time a countdown is started in the app | Nothing to declare |
| `RECEIVE_BOOT_COMPLETED` | To set a running countdown's alarm again after the phone restarts | Nothing to declare |
| `VIBRATE` | The alarm vibrates | Nothing to declare |

**Text for the exact alarm declaration:**

> Hourglass Timer is a countdown timer. Its core function is to alert the user at the exact moment the countdown they started reaches zero, from the app or from its home-screen widgets, including when the phone is locked or idle. It sets one alarm for the end of each running countdown, started by the user, and cancels it when the user pauses or resets the countdown. Exact alarms are used for nothing else.

The package does not ask to show a full-screen alert over the lock screen (`USE_FULL_SCREEN_INTENT`), so there is nothing to declare for that. The alarm is a sounding notification with Dismiss and Start again.

## Decided for later

- **Money:** a tip jar through Google Play's billing, unlocking nothing; no outside donation links and no paid extras. See "Planned" in the top-level README. When it is built, In-app purchases above becomes Yes.
