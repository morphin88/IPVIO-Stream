# T-379 – Player robustness: HTTP 403 on public lists, missing sound, smooth playback (PLAN)

Status: **approved by the maintainer** (21 Dec 2026); subtasks are implemented one by one, see the status line of each.
Nothing in `app/src/main` is changed by this file.

## Trigger

User report (Android TV, 4 GB device, diagnostics report of 21 Dec):

> After reinstalling the app and adding my playlist, some channels no longer work ("lost connection"), although they
> play in another app. Some channels have no sound.

Report values: M3U address on `raw.githubusercontent.com` (public list, not an Xtream login), 12,903 channels,
"Last error: Playback: ERROR_CODE_IO_BAD_HTTP_STATUS (HTTP 403)", 112 errors since start.

## Analysis (from the code on `dev` at 615651f)

### A1 – Per-channel HTTP headers of the playlist are dropped (main cause of the 403s)

- The M3U parser (`Models.kt`, `entries()`) keeps only `#EXTINF`, `#EXTGRP` and the address line. Every other `#…` line is
  skipped. No code reads `#EXTVLCOPT:http-user-agent`, `#EXTVLCOPT:http-referrer`, `#KODIPROP:…stream_headers`,
  `#EXTHTTP:{…}`, the `http-user-agent="…"` / `http-referrer="…"` attributes or the `url|User-Agent=…&Referer=…` suffix
  (grep: no match outside `StalkerApi.kt`).
- `PlayerUaLogic.forStream` gives every host that is not a playlist host the VLC value (`VLC/3.0.21 LibVLC/3.0.21`).
  A public list on GitHub points to hundreds of third-party hosts, so all of them get the VLC value and no Referer.
- Measured on the public iptv-org lists (`streams/de.m3u`, `us.m3u`, `uk.m3u`, `fr.m3u`, read 21 Dec): 1,947 entries,
  93 `#EXTVLCOPT:http-user-agent` lines (mostly a Chrome browser value) and 17 `#EXTVLCOPT:http-referrer` lines. Those
  servers answer a request without the expected value with 403. VLC, TiviMate and similar apps send these headers, which
  explains "works in another app".
  Examples to test with: DE "AXN Black", "AXN White", "DW English" (User-Agent); US "ABC", "Bloomberg Originals",
  UK "Sky Sports News" (Referer).
- A pipe suffix in the address (`http://host/x.m3u8|Referer=…`) is today sent to the server as part of the path
  (**unverified** on a device, follows from `openStream` → `MediaItem.fromUri(url)` without any split).

### A2 – A 403 on a public list is treated like a provider connection limit ("lost connection")

- `PlayerScreen.onPlayerError` → `LiveRecoverLogic.limitRetry`: every live 401/403 is retried 4 times with 3, 5, 8, 12 s
  pauses (about 28 s). From the third try the viewer sees "Connection lost – retrying (n)", which the user reported as
  "lost connection".
- After the last try `playbackErrorText` shows "Access denied (403). Check username, password or subscription with
  your provider." A public M3U list has no user name, password or subscription, so the text sends the viewer the wrong way.
- The limit rule is right for the provider's own server (Xtream, Stalker, M3U with a login), not for third-party hosts.

### A3 – "No sound": silent playback is not detected, not reported, not handled for live channels

- `ensureAudio()` returns at once for live channels (`if (cur.live …) return`). `audioFallback()` only runs on a
  decoder **error**. When no audio track is supported or none is selected, Media3 plays the picture silently without an
  error, so nothing reacts and the report shows nothing.
- `SoftAudio.factory` uses `EXTENSION_RENDERER_MODE_ON`: the FFmpeg renderer comes **after** the platform renderers. A TV
  or box that reports AC-3/E-AC-3 passthrough (HDMI/ARC capability) gets the compressed stream sent through, and some
  setups output silence (soundbar off, TV speakers that cannot decode, tunneling on). There is no way to force decoding
  in the app.
- `org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1` runs with Media3 `1.11.1` (TECH-DEBT 12). `1.9.0+1` is the newest
  version on Maven Central (checked 21 Dec). `SoftAudio.available()` catches every `Throwable` and quietly switches FFmpeg
  off, and nothing writes that result to the report. So nobody knows whether FFmpeg audio works on users' devices.
