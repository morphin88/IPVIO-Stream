# T-262: Frame time logging while navigating (R1)

- **Status:** done (CI result in the final report)
- **Depends on:** none. Baseline for T-263 to T-266.

## Goal
Log frame times like the reference "Frames:" line: per 10-second window the number of frames over 16 ms and over 50 ms and the longest frame, written to the existing `Diag` log, only when the window had janky frames. No new dependency (`Window.addOnFrameMetricsAvailableListener`, API 24+, or `Choreographer`).

## Affected files
`MainActivity.kt` (attach), new `FrameStatsLogic.kt` (window counting, JVM-tested), `Diag` call site.

## Acceptance criteria
- Diag gets one "Frames:" line per janky 10 s window, nothing when smooth.
- JVM test for the window logic. Register entry (not device tested).

## Risks
Listener overhead (keep it allocation-free on the frame path).

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## Test results
## What was done
- `FrameStatsLogic.kt`: `FrameStats` counts per 10 s window the frames over 16 ms, over 50 ms and the longest frame (same window idea as VesperTV `perf_diagnostics.dart`, re-implemented; no code ported). Allocation-free on the frame path.
- `MainActivity.kt`: `Window.addOnFrameMetricsAvailableListener` (API 24, minSdk 24) on a own handler thread, added in `onStart`, removed in `onStop`. A janky window is written with `Diag.note`. Janky = a frame over 50 ms or five or more over 16 ms (the reference logs at 5+ slow frames too; it also logs 100+ frames, which is left out here because Compose can draw idle frames legitimately).
- No visible change, no storage change, no dependency.

## Test results
- `FrameStatsLogicTest` 7/7 run locally (kotlinc 2.0.21 + JUnit 4.13.2). Gradle, CI and device: see final report.
- behaviour-check: 761 markers, 0 missing. ui-check: 0 over baseline. english-check, protected-check: run against the branch base (see final report). CI: see final report.

## Device test steps (Fire TV / Android TV)
See B-273 in `docs/BEHAVIOUR-REGISTER.md`.
