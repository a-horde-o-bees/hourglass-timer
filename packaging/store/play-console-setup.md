# Play Console setup

What to answer in each task under Play Console's Dashboard → "Set up your app", and the declarations on Policy → App content, to take Hourglass Timer to closed testing. Written 30 November 2026.

Where the app stands: version 1.0.5 (code 6) is on the internal testing track. The store listing's text and images are sent to Play by the listing workflow (see `listing.md`); nothing in the listing needs typing unless the workflow has not run yet.

The answers were checked against the package (the built bundle, its merged manifest and the Java code) and the web app in `public/`. The question wording was gathered without access to Google's own help pages, which could not be reached at the time (see "What could not be checked"). Where Play Console says something different, Play Console is right; note the difference here.

## Rules for the session doing this

This file is meant to be followed in a session in the Claude desktop app, with a browser pane the owner signs into.

- The owner signs in to Play Console themselves in the browser. Never ask for, type or store credentials.
- First open the Time Alive app in Play Console (Policy → App content, and its Dashboard) and record each declaration's question wording, options and saved answer in the "As seen in Play Console" field below. That is the source of truth for wording.
- For each of this app's tasks: show the owner the question, the proposed answer and the reason, and save only after they say yes. Where the console asks something not covered here, stop and ask.
- The owner types the public contact email (support@ahordeobees.com) and the content rating (IARC) email themselves.
- Never press Send for review, Promote, Start rollout or anything else that publishes without the owner saying so at that moment. Automation ends at internal testing; closed testing and beyond are the owner's steps, done with them watching.
- After each task, tick it off here with the date and note any wording that differed; fix `listing.md` where it differs too. Commit those notes on the working branch. Push to main only when the owner says merge.

## Confidence marks

Each task says how sure its wording is:

| Mark | Meaning |
|---|---|
| G | Read on a Google page (developer.android.com) |
| Gx | From a Google help page, seen only as a search-engine excerpt, not opened |
| 2H | Second-hand: other developers' notes from September to November 2026 |
| M | From memory; not checked |

The answers themselves come from the package and the code, and are firmer than the wording.

## Before starting

- **Target API level: fine.** The package targets API 36 (`app/build.gradle` and the merged manifest). Since 31 August 2026 new apps and updates must target 36 or higher. (G)
- **Android developer verification.** Google says a package name is registered to the account automatically when the app is created in Play Console, and an account already verified for Play needs no new identity step. (G) Check the Android developer verification page in Play Console (or the Home page) shows `io.github.ahordeobees.hourglasstimer` as registered. The package has been installed outside Play, signed with the upload key, so Play may ask for proof that the account holds that key. Google's help reportedly says packages not registered by 30 September 2026 are removed (Gx), and one developer's notes say an unregistered package blocks review (2H).

## What the package does, for reference

Observed in the built bundle (`android-twa/app/build/outputs/bundle/release/app-release.aab`, code 6) and its merged manifest:

- **Permissions:** `USE_EXACT_ALARM`; `SCHEDULE_EXACT_ALARM` (Android 12 only); `POST_NOTIFICATIONS`; `VIBRATE`; `RECEIVE_BOOT_COMPLETED`; and androidx's own signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. No `AD_ID`, no `USE_FULL_SCREEN_INTENT`, no foreground service (Bubblewrap's DelegationService is disabled, as notifications delegation is off).
- **Dependencies:** only `androidbrowserhelper`. No ads, analytics or Play services libraries.
- **Storage:** the web app keeps saved times and settings in the browser's localStorage; the widgets' and the app's alarm state is in the package's SharedPreferences. Nothing is sent anywhere.
- **Network:** the service worker fetches only the app's own files from its own site. The only other address is the link to the source code on GitHub, opened when the user taps it. Cloudflare, which serves the files, receives the device's IP address when it downloads or updates them, as `public/privacy.html` says. No Workers logging is configured in `wrangler.toml`, and static files are served without running the Worker.
- **Backup:** `android:allowBackup="true"`, so Android may back up the package's SharedPreferences to the user's Google account. That backup is end-to-end encrypted on current Android and cannot be read by the developer.
- **Alarms:** the end of a countdown is an alarm clock (`AlarmManager.setAlarmClock`, `Timers.java`). While a widget countdown runs, `TimerReceiver.scheduleTick` also sets a non-waking exact alarm (`setExact` with `ELAPSED_REALTIME`) every ten seconds to keep the widget's picture in step.

