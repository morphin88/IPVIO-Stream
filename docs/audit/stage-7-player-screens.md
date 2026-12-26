# Stage 7: player screens, recording, subtitles

- Read at commit `143589b1` (`audit/night-2026-12-24`), app 1.5.8.
- All 35 files of the stage were read completely. **Not read: none.** Of other files the callers and the parts named below: `LiveTap.kt` and
  `LiveTimeshift.kt` completely, `PlayerScreen.kt` 150 to 2360, parts of `LiveSettingsUi`, `LiveTab`, `EpgFull`, `Epg`, `DriveRecUpload`, the manifest.
- Findings only, from reading the code: nothing was built, run or measured, no check script and no device. Behaviour of Android and Media3 is
  from knowledge of these systems, not from their source; where a finding depends on it, it says so.
- Left out: #478 and #479, the points of the other stage reports, T-540 to T-577 and T-564 (for example S1-04 and P-5, S6-04 and P-9, S8-19).
- Files are in `app/src/main/java/com/ipvio/stream/`. "Limit?" says whether the fix changes something the user sees; then it is a proposal.

Result: 0 critical, 4 high, 9 medium, 13 low.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S7-01 | `Recorder.kt:106-109`; `LiveTap.kt:255-262`, `166-232` | Never ends | high | A recording checks its end time only between two reads, and a read waits without limit. When the channel or the network is gone, the recording runs past its end until data comes again. | Give the read a time limit (return 0 after about 1 s, `copy` then checks the end) or a deadline. About 5 lines, JVM test with `LiveTap`. `TapDataSource.read` must keep waiting as today. | Low | No |
| S7-02 | `Recorder.kt:81-88`, `185-218`; `PlayerBuild.kt:55` | Recording ends early | high (effect **unverified** on a device) | Nothing keeps the CPU and Wi-Fi awake for a recording. The only lock belongs to the main player and ends with its playback. After leaving the player or in standby a recording can get gaps or stop. | Partial wake lock and Wi-Fi lock while `Recorder.active` has a running entry, released in `done`. `WAKE_LOCK` is already in the manifest. | Low, if S7-01 is fixed first: otherwise a hanging recording would also keep the device awake | No |
| S7-03 | `Recorder.kt:105-116`, `43-58` | Recording ends early | high (**unverified** on a device) | One recording is one file. A USB stick with FAT32 allows at most 4 GB per file. At 8 Mbit/s that is reached after about 70 minutes; the recording then ends without a word. | Continue in a second file, or refuse / warn for FAT32. Needs a plan: a second file changes the list of recordings | Medium | **Yes**: plan |
| S7-04 | `Recorder.kt:70`, `106-112`; `TapLogic.kt:28-32`; `LiveTap.kt:144-149` | Data, storage | high | Free space is checked once (300 MB) at the start. A recording then writes until the storage is full; at 8 Mbit/s that is about 3.6 GB per hour, on internal storage next to a live buffer of up to 2 GB. After that the app cannot store settings or progress either. | Ask for the free space every 16 MB or so and end the recording properly below a reserve (300 MB as at the start) | Low: the recording ends a little earlier than today | No (a message would be S7-13) |
| S7-05 | `Recorder.kt:87`, `91-95`, `128-136`, `225-232` | Crash (race) | medium (**unverified**) | `startForegroundService` followed by `stopService` before `onStartCommand` ran. Android then ends the app because `startForeground` never came. Happens when a recording ends at once (paragraph below). | Do not call `stopService` in `update`: send the start again only when something runs, otherwise let the service stop itself after its `startForeground` | Low | No |
| S7-06 | `PlayerScreen.kt:1207`, `1889-1891`, `1201-1206` | Bug, wrong recording | medium | Portal channels: while the portal is asked for the address of the new channel, "Record" still takes the buffer or the address of the channel before. It records the old channel under the new name and guide entry. When the portal gives no address, the button even starts the old channel again. | Remember for which `cur.url` the address was resolved, and do nothing in the button until they match. Do not empty `resolvedUrl`: the button would disappear under the cursor (`:1832`) | Low | No |
| S7-07 | `PlayerScreen.kt:1143-1147`; `LiveTimeshift.kt:209-222`, `83` | Bug | medium (Media3 behaviour **unverified**) | With the live buffer, a short return to the app (less than 8 s, or after a system dialog) jumps back to the place where the buffer was opened, up to the length of the buffer. | With `LiveTimeshift.active` do not call `seekToDefaultPosition()` but `LiveTimeshift.goLive(player)`; same at `:1167` | Low | No, it restores what is meant |
| S7-08 | `TapLogic.kt:50-55`; `Recorder.kt:78`, `105` | Data loss | medium | The file name has channel, title and minute only. The same name opens the existing file and empties it: two channels of the same name from two playlists recorded together write into one file; a recording stopped and started again in the same minute is lost. | Append " (2)" while the file exists, as a pure rule with a test | Very low: names of existing files stay | No |
| S7-09 | `Recorder.kt:200-204`, `214-218` | Recording ends early | medium (**unverified**) | Android 15 and newer allow a `dataSync` service 6 hours per day. Then `onTimeout` ends all recordings silently, and with `r.error` empty, so the part counts as complete. A further recording that day cannot enter the foreground; the exception is swallowed, and Android may end the app as in S7-05. | Set `error` in `onTimeout`; when `startForeground` fails, stop the service. Another service type is a manifest change: plan | Low for the first two | No / plan |
| S7-10 | `PlayerScreen.kt:2115-2137`; `PlayerControls.kt:529-545` | Lost cursor | medium (**unverified** on a device) | "Video quality": the sources are plain rows in a column that does not scroll. On a TV with 540 dp about 7 rows fit. Further sources get no height: they cannot be seen, the cursor can stand on one, and the picture tracks below have no room. | Put sources and tracks into one list that scrolls; short lists look as before | Low to medium: focus of two lists | No for short lists |
| S7-11 | `PlayerArchive.kt:72`, `171`; `EpgFull.kt:28-50`; `Epg.kt:68-85` | Network while playing | medium | Archive panel in the player: every channel the cursor passes asks at once for its full programme table. There is no pause and no brake for a held key, unlike the channel list (150 ms and `LiveHold`) and the guide. Up to 6 requests at a time next to the running stream; only what is still open is cancelled. | Cached value at once (`EpgFull.peek`), otherwise wait 150 ms and while `LiveHold.active()`, as `PlayerGuide.kt` does; report the held key here too | Very low | No |
| S7-12 | `PlayerPanels.kt:237`; `PlayerControls.kt:595-597`; `PlayerScreen.kt:686-694` | Position lost | medium | Episode list with up to 60 episodes: the running episode has a trailing text, so Right counts as OK. The cursor stands there on opening. One press of Right starts the running episode again from 0. | Swallow Right on this row, as the panel does for all other rows | Very low | **Yes**, a key: proposal |
| S7-13 | `Recorder.kt:108`, `115`; `LiveSettingsUi.kt:80-97` | Silent failure | medium | `Rec.error` decides only about the copy to Google Drive. Nobody shows it: a recording that broke off looks like a complete one. | Store the error in the info file and show it in the list; a short message when it happens | Low, new optional key | **Yes**: proposal |
| S7-14 | `Recorder.kt:91-95`, `106` | Data | low | A recording that began in the buffer first copies the older part. When it is stopped, or its end time comes, before it has caught up, the part not yet copied is lost. | On stop remember the byte reached and copy up to it | Low | No |
| S7-15 | `Recorder.kt:171-175`, `119` | Leftover | low | "Delete" on a running recording: the copy thread writes the info file again afterwards, and with the switch on queues an upload of a file that is gone. | Mark the entry as deleted and skip both | Very low | No |
| S7-16 | `Recorder.kt:69-81` | Main thread | low | Starting a recording creates folders, asks for the free space and writes the info file on the main thread, also on USB. Once per press. | Info file in the copy thread | Low | No |
| S7-17 | `PlayerControls.kt:390`; `PlayerScreen.kt:1967-1970` | Network, touch | low | Phones and tablets: dragging on the timeline calls `seekTo` for every movement of the finger, each may start a new request. | Seek at most every 250 ms and at the end of the drag | Low | Slightly, the picture follows less often: proposal |
| S7-18 | `PlayerScreen.kt:1935` | Bug | low | The button "Open externally" (off by default) hands over `cur.url`, for portals `stalker://…`, which no player can open. The menu entry (`:2294`) uses the resolved address. | Same expression as in the menu | Very low | No |
| S7-19 | `PlayerPanels.kt:214`; `PlayerControls.kt:564` | Wording | low | The episode list says "Left closes the menu", but the panel swallows Left. | Correct the text, or let Left close it | None | **Yes**: proposal |
| S7-20 | `SubSearchUi.kt:69-73`; `PlayerControls.kt:595-597` | Keys | low | Subtitle search: Right on a hit downloads it at once and counts towards the daily limit of the service. Same cause as S7-12. | As S7-12 | Very low | **Yes**, a key: proposal |
| S7-21 | `PlayerScreen.kt:1251-1262`, `1379-1388`, `1314-1320` | Wakeups | low | After the Home key the loops of the player screen (500 ms, 1 s, guide every 60 s) go on as long as the process lives. | Skip the work while `foreground` is false | Low | No |
| S7-22 | `PlayerArchive.kt:77-80` | Main thread | low (not measured) | The day text of every show of the channel is formatted while composing, twice after loading and once more for each change of day; with 14 days about 500 to 700 shows. | Group once per programme (`groupBy`), off the main thread | Very low | No |
| S7-23 | `PlayerGuide.kt:659-661`; `PlayerLogic.kt:130-143` | Main thread | low (not measured) | The guide sorts and cleans the whole programme of a channel while composing, once per row that appears; with an archive that is several days. | Clean in the loading block (`Dispatchers.Default`) | Low | No |
| S7-24 | `PlayerLive.kt:420-455`, `264-282` | Lost cursor | low (**unverified** on a device) | Long OK in "Recently watched" removes the chip that has the cursor; the same with the last favourite in the channel list. No new target is chosen. For the chips it heals when the bar hides. | Focus the neighbour first (rule of T-227) | Low | No |
| S7-25 | `MultiView.kt:66-133`; `MainActivity.kt:439` | Screen | low | The multi view gives no reason to keep the screen on. It stays on only through the general setting for browsing, which is on by default. When that is off, the screensaver starts over running pictures. | `KeepScreenOn("multi", true)` in the dialog | Very low | No |
| S7-26 | `PlaybackSummary.kt:88`; `Playback.kt:298` | Report, memory | low | The report never says "always" for the frame rate setting. `Sources.clearIndex()` (low memory) leaves up to 100 stored source lists in `dbAlts`. | Read `fpsAlways`; clear both | Very low | No |

