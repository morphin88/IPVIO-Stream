# T-311 - `Frames:` lines no longer fill the Diagnostics log

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain 2 row 1; plan in `docs/tasks/CHAIN-weak-devices-2.md`.

## Goal
A long playlist load (47 minutes on the weak1 run) must not push its own start lines out of the 300-line Diagnostics log. Cause: one `Frames:` line per janky 10 s window (T-262).

## Files
- `FrameStatsLogic.kt`: new `FrameLogGate` (pure).
- `MainActivity.kt`: the frame listener asks the gate (`PlaylistStore.loading`) before it writes a line.
- `FrameStatsLogicTest.kt`: new `FrameLogGateTest` (5 tests; 12/12 with the old 7 run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **Gate instead of a second ring:** a second log ring would need a new Diagnostics view and change `DiagLogic`; the gate is smaller and keeps one log.
2. **At most one line per minute** (`INTERVAL_MS`), summing the janky windows since the last line (`windows=N` is added when more than one). A single window keeps the old text, so existing readers of the line see no change.
3. **None while `PlaylistStore.loading`**, but the windows are still summed; the first line after the load covers them. So jank during a load is not lost, it costs one line. A 60-minute load adds 0 lines; an hour of jank without load adds at most 60.
4. Smooth windows are also offered to the gate so a pending sum is released within a minute even when no further jank follows.
5. `AutoTestLogic`/`AutoTest` do not read `Frames:` lines (checked with grep); nothing to adjust. No storage, key or UI string change.

## Acceptance (device)
A reload of a large list (several minutes or more): Diagnostics still shows the load's start lines at the end, no `Frames:` line inside the load, one summed `Frames: ... windows=N` line after it. Idle with jank: at most one line per minute.

## Risks
`PlaylistStore.loading` is a Compose state read from the frame thread (a plain read; no write). Unverified on device. Short jank bursts during a load are only visible as the summed line.
