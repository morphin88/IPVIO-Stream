# T-239 – Technical info in the player never shows the real frame rate

## Goal

The "Technical info" overlay in the player shows the real frame rate of the playing video. Today it shows "? fps" on (nearly) every stream.

Observed by the maintainer: the frame rate is always "?", never a number.

## Analysis (read from the code, not yet reproduced on a device)

- `PlayerTech.kt` (`PTechOverlay`, line 33) prints `TechText.fps(vf.frameRate)` from `player.videoFormat`.
- `Round17Logic.kt` (`TechText.fps`, line 10) returns "?" when `f <= 0f`.
- Media3 sets `Format.frameRate` only when the container or stream announces it. For many live MPEG-TS and HLS streams, and for some Xtream/M3U sources, the value stays `Format.NO_VALUE` (-1). So the overlay prints "?".
- The same field is used by the info line in `PlayerScreen.kt` (`showInfo`, lines 698 and 708) and by the live channel list (`LiveQuality`). There the fps part is simply left out when the value is missing, so the problem is only visible in the overlay.
- Cause is **unverified** until checked with a real stream (log `videoFormat.frameRate` for a live channel and a movie).

## Changes (proposed, after approval)

- `PlayerTech.kt`: when `vf.frameRate` is not set, show a measured value. Measure from `videoDecoderCounters.renderedOutputBufferCount` over the 1 s refresh (frames shown per second), smoothed over a few samples, and mark it as measured, e.g. "≈ 50 fps" (the "≈" needs no new dictionary entry).
- `Round17Logic.kt` (or a new `*Logic.kt` without Android imports): pure function that turns two counter readings and the time span into a frame rate and rounds it to a common rate (23.976, 24, 25, 29.97, 30, 50, 59.94, 60). Returns "?" while there is no valid sample (paused, buffering, seek).
- Reuse the same measured value for `LiveQuality` only if the maintainer wants it (separate decision, not part of this task).

## Not changed

- Player core and track selection (`PlayerScreen.kt` playback logic), playlist sources, EPG.
- Stored data and preference keys (`auto_fps`, `ipvio_*`).
- UI strings: "Bilder: … gezeigt · … verworfen" and the other existing keys stay as they are. A new label for "measured" needs a new dictionary entry in all 16 languages (decision by the maintainer).

## Acceptance criteria

1. On a stream where `videoFormat.frameRate` is set, the overlay shows that value as before.
2. On a stream where it is not set (typical live TS), the overlay shows a measured number within about 3 s after playback starts, not "?".
3. While paused, buffering or right after a seek, the overlay does not show a wrong number (shows "?" or keeps the last valid value).
4. The measured value is within one standard rate of the real one (e.g. 25 vs 50 is distinguishable) on a 25 fps and a 50 fps channel.
5. The pure conversion function has a JVM test in `app/src/test/java/com/ipvio/stream/`.
6. A new entry in `docs/BEHAVIOUR-REGISTER.md` for the overlay; `.claude/scripts/behaviour-check.sh` passes.

## Risks

- Decoder counters count output buffers, which can differ from the stream rate on devices that drop or repeat frames (frame-rate matching on, "Match original frame rate" on Fire TV). The value is labelled as measured.
- `ensureUpdated()` is already called each second; no extra load expected.
- Frame-rate matching (`autoFps`) is untouched.

## Documentation

- `docs/BEHAVIOUR-REGISTER.md` (new entry), `docs/TESTING.md` (new test), `CHANGELOG.md` under Unreleased.

## Test results

- Not reproduced on a device. JVM tests added (`Round17Test`); see report for what ran.

## Status

implemented, approved by the maintainer; awaiting device test.
