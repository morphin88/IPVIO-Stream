# T-613 Queued downloads go on after a start of the app

Finding S16-02 (`docs/audit/stage-16-playlists-downloads.md`). Approved by the maintainer in the coordinator session.

## Goal
Queued and interrupted downloads load again after a restart of the app (also after a profile switch or an update), as B-601 promises.

## Cause
A Media3 `DownloadManager` starts paused. Only `DownloadService.onCreate` resumes it, and nothing started the service until the user
started, paused or continued a download. The rows stood at "Waiting".

## Change
- `DownloadStore.publish` (the engine has read its list): when a listed download waits, the download service is started
  (`DownloadService.start`). New file `DownloadResumeLogic.kt` holds the two decisions.
- `MainActivity` (late start work) also asks the store once, so the engine starts when the sidebar is never shown (Simple Mode).
- No new text, no layout change, no stored format change, no new permission.

## Decisions, and why
- **Waits while something plays.** The audit left this open. Many logins allow one connection only, so a download that starts by itself
  could break the stream. It starts within 2 s after the playback has ended. A playback that begins after the download has already
  started does not stop it, as before.
- **Only with the app in front.** Android forbids starting the service from the background and would end the app. It looks again every
  2 s; `runCatching` around the start.
- **Paused downloads do not count**, so a list with only paused ones starts no service. Held ones of this profile (T-626) do count.
- **Wi-Fi only:** the service is started, the engine itself holds the downloads back until the network fits.

## Acceptance criteria
The steps under "Manual test steps" pass.

## Risks and limits
- Old downloads without a profile mark (T-626) now load by themselves in whichever profile is opened, into that profile's folder, as they
  did before as soon as any download was touched.
- While it waits for the end of a playback the list says "Waiting" without a reason.
- Android 14 and newer limit `dataSync` services (6 hours a day on Android 15). The service is started only with the app in front, which
  resets that limit. **Unverified on a device.**
- Not looked at: Android starting the sticky service again by itself in the background (existing Media3 behaviour).

## Test results
- Gradle `testDebugUnitTest assembleDebug`: 4,608 tests, 0 failed, 3 skipped; debug build ok.
- Real Media3 engine and real download service (`shots.sh '*DownloadResumeTest *DownloadOwnerTest *DownloadMoveTest *DownloadCleanupTest'`):
  all passed (7, 6, 10, 7). Without the new start, 5 of the 7 `DownloadResumeTest` tests fail.
- `behaviour-check.sh` (2,164 markers, 0 missing), `untranslated-check.py` (0 findings); `protected-check.sh` and `english-check.sh` against the base
  commit: no findings.
- Not run on a device. Robolectric does not enforce Android's limits on foreground services.

## CHANGELOG
- Queued and interrupted downloads go on again after the app is restarted, after a profile switch and after an update; before, they stayed at
  "Waiting". They wait while something is playing, paused downloads stay paused, and "Wi-Fi only" still applies (T-613, B-933, B-934). Not
  device tested.

## Behaviour register
B-601: its sentence "Queued downloads still go on after a restart of the app" is now true through B-933.

### B-933 Waiting downloads go on after a start of the app (T-613)
- Expected: queued and interrupted downloads of the active profile (and old ones without a mark) load again after a restart, a profile switch or an update, without a press, also in Simple Mode. With "Wi-Fi only" they load once there is Wi-Fi. Paused ones stay paused. Downloads of another profile do not start.
- Marker: `resumeQueued(c, m)` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `runCatching { DownloadStore.hasAny(ctx) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Status: Media3 engine test and JVM `DownloadResumeLogicTest`; **not device tested**

### B-934 The automatic start waits and never crashes (T-613)
- Expected: nothing starts by itself while something plays; it starts after the playback has ended. The service is started only with the app in front; a refusal of Android is logged and does not end the app.
- Marker: `DownloadResumeLogic.mayStart(Reminders.foreground, AppNav.playing, held)` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Status: Media3 engine test and JVM; **not device tested**

## Testing (for docs/TESTING.md)
| T613 | Queue goes on after a start: `DownloadResumeLogicTest`; real engine and service `docs/redesign/tools/DownloadResumeTest.kt.txt` through `shots.sh '*DownloadResumeTest'`. Android's service limits: device only, B-934 | exists; not device tested |

## Website
No page affected: it repairs behaviour that was promised, no new or changed message or operation. Whether a problem page describes "stuck at
Waiting" is **unverified** (`gh-pages` not read).

## Manual test steps
Fire TV.
1. Queue three episodes, force stop the app, open it: within a few seconds the first one loads, with the notification.
2. The same, but pause one before closing: it stays "Paused", the others load.
3. "Wi-Fi only" on, on a phone with mobile data: restart, nothing loads; switch Wi-Fi on: it loads.
4. With autostart into live TV (or open a channel at once): nothing loads while watching; leave the player: it loads.
5. Queue in profile 2, switch to the main profile: it does not load there; switch back: it loads.
6. Press Home right after opening the app: the app does not crash; on return the downloads load.
7. Android 14 or newer phone: steps 1 and 6 again.
