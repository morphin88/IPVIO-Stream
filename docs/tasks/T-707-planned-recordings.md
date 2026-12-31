# T-707 Planned recordings from the TV guide (issue #616, point 1 of #555)

## Goal

Record later programmes without being at the TV when they start. First step: one-off recordings from the guide.

## Plan and decisions

- Step 1 (this task): plan one show from the guide (hold OK), extra minutes before and after, list, cancel, restart and overlap handling.
- The existing `Recorder` and `RecordService` do the recording; an exact alarm (`setExactAndAllowWhileIdle`, permission already declared) starts it.
- The stream address is stored with `Secrets.encrypt`; without a keystore nothing is planned. File `ipvio_plannedrec`, not in backup or sync.
- Connections: the provider's limit is not known, so an overlap asks once.
- Shows in a row on one channel overlap by their extra minutes: each gets its own file from the same buffer.
- Holding OK now opens a window with "Record" and "As reminder word" (T-701 saved the word at once; T-701 is not released).

## Affected files

`PlannedRecLogic.kt`, `PlannedRecordings.kt`, `DictT707.kt` (new); `Recorder.kt` (optional end time), `General.kt` (BootReceiver),
`MainActivity.kt`, `PlayerGuide.kt`, `LiveSettingsUi.kt`, `AndroidManifest.xml`, `Lang.kt`.

## Acceptance criteria

B-1117.

## Risks

Standby and background start differ per device (above all Fire TV) and are untested. Without the exact-alarm permission the start may be late. Android may limit the foreground service.

## Documentation

CHANGELOG, SETTINGS.md, BEHAVIOUR-REGISTER B-1117, TESTING T707, WEBSITE.md.

## Test results

`PlannedRecLogicTest` 6 of 6 locally. Rest in CI. Not device tested.

## Left open

Series rules, custom time and weekday recordings, watching a recording channel over the same connection (already the case when the buffer serves it; not checked), free-space check at planning time.

## Status

Step 1 implemented; see the pull request.
