# T-180 – Issue #204: in-app update does not complete on a Mi Box

Status: **PLAN A IMPLEMENTED (10 Dec 2026), not compiled, not device tested.** Cause not confirmed; needs data from the reporter (see "Data needed").

## Goal
Find why the in-app update downloads the APK, shows an Android screen, and never installs on a Mi Box, and make the failure visible or fixable.

## Issue as reported (2 Dec 2026, no app version given)
Mi Box. The update downloads, the Android permission/installer screen appears, "Install unknown apps" is already on for IPVIO Stream. Back cancels the update and returns to the screen it was started from.

## Findings (read from code, nothing run on a device)

**Install path** (`AppUpdate.kt`):
- `downloadAndInstall` (l. 185) downloads to `cacheDir/updates/ipvio-update.apk`, runs `UpdateVerify.check` (package, versionCode, signer), then calls `install` (l. 237). Callers: `UpdatePrompt.kt:63`, `Header.kt:319`, `SettingsHub.kt:2024`.
- `install`: on API 26+ `canRequestPackageInstalls()` false -> opens `ACTION_MANAGE_UNKNOWN_APP_SOURCES` for the package and returns `false` (l. 238-243). Otherwise `FileProvider.getUriForFile(.., packageName + ".fileprovider")` and `startActivity(ACTION_VIEW, application/vnd.android.package-archive, FLAG_GRANT_READ_URI_PERMISSION | NEW_TASK)` (l. 244-250). No PackageInstaller session, no `ACTION_INSTALL_PACKAGE`, no `EXTRA_RETURN_RESULT`.
- The result is **not awaited**. `install` returns `isSuccess` of `startActivity` only, so the status text "Installation gestartet" means "an activity was started", not "installed". No install-result receiver exists in the manifest (only `ReminderReceiver`).
- Manifest: `REQUEST_INSTALL_PACKAGES` declared (l. 14); `FileProvider` with `${applicationId}.fileprovider`, `grantUriPermissions=true`, `@xml/file_paths` = `cache-path updates/` (matches the download folder). Looks consistent.

**Back press:** Back on the system installer or on the unknown-sources settings page is a normal Android cancel. The app gets no result and shows nothing; the status line stays "Installation gestartet" (or the "Erlaube der App einmal ..." text when `install` returned false). So "returns to the screen the update started from" is expected behaviour, not a bug in itself. The app gives no hint that the user cancelled or that the installer may have failed.

**Most likely cause (unverified): the screen the reporter sees is the unknown-sources settings page, not the installer.** `canRequestPackageInstalls()` can return `false` on some TV firmware even when the toggle looks on (or the toggle the reporter enabled belongs to another app, e.g. Downloader). Then the app opens the settings page every time, returns `false`, and the update never starts. That matches "permission screen appears" and "Back returns to where I started". Cannot be confirmed from code.

**Other candidates, none confirmed:**
1. Installer opens and fails after "Install" with "App not installed" (firmware, storage, or signature). The app cannot see this.
2. `ACTION_VIEW` on a `content://` URI is handled badly by the TV package installer on that firmware (`ACTION_INSTALL_PACKAGE` is the documented intent). Unverified.
3. Message path: the "Erlaube der App einmal ..." text (l. 193) is shown in a status line or toast that may be missed on TV; the user then sees only the settings page.

**Signature / version ruled out (as far as code and docs show):**
- `UpdateVerify` stops a wrong package, a not-newer code, a code mismatch and a signer mismatch with a clear text *before* the installer opens. A signer that cannot be read is passed on to Android (`UpdateVerify.kt`, verdict UNKNOWN). So a silent refusal is possible only for the UNKNOWN case.
- Release signing: `build.gradle.kts` signs with the `release` config only when `keystore.properties` exists; `docs/RELEASE.md` records that every published release (1.0 to 1.5.3) is signed with the Android debug key, digest `e447a64b...8b560`, and `release.yml` refuses a different digest (l. 120-130). So a user who installed any published release can update over it. A user who installed a debug/IDE build or a `.test` build would have a different key or package id, but the reporter says the app downloaded from the app itself; unverified which build they run.
- Published releases: v1.5.4 (1 Dec), v1.5.6 (7 Dec); the report (2 Dec) most likely ran 1.5.3 or older (unverified, version not given).

