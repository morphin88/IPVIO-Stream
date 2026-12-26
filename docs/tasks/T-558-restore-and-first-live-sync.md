# T-558 Restoring a backup and the first live sync lose no data

Findings S3-03, S3-04, S3-08, S3-09, S3-21, S3-22, S3-29 and S3-30 (`docs/audit/stage-3-stored-data.md`).

## Goal
A restore writes a backup completely or not at all, and never deletes anything on other devices. The first live sync of a device joins
its lists with those of the others without setting newer progress back.

## Cause
- **S3-03:** the live sync compares the lists with the state of its last merge (`ipvio_livesync`). A restore replaced the lists only, so
  everything the backup does not have looked deleted by the user and was deleted on all devices.
- **S3-04:** without a last state every record got the time "now", so an old resume point or an old line of episode marks beat the newer one.
- **S3-08, S3-22:** files were checked and written one by one, and the result of `commit()` was ignored.
- **S3-09:** the type of a value was not checked. `active` in `ipvio_profiles` as text stops the app at every start.
- **S3-21, S3-29, S3-30:** backup and safety copy written in place; a picked file read completely before its size was checked; any text
  accepted after `_p`.

## Change
- New `BackupCheckLogic` (no Android imports):
  - `read` reads and checks all chosen files first. A value that cannot be read refuses the whole backup; nothing is written, no safety
    copy either. A value whose type is not the one the app reads for its key is left out (the default counts). A type that this version
    does not know is left out, as before.
  - `runAll` runs the writes in order; when one fails, the ones before get their old content back.
  - `readLimited` stops one byte after 4 MB.
- `Backup.restoreText`: check, decrypt, safety copy, then the writes. A failed write returns `ERR_SAFETY` (existing texts; the Drive page
  says "nothing was changed", which is right after the roll back). Backup file and safety copy go through `StoredFileLogic` (T-547). The
  copy before an automatic merge does not wait for the storage, because it can be written once a minute.
- `LiveSyncLogic.basesAfterRestore`: for the restored files the entries go out of the last state, the notes about deleted entries stay.
  Before and after the lists are written, because the live sync can run in between.
- `LiveSyncLogic.trackRecords`: without entries in the last state the record's own time counts, never later than now.
- `LiveSyncLogic.trackRecent`: "Recently watched" has no times. Without a last state they are estimated from the place in the list, 12 hours
  per entry.

File names, keys, backup format and live file format are the same. No text changed.

### Two decisions beyond the finding
1. **The notes about deleted entries are kept, not dropped with the rest.** With the record's own time (S3-04), an entry that the user deleted
   by mistake and restores is older than its deletion, which the other devices still know. The next merge would delete it again, and the
   restore would have no effect. Exception: a "Recently watched" list that is still filled. There most notes are entries that
   fell off the end of the 80, and bringing them back would push out newer ones.
2. **Estimated times for "Recently watched".** The finding names only records with a time. With "now", a full list of 80 from a backup or
   from a device that joins would push every newer entry off the list on all devices.

## Affected files
`Backup.kt`, `LiveSyncLogic.kt`, `BackupUi.kt` (reading a picked file), `BackupCheckLogic.kt` (new); tests `BackupCheckLogicTest.kt` (new),
`LiveSyncLogicTest.kt`. `SyncLogic.kt` did not have to change.

## Compared with pull request #380
Same idea for the check before writing, the file names, the result of `commit()` and the limited read. Different here: a failed write is
rolled back (there the files written before stay), an unknown type does not refuse the backup, and wrong types are left out. Not taken over:
encrypted full backup, removed stream addresses, no reuse of profile ids (S3-05, S3-02; plans).

## Risks and known limits
- **"Undo last restore" with live sync on** joins too: entries that the restore brought back and that already went to other devices stay.
  Before, the undo deleted them everywhere, together with everything added there since the restore.
- Favorites have no time either: on the first sync a favorite that was deleted on another device comes back, as before.
- Live sync switched on again after a longer break: a record that changed since the last merge still counts as changed now.
- Two devices that watch different episodes of one series still overwrite each other (one line holds the series).
- A live merge that runs at the very moment of a restore can still write its result over the restored lists (short window, in `LiveSync.kt`).
- A new key that is not text must be added to the list in `BackupCheckLogic`; `BackupCheckLogicTest` reads the source code and fails otherwise.
- Playlists of a backup that were already added stay when a later write fails.

## For other tasks
- T-560: `AddPlaylistScreen.kt` reads a picked file without a limit too; use `BackupCheckLogic.readLimited` as in `BackupUi.kt`.
- T-559: `LiveSync.byOwnTime` can use `LiveSyncLogic.ownTime`.

