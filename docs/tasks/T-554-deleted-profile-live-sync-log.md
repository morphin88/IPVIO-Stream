# T-554 A deleted profile leaves nothing that acts on the next one

Findings S1-01 and S1-08 (`docs/audit/stage-1-start.md`), S3-02 (first half), S3-11 and S3-15 (`docs/audit/stage-3-stored-data.md`).

## Goal
Deleting a profile and adding a new one never deletes anything on another device, and the new profile starts empty. What the app
writes while it changes the profile stays in the old profile.

## Cause (from the code, not reproduced on a device)
- **S1-01, S3-02:** the logs of live sync are in one file for all profiles, `ipvio_livesync`, with keys such as `ipvio_lib_p1/favs`.
  `Profiles.remove` cleared the profile's own files only. The next new profile gets the same number. Its empty lists were compared with
  the old log, every old entry counted as deleted now, and live sync sent that to the other devices.
- **S3-11:** `Profiles.add` cleared nothing. Files under the new number, left by an older version or by a restored backup that does not
  name the profile, belonged to the new profile, including the Trakt sign-in and the PIN.
- **S3-15:** one `commit()` per file in the click on "Delete", 43 files, also for files that did not exist.
- **S1-08:** `switchTo` changed `active` at once, but the old process still runs for a moment. A write in that time put the old profile's
  data into the new profile's file.

## Change
- `remove` also deletes the live sync logs of exactly this profile. `ProfileFilesLogic.liveLogKeys` compares the file part of the key with
  `_p<id>` at its end: 1 matches neither 10 nor 21, and the main profile is never matched.
- `add` clears the same files for the new number before the profile is stored, unless the stored list already names it (a backup
  restored in this process). This also covers logs left by a profile that was deleted before this fix.
- Files are emptied with `apply()`, and only when they hold something. The click waits for one write, the profile list. `add` waits
  until the emptied files are on the storage, so nothing returns when the process ends right after it. If the process ends between
  "Delete" and the writes, the next `add` clears the rest.
- `active` stays as it is until the process ends. The number for the next start is kept separately (`nextStart`) and is what `save`
  writes, so a later save does not undo the switch. The profile that is being switched to cannot be deleted.

No file name, key or format changed.

## Affected files
`Profiles.kt`, `ProfileFilesLogic.kt` (new); tests `ProfileStoredDataTest.kt`, `ProfileFilesLogicTest.kt` (both new).

## Acceptance criteria
Steps of B-834 pass.

## Risks
- With live sync on, a new profile with the same number takes over the lists that another device has under this number. Before, it deleted
  them there. Known from T-526 (profiles are matched by number), see the plan below.
- A backup with favorites or history only, from a device with more profiles, leaves files of profiles that are not in the list. Until now a
  profile added later showed them by chance; now it starts empty. To get those profiles back, restore the settings as well.
- Data already deleted on another device by this fault does not come back.
- The wait in `add` is short in the normal case (nothing to write). Directly after "Delete" it can take as long as the writes that
  are left. **Not measured on a device.**
- Two comments in files that this task does not own now describe the old order ("a switch changes it before the old process ends"):
  `HomeScreen.kt` at the home snapshot and the KDoc of `PlaylistStore.writeHomeSnapshot`. The checks there still hold; they are no longer
  needed for a switch.

## Not done: plan for a counter of profile numbers (second half of S3-02, needs approval)
- **Problem left:** a number is given again after its profile was deleted, and live sync matches profiles by number only.
- **Change:** a new key `next_id` (Int) in `ipvio_profiles`: the lowest number never given on this device. `add` uses the larger one of
  `next_id` and the highest number in the list plus one, and stores the result plus one. A missing key means today's rule, so nothing is
  migrated. Older app versions ignore the key and keep it, because `save` does not clear the file.
- **Also to change:** the restore clears `ipvio_profiles` before it writes (`Backup.restoreText`), so an older backup would remove or lower the
  counter. It has to keep the larger value. `defaultName` shows the number plus one: with two profiles the new one could be called
  "Profile 7". Names would have to count the profiles, or stay with the number.
- **Numbers above 4:** file names, home snapshots and downloads only use the number as a suffix or in a pattern for any number
  (`scopedName`, `HomeSnapshotLogic`, `DownloadLogic.folderName`, `SyncLogic.baseName`). The limit of five counts the list, not the number.
- **What it does not solve:** each device has its own counter. If device A deletes profile 1 and gives number 2, and device B already has
  another profile 2, the two are matched. And a user who deletes a profile and adds it again to match the other device no longer gets
  the same number, so the two stop syncing.
