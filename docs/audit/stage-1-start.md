# Audit stage 1: start, profiles, app shell

- Read at commit `11d65ea` (`origin/audit/night-2026-12-24`), app 1.5.8.
- Read completely: all 46 files of stage 1 (`stage-files.py 1`) and `AndroidManifest.xml`. Files not read: none.
- Callers outside the stage were read in the parts that matter for a finding, not completely.
- Everything here comes from reading the code. Nothing was built, run or measured. **unverified** marks what is not proven.
- Paths without a folder are in `app/src/main/java/com/ipvio/stream/`.
- Column "Limit?": "yes" = the proposal touches a limit of the audit (visible change, stored data, removed function) and needs a plan or a decision.

Findings: critical 0, high 2, medium 6, low 14.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S1-01 | Profiles.kt:142-168, LiveSync.kt:39, 171, 203, 252-255, 296, LiveSyncLogic.kt:43-48 | Data | high | Deleting a profile leaves its live sync logs. A new profile gets the same id, its empty lists count as "everything deleted", and live sync carries that to the other device. | In `remove`, also delete the `ipvio_livesync` entries whose file part ends in `_p<id>` | Low: only data of the deleted profile. The new profile then takes over the lists that the other device has under the same number (known from T-526: profiles are matched by number) | no for the clean-up, yes for matching by number |
| S1-02 | MainActivity.kt:466-471 (11 uses), PlaylistStore.kt:64, Models.kt:144 | Speed, main thread | high (cost not measured) | Every list change compares old and new channel list with `==`, on the main thread, at least once per use of `LaunchedOnList` | Compare by identity in `LaunchedOnList`; keep the one structural check at the write in the store | Low: an equal list never gets past the check in the store, so the effects still run once per real change. Check the filtered getter `channels` (PlaylistStore.kt:114): it can return a new, equal list after a filter pass | no |
| S1-03 | MainActivity.kt:82-85, 151, PlaylistStore.kt:1217-1235 | Speed, start | medium | Starts with the profile picker read nothing ahead: no stored list, no home snapshot. The time in the picker is lost. | Run `list-preread` and the `savedUrl` wait also with the picker | Low to medium: wasted when another profile is chosen (the app restarts then); more memory in use behind the picker | no |
| S1-04 | Profiles.kt:171-190, 200-203 | Data | medium | A profile change ends the process without looking at `Recorder.active`: a running recording stops without a word | Ask first, or finish the recording properly before the restart | Low | yes: a question is a visible change |
| S1-05 | MainActivity.kt:341-346, Mem.kt:80, 95, Playback.kt:298, MainActivity.kt:692, 706-715 | Speed, main thread | medium | Every Home press, standby or screensaver drops the channel index and the movie source index. Only a list change builds them again, so for the rest of the process lookups go over the whole list on the main thread | Build both again in the background when the app returns, or keep them at `UI_HIDDEN` and drop them only on a real shortage | Low for building again; keeping them raises the memory in the background | no |
| S1-06 | MainActivity.kt:140 | Bug | medium | The reminder extra is read in every `onCreate` and never removed: an activity that is created again starts the reminder's channel again | Same guard as line 145 (`KeyTestLogic.honourOnCreate`) and remove the extra | Low | no |
| S1-07 | MainActivity.kt:869-876, 878-881 | Bug | medium | `AppNav.openChannel` and `RemoteHub.playReq` stay set when the id is not in the list. A later list change (for example another playlist) can start playback by itself | Time limit as for Watch Next (line 967) | Low: the limit must be longer than a slow first load | no |
| S1-08 | Profiles.kt:174, 95 | Data | medium | `switchTo` sets `active` in memory before the old process has ended. A write in that window puts lists of the old profile into the file of the new one | Write the new id to the file only and leave `active` as it is in the ending process | Low to medium: `save` writes `active`, so it needs the id as a parameter; add a test | no |
| S1-09 | MainActivity.kt:130 | Diagnostics | low | `ExitInfo.noteOnce` runs only without the picker and has no other caller: reports of users with several profiles lack device memory, process ends and the interrupted load | Drop the `!pick` condition | Low | no |
| S1-10 | ScreenAwake.kt:36, SettingsHub.kt:1054-1057 | Diagnostics | low | The history of "screen kept on" is stored in English, the report still compares with the earlier words: "off" is shown as on (seen in #504) | Compare with the values that `note` writes | Low | no |
| S1-11 | Mem.kt:123 | Wording | low | The stored crash kind of an `OutOfMemoryError` has a German addition that goes into the report untranslated | English addition; reports stored before stay readable | Low | no |
| S1-12 | MainActivity.kt:455, 690, 692 | Thread safety, speed | low | `liveMemo` is an `IdentityMemo` (main thread only), but line 692 calls it on `BgWork.io`. Line 690 filters the whole list on the main thread once per list | Compute the live list in the background once and hand it on | Low | no |
| S1-13 | MainActivity.kt:249 | Memory | low | The `frame-stats` thread is never ended: one more thread for every activity created again in the process | `quitSafely()` in `onDestroy` when it was started | Low | no |
| S1-14 | Profiles.kt:134-140, MainActivity.kt | UX | low | After a change of system language or font size the activity is created again and asks for the profile again | Ask only when `savedInstanceState == null` | Low to medium: a restored process after hours should probably still ask, and a protected profile must not open by this way | yes: decision on the PIN case |
| S1-15 | Profiles.kt:160-168, DownloadStore.kt:181-185 | Data | low | The next profile with the same id inherits the finished downloads of the deleted one (`done_list_p<ID>`, `dl_base_p<ID>`, folder `downloads_p<ID>`). T-526 notes only that they are not removed | Ask whether to delete them with the profile | Medium: deletes video files | yes |
| S1-16 | WhatsNew.kt:64-66 | UX | low | The newest notes are for 1.5.1, the app is 1.5.8: later versions show no "What's new" | Add notes for the next release, or let the pre-release check warn | Low | yes: visible text |
| S1-17 | MainActivity.kt:128 | Diagnostics | low | `CrashLog.install` runs after most of the start steps: a crash before it is not recorded | Install it first in `onCreate` | Low | no |
| S1-18 | MainActivity.kt:341-346, Mem.kt:75-84 | Memory | low | From Android 14 the system no longer sends the `RUNNING_*` levels (platform knowledge, **unverified** here), so nothing is freed while the app is in front. `Mem.trim` also leaves `SearchCache` | Free by own heap reading (`Mem.heapTight`) at known peaks | Medium | no |
| S1-19 | MainActivity.kt:252-256, FrameStatsLogic.kt | Diagnostics | low | `Frames:` counts `TOTAL_DURATION` over 16 ms as slow. In #504 that is 5,708 of 5,708 frames in the first line, but only 81 are over 50 ms, so the 16 ms number probably says little on such devices (**unverified**) | Judge by the 50 ms count, or use the deadline of the frame where Android offers it | Low | no |
| S1-20 | SettingsHub.kt:1736 | Security | low | A profile with a PIN can be deleted without its PIN | Ask for the PIN of that profile | Low | yes: visible change |
| S1-21 | LoadingOverlay.kt:154-171 | Wording | low | The hint after 15 minutes should be English first, then the app language. Both texts go through the translation, so other languages see nearly the same text twice | Show one text, or keep the first one out of the translation | Low | yes: texts |
| S1-22 | WatchNext.kt (`publish`) | Speed, main thread | low | Filters the whole list on the main thread at `onStop` and 2 s after changes. Whether also when Watch Next is switched off: **unverified** (file of another stage) | Filter in the background | Low | no |

## High findings

### S1-01: a deleted and newly added profile can empty the lists on the other device

- **Input:** live sync on (off by default) on two devices, both with a profile of the same number, say 2. On device A profile 2 is the one with the highest number. The user deletes it, adds a new profile and opens it. Device B uses its profile 2.
- **Path:** `Profiles.remove` clears the files in `SCOPED` and the home snapshot (Profiles.kt:163-165). The logs of live sync are in one common file, `ipvio_livesync` (LiveSync.kt:39), with keys such as `ipvio_lib_p2/favs` (171); they stay. `Profiles.add` gives the highest id plus one (Profiles.kt:145), so the new profile is 2 again. After the switch `LiveSync` compares the now empty list with the old log (`track(sp, ch, loadBase(...))`, 211 and 255). `LiveSyncLogic.tombstones` marks every entry of the old log that is not there as deleted **now** (LiveSyncLogic.kt:46). The newer time wins in the merge, the log is uploaded, and device B applies it (`mergeAndApply`, 296).
- **Effect:** device B loses favorites, My list, category favorites, history, resume points and episode progress of that profile, at most 500 entries per list (`MAX_TOMBSTONES`, LiveSyncLogic.kt:25).
- **Why nothing else catches it:** the log cannot tell "the viewer deleted everything" from "the file was cleared". The only safety is the automatic copy that is written before live sync applies changes; the user has to know about it. `ProfileScopedFilesTest` checks names used through `Profiles.sp`, and this file is opened directly.
- **Known?** Not in T-526, `docs/TECH-DEBT.md` or `docs/tasks/`.
- **Test for the fix:** a pure function "log keys of profile id": `_p2` must not match `_p20`, and profile 0 has no suffix. A second test with `LiveSyncLogic`: an empty list with an empty log produces no tombstones.

### S1-02: the root compares whole channel lists again and again

- **Input:** a refresh of a large playlist where only few titles changed.
- **Path:** `Item` is a `data class` (Models.kt:144), so `==` on two lists compares every field of every entry until the first difference. `rawChannels` is a `mutableStateOf` with the default policy (PlaylistStore.kt:64): one comparison at the write. Then `LaunchedOnList` runs `snapshotFlow { ... }.distinctUntilChanged()` (MainActivity.kt:469) in 11 places (595, 690, 692, 699, 701, 703, 706, 869, 878, 903, 964). Each compares once in `distinctUntilChanged` and, from memory of the Compose source, once more in `snapshotFlow` (**unverified**, no library sources here).
- **How often, over how many entries:** 11 times per list change for certain, about 22 when `snapshotFlow` compares too, plus the one in the store. Each goes up to the first different entry, in the worst case over the whole list (60,000 entries). It is short when the entries are the same objects (window kept in the database mode), when the change is at the front, and probably when the sizes differ (depends on the Android version, **unverified**).
- **Why nothing else catches it:** T-303 skips a download that did not change at all; one new movie at the end is enough to miss that. T-263 chose `==` on purpose ("like the effect key was") and does not mention the cost. T-520 is about a different problem.
- **Not proven:** how many milliseconds this takes on a weak device. A JVM test with `BigLiveList.kt` can show the ratio, not the time on a stick.

## Medium findings, short proof

- **S1-03:** `pick` is true at every cold start with several profiles while "ask at start" is on (the default), Profiles.kt:139. T-285c lists the skipped read as a limit. The reason given there, the profile is not chosen yet, no longer holds since T-526: only the last active profile goes on in this process, every other choice restarts the app, and that start has no picker and reads ahead. `preread` uses no `AppSettings`; `LangFilter.hidden`, which it needs, is set by `General.init` before. Runs once per start, over the whole stored list.
- **S1-04:** start a recording, leave with Back, open the app again and choose another profile. `RestartActivity` kills the process. The partial `.ts` file stays, its info file has no end time, and the automatic upload to Drive does not happen. No check for running recordings was found in Profiles.kt, HomeScreen.kt or SettingsHub.kt. The switch in Settings had this before; since T-526 the picker at the start has it too.
- **S1-05:** `TRIM_MEMORY_UI_HIDDEN` is 20, the limit in the code is 10, so every way out of the app counts as low memory (T-157 describes this). `Mem.trim` calls `ScreenCaches.clear()`. No caller other than MainActivity.kt:714 sets the source index and none other than 692 warms the channel index. After that, Play of a movie goes over all titles on the main thread (`Sources.withLanguages`, MainActivity.kt:741), and `byId`/`byGroup` are built while composing (PlayerLive.kt:158-159, PlayerGuide.kt:512). In the database mode a title opened from its detail page is not affected. This undoes T-069c and T-519 for everybody who leaves the app with Home. The comment on `clearIndex` names a `prepare` that does not exist.
- **S1-06:** the system hands the old intent back when it creates the activity again (font size, language, return after the process ended). Lines 143 and 145 protect the restore note and Watch Next; line 140 does not.
- **S1-07:** a reminder for a channel that is no longer in the playlist, or belongs to another one, leaves `openChannel` set. The effect runs again at each list change. For titles from the phone search that are not in the window of the database mode: **unverified**.
- **S1-08:** `Profiles.sp` uses `active` at the moment of the write. Writers that can run by themselves in the window: `SportAlerts.saveReminders` (SportAlerts.kt:127) and `DownloadStore.recordDone` (DownloadStore.kt:181-185). The window is short (until `killProcess`), so this is rare. Trakt sync, the home snapshot and Watch Next protect themselves; live sync works from the files.

## #500: profiles share watch data (T-526)

- Every file name that the code passes to `Profiles.sp(...)` is in `SCOPED` (compared by search, not by running `ProfileScopedFilesTest`). That includes Discover, smart categories and both home layouts.
- Not covered, because they do not go through `Profiles.sp`: the live sync logs (S1-01) and the downloads (S1-15).
- `KeptTitles` is shared on purpose and filtered by what the profile refers to. Shared by design and known: general settings, TV reminders, MDBList.
- The picker at the start and the switch in Settings both use `switchTo`. Choosing the profile that was active keeps its own data.
- Still open: T-526 is not device tested. Test on a device: two profiles, watch something in each, leave with Back, choose the other one, compare Continue watching, My list and favorites.

## #504: slow frames, process ended for low memory

- The "low memory" end does not point to a leak: the process was **cached** at that time and held 21 MB, 4 hours before the report. That is the normal clean-up of background apps. Two other ends were "user request". There is no crash in the report.
- The playback errors are HTTP 520 answers of the provider.
- The device has 1,919 MB RAM and counts as tier 1, so "Automatic" keeps all visual effects.
- Real slow frames (over 50 ms) are in the report, not only at the start: 81 of 5,708 (longest 1,022 ms, first line), 402 of 799 (544 ms, Live TV with 7,178 channels), 62 of 616 (604 ms), 661 of 2,167 (325 ms), 263 of 1,350 (343 ms), 84 of 278 (191 ms), 5 of 243 (82 ms). Live TV belongs to **stage 8**. The other lines do not name their screen; the log around them shows tabs 3 and 5 and the player being opened.
- S1-02 and S1-05 can add single long frames after a list change and after a return to the app. They do not explain hundreds of slow frames, and with 11,300 titles their share is smaller than in the worst case above.
- Reading the report: S1-09, S1-10, S1-11 and S1-19 make such reports harder to use.

## Known open points

- T-277 to T-281, T-283: nothing new found in the files of this stage.
- T-282: still needs a readable trace.
- T-318: why U1 took 23 s on the weak device is still open; S1-03 explains it only when the start had a picker (**unverified**).
- T-339 (P1 to P6) and T-340 (Q1 to Q4): both wait for numbers from devices.
- T-520 and TECH-DEBT 31 and 32: open, unchanged.

## Notes for other stages

- Stage 2 and 5: the log line "2.5 MB of 1238.9 MB budget" does not fit a heap of 384 MB (#504).
- Stage 8 (and 4): probe data of the Stalker guide is written to the Diagnostics log.
- Stage 14: `diagReportLines` in SettingsHub.kt writes several values untranslated into the report.
- Stage 16: about 47 frames per second are drawn over 12 windows of 10 s on the screens for adding and loading a playlist (#504).
