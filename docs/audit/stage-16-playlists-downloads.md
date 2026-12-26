# Audit stage 16: add playlist, import, content choice, Simple Mode, downloads

- Read at commit `7ce85ca` (`origin/audit/night-2026-12-24`). Before writing, the branch had moved to `c386f20`; only files under `docs/audit/`
  changed in between.
- Read completely: all 29 files of stage 16 (`stage-files.py 16`). Files not read: none.
- Callers outside the stage were read in the parts that matter for a finding, not completely. For the downloads, the source of Media3 1.11.1
  (the version in `app/build.gradle.kts`) was read too: `DownloadService`, `DownloadManager`, `SimpleCache`, `CachedContentIndex`.
- Everything here comes from reading the code. Nothing was built or run on a device. **unverified** marks what is not proven.
- Paths are in `app/src/main/java/com/ipvio/stream/`. "Limit?": "yes" = a proposal or a plan, not a fix.

Findings: critical 0, high 2, medium 13, low 9.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S16-01 | `DownloadUi.kt:263-271`; `DownloadStore.kt:144-172`, `191-207`, `213-253`, `393-394` | Data | high | "Move and restart": when the page is left, or Home is pressed, while the files are copied, the restart does not come. The app goes on with an engine that was started again on the old, now deleted folder. The next new download then empties the index of the moved files, and the next start of the app deletes all of them | Run move and restart in the app's own scope like `restoreRun` (T-560); while a move runs and after it, `manager()` must not open the old folder (the list shows its last state meanwhile) | Medium: every caller of `manager()` must cope with "moving" | no |
| S16-02 | `DownloadStore.kt:213-253`, `428-443`; `VodDownloadService.kt:18-19`; register B-601 | Bug | high | Queued and interrupted downloads do not go on after a restart of the app (also after a profile switch or an update). They stand at "Waiting" until the user starts, pauses or continues any download. B-601 promises the opposite | Once the engine has read its list and something is queued, start the service (`DownloadService.start`, the app is in front then) | Medium: with one connection per login the download competes with the stream; do S16-09 first or together, otherwise downloads of another profile start here | no (ask whether it should wait while something plays) |
| S16-03 | `ListImportApply.kt:89-112`, `77-85`; `ListImport.kt:16-27` | Data | medium | A file without a single readable title empties the imported lists: any wrong ZIP or text file clears "Letterboxd", a JSON file clears "Trakt", another XML file clears "MyAnimeList". The same happens with a good file while no playlist is loaded (also from the phone page of "Add playlist"). The message says "List imported: 0 titles read" | Write nothing when no row was read, or when no title of the playlist is there to compare with | Low. The message for it must be an existing text | no |
| S16-04 | `DownloadStore.kt:158-168`, `191-207`; Media3 `DownloadService.java:596-609` | Bug | medium | After a move that failed (card removed, copy error) downloads do nothing until the app is ended, if the download service had run before in this process: the service keeps the released engine for the life of the process. New downloads stay at 0 % with a permanent notification, "Pause" and "Continue" have no effect | After a failed move restart the app too, or stop the engine without releasing it (pause, copy, compare) | Low with the restart; it must keep the message | no (the restart after a failure is visible) |
| S16-05 | `DownloadStore.kt:282-304`, `181-188`, `306-310`, `438-443` | Main thread, start | medium (time **not measured**) | Right after the first frame the main thread reads the engine's index, waits for the cache to finish listing its files (Media3 stores 5 MB per file, so 20 movies of 5 GB are about 20,000 files), and then writes the list of finished downloads once per download: every write decodes and encodes the whole list | Do the reading in the background and publish once on the main thread; write the list once for all, and only when it differs | Low to medium: the order with `onDownloadChanged` must stay | no |
| S16-06 | `DownloadUi.kt:290-299`, `314-318`, `372-385`; `DownloadStore.kt:177-178`, `382-387`, `393-405`; `DetailScreen.kt:277` | Main thread | medium (many downloads; time **not measured**) | While one download runs or waits, every row is composed again each second: the rows are no lazy list and `Entry` is a new object each time. Every pass also decodes the stored list of finished downloads. The detail page of a movie decodes it on every recomposition | Keep the decoded list in memory, keyed by the stored text; give `Entry` equality so that only a changed row is composed again | Low | no |
| S16-07 | `DownloadStore.kt:419-425` | Data, load | medium | "Retry" on a failed download deletes what is there and starts from zero after a fixed 500 ms. A movie that failed at 90 % is loaded completely again | For a single file only add the same request again: the engine goes on where it stopped (`mergeRequest`). Keep the removal for HLS and DASH, where the stored playlist can be out of date | Low | no |
| S16-08 | `DownloadUi.kt:145-149`, `192-197`, `449-471` | Bug, feedback | medium | "Pick episodes" and "Pick season" always end with "N episodes in the queue", also when every episode was refused (storage full, address not supported). The message replaces the reason, because only the last toast is shown | `startEpisodeDownload` returns whether it was queued; announce only the queued ones, none = keep the reason | Low | no |
| S16-09 | `DownloadStore.kt:217-225`, `282-293`, `393-395` | Data of one profile in another | medium | The engine's index is one for all profiles (known, T-478), its folder is per profile. What follows was not recorded: queued, paused and failed downloads of one profile are listed in every other profile, "Continue" there writes into that profile's folder, and the part already loaded stays unused in the first folder | Plan: remember the profile with each request and show and run only the own ones | Medium: stored format; downloads that exist have no mark | yes: plan |
| S16-10 | `VodDownloadService.kt:16`; `DownloadStore.kt:102-112`, `213-219`; `Profiles.kt` `init` | Data of one profile in another | medium (**unverified** how often) | The service is sticky. When Android ends the app during a download and starts the service again, nothing has read the active profile, so the engine opens the folder of the main profile. If the app is then opened in this process as profile 2, its downloads read "File missing" and new ones land in the main profile | `Profiles.init(app)` at the start of `manager()` | Low | no |
| S16-11 | `ListImportUi.kt:37-43`; `ListImportApply.kt:90-103`; `ListImport.kt:29-43`, `95-103` | Main thread, memory | medium | A picked list is read on the main thread and only then compared with the limit of 16 MB; a video of some GB runs into the memory limit (caught). A file from a cloud provider is loaded over the network there. Parsing also runs on the main thread, with three regular expressions compiled per MyAnimeList entry, and without the database the comparison with all titles too. Entries of a ZIP are unpacked without a limit | Read with `BackupCheckLogic.readLimited` and parse in the background scope that exists (`dbScope`); constant expressions; a limit per ZIP entry | Low | no |
| S16-12 | `ListImport.kt:127-143`; `HomeDb.kt:52-57`; `ListImportApply.kt:62-74`; `TraktSync.kt:159-173`; `Store.kt:819-820`; `HomeScreen.kt:289`, `787-841` | Privacy (T-028) | medium | Titles of private categories take part in the comparison of Trakt sync and list import. They are stored in the imported lists and shown in "Trakt · Watched" and in the header button, outside their category. A private title outside the in-memory list also gets a watched mark. When a title exists in a private and in a normal category, the private copy can take the mark | Leave private titles out before the comparison (`PrivateCats.filter`) and in `ImportedLists.groups`; the stored entries stay | Low | no |
| S16-13 | `AddPlaylistScreen.kt:82-83`, `182`, `202-203`; `PlaylistStore.kt:1039-1048`, `1165` | Data | medium | "Add" with the address of a playlist that is already saved deletes its stored backup servers and sets its identifier back to VLC: the form does not know the saved values and writes its empty ones. A provider that accepts only the app's identifier then answers 403 | For a saved address write these two only when the user changed them in the form | Low | no |
| S16-14 | `PlaylistStore.kt:2907-2938`; `ContentChoiceStore.kt:12`; `PlaylistMode.kt:62` | Data | medium | When the address of a playlist changes (new password or server in the edit window, or a new login from the login file, without any action), the content choice is not taken along: all other settings move, the categories left out come back. A list that was cut to fit a weak device is then loaded whole | Copy the choice and its `.cats` file to the new address before the new list is read, remove the old one after success | Low to medium: also `_only` must move | no |
| S16-15 | `PlaylistEditDialog.kt:164-167`; `PlaylistStore.kt:3570-3590`, `3608` ff., `show` (2610) | Bug | medium | Setting a login file on a playlist that is not the main one calls `load` for it. When the file holds the login that is already used, the playlist is loaded as the shown list: the app shows its titles under the name of the main playlist until the next load or start | For another than the main list read the login file and use `reloadOtherAsync` | Low | no |
| S16-16 | `ListImportUi.kt:66`; `TraktAuth.kt` `isConnected` | Main thread | low | "Import & Trakt" decrypts the Trakt sign-in while drawing: on opening, at the start and end of every sync, and when the phone server starts or stops. Same cause as S3-17 | Decide from `TraktAuth.stored`, check in the background that it can be read (as `DriveSync.init`) | Low | no |
| S16-17 | `ListImportUi.kt:39`; `ListImport.kt:21`; `ImportFiles.kt:35` | Bug | low | The name of a picked file is the last part of its address, which for the system's Downloads folder is only a number (`msf:123`). A single `watchlist.csv` then lands in "Watched", and an imported playlist gets the number as its name | Ask the provider for the display name | None | no |
| S16-18 | `ImportFiles.kt:21-28`; `PlaylistStore.kt:1204` | Storage | low | Every picked or uploaded playlist file is copied into `imports`. The copy goes only with a saved playlist: after a cancelled or failed load it stays for good, and every new try adds one (up to 400 MB each from the phone, no limit from the picker) | At the start of an import remove files that no saved or pending playlist names | Low: compare with `lists` and `pending` | no |
| S16-19 | `SettingsHub.kt:1606`; `PlaylistEditDialog.kt:37-39`; `RemoteMore.kt:57` | Bug | low | The edit window is opened by position (left open by stage 14). When the phone deletes a playlist above it meanwhile, the window changes to another playlist and drops what was typed; when it was the last one, the window closes and opens by itself after the next playlist is added | Remember the address instead of the position | Low | no |
| S16-20 | `AddPlaylistScreen.kt:49-56`, `182-190` | Bug | low | After an interrupted entry the form brings back everything but the box model of a portal and the identifier choice. "Try again" then sends the standard model and VLC | Start values from `pendS?.model` and the stored identifier; open "Advanced" when they differ | None | no |
| S16-21 | `ContentChoiceLogic.kt:47-50`; `ContentChoiceScreen.kt:254` | Main thread | low (time **not measured**) | Opening "Choose single categories" makes a search key for every category on the main thread and compiles two regular expressions for each name (some thousand names on large lists) | Two constant expressions | None | no |
| S16-22 | `BoomerSettings.kt:158-176` | Privacy, main thread | low | The channel and title picker of Simple Mode lists private categories and their titles without a hint (the simple screen itself leaves them out). It also goes through the whole list twice on the main thread when it opens | `PrivateCats.visible(all)`; build both in the background like the categories | Low | no |
| S16-23 | `Boomer.kt:251-257`; no `enableOnBackInvokedCallback` in the manifest, `targetSdk` 37 | Bug | low (**unverified**) | On Android 16 and newer the system no longer sends Back as a key to such an app (noted for the phone remote in T-160). "Hold Back for 10 seconds" then does nothing, although the settings and the way out describe it. The exit button still works | Check on a device with Android 16, then decide | None for the check | yes |
| S16-24 | `DownloadUi.kt:89-93` | UX | low | On the detail page one press deletes a finished download of several GB. In the list the same action asks (`ConfirmPill`) | Ask here too | Low | yes: visible |

