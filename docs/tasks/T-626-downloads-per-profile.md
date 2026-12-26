# T-626 Downloads belong to their profile

Finding S16-09 (`docs/audit/stage-16-playlists-downloads.md`); plan in `T-592-downloads-move-and-retry.md`. Approved by the maintainer
("downloads per profile").

## Goal
A download that is started now is listed, run, paused and deleted only in its profile. Nothing that exists today disappears or is deleted.

## Cause
The engine has one index for all profiles and one folder per profile. A request did not say whose it is.

## Change
- A new download gets the profile number at the end of the id the engine knows (`vod:<id>` + U+001F + `p<N>`). Everything else keeps the plain
  id: progress, the list of finished downloads (`done_list`, same format), `used_<id>`, history.
- Downloads of another profile are not listed, not counted, not shown in messages and not part of the automatic deletion.
- The engine runs in one folder, so unfinished downloads of other profiles are held when it starts: stop reason 2. In their own profile it is
  lifted. A pause of the user (reason 1) is never replaced.
- New file `DownloadOwnerLogic.kt`; `DownloadStore.kt`. No new text, no layout change.

## Decisions, and why
- **Downloads without a mark stay as before** (listed and run in every profile). Nothing stored says who started them. The plan's idea of
  guessing from the files in the folders would hide downloads on a guess.
- **Mark in the id, not the `owner_<id>` preference of the plan.** The plan left one limit open: the id comes from the title, so the same film in
  two profiles was one entry. With the mark it is two entries, and no stored set of owners has to be kept up to date.
- **Finished list and `used_<id>` keep the plain id**, so an older version still finds and plays finished downloads.

## Acceptance criteria
The steps under "Manual test steps" pass.

## Risks and limits
- Unfinished downloads from before the update are still shared between the profiles, until they are finished or deleted.
- A title that is already finished in another profile is downloaded again into the own folder (as before).
- Downgrade to an older version: a download held for another profile reads "Paused" there ("Continue" works). The older version does not
  recognise marked ids on the detail page, so an unfinished or finished new download can offer "Download" again; it stays in the list.
- Automatic deletion: `used_<id>` is still one value for all profiles (as before).
- Queued downloads still do not start by themselves after a start of the app (S16-02, not part of this task). That plan can now be done: the
  queue holds only the own and the old unmarked ones.
- **Open, needs a decision (S1-15 / P-6):** deleting a profile keeps its downloads, and the next new profile with the same number gets them,
  finished and unfinished, as it gets the finished ones today. Removing them deletes video files, so it needs a question on screen.

## Test results
- Gradle `testDebugUnitTest assembleDebug`: 4,564 tests, 0 failed, 3 skipped; debug build ok.
- Real Media3 engine (`shots.sh '*DownloadOwnerTest *DownloadMoveTest *DownloadCleanupTest'`): 6, 10 and 7 tests, 0 failed.
- JVM `DownloadOwnerLogicTest` (stored ids and the stored list of an existing user, holding, pause).
- Not run on a device. The download service itself does not run in the engine tests; they hand its intents to the engine.

## CHANGELOG
- Downloads belong to their profile: a download you start is listed, loaded, paused and deleted only in the profile that started it, and the
  same title can be downloaded in two profiles. Unfinished downloads from before the update stay visible in every profile (T-626, B-925 to
  B-927). Not device tested.

## Behaviour register
### B-925 A new download belongs to its profile (T-626)
- Expected: a waiting, running, paused or failed download is listed only in the profile that started it and loads only there. After switching back it is there again and goes on once a download is started or continued. A pause stays a pause. The same title can be downloaded in two profiles; deleting in one keeps the other.
- Marker: `DownloadOwnerLogic.engineId(id, Profiles.active)` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `holdOthers(m)` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Status: Media3 engine test and JVM `DownloadOwnerLogicTest`; **not device tested**

### B-926 Downloads from before the update stay where they were (T-626)
- Expected: finished downloads are in the profile that had them and play without internet. Unfinished ones without a mark are listed in every profile, as before. The stored list of finished downloads is unchanged.
- Marker: `fun visible(engineId: String, profile: Int): Boolean` in `app/src/main/java/com/ipvio/stream/DownloadOwnerLogic.kt`
- Status: Media3 engine test; **not device tested**

### B-927 Messages and automatic deletion see only the own downloads (T-626)
- Expected: no failure message, progress or menu state for a download of another profile; automatic deletion removes only downloads of the active profile's folder, also when another profile has the same title.
- Marker: `val index = readIndex(m).let { mine(it) }` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Status: **not device tested**

## Testing (for docs/TESTING.md)
| T626 | Downloads per profile: `DownloadOwnerLogicTest`; real engine `docs/redesign/tools/DownloadOwnerTest.kt.txt` through `shots.sh '*DownloadOwnerTest'`. Profile switch with a running service: device only, B-925 | exists; not device tested |

## Website
No page affected, unless a page says that all profiles see the same download list (**unverified**, `gh-pages` not read).

## Manual test steps
Fire TV with two profiles.
1. Before the update: in the main profile finish one download and leave one paused. Update. Main profile: both are there, the finished one plays
   without internet. Profile 2: the paused one is listed, the finished one is not.
2. Profile 2: download a movie, pause it. Switch to the main profile: it is not listed. Switch back: it is "Paused"; "Continue" goes on.
3. Profile 2: queue three episodes, switch to the main profile at once, start a download there: only that one loads. Switch back and continue
   one: the three load.
4. Download the same movie in both profiles, delete it in one: the other still plays without internet.
5. A child profile with PIN: it lists no download started elsewhere after the update.
