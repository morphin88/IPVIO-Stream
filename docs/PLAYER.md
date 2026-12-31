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
cached segments are read from the device; with "Larger read-ahead for movies" on, `ReadAhead.factory` sits between
`HostFailover` and this step, T-719) → `TapAwareDataSource` (`tap://` addresses of the live buffer, `LiveTimeshift.kt`)
→ `NonIdrHlsMediaSourceFactory` (HLS live channels without IDR frames) with `CuelessMkvExtractor` and the load error policy
`IptvLoadErrorPolicy` (`PlayerNet.kt`: 6 retries inside Media3 with a growing pause up to 5 s, none for final HTTP 4xx and
certificate mismatches).

### Playlist headers (T-379a)

`PlayerUaHttp.wrap` takes a `StreamHeaderHolder` per player (`StreamHeaders.bind`). `openStream` (`PlayerStream.kt`) splits the
address with `StreamHeaderLogic.split`, gives the player the clean address and puts the playlist's headers into the holder. The
`ResolvingDataSource` adds them to every request of that player (playlist, segments, keys, any host), except a playlist `Cookie`, which
goes only to the stream's own host (`StreamHeaderLogic.forRequest`); they win over the app's
User-Agent and the Stalker cookie, and a header Media3 set itself is kept. Players: main player, live preview, second picture.
`LiveTap` (OkHttp) and `MediaProbe` split the address the same way. External player, downloads (`DownloadStore.enqueue`) and the
HLS quality list of a download use the clean address and send no playlist headers (not covered). The header names, never the values,
may be shown in the report.

### 403 on third-party hosts (T-379b)

`onPlayerError` asks `StreamAccessLogic.isProviderHost` whether the stream host is a host of a shown playlist or of its backup
servers (`PlayerUaHttp.sources`). Only then does `LiveRecoverLogic.limitRetry` retry a live 401/403 quietly (4 tries, 28 s). On any
other host a 403 gets one automatic retry with a browser User-Agent (`StreamAccessLogic.BROWSER_UA`), only when the list gave no
User-Agent for the channel and only once per stream; the value is kept per host in `BrowserUa` (memory of the running session, no
storage) and `PlayerUaHttp.wrap` uses it for requests to that host. If the retry fails the value is dropped again. The final text
for a third-party 403 does not mention username or password (`playbackErrorText(..., thirdParty)`); "Connection lost - retrying"
shows only for errors without an HTTP status, otherwise "Server error (n) - retrying". Each final failed open adds one report line
(`StreamAccessLogic.reportLine`: status, playlist host yes/no, User-Agent source list/playlist/browser retry/default, header names of
the list, host only as an 8-digit tag). `LiveTap` (OkHttp) and downloads do not use the browser value.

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

- Back buffer (T-672, B-1010): `PlayerFocusBufferLogic.backBufferMs` per RAM tier (0 / 15 s / 30 s), kept from the keyframe.
  Media3 reads the length once when the player is built, so for live channels `BackBufferSourceFactory` drops played video
  again in `discardBuffer`. With the byte limit of the 1 GB to 3 GB tier the back buffer shares that limit; the T-379e raise
  counts it so that the minimum ahead is still reached where the heap cap allows.

## Audio focus (T-672)

Only the player of the player screen requests it (`PlayerHandover.obtain`, Media3 handling, default attributes); the kept
player and the Home preview do not. Short loss: paused by Media3 with suppression reason "transient audio focus loss",
resumed by itself. Ducking: 20 % volume. Permanent loss: `playWhenReady` false. The extra picture is muted while paused
for this. It is not lowered during ducking, and the multi view has no audio focus handling.

## Errors, retries and stalls

- Connection limit (T-674): `LiveRecoverLogic.BUSY_STATUSES` (407, 429, 458, 509) of the provider's server are waited out like 401/403,
  with pauses of 5, 10, 15, then 20 s, also in the live buffer (`LiveTapLogic`), and `MSG_IN_USE` is shown.
- Frozen picture (T-674): `FrozenPictureWatch` reads `renderedOutputBufferCount` every 2 s. No new frame for 8 s while the position
  moves, after frames had flowed (at least 5 per second): the player is stopped and reconnected; from the second time on a title
  `VideoDecoderSwitch` puts the software video decoders first. At most 3 times per title; not with tunneling; main player only.

