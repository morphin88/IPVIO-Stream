# T-624 A long copy of a recording to Google Drive runs in the foreground

Plan P-11 (`T-564-plans-from-the-audit.md`), finding S3-06 (`docs/audit/stage-3-stored-data.md`).
The maintainer approved the task, including the notification and the manifest entry, in the coordinator session.

## Goal
A copy that takes longer than about 10 minutes is not stopped by Android, is not started twice, and is marked "In Drive" when Drive has the
complete file.

## Change
- `DriveRecUploadWorker` calls `setForeground` with a notification (type `dataSync`; channel `rec`, the channel of the recordings).
  Manifest: `foregroundServiceType="dataSync"` on WorkManager's `SystemForegroundService`. The permissions were already there.
- A refused foreground (start from the background on Android 12 or newer) is caught and noted in Diagnostics; the copy then runs as before.
- The upload stops when the work is cancelled: `StoppableCalls` starts no further request, and `DriveSync.uploadFile` breaks off the one on
  the way.
- The recording is marked as uploaded right after Drive's answer, so a cancellation in that moment does not lose the mark.
- When the foreground was refused and the connection becomes metered, the copy stops and waits for an unmetered one (see Decisions).
- The percent in the list is removed however the run ends.
- New text "Aufnahme wird nach Google Drive kopiert" in all 16 languages (`DictT624.kt`).

## S3-07
Already fixed by T-561 (`DriveUploadLogic.send` returns only on 200 or 201, the next piece starts at the confirmed byte). Nothing changed there.

## Decisions (the safer choice, taken without asking)
- No resume of a broken upload from a stored upload address: it needs a new stored value. An upload that is stopped starts from the beginning.
- Data transfer is the only foreground type that fits; WorkManager is kept, so no new dependency.
- Read in the sources of WorkManager 2.10.0: after a refused start it still counts the work as foreground work and ignores later stop
  requests, also the one for "connection is now metered". So the upload checks this itself in that case only.
- The notification shows a fixed text and the title of the recording, no percent: an updated notification could stay behind after a stop.
  No "Cancel" button (not part of the task).
- `Recorder.kt` was not touched (T-612 works on it).

## Affected files
`DriveRecUpload.kt`, `DriveRecUploadLogic.kt` (new), `DriveSync.kt`, `DriveUploadLogic.kt` (takes a `Call.Factory`), `DictT624.kt` (new),
`Lang.kt`, `AndroidManifest.xml`, `DriveRecUploadLogicTest.kt` (new).

## Acceptance criteria
The steps of B-906 to B-908 pass on a device.

## Risks
- Android 15 and newer give all `dataSync` foreground services of an app **together** 6 hours in 24 hours while the app is in the
  background: recordings, downloads and now this copy. A long copy uses up part of it, so a later recording in the background can end sooner
  ("time limit"). Opening the app resets the time.
- When that time is used up, WorkManager stops the copy and tries later; the copy starts from the beginning. A copy that needs more than the
  time limit never finishes. That the retry with no time left does not end the app is **unverified** (WorkManager catches the refusal).
- With a refused foreground, Android can still end the process of an app in the background; the copy stays queued and starts again from the
  beginning later. How often the foreground is refused after a recording is **unverified**.
- Without the notification permission the copy runs, but no notification is shown.
- The new translations are not checked by native speakers.

## Test results
- `./gradlew testDebugUnitTest assembleDebug` in the cloud session: 4,533 tests (5 new), 0 failed, 2 skipped; debug build ok.
- The merged manifest of the debug build has `foregroundServiceType="dataSync"` on `SystemForegroundService`.
- behaviour-check (0 missing), ui-check, focus-check, untranslated-check clean. protected-check against the start commit: only the new
  manifest entry. english-check: only the new translation key.
- Not run: emulator, device, a real upload to Google Drive, Android Lint.

## CHANGELOG
- Recordings: a long copy to Google Drive runs in the foreground with a notification, so Android no longer stops it after about 10 minutes and starts it over. A stopped copy also stops sending. Not tested on a device (T-624, B-906 to B-908).

## Behaviour register
### B-906 A long copy of a recording to Google Drive runs in the foreground (T-624)

- Expected: while a recording is copied to Google Drive, a notification "Copying recording to Google Drive" with the title of the recording is shown; it goes away when the copy ends. Android does not stop the copy after 10 minutes, and "In Drive" appears when it is done. When Android refuses the foreground, the copy runs anyway, nothing crashes and the copy stays queued.
- Marker: `android:name="androidx.work.impl.foreground.SystemForegroundService"` in `app/src/main/AndroidManifest.xml`
- Marker: `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else ForegroundInfo(id, n)` in `app/src/main/java/com/ipvio/stream/DriveRecUpload.kt`
- Marker: `val foreground = goForeground(c, path, rec.title)` in `app/src/main/java/com/ipvio/stream/DriveRecUpload.kt`
- Test steps (**not device tested**): the manual test steps 1 to 3 of `docs/tasks/T-624-long-drive-upload.md`.

### B-907 A stopped copy to Google Drive sends nothing more (T-624)

- Expected: when the copy is stopped (connection lost or metered, time limit of Android), no further piece is sent and the running one is broken off. The copy starts again later, only once at a time. A copy that Drive has finished is marked "In Drive" even when it is stopped in that moment.
- Marker: `val client = StoppableCalls(DriveSync.client)` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Marker: `if (job.isCancelled) client.cancel()` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Marker: `onDone()` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Test steps (**not device tested**): the manual test step 4.

### B-908 A copy without foreground never goes on over a metered connection (T-624)

- Expected: copies of recordings use only a connection that is not metered (B-199), also when Android refused the foreground.
- Marker: `DriveRecUploadLogic.stopForNetwork(foreground` in `app/src/main/java/com/ipvio/stream/DriveRecUpload.kt`
- Test steps (**not device tested**): the manual test step 5. The refused case cannot be forced by hand; `DriveRecUploadLogicTest` covers the rule.

(For `docs/TESTING.md`: `DriveRecUploadLogicTest` (5): no piece after a stop, nothing sent when stopped at the start, cancel breaks off the running request, metered rule, notification id. Exists; run with Gradle in the cloud session; not device tested.)

## Website
Page about copies of recordings to Google Drive: while a copy runs a notification is shown; on Android 15 and newer the time for background
transfers is limited and shared with recordings and downloads, opening the app resets it. Row for `docs/WEBSITE.md`:
"T-624: notification during a copy of a recording to Google Drive; time limit of Android 15 for long copies."

## Manual test steps
1. Connect Google Drive, pick a recording whose copy takes more than 15 minutes, press "Copy to Drive", press Home. The notification shows.
2. After 15 minutes or more open the app: the percent is higher than before (it did not start again), in the end "In Drive" shows.
3. In Drive there is one copy, with the size of the file on the device. The notification is gone.
4. During a copy switch the network off: the notification goes away. Switch it on: the copy starts again and completes, one file in Drive.
5. During a copy change to a metered connection (phone hotspot marked as metered): nothing more is sent until the old network is back.
6. Deny the notification permission, copy again: the copy runs and completes.
7. Automatic copies on: let a recording end while the app is in the background (Android 12 or newer). No crash; the recording gets "In Drive".

## Status
Done in code, not device tested.
