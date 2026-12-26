# Stage 3: stored data, backup, sync, accounts

- Read at commit `a284a04` (branch `audit/night-2026-12-24-s03`), 24 Dec 2026. All 29 files of `stage-files.py 3` were read completely.
- Also opened as callers: `Profiles.kt`, `AddPlaylistRestoreUi.kt`, parts of `TransferUi.kt`, `AddPlaylistScreen.kt`, `PhoneImport.kt`,
  `PlayerScreen.kt`, `MainActivity.kt`, `SettingsHub.kt`, `PlaylistStore.kt`, `Recorder.kt`, `WatchNext.kt`, `PlayerSync.kt`, `IdAlias.kt`.
- Method: code reading only. No build, no test, no device. Times are not measured. "Unverified" marks what the code alone does not prove.
- Paths are under `app/src/main/java/com/ipvio/stream/`. Pull requests #379 and #380 were read as diffs and compared (last section).

Findings: 0 critical, 6 high, 13 medium, 11 low.

"Limit?" = does the fix touch a limit of the skill (stored keys, formats, visible behaviour, player). "Plan" = needs a plan and the maintainer.

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S3-01 | `DriveSync.kt:385-386`, `LiveSync.kt:93, 107` | Data, privacy | high | The daily Drive backup (T-205) and the live sync store their switch under the same key: `auto` in `ipvio_drive`. Switching one on switches the other on, switching one off switches the other off | Own key for the daily backup, read once from `auto` if the new key is missing | Existing value is ambiguous: which of the two did the user mean? | Plan: new stored key and a decision about existing users |
| S3-02 | `Profiles.kt:145, 160-168`, `LiveSync.kt:39, 203-256` | Data | high | Deleting a profile leaves its live-sync bases. The next new profile gets the same id, its empty lists look like "everything was deleted", and that is sent to the other devices | Remove the `ipvio_livesync` entries of the id in `Profiles.remove` **and** do not give the id away again (see S3-02 below: only the first half moves the error) | Small. Ids above 4 must work everywhere (file suffix only, checked in `Profiles.kt`) | First half no. Id counter: additive key in `ipvio_profiles`, plan |
| S3-03 | `Backup.kt:261-286`, `LiveSyncLogic.kt:43-58, 86-93` | Data | high | With live sync on, restoring a backup deletes on **all** devices what the backup does not contain | On restore, drop the live-sync bases of the restored files, so the next merge joins instead of deleting | Entries deleted since the backup can come back from other devices. That is what a restore means | No |
| S3-04 | `LiveSyncLogic.kt:86-93, 101-116`, `LiveSync.kt:252-280` | Data | high | First sync of a device: every local record gets the time "now", so old resume points and episode marks beat newer ones of the other devices | With an empty base, use the record's own time (`ts` of the resume point, the number before the bar in episode progress), never later than now | Contained in `LiveSyncLogic`, testable on the JVM. File format unchanged | No |
| S3-05 | `Store.kt:751`, `Backup.kt:126-135, 150-157`, `LiveSync.kt:218-229` | Security | high | Continue watching stores the full stream address with user name and password. It goes unencrypted into the backup "without playlists", the Drive backup without password and the live-sync file | Blank `u` on export and in the live logs, as in #380 | Resume of a series whose episodes are not loaded uses `u` (`Store.kt:763, 768`); it must load the episodes first | Plan: touches playback start |
| S3-06 | `DriveRecUpload.kt:19-45`, `DriveSync.kt:344-382` | Bug | high (**unverified** on a device) | A recording upload longer than about 10 minutes is stopped by the system, starts again from byte 0, and never gets marked as uploaded | Long-running worker (`setForeground`) or keep the upload address and continue; check for cancellation in the loop | New notification or a stored upload address | Plan |
| S3-07 | `DriveSync.kt:364-379`, `DriveRecUpload.kt:33-34` | Bug, data | medium | Upload progress ignores what Drive confirmed. A partly stored piece is skipped, and a 308 on the last piece counts as finished, so the list shows "In Drive" for an incomplete copy | Continue at the byte Drive confirms, finish only on 200 or 201 (#379) | Small, #379 has the test | No |
| S3-08 | `Backup.kt:261-294` | Data | medium | A damaged backup is written in part. Files are checked and written one by one; an error in file 20 returns "not valid" after 19 files were replaced, and the app does not restart | Read and check every value first, then write | Small | No |
| S3-09 | `Backup.kt:308-317` | Crash | medium | The type of a value is not checked. A known key with another type (for example `active` in `ipvio_profiles` as text) makes `getInt` throw at every start; `Profiles.init` and `General.init` run unprotected in `MainActivity.onCreate` (lines 63, 73), so only deleting the app data helps | Skip a value whose type differs from the stored one, and check the few keys read before the first frame | List of types must be right | No |
| S3-10 | `DriveUi.kt:300-314`, `BackupUi.kt:78-86, 120-123`, `AddPlaylistScreen.kt:146-154` | Data | medium | Leaving the page while a restore runs: the files are written, but the restart never comes. The old lists in memory are written over the restored ones | Run restore and restart in a scope that outlives the page | Small | No |
| S3-11 | `Backup.kt:262-286`, `Profiles.kt:142-149` | Data of another profile | medium | A restore can leave files of profiles that are not in the list. The next new profile with that id inherits them, including Trakt sign-in and PIN | Clear all `SCOPED` files of the new id in `Profiles.add` | Small. Also closes the open risk in T-526 | No |
| S3-12 | `Backup.kt:262-286`, `SyncLogic.kt:38-54` | Data of another profile | medium | Restoring only favourites or history matches profiles by number. The backup's profile 1 replaces the local profile 1, whoever that is | Show the profile names, or match by name | Visible change | Plan, same decision as the live sync by number (T-526) |
| S3-13 | `LiveSync.kt:344-354, 206-229, 252-335` | Speed | medium | Live sync builds and merges its JSON on the main thread, during playback up to once a minute | Copy the lists on the main thread, do the JSON on a worker, write back on the main thread | Race between copy and write back; keep the mutex and compare before writing | No |
| S3-14 | `LiveSync.kt:387-390`, `Backup.kt:336-342` | Data, speed | medium | The safety copy before a merge is written on every pull with news, also when the merge changes nothing. While another device plays, that is a full export of all profiles every minute, and the one copy worth keeping is overwritten | Plan the merge first, write the copy only if something changes | Small | No |
| S3-15 | `Profiles.kt:163` | Main thread | medium | Deleting a profile runs 43 `commit()` calls in the click handler, one file each | `apply()`, or a worker; keep one `commit()` for the profile list | Order: the list is saved last, so a power cut leaves an empty profile, not a mixed one | No |
| S3-16 | `AddPlaylistRestoreUi.kt:100` | Main thread | low | `DriveSync.passphrase(ctx)` stands in the composition without `remember`: one keystore decryption on the main thread per recomposition of the restore panel, for example on every status text. Only when a sync password is stored on this device | `remember` it, better read it off the main thread | None | No |
| S3-17 | `TraktSync.kt:54`, `TraktAuth.kt:87-96`, `MainActivity.kt:616` | Main thread | medium | `TraktAuth.isConnected` decrypts with the keystore and parses JSON on the main thread, once per start for Trakt users (12 s after the start) | Check only that a stored token exists, decrypt in the worker | An unreadable token then shows up in the worker, which handles it | No |
| S3-18 | `TraktSync.kt:98-100, 179` | Bug | medium | Offline with an expired token: "Trakt refused the sign-in, please connect again". The network error is reported as a refusal. HTTP 408 and 429 count as a refusal too | Use `lastRefused` here as in line 130; only 400 and 401 are a refusal | None. The text exists already | No |
| S3-19 | `Store.kt:602-603, 711, 791`, `PrivateCats.kt:50, 74`, `MainActivity.kt:703` | Privacy | medium | Private titles are recognised by an id list made from the titles in memory. In database mode with a large list, a private title outside that window is recorded in history and Continue watching | Check category and kind of the opened title (`PlaylistStore.noteOpened` has it), not only the id | Small | No |
| S3-20 | `LiveSync.kt:252-335`, `WatchNext.kt:58-73` | Privacy | medium | Merged entries are not checked against this device's private categories. A title that is private here but watched on another device arrives in history, and its card can appear on the Android TV home screen | Filter when showing (`WatchNext`), not when merging, otherwise the merge deletes it elsewhere | Small | No |
| S3-21 | `Backup.kt:94, 257` | Not atomic | low | `ipvio_backup.json` and the safety copy are written in place. A power cut or full storage leaves half a file and destroys the previous good one. `saveAutoSafety` already uses a temporary file | Temporary file and rename, for both | None | No |
| S3-22 | `Backup.kt:283, 304, 329` | Data | low | The result of `commit()` is ignored. With full storage the restore reports success, the app restarts, and the old data is back | Return an error when `commit()` is false | None | No |
| S3-23 | `Backup.kt:59, 91-96, 217, 237` | Data | low | Export has no size check, restore refuses more than 4 MB. Whether a real backup gets that large is **unverified** (up to 5 profiles with 400 series each, plus imported lists) | Check the size on export and say so | New text | Text: plan |
| S3-24 | `Backup.kt:246`, `BackupUi.kt:82`, `TransferUi.kt:53` | Bug | low | A Drive file loaded by hand or over Wi-Fi has encrypted playlists. They are skipped without a word and the restore says "done" | Ask for the password or say that playlists were left out (#380 returns an error) | New text | Text: plan |
| S3-25 | `Backup.kt:347-352` | Dead code | low | `undoLastAutoSync` and `autoUndoAvailableAt` have no caller. The KDoc of `LiveSync` (line 31) says that the last merge can be undone; no screen offers it | Offer it, or correct the text | Visible change | Plan |
| S3-26 | `LiveSync.kt:375-389` | Bug | low | A file is noted as read before the safety copy is written. If the copy fails, the change is not merged until another file changes or the app restarts | Set `seen` after the merge | None | No |
| S3-27 | `TraktSync.kt:78-91, 145-154, 188` | Race | low | "Disconnect" during a running sync: the sync goes on, writes the Trakt categories again and, after a token renewal, stores the sign-in again | Stop the job, or check before each write that the token is still stored | None | No |
| S3-28 | `PlayerScreen.kt:788`, `Store.kt:749-754, 845-855` | Load | low | Every 5 seconds of a movie, both `ipvio_watch` and `ipvio_eprog` are rewritten as a whole file (up to 400 series). `apply()`, so off the main thread | Longer tick, and always save on pause, stop and episode change | After a power cut the position is older by the length of the tick | Player: contained fix only |
| S3-29 | `BackupUi.kt:81-82`, `AddPlaylistScreen.kt:149-150` | Memory | low | A picked file is read completely before its size is checked. The picker shows every file type; a video of several GB runs into the memory limit (caught, but the app comes under pressure) | Stop reading after 4 MB (#380 has it) | None | No |
| S3-30 | `Backup.kt:212` | Security | low | `known()` accepts any text after `_p`, for example `ipvio_lib_p1/x`. Android refuses the slash with an exception, which ends in S3-08; other names only create useless files | Accept digits only (`SyncLogic.baseName(n) in NAMES`) | None | No |

## High findings

### S3-01 One key for two switches
- **Input:** a user connected to Drive switches "Back up automatically every day" on.
- **Path:** `DriveUi.kt:145` calls `setAutoBackup`, which writes `auto` = true into `ipvio_drive` (`DriveSync.kt:34, 386`). `LiveSync` uses the
  same file (`DRIVE_PREFS`, `LiveSync.kt:41`) and the same key (`isOn`, line 93). Its poll loop runs in every app session, connected or not
  (`start`, `onForeground`, lines 112-139), and asks `enabled()` on each round. Within a minute it merges the live files of the other
  devices into the active profile, and from the next change on it uploads favourites and history. Both parts are on by default (lines 94-95).
- **The other way round:** live sync off (`LiveSync.kt:107`) also sets the daily backup off. `DriveBackupWorker` then returns success without
  a backup (`DriveAutoBackup.kt:24`), and the next start removes the job (line 54). No error line appears. The user believes in a backup
  that no longer exists.
- **Why nothing catches it:** each switch keeps its own `remember` state on the page (`DriveUi.kt:117, 138`), so the coupling shows only after
  the page is opened again. T-205 calls them "separate switch"; no test covers the keys, no document mentions the shared key.
- It also makes S3-02 to S3-05 reachable for users who never chose live sync.

### S3-02 A new profile deletes the old profile's data on other devices
- **Input:** live sync on, two devices with profile 1. On device A profile 1 is deleted and a new profile is added and opened.
- **Path:** `Profiles.remove` clears the `SCOPED` files, but `ipvio_livesync` is not one of them (`Profiles.kt:56-65, 163`). `Profiles.add` gives id 1
  again (line 145). At the first merge or upload, `track` compares the old base with the empty list (`LiveSync.kt:210-212, 255`), and
  `tombstones` marks every old entry as deleted now (`LiveSyncLogic.kt:43-47`). `liveText` uploads that. On device B the deletion is newer
  than every entry (`LiveSyncLogic.kt:112`), so favourites, history, resume points and episode marks of profile 1 are removed there.
- **Only clearing the base is not enough:** the new profile would then receive the old profile's data from device B. #380 therefore clears the
  base and never reuses an id. That also needs the known rest (matching by number, T-526) to stay in mind.
- **Why nothing catches it:** device B writes a safety copy, but no screen restores it (S3-25), and it is overwritten soon (S3-14).

### S3-03 A restore deletes on the other devices
- **Input:** live sync on, device A restores last week's backup (areas favourites and history).
- **Path:** `restoreText` replaces the files (`Backup.kt:271-283`) and does not touch `ipvio_livesync`. After the restart `trackSet` and
  `trackRecords` find entries in the base that are missing now and mark them as deleted now. The next pull or upload sends that to all devices.
- **Effect:** everything added since the backup disappears on every device. The text on the page says that the chosen areas are replaced
  "on this device". Undo on device A adds the entries again with a new time, which also brings them back on the others. But a user who
  wanted the restore has no reason to press it, and the user of device B sees only that favourites are gone.

### S3-04 The first sync prefers old data
- **Input:** device A is synced and has episodes 1 to 10 of a series marked. Device B has an old state with episodes 1 and 2. Live sync is
  switched on at B. The same happens after a reinstall with an older backup, because the new installation has no base.
- **Path:** the base of B is empty, so `trackRecords` gives its record the time now (`LiveSyncLogic.kt:90-91`). `merge` takes the newest time
  (line 107), which is B's. The value of episode progress is the whole series in one line (`Store.kt:847`), so episodes 3 to 10 lose their
  marks on both devices. A resume point goes back in the same way.
- **Why nothing catches it:** the comment at `LiveSync.kt:282-286` knows that all entries get the same time and repairs the order of the list
  only. `LiveSyncLogicTest` has no case for two devices with an empty base and different values. Afterwards the rule "once seen stays seen"
  (`Store.kt:796`) does not apply to a merge.
- **Rest after the fix:** two devices that watch different episodes of one series still overwrite each other, because one line holds the series.

### S3-05 Provider login in "backup without playlists"
- **Input:** any Xtream user who has a movie or episode in Continue watching and uses "Create backup", or Drive without a sync password.
- **Path:** `PlayerScreen.kt:675` saves `cur.url`. For Xtream that is `server/movie/USER/PASSWORD/id.mp4` (`XtreamLogic.kt:71-72`). `persist`
  stores it as `u` (`Store.kt:751`). `ipvio_watch` is in `NAMES`, and `exportable` only removes PIN and consent (`SyncLogic.kt:27-31, 51`). The live file
  carries the same records (`LiveSync.kt:190, 224`).
- **Effect:** the page says that logins are only in the backup with playlists (`BackupUi.kt:114`), and `docs/GOOGLE_DRIVE.md` names the encrypted part as the
  only place for them. Users may attach such a file to an issue. `docs/SECURITY.md` does not list this.
- **Not affected:** Diagnostics and `ResumeLog` contain titles and times only. No token, code or password was found in a log of this stage.

### S3-06 Long recording uploads never finish
- **Input:** a two-hour recording of several GB with "Copy recordings to Google Drive".
- **Path:** the worker is an ordinary `CoroutineWorker` without `setForeground` (no caller of it in the app). WorkManager stops such work
  after about 10 minutes and queues it again. The upload loop is blocking and never looks at the cancellation (`DriveSync.kt:362-379`), so it goes
  on in the old process while the queue starts a new upload from byte 0. When the old one ends, `withContext` throws the cancellation, so
  `markUploaded` (`DriveRecUpload.kt:34`) is not reached.
- **Effect:** the same gigabytes are sent again and again, possibly with several copies in Drive, and the list never says "In Drive".
- **Unverified:** the 10-minute limit is the documented Android behaviour, not observed here. T-206 knows "no resume after an error", not this.

## Notes on medium findings

- **S3-07:** `offset = maxOf(offset + n, nextOffset(...))` never goes back. If Drive kept only part of a piece, the next one leaves a gap. How often
  Drive does that is **unverified**. The local file stays, but a user who trusts "In Drive" deletes it.
- **S3-10:** `rememberCoroutineScope` is cancelled when the page leaves the screen. The blocking part of `withContext(Dispatchers.IO)` still ends, then
  the cancellation is thrown and `Profiles.restart` is not called. `History`, `Library` and `WatchStore` still hold the old lists and write them
  whole with the next change. The Wi-Fi way is safe: it restarts through a `Handler`. The safety copy exists, so undo works.
- **S3-11:** backup with the main profile only, restored on a device with profiles 1 and 2: `ipvio_profiles` is replaced, `ipvio_*_p1` stays. Or: favourites
  only from a backup with three profiles, on a device with one. `Profiles.add` does not clear anything.
- **S3-13, how often and how much:** an upload runs 3 s after a favourite and at most once a minute while a movie plays. Each one reads the base of
  6 lists, writes them, then reads and writes the bases of all profiles again (`liveText`). A merge runs once per start and whenever another
  device uploaded. Episode progress is the large part: up to 400 series per profile, about 15 to 20 characters per episode.
- **S3-19:** only lists that do not fit into memory. Home filters by category, so the title is not shown there, but it is in the stored history,
  in the backup, in the live sync, in the resume log and on the Watch Next row. The page itself was not tried.

## Known, not repeated

- Live sync matches profiles by number; general settings and reminders are shared (T-526).
- The id alias of a changed login is not in the backup, so ids of movies and channels do not match on another device (T-170, "Not done").
- Plain playlists in the full backup and over Wi-Fi (`docs/SECURITY.md`, item 5). `Secrets` falls back to plain text without a keystore.
- A deleted entry can come back after 90 days (`LiveSyncLogic.kt:23`). Worth knowing: every reinstall leaves a live file in Drive that is never
  updated or removed, so this can happen without a second device.
- An upload starts from the beginning after a network error (T-206).

## Questions of the brief

- **Power cut (#367):** the preference files themselves are safe, Android keeps a copy while writing. `apply()` can lose the last changes, not a
  whole file. The playlist list uses `commit()` (T-175). Nothing in this stage explains a lost playlist. Not atomic: S3-21, and the info file of
  a recording (`Recorder.kt:142, 152`, stage 7).
- **Two writers of one file:** no case found in which the stores of this stage write one file from two threads at the same time, apart from a restore
  running next to a live merge (short window, **unverified**) and S3-27.
- **First start:** `AppSettings.init` runs up to four `commit()` calls before the first frame, only on a fresh install (`Store.kt:194-226`).

## Pull requests #379 and #380 compared with this branch

| Pull request | Found there | Here |
|---|---|---|
| #379 | Upload advances past what Drive confirmed, 308 on the last piece counts as done | Still there: S3-07. The fix is small and has a test. It does not solve S3-06 |
| #380 | Stream addresses in history, backup and live sync | Still there: S3-05. The change also has to touch the start of a resumed series (`MainActivity.kt`), which #380 does |
| #380 | Live-sync records of a deleted profile stay, ids are reused | Still there: S3-02 |
| #380 | Restore writes before everything is checked | Still there: S3-08 |
| #380 | Safety copy not atomic, result of `commit()` ignored | Still there: S3-21, S3-22 |
| #380 | No size limit on export, picked file read without a limit | Still there: S3-23, S3-29 |
| #380 | File names after `_p` not checked | Still there: S3-30 |
| #380 | Encrypted playlists skipped without a message | Still there: S3-24 |
| #380 | Full backup with playlists only with a password | Still open, known (`docs/SECURITY.md`, item 5). Visible change, needs a decision |
| #380 | PIN data in the file backup | Fixed here in another way (T-482) |
| #380 | Files of a deleted profile not cleared | Fixed here (T-526), except S3-02 and S3-11 |

Neither pull request names S3-01, S3-03, S3-04, S3-06, S3-09, S3-10, S3-11 or S3-14. #380 is older than T-482 and T-526 and cannot be merged as it is.

## Suggested order

1. S3-03 and S3-04 (contained, JVM tests possible), with S3-11, S3-08, S3-21 and S3-22 as one problem "restore".
2. S3-10, S3-07, S3-15, S3-14.
3. Main thread: S3-13, S3-16, S3-17. Then S3-18, S3-19, S3-20.
4. Plans for the maintainer: S3-01 first (small change, but it needs a decision about existing users), then S3-02, S3-05, S3-06, S3-12.