- Playback error (`onPlayerError`): an audio decoder error first switches the audio track. Otherwise the player retries the
  same stream up to the limit of "Automatic retries" (`PlaybackTuningLogic.errorRetries`; normal: 3 for movies and episodes,
  50 live). Live retries are quiet for the first two tries and start at once (`LiveRecoverLogic`). A retry is planned on the
  handler and runs only if the same stream still plays (T-222). After the last retry: the link may be marked as broken
  (`DeadLinks`), another source is tried (`switchSource`), or the error text shows.
- With "Retry broken channels" on (off by default), marked Live TV channels are tried again outside the player, once a week each (T-684, `DeadRetry`): one at a time, only
  while nothing streams; only the start of the stream is read (`DeadRetryProbe`, HLS down to the newest part). A channel
  that answers loses its mark; a failed try changes nothing.
- Stuck buffering (5-second tick): buffering longer than 10 s (live) or 30 s (movies) reconnects; live without limit, movies
  and episodes up to `PlaybackTuningLogic.watchdogTries` (normal 2). Movies, episodes and catch-up reconnect through
  `reconnectStalled` (T-235): Media3 ignores `prepare()` unless the player is IDLE, so a buffering player is stopped and
  prepared again at its position (`StallReconnectLogic`). A hard stall (no data at all) is caught earlier by the 15 s read
  timeout and Media3's own load retry, which continues with a Range request.
- Nothing more happens by itself (T-489, `PlayerRecoveryLogic`): after the last reconnect of a movie or episode, after a final
  error and when a portal gives no address, `stuck` is set and the message box shows its buttons ("Try again", "Other source",
  "Previous channel", "Back"). "Try again" opens the title anew at the place reached (`openTick`). READY clears `stuck`.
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
- Live fallback (T-532, `LiveFallbackLogic`, only with "Live TV: other quality on stutter"): the next source is taken after
  10 s without a picture, after 3 failed retries of a channel that never showed one, or after 5 s of a standing picture. A
  retry after 401/403 and a lost network are waited out. Order: the viewer's own fallback channels (`LiveFallbacks`,
  `ipvio_fallbacks`: channel ID -> lines of "ID TAB title"), then the other qualities. Each source is tried once per channel
  visit. Title, guide and history stay those of the chosen channel.
