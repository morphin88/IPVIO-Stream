# T-560 A restore ends with the restart, also when its page is left

Findings S3-10 and S3-16 (`docs/audit/stage-3-stored-data.md`).

## Goal
Once the user has confirmed a restore, the app restarts with the restored data, whatever happens to the page meanwhile. With the page open
nothing looks or behaves differently.

## Cause
- **S3-10:** restore and restart ran in the coroutine scope of the page. Leaving the page (Back, another tab, closing the Drive panel, a
  recreated activity) cancels that scope. The writing itself went on to its end, then the coroutine stopped before `Profiles.restart`. The
  app went on with the old lists in memory and wrote them over the restored ones with the next change.
- **S3-16:** `DriveSync.passphrase` (Android keystore) stood in the composition of the Drive panel of the first start and ran on the main
  thread with every new status text.

## Ways a restore starts

| Way | Code | Fault S3-10 |
|---|---|---|
| Settings > Backup > File, "Restore backup" | `BackupUi.kt` | yes, fixed |
| Settings > Backup > File, "Load backup from file …" | `BackupUi.kt` | yes, fixed |
| "Undo last restore" | `DriveUi.kt`, `UndoRestoreRow` | yes, fixed |
| Google Drive in Settings, also a backup of another device | `DriveUi.kt`, `DriveRestore` | yes, fixed |
| Google Drive on the first start | same card, opened by `AddPlaylistRestoreUi.kt` | yes, fixed |
| First start, "From a file on this device" | `AddPlaylistScreen.kt` | yes, fixed |
| Phone or other device over Wi-Fi, first start | `AddPlaylistScreen.kt`, `receiver.restore` | no: thread of the receiver, restart through a `Handler` |
| Phone or other device over Wi-Fi, Settings | `TransferUi.kt` | no, same reason |
| Live sync with other devices | `LiveSync.kt` | no restore and no restart; it updates the lists in memory |
| Undo of the last automatic merge | `Backup.undoLastAutoSync` | no caller in the app |

## Change
- New `RestoreRunLogic` (no Android imports): restore and restart run in a scope of the app; the page only waits for an error. A page that
  is gone shows nothing, as before.
- One restore at a time. A second one waits and starts only when the first failed. Without this, the restart after the first could now cut
  off a second one that the user started after coming back to the page.
- Android refuses to start a screen while another app is in front (Home key during the restore, Android 10 and later). The effect is the same
  as in S3-10, also with the page still open. The restart is asked for again when the app is back in front: at the earliest 10 s after the
  last request, then looked at once a second.
- The sync password of a Drive restore is saved in the same step as the restore, before the restart, now off the main thread.
- `AddPlaylistRestoreUi.kt`: the password is read once, together with the list of backups and off the main thread. The card appears only when
  both are there, so it never shows the password field for a moment.
- `AddPlaylistScreen.kt`: a picked file is read up to 4 MB only (`BackupCheckLogic.readLimited`, open point of T-558). Same message as before.

No text, layout, order, focus, stored key or format changed.

## Affected files
`RestoreRunLogic.kt` (new), `BackupUi.kt`, `DriveUi.kt`, `AddPlaylistScreen.kt`, `AddPlaylistRestoreUi.kt`; test `RestoreRunLogicTest.kt` (new).
`BackupFlowLogic.kt` did not have to change.

## Acceptance criteria
Tests below pass; device steps of B-840.

## Risks and known limits
- Visible, and intended: the app now restarts although the page was left, for example while a movie has just been started. The page announces the
  restart.
- What the app writes between the last restored file and the end of the process can still come from the old lists (well under a second, longer
  on slow devices). The same holds with the page open. After the Home key this window lasts until the user comes back.
- The two Wi-Fi ways ask for the restart only once, so the Home key right after the upload can still swallow it (Android 10 and later).
- When the restart is refused by Android is taken from the platform's documented rule for background starts, **unverified** on a device.
- `DriveTab` still reads the sync password once on the main thread when the tab opens (`remember`). Reading it later would show the page
  without the password for a moment.

## Found on the way, not changed
- `DownloadUi.kt`, "Move and restart": the same cause. When the page is left while the downloads are moved, the restart does not come although
  the download engine has been stopped.

## Test results
- Test first: with restore and restart in the scope of the page, 3 of the 6 new tests failed (page left, one at a time, refused restart). With the
  change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,073 tests (6 new), 0 failed, 2 skipped; debug build ok.
