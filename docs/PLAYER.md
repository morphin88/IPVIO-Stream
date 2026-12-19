# Player

How playback works in the code (state of T-222, December 2026). Paths are under `app/src/main/java/com/ipvio/stream/`.
`PlayerScreen.kt` and the playlist sources are protected areas (`CLAUDE.md` section 5).

## Players

| Player | File | Purpose |
|---|---|---|
| Main player | `PlayerScreen.kt` (`PlayerScreen`) | Movies, episodes, live channels, archive (catch-up) shows, recordings |
| Home and guide preview | `LivePreview.kt` | Muted live preview (home big preview, TV guide preview); at most 720p and 4 Mbit/s, no audio track |
| Second picture | `DualView.kt` (`SecondStream`) | Picture-in-picture, split screen, multi view tiles |

## Data source chain (main player)

`DefaultHttpDataSource` (redirects across http/https, 10 s connect, 15 s read) → `DefaultDataSource` →
`HostFailover.DataSourceWrapper` (backup servers of a login) → `DownloadStore.playbackFactory` (finished downloads and
cached segments are read from the device) → `TapAwareDataSource` (`tap://` addresses of the live buffer, `LiveTimeshift.kt`)
→ `NonIdrHlsMediaSourceFactory` (HLS live channels without IDR frames) with `CuelessMkvExtractor` and the load error policy
`IptvLoadErrorPolicy` (`PlayerNet.kt`: 6 retries inside Media3 with a growing pause up to 5 s, none for final HTTP 4xx and
certificate mismatches).

## Buffers

- Main player: `Mem.loadControl` with the plan of the RAM tier (`Mem.bufferPlan`: tier 0 below about 1.5 GB, tier 1 below
  3 GB, tier 2 above), scaled by the buffer mode (`BufferLogic`, Settings > Player > "Network and frame rate"). The
  automatic mode raises the level after stutter and lowers it after 5 clean playbacks of 2 minutes. The byte limit grows
  with the Java heap (12 %, at most 64 MB).
- Reserve after a seek (T-269): `Mem.loadControl` returns `OnDemandLoadControl`, a wrapper around the `DefaultLoadControl`.
  `PlayerScreen` tells it per stream whether the stream is on demand (movie, episode, catch-up: `!cur.live || cur.archive != null`).
  For those streams playback resumes after a seek only with 5 s buffered and after a rebuffer with 10 s (playback time,
  scaled by the speed), capped by the byte limit (`VodBufferLogic`). Not for live, not for the first start of a stream (the
  flag is cleared on every `prepare`) and not while paused. Not taken over from the reference: its live reserve and the larger
  movie byte cap.
- Preview and second picture: `PreviewBufferLogic` (`PlayerTuningLogic.kt`). Durations are fixed; on tier 0 the byte
  limit is 4 MB (preview) and 6 MB (PiP or split), multi view tiles 4 MB everywhere. Tiers 1 and 2: preview 6 MB, PiP or
  split without an own limit. PiP and split on tier 0 fill their minimum (4 s) before the byte limit counts
  (`secondStreamTimeFirst`), so a high bitrate does not leave a 2-second cushion; the main player keeps "size first".

## Errors, retries and stalls

- Playback error (`onPlayerError`): an audio decoder error first switches the audio track. Otherwise the player retries the
  same stream up to the limit of "Automatic retries" (`PlaybackTuningLogic.errorRetries`; normal: 3 for movies and episodes,
  50 live). Live retries are quiet for the first two tries and start at once (`LiveRecoverLogic`). A retry is planned on the
  handler and runs only if the same stream still plays (T-222). After the last retry: the link may be marked as broken
  (`DeadLinks`), another source is tried (`switchSource`), or the error text shows.
- Stuck buffering (5-second tick): buffering longer than 10 s (live) or 30 s (movies) reconnects; live without limit, movies
  and episodes up to `PlaybackTuningLogic.watchdogTries` (normal 2). Movies, episodes and catch-up reconnect through
  `reconnectStalled` (T-235): Media3 ignores `prepare()` unless the player is IDLE, so a buffering player is stopped and
  prepared again at its position (`StallReconnectLogic`). A hard stall (no data at all) is caught earlier by the 15 s read
  timeout and Media3's own load retry, which continues with a Range request.
