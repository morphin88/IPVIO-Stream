# T-292 – Billboard GPU load, stage 0: measurement switch and trace sections

First stage of the billboard GPU work (T-292 to T-297, one stage per task and commit). Order: T-292 → T-293 → T-294 → T-295 → T-296 → T-297 (prepared only). Each later stage depends on this one: its switch bit is read through `BbSwitch`.

## Goal

Every new drawing step of the billboard can be switched off one by one in the same APK, so the maintainer can measure each step on the Fire TV (Perfetto, `dumpsys gfxinfo`). Background (maintainer's measurement, old and new build the same): the bottleneck on Home is the GPU (`DrawFrame` median 41.7 ms, fill rate: half the frame time at 720p output), not Compose.

## Changes

- `BillboardPerfLogic.kt` (new, pure): bits `1` focus rest off, `2` baking off, `4` cheap cross-fade off, `8` covered backgrounds drawn, `16` own layer on (T-297 only); `parse`, `has`, `describe`, `allowed`.
- `BillboardPerf.kt` (new): `BbSwitch` (mask as Compose state; read from the start intent extra `bb_mask` and, if there is none, from the system property `debug.ipvio.bb`), `bbTrace` (`android.os.Trace`; `androidx.tracing` is not a dependency).
- `MainActivity.kt`: reads the mask in `onCreate` and `onNewIntent`; writes one Diagnostics line `Billboard mask: <n> (...)` at every start, next to the `Frames:` lines (T-262).
- The trace sections around baking (`bb.bake`), the title change (`bb.switch`) and the billboard drawing (`bb.draw`) are added in the stages that create these steps (T-293, T-294); there is nothing to wrap before.

## Not changed

Everything on screen. Without the extra and the property the mask is 0 (= the code of the later stages, which do not exist yet). In a release build the mask is always 0, nothing is stored, no setting in the app. No prefs key, file name, manifest entry, dependency or workflow.

## Acceptance criteria

1. `BuildConfig.DEBUG || BuildConfig.BUILD_TYPE == "bench"` is the only gate (`BillboardPerfLogic.allowed`); a release build never reads the extra or the property.
2. `adb shell am start -n com.ipvio.stream/com.ipvio.stream.MainActivity --ei bb_mask 5` writes `Billboard mask: 5 (focus rest off, cheap fade off)` to Settings > Diagnostics > Log.
3. JVM test `BillboardPerfLogicTest` passes.

## Risks

Low. `getprop` is started once in a background thread (debug/bench only). Note for the measurement plan: the maintainer's mask `31` ("all old") includes bit 16 (own layer **on**, T-297); until T-297 exists it behaves like `15`. For "all old" use `15`.

## Documentation

CHANGELOG (Unreleased), `docs/TESTING.md` T128. No register entry (nothing visible); the register entry for the stages comes with T-293.

## Test results

- `BillboardPerfLogicTest` 7/7 run here with kotlinc 2.0.21 and JUnit 4.13.2 (not Gradle).
- Not run: Gradle build (CI `build.yml` see below), device (acceptance 2).

## Status

done in code (stage 0); CI and device check open.
