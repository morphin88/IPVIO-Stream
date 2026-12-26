# T-592 Downloads: moving, repeating and the start of the engine

Findings S16-01, S16-04, S16-05, S16-07, S16-08, S16-10 (`docs/audit/stage-16-playlists-downloads.md`). S16-02 and S16-09 are plans, see below.

## Goal
"Move and restart" never costs a download, whatever happens during the copy and also when the restart does not come. "Retry" keeps what is
there. The engine opens the folder of the right profile. Less work on the main thread at the start.

## Cause
- S16-01: the move ran in the scope of the page and closed the engine first. The list on the same page asked for it at once and opened a second
  one on the old folder, which was then deleted under it. That engine threw the moved files out of the index both folders share, and the next
  start deleted them. The restart was lost with the page.
- S16-04: the download service keeps its engine for the life of the process, also a closed one.
- Found while fixing: the engine marks a folder with an id file. When the app was once started without the storage card, the other place already
  has an empty folder with its own id. After a move that folder had two ids. Which one the engine opens depends on the order of the folder
  listing; with the wrong one it deletes every file.
- S16-10: `manager` used the active profile without `Profiles.init`.
- S16-07: "Retry" always removed the download first. S16-08: the message counted the chosen episodes, not the queued ones.
- S16-05: index, files and own list were read on the main thread, the own list once per download.

## Change
- `moveAndRestart` runs in the app's scope through `restoreRun` (T-560): one move or restore at a time, and the restart is asked for again when the
  app is back in front.
- `moveTo`: the engine is paused, not closed, and the copy starts only when it is idle. After the copy it waits while something plays and
  compares the old folder with its state before. Then the engine is closed and the new place stored in one step; only after that the old files go.
  From there on everybody gets an engine on the new folder. The kept engine of the service is dropped (`clearDownloadManagerHelpers`).
- When the move fails, the same engine goes on. When the new place could not be stored, the old files stay (before: not checked).
- During the move, add, pause, continue and delete go to the engine directly, so that the service cannot start it. Automatic deletion waits.
- `DownloadKeepLogic` (new, no Android imports): one folder id at the target (an empty foreign folder loses its id file, a foreign folder with
  downloads stops the move), the id is copied last and deleted first, which "Retry" keeps the part, the own list in one step.
- "Retry": single files go on where they stopped. HLS, DASH and "416" (the server refuses to go on there) start again as before.
- After the start the index and the files are read in the background and published once; changes that came in meanwhile win. The own list is
  written only when it differs.
- The message for several episodes counts the queued ones; with none, the reason stays.

Stored keys, formats, folder names and texts are the same.

## Affected files
`DownloadStore.kt`, `DownloadUi.kt`, `DownloadKeepLogic.kt` (new); tests `DownloadKeepLogicTest.kt`, `docs/redesign/tools/DownloadMoveTest.kt.txt` (new).
`VodDownloadService.kt` did not need a change.

## Acceptance criteria
Steps of B-872 pass.

## Risks and limits
- A film started during the copy delays the end of the move until it is closed; then the app restarts.
- Deleting a download during the copy can make the move fail with the known message; the old files of the others stay.
- If the target holds downloads under another folder id, the move is refused with "Moving failed" and no reason. Before, one of the two sets was
  lost. Way out: none in the app; a text for it needs a decision.
- A download added during the move waits after the restart until any download is started or continued (S16-02).
- A failure after the page was left is not shown, as before.
- If the server changed the file since the failure, "Retry" joins two versions. "Delete" and a new download help.
- The page "Downloads" can still wait for the file list of the cache when it is opened directly after the start.
- The copies are not written through to the storage before the old files are deleted: a power cut in these seconds can cost downloads
  (as before; a sync per file would close it, its cost on a USB stick is not measured).

## Plan: S16-02, queued downloads do not go on after a start (needs a decision)
- Cause: a `DownloadManager` starts paused; only the service resumes it, and nothing starts the service after a start of the app.
- Change: at the end of `publish`, when a download of this profile is queued and the app is in front, `DownloadService.start`.
- Files: `DownloadStore.kt`, engine test, B-601 step 3. Risk: medium. With one connection per login the download competes with the stream, and
  the index holds the queued ones of all profiles.
- Question: start at once, or wait while something plays? Recommendation: wait (pause the engine while `AppNav.playing`), and only after S16-09.

## Plan: S16-09, downloads of one profile in another (needs a decision, stored data)
- Cause: one index for all profiles, one folder per profile; a request does not say whose it is.
- Change: a new key per download, `owner_<id>` in `ipvio_vod`, written in `enqueue`. An addition, so older versions ignore it and the request itself
  (its data is the title) stays as it is. The list, `hasAny`, "Retry" and the start after S16-02 use only the own ones; foreign queued ones are not run:
  the engine can only be told so by a stop reason, which is stored, so a second reason value ("other profile") is needed and lifted in their profile.
- Existing ones without a mark: finished by their files in the folder of the profile (as today), the others by files in one of the folders, else
  shown everywhere as today.
- Open: the id comes from the title, not from the profile. The same film in two profiles is one entry in the index; a mark cannot separate them.
  A clean separation needs one index (database) per profile and a move of the old entries.
- Risk: medium. Tests: engine test with two profiles. Recommendation: do the mark, leave the shared id as a known limit.

## Test results
Verified in the cloud session:
- Gradle `testDebugUnitTest assembleDebug`: 4,342 tests, 0 failed; debug build ok.
- Real Media3 engine (`shots.sh '*DownloadMoveTest *DownloadCleanupTest'`, last run): `DownloadMoveTest` 10 of 10, `DownloadCleanupTest` 7 of 7.
- The six engine tests that also compile against the old code all failed there. S16-01: after a move without a restart, a new download and a new
  start, 0 of 419,692,544 bytes were left; with the change all of them.