**Mi Box specifics, not checkable from code:** Mi Box model (4K, S, 3), Android version (8.1, 9, 10), Xiaomi's firmware behaviour of `canRequestPackageInstalls()`, and its package installer UI. The Mi Box S (Android 8.1/9) and 4K (9/10) differ.

## Data needed from the reporter
1. App version (Settings > About) and where they got the APK (GitHub release, Downloader, other).
2. Mi Box model and Android version (Settings > Device Preferences > About).
3. What exactly the screen shows: a list "Install unknown apps" with IPVIO Stream and a switch, or a screen with "Install" / "Cancel" and an app name. A photo would settle it.
4. Is the switch on for IPVIO Stream itself (not Downloader or a file manager)?
5. Does pressing "Install" on that screen show an error text (e.g. "App not installed")?
6. Does installing the APK by hand (Downloader code from `docs/FAQ.md`) work?

## Plan (not implemented; needs the maintainer's decision, nothing here touches protected areas or signing)
- **A (small, recommended after the data arrives):** make the failure visible. After `startActivity`, when `canRequestPackageInstalls()` is false, show a clear on-screen text that names the exact setting; log `canRequestPackageInstalls()` and SDK to the existing log. Change is in `AppUpdate.kt` only. A pure-Kotlin decision helper plus JUnit test goes into `Round17Logic.kt` (`UpdateLogic`).
- **B (larger, only if data points to the intent):** switch `ACTION_VIEW` to `ACTION_INSTALL_PACKAGE` with `EXTRA_RETURN_RESULT` and `startActivityForResult`, so cancel and failure are reported. Needs a result hook in an Activity (`MainActivity`), so it touches more code. Behaviour change for users: needs approval (CLAUDE.md section 6).
- Not planned: PackageInstaller sessions (more code, needs a receiver, no evidence it is needed).
- Not changed: `.github/workflows`, signing, protected areas.

## Risks
- A and B alter an install path that works on other devices (Fire TV). B has the higher risk.
- All of it is unverified on a Mi Box.

## Behaviour register
Touches B-167 (update window, "Settings > About > check for updates > download and install works as before"). No entry changes yet; a new entry is needed when A or B is implemented.

## Documentation needed
When code changes: `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`, `docs/SECURITY.md` row 11 if the intent changes.

## Test results
None. Gradle, JUnit and device not run (no Android SDK here). `behaviour-check.sh` not needed: no code changed.

## Test steps once code exists (Android TV box, A and B)
1. Fresh install of the previous release, "Install unknown apps" off for IPVIO Stream. Start the update: the settings page opens and a clear on-screen text names the setting. Switch it on, press Back, start again: installer opens and installs.
2. Switch it on first: installer opens at once; "Install" completes; app restarts on the new version with playlists intact.
3. Press Back on the installer: the app shows that the install was cancelled (B) or at least the status text is not "installed".
4. Repeat on a Mi Box and a Fire TV.

## Implemented (plan A, approved by the maintainer)
- `Round17Logic.kt` (`UpdateLogic`): `InstallResult`, `installResult(...)`, `installStatus(...)`.
- `AppUpdate.kt`: `install` returns `InstallResult`; `FileProvider` call moved inside the guarded block; log lines (tag `IPVIO-UPD`) with `canRequestPackageInstalls`, API level, result.
- New text (launch failed) in `DictT180.kt` (15 languages, not native-reviewed), loaded in `Lang.kt`.
- Tests: `UpdateLogicTest` (5 cases), `DictT180Test`. Register B-185, CHANGELOG.
- Checks run: see the report. Not run: Gradle, JUnit, device.
