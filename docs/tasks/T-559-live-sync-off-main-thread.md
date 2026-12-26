# T-559 Live sync works off the main thread and never writes over newer data

Findings S3-13, S3-14 and S3-26 (`docs/audit/stage-3-stored-data.md`), and the open point of T-558: a live merge at the very moment of a
restore could write over the restored lists.

## Goal
The live sync costs the main thread as little as possible, writes only what is needed, and loses nothing: no change of the user, no news of
another device, no restored list.

## Cause
- **S3-13:** upload and merge read the lists, built and parsed all JSON and merged on the main thread, during playback up to once a minute.
  The downloaded files of other devices were parsed there too. For the order of the resume points each record was parsed again for every comparison.
- **S3-14:** the safety copy (all files of all profiles) was written before it was known whether the merge changes anything.
- **S3-26:** a file was noted as read before its merge. A failed safety copy, or leaving the app at that moment (the fetch is cancelled
  then), left its news out until some file changed again or the app was started anew.
- **Restore:** nothing kept a merge from writing a result worked out from the lists before the restore. An upload had the same gap with the
  bases: old bases next to restored lists count as "deleted by the user" on all devices.

## Change
- New `LiveMergeLogic` (no Android imports): the work between reading and writing. It gets a copy of the lists and says what to write. The
  merge rules in `LiveSyncLogic` are the same.
- `LiveSync`: reading, parsing, merging and building the live file run on a worker. The writing stays on the main thread, where all stores write
  too (checked: every caller, also the phone remote, private categories and Trakt). Right before writing, in the same step, the lists to be
  written are compared with the copy. If one changed, nothing is written and the merge is worked out again, up to three times; then the next
  fetch (one minute) does it.
- A list that only gets a new base needs no comparison: what the user changed since the copy differs from that base and counts as a change next time.
- Bases that say nothing new are not written again.
- The safety copy is written only when the merge changes a list, still before the writing. If it fails, nothing is written.
- `unmerged` stays set until a merge is done, so failed or cancelled merges are made up for with the next fetch, without a new download.
- `LiveMergeLogic.RestoreGate`: `Backup.restoreText` closes it from the safety copy to the last write. What the live sync worked out before or
  during a restore is thrown away; an upload is tried again after 3 s. Nobody waits for a whole restore, so the main thread is not held up.
- An upload clears the marks "changed" before it reads the lists, so a change in between asks for one more upload.

File names, keys, backup format, live file format (3) and base format are the same. Older app versions work with the same files.

## Affected files
`LiveSync.kt`, `Backup.kt` (the gate around the writing part, otherwise only indented), `LiveMergeLogic.kt` (new); test `LiveMergeLogicTest.kt`
(new). `LiveSyncLogic.kt` did not have to change.

## Risks and known limits
- Still on the main thread: comparing and storing the finished texts (in memory; Android writes the files in the background) and reloading the
  lists on screen after a merge that changed them.
- While another device plays, its resume point changes every minute. Such a merge does change a list, so the full copy is still written then.
- With a full storage the merge is tried again every minute instead of once.
- After a restore the lists in memory are the old ones until the app restarts (S3-10, T-560).

## Seen, not changed
- A category switched on later (for example "History and continue watching") is uploaded at once, but news that were already read are merged only
  when another device uploads again or after a restart.
- A live file that cannot be read (damaged, or a later format) is downloaded again every minute.
- The safety copy could hold only the two categories the live sync writes. No page restores it today (S3-25), so this was left.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,048 tests (11 new), 0 failed, 2 skipped; debug build ok.
- Old against new: the code before this change is kept in the test. 40 generated histories (once run with 150) of three devices with 60 steps
  each, with damaged values, and one case with full lists: same lists, bases and live files after every step.
- Several threads: 5 runs of 3,000 changes by the user next to merges and uploads, nothing lost. The same run without the comparison does lose
  changes, so the test finds the fault. 400 restores next to three merging threads: nothing written over a restored list.
