# T-478 Downloads: "Delete automatically" deletes (feedback task G9)

Status: implemented, checked on the build machine, **not device tested**.

## Goal

`docs/redesign/FEEDBACK-2.md`, task G9 (approved by the maintainer). Register B-610 to B-614.

## Cause

`DownloadManager.getCurrentDownloads` holds only unfinished downloads. The check filtered it for finished ones, so nothing was ever removed (also in `dev`). Confirmed with the real engine: the new tests fail with the old `DownloadStore.kt`.

## The rule

From the text of the setting ("unused downloads are deleted after the chosen time; used means the day you last played it") and the old code:

- "Used" is the last play (`used_<id>`, written at most once per hour).
- Never played: counts from the first check that sees the finished download (as the old code intended).
- Never from before the download finished (engine's update time).
- Removed only when more than the chosen days have passed. Stored key `auto_days`, choices 0/14/30/90 and default 0 unchanged. No new text.
- Nothing is removed: value not 14/30/90; device clock before 2025; time of completion in the future; while something plays; download not finished; no files in the active profile's folder; another kept download has the same address. A time of use that is missing, before 2025 or in the future is set to now.
- Runs after the engine has read its downloads and after a choice in the settings, in the background, one run at a time.
- A download without an engine entry is removed only if it is a single file (parts of HLS/DASH could stay behind).
- The entry goes only when the files are gone.

## Other places using the current downloads

| Place | Finding |
|---|---|
| Automatic deletion | broken, fixed |
| Delete by hand (`removeId`) | finished ones counted as unknown, so the playlist was removed before the engine read it: HLS segments stayed (seen in the test, 128 KB). Fixed |
| After a start (`loaded`) | finished ones were never read; one missing in the app's own list stayed invisible and unplayable. Now taken over from the index when its files are there |
| Play without internet (`localUrlFor`) | the first lookup never matches; the app's own list behind it works. Unchanged |
| Moving the storage place, retry, list rows | need unfinished ones only; correct |

## Known, not changed

The engine's index is one database for all profiles while each profile has its own folder (present in `dev`). The automatic deletion therefore only touches downloads with files in the active folder. The setting and the times of use are shared by the profiles.

## Checks

- `DownloadAutoDeleteLogicTest` (rules).
- `docs/redesign/tools/DownloadCleanupTest.kt.txt`: real Media3 engine on Robolectric with a local server and invented data; runs through `shots.sh '*DownloadCleanupTest'`. 7 tests pass; 4 of the first 5 fail with the old store.
- The rest: see the report of the session.

## Open

Real device, real provider, SD card, the download service on Fire TV: not tested.