- User-Agent (T-235): every Media3 HTTP request (player, PiP/split, live preview, media probe, downloads) goes through
  `PlayerUaHttp.wrap`, which adds the identifier of the playlist on the same host (`PlayerUaLogic`): the VLC value, the app
  identifier when the playlist opted in (#90), the MAG value for a Stalker portal, else the VLC value. The live buffer
  (`LiveTaps.open`) uses the same value. The HTTP factories must not set their own User-Agent, because that would win over
  the header.
- Server-ended live stream: reconnect after 0.8 s (only for the same stream); at most 30 ends in a row, the count restarts
  after a minute of clean playback. This is the fallback of the queued copy below (T-267).
- Seamless live reconnect (T-267, `LiveCopy.kt`, rules in `LiveCopyLogic.kt`): while a live plain-stream channel plays
  (`cur.live`, no archive, no `LiveTimeshift.active`, no Stalker portal address, content type "other", Media3 `isCurrentMediaItemLive`),
  a copy of the current `MediaItem` is added as the next playlist item once the player is READY. When the server ends the connection
  ExoPlayer plays out the buffer and moves to the copy (no `STATE_ENDED`, no decoder reset); `onMediaItemTransition` (AUTO or SEEK)
  removes the finished item and queues a new copy. One connection at a time: `MediaPeriodQueue.shouldLoadNextMediaPeriod` loads the
  next period only when the loading one is fully buffered with a known duration, and a live stream gets its duration at its end
  (`ProgressiveMediaPeriod.onLoadCompleted`), so the copy connects after the old connection closed. `setMediaItem` (zap, quality
  change, rewind, recording, `openStream`) replaces the whole playlist and so discards an unopened copy. If the player buffers at the end of an item with
  nothing loading and a copy waiting for 2.5 s, `seekToNextMediaItem` moves on by hand. Three moves within 30 s stop new copies
  (`LiveCopyLogic.tooFast`), so a provider that ends every stream after seconds is not hammered; the old path takes over.
  The copy is not queued for HLS or DASH, for movies, episodes or catch-up, for an active live buffer, or for Stalker portals
  (their stream address is valid only briefly). Retries of the copy's connection come from `IptvLoadErrorPolicy` (6 tries,
  up to 5 s apart, while the old buffer plays); when they fail the normal error path (above) reconnects at the live edge.
  Code that reads the playlist: `currentMediaItem` and `mediaItemCount` are used only in the screen's start check (same address on
  the copy) and in `BackgroundReleaseLogic`; nothing uses the item index.
- Continuous TS times (T-268, `TsSpliceExtractor.kt`, maths in `TsSpliceLogic.kt`): the player's `DefaultMediaSourceFactory` gets
  `TsSpliceExtractor.Factory(CuelessMkvExtractor.Factory(), tsSplice)`, which wraps only Media3's `TsExtractor` (progressive streams;
  HLS builds its own TS reader and is not touched). The wrapper passes the bytes through untouched and moves only the sample times of
  audio and video (text and metadata follow the offset) through a `TsSpliceLogic.Timeline`: a time more than 1.5 s (video) or 1 s (audio)
  back from the track's last sample, or more than 5 s ahead of the newest sample of any track, is a jump; it is moved to continue right
  after the newest sample, with one shared offset for all tracks. It is active only when `TsSpliceSwitch.on` (the screen sets it
  with `cur.live && cur.archive == null` next to `OnDemandLoadControl.setOnDemand`) and the connection has no length. `seek()` of the
  extractor (a restarted load) resets the time base; a reload on a clock below 0 starts at 0. State lives in the extractor, which
  Media3 creates per connection, so the queued copy (T-267) never shares it. Not done: the reference's packet filter that follows a
  new program (other PIDs or codec) and `TsResend` (drops seconds a server resends after a reconnect): with the item model each
  connection is its own item, and a drop would need state across items and a byte filter in front of every live stream (TECH-DEBT row 23).
