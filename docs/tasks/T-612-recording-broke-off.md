# T-612 – A recording that broke off says so (audit S7-13, S7-03)

## Goal
A recording that breaks off (storage almost full, connection ended, service stopped, FAT32 limit) no longer looks
complete, and a refusal at start is readable.

## Affected files
`RecordLogic.kt`, `Recorder.kt`, `LiveSettingsUi.kt`, `PlayerScreen.kt` (only the message of the record button),
`DictT612.kt` (new), `Lang.kt` (registers it), `RecordLogicTest.kt`.

## Decisions (no questions asked, safer option taken)
- New optional key `err` in the recording's info file, with fixed English values. Older files have no `err` and read as before.
- An info file whose `end` is still 0 for a recording that is not running counts as broken off ("not saved completely"):
  this covers an ended app or device and a final write that failed. Nothing is written for it.
- The info file is written beside itself (`.json.tmp`) and renamed, so a full storage leaves the old file, not an empty one.
- FAT32 cannot be detected reliably (**unverified** what the system tells an app), so the 4 GB warning shows for every
  stick or card: in Settings under the storage location and when a recording starts there. No second file part.
- Messages in the player use the existing 5 s `notice` instead of the 0.9 s flash (likely why nothing usable was seen with
  little free space). `PlayerScreen.kt` is protected; only this one statement changed, covered by the task's approval.
- The Live TV recordings list adds " · Broke off" to the title; Settings > Live TV shows the reason.

## Acceptance criteria
Reason stored and listed; message when it happens; refusal at start readable; 4 GB warning; old info files still read.

## Risks
- The 4 GB error is recognised by the system's message (EFBIG) or the file size; **not device tested**.
- Not covered: a connection that stays away until the planned end (the buffer keeps retrying) still ends as complete.
- The translations are not checked by native speakers.

## Test results
25 December 2026, cloud machine: `testDebugUnitTest` 4526 tests, 0 failures, 2 skipped (`RecordLogicTest` 19 of 19); `assembleDebug` successful.
Passed: behaviour-check, protected-check (against 947d3ee), ui-check, focus-check, untranslated-check. english-check lists only the
new German translation keys. Nothing was run on a device.

## CHANGELOG
- A recording that broke off (storage almost full, connection ended, system time limit, 4 GB limit of FAT32, app ended) is
  marked in the recordings lists with its reason, and a short message appears when it happens (T-612).
- A refused recording now says why, long enough to read. Recording to a stick or card warns about the 4 GB limit of FAT32.

## Behaviour register

### B-891 A recording that broke off is marked
- Expected: the info file gets `err`; Settings > Live TV shows "Broke off: <reason>" in red; Live TV > Recordings adds
  "Broke off" to the title; a message appears when it happens. Older and complete recordings show nothing.
- Markers: `Recorder.kt` `o.put("err", RecordLogic.storedReason(it))`; `RecordLogic.kt` `fun brokenReason`;
  `LiveSettingsUi.kt` `RecordLogic.reasonText(it)`.
- Device test: steps 2 to 4 below. **not device tested**

### B-892 A refused recording says why
- Expected: with too little free space the record button shows for 5 s which storage is too full (internal under 450 MB,
  storage location under 300 MB).
- Markers: `PlayerScreen.kt` `am Speicherort sind weniger als 300 MB frei`.
- Device test: step 1. **not device tested**

### B-893 Warning about the 4 GB limit of FAT32
- Expected: with a stick or card as storage location, a hint under the setting and a message at the start of a recording.
- Markers: `Recorder.kt` `fun onRemovable`; `LiveSettingsUi.kt` `endet eine Aufnahme bei 4 GB`.
- Device test: step 5. **not device tested**

## Website
The page about recording (if any) and the problem pages: new messages "Broke off: …", "Cannot record: less than …",
the 4 GB limit of FAT32 (format the stick as exFAT if the device supports it, **unverified** per device).

## Manual test steps
1. Fill the internal storage until less than 300 MB are free, press the record button on a channel: a readable message
   names the storage. Also try with about 400 MB free (internal-storage message).
2. Start a recording with about 500 MB free and wait: it ends with the message "Recording broke off: Storage almost full";
   Settings > Live TV and Live TV > Recordings show it.
3. Start a recording and force-stop the app: after the restart the entry says it was not saved completely.
4. Stop a recording by hand and open an older one: neither is marked.
5. Choose a USB stick as storage location: the hint appears; starting a recording shows the FAT32 message. With a FAT32
   stick let it run past 4 GB: the reason names the 4 GB limit.