## The tasks

Tasks are in the order the Dashboard is remembered to show them (M): privacy policy, app access, ads, content rating, target audience, data safety, government apps, financial features, health, category and contact details, store listing. Advertising ID, news, COVID-19 and the exact alarm declaration are on Policy → App content. Google's help now calls the page "Policy > App content" (Gx).

### Privacy policy

| | |
|---|---|
| Where | Policy → App content → Privacy policy |
| Question | Privacy policy URL |
| Answer | `https://hourglass-timer.ahordeobees.com/privacy` |
| Reason | The page is `public/privacy.html`. Open it on the phone first to see it loads |
| Confidence | Gx / M |
| As seen in Play Console | |
| Done (date) | |

### App access

| | |
|---|---|
| Where | Policy → App content → App access |
| Question | Whether any part of the app is restricted by login or other access |
| Answer | All functionality is available without special access |
| Reason | No accounts, no login, no paywall anywhere in the web app or the package |
| Confidence | 2H, Gx |
| As seen in Play Console | |
| Done (date) | |

### Ads

| | |
|---|---|
| Where | Policy → App content → Ads |
| Question | Does your app contain ads? |
| Answer | No, my app does not contain ads |
| Reason | No ads SDK; the only library is androidbrowserhelper |
| Confidence | 2H |
| As seen in Play Console | |
| Done (date) | |

### Content rating

| | |
|---|---|
| Where | Policy → App content → Content rating |
| First screen | An email address for the rating bodies (not shown publicly; the owner types it) and a category |
| Category | All Other App Types. One developer's notes (October 2026) say this replaced the old "Utility, Productivity" label |
| Online content: "Does the app feature or promote content that isn't part of the initial app download, but can be accessed from the app?" | No (see "Open decisions") |
| The rest: violence, sexual content, language, drugs, gambling or crude humour; users interacting or sharing content; age-restricted products; sharing the user's location; cash rewards, gift cards or NFTs; ads; buying digital goods | No to each |
| Reason | A timer: no networking between users, no location, no purchases, nothing depicted |
| Expected rating | Everyone, PEGI 3, USK 0, IARC 3+ (Brazil's ClassInd can differ) |
| Confidence | 2H for the category and the online content wording; the other questions' wording is not known |
| As seen in Play Console | |
| Done (date) | |

When the tip jar is built, "buying digital goods" becomes Yes and the questionnaire has to be answered again; IARC asks for that whenever an update changes the answers. (G)

### Target audience and content

| | |
|---|---|
| Where | Policy → App content → Target audience and content |
| Age groups | Tick 13–15, 16–17 and 18 and over. Leave 5 and under, 6–8 and 9–12 unticked |
| Follow-up, asked when no group under 13 is ticked: whether the app could unintentionally appeal to children | No |
| Reason | A plain tool, not designed for children; ticking a group under 13 puts it under the Families Policy |
| Confidence | M for wording; the rules below are G |
| As seen in Play Console | |
| Done (date) | |

Restrict Minor Access is required only for age-restricted categories such as dating and gambling, and only works with 18 and over as the sole group; it does not apply here. Play's Age Signals API is offered, not required. (G)

### Data safety

| | |
|---|---|
| Where | Policy → App content → Data safety |
| Step 1 | Overview: read and go on |
| Step 2: Does your app collect or share any of the required user data types? | No. With No, the questions on encryption in transit and on data types are skipped |
| Account creation, if asked | My app does not allow users to create an account. No deletion link is needed |
| Independent security review | Leave unticked; it is optional |
| Step 3 | Preview and submit |
| Reason | Google counts data as collected when it is sent off the device; data only processed on the device, or sent end-to-end encrypted, is not declared (Gx). Times and settings stay on the device; nothing is sent anywhere |
| Confidence | M for the flow; Gx for the definitions |
| As seen in Play Console | |
| Done (date) | |

Two things that are not covered by any Google text found: Cloudflare receiving the IP address when files are downloaded, and Android's backup with `allowBackup="true"`. See "Open decisions".

### Government apps

| | |
|---|---|
| Where | Policy → App content → Government apps |
| Answer | No |
| Reason | Not made by or for a government |
| Confidence | Gx |
| As seen in Play Console | |
| Done (date) | |

### Financial features

| | |
|---|---|
| Where | Policy → App content → Financial features |
| Answer | My app doesn't provide any financial features (one developer's notes show it as "None of these") |
| Reason | None. Every app on any track, closed testing included, has to complete this form |
| Confidence | Gx, 2H |
| As seen in Play Console | |
| Done (date) | |

