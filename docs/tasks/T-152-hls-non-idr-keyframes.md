# T-152 – Live HLS channels without IDR frames do not start

Reported by a user with a provider that relays broadcast channels over HLS (4 Dec 2026). Related open issues: #202 (m3u8 playlists not working), possibly #104 and #108 ("Connection lost/stalled").

## Problem
The segments of these channels contain I-frames, but no IDR NAL unit: one 5 s segment had 264 non-IDR slices, 0 IDR slices, and SPS/PPS repeated 8 times (open GOP). Media3's TS reader treats only IDR frames as keyframes unless `DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES` is set. Result, seen with Media3's `EventLogger`:

1. Tracks are found (video `avc1.640028` 1080p, audio `mp4a.40.2`), and both decoders are initialised.
2. The audio renderer becomes ready. The video renderer never renders a first frame, so the player stays in `STATE_BUFFERING` and the position drifts behind the live window.
3. After 10 s the stall watchdog (`LiveRecoverLogic.stallMs`) reconnects: "Connection stalled – retrying (n)", in a loop.
4. After a few reconnects the start segment has left the live window and returns 404, shown as "This channel no longer exists at the provider".

Players based on VLC/FFmpeg play the same channels on the same device and account.

Ruled out separately: User-Agent, FFmpeg extension renderers (`EXTENSION_RENDERER_MODE_OFF` behaves the same), Media3 version (1.9.0 behaves the same), network and data source (the bytes reaching the extractor are identical to the server's segment, complete, a multiple of 188). The log lines `PesReader: Unexpected start code prefix` are harmless: they come from `canConsumeSynthesizedEmptyPusi()` at the end of each segment, reading stale scratch bytes (checked in the debugger).

## Change
| File | Change |
|---|---|
| `NonIdrHlsMediaSourceFactory.kt` | New. HLS without side-loaded subtitles (content type inferred as Media3 does) goes to `HlsMediaSource.Factory` with `DefaultHlsExtractorFactory(FLAG_ALLOW_NON_IDR_KEYFRAMES, true)`. Everything else goes to the factory used before. Both share the same data source chain and load error policy |
| `PlayerScreen.kt` | The player uses the new factory; the data source chain, `CuelessMkvExtractor` and `IptvLoadErrorPolicy` are unchanged |

Unchanged: `LivePreview.kt`, `DualView.kt`, `MediaProbe.kt` (not checked against such a stream; can follow in a separate task).

## Risks
- Player core (CLAUDE.md section 5/6): needs the maintainer's approval.
- With the flag, an I-frame that is not an IDR frame becomes a valid start point. On such streams the first picture after zapping can show artefacts until the next I-frame (at most one GOP). Streams with IDR frames start as before.
- HLS media items no longer go through `DefaultMediaSourceFactory`, which also merges side-loaded subtitles, clipping and ads. The subtitle search (`SubSearch.kt`) attaches subtitles with `setSubtitleConfigurations`, so HLS items **with** subtitle configurations stay on the default factory (they keep their subtitles but do not get the flag). No `AdsConfiguration` or clipping is used in the code (searched).

## Tests
No JVM unit test: the change is player wiring (Media3 classes with Android dependencies), CLAUDE.md section 17. Device tested, 4 Dec 2026, Media3 1.11.1:

| Device | Before | After |
|---|---|---|
| NVIDIA SHIELD Android TV (Android 11) | stall loop, then 404 | first frame after 2.5 s, `READY`, sound |
| Android TV 14 emulator (arm64) | stall loop, then 404 | first frame after 1.2 s, `READY`, sound; archive (catch-up) playback also starts |

## Device test steps
1. Add a playlist with a live channel whose segments have no IDR frame (check with `ffprobe`/a NAL dump; the issue reporter has one).
2. Open the channel: picture and sound within a few seconds, no "Connection stalled".
3. TV guide: pick a past show on that channel and press OK ("Watch from archive"): it plays.
4. Regression: an ordinary HLS channel, a VOD MP4 and an MKV file start as before.
5. Regression: on an HLS movie, add a subtitle with the subtitle search: it is shown (the item stays on the default factory).
