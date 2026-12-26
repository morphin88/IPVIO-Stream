# T-376 – Backup and restore made simple (first start, own Settings tile, Google Drive)

- **Status:** plan approved by the maintainer on 21 Dec 2026 (all six questions answered as recommended, see "Decisions"). All four subtasks (a, b, c, d) are implemented in code, **not compiled, not device tested**. The maintainer's device steps for the whole flow are at the end of this file.
- **Source:** maintainer report, 21 Dec 2026 (screenshot of the touch Add playlist screen). The maintainer created a Google Drive backup on device A, installed the app on device B and tried to restore it.
- **Depends on:** T-335 (Backup tab), T-370/#435 (no-picker message), T-205 (Drive auto backup), T-371 (content type switches), T-140 (Add playlist steps on TV). All are in `dev`.
- **Subtasks (one PR each, in this order):** T-376a Settings overview, T-376b Backup page, T-376c first start, T-376d result after a restore.

## Reported problems

1. Backup is too hard to find: it is the third tab of Settings > Memory.
2. The Settings overview starts with "Appearance"; "System" is last. Wanted order: System, Account, Content, Playback, Appearance. The Donate tile must stay visible.
3. First start, "Restore backup from another device": the system message "You don't have an app that can do this" appears at once. The user is not asked which way to restore (phone, Google Drive, file).
4. To restore from Google Drive the user must press "Continue without playlist" and go through Settings.
5. The first screen shows "Live TV: On", "Movies: On", "Series: On" before anything is entered.
6. The phone first screen does not look like the TV one.
7. Restore from Google Drive: the app restarts and shows the first screen again; the backup looks as if it was not restored.

## Analysis (from the code in `dev`, nothing run on a device)

**F1 – The first screen starts the system file picker directly (problem 3).**
`AddPlaylistScreen.kt` launches `pickBackup` (`ActivityResultContracts.OpenDocument`) from "Restore backup from another device": on TV in step 1 ("Restore backup from another device") and on touch at the bottom of the form. Fire TV and many TV boxes have no document UI. Fire OS shows its own "no app" message **without throwing**, so the app's fallback in the `catch` (`needPhone(PhoneHelp.BACKUP)`, the QR window) never runs. The fast-cancel check from T-370 (`BackupPickerLogic.looksMissing`) is only in `BackupUi.kt`, not on this screen.

**F2 – The first screen has no Google Drive restore (problem 4).** The only ways are the file picker (F1) and the phone page (`/restore`, see F8). For Drive the user must enter demo mode ("Continue without playlist"), open Settings > Memory > Backup and connect Google at the bottom of that page.

**F3 – Drive backups made with the Backup tab button never contain playlists (problem 7, most likely cause).**
- `BackupUi.kt`, "Save Backup to Google Drive": `Backup.exportSync(ctx, null, chosen)`. The passphrase is always `null`, so the encrypted `secure` part (playlists, logins, API keys) is never written, even when a sync password is saved.
- `DriveUi.kt`, "Back up to Drive now" (Drive section further down the same page): playlists only when "Also back up playlists and API keys" is on and a sync password is set.
- Restoring such a backup on device B writes favourites, history and settings, then `Profiles.restart`. After the restart `MainActivity` sets `adding = PlaylistStore.savedUrl(ctx) == null`: there is no playlist, so the Add playlist screen comes back. Favourites and history are restored but cannot be seen. That matches "back to the first screen without the backup".
- **Unverified on a device.** Check: the restore card shows "Without playlists." for such a backup. Assumption: "intro screen" in the report means the Add playlist screen, not the Discover intro (B-361).

**F4 – Two Drive restore entry points with different password handling.**
- Backup tab, "Import Backup from Google Drive": `DriveRestore(ctx, list, DriveSync.passphrase(ctx).orEmpty())`. On a new device no passphrase is stored and the block has no password field. For a backup with encrypted playlists the message says "enter the sync password above", but there is no field above it.
- Drive section: has the field, but it is a second, separate `DriveRestore` further down the page.

**F5 – The Backup page is one long list with duplicates.** Order today (`BackupTab` → `TransferSection` → `DriveSection`): Create (3 switches, 3 file buttons, Drive button) · Restore (2 file buttons, Drive button) · Wi-Fi transfer · undo last restore · Google Drive (connect, live sync, playlists and password, back up now, show backups, daily backup, disconnect). It has two "save to Drive" buttons (one with playlists, one never) and two "restore from Drive" flows.

**F6 – Settings overview (problems 1, 2).** `SettingsGroups.GROUPS` in `SettingsHub.kt`: Appearance, Playback, Content, Account, System, each with exactly 4 tiles. B-159: one screen, no scrolling, at most 4 tiles per column (`SettingsGroupsTest.groupsFitOneScreenGrid`). Footer row: About, Reset all, two empty slots, Donate bottom right. A fifth tile in "System" would push the footer row (and Donate) down, off the screen on a 720p TV. That is the risk the maintainer saw.