### Health

| | |
|---|---|
| Where | Policy → App content → Health apps |
| Answer | My app doesn't provide any health features (also seen as "My app does not have any health features" or "No") |
| Reason | None. Apps with no health features have to complete the form too |
| Confidence | Gx, 2H |
| As seen in Play Console | |
| Done (date) | |

### Advertising ID

| | |
|---|---|
| Where | Policy → App content → Advertising ID |
| Question | Does your app use advertising ID? |
| Answer | No |
| Reason | `com.google.android.gms.permission.AD_ID` is in neither the merged release manifest nor the built bundle; no Play services ads library. Answering Yes would block releases without that permission |
| Confidence | Gx, 2H for wording; the answer was observed |
| As seen in Play Console | |
| Done (date) | |

### News apps

| | |
|---|---|
| Where | Policy → App content → News apps |
| Answer | No |
| Reason | Not a news or magazine app, by category or by name |
| Confidence | Gx, 2H |
| As seen in Play Console | |
| Done (date) | |

### COVID-19 contact tracing and status, if still listed

| | |
|---|---|
| Where | Policy → App content |
| Answer | No |
| Reason | Not such an app. Still listed in one developer's notes of September 2026 |
| Confidence | 2H |
| As seen in Play Console | |
| Done (date) | |

### Exact alarm declaration

| | |
|---|---|
| Where | Policy → App content, under Needs attention, since the release on internal testing carries `USE_EXACT_ALARM` |
| Policy | Play's policy, effective 29 October 2026, allows `USE_EXACT_ALARM` only where precisely timed actions are the app's core, user-facing function, "such as alarm/timer apps or calendar apps showing event notifications". Others use `SCHEDULE_EXACT_ALARM`. The policy also asks that the core function be clearly and prominently described in the Play description (Gx) |
| Question | Not known. Second-hand: the form asks for the core function, an explanation, and sometimes a short video (2H). One developer picked "Alarm clock" in November 2026 |
| Answer | Pick a timer option if there is one ("Timer", or "Alarm or timer"); otherwise "Alarm clock". Paste the text below. Have a screen recording ready of a widget countdown ringing with the phone locked, in case a video is asked for |
| Reason | The app's core function is to ring when a countdown the user started ends, with the phone asleep |
| Confidence | Gx for the policy; the form's questions, options and length limits are not known |
| As seen in Play Console | |
| Done (date) | |

**Text for the declaration** (the same in `listing.md`):

> Hourglass Timer is a countdown timer. Its core function is to alert the user at the exact moment a countdown they started reaches zero, from the app or its home-screen widget, including when the phone is locked or idle. It sets one alarm clock for the end of each running countdown and cancels it when the user pauses or resets. While a widget countdown is running it also uses a non-waking exact alarm to keep the widget's display in step. Nothing else uses exact alarms.

No other permission needs a declaration: there is no full-screen intent and no foreground service, and notifications, vibration and restart are not declared. (M)

### App category and contact details

| | |
|---|---|
| Where | The Dashboard task, or Grow users → Store presence → Store settings (path not checked) |
| App or game | App |
| Category | Tools |
| Tags | Optional, up to five from Play's list |
| Email | Required and shown publicly: support@ahordeobees.com. The owner types it |
| Phone, website | Optional. The website can be the app's address, `https://hourglass-timer.ahordeobees.com`, or its GitHub page |
| Reason | It is a utility |
| Confidence | M, 2H |
| As seen in Play Console | |
| Done (date) | |

### Store listing

| | |
|---|---|
| Where | Grow users → Store presence → Main store listing |
| Answer | Nothing to type if the listing workflow has run: title 16 of 30 characters, short description 42 of 80, full description 289 of 4,000, icon, feature graphic and six 1080 × 1920 screenshots. Check they are there; if not, the repository secret `PLAY_SERVICE_ACCOUNT_JSON` is not set or the workflow has not been run |
| Reason | The workflow replaces Play's copy with the repository's |
| Confidence | Observed in the repository; Play's copy not seen |
| As seen in Play Console | |
| Done (date) | |

## As seen for Time Alive, 30 November 2026

