# T-370 – Backup save with playlist fails on TV boxes without a document picker (issue #435)

## Goal

On an Android TV box and a Fire TV, "Save backup with playlists ..." shows roughly "You don't have an app that can do this". Find the cause and give the user a way to save (or move) a backup with playlists on a device that has no document picker. Backup format, keys and file names stay as they are.

## Analysis (verified in the code, nothing run on a device)

- **The playlist case is a different button, not a different code path.** Settings > Memory > Backup (`BackupUi.kt`) has three save buttons:
  1. "Create backup": `Backup.export` writes `ipvio_backup.json` into `getExternalFilesDir(null)` (fallback `filesDir`). No picker, no playlists. Works on every device.
  2. "Save backup as ...": `saveAs`, `ActivityResultContracts.CreateDocument("application/json")`, `exportText(ctx, false, chosen)`.
  3. "Save backup with playlists ...": `saveAsFull`, the same `CreateDocument` contract, `exportText(ctx, true, chosen)`.
  The reporter's step "Create backup" with the playlist is therefore most likely button 3 (button 1 never contains playlists). **Unverified**: the exact button.
- Buttons 2 and 3 launch the same system intent (`ACTION_CREATE_DOCUMENT`). `CreateDocument` is answered only by the system document UI (`DocumentsUI`) or a document provider app. Many TV firmwares and Fire OS do not ship it. File manager apps usually answer `OPEN_DOCUMENT` / `GET_CONTENT`, not `CREATE_DOCUMENT`, so "several file managers installed" does not help. This is the likely cause. **Unverified** (no device).
- Why the text is not the app's own: `BackupUi.kt` catches the exception from `launch()` and shows its own text ("This device has no file picker. Use the Wi-Fi transfer below."). The text the reporter sees is therefore most likely the system message shown when no activity handles the intent (Fire OS shows it without throwing). The app's catch then never runs and the user gets no hint about the Wi-Fi transfer. **Unverified.**
- **Probably the same for button 2.** Without the playlist it uses the same contract; the reporter was never asked whether it works. The "depends on the playlist" statement may only mean "the playlist button was the one tried".
- Size is not the cause of the save: the file is written with one `write()` after building the whole text in memory; the 4 MB limit (`Backup.MAX_BYTES`) applies only to restore and `summary`. **Side finding, not part of this task:** a backup with a very large playlist list could be saved but then refused on restore.
- **Fallbacks that exist today:**
  - Without playlists: button 1 (app folder; on Android 11+ the folder `Android/data/<package>/files` is hard to reach from a TV file manager) and the Wi-Fi transfer.
  - With playlists: only the Wi-Fi transfer ("Start transfer over Wi-Fi", `TransferUi.kt`, `PhoneImport` `GET /backup?pl=1`, "Include playlists with logins", protected by the access code). It needs a phone or PC in the same network. No on-device fallback exists for playlists.
- Restore has the mirror problem: "Restore backup from file ..." uses `OpenDocument`; its catch already points to the Wi-Fi transfer.

## Options

| | A. Message only | B. Detect missing picker, hide/replace the buttons, point to Wi-Fi transfer | C. B + save a playlist backup to an app-visible folder | D. Share intent (`ACTION_SEND`) / `FileProvider` |
|---|---|---|---|---|
| What | Check with `resolveActivity` / `PackageManager` before launch and show the app's own clear text | As A, and the buttons that need a picker show the way that works (Wi-Fi transfer, with the playlist tick) | Playlist backup written to `getExternalFilesDir` like button 1 | Hand the file to any app |
| Maintainability | best | good | medium (second copy of the file with passwords) | worse (new provider, manifest) |
| Stability | good | good | good | many TV boxes have no share target |
| Complexity | small | small | medium | large |
| Security | no change | no change | **plaintext passwords in a file on shared storage**; today playlists never sit in a file on the device ("never in the file on the device" in `Backup.exportText` KDoc) | new exposure, manifest change (protected) |
| Visible effect | clear error | clear error, reachable fix | new behaviour, new risk | new behaviour |

**Recommendation: B.** It fixes the real problem (a silent, wrong error with no way forward) with the smallest change and keeps the rule that a file with passwords is not left on the device. C is rejected for now because it breaks that rule; it could be offered later only with the sync password encryption of the Drive backup (`Backup.exportSync`), which is a separate decision. D is rejected (no handler is guaranteed on a TV; manifest/provider is protected and large).

## Changes (after approval)