- behaviour-check (2,056 markers, 0 missing; the markers of B-872 are not in the register yet), protected-check against `origin/dev`, ui-check,
  focus-check and untranslated-check clean. They ran before the last edits, which touched only the engine test and this file.

Not verified:
- Nothing ran on a device: storage card or USB stick, Home key, the real restart, the service started again by the system, a pulled stick.
- No time was measured for the start (S16-05).
- No pictures were drawn of the changed page. In `DownloadUi.kt` no layout, text or focus code changed, only the state behind the move button.
- english-check was not run. The final diff had no second review.
- No test covers a new place that cannot be stored, a retry after 416, or a download deleted during the copy.

Known unstable test: `DownloadCleanupTest.aDownloadWithoutFilesInThisFolderStays` failed in one of four runs with the change. Repeated 12 times in one
class it failed once, as the first test on a fresh database. Likely cause, from the Media3 source: the test opens an index of its own while the
engine still creates the table, and the table is created twice. The 6 repeats that waited for the engine first all passed, but none of them was
the first test, so this is not proven. The test file was not changed.

**Resolved at the merge:** the cause is confirmed. In Media3 1.11.1 each `DefaultDownloadIndex` checks the table version on its own and then drops and
creates the table, so on a new database the engine's late setup removed the row the test had written. `DownloadCleanupTest` now waits for
`DownloadManager.isInitialized` before it uses its own index; no assertion changed. Single test on 20 fresh databases each: old 2 failures, new 0.
`DownloadMoveTest` 10 of 10 and `DownloadCleanupTest` 7 of 7 after the merge. `DownloadMoveTest` now asserts the English toast text (english-check).

## Texts for the shared files

### CHANGELOG.md
- Downloads: "Move and restart" no longer costs downloads when you leave the page or press Home during the copy. The move goes on, the restart follows when the app is back in front, and the app uses the new place at once. After a failed move downloads work again without closing the app (T-592, B-872). Not device tested.
- Downloads: a move to a place that already has a download folder of its own no longer deletes files. An empty one is taken over; one with other downloads stops the move, and both stay as they are (T-592, B-872). Not device tested.
- Downloads: "Retry" on a single file goes on where it stopped instead of starting from zero (T-592, B-872). Not device tested.
- Downloads: "Pick episodes" and "Pick season" count only the episodes that were queued. When none was, the reason stays on screen (T-592, B-872).
- Downloads: when the system restarts a download by itself, it uses the folder of the active profile (T-592, B-872). Not device tested.
- Start: the stored downloads are read in the background and their list is written only when it has changed (T-592, B-872). Time not measured.

### docs/BEHAVIOUR-REGISTER.md
### B-872 Moving, repeating and starting downloads keeps every file (T-592)

- Expected: "Move and restart" goes on when the page is left or Home is pressed, and the restart comes at the latest when the app is back in front. A film started meanwhile plays to its end first. The old files go only after the new place is stored. After a failed move all downloads are at the old place and new ones work at once. A target with other downloads stops the move. "Retry" on a single file goes on where it stopped; HLS and DASH start again. "Pick episodes" and "Pick season" count the queued episodes; with none the reason stays.
- Marker: `suspend fun moveAndRestart(c: Context, base: File): String?` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `if (!DownloadKeepLogic.prepareTarget(from, to)) return failed()` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `withContext(Dispatchers.Main) { DownloadService.clearDownloadManagerHelpers() }` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `if (DownloadKeepLogic.keepsPart(request.uri.toString(), failedCode[id])) { add(); return }` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `if (queued > 0) announceQueued(c, queued)` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Test steps (**not device tested**, Fire TV with a USB stick): 1. Two finished downloads, Settings > Downloads, choose the stick, "Move and restart", go back at once: the app restarts by itself; both play without internet. 2. The same back to the internal storage, press Home during the copy, open the app after some minutes: it restarts; both play. Start a new download, close the app, open it: all three are there. 3. Pull the stick during a move to it: the message appears (when the page is open), the downloads play, a new one loads. 4. Switch the network off at 50 % of a movie until it says "Failed", network on, "Retry": it goes on at about 50 %. 5. Start the app once without the stick while the downloads are on it, plug it in, restart, move to the internal storage: all are there.
- Status: moves, retry and profile folder played with the Media3 engine on the build machine (`docs/redesign/tools/DownloadMoveTest.kt.txt`); not device tested. JVM `DownloadKeepLogicTest`.

### docs/TESTING.md
| T472 | Downloads keep their files (T-592): `DownloadKeepLogicTest` (folder ids at the target, order of the copy, change during the copy, which retry keeps the part, own list in one step). Real engine: `docs/redesign/tools/DownloadMoveTest.kt.txt` through `shots.sh '*DownloadMoveTest'` (move without a restart, page left, failed move, retry, profile folder, list after a start). Storage card, Home key and restart: device only, steps in B-872 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-592 (B-872, TESTING T472): moving downloads belongs to the app and never deletes under an open engine; one folder id at the target; "Retry" keeps the part; reading after the start in the background. Plans in the task file, need a decision: S16-02 (queue goes on after a start) and S16-09 (downloads per profile).

## Status
Done in code, not device tested. Work stopped on the maintainer's order; a contributor takes over. Branch `audit/night-2026-12-24-t592`, not merged; the
texts above are not in the shared files yet. S16-02 and S16-09 wait for a decision.
