# T-310 - Endless animation: idle and during a load

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain 2 row 3; plan in `docs/tasks/CHAIN-weak-devices-2.md`.

## Goal
About 13 drawn frames per second all the time on the weak1 run, also idle after Home and during the whole load. An infinite transition asks for a frame on every vsync while it is composed, even when its value is not used.

## Findings (code, unverified on device)
- `Spinner`, `shimmerColor` and `SkeletonHome` ran an infinite transition also with "Motion: off" (only the use of the value was switched off).
- `PlaylistLoadingOverlay` and the reload bar ran their transitions also with "Motion: off".
- The browse grid and row created one `shimmerColor()` (one infinite transition) **per placeholder card** of a database page not read yet; on a weak device these cards stay for seconds (Speed D1), so dozens of loops ran at once.
- `ViewSettings` (hero preview bar) and `DesignPreview` (pulse) loop too, but only on the settings page while it is shown; left as they are (the preview must show the chosen level, not the current one).

## Files
- `LoopAnimLogic.kt` (new, pure): `Mode` OFF / STEPPED / SMOOTH, `phase`, `shimmerAlpha`, `logSuffix`, counter `LoopAnimCount`.
- `Ui.kt`: `rememberLoopPhase`, `rememberShimmerAlpha`, `rememberItemShimmerAlpha`, `SkeletonBox(alpha)`; `Spinner` and `shimmerColor` use them.
- `LoadingOverlay.kt`: emblem turn and both bar sweeps use `rememberLoopPhase` (one step per second when stepped).
- `HomeScreen.kt`: `SkeletonHome` uses `rememberLoopPhase`.
- `BrowseScreen.kt`: the two lazy placeholder cards use `rememberItemShimmerAlpha`.
- `MainActivity.kt`: the `Frames:` line gets ` loops=N` when loops are composed (Diagnostics rule: shows what keeps asking for frames).
- `LoopAnimLogicTest.kt` (8 tests; run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **Three modes** from `Look.motion` and `DevicePerf.profile.smallImages`: OFF (no transition at all), STEPPED (weak or "Automatic" on tier 0: 4 frames per second, bars and the emblem 1 per second), SMOOTH (as before). Reason: the plan asks for no infinite transition with "Animations: off" or on a weak device; a stepped loop still shows that the app works. A pure rule keeps it testable.
2. **Value from a state read in a draw or layer lambda** (`graphicsLayer`, `drawBehind`): no recomposition per step. `Spinner` now rotates in the layer.
3. **Placeholder cards of database pages stand still** (alpha 0.08) unless the device is strong and motion is on; a strong device keeps the pulse. Reason: dozens of loops for decoration; the 0.08 value is the one "Motion: off" already used.
4. **`SkeletonHome` with "Motion: off"** stands at alpha 0.09 (before it pulsed also with motion off). Visible change only for users with motion off; it matches the rule "Motion: off is calm".
5. **Easing kept** on SMOOTH (`FastOutSlowIn` for the pulse, linear for turns).
6. **Not done:** a general "pause when the screen is covered" rule; nothing in the code shows a covered loop, and the cause on the idle screen is **unverified**. The `loops=N` suffix will show on the next weak1 run whether a loop is still composed while idle.

## Acceptance (device)
Weak device or "Motion: off": a long load and the idle Home show no `Frames:` lines caused by loops; `loops=` is absent or small. Strong device: spinner, pulse and loading bar look as before.

## Risks
Not compiled. Idle frames may also come from the live preview (`TextureView`, see `docs/quality/perf-trace-2026-12-16.md`); this task does not touch it (T-307g already defaults it off on weak devices). Stepped spinner looks ticking by design.

## Storage
No SharedPreferences key, file or backup change. No UI string.
