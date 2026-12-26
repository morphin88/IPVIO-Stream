# T-622 No stream address in backups and the live sync

Status: **built, unit tests and debug build run; not device tested.**
Plan P-3 of `T-564-plans-from-the-audit.md` (finding S3-05). Change to exported data and playback start approved by the maintainer.

## Goal
The stream address of "Continue watching" (with the Xtream login) does not leave the device; resuming keeps working.

## Change
- `PortableResumeLogic.kt` (new, no Android imports): empties `u` on the way out, keeps a local address on the way in.
- `Backup.kt`: file backup, Wi-Fi transfer and Drive backup are written without the addresses. The two safety copies
  (before restore, before an automatic merge) stay local and keep them. A restore keeps the local address of an entry that
  arrives without one (same id, season and episode).
- `LiveMergeLogic.kt`: the live file carries no addresses, also from stored merge bases. A merge gives a record without
  address the local one before the new base is made, so it is not seen as a change and is not stamped again.
- `MainActivity.kt` (`start`): an empty address starts nothing and says why. Both texts exist already in all languages.
- `Store.kt`, `Playback.kt`: an empty address is not treated as "another language version".
- The stored data of existing users is not rewritten. No key or file renamed. `u` stays in every entry, because older
  versions require it.

## Decisions taken (safer recommendation)
- All addresses are removed, not only those that look as if they contain a login (M3U tokens, Stalker commands).
- Unlike pull request #380, the local list is not rewritten.
- The local address is only kept for the same episode: the one of another episode would play the wrong one.
- A list that cannot be parsed is exported as empty; nothing unchecked leaves the device.

## Other exported lists
Favourites, watch list, history, channel lists, fallbacks, reminders, sport corrections and imported lists hold ids
(a hash of the address for movies and channels) and titles, no addresses. The custom guide address (`ipvio_epg`) is not in the
backup list. Playlists with logins are only in "with playlists" backups, as before.

## Acceptance criteria
- No backup or live file written by this version contains a resume address.
- Resume works after a local restore, on a second device, for a series that was not opened, for M3U and Stalker (same
  path: address from the list; Stalker is asked for the play address as always) and with old backup files.
- A title that is not in the list keeps its entry.

## Risks and known limits
- On a second device (or after a reinstall) a movie watched in another language version resumes in the title's own language.
- Resume needs the episodes of a series; when they cannot be loaded and the device has no stored address, the app says
  "The episodes could not be loaded. Check your connection or account."
- A title that is not in the current list is not shown in "Continue watching" (as before); the entry stays stored.
- An older app version that receives an entry without address cannot resume a series episode it would have played from the
  stored address.
- Files already written keep the addresses (`docs/SECURITY.md` item 20).
- Not part of this task, seen while reading: resume from the phone or the "Continue" colour key uses only episodes that are
  already loaded (`MainActivity.kt`, `RemoteHub.playReq`).

## Test results
- `./gradlew testDebugUnitTest assembleDebug`: 4567 tests, 0 failures or errors, 3 skipped; `PortableResumeLogicTest` 11 of 11; debug APK built.
- `behaviour-check.sh` 2164 markers, 0 missing; `protected-check.sh` nothing removed; `ui-check.sh`, `focus-check.py`,
  `untranslated-check.py` no findings; `english-check.sh` nothing from this change.
- Not covered by tests: the start of playback in `MainActivity` (message and load order). No device test.

## Documentation needed
`docs/SECURITY.md`, `docs/GOOGLE_DRIVE.md` (done). The texts below go into the shared files.

## CHANGELOG
- Backups and the Google Drive live sync no longer contain the stream addresses of "Continue watching", which for Xtream
  include your user name and password. The address is taken from your playlist when you resume. Backup files made before
  this update still contain them.

## Behaviour register
### B-921 Backups and live sync carry no resume address (T-622)
- Expected: file backup, Wi-Fi transfer, Drive backup and live-sync file contain resume points without stream address; the
  stored list on the device is unchanged.
- Markers: `PortableResumeLogic.exportable(n, stored)` in `Backup.kt`; `PortableResumeLogic.strip(log)` in `LiveMergeLogic.kt`.
- Test: create a backup with something in "Continue watching", open the file, search for your user name: not found.

### B-922 Resume works without a stored address (T-622)
- Expected: a resume point from a backup or another device starts at its position, a series after loading its episodes.
- Markers: `item.url.ifBlank { e.url }` and `LazySeries.full(item0)` in `Store.kt`; `LazySeries.load(ctx, item)` in `MainActivity.kt`.
- Test: steps 2 to 4 below. **Not device tested.**

### B-923 An entry without address never empties a local one (T-622)
- Expected: restore and live merge keep the address stored on the device for the same episode.
- Markers: `PortableResumeLogic.keepAddresses` in `Backup.kt`; `PortableResumeLogic.fill` in `LiveMergeLogic.kt`.
- Test: `PortableResumeLogicTest`; restore a fresh backup on the same device and resume.

### B-924 Nothing to play is said, the entry stays (T-622)
- Expected: no address and no episode in the list: a message, no empty player, the entry stays in "Continue watching".
- Markers: `PortableResumeLogic.missing` in `MainActivity.kt`.
- Test: step 5 below. **Not device tested.**

## Website
No page changes: no new function, operation or message text. (If a page describes what a backup contains: add that
"Continue watching" is saved without stream addresses.)

## Manual test steps
1. Watch a movie and an episode for a minute each. Settings > System > Backup > File: create the backup. Open the file and
   search for the Xtream user name and password: neither is found.
2. Restore that backup on the same device: both resume at their position.
3. Restore it on a second device with the same playlist (or after deleting the app's data): both resume; for the series
   do it right after the start, without opening the series first.
4. Two devices with live sync: watch on A, resume on B, watch on, resume on A. Repeat once with M3U or Stalker if available.
5. On B use a playlist that lacks the episode, then resume: a message appears and the entry is still there.
6. Restore a backup file made before the update: resume works as before.