- Stutter (rebuffering in the middle of playback, `StallLogic`): too many raise the automatic buffer for the next start.
  Movies and episodes switch to another source when "Switch source on trouble" is on; live channels switch to another
  quality only when "Live TV: other quality on stutter" is on too (`PlaybackTuningLogic.mayFallback`), otherwise they keep
  reconnecting. A switched live channel stays on the lower quality until the viewer switches channels (the tried list is
  cleared on every channel change).
- Network back (`ConnectivityManager` callback) or return from the background after an error: prepare again.
- Background: playback pauses; after 8 s in the background the decoder is released and prepared again on return (T-157).

## Progress and resume

`saveProgress()` stores the position in `WatchStore` (`ipvio_watch`, "Continue watching") and per episode in `EpProgress`
(`ipvio_eprog`). It runs every 5 s while a movie or episode plays, on pause, in the background, before the next episode and
when the player closes. The 5-second tick skips the save when stream, position and duration did not change
(`ProgressSaveLogic`, T-222). Live and archive playback store no resume point.

## Recomposition

`pos`, `dur` and `buffered` are written every 500 ms for movies and episodes; they are read only through lambdas
(`posNow`, `durNow`, `bufNow`) in the seek bar, the mini timeline, the overlays and the next-episode pill, and through
`derivedStateOf` (`hasDur`, `activeSeg`, `showNextCard`). The distance to the live picture (`behindSec`, written every
second for live) is read only inside `LiveChipSlot` (T-222).

## Live

`LiveTimeshift.kt`: optional live buffer on the device (rewind, recording); `reconnect` kicks the buffer's connection or
prepares at the live edge. Still pictures for the home cards: first after 15 s, then every 2 minutes (`LiveStills.kt`).
Several qualities of the same channel are found by base name (`LiveBundleLogic`) 0.8 s after a zap.

## Display frame rate (T-270)

"Match frame rate" (`AppSettings.autoFps`) sets Media3's `videoChangeFrameRateStrategy` (`PlayerScreen.kt`): only a seamless switch. Media3 takes the rate from the format, and without one from its own estimator, which needs 15 frame durations within 1 ms of each other. `FrameRateProbe.kt` adds the case of a format without a rate: it takes the presentation times of the first 16 frames (`VideoFrameMetadataListener`), `FrameRateProbeLogic` averages the gaps (leaves out gaps under 0.6 or over 1.6 times the median, needs two thirds usable) and snaps to 23.976, 24, 25, 29.97, 30, 50, 59.94 or 60 within 1.5 %. The result goes to `Surface.setFrameRate(rate, FIXED_SOURCE)` of the player's `SurfaceView` (Android 11 and newer) on the main thread. A new stream, a seek or a stop restarts the probe; a stream where no rate is found takes back a rate this probe set before. The second picture and the previews are not probed. Not handled: a `TextureView` surface (the player uses a `SurfaceView`), interlaced streams whose decoder outputs fields (not seen, **unverified**).

## Playback settings

| Setting | Code | Storage |
|---|---|---|
| Quality with several sources | `PlaybackPrefs.quality` | `ipvio_playback` / `quality` |
| Switch source on trouble | `PlaybackPrefs.autoFallback` | `ipvio_playback` / `fallback` |
| Live TV: other quality on stutter | `PlaybackPrefs.liveFallback` | `ipvio_playback` / `live_fallback` |
| Automatic retries | `PlaybackPrefs.retryLevel` | `ipvio_playback` / `retry_level` |
| Live preview on the home screen | `PlaybackPrefs.homePreview` | `ipvio_playback` / `home_preview` |
| Technical info on the detail page | `PlaybackPrefs.probe` | `ipvio_playback` / `probe` |
| Tunneled playback (Live TV) | `PlaybackPrefs.tunneling` | `ipvio_playback` / `tunneling` |
| Buffer mode | `AppSettings.bufferMode` | `ipvio_general` / `buf_mode` |

