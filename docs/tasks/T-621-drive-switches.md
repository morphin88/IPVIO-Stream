# T-621 Separate switches for live sync and the daily Drive backup

Status: **built, unit tests and debug build run; not device tested.**
Plan P-1 of `T-564-plans-from-the-audit.md` (finding S3-01). Storage change approved by the maintainer.

## Goal
Switching live sync must not move the daily backup, and the other way round. Existing users keep both states.

## Change
- `DriveSwitches.kt` (new): all reads and writes of the two switches. `auto` stays with live sync; the daily backup uses the
  new key `auto_daily` in `ipvio_drive`.
- `auto_daily` is written once from `auto` while it is missing, at the first read and always before `auto` is changed.
  Reading `auto` as a fallback only, without storing it, would not be enough: the next live sync switch would move the daily
  backup again.
- `DriveSync.kt`, `LiveSync.kt`: use `DriveSwitches`. No key renamed or removed, no screen text changed.

## Decision taken (safer recommendation)
A device on which `auto` is on keeps both functions on. The stored value does not say which of the two was meant, and
switching one off without a message could end a backup the user relies on.

## Acceptance criteria
- Stored `auto` on, off or missing gives the same two states as before the update.
- After that each switch changes only its own function.

## Not in scope
A frequency choice for the daily backup.

## Risks
- A user who wanted only one of the two still has both on and must switch one off once.
- Going back to an older version reads `auto` only, so both functions follow the live sync switch there.

## Test results
- `./gradlew testDebugUnitTest assembleDebug`: 4528 tests, 0 failures, 0 errors, 2 skipped; `DriveSwitchesTest` 7 of 7; debug APK built.
- `behaviour-check.sh`: 2164 markers, 0 missing.
- No device test.

## Documentation needed
`docs/GOOGLE_DRIVE.md` (done). The texts below go into the shared files.

## CHANGELOG
- Google Drive: "Live sync" and the daily automatic backup are now separate switches. Before, switching one also switched
  the other, so turning live sync off ended the daily backup without a message. Both keep their current state after the
  update; if you only wanted one of them, switch the other off once.

## Behaviour register
### B-903 Live sync and the daily Drive backup switch separately (T-621)
- Expected: switching "Live sync" does not change the daily automatic backup, and the daily backup switch does not change
  live sync, also after leaving and reopening the page and after a restart.
- Marker: `DriveSwitches.setLive(drivePrefs(c), on, fav, hist)` in `app/src/main/java/com/ipvio/stream/LiveSync.kt`
- Marker: `DriveSwitches.setDaily(prefs(c), on)` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Device test: manual test steps 2 and 3 of T-621. **Not device tested.**

### B-904 The update keeps both Drive switches as they were (T-621)
- Expected: a device with the old shared switch on shows both on, with it off or never used shows both off.
- Marker: `if (!p.contains(DAILY))` in `app/src/main/java/com/ipvio/stream/DriveSwitches.kt`
- Device test: manual test step 1 of T-621. **Not device tested.**

### B-905 The daily backup runs by its own switch (T-621)
- Expected: with the daily backup on and live sync off, the daily job stays planned and the backup is made.
- Marker: `fun autoBackup(c: Context): Boolean = DriveSwitches.daily(prefs(c))` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Device test: manual test step 4 of T-621. **Not device tested.**

## Website
Check the Google Drive page: if it says that one switch covers both, or does not name them as two, say that "Live sync" and
the daily automatic backup are separate switches. A short solution entry is useful: "The daily Drive backup stopped after I
switched live sync off: update, then switch the daily backup on again." No new error message or code.

## Manual test steps
Backup page: Settings > System > Backup > Google Drive, connected.
1. On the old version switch the daily automatic backup on, then install this build over it. Both switches must be on.
   Repeat with both off: both stay off.
2. Switch "Live sync" off. Leave the page and open it again: the daily backup is still on. Restart the app and check again.
3. Switch the daily backup off and "Live sync" on. Leave and reopen: states unchanged.
4. Daily backup on, live sync off, device on Wi-Fi or LAN: after more than a day the list under "Restore from Google Drive"
   shows a new time for this device.