- The real "Undo last restore" row was run on Robolectric in the throwaway copy of `docs/redesign/tools/shots.sh` (not in the repository), with
  a safety copy that delivers its content only after the page was left. Old code: data restored, no restart. New code: data restored, one
  restart with its note. Page left open: one restart with both. Damaged copy: the message, no restart, with both.
- Pictures before and after are equal: Backup page, File tab, failed undo, restore step of the first start, Wi-Fi panel, Add playlist. The two
  pictures of the undo row with a fresh safety copy differ only in the time it shows.
- protected-check, ui-check, focus-check and untranslated-check clean; english-check lists only the existing message keys on changed lines. behaviour-check: 1 marker missing, the
  one of B-427 below.
- Not run: device, Home key with a refused restart, Google Drive (needs a Google client; the card and its password are checked by reading and
  by the compiler only, no picture).

## Texts for the shared files

### CHANGELOG.md
- Backup: the app now also restarts with the restored data when you leave the page while a restore runs (file, Google Drive, "Undo last restore", first start). Before, the restart did not come and the old lists could overwrite the restored ones. The same when you press Home meanwhile: the restart comes when you are back in the app (T-560, B-840). Not device tested.
- First start, restore from Google Drive: the stored sync password is read once in the background instead of with every status text (T-560, B-840). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-840 A restore ends with the restart, also when its page is left (T-560)

- Expected: after a restore is confirmed (Settings > Backup > File: "Restore backup", "Load backup from file …", "Undo last restore"; Google Drive in Settings and on the first start; "From a file on this device" on the first start) the app restarts with the restored data, also when the page, the tab or the panel is left before it is done. With the page open nothing changes: same texts, a failed restore shows its message there; a page that was left shows none. Only one restore runs at a time. When the Home key was pressed meanwhile and Android refused the restart, it comes within about 10 seconds after returning to the app. The Drive panel of the first start knows a stored sync password as soon as the backups are listed.
- Marker: `val n = withContext(io) { restore() }` in `app/src/main/java/com/ipvio/stream/RestoreRunLogic.kt`
- Marker: `restoreRun.run({ Backup.restore(ctx) }) { Profiles.restart(ctx, BackupFlowLogic.NOTE_RESTORED) }` in `app/src/main/java/com/ipvio/stream/BackupUi.kt`
- Marker: `restoreRun.run({ Backup.undoLastRestore(ctx) }) { Profiles.restart(ctx, BackupFlowLogic.NOTE_UNDONE) }` in `app/src/main/java/com/ipvio/stream/DriveUi.kt`
- Marker: `val err = restoreRun.run({` in `app/src/main/java/com/ipvio/stream/DriveUi.kt`
- Marker: `use { BackupCheckLogic.readLimited(it) }` in `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt`
- Marker: `pass = withContext(Dispatchers.IO) { DriveSync.passphrase(ctx).orEmpty() }` in `app/src/main/java/com/ipvio/stream/AddPlaylistRestoreUi.kt`
- Test steps (**not device tested**): 1. Settings > Backup > File: "Create backup", then add a favorite. "Restore backup", confirm and press Back at once: the app restarts, "Backup restored." shows, the favorite is gone. Add another favorite: the restored ones stay. 2. The same with "Undo last restore" and with a change to another tab instead of Back. 3. Google Drive tab: restore a backup with playlists and leave the page during "Restoring …": the app restarts with the playlists. 4. The same, but press Home at once and open the app again: it restarts within about 10 seconds. 5. First start: restore from Google Drive and press Back at once: the app restarts with the data. 6. With the page open: a damaged file shows "No valid backup found.", a wrong password "Wrong sync password. Nothing was changed."; the page stays usable.

Changed marker of B-427. Replace
`DriveRestore(ctx, r, DriveSync.passphrase(ctx).orEmpty())` with
`DriveRestore(ctx, r, pass)`.

### docs/TESTING.md
| T440 | Restore and leaving the page (T-560): `RestoreRunLogicTest` (6: page left, failed restore with the page open and left, one restore at a time, restart refused in the background, every restart after a restore goes through the shared run). Steps on a device: B-840 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-560 (B-840, TESTING T440): a restore ends with the restart also when its page is left or the Home key is pressed. Open: device test; the same cause in "Move and restart" of the downloads (`DownloadUi.kt`).

## Status
Done in code, not device tested.