## Structure of the main player

Split in T-222 phase 3 as a pure move (no logic change; `docs/tasks/T-222-player-optimisation.md`). All files are in the
package `com.ipvio.stream`; the moved declarations are `internal`.

| File | Lines | Content |
|---|---|---|
| `PlayerScreen.kt` | about 1,960 | `PlayReq`; the `PlayerScreen` composable (player construction, about 90 states, local functions, the listener and tick effect, lifecycle and network effects, the key handler, video, messages, control bar, channel list and guide, the menu host with the MENU, TRACKS, SUBSEARCH, QUALITY, ARCHIVE, EPISODES, SPEED, SLEEP and ASPECT panels); `ScrubCard` |
| `PlayerScreenTypes.kt` | 25 | `Panel` (menu ids), `Flash`, `MenuEntry`, `digitOf`, `STALKER_NO_ADDRESS`, `SLEEP_MIN`, `SPEEDS`, `ASPECTS`, `STEP_OPTIONS` |
| `PlayerViewSetup.kt` | 26 | `applyStyle` (subtitle style on the `PlayerView`), `findActivity` |
| `PlayerOverlays.kt` | 50 | `LiveChipSlot`, `MiniSeekDock`, `NextPill` |
| `PlayerStream.kt` | 20 | `openStream` (also used by `LivePreview.kt`, `DualView.kt`, `LiveTimeshift.kt`) |
| `PlayerSettingsPanels.kt` | 132 | Menu panels without player state: `SubStylePanel`, `ClockPanel`, `EndTimePanel`, `SubDelayPanel`, `AvDelayPanel`, `SeekStepPanel` |

The other player menus and parts are in `PlayerPanels.kt` (`PChoiceList`, `TracksPanel`, `EpisodesPanel`, `SyncRows`),
`PlayerControls.kt` (`PSimplePanel`, `PPanelRow`, control bar parts) and `SubSearchUi.kt`. What stayed in
`PlayerScreen.kt` and why is listed in the task file (phase 3).

## Touch (phone and tablet, T-224h)

Everything below is guarded by `isTouch()`; TV and Fire TV keep the remote paths. Decisions are in `PlayerTouchLogic.kt` (JVM test), the pointer helpers in `PlayerTouch.kt`.

- Live control bar: "Channel list" and "TV guide" buttons (the remote uses Left and Right) and, with a live buffer (`LiveTimeshift.active`), a "Pause" / "Play" button.
- Gestures: the tap and double-tap detector is keyed on the playing item and the seek step on touch (`PlayerTouchLogic.gestureKey`), so `zap()` and the step are current. A tap on the picture closes an open panel or the channel list (`tapAction`); the guide is closed by its header button.
- Hide timer: every pointer event (initial pass on the root, never consumed, at most every 250 ms) counts as activity (`touchInteract`).
- Panels: `PPanelFrame` takes its maximum height in app dp (`panelMaxDp`), panels of plain rows scroll (`scroll = true`), panels with a `LazyColumn` do not. Panels, the channel list and the archive panel swallow taps (`touchSwallow`).
- Channel list: "Categories" pill and tap selection of a category. Guide: tap on a category, horizontal drag moves the time window (`dragWindow`). Archive: tap selects channel and day.
- Long press (T-224m): in the channel list a long press on a category, a channel and a "Recently watched" chip runs the long OK action (`tapOrHold` next to `favKeys` / `menuKeys`).
- Guide header (T-224m): on touch no picture hole and no preview, the header height comes from `PlayerTouchLogic.guideHeaderDp` (room for at least five channel rows, never below the title row, never above the TV value of 238 dp); the show details show only when `guideShowsDetail` allows. On touch the playing picture stays shrunk behind the dark layer (unchanged `PlayerScreen.kt`).
- Not done: short guide blocks (V12), time bubble (V16), close buttons of the error box and trailer dialog (V18), touch wording of the key hints (V20).
