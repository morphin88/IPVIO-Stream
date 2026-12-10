# T-205 – Automatic Google Drive backup (issue #279)

## Goal
The maintainer asked for decisions (10 Dec 2026). The issue lists open questions: interval, Wi-Fi rule, failure handling. No comments on the issue.

## What exists
- Manual backup to Drive (`DriveUi.kt` button, `Backup.exportSync`, `DriveSync.upload`, one file per device in the folder "IPVIO Stream Sync", scope `drive.file`, `docs/GOOGLE_DRIVE.md`) and a live sync of favourites and history (`LiveSync`, separate switch).
- WorkManager is already used (`Updater.kt`, hourly playlist refresh).

## Decisions
- **Interval:** daily (24 h periodic job). A weekly choice would need a setting; the file is replaced on every upload (one file per device), so a daily upload does not fill the Drive.
- **Network:** only a connection that is **not metered** (`NetworkType.UNMETERED`: Wi-Fi, LAN; no mobile data). No extra switch.
- **Default:** off. One switch next to "Back up now".
- **Failure:** a network failure is tried again by WorkManager (at most three tries in all, `DriveLogic.autoRetry`); other failures are not retried and are shown under the switch with a short reason; the next daily run tries again.
- **Content:** the same as the button (settings, favourites, history, profiles; playlists and API keys only with a saved sync password). The password is the one the user saved for the button; nothing new is stored by this feature except one flag and the last error text.
- **Last time:** the existing line "Last backup from this device" (`DriveSync.lastBackup`) is updated by every upload, so it needs no new state.
- **No change** to the backup JSON format or key names (CLAUDE.md section 5); the Drive file name is the same as the manual upload's.

## Changes
- `DriveAutoBackup.kt` (new): `DriveBackupWorker` (CoroutineWorker) and `DriveAutoBackup.apply` (schedules or cancels the job; called at start next to `Updater.apply` and after the switch).
- `DriveSync.kt`: `autoBackup`, `setAutoBackup`, `autoError`, `setAutoError` in the existing device-only file `ipvio_drive` (new keys `auto`, `auto_err`; nothing renamed; the file is not in the backup).
- `DriveLogic.kt`: `autoRetry` and `AUTO_MAX_TRIES`. Test `DriveLogicTest.autoBackupRetriesOnly…`.
- `DriveUi.kt`: the switch and the error line. Register B-198, CHANGELOG.

## Texts not translated yet
"Täglich automatisch sichern", its description, "Last automatic backup failed: …" (the last is English text as the neighbouring Drive lines).

## Risks
- The worker runs without the UI: `Backup.exportSync` with a password calls `PlaylistStore.exportLists`, which loads the stored playlists (`ensure`). Memory and time on a weak box are **unverified**; the job is skipped when the Drive is not connected or the switch is off.
- Android may delay periodic jobs (battery saving, Fire TV standby); "daily" is "about once a day".
- Storing the sync password for a background job: it is stored on the device, encrypted by the keystore, since the button was added (`savePassphrase`); the description tells the user.
- Not compiled or device tested; WorkManager behaviour can only be checked on a device.

## Related
#280 (Drive as target for recordings) and #281 (archive download) share the upload path (`DriveSync`, `drive.file` scope) but need their own decisions; not started.

## Status
implemented, not compiled, not device tested.
