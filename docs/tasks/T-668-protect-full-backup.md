# T-668 Protect the logins in the full backup

Status: implemented; approved by the maintainer on 2026-12-28 with the recommendations for D1 to D3. **Not device tested.**

## Goal

A backup that contains playlists with logins never leaves the device as readable text.

## Current state (read in the code on 2026-12-28)

- Already done (T-622): file, Wi-Fi, Drive and live-sync exports carry resume points without stream addresses.
- Drive backup and sync (format 2) already put playlists and API keys into an encrypted `secure` block (passphrase, at least 8 characters).
- Open: "with playlists and logins" writes the logins as plain text in two places:
  1. the file export (`BackupUi.kt`, `saveAsFull`),
  2. the Wi-Fi download `/backup?pl=1` (`TransferUi.kt`, over plain HTTP, `SECURITY.md` rows 1 and 5).

## Proposal

1. Keep format `v: 1`. Replace the plain `playlists` array with the existing `secure` block (`SyncLogic.seal`, AES-256-GCM). No new crypto, no new dependency.
2. The password is typed **on the TV**, never on the phone page: the Wi-Fi page is plain HTTP, so a password sent there could be read along with the file.
   - File export: ask for the password (twice) before the file picker.
   - Wi-Fi download with playlists: offered only after the password was entered on the TV. Without one the page shows why.
3. Restore: a file with a `secure` block asks for the password on the TV (file picker, Add playlist screen, `/restore` upload). A wrong password changes nothing (already so in `Backup.restoreText`). The Drive passphrase, if stored, is tried first.
4. Old backups with plain `playlists` stay readable. The backup without playlists does not change.

## Decisions for the maintainer

| # | Question | Recommendation |
|---|---|---|
| D1 | Password for the full backup: required or optional? | Required. An optional one is rarely used; "required" removes the plain export. |
| D2 | Accept that app versions before this change restore such a file **without** the playlists, without an error? | Yes, and say so in the release notes and next to the export. The alternative (a new format number) makes old versions refuse the whole file. |
| D3 | Also protect the resume addresses stored on the device and in the two local safety copies? | No. App backup is off (`allowBackup="false"`), and the copies never leave the device. |

## Subtasks (in this order)

- T-668a: logic and `Backup.kt` (seal on export, ask on restore) with unit tests.
- T-668b: TV dialogs for export and restore; texts in all languages; component per `docs/DESIGN.md`.
- T-668c: Wi-Fi pages in `PhoneImport.kt`.

## Affected files

`Backup.kt`, `BackupCheckLogic.kt` or a new `*Logic.kt`, `BackupUi.kt`, `TransferUi.kt`, `AddPlaylistScreen.kt`, `PhoneImport.kt`, dictionaries, tests.

## Acceptance criteria

- A full backup (file or Wi-Fi) contains no login in readable form.
- Restoring it with the right password brings back the playlists; a wrong or missing password changes nothing.
- A plain backup from an older version still restores completely.

## Risks

- A forgotten password means that file cannot be restored from the file or Wi-Fi screens (a "restore without playlists" choice was not built; only the Drive restore has it).
- Typing 8 characters on a TV is slow.
- This does not secure the phone pages: `/send` and `/edit` still carry logins over plain HTTP.

## Documentation needed

`CHANGELOG.md`, `SECURITY.md` row 5, `FEATURES.md`, behaviour register, `TESTING.md`, `WEBSITE.md`, release notes.

## Test results

Unit tests run in CI only (see the pull request). Device steps: B-995.