The owner read out Time Alive's actioned declarations (Monitor and improve → Policy and programs → App content → Actioned). The console's own names and summaries:

| Declaration | Summary shown |
|---|---|
| App-level trader status and Terms of Service | Trader status does not apply to this app |
| Health apps | The app does not have any health features |
| Government apps | Not a government app |
| Advertising ID | The app doesn't use advertising ID |
| Financial features | My app doesn't provide any financial features |
| Data safety | App doesn't collect or share data; data isn't encrypted (the summary Play shows when nothing is collected) |
| Target audience and content | 13-15, 16-17, 18 and over |
| Content ratings | All ages (ClassInd), Everyone (ESRB), PEGI 3, USK all ages, 3+ elsewhere |
| Ads | The app doesn't contain ads |
| Sign in details | All functionality is available without special access |
| Privacy policy | The app's own /privacy page |

What this changes above: "App access" is called **Sign in details**; there is a declaration this file did not list, **App-level trader status and Terms of Service**, answered for this app the same way; News apps and COVID-19 were not in Time Alive's list, so they may not be asked. The menu path on a phone is Monitor and improve → Policy and programs → App content. Time Alive has no exact alarm declaration because its package does not ask for that permission.

## Open decisions for the owner

- **Exact alarm text.** The earlier text ended "Exact alarms are used for nothing else", which was untrue: the widget's ten-second redraw uses `setExact`. *Recommended:* paste the corrected text above. *Alternative:* change the redraw to an inexact alarm (`setWindow`) or a handler, which is a change to the package and needs a new version, after which the last two sentences of the text can go back to one.
- **Full description.** Rewritten by the owner on 7 December 2026 (`text/full-description.txt`). It opens by calling the app a countdown and count-up hourglass timer and says timers can blink, vibrate or use the device's alarm sound, which covers the exact alarm policy's request that the core function be clearly described. It reaches Play when the change is merged to main.
- **Content rating, online content.** *Recommended:* No. The package loads only the app's own interface from its own site; nothing further is downloaded or promoted, and there is nothing from users or other companies. *Cautious alternative:* Yes, then No to each follow-up about rated content, which should give the same rating.
- **Data safety.** *Recommended:* No to collecting or sharing. *If a reviewer pushes back*, about the IP address Cloudflare receives when files are downloaded or about backup: declare the least that is true, which is the IP address processed only to deliver the files (ephemeral, not linked to anyone, not shared), and keep "No" for everything else.
- **Widget screenshot.** Screenshot 2 shows the widgets drawn by their own code on a made-up home screen (see `listing.md`). Optional: replace it with a photograph from a phone with the widget running.

## After the setup tasks

These are the owner's steps, done with them watching. From memory (M) unless marked.

1. Test and release → Testing → Closed testing. Use the default track or create one, then Manage track.
2. Countries or regions: choose where testers are.
3. Testers: a list of email addresses or a Google Group, and a feedback address or URL for testers.
4. Create a release on the closed track by promoting 1.0.5 (code 6) from internal testing, or adding it from the library. Write release notes.
5. Publishing overview → Send for review. The owner presses it.
6. Once approved, share the opt-in link with testers.
7. A personal developer account needs at least 12 testers opted in for 14 days in a row before it can apply for production access. The application asks about tester feedback and changes made (2H, from a November 2026 application).

## What could not be checked

From this session, support.google.com, play.google.com and developers.google.com could not be reached. So none of these were read directly:

- Play Console Help on App content, Data safety, content ratings, target audience, the advertising ID, the permissions policy (including exact alarms), financial features, health apps, government apps and registering package names
- Play Console's "What's new" page
- the Google Play Developer API reference

Their content came only as search excerpts (Gx). Trust the console over this file wherever they differ.

## Sources read

- developer.android.com: target API level requirements; Schedule alarms; Build age-appropriate experiences on Google Play; Android developer verification, and its Play Console guide
- Other developers' notes on GitHub, September to November 2026 (2H): brevityA/CoreBuildsApps pull request 366 and `docs/PLAY-CONSOLE.md`; honestarcade/HonestSudoku issue 69; ideaconnect/clipra pull request 278; NickMonrad/kernel-ai-assistant issue 2126; zazochannel-art/Idle-Car-Empire pull request 163
- This repository: the built bundle and merged manifest under `android-twa/app/build/`, `android-twa/widget/`, `android-twa/twa-manifest.json`, `public/`, `wrangler.toml`, `text/`