## Paragraphs on the high findings

### S7-01 A recording never ends while no data comes

- **Input:** a recording runs, and the channel goes off air with a 5xx answer, or the router is switched off for the night.
- **Path:** `copy` asks `now < endAtMs` (Recorder.kt:106) and then calls `tap.read`. That waits in `while (at >= written)` with `lock.wait(250)`
  (LiveTap.kt:258-261) and leaves only when the buffer is closed or has failed for good. `LiveTap.run` counts 5xx and network errors as
  passing and connects again every 8 s at the latest, without a limit (LiveTap.kt:214-232).
- **Result:** service, notification, the request every 8 s and the buffer (up to 2 GB in the cache) stay, possibly for days. The same happens
  when the storage is full: `append` throws an `IOException`, which counts as a connection error, and no data comes any more (S7-04).
- **Why nothing else catches it:** the recording holds its own reference to the buffer, so leaving the player closes nothing. The limit of
  4 hours (`MAX_MS`) is only another value for `endAtMs`, checked at the same place.

### S7-02 Nothing keeps the device awake for a recording

- **Input:** start a recording, leave the player, switch the TV off or let the box go to sleep.
- **Path:** the only `setWakeMode` is in PlayerBuild.kt:55 and works while that player plays. `ScreenAwake` keeps only the screen on, and only
  while the app is in front. `Recorder` and `RecordService` take no lock. A foreground service protects the process, not the CPU or Wi-Fi.