**F7 – Phone and TV first screens differ (problems 5, 6), confirmed.** B-099: the two steps (step 1 ways, step 2 manual entry) exist **on TV only**. "Tablet and phone keep the old one-screen layout until T-140 step 4", which was never done. On touch one form shows the mode buttons, the fields, the content type switches, "Add" and "Restore backup" all together (the maintainer's screenshot). The content type switches (T-371) are always visible on touch and only under "Advanced" on TV. That is the opposite of what B-419 states ("touch: under Advanced; TV: buttons above Add"). Code and register do not match.

**F8 – The phone path already works, but nothing offers it.** While the Add playlist screen is open, its local server (`PhoneImport`, `receiver.restore`) serves `/restore` (`PhoneImportLogic.restorePage`, T-140). An uploaded backup is restored with playlists, and the app restarts after 1.5 s. On TV this page only appears in the QR window after a failed picker launch (F1 shows that this never happens on Fire TV). On touch it is only mentioned in an error text.

**F9 – No result after a restore.** Every path ends with `Profiles.restart` and no message. The user cannot tell what was restored and what was not.

## Plan

### T-376a – Settings overview: order and its own Backup tile

**Status T-376a:** done in code on 21 Dec 2026, **not compiled, not device tested**. Register B-425, TESTING T236, CHANGELOG, `DictT376.kt` + `DictT376Test`. Checks: see WORK_STATE.

| File | Change | Reason |
|---|---|---|
| `SettingsHub.kt` | `GROUPS` order: System, Account, Content, Playback, Appearance. System = General (page 0), Language & Region (1), Memory (13), **Backup (new, 23)**. Diagnostics (14) moves to the footer: About, Diagnostics, Reset all, one gap, Donate (still alone at the bottom right). `FIRST = 0`. | Problems 1, 2. Four tiles per column, so the grid stays on one screen and Donate stays visible. |
| `SettingsHub.kt` | `CATS` gets entry 23 (icon `AIcon.History`, an existing icon; title "Backup", subtitle about Google Drive, phone, file). `SettingsNav.BACKUP = 23`. Page 23 opens the new Backup page (T-376b; until then the existing `BackupTab`). Search hits for backup, Google Drive and transfer point to 23. | New pages get indices after the last one; no page number changes. |
| `SettingsHub.kt` (`StoragePage`) | The "Backup" tab leaves Memory. Tabs: Cache, History, Downloads. | One place for backups. **Question Q2.** |
| `SettingsGroupsTest.kt` | 0..23; first tile = General; Backup in System; footer + Donate fit the columns. | Section 17. |

Not changed: page numbers 0..22, the reset pages (`SettingsResetLogic`), focus memory B-380.

### T-376b – Backup page: one page, three ways

**Status T-376b:** done in code on 21 Dec 2026, **not compiled, not device tested**. `BackupPage` (tabs), `BackupFileTab`, `DriveTab` (replaces `DriveSection`), `DriveRestore` password field, `TransferSection` without Drive, `BackupFlowLogic` + `BackupFlowLogicTest`, `DictT376` rows. Register B-426 new, B-382 and B-198 updated. TESTING T237. Known change: with a saved sync password "Back up to Drive now" always includes playlists (the old switch "Also back up playlists and API keys" is gone); to back up without playlists on that device, disconnect (this forgets the password). The old duplicate Drive buttons are removed.

The new page `BackupPage` (in `BackupUi.kt`) has three tabs (`SettingsTabs`). They are the same three ways the first start offers (T-376c):

1. **Google Drive**
   - Not connected: a short text and "Connect with Google" (the existing `DriveConnect`, made `internal`).
   - Connected: one line that states what a backup contains: "Playlists and logins: included (encrypted)" or "not included – set a sync password". Then the sync password field, **one** "Back up now" button (the existing `exportSync` with the password, as the daily backup does), "Restore from Google Drive" (list, then the content card), daily backup, live sync and "Disconnect".
   - The Backup tab's duplicate Drive buttons are removed (F3, F5). They remove no feature: the remaining button does the same, with playlists.
2. **Phone (Wi-Fi):** the existing `TransferSection`, without the Drive part at its end.
3. **File:** the existing include switches, "Create backup", "Save backup as …", "Save backup with playlists …", "Restore backup", "Restore backup from file …", "Undo last restore". The no-picker detection from T-370 stays.

`DriveRestore` gets its own password field. It shows only when the chosen backup has encrypted playlists (F4). With the right password the playlists are restored and the password is stored, as today.

Files: `BackupUi.kt` (page), `DriveUi.kt` (`DriveConnect` internal, field in `DriveRestore`, `DriveSection` split into pieces the page uses), `TransferUi.kt` (no `DriveSection` call). New pure logic `BackupFlowLogic.kt` (no Android imports): what the Drive status line says, which restore ways are shown, which message comes after a restore. Test: `BackupFlowLogicTest`.

**Question Q3:** "Back up now" without a sync password. (a) Recommended: ask for the password once, with "Back up without playlists" as the second button. (b) Back up without playlists and show a warning.

### T-376c – First start: "Restore backup" opens a choice, same steps on TV and phone

**Status T-376c:** done in code on 21 Dec 2026, **not compiled, not device tested**. `AddPlaylistScreen.kt` (steps on TV and touch, advanced switches), new `AddPlaylistRestoreUi.kt` (`AddWaysButtons`, `RestoreStep`), `AddPlaylistStepLogic` (`Step` enum), `BackupFlowLogic` (ways rules, texts), 9 new rows in `DictT376.kt`. Register B-427 new; B-099, B-229, B-419 updated. TESTING T238. Open: the Drive panel needs a network and a Google client; focus order inside the panels not checked on a device; the system "no app" message cannot be ruled out for the M3U "File from device" button of the manual entry (it keeps its own error text, unchanged).

- **Step 1** (TV **and** touch): "Add playlist" (primary), "Restore backup", "Continue without playlist" (or "Cancel"), the "Good to know" notice. On TV the phone card (QR for sending a playlist login) stays on the right.
- **Step "Restore backup"** (new), three buttons:
  1. **From Google Drive**, shown only when `DriveSync.available()` (builds without a Google client ID hide it). Connect inline (code and QR for google.com/device), pick the backup, see the content card with the password field when needed, "Restore", restart.
  2. **From phone or computer (Wi-Fi)**: QR and code for the existing `/restore` page, with short steps: "On the old device: Settings > Backup > Phone (Wi-Fi) > download the backup. Then open this address and upload the file."
  3. **From a file on this device**: hidden on Fire TV (`amazon.hardware.fire_tv`, the same check `MobilePrefs.kt` already uses, no manifest change). On other devices it starts the picker with the T-370 fast-cancel check. A missing picker then shows the app's message that points to options 1 and 2. **Question Q4.**
  - Back returns to step 1.
- **Touch gets the two steps too** (T-140 step 4): `AddPlaylistStepLogic.back` no longer depends on `tv`. Touch step 2 is the current form without the restore block at the bottom.
- **Content type switches only in step 2, under "Advanced"**, on TV and on touch. The defaults stay "all on", so nothing is stored when the user never opens them (problem 5). The B-419 text is fixed to match.

Files: `AddPlaylistScreen.kt`, `AddPlaylistStepLogic.kt` (+ test), `DriveUi.kt` (reuse), `PhoneImport.kt` **not changed** (routes and parameters stay).

### T-376d – Clear result after a restore

**Status T-376d:** done in code on 21 Dec 2026, **not compiled, not device tested**. `Profiles.restart(c, note)` (optional code on the launch intent), `AppNav.restoreNote`, read once in `MainActivity.onCreate` and shown with `AppToast` after the restart; `BackupFlowLogic.restartNote` / `noPlaylistsLine`; line in `DriveRestore`; all restore paths pass `NOTE_RESTORED`, undo passes `NOTE_UNDONE`. 4 rows in `DictT376.kt`. Register B-428, TESTING T239. Which text shows is decided after the restart from `PlaylistStore.savedUrl`. Not shown: restart after moving downloads (not a restore).

- Before restoring a backup without playlists, the content card says: "This backup has no playlists. After the restart add your playlist again. Favourites, history and settings are kept."
- After the restart, a one-time line shows on the screen the app opens (Home, or Add playlist when there is none). Examples: "Backup restored." or "Backup restored. Add your playlist to see your favourites." Mechanism: an extra on the restart intent (`Profiles.restart(ctx, note)` puts it on `next`). Nothing is stored. The class name `RestartActivity` and the manifest stay unchanged.

## Not changed (all subtasks)

`Backup.kt` format, `NAMES`, backup JSON keys, file names, profile suffix, `exportSync` encryption, `MAX_BYTES`; SharedPreferences names and keys (including `ipvio_plmode`); phone-remote routes and parameters (`/restore`, `/transfer`, `/backup`, `pl`); manifest; Drive scope and BuildConfig fields; player and IPTV core. No new dependency.

## Texts

New texts use German keys, with the English column and the other 14 languages in a new `DictT376.kt`, like `DictT371.kt`. The T-335 texts that are English only today ("Create backup", "Restore backup", "Save Backup to Google Drive", …) are moved to German keys while the page is rebuilt. The assistant's translations are not reviewed by native speakers. **Question Q5:** tile title "Backup".

## Acceptance criteria

1. Device A: Settings > System > Backup > Google Drive: connect, set the sync password, "Back up now". The message says the backup includes playlists.
2. Device B, fresh install: first screen > "Restore backup" > "From Google Drive" > connect > pick A's backup > enter the password > "Restore". The app restarts on Home with A's playlist loading, and A's favourites, history and settings are there.
3. Same without a sync password: the card says there are no playlists. After the restart the screen says "Backup restored. Add your playlist …".
4. Fire TV: no path on the first screen shows the system message "You don't have an app that can do this".
5. Phone and TV first screens have the same steps. The content type switches appear only in manual entry, under "Advanced".
6. The Settings overview reads System, Account, Content, Playback, Appearance. Backup is in System. Donate is visible at the bottom right without scrolling, at 720p and 1080p. Focus starts on "General".
7. Old backup files, Wi-Fi backups and older Drive backups still restore.
8. `behaviour-check.sh`: 0 missing. The touched entries B-099, B-125, B-126, B-159, B-229, B-382 and B-419 are updated in the same change; the new entries (B-425 and up) are added.

## Risks

- Drive on the first start needs a network connection and a Google account on the phone (device code). Without a Google client ID in the build, the option is hidden.
- The Settings overview layout and focus paths change for every user. Left/Right moves between groups, so the order of the moves changes.
- Removing the Memory > Backup tab: users who know the old place have to look for it. The search still finds it.
- The Fire TV feature check hides the file option on Fire TV even where a file manager could answer. That is acceptable: B-382/T-370 say the document UI is missing there.
- F3 is the most likely cause, but no device test was done. If device B's restore card showed "Includes playlists" in the report, the cause is somewhere else (then: log `Backup.restoreText` result and `PlaylistStore.lists` after the restart).

## Decisions (maintainer, 21 Dec 2026)

- Q1 yes: Diagnostics moves to the footer row, Backup goes into System.
- Q2 yes: the Backup tab leaves Memory.
- Q3 (a): "Back up now" without a sync password asks for it once; "Back up without playlists" is the second button.
- Q4 yes: "From a file on this device" is hidden on Fire TV.
- Q5 yes: tile title "Backup".
- Q6 yes: "intro screen" means the Add playlist screen.

## Questions for the maintainer (answered, see above)

- **Q1:** Diagnostics to the footer row (next to About) so Backup fits in System with four tiles? Alternative: five tiles in System with a smaller tile height (risk: Donate off screen).
- **Q2:** Remove the "Backup" tab from Memory (recommended), or keep it as a link to the new page?
- **Q3:** Drive "Back up now" without a sync password: (a) ask for it once (recommended), or (b) back up without playlists with a warning?
- **Q4:** Hide "From a file on this device" on Fire TV (recommended)?
- **Q5:** Tile title "Backup" (the same word as the Memory tab today)?
- **Q6:** Does "intro screen" in the report mean the Add playlist screen? (The plan assumes it does.)

## Documentation (with each subtask)

`docs/BEHAVIOUR-REGISTER.md` (entries above), `docs/GOOGLE_DRIVE.md`, `docs/FEATURES.md`, `docs/TESTING.md` (T236 and up), `CHANGELOG.md` (Unreleased), `docs/tasks/WORK_STATE.md`.

## Test results

- Plan only. Not run: Gradle, JVM tests, device tests.
- Planned JVM tests: `SettingsGroupsTest` (updated), `AddPlaylistStepLogicTest` (touch steps), `BackupFlowLogicTest` (new).
- Planned device tests: the acceptance criteria on a Fire TV, a Google TV box and a phone. Includes one Drive round trip with a sync password and one without.

## Device test steps for the whole flow (maintainer, all **not device tested**)

1. Device A: Settings > System > Backup > Google Drive: connect, set a sync password (8+ characters), "Back up to Drive now". The line says playlists are included.
2. Device B, fresh install: first screen > "Restore backup" > "From Google Drive" > connect > pick A's backup > password > "Restore". The app restarts on Home, shows "Backup restored.", A's playlist loads, favourites, history and settings are there.
3. Same with a backup made without a password (choose "Back up without playlists"): the card says "This backup has no playlists ..."; after the restart Add playlist shows "Backup restored. Add your playlist to see your favourites."
4. Fire TV: no first-screen path shows "You don't have an app that can do this".
5. Phone and TV first screens have the same steps; the content type switches are only in manual entry under "Advanced".
6. Settings overview: System, Account, Content, Playback, Appearance; Backup is in System; Donate visible at the bottom right at 720p and 1080p; focus starts on "General".
7. Old backup files, Wi-Fi backups and older Drive backups still restore; "Undo last restore" shows "Restore undone.".
8. Rotate or reopen the app after a restore: the note does not come back.