- Network back (`ConnectivityManager` callback) or return from the background after an error: prepare again.
- Background: playback pauses; after 8 s in the background the decoder is released and prepared again on return (T-157).
  After 5 minutes the player also gives up the live buffer (`LiveTimeshift.park`, T-623), so nothing more is downloaded or
  written; a recording keeps its own hold. On return a new buffer is started (or the recording's buffer is joined), at the live
  picture. Until then no background event starts it again (`BackgroundReleaseLogic.mayReconnect`).

## Progress and resume

`saveProgress()` stores the position in `WatchStore` (`ipvio_watch`, "Continue watching") and per episode in `EpProgress`
(`ipvio_eprog`). It runs every 5 s while a movie or episode plays, on pause, in the background, before the next episode and
when the player closes. The 5-second tick skips the save when stream, position and duration did not change
(`ProgressSaveLogic`, T-222). Live and archive playback store no resume point.

## Preloading the next episode (T-686)

`preloadNext()` (5-second tick) queues the next episode as the second playlist item (`NextPreload`, rules in `NextPreloadLogic`) once
the running episode is completely loaded, plays and has at most 3 minutes left. `pauseAtEndOfMediaItems` is on meanwhile, so the
player never moves on by itself: the end arrives as `END_OF_MEDIA_ITEM` and goes through `onEnded` and `playEpisode` as before,
which then seeks to the queued item. Every `setMediaItem` drops it; a load error of the queued item drops it too, and the episode
opens as usual. Switch: `preload_next` in `ipvio_settings`.

## Recomposition

`pos`, `dur` and `buffered` are written every 500 ms for movies and episodes; they are read only through lambdas
(`posNow`, `durNow`, `bufNow`) in the seek bar, the mini timeline, the overlays and the next-episode pill, and through
`derivedStateOf` (`hasDur`, `activeSeg`, `showNextCard`). The distance to the live picture (`behindSec`, written every
second for live) is read only inside `LiveChipSlot` (T-222).

## Live

`LiveTimeshift.kt`: optional live buffer on the device (rewind, recording); `reconnect` kicks the buffer's connection or
prepares at the live edge. Still pictures for the home cards: first after 15 s, then every 2 minutes (`LiveStills.kt`).
The buffer (`LiveTap`, rules in `TapLogic`) stores the stream in 16 MB pieces in `cacheDir/livetap` (or, T-527b, `ipvio_livetv` / `ts_dir`, in the cache folder of a USB stick or SD card) and
drops the oldest.
It is limited by "Buffer size", or (T-527a) by "Rewind time" (`ipvio_livetv` / `ts_min`: 30 to 240 minutes). The free space
is read at every new piece: by size 400 MB stay free, by time 1 GB. A full disk deletes the oldest pieces and writes the
same bytes again; when nothing is left to delete the buffer fails and the channel plays directly. A buffer that runs only for a recording (rewinding off) never uses the rewind time. Missing pieces are
skipped. `LiveTimeshift.limitMs()` and `spaceLimited` tell the player how far back it may reach and whether space cuts it.
Several qualities of the same channel are found by base name (`LiveBundleLogic`) 0.8 s after a zap.

**Rewind bar (T-527, B-952).** With an active buffer the live controls show `TimeshiftSection` (`TimeshiftBar.kt`,
calculations in `TimeshiftBarLogic.kt`) above the recent channels. A chosen position is kept in buffer time, so it
stays put while the span moves; one `LiveTimeshift.seekBy` (or `goLive` at the right end) follows on OK, on release or
900 ms after the last step, because every seek reopens the stream. It is dropped when the controls close, the channel
changes, the focus leaves the bar or another key is pressed. The bar takes the focus only from the recent channels row
(or when that row is empty). `limitMs` and `spaceLimited` come from `LiveTimeshift`. Programme marks come from guide data that is already
loaded (`Epg.now` of the player, `Xmltv.forItem`, `EpgFull.peek`); the bar makes no request of its own, so earlier shows can be unmarked.
The buffer keeps the one connection to the provider: jumps and "live" read from the device only. After a stay in the background (T-623)
the buffer is given up and starts empty again.

## Sound checks (T-379c)

`PlayerScreen.silentAudioCheck` runs from `onTracksChanged` (live and on demand). The rule is `AudioCheckLogic.check`: audio tracks exist, none is
selected, the audio type is not switched off (Home preview) -> select the first supported track (`MAX_SWITCHES` = 2 per stream) or, when none is
supported, show the notice once per stream. Report lines carry codec, channel count and sample rate only. An `AnalyticsListener`
(`onAudioDecoderInitialized`, `onAudioTrackInitialized`) writes the decoder name and the output path (PCM or passthrough, tunneling, offload) once
per stream. `SoftAudio.available` writes one "FFmpeg audio: ..." line at its first call (first player build) with the reason when the renderer
class cannot be created, whether the native library loaded and the FFmpeg version (only for the line; they do not change the result).
Setting "Sound output" (`PlaybackPrefs.soundMode`, key `sound_mode`): Automatic = `EXTENSION_RENDERER_MODE_ON` as before; "Always decode in the app" =
`EXTENSION_RENDERER_MODE_PREFER` and an audio sink wrapper (`NoPassthroughSink`, a `ForwardingAudioSink`) that answers "unsupported" for every
compressed format, so no passthrough is chosen. The mode is part of the kept-player signature. Unverified: the 1.11.1 API names (written from memory).

## Report fixes (T-379g)

`Diag.report(msg, channel)` keeps the kind (`DiagLogic.errorKind`) and the channel tag (`DiagLogic.channelTag`, 8 hex digits) of the newest 500 errors in memory; only the player error line passes
a channel. `diagReportLines` shows `DiagLogic.summarize` as "Error summary". `StartTimingLogic.line` returns "not measurable" when onCreate or the first frame is more than 60 s after the process start.

## Buffer tuning (T-379e)

`OnDemandLoadControl.shouldContinueLoading`: when the delegate (`DefaultLoadControl`, `prioritizeTimeOverSizeThresholds` false) stopped at its byte limit, less than the
minimum buffer is loaded and the allocator holds less than `BufferTuneLogic.limit`, loading goes on. The bitrate is the larger of what `onTracksSelected` sums up from the
selected audio and video formats and what the buffer measures (`allocated bytes / buffered time` from 2 s buffered). The limit is the wanted bytes (minimum seconds x bitrate x 1.2) but at
most the larger of the plan and `heapCap` (a fifth of the heap, at most 64 MB). No change for tier 2 (no byte limit), preview mode and streams that fit their plan.
Live edge: `PlaybackSummary` counts a stall (BUFFERING after READY, playing, not within 5 s of a seek) of a live channel whose live offset is within the target offset (or 10 s) plus 2 s in
`LiveEdgeLogic.memory`; from 2 stalls on, `openStream(..., liveOffsetMs)` builds the item with `MediaItem.LiveConfiguration.setTargetOffsetMs` for HLS live channels (not catch-up, not TS).
No numbers come from device data yet.

## Playback quality line (T-379d)

`PlaybackSummary.attach` (called from `buildMainPlayer`) adds a Media3 `PlaybackStatsListener` and a small `AnalyticsListener` (decoder names, video frame rate) to the main player.
`PlayerScreen` calls `PlaybackSummary.begin` for each opened stream, the Home preview calls it with `preview = true`; a finished playback is matched to the newest
context that began before its start (`PlaybackSummaryLogic.pick`), a taken-over preview becomes the main playback. `PlaybackSummaryLogic` decides what is recorded (10 s or a
fatal error), rates it (stutter: 2 rebuffers, 5 % buffering time or 60 dropped frames per minute) and keeps the last 20 in memory. The report shows one log line per
playback plus the values "Playbacks" and "Player settings" (`diagReportLines`). Nothing is stored. Unverified: the `PlaybackStats` getter names (written from memory).

## Movie buffer line (T-719 step 1)

For movies and episodes (`!cur.live && cur.archive == null`) the report gets a second line per playback, `MovieBufferLog.line`:
`PlaybackSummary.watchBuffer` notes each rebuffer that does not follow a jump (seconds buffered when it began, seconds until it
went on), `OnDemandLoadControl` reports the app's byte limit in force, the most playout time buffered and the bitrate seen
there (announced or measured, the larger one). At the start of an interruption the buffer is nearly empty by definition, so
"at most" is the figure that says how much the buffer could hold. A rebuffer that ends in a player error is listed with "+".

## Larger read-ahead for movies (T-719 step 2)

`PlaybackPrefs.readAhead` (`read_ahead` in `ipvio_playback`), off by default. `ReadAhead.factory` hands out the data sources
behind it unwrapped while the switch is off or the device is below `ReadAheadLogic.supported` (Android 8.1, memory class 2).

`ReadAheadDataSource.open` opens the upstream as before, on the loader thread, so open errors, the backup servers and the TLS
fallback behave as before. A ring is considered when the length is known, the address is http or https, the player says movie or
episode (`OnDemandLoadControl.isMovie`) and the request carries `Icy-MetaData`, which only `ProgressiveMediaPeriod` sends (MP4,
MKV, TS in one piece; not HLS, DASH or subtitles). The first 8 MB of each open are read directly, so the short opens for header,
index or a badly interleaved file never start one. Then `ReadAheadPipe` takes the open connection: its thread reads into a
`ReadRing` in `SharedMemory` (at most 128 MB, at most an eighth of the free memory, at least 32 MB), the loader reads from the
ring. One ring at a time.

- End and errors: the thread closes the connection at the end of the file or after an error. The loader gets an error only when
  the ring is empty, the same object, so retry, source switch and messages work as before.
- `close()`: stops the thread, waits until it has closed the connection, frees the ring. Media3 closes before every new
  position, so **a jump outside the player's buffer reconnects as before**; nothing is served from the ring after a jump.
- Short memory (`Mem.trim`, which includes the app going to the background, or the system's low-memory flag, checked every 2 s by
  the thread): the ring is freed at once; the next read closes the old connection and asks for the rest at its position.

Known limits: a read that waits for a silent network ends only with the read timeout (15 s), so closing can take that long while
the line is dead. Data read ahead is thrown away on a jump or when leaving (up to 128 MB more traffic each time). An MP4 whose
sound and picture lie more than 8 MB apart would start a ring again and again (**unverified** whether such files occur).

## Display frame rate (T-270)

"Match frame rate" (`AppSettings.autoFps`) sets Media3's `videoChangeFrameRateStrategy` (`PlayerScreen.kt`): only a seamless switch. Media3 takes the rate from the format, and without one from its own estimator, which needs 15 frame durations within 1 ms of each other. `FrameRateProbe.kt` adds the case of a format without a rate: it takes the presentation times of the first 16 frames (`VideoFrameMetadataListener`), `FrameRateProbeLogic` averages the gaps (leaves out gaps under 0.6 or over 1.6 times the median, needs two thirds usable) and snaps to 23.976, 24, 25, 29.97, 30, 50, 59.94 or 60 within 1.5 %. The result goes to `Surface.setFrameRate(rate, FIXED_SOURCE)` of the player's `SurfaceView` (Android 11 and newer) on the main thread. A new stream, a seek or a stop restarts the probe; a stream where no rate is found takes back a rate this probe set before. The second picture and the previews are not probed. Not handled: a `TextureView` surface (the player uses a `SurfaceView`), interlaced streams whose decoder outputs fields (not seen, **unverified**).

### "Always" (T-379f)

"Match frame rate" has three values (`FrameRateModeLogic`): Off and Only seamless are the old `AppSettings.autoFps` (off, on); Always is the new `PlaybackPrefs.fpsAlways`
(key `fps_always`, counts only while `autoFps` is on). In Always, `buildMainPlayer` and `PlayerHandover` set Media3's strategy to off and `FrameRateProbe` asks the display
through `DisplayRate.apply`: Android 12 and newer `Surface.setFrameRate(rate, FIXED_SOURCE, CHANGE_FRAME_RATE_ALWAYS)`; Android 6 to 11 `WindowManager.LayoutParams.preferredDisplayModeId`
from `Display.supportedModes` (same resolution, lowest refresh multiple of the rate within 0.1 Hz, nothing if the current mode fits), set to 0 in `DisplayRate.restore` when the
player screen closes. The rate is the probe's, else the format's declared rate snapped to a standard rate (`FrameRateModeLogic.rateFor`), applied at the first rendered frame and
after a probe result; at another playback speed the request is given back. Fire TV's and Google TV's own system settings are unverified.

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
| Match frame rate: Always (with `AppSettings.autoFps` on) | `PlaybackPrefs.fpsAlways` | `ipvio_playback` / `fps_always` |
| Sound output (Automatic / Always decode in the app) | `PlaybackPrefs.soundMode` | `ipvio_playback` / `sound_mode` |
| Buffer mode | `AppSettings.bufferMode` | `ipvio_general` / `buf_mode` |

## Structure of the main player

Split in T-222 phase 3 as a pure move (no logic change; `docs/tasks/T-222-player-optimisation.md`). All files are in the
package `com.ipvio.stream`; the moved declarations are `internal`.

| File | Lines | Content |
|---|---|---|
| `PlayerScreen.kt` | about 1,960 | `PlayReq`; the `PlayerScreen` composable (player construction, about 90 states, local functions, the listener and tick effect, lifecycle and network effects, the key handler, video, messages, control bar, channel list and guide, the menu host with the MENU, TRACKS, SUBSEARCH, QUALITY, ARCHIVE, EPISODES, SPEED, SLEEP and ASPECT panels); `ScrubCard` |
| `PlayerScreenTypes.kt` | 25 | `Panel` (menu ids), `Flash`, `MenuEntry`, `digitOf`, `STALKER_NO_ADDRESS`, `SLEEP_MIN`, `SPEEDS`, `ASPECTS`, `STEP_OPTIONS` |
| `PlayerViewSetup.kt` | 26 | `applyStyle` (subtitle style on the `PlayerView`), `findActivity` |
| `PlayerOverlays.kt` | 105 | `LiveChipSlot`, `PlayerLoading`, `PlayerMessage`, `PlayerFlash`, `MiniSeekDock`, `NextPill` |
| `PlayerMenuLogic.kt` | 105 | which row stands on which level of the menu (T-393), place of the name below a key; no Android |
| `PlayerStream.kt` | 20 | `openStream` (also used by `LivePreview.kt`, `DualView.kt`, `LiveTimeshift.kt`) |
| `PlayerSettingsPanels.kt` | 132 | Menu panels without player state: `SubStylePanel`, `ClockPanel`, `EndTimePanel`, `SubDelayPanel`, `AvDelayPanel`, `SeekStepPanel` |

The other player menus and parts are in `PlayerPanels.kt` (`PChoiceList`, `TracksPanel`, `EpisodesPanel`, `SyncRows`),
`PlayerControls.kt` (`PSimplePanel`, `PPanelRow`, control bar parts) and `SubSearchUi.kt`. What stayed in
`PlayerScreen.kt` and why is listed in the task file (phase 3).

## Still picture on channel change (T-676)

`switchTo` copies the surface of the old live channel (`ZapFrame.hold`, PixelCopy) before the new address reaches the player; the open effect waits at most 150 ms for it. The picture is drawn over the video area with the shape of the old video and removed by `onRenderedFirstFrame`, a player error, a channel without video, a failed open, or after 8 s. Rules in `ZapFrameLogic`. DRM is not set up by the player; a surface that cannot be copied gives no picture.

## Menu levels (T-393)

`Panel.MENU` (first level), `Panel.MORE` and `Panel.SECOND` (running second picture) are drawn by one branch in `PlayerScreen.kt`; the rows come from
`PlayerMenuLogic`. `openPanel(p, parent)` remembers the parent and the parent of the parent (`panelParent`, `panelGrand`), `closePanel` goes back one level.
Each level keeps its last row (`menuSel`, `moreSel`, `secondSel`), so the cursor returns to it.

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
