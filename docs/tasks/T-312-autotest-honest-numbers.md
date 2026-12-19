# T-312 - Test build: honest numbers during the automatic test

**Status:** done in code (16 Dec 2026), **not device tested**, `AutoTest`, `LoadProfile`, `Catalog` not compiled here (no Android SDK). Chain 2 row 2; plan in `docs/tasks/CHAIN-weak-devices-2.md`.

## Goal
The weak1 run measured itself: stack sampling took 651 s of a 2,432 s parse, and the database read tests (live test 75 s) ran next to the start. Make the autotest numbers show the app, not the test tools. Test builds only.

## Files
- `AutoTestLogic.kt`: `sampleStacks`, `readTestsWait`, `READ_TEST_WAIT_MAX_MS` (pure).
- `AutoTest.kt`: `running` flag (true from `maybeStart` until the phase report is written).
- `LoadProfile.kt`: no sampler thread while `AutoTest.running`; counter lines stay, a line says the samples are off.
- `Catalog.kt` (`Catalog.report`): the read tests wait while `AutoTest.running`.
- `AutoTestLogicTest.kt`: 2 new tests (9/9 run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **Profiler: counters stay, samples off** (not fully off): GC, CPU, heap and wall time cost almost nothing and are what the analysis needs; the stack samples are the cost. Manual use outside the autotest is unchanged.
2. **Read tests wait for the end of the phase** instead of being dropped: they still run (after "phase N done"), so their numbers are not lost, and they cannot disturb the phase checks. Cap 120 minutes so a hung phase cannot hide them.
3. **No comparison with the in-memory list after a wait** (`live` ref dropped): the list may have changed meanwhile and the old reference would only hold memory.
4. Flag lives in `AutoTest` (debug only; `maybeStart` returns early otherwise), so the build for users never sees it. No storage, key, UI string or dependency change.

## Acceptance (device)
See register B-320.

## Risks
Phase 2 report may now be written before the read tests run; their lines then appear after the report. `AutoTest.running` stays true if a phase never reaches `finish` (cap covers the tests).