- Typical live codecs without a platform decoder on many boxes: AC-3, E-AC-3, MP2 (DVB sources), AAC-LATM
  (`audio/mp4a-latm`, DVB-T2 sources). Whether the Jellyfin build maps LATM: **unverified**.

### A4 – Smoothness: what exists and what is missing

Exists: own load error policy (6 tries), stall watchdog (10 s live), quiet live reconnect, seamless live copy (T-267),
TS timestamp splicing (T-268), learned buffer size (T-069e), frame rate probe and "Match frame rate" (only seamless),
tunneling switch (#146), decoder fallback.

Missing:
- **No measurement per playback.** The report has no join time, rebuffer count, dropped frames or bitrate. Tuning
  without data is guessing. Media3's `PlaybackStatsListener` (in `media3-exoplayer`, no new dependency) gives all of that.
- **Byte limit before time limit on tier 0 and 1** (`Mem.loadControl`: 14 MB / 28 MB with
  `setPrioritizeTimeOverSizeThresholds(false)`). A 4K stream at 25 Mbit/s fills 14 MB in about 4.5 s, below the 10 s
  minimum. The buffer then stays shallow and a short network gap stalls the picture.
- **Frame rate switch only when seamless.** Most TVs cannot switch 60 → 50 Hz seamlessly, so European 25/50 fps
  channels play on a 60 Hz panel with judder (uneven motion), even with "Match frame rate" on.

### A5 – Report flaws seen in the same report

- "Start: onCreate 15974844 ms after process start" (about 4.4 h): the process start time source is wrong on this
  device (probably a pre-started process, **unverified**). The timing lines are useless there.
- "Errors since start: 112", but the report shows only the first log lines. There is no grouped summary (which status,
  how many channels).

## Plan (subtasks, each its own branch and pull request)

Order: T-379a and T-379b first (they fix the reported 403s), then T-379c (sound), T-379d (measurement), then T-379e and
T-379f based on the data from T-379d. T-379g at any time.

### T-379a – Send the playlist's own headers (fixes A1) – priority 1

Status: **implemented in code on branch `claude/t377a-playlist-headers`, not compiled, not device tested** (JVM `StreamHeaderLogicTest` 29/29 with kotlinc; behaviour B-432, TESTING T242).

Affected files: `StreamHeaderLogic.kt` (new, pure Kotlin), `Models.kt` (parser), `PlayerUaHttp.kt`, `PlayerStream.kt`,
`LiveTap.kt`, `LivePreview.kt`, `DualView.kt`, `LiveCopy.kt`, `LiveTimeshift.kt`, `MediaProbe.kt`, download path
(`DownloadStore`), any place that shows, copies or hands out a stream address (list to complete during implementation).

1. **Parse** in `entries()`: collect for the next address line `#EXTVLCOPT:http-user-agent=`, `http-referrer=` (also
   `http-referer=`), `http-origin=`; `#KODIPROP:inputstream.adaptive.stream_headers=` and `…common_headers=`
   (URL-encoded `k=v&k=v`); `#EXTHTTP:{json}`; the `#EXTINF` attributes `http-user-agent="…"` and `http-referrer="…"`.
   Reset after the address line, like `extGroup`.
2. **Carry** the headers in the address as a normalized pipe suffix (`url|User-Agent=…&Referer=…`, URL-encoded). No new
   field in `Item`, no new cache file, no database column: the address string only gets longer.
   - The **id stays the hash of the address as the playlist wrote it** (`IdAlias.idOf(e.url)` before the suffix is
     added), so favourites, history and resume points stay. Addresses that already have a pipe suffix in the list keep
     their id unchanged.
   - Rejected alternative: a separate header table keyed by item id. New storage format, two places to keep in sync
     (cache and database), backup question. Not worth it.
   - To check in implementation: everything keyed by the address (`DeadLinks.fail/ok`, `QualityStore`, `LiveQuality`,
     progress keys) loses old entries only for the changed addresses (about 5 % of a public list). No user data of
     Xtream or Stalker playlists changes (their lines have no such tags).
3. **Split before use**: `StreamHeaderLogic.split(url) -> (cleanUrl, headers)`. `openStream` builds the `MediaItem` from
   the clean address and puts the headers into a per-player holder that `PlayerUaHttp.wrap` reads for **every** request
   of that player (playlist, segments, keys), as VLC does, also when segments come from another CDN host. A playlist
   header wins over the app value; a header set by Media3 itself is kept as today. `LiveTap` (OkHttp) and the media
   probe use the same split. Addresses shown or copied (phone remote, "copy link", external player) use the clean one.
4. **Validate** playlist input (CLAUDE.md section 10): only `User-Agent`, `Referer`, `Origin`, `Cookie`; no CR, LF or
   control characters; at most 512 characters per value; at most 4 headers. Anything else is dropped. Values never go
   into the report (only names, e.g. "headers from list: User-Agent, Referer").
5. Tests: `StreamHeaderLogicTest` (each tag form, pipe parse and build, encoding, invalid input, size limits, split of an
   address without suffix returns it unchanged); a parser test that the id of an entry with `#EXTVLCOPT` equals the id
   without it.

Acceptance: the example channels above play on a device where they returned 403 before (they also play in VLC on the
same network). No change for Xtream and Stalker playlists.

### T-379b – Honest 403 handling and texts (fixes A2) – priority 1

Status: **implemented in code on branch `claude/t377b-403-handling` (from `claude/t377a-playlist-headers`), not compiled, not device tested** (JVM `StreamAccessLogicTest`, `LiveRecoverLogicTest`, `StreamHeaderLogicTest`, `DictT379Test` 51/51 with kotlinc; behaviour B-433, TESTING T243). Pure rules in `StreamAccessLogic.kt`; the browser value is kept in memory per host (`BrowserUa`) and read by `PlayerUaHttp.wrap`; the retry text with a status is a new row "Serverfehler ({#0}) – neuer Versuch ({#1})" in `DictT379.kt`. Not covered: `LiveTap` and downloads do not use the browser value.

Affected files: `LiveRecoverLogic.kt`, `PlayerLogic.kt` (`playbackErrorText`), `PlayerScreen.kt` (`onPlayerError`),
`PlayerUaLogic.kt`, new dictionary rows (`DictT379.kt`, all UI languages).

1. `limitRetry` only when the stream host is a host of a shown playlist or its backup servers
   (`PlayerUaLogic.withBackups`, already available). A third-party host gets no 28 s loop.
2. One automatic retry on a 403 with a browser User-Agent when the playlist gave no User-Agent for that channel. The
   working value is remembered per host for the running session (in memory only, no new storage).
3. Texts: the retry message "Connection lost – retrying (n)" only for network errors (no HTTP status). For a 403 on a
   third-party host a new text (English proposal; the German key is written with the dictionary rows): "This channel
   refuses access (403). It is often available only in some countries or only on the broadcaster's website." The text
   about username and password stays for the provider's own server.
4. Report line per failed channel open: status, whether the host is a playlist host, which User-Agent source was used
   (list / playlist / browser retry), header names from the list. The host only as a short hash (the report promises
   "no addresses").
5. Tests: `LiveRecoverLogicTest` (limit only on playlist hosts), `PlayerLogicTest` (texts per case), new UA-retry rule.

Acceptance: a 403 on a public list ends within about 3 s with the new text, without "Connection lost – retrying". A
provider 403 caused by a connection limit still gets its 4 quiet tries.

### T-379c – Detect and fix missing sound (fixes A3) – priority 1

Status: **implemented in code on branch `claude/t377c-sound-checks` (from `claude/t377b-403-handling`), not compiled, not device tested** (JVM `AudioCheckLogicTest` 12/12, `SoundModeLogicTest` 6/6, `DictT379Test` 5/5 with kotlinc; behaviour B-434, TESTING T244). Pure rules in `AudioCheckLogic.kt` and `SoundModeLogic.kt`. The passthrough switch is a `ForwardingAudioSink` wrapper (`getFormatSupport` answers "unsupported" for compressed formats), not a `DefaultAudioSink.Builder` option; the Media3 1.11.1 sources jar was not reachable (Maven Central 404, Google Maven blocked), so the Media3 API names are **unverified** until the build. Decision 4 (FFmpeg version) stays open: the report line gives the data.

Affected files: `PlayerScreen.kt` (`onTracksChanged`), `SoftAudio.kt`, `PlayerBuild.kt`, `Diag`, settings
(`SettingsHub.kt` / player settings), new dictionary rows.

1. **Detect**: in `onTracksChanged`, also for live, if the stream has audio groups and none is selected or supported:
   a notice (English proposal) "This device cannot play the sound of this channel (AC-3)." and a report line with codec, channels and
   sample rate. Then try the other audio tracks (same rule as `audioFallback`, without an error).
2. **Report**: `AnalyticsListener.onAudioDecoderInitialized` (decoder name, e.g. `c2.android.aac` or `ffmpegLib`) and
   `onAudioTrackInitialized` (PCM or passthrough encoding, tunneling) once per playback. At start one line
   "FFmpeg audio: available / not available (reason)". This shows on real devices whether the 1.9.0 FFmpeg build loads
   with Media3 1.11.1.
3. **Setting** (English proposal) "Sound: Automatic / Always decode in the app": the second value sets `EXTENSION_RENDERER_MODE_PREFER`
   and turns passthrough off, so AC-3/E-AC-3/DTS always come out as PCM. That fixes setups that announce passthrough but
   stay silent. How passthrough is turned off with Media3 1.11.1's `DefaultAudioSink.Builder`: **unverified**, check
   the API in implementation. Default stays "Automatic" (no change for existing users).
4. **FFmpeg version (TECH-DEBT 12)**, decision needed, after the report line of step 2 shows data:
   - (1) keep 1.9.0 while the report shows it loads and decodes on users' devices;
   - (2) build the FFmpeg extension from the Media3 1.11.1 sources in CI (native build, new workflow step, approval);
   - (3) move Media3 back to 1.9.x (loses fixes since then; not recommended).
   Recommendation: (1) now, (2) if the report shows "not available" or decoder errors.
5. Tests: pure rules in `AudioCheckLogic.kt` (which case gives which notice, no repeat per stream), `SoftAudio` mode
   choice per setting.

Acceptance: a channel with AC-3 audio on a device without an AC-3 decoder plays with sound, or says why not. The report
says which decoder and output path were used.

### T-379d – Playback quality line in the report (measurement for A4) – priority 2

Status: **implemented in code on branch `claude/t377d-playback-quality` (from `claude/t377c-sound-checks`), not compiled, not device tested** (JVM `PlaybackSummaryLogicTest` 13/13, `DictT379Test` 6/6 with kotlinc; behaviour B-435, TESTING T245). Media3 API names (`PlaybackStatsListener`, `PlaybackStats` getters) are from memory: unverified until the build. Failed playbacks (fatal error) also get a line although shorter than 10 s.

Affected files: `PlayerBuild.kt` (attach `PlaybackStatsListener`), `PlayerScreen.kt` (write on stop), `DiagLogic.kt`,
new `PlaybackSummaryLogic.kt`.

- One line per playback longer than 10 s: join time, rebuffer count and total time, dropped frames per minute, mean video
  bitrate, video and audio decoder, frame rate, live or on demand, playlist host yes/no. No address, no channel name.
- The report gets a summary of the last 20 playbacks: smooth / stutter / failed, and the current player settings
  (buffer mode and learned level, tunneling, frame rate matching, retries level, sound setting, FFmpeg available).
- Tests: `PlaybackSummaryLogicTest` (formatting, thresholds for "stutter").

### T-379e – Buffer and live tuning (A4) – priority 2, only with data from T-379d

Status: **implemented in code on branch `claude/t377e-buffer-tuning` (from `claude/t377d-playback-quality`), not compiled, not device tested** (JVM `BufferTuneLogicTest` 16/16 with kotlinc; behaviour B-436, TESTING T246). Done although no T-379d device data exists (maintainer decision): conservative, bounded, per stream. The byte limit raise lives in `OnDemandLoadControl` (loading continues past the delegate's limit below the minimum seconds); the live edge offset is per channel, in memory. The thresholds still need a before/after check with the T-379d lines.

- Byte limit at least `min ms × measured bitrate` (capped by the heap rule of `BufferLogic.byteLimit`), so a high
  bitrate stream on tier 0/1 still holds its minimum seconds. Low-RAM boxes keep a hard cap.
- HLS live: when the summary shows stalls right at the live edge, use a larger target offset for that channel
  (`MediaItem.LiveConfiguration`).
- Each change is checked against T-379d numbers before and after (Fire TV and one Android TV box).

### T-379f – Frame rate switching "always" (A4) – priority 3, visible change

Status: **implemented in code on branch `claude/t377f-frame-rate-always` (from `claude/t377g-report-fixes`), not compiled, not device tested** (JVM `FrameRateModeLogicTest` 12/12, `DictT379Test` 8/8 with kotlinc; behaviour B-438, TESTING T248). The old `auto_fps` key keeps its meaning (off / only seamless); "Always" is the new key `fps_always`. Device behaviour of Fire TV and Google TV system settings is unverified.

- Setting (English proposal) "Match frame rate: Off / Only seamless / Always (short black picture)". "Always": Android 12 and newer
  `Surface.setFrameRate(rate, FIXED_SOURCE, CHANGE_FRAME_RATE_ALWAYS)`; Android 6 to 11
  `WindowManager.LayoutParams.preferredDisplayModeId` from `Display.supportedModes`; back to the original mode when the
  player closes. Uses the rate of `FrameRateProbe` for streams without a declared rate.
- Device behaviour (Fire TV's own "Match original frame rate", Google TV system setting): **unverified**, test per
  device. Default stays "Only seamless" (the current behaviour of "Match frame rate").

### T-379g – Report fixes (A5) – priority 3

Status: **implemented in code on branch `claude/t377g-report-fixes` (from `claude/t377e-buffer-tuning`), not compiled, not device tested** (JVM `DiagLogicTest` + `DiagLogicAgeAndRepeatTest` 11/11, `TestBuildLogicTest` 7/7, `DictT379Test` 7/7 with kotlinc; behaviour B-437, TESTING T247). `ApplicationStartInfo` (Android 15) not used: values over 60 s are shown as "not measurable".

- Start timing: drop values over 60 s (or use `ApplicationStartInfo` on Android 15+), mark them "not measurable".
- Error summary grouped by kind and status ("HTTP 403 ×97 on 23 channels, HTTP 404 ×10, decoder ×5"), rules in
  `DiagLogic.kt` with tests.

## Risks

- T-379a touches the M3U parser and every stream consumer. A missed consumer would send the suffix to a server (same
  failure as today for pipe addresses, no new kind of failure). Mitigation: one split function, grep list in the PR.
- Longer addresses take more memory on very large lists (about 5 % of entries, about 150 bytes each on a public list).
- Browser User-Agent retry (T-379b) could get through a block that a provider set on purpose. Only for third-party
  hosts, only after a 403, never for Xtream or Stalker.
- T-379c "always decode" turns off surround passthrough for viewers who choose it (stated in the setting's text).
- T-379f causes a short black picture on each switch; therefore not the default.

## Documentation needed

`docs/PLAYER.md` (headers, 403 rules, sound checks, quality line), `docs/IPTV.md` (supported M3U header tags),
`docs/TECH-DEBT.md` item 12, `docs/BEHAVIOUR-REGISTER.md` (one entry per subtask), `docs/TESTING.md`, `CHANGELOG.md`,
release notes when released.

## Device test steps (for the maintainer, per subtask)

1. T-379a: add `https://raw.githubusercontent.com/iptv-org/iptv/master/streams/de.m3u` and `…/us.m3u`; play "AXN Black",
   "DW English", "ABC", "Bloomberg Originals". Before: 403 / "Connection lost – retrying". After: picture and sound. Same
   channels in VLC on the same network as a control. Check that favourites of these channels from before the update
   are still favourites.
2. T-379b: play a channel that also fails in VLC (geo-blocked): the new text appears within about 3 s. With an Xtream
   login whose connection limit is reached (second device playing): the quiet tries still happen.
3. T-379c: a channel with AC-3 sound ("Technical info" shows "AC-3") on the TV speakers, then via HDMI/ARC: sound in both,
   or the notice. Switch the new setting and compare. Report shows decoder and output path.
4. T-379d: play 3 channels for 2 minutes each, open the report: three quality lines and the summary.

## Test results

None. Plan only. Not run: Gradle, JVM tests, device tests.