- **Files:** `Profiles.kt`, `Backup.kt`, tests. **Risk:** medium, because of the last point.
- **Recommendation:** not on its own. Decide first how profiles are matched between devices (for example a random identity per
  profile, or a choice when live sync is switched on). With this fix nothing is deleted on another device any more, so it can wait.

## Test results
- `ProfileStoredDataTest` was first run against the old code: 6 of 12 tests failed (logs stay, new profile not empty, writes during a switch,
  one write per file, two cases of a process that ends early). With the change all pass. Taking out the wait in `add`, the check of the
  stored list or the protection of the switch target makes one test fail each.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,816 tests (16 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,815 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- The preference files in the tests are a stand-in. That Android's `commit()` waits for earlier `apply()` calls of the same file is its
  documented behaviour, not tested here.
- Not run: device, two devices with live sync, the real restart, the time that "Delete" takes on a Fire TV.
- Older register entries touched: B-289 (steps 7 and 8) and B-801 (step 7). Their markers are unchanged; steps not run.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- Live sync: deleting a profile and adding a new one no longer deletes the favorites, My list, history and resume points of the profile with the same number on your other devices. The new profile takes over the lists that another device has under this number (T-554, B-834). Not device tested.
- Profiles: a new profile now always starts empty, also when files of an earlier profile were left on the device, for example after restoring a backup (T-554, B-834). Not device tested.
- Profiles: deleting a profile waits for one write instead of one per settings file, and what the app saves while it changes the profile stays with the old profile (T-554, B-834). Time not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
### B-834 A deleted profile leaves nothing that acts on the next one (T-554)

- Expected: deleting a profile also deletes its live sync logs, and only its own. A new profile with the same number deletes nothing on the other devices; with live sync on it takes over the lists that another device has under this number. A new profile starts empty (no lists, no Trakt sign-in, no PIN), also when files were left under its number. While the app restarts for another profile, everything it still saves goes into the old profile. The main profile, the active profile and the profile being switched to cannot be deleted.
- Marker: `val logs = ProfileFilesLogic.liveLogKeys(live.all.keys, id)` in `app/src/main/java/com/ipvio/stream/Profiles.kt`
- Marker: `if (id !in ProfileFilesLogic.ids(meta(c).getString("ids", null))) { clearFiles(c, id); awaitEmptied() }` in `app/src/main/java/com/ipvio/stream/Profiles.kt`
- Marker: `.putInt("active", nextStart)` in `app/src/main/java/com/ipvio/stream/Profiles.kt`
- Marker: `if (id <= 0) emptyList() else keys.filter { it.substringBeforeLast('/', "").endsWith("_p$id") }` in `app/src/main/java/com/ipvio/stream/ProfileFilesLogic.kt`
- Test steps (**not device tested**): 1. Two devices with the same Google account and playlist, live sync on, both with a second profile that has favorites and history on both. Device A: switch to the main profile, delete the second one, add a new one, open it and wait two minutes. Device B: the second profile still has its favorites, My list and history. Device A: the new profile shows the lists of device B. 2. One device without live sync: give the second profile favorites, a PIN, a sports favorite and a Trakt sign-in, delete it, add a new one at once and switch to it: none of them is there. 3. Three profiles: delete the third one; the second one and the main profile keep everything. 4. Switch between two profiles several times, also right after adding a favorite: each profile keeps its own lists. 5. On a Fire TV, delete a profile that was used a lot: the page does not stand still.

### docs/TESTING.md
| T434 | A deleted profile leaves nothing behind (T-554): `ProfileStoredDataTest` runs `Profiles` on preference files that keep memory and storage apart (live sync logs and files of exactly the deleted profile, a new profile starts empty, files of a profile restored in this process stay, nothing returns when the process ends right after "Delete", "Add profile" or "Switch", one waiting write per deletion, writes during a switch stay in the old profile, a later save keeps the switch, an empty log deletes nothing in the merge), `ProfileFilesLogicTest` (profile 1 is not 10, 11 or 21, never the main profile). Two devices with live sync and the restart: device only, steps in B-834 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-554 (B-834, TESTING T434): deleting a profile clears its live sync logs, a new profile starts empty, a profile switch no longer writes into the new profile's files. Plan in the task file: counter for profile numbers (recommendation: decide the matching between devices first). Open: device test with two devices.

## Status
Done in code, not device tested.