## The high findings

### S16-01: a move whose page is left can cost all downloads

Input: Settings > Downloads, finished downloads on the internal storage, another place chosen, "Move and restart" pressed. During the copy
(minutes for large files, the page only says "Moving …") the user goes back or presses Home.

1. `moveTo` runs in the scope of the page (`DownloadUi.kt:266`). It calls `release()` (`DownloadStore.kt:162`), which clears `progress`.
2. The page below shows `DownloadList`, which reads `progress` (`DownloadUi.kt:295`). It is composed again and calls `entries` and `manager`
   (`DownloadStore.kt:394`): a new engine and a new `SimpleCache` open on the **old** folder, because the new place is stored only after the copy
   (`:169`). This happens in every move, also when the page stays open.
3. The copy ends, the new place is stored, and the old folder is deleted under this engine (`:170`).
4. The page is gone: `withContext` ends with a cancellation and `Profiles.restart` is never called. After Home the call is made, but Android 10 and
   newer refuse an activity start from the background (the same case as T-560, **unverified** on a device).
5. The app goes on. The list still says "Finished"; playing falls back to the network, without internet it fails.
6. The next new download goes to this engine if the download service has not run before in this process. `SimpleCache.startFile` finds the folder
   missing, creates it and calls `removeStaleSpans`: every entry whose file is gone leaves the index. `commitFile` stores that index. It is kept
   in the database under the id of the cache, and that id was copied to the new place with the files.