- **Result:** gaps, or a recording that stands still until the device wakes up. How strong it is depends on the box: some never sleep fully.
  **Unverified** on a device.
- **Why nothing else catches it:** after waking up the buffer connects again, and the recording looks complete in the list (S7-13).

### S7-03 A recording on a FAT32 stick ends at 4 GB

- **Input:** storage "USB", a stick formatted with FAT32, a film or a match in HD.
- **Path:** `copy` writes everything into one `FileOutputStream` (Recorder.kt:105). At 4 GB `write` throws, `catch` sets `r.error`
  (Recorder.kt:115), and the recording is finished.
- **Numbers:** 4 GB last about 70 minutes at 8 Mbit/s and about 115 minutes at 5 Mbit/s.
- **Why nothing else catches it:** the check at the start looks only at the free space. The error is shown nowhere (S7-13).

### S7-04 A recording fills the storage

- **Input:** a stick or box with 2 to 5 GB free, a recording of an evening on internal storage.
- **Path:** Recorder.kt:70 asks for 300 MB once. The live buffer keeps 400 MB free, but only counted at its own start (TapLogic.kt:28-32).
  Nothing in the loop (Recorder.kt:106-112) looks at the space again.
- **Result:** either the recording gets the write error and ends, or the buffer gets it first and the recording hangs as in S7-01. The file stays,
  so the storage stays nearly full, and settings, progress and the database of the app may no longer be written.