## Test results
- Test first: four of the first six new cases for the first sync failed on the old code; with the change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,824 tests (24 new), 0 failed, 2 skipped; debug build ok.
- `Backup.kt` itself was run with real preference files on Robolectric, in the throwaway copy of `docs/redesign/tools/shots.sh` (5 cases, not in
  the repository): old backup with live sync state and undo, damaged backup, wrong type, a file that cannot be stored, export and restore
  of a file and of a Drive backup with password. Old code: 4 of 5 failed. New code: all pass.
- Old backups: the sources of all 26 tags were compared. The form of the values is the same since 1.0 and no key ever changed its type. Four switches of Boomer
  mode that no longer exist (`inner`, `anim`, `thick`, `color`) are left out on a restore; the app no longer reads them.
- protected-check, ui-check, focus-check, untranslated-check and english-check clean. behaviour-check: 1 marker missing, the one of B-362 below.
- Not run: device, two devices with live sync, a really full storage, a power cut. No pictures of the Backup page: only the reading of the
  picked file changed there, nothing that is drawn.

## Texts for the shared files

### CHANGELOG.md
- Backup: a damaged backup no longer replaces a part of the data. It is checked completely first; when a file cannot be stored (full storage), the old data is put back and the app says that the restore failed (T-558, B-838). Not device tested.
- Backup: a backup with a value of the wrong type can no longer stop the app at every start (T-558, B-838). Not device tested.
- Live sync: restoring a backup no longer deletes on your other devices what the backup does not contain; the lists are joined. "Undo last restore" joins as well, so entries that already reached other devices stay (T-558, B-838). Not device tested.
- Live sync: when a device joins with older data, newer resume points and episode marks of the other devices stay (T-558, B-838). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-838 A restore writes all or nothing and deletes nothing on other devices; the first live sync keeps newer progress (T-558)

- Expected: a backup is read and checked completely before anything is written. A damaged one changes nothing. A value of the wrong type is left out. When a file cannot be stored, the files written before get their old content back and the restore reports an error. Backups of every version since 1.0 restore. With live sync on, a restore joins the restored lists with those of the other devices: nothing is deleted there, newer resume points and episode marks stay, an entry deleted since the backup comes back. The first live sync of a device uses the time stored in a resume point or episode progress, never later than now; "Recently watched" keeps the newest titles of both devices. The backup file and the safety copy are replaced in one step. A picked file is read up to 4 MB only.
- Marker: `val data = BackupCheckLogic.read(files) { known(it) && SyncLogic.shouldRestore(it, chosen) }` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `val joined = LiveSyncLogic.basesAfterRestore(bases, data)` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `if (!store(safetyFile(c), now)) return ERR_SAFETY` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `base.items.isEmpty() -> Rec(maxOf(ownTime(v), base.gone[id] ?: 0L).coerceAtMost(now), v)` in `app/src/main/java/com/ipvio/stream/LiveSyncLogic.kt`
- Marker: `use { BackupCheckLogic.readLimited(it) }` in `app/src/main/java/com/ipvio/stream/BackupUi.kt`
- Test steps (**not device tested**): 1. Settings > Backup > File: "Create backup" says where it was saved; change a few settings and favorites, "Restore backup": the app restarts with the old ones; "Undo last restore" brings the changes back. 2. Restore a backup file made with version 1.5.8 or older. 3. Pick a large video with "Load backup from file …": "No valid backup found." appears at once, the app stays usable. 4. Two devices with live sync: save a backup on A, add favorites and watch something on B, wait until A shows it, restore the backup on A: after a few minutes B still has everything, and A has it again. 5. On A clear the history, wait until it is gone on B, restore the backup on A: the history is back on both. 6. Device C with an old installation: mark more episodes of a series on A, then switch live sync on at C: the newer marks are on both.

Changed marker of B-362 (the check of the file name is stricter now). Replace
`private fun known(n: String) = n == Profiles.META || NAMES.any { n == it || n.startsWith(it + "_p") }` with
`private fun known(n: String) = n == Profiles.META || SyncLogic.baseName(n) in NAMES`.

### docs/TESTING.md
| T438 | Restore of a backup and first live sync (T-558): `BackupCheckLogicTest` (13: backups in the form of 1.0, 1.1 to 1.5.8 and format 2, damaged values, wrong types, file names, every key that is not text compared with the source code, all or nothing, limited read), `LiveSyncLogicTest` (11 new: first sync with old data, times in the future or missing, restored favorites, progress and history, cleared history). Two devices and a full storage: device only, steps in B-838 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-558 (B-838, TESTING T438): a restore is checked first, writes all or nothing and deletes nothing on other devices; the first live sync keeps newer progress. Open: two devices with live sync, decision about "Undo last restore" with live sync on (joins now).

## Status
Done in code, not device tested.
