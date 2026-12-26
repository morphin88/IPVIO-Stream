# T-625: the own TV guide settings in the backup (S21-01)

## Goal
The file `ipvio_epg` (own TV guide) was in no backup. Carry it, without letting anything secret or device-bound leave in readable form.
Approved by the maintainer in the coordinator session, including the addition to the backup content.

## The keys of `ipvio_epg`

| Key | Type | Device bound | Travels |
|---|---|---|---|
| `own_first` | switch | no | every backup |
| `guide_logos` | switch | no | every backup |
| `custom` | text, one or more addresses | no, but can hold a login (`xmltv.php?username=…&password=…`) | only the encrypted part of a Google Drive backup |

The file has no other key. No key or file name changed.

## Decision: where the address goes
The address can contain a login, and a login cannot be recognised reliably (query, user info or a token in the path). So every address
is treated as secret. The instruction was "like the logins of playlists, never in a backup without playlists or an unencrypted one".
Playlist logins also travel readable in "Back up with playlists" and in the phone transfer with playlists; those are unencrypted, so the
stricter reading was taken: **the address is only in the encrypted part** (`secure`, new JSON key `guide`).

Open for the maintainer: with only this, a file backup or the phone transfer does not bring the address back. Allowing it in the two
"with playlists" ways is a small change in `Backup.exportText` and `restoreText`.

On restore the address is filled in only where the device has none (like the API keys). A restore or an undo never removes or replaces
it. It also follows the playlists choice of the restore. The safety copies do not hold it.

## Changed files
- `Backup.kt`: `ipvio_epg` in `NAMES`; `guide` in the encrypted part; `fillMissingGuide`.
- `SyncLogic.kt`: `custom` of `ipvio_epg` never travels readable and keeps its local value on restore.
- `BackupCheckLogic.kt`: the two switches are booleans.
- Tests: `GuideSettingsBackupTest` (new), `DiscoverBackupTest` (new name at the end), `SettingsFilesBackupTest` (no longer "open").

## Acceptance criteria
- Switches are carried; the address is in no readable text; old backups restore as before and keep the local guide values.

## S21-07
The proposed test already exists (`SettingsFilesBackupTest`, T-607). `ipvio_epg` moved from its "open" list into the backup.

## Risks
- A new backup restored by an older app version creates the file with the two switches only; the older restore does not know that
  `custom` stays local, so it can empty the address on that device. This applies only to restoring a newer backup with an older
  version (not tested).
- A device that only has an address (switches never touched) writes an empty entry; restoring it sets both switches to their default,
  which is what that device uses.

## Test results
`./gradlew testDebugUnitTest assembleDebug`: 4,576 tests, 0 failed, 3 skipped; build successful. `GuideSettingsBackupTest`: 9 tests.
behaviour-check 2,164 markers, 0 missing. english-check 0 findings. untranslated-check 0 findings. protected-check against
`origin/dev`: no removal; the two additions it lists come from earlier work, not from this task. Not device tested.

## Follow-up: menu path in the phone steps (from T-617)
The source text of `BackupFlowLogic.PHONE_STEPS` named the backup tile differently from the tile itself, and so did several language
columns of `DictT376.kt`. All now use the name of the tile (English and Italian "Backup" were already right). Test
`BackupPhoneStepsPathTest`. Separate commit.

## CHANGELOG
- The steps for bringing a backup over with the phone name the settings page as it is written on screen.
- Backups now include the two TV guide switches ("own guide first", "prefer guide logos"). Your own guide address can contain a login,
  so it is only included in the encrypted part of a Google Drive backup. A restore never removes or replaces an address already entered.

## Behaviour register

### B-930 The TV guide switches are in the backup (T-625)
- Expected: "own guide first" and "guide logos" are carried by every backup. An older backup without them changes nothing.
- Marker: `"ipvio_epg"` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Marker: `"ipvio_epg" to flags("own_first", "guide_logos")` in `app/src/main/java/com/ipvio/stream/BackupCheckLogic.kt`
- Test steps (**not device tested**): manual test steps 1 and 4.

### B-931 The own guide address is never in a readable backup (T-625)
- Expected: the address is only in the encrypted part of a Google Drive backup.
- Marker: `"ipvio_epg" to setOf("custom")` in `app/src/main/java/com/ipvio/stream/SyncLogic.kt`
- Marker: `.put("guide", guide` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Test steps (**not device tested**): manual test step 2.

### B-932 A restore keeps the guide address of the device (T-625)
- Expected: no restore or undo removes or replaces an address; a device without one gets it from the encrypted part.
- Marker: `private fun fillMissingGuide(` in `app/src/main/java/com/ipvio/stream/Backup.kt`
- Test steps (**not device tested**): manual test steps 1 and 3.

(For `docs/TESTING.md`: `GuideSettingsBackupTest` (9): switches in every backup, no readable address, safety copies, old backup, restore,
passphrase and playlists choice, made-up plain address, undo. Exists; run with Gradle in the cloud session.)

## Website
Row for `docs/WEBSITE.md` (backup page): "T-625: the TV guide switches are part of every backup; the own guide address only of an
encrypted Google Drive backup. With a file backup or the phone transfer, enter the address again."

## Manual test steps
1. Enter an own TV guide address, switch both guide switches on, save a file backup. Change the switches and the address, restore:
   the switches are on again, the address is the one changed to.
2. Save "Back up with playlists" to a file and search it for the guide address: not there.
3. Google Drive backup with passphrase; on a second device (or after clearing the app data) restore it with the passphrase and
   playlists: the address is filled in. Settings, Live TV shows it.
4. Restore a backup made with the released version: the guide address and switches stay as they were.

## Status
Done in code, not device tested.