7. At the next start the new folder is opened with the same id. `loadDirectory` finds no name for the moved files and deletes each one.

A second "Move" without a restart in between has the same end: `release()` itself calls `removeStaleSpans` and stores the index.
If the service has run before in this process, step 6 is replaced by S16-04: the new download never starts.
Nothing else catches it. The own list of finished downloads (T-086) then shows "File missing". When the page stays open until the restart, the
move is correct: nothing writes to the index before the process ends.

### S16-02: the queue stands still after every start

Input: a season is queued, the app is closed (or the profile is switched, or an update is installed) and opened again.

`Sidebar.kt:296` calls `hasAny`, which starts the engine (`DownloadStore.kt:442`). A `DownloadManager` that is made directly begins paused
(`downloadsPaused = true` in its constructor; its documentation says that it must be resumed). Only `DownloadService.onCreate` calls
`resumeDownloads`. The app never does: there is no `resumeDownloads` and no start of the service in `app/src/main`, and `getScheduler` returns
null. So the engine reads the list, sets running downloads back to "queued" and stops there. `waitsFor` sees that the network is fine, and
the row says "Waiting" without a reason. The list also refreshes every second for as long as it is open (S16-06), and a move is refused
because of "running" downloads. It goes on as soon as any download is started, paused or continued, because that starts the service.
The comments in `Sidebar.kt:294-295` and register entry B-601 expect the opposite. T-476 checked that the entries are visible after a start,
not that they load.

