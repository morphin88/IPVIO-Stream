# T-547 Stored lists survive a power cut, files of a deleted playlist go away

Findings S2-02, S2-05, S2-16, S2-25 (`docs/audit/stage-2-playlist-store.md`) and S10-05 (`docs/audit/stage-10-movies-series.md`).
Background: issue #367 (playlist gone after power off). The reporter gave no details, so this is a candidate, not a proven cause.

## Goal
A power cut during or shortly after a refresh leaves the old or the new list on the device, never none and never a part of one.
Deleting a playlist deletes all of its files.

## Cause (from the code, not reproduced on a device)
- The stored list, the whole list (`.m3u.gz`), the archive details (`.cu`), the home snapshot and the provider's series list were
  deleted first, then the temporary file was renamed. A cut in between left no file. Nothing was written through to the storage, so a
  cut soon after could also leave an empty file.
- `commitGz` deleted the raw file, the last other copy, even when the compressed copy was not in place.
- A finished raw list was renamed without a sync and is later trusted by its age.
- `pl_<key>.m3u.liveonly` was in no clean-up list; `smod_<key>.tsv` stayed after its playlist was deleted, and the dates of all
  playlists were read into one map, so a playlist that is not shown gave its date to a series of the same name.

## Change
- New `StoredFileLogic`: `write` (temporary file, close, sync, rename over the target) and `replace` for a file that is already
  written. The target is deleted only when the rename is refused and the new file is there. When the sync fails the old file stays.
- Used by `writeCache`, `commitGz`, the home snapshot (without sync), the three raw downloads, `Catchup.write`, `SeriesMod.save` and
  `ProviderInfo`. File names and formats are the same.
- `commitGz` deletes the raw file only when the compressed copy is in place; otherwise one line in the log, and the raw file stays.
- `cleanupStale` and `deleteFiles` know `.liveonly`; `deleteFiles` also deletes `smod_<key>.tsv`.
- `SeriesMod` reads the files of the shown playlists: the active one and all that are shown additionally. The active one is read last,
  so its date counts when two shown playlists have the same series name. While nothing is shown yet (start from the database) every
  file is read, as before.

Not touched: loading, locks, `apiOrList`, `apiInstead`.

## Affected files
`StoredFileLogic.kt` (new), `PlaylistStore.kt`, `Catchup.kt`, `ProviderInfo.kt`, `SeriesMod.kt`; tests `StoredFileLogicTest.kt`,
`SeriesModFilesTest.kt` (both new).

## Acceptance criteria
Steps of B-827 pass.

## Risks
- The sync waits for the storage. A load gets longer by the time the device needs to write the raw list, the stored list and the
  compressed list; **not measured on a device**. It runs on background threads only (all callers checked in the code).
- Storage that reports a write error at the sync: a download now ends with an error where it went on before. The old list stays.
- When the compressed copy cannot be stored, the raw file (up to about 200 MB) stays until the next load, at the latest until a start
  more than two days later. A reload within 12 hours then reads this file instead of downloading.
- Date files of playlists that were deleted before this change stay on the device. They are small and no longer read.
- A date request that still runs while its playlist is deleted can write its file again; it is not read either.

## Not done: plan for a size in `.info` (S2-05, format addition, needs approval)
- Cause: a finished raw list is accepted when it is younger than 12 hours and longer than 0 bytes. The sync closes the gap for new
  downloads, but nothing proves that the file is whole.
- Change: `LoadLogic.PartInfo` gets an optional field `n` (length in bytes), written after the download is complete and before the
  rename. `rawReusable`, `downloadStalker` and `downloadList` accept the raw file only when its length is the same. A missing field
  means an older version wrote the file: judged as today. Older versions ignore an unknown field (`PartInfo.decode` reads
  named fields only); a test should hold that.
- `downloadList` writes `.info` at the start of the download, for resuming. The length is added at the end, so `.info` is written twice.
- Files: `LoadLogic.kt`, `PlaylistStore.kt`, `LoadLogicTest`. Risk: low; a wrong length only costs one more download.
- Gain: the sync of the raw file could then go, which is the largest of the three writes and is deleted again after the parse.
- Recommendation: do it when the sync turns out to be noticeable on a Fire TV; otherwise the sync is enough.

## Test results
- The test for the replacement was first run against the old way (delete, then rename): 3 of 7 tests failed, among them "the file is
  missing for a moment". With the change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,792 tests (11 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,808 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check clean. english-check lists
  three lines: the error message in them is an existing text key, only the condition in front of it changed.
- Not run: device, a real power cut, the time the sync takes on slow storage. No JVM test covers the callers in `PlaylistStore`.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- Playlists: a power cut during or right after a refresh should no longer leave the app without its stored playlist. The new list is written completely before it takes the place of the old one. Storing a large list can take a little longer (T-547, B-827, possibly related to #367). Not tested with a real power cut.
- Playlists: deleting a playlist now also removes its stored series dates and the leftovers of a stopped load. "Last modified" uses only the dates of the playlists that are shown (T-547, B-827). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-827 A power cut leaves the old or the new stored list; a deleted playlist leaves no files (T-547, #367)

- Expected: the stored list, the whole list and the small files next to them are replaced in one step, after the new content is written through to the storage. After a power cut the app starts with the old or the new list, also without network. The downloaded raw file is deleted only when the compressed list is in place. Deleting a playlist deletes its series dates (`smod_<key>.tsv`) and the list kept aside during a load (`.liveonly`). "Last modified" uses the dates of all shown playlists and of no others.
- Marker: `if (sync) FileInputStream(tmp).use { it.fd.sync() }` in `app/src/main/java/com/ipvio/stream/StoredFileLogic.kt`
- Marker: `if (gzTmp.length() > 0 && StoredFileLogic.replace(gzTmp, gzFile(c, u))) { rawFile(c, u).delete(); infoFile(c, u).delete() }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `StoredFileLogic.write(cacheFile(c, url))` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `SeriesMod.delete(c, key(url))` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val keys = url?.let { PlaylistStore.key(it) }?.let { (also - it) + it }` in `app/src/main/java/com/ipvio/stream/SeriesMod.kt`
- Test steps (**not device tested**): 1. Large playlist: reload it, pull the plug while "Saving playlist" is shown or right after the list appears; start without network: the list is there. Repeat a few times. 2. Reload a large playlist on a Fire TV before and after the update and compare the time until the list appears. 3. Two Xtream playlists, both shown: Series > sort "Last modified" is right for the series of both. 4. Hide the second one: the order of the first stays right. 5. Delete a playlist (debug build, `run-as`): no `pl_<key>*` and no `smod_<key>.tsv` is left in `files`.

### docs/TESTING.md
| T427 | Stored files survive a power cut (T-547, #367): `StoredFileLogicTest` (the file is whole at every moment while it is replaced 3,000 times, a failed write keeps the old file, no new file keeps the old one, fallback when the rename is refused, leftovers by name), `SeriesModFilesTest` (dates of the shown playlists only, several playlists). The sync itself and a real power cut: device only, steps in B-827 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-547 (B-827, TESTING T427): stored lists are written through and replaced in one step, files of a deleted playlist go away, series dates only from shown playlists. Plan in the task file: size in `.info`. Open: power cut and load time on a device.

## Status
Done in code, not device tested.