- **Why nothing else catches it:** automatic clean-up never touches recordings (behaviour register), and no message is shown.

## Paragraph on S7-05 (when a recording ends at once)

`LiveTimeshift.active` is also true for a buffer that has failed for good (LiveTimeshift.kt:177 looks only at `closed`). "Record" in the seconds
before the player gives this buffer up starts a copy whose first read returns -1. `done` then posts `RecordService.update` to the main thread,
where it can run before `onStartCommand`. A target that cannot be written has the same effect, and so has "Stop recording" right after the start.
`onStartCommand` already stops the service by itself when nothing runs (Recorder.kt:205), so the early `stopService` is not needed. The window
is short.

## Looked at without a finding

- Second picture and multi view after T-557 (release, retries, background), `MultiLogic`, `SecondStreamLogic`.
- `QualityLogic`, `StallLogic`, `TrackLogic`, `AspectLogic`, `SubLangLogic`, `SubPickLogic`, `TapSeekLogic`, `PlayerTouchLogic`,
  `PlayerButtonsLogic`, `EpisodeNavLogic`.
- Timeline and clock: the position is read in small scopes, so the 500 ms step does not redraw the whole bar.
- Length of recording names: channel plus title stay within 255 bytes also in scripts with 3 bytes per character.
- Leaving the player: handler, listeners, player and buffer are released (PlayerScreen.kt:1085-1107).
- Files of downloaded subtitles are limited in number (`SubSearch.prune`).

## Suggested order

1. S7-01, then S7-04 and S7-08 (`Recorder.kt`, `LiveTap.kt`, `TapLogic.kt`; small, with JVM tests).
2. S7-05 with the first two parts of S7-09 (`RecordService` only), then S7-02.
3. S7-06, S7-07, S7-18, S7-21 (`PlayerScreen.kt`, protected area, a few lines each).
4. S7-11, S7-22, S7-23 (archive panel and guide), S7-10.
5. For the maintainer to decide: S7-03, S7-12, S7-13, S7-17, S7-19, S7-20, another service type for S7-09.