- `app/src/main/java/com/ipvio/stream/BackupUi.kt`: before launching `saveAs`, `saveAsFull` and `loadFrom`, check whether an activity can handle the intent (`CreateDocument.createIntent(ctx, name).resolveActivity(ctx.packageManager)`; the check itself needs a `<queries>` entry on Android 11+, **to be verified**, see Risks). If none: show the app's own text and do not launch. Keep the existing try/catch. The "with playlists" message names the Wi-Fi transfer and the "Include playlists with logins" box.
- `app/src/main/java/com/ipvio/stream/BackupPickerLogic.kt` (new, no Android imports): picks the message from "picker available" and "with playlists", so a JVM test can cover it.
- `app/src/test/java/com/ipvio/stream/BackupPickerLogicTest.kt` (new): message choice for the four cases; the Wi-Fi text is used for the playlist case.
- `docs/BEHAVIOUR-REGISTER.md`: extend B-382 (no-picker message), new entry only if a new behaviour is added.
- `docs/TESTING.md`, `docs/FEATURES.md` (if the Backup tab is described there), `CHANGELOG.md` (Unreleased).

## Not changed

- `Backup.kt` (`NAMES`, JSON keys, file names, `MAX_BYTES`), `exportText`, `exportSync`, the backup JSON format.
- Phone-remote routes and parameters (`/backup`, `/transfer`, `pl`), `PhoneImport.kt`.
- Manifest, player and IPTV core, SharedPreferences names and keys.
- UI strings that are translation keys (new texts are English source texts for now, like the other T-335 texts; maintainer to decide on the dictionaries).

## Acceptance criteria

1. On a device where `ACTION_CREATE_DOCUMENT` has no handler, "Save backup with playlists ..." and "Save backup as ..." show the app's own message and no system "no app" message appears.
2. The playlist message names the way that works (Wi-Fi transfer, "Include playlists with logins").
3. On a device with a picker, both buttons behave exactly as before and the saved file is byte-identical in structure (same keys).
4. "Create backup" and the restore buttons are unchanged.
5. `BackupPickerLogicTest` passes (run by CI or the maintainer).
6. `behaviour-check.sh` shows 0 missing markers; the touched register entry is gone through.

## Risks

- **Cause not proven.** Without the device model and the reporter's answers the fix could miss (for example if the system picker exists but fails). Ask first (below).
- `resolveActivity` / `queryIntentActivities` need a `<queries>` element on Android 11+ (package visibility). A missing entry would make the check say "no picker" on devices that have one and **block a working feature**. Safer variant: keep launching, but also catch the failure; use the pre-check only if the manifest entry is approved. Manifest is a protected area: needs approval. Option without manifest change: launch in `try`, and on Fire OS (which does not throw) detect by a timeout; this is weak. **Open question for the maintainer.**
- Visible text change for all users on devices without a picker only.
- Hiding the buttons is not proposed (a device test cannot be done here); only a message.

## Questions for the reporter (to be posted only after approval)

1. Device model and Android / Fire OS version (both reports: the box and the Fire TV).
2. Which button exactly: "Create backup", "Save backup as ...", or "Save backup with playlists ..."?
3. Does "Save backup as ..." (without playlists) show the same message?
4. Does "Create backup" show a path ("Saved: ...")? Does "Restore backup from file ..." open a picker?
5. Does the Wi-Fi transfer (Settings > Memory > Backup, "Start transfer over Wi-Fi") download the backup with "Include playlists with logins" on a phone in the same network?
6. Which file manager apps are installed, and does any of them open when you press "Restore backup from file ..."?

## Documentation

`docs/BEHAVIOUR-REGISTER.md` (B-382), `docs/TESTING.md`, `CHANGELOG.md` Unreleased line; `docs/tasks/WORK_STATE.md`.

## Test results

- Not run: Gradle, JVM tests, device tests, kotlinc (none here). See WORK_STATE for `behaviour-check.sh`.
- Planned device test (maintainer, a TV box or Fire TV without DocumentsUI, plus a normal device): both save buttons, with and without a picker; Wi-Fi transfer with the playlist box.

## Status

Option B approved by the maintainer. Implemented without a manifest change (see below). (was: manifest `<queries>` question, section 5 and 6; backup is a protected area, message-only change expected).
Implemented, not compiled, not device tested. Instead of `resolveActivity` (needs `<queries>`), the app launches as before and treats a throw or a cancel under 1.2 s as "no picker" (`BackupPickerLogic`). The `<queries>` question is closed: no manifest change.
