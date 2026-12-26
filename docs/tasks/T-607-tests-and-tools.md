# T-607 Tests and tools

**Status:** done; not device tested (no app code changed).

## Goal

Close the test and tool findings S21-02, S21-04, S21-05, S21-06, S21-07, S21-14 and S21-15 of the audit
(`docs/audit/stage-21-tests-debt.md`) and repair the picture tools if that takes only a few lines each.
No change in `app/src/main`.

## Done

| Finding | Change |
|---|---|
| S21-02 | `BackupRoundTripTest`: export, restore and undo on the real `Backup` object, profiles 0, 1 and 3, every file of `Backup.NAMES`, invented values. `android/util/Base64.kt` is a test stub |
| S21-04 | Tests that read sources fail with "source not found" instead of passing |
| S21-05 | `SportAnswerParseTest`: six kinds of games, a table and a match detail from small invented answers |
| S21-06 | `LiveTapRepeatTest` waits for the condition; `SearchCacheLockTest` has a 5 s limit |
| S21-07 | `SettingsFilesBackupTest`: every settings file is in the backup or listed with a reason |
| S21-14 | `.kotlin/` and `__pycache__/` are ignored |
| S21-15 | Every Kotlin file has a stage again in `stage-files.py` |
| Picture tools | `AppShotTest`, `DetailShotTest`, `DiscoverShotTest`, `PartShotTest`, `SportShotTest`: casts and two private signatures follow the app |

No real fault of the app was found by the new tests.

## Deviation

S21-02 was meant to use Robolectric. Robolectric is not a test dependency of the project (`shots.sh` adds it to a
throwaway copy only), and adding it is a dependency change. The round trip therefore runs as a plain JVM test with an
in-memory `Context` and `SharedPreferences`, so it also runs in CI. Not covered by this: Android's real
`SharedPreferences` on disk and the keystore sealing on a device.

## Open

- **Settings not carried by a backup today** although a viewer sets something there (listed as `open` in
  `SettingsFilesBackupTest`; some reasons come from names and usage, not from a full reading): `ipvio_epg` (S21-01),
  `ipvio_audio`, `ipvio_playback`, `ipvio_plmode`, `ipvio_plrefresh`, `ipvio_section`, `ipvio_subs`, `ipvio_vod`,
  `ipvio_reminders`. Needs a decision by the maintainer.
- `stage-files.py` still exits with 1: stages 6, 8, 9 and 12 are over the size limit. Splitting them renumbers stages.
- `LiveGenreBackgroundTest` still has its 500 ms limit: a higher limit would weaken the test.

## Test results

- `testDebugUnitTest assembleDebug`: successful, 4,471 tests, 0 failed, 2 skipped.
- behaviour, UI, focus, translation, protected and English checks: no findings.
- Picture tools: a run of all of them had 252 of 253 tests passing; the one failure (`PartPagesTest`) passed after its
  repair. One sheet of pictures was looked at. The sports pictures try to reach `site.api.espn.com`, which this
  session's network refuses; the tests still pass with the invented data.

## Texts for the shared files

### CHANGELOG.md

- Internal changes: more tests for backup, sports data and settings; the test and picture tools were repaired.

### docs/BEHAVIOUR-REGISTER.md

None (B-887 not needed: no behaviour changed).

### docs/TESTING.md

| T487 | Tests and tools (T-607): `BackupRoundTripTest` (export, restore, undo over three profiles), `SettingsFilesBackupTest` (every settings file in the backup or left out with a reason), `SportAnswerParseTest` (sports answers). No device steps: no app code changed | JVM tests in `testDebugUnitTest` |

### docs/WEBSITE.md

No page affected.

### docs/tasks/WORK_STATE.md

- T-607 (tests and tools): done on `audit/night-2026-12-24-t607`; no app code changed. Open: settings files a backup does not carry (see the task file), stage size limit.
