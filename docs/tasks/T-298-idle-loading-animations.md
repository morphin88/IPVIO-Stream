# T-298 Endless loading animations: draw-phase reads, none with "Animations: off"

**Superseded (17 Dec 2026):** not in the merged code. When the Discover branch was merged into the optimisation branch, T-310 (`LoopAnimLogic`, `rememberLoopPhase`) was kept instead of this change; it does the same and also runs looping animations in steps on weak devices. The ID T-298 is also used by `T-298-weak-device-playlist-import.md`.

- Status: done in code, **not device tested**. Branch `claude/vesper-refactor`.
- Source: maintainer order of 17 Dec 2026 ("light, fast, little load on the device", Impeccable `optimize`), after the idle_live trace (223 `doFrame` calls while idle, `docs/quality/perf-trace-2026-12-16.md`).

## Goal

Less main-thread and frame work from the endless loading animations, without a visible change with animations on.

## Findings (code reading)

1. `Spinner` (`Ui.kt`) read the angle while composing (`Modifier.rotate(a)`): the spinner was composed again on every frame.
2. `shimmerColor()` (`Ui.kt`) returned a colour read while composing: every caller (Movies and Series skeleton grid, every skeleton card in the grid, the detail description) was composed again on every frame; each grid card had its own animation.
3. `PlaylistLoadingOverlay` (`LoadingOverlay.kt`) read the emblem angle and the sweep position while composing: the whole loading screen was composed again on every frame, next to the playlist parser. Same for the reload sweep.
4. With "Animations: off" all of them still ran an endless animation (only the drawing stood still), and the Home skeleton kept pulsing.

## Change

- New pure `IdleMotionLogic.kt` (`animates`, `sweepX`, still values). 
- `Spinner`, `shimmerAlpha()` (replaces `shimmerColor()`), `SkeletonBox(modifier, pulse, shape)`, `loopValue` in `LoadingOverlay.kt`, `SkeletonHome`: values read in `graphicsLayer`, `drawBehind` or `offset { }` lambdas; no animation when `animates(Look.motion)` is false.
- Not changed: the design preview in Settings (`DesignPreview.kt`, `ViewSettings.kt`), which shows the chosen animation level on purpose.

## Not solved

Whether these animations cause the idle_live frames is not shown (see the trace file). With animations on they still ask for frames while they are on screen; that is their job.

## Checks

- `IdleMotionLogicTest` 5/5 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).
- behaviour-check, english-check, protected-check, ui-check: see the commit report. CI: see WORK_STATE.
- Device steps: B-307, B-089.
