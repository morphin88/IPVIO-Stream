# T-270: Faster frame rate detection (P4)

- **Status:** implemented, CI result below (not device tested)
- **Depends on:** none.

## Goal
After the reference `FrameRateProbe`: derive the frame rate from the timestamps of the first frames so the refresh-rate switch in `Playback.kt` acts after about 0.3 s instead of seconds. Only when the format reports no frame rate. Maths in a `*Logic.kt` with tests.

## Risks
Wrong rate from irregular timestamps -> wrong display mode switch.

## Analysis (what the code really does)
- `Playback.kt` has no frame rate code. The "refresh-rate switch" is Media3's: `PlayerScreen.kt` sets `videoChangeFrameRateStrategy` (only if seamless) from `AppSettings.autoFps` ("Match frame rate"). Media3 1.11.1 (`MediaCodecVideoRenderer`, `VideoFrameReleaseHelper`) calls `Surface.setFrameRate` with the format's rate; without one it uses `FixedFrameRateEstimator`, which needs 15 consecutive frame durations within 1 ms of each other. Channels with uneven timestamps (17 and 23 ms in turn at 50 fps) never match, so no rate reaches the TV.
- Reference (`FrameRateProbe.java`, `VideoPlayer.java`): a `VideoFrameMetadataListener` collects 16 presentation times, estimates 1 s over the average of the gaps that are 0.6 to 1.6 times the median, and the Dart side switches the mode. The reference has no special handling of interlaced field rates; it only restarts on a timestamp that does not rise.
- No new dependency: `ExoPlayer.setVideoFrameMetadataListener` is part of the Media3 1.11.1 already used. The renderers are wrapped by `ForwardingRenderer` (`PlayerSync`), which forwards the message.

## What was done
- `FrameRateProbeLogic.kt` (pure): `fromTimes` (average of usable gaps, needs two thirds of the gaps usable, else no rate), `snap` (23.976, 24, 25, 29.97, 30, 50, 59.94, 60 within 1.5 %, else no rate, so no display switch), `FrameRateProbeState` (16 frames per window, restart on a timestamp that does not rise, up to 4 windows, then gives up).
- `FrameRateProbe.kt` (Android): `VideoFrameMetadataListener` plus `Player.Listener`. Probes only when the frame's `Format.frameRate` is not above 0 (other streams stay with Media3). On a result it posts to the main thread and calls `Surface.setFrameRate(rate, FRAME_RATE_COMPATIBILITY_FIXED_SOURCE)` on the player's `SurfaceView` (the same call and seamless-only default as Media3), only with "Match frame rate" on and Android 11 or newer. A new media item, a position discontinuity, idle state or a changed format restarts the probe. When a stream gives no trustworthy rate, a rate this probe set earlier is taken back (0). Log tag `IPVIO-FPS`: rate and gaps in ms.
- `PlayerScreen.kt`: one line next to `stillView` (`FrameRateProbe.install`). Nothing else touched, to keep the parallel work on that file mergeable.
- No visible change, no storage change, no setting added.

## Not done / follow-ups
- The technical info overlay still shows the slower counter estimate for such streams (`docs/TECH-DEBT.md` item 20, visible change, needs approval).
- Interlaced streams whose decoder outputs single fields: not seen, not handled (**unverified**).
- Display modes are only requested for a `SurfaceView`; the player uses one.

## Device test steps (Fire TV / Android TV, Android 11 or newer)
See `docs/BEHAVIOUR-REGISTER.md` B-275: a 25 fps live channel without a declared rate switches to 25/50 Hz within about 1 s; a 50 fps channel within about 0.5 s; movies with a declared rate behave as before; "Match frame rate" off requests nothing. Watch logcat tag `IPVIO-FPS`.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## Test results
- `FrameRateProbeLogicTest` 21/21 run with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2 (logic file and test file only).
- Behaviour check, english check, protected check, UI check: see the commit report.
- Not run: Gradle, device. `FrameRateProbe.kt` and the hook are compiled by CI only. CI run: see below.

## Review fix R-09 (review of 14 Dec 2026)

- Fixed: `FrameRateProbe` keeps `streamRate` (cleared with every probe reset) and sets it again in `onRenderedFirstFrame` (`FrameRateProbeLogic.reapply`: a rate, the setting on, Android 11+). `FrameRateProbeLogicTest` 22/22. `FrameRateProbe.kt` compiled by CI only. Device step: B-275 step 8.

## Review fix R-20 (review of 14 Dec 2026)

- Fixed: `FrameRateProbeLogic.probeAllowed(declaredRate, speed)`; `FrameRateProbe` follows `onPlaybackParametersChanged` (reset, rate taken back at another speed). `FrameRateProbeLogicTest` 23/23. Device step: B-275 step 9.