## The three points noted in the state file

| Point | Result |
|---|---|
| "Move and restart" of the downloads | Holds and is worse than noted: S16-01, with S16-04 for the failed move |
| Decrypting while drawing on "Import & Trakt" | Holds: S16-16 |
| Marks of private titles stored outside memory | Holds, and the lists also show private titles that are in memory: S16-12 |

## Speed findings: how often, over how much

| ID | How often | Over how many entries |
|---|---|---|
| S16-05 | once per start, right after the first frame | all files of the downloads (one per 5 MB), and the finished downloads squared |
| S16-06 | every second while a download runs or waits and the list is open; every recomposition of a movie page | all downloads; all finished downloads |
| S16-11 | once per import | the whole file; all titles only without the database |
| S16-16 | on opening and twice per sync | one keystore call |
| S16-21 | once per opening of the categories step | all categories of the playlist |

## Suggested order

1. S16-01 with S16-04 and S16-10 (`DownloadStore.kt`, `DownloadUi.kt`), then S16-02 after a decision on S16-09.
2. S16-03, S16-12, S16-11, S16-16, S16-17 (`ListImport*.kt`, `HomeDb.kt`, `TraktSync.kt`).
3. S16-14, S16-15, S16-13, S16-20, S16-19, S16-18 (`PlaylistStore.kt`, `PlaylistEditDialog.kt`, `AddPlaylistScreen.kt`).
4. S16-05, S16-06, S16-07, S16-08, then S16-21, S16-22.

Tests that can run without a device: the rows and the empty cases of S16-03, the private filter of S16-12, the batch message of S16-08. For the
engine `docs/redesign/tools/DownloadCleanupTest.kt.txt` already runs the real Media3 engine on Robolectric; S16-01, S16-02, S16-04 and S16-07 fit there.

## Seen again, already known (not counted)

- S1-15 (a new profile inherits the downloads of a deleted one), S2-26 (content choice of a deleted playlist stays), S3-29 (a picked backup is read
  before its size is checked, `AddPlaylistScreen.kt:149`), S7-09 (6 hours per day for `dataSync` services; Media3 stops `VodDownloadService`
  by itself then).

## Unverified, one line each

- Android 12 and newer may refuse the foreground notification when the system restarts the download service in the background; Media3 passes that
  exception on, which would end the app (`DownloadService.update`).
- A downloaded movie whose name ends in "S1E" and more than ten digits would end the app when its row is opened (`DownloadGroupLogic.kt:16`, `toInt`).
- `AddPlaylistScreen.kt:45` decrypts an interrupted entry on the main thread when the screen opens (only when there is one).

## Checked, no finding

- Content choice: category names are unique in both sources (list and provider), so the grid has no equal keys. The question is answered on every way
  out; the phone page and the TV use the same answer.
- Simple Mode: all tile keys are unique, also for lists stored by older versions; the rows are built from data prepared in the background; holding
  Back up to Android 15 does not close the PIN entry when the key is let go.
- Adding: a restore survives leaving the page (T-560); a phone login, a file and the form use the same load; a load that could not start is reported.
- "Delete" of a playlist finds it by its address after waiting (T-548).
- Automatic deletion of downloads: the rules hold for a wrong clock, a missing storage card and other profiles.
