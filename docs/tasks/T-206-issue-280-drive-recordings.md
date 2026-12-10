# T-206 – Google Drive as a place for recordings (issue #280)

## Goal
Wish: choose Google Drive as the place where recordings are saved, with a background upload, progress and failures, and only files the app made (`drive.file`). The issue asks: what if the upload fails, is the local file deleted afterwards, which format and names. Decisions of 10 Dec 2026:

## Decisions
- **The recording is still written to the device first** (the recorder copies the live stream into a seekable local file; it cannot write into Drive directly). Drive is a **copy**, not a replacement for the storage choice. The existing "Speicherort für Aufnahmen" setting stays.
- **No automatic deletion** of the local file after an upload (the issue's open question): a deletion would turn a failed or partial upload into data loss. The user deletes by hand ("Löschen" removes only the local file). A later switch can offer deletion.
- **Upload:** one job per file (WorkManager, only a connection that is not metered), automatic for finished recordings when the switch is on, or by hand per recording. **Failure:** a network failure is tried again twice, other failures show their reason under the switch; the local file is kept in every case.
- **Format and name:** the file as recorded (`.ts`, content type video/mp2t), named "yyyy-MM-dd HHmm Title.ts", in the existing folder "IPVIO Stream Sync" with the properties `deviceId` and `kind=recording`. No new storage format; the local info file of a recording gets one new key `drive` (true when a copy exists).

## Changes
- `DriveSync.kt`: `uploadFile` (resumable upload in pieces of 4 MiB), `autoRecordings` / `setAutoRecordings` (device-only flag in `ipvio_drive`, key `rec_auto`).
- `DriveLogic.kt`: `CHUNK`, `contentRange`, `nextOffset`, `recordingName` (pure) with tests in `DriveLogicTest`.
- `DriveRecUpload.kt` (new): the worker and a progress map for the list.
- `Recorder.kt`: `RecFile.uploaded`, `markUploaded`, the automatic queueing when a recording ended without an error.
- `LiveSettingsUi.kt`: the switch, the error line, the per-recording button and the state text.
- Register B-199, CHANGELOG.

## Not changed
How recordings are made, played or deleted; the backup, the live sync and the other Drive files.

## Texts not translated yet
"Aufnahmen in Google Drive kopieren" and its description, "In Drive kopieren", "In Drive".

## Risks
- **Large files:** a recording can be several GB. Drive quota (15 GB free) can fill up: Drive answers with an error that shows as a reason code; the app does not check the quota.
- **No resume after an error:** after a failure the upload restarts from the beginning (the resumable session is not kept). A long upload on a poor connection may never finish. A later step can keep the upload address and ask Drive where to continue (`DriveLogic.nextOffset` is already there).
- The resumable-upload protocol (start with a POST that returns a `Location`, pieces with `Content-Range`, answer 308 until the last piece) is written from the Drive API documentation and **not tried against Drive** here; a device test is needed.
- Only the app's own files (`drive.file`); nothing else of the user's Drive is read.
- Not compiled or device tested.

## Related
#279 (daily backup, T-205) uses the same folder and sign-in. #281 (download of archive programmes) is not started.

## Status
implemented, not compiled, not device tested.