- `LiveSync.kt` and `Backup.kt` themselves were run with real preference files and stores on Robolectric, in the throwaway copy of
  `docs/redesign/tools/shots.sh` (5 cases, not in the repository): merge into all stores with the safety copy of the state before; no new copy when
  nothing changes; favorites toggled during 40 merges; 15 restores during merges and uploads; a safety copy that fails and is made up for. All
  pass. In the first run the restore case failed because the test did not empty the stored bases between its rounds; corrected in the test.
- behaviour-check (1,904 markers), protected-check, ui-check, focus-check, untranslated-check and english-check clean.
- Not run: device, Google Drive (the network part, and that leaving the app during a fetch is made up for, are only read in the code), two
  devices, an older app version next to this one. No time measured. No composables changed, so no pictures.

## Texts for the shared files

### CHANGELOG.md
- Live sync: comparing and merging favorites and history no longer runs on the main thread, where it could hold up playback and operation for a moment (T-559, B-839). Not measured on a device.
- Live sync: the safety copy before an automatic merge is only written when the merge changes something (T-559, B-839). Not device tested.
- Live sync: changes of another device are no longer left out when the merge was interrupted, for example by leaving the app (T-559, B-839). Not device tested.
- Live sync: a merge that runs while a backup is restored can no longer write over the restored lists (T-559, B-839). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-839 Live sync works on a copy of the lists off the main thread and loses no change (T-559)

- Expected: favorites, watch list, favorite categories, recently watched, continue watching and episode progress are merged between devices as before. The work runs in the background; only the finished lists are stored on the main thread, and only when the user has not changed them since they were read (otherwise the merge is worked out again). Nothing the user changes meanwhile is lost. The safety copy is written only before a merge that changes a list. News of another device stay marked until they are merged, also when the app is left or the copy fails. Nothing worked out before or during a restore is written over the restored lists.
- Marker: `if (cats(c) != r.cats || !LiveMergeLogic.unchanged(r.plan, r.copy) { Profiles.sp(c, it).all }) return@write` in `app/src/main/java/com/ipvio/stream/LiveSync.kt`
- Marker: `if (plan.writes.isNotEmpty()) saved = Backup.saveAutoSafety(c)` in `app/src/main/java/com/ipvio/stream/LiveSync.kt`
- Marker: `if (write(c, r)) { unmerged = false; return r.plan.writes.isNotEmpty() }` in `app/src/main/java/com/ipvio/stream/LiveSync.kt`
- Marker: `val text = withContext(Dispatchers.IO) { liveText(c) }` in `app/src/main/java/com/ipvio/stream/LiveSync.kt`
- Marker: `LiveMergeLogic.gate.restore {` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Test steps (**not device tested**): 1. Two devices A and B with the same Google account and playlist, live sync on. Add a favorite on A, remove another one: after one to two minutes B shows the same. 2. Play a movie on A for five minutes and meanwhile add and remove favorites on B: all of them stay, "Continue watching" on B shows the movie with the position of A; playback on A does not stutter. 3. Add a favorite on A, open the app on B and leave it with Home at once; open it again: within a minute the favorite is there. 4. Mark episodes as watched on A: the marks appear on B. 5. While A plays, restore a backup on B: after the restart B has the lists of the backup joined with those of A, and A has lost nothing. 6. One device with an older app version: the lists still go both ways.

### docs/TESTING.md
| T439 | Live sync on a copy of the lists (T-559): `LiveMergeLogicTest` (11: old and new code give the same lists, bases and live files for generated histories of three devices and for full lists; nothing written when nothing changed; a list changed meanwhile stops the writing; user, merge and restore in several threads, with the proof that the race finds the fault). Two devices: device only, steps in B-839 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-559 (B-839, TESTING T439): the live sync works on a copy of the lists off the main thread, writes the safety copy only when needed, makes up for interrupted merges and writes nothing over a running restore. Open: two devices with live sync.

## Status
Done in code, not device tested.
