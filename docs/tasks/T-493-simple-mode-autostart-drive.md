# T-493 Simple Mode, autostart, Google Drive (feedback round 3, H4)

## Goal
1. "Boomer Mode" is renamed to "Simple Mode" in every visible text.
2. The button for the autostart permission does something on every device (reported: nothing on the Android TV emulator).
3. Google Drive does not silently disappear in builds without Google access data.

## Affected files
`AutoStartLogic.kt`, `AutoStartUi.kt` (new, takes over three functions of `SettingsHub.kt`), `SettingsHub.kt` (General page only),
`BoomerSettings.kt`, `MainActivity.kt`, `AndroidManifest.xml` (`<queries>` only), `BackupFlowLogic.kt`, `BackupUi.kt`,
`AddPlaylistRestoreUi.kt`, `SettingsTabs.kt`, `DictT493.kt` (new), `Lang.kt`, the dictionaries with the old name, guides.

## Decisions
- Unused dictionary rows whose German source contained the old name were removed (no code asks for them).
- Stored names, class and file names keep "boomer"; the settings search keeps it as an invisible search word.
- The cause on the emulator is **not proven**: most likely a placeholder activity accepted the action. The new flow does not depend on
  that: placeholder targets are skipped, and if the app is still in front 1.5 s after a start, the next way is taken.
- The explicit special app access class of `com.android.tv.settings` is **unverified**.
- App details and general settings are no longer used as a silent fallback: the permission cannot be given there on TV. The
  instructions window offers the device settings instead.

## Limits of autostart
- `SYSTEM_ALERT_WINDOW` is a listed exception to the background start limits from Android 10 (Android documentation).
- The app starts after a real boot only. Waking a TV from standby sends no boot broadcast.
- An app that was force stopped, or never opened since it was installed, gets no boot broadcast.
- Some devices (certain Fire TV models) block it anyway.

## Acceptance criteria
See B-670 to B-672.

## Risks
- A settings page that takes longer than 1.5 s to cover the app would get the next one on top of it.

## Documentation
Register B-425 to B-427 updated, B-670 to B-672 new; CHANGELOG; `GOOGLE_DRIVE.md`, `HOW-TO.md`, `TROUBLESHOOTING.md`.

## Test results
- `testDebugUnitTest`: 3647 tests, 0 failures, 2 skipped (after merging T-490 and T-495). `assembleDebug`: ok.
- `behaviour-check` 0 missing of 1693 markers; `ui-check`, `focus-check`, `untranslated-check` clean.
- `protected-check` against `origin/dev`: only the two new `<queries>` actions in the manifest.
- Robolectric (throwaway copy, not committed): the chain ends in the instructions window when nothing opens (API 34), stops when
  the app leaves the front, and `BootReceiver` starts `MainActivity`.
- Pictures looked at: Simple Mode settings (German, English), General without the permission, instructions (normal, largest text,
  phone), Backup without and with a Google client, the restore step without one.
- **Not device tested**: emulator, Fire TV, phone, a real boot.
