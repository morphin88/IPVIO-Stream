# T-269: Buffer target after seek for on-demand playback (P3)

- **Status:** done in code (CI result in the final report; not device tested)
- **Depends on:** none.

## Goal
After the reference `OnDemandLoadControl`: for movies, episodes and catch-up, require 5 s buffered after a seek with an empty buffer and 10 s after a rebuffer (scaled by playback speed), capped by the byte budget. Live unchanged. Wrapper around the `DefaultLoadControl` from `Mem.loadControl`; decision in a `*Logic.kt` with tests.

## Risks
Longer start after seek; stalls if the cap is wrong.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## What was done
- `VodBufferLogic.kt` (pure, no Android): `reserveUs` (5 s after a seek, 10 s after a rebuffer, 0 for live, for the first start of a stream and while paused, never above the buffer's maximum), `byteCap` (the buffer's own byte limit, 64 MB when it has none), `reserveMet` (buffered playout time covers the reserve, scaled by the playback speed, or the byte cap is full).
- `OnDemandLoadControl.kt`: wrapper around the `DefaultLoadControl`, after VesperTV `OnDemandLoadControl.java` (KDoc line with origin and licence kept). Only `shouldStartPlayback` is changed; the other methods are passed on by hand because Kotlin's `by` does not forward Java default methods (checked with a small experiment). While the reserve is missing it asks the delegate with an empty buffer, so the delegate's own byte-limit escape applies (same trick as the reference). Not taken over: the live reserve and the larger movie byte cap.
- Live versus on demand: the load control is built before the stream is known, so `PlayerScreen` keeps the wrapper and calls `setOnDemand(!cur.live || cur.archive != null)` at the top of the `LaunchedEffect(cur.url)`, before any `openStream`. Catch-up shows have `live = false` and `archive` set. Three small edits in `PlayerScreen.kt` (one `remember`, `.setLoadControl(loadControl)`, the flag line) to keep conflicts with T-267 and T-270 unlikely. `Mem.loadControl` now returns the wrapper (only caller: `PlayerScreen`).
- Deviation from the reference (justified): the reference applies the 5 s reserve to every start of an on-demand stream. Here the first start of a stream keeps the short start threshold (T-069e made the start faster on purpose); the reserve applies only after the stream has started once (flag cleared by `onPrepared`, set when playback may start). Also no reserve while paused (a paused seek shows its picture as before).
- No visible design change, no storage change, no dependency.

## Test results
- `VodBufferLogicTest` 13/13 run locally with the bundled Kotlin 2.0.21 compiler and JUnit 4.13.2 (not Gradle).
- `OnDemandLoadControl.kt` and the `PlayerScreen`/`Mem` edits are **not compiled here** (no Android SDK, no Gradle). Media3 1.11.1 signatures checked against the source of `LoadControl.java` and `DefaultLoadControl.java` tag 1.11.1. CI: see final report.
- behaviour-check, english-check, protected-check, ui-check: see final report.

## Risks (after implementation)
- Values (5 s, 10 s, 64 MB default cap) are the reference's and not measured on a device; a longer spinner after a seek on slow lines is expected and intended.
- If a stream never reaches the reserve and the byte limit is not hit (loading stopped for another reason), playback would wait; the reserve is capped by the maximum buffer so loading can always reach it, and end of stream bypasses the load control. **Unverified** on a device.

## Device test steps (Fire TV / Android TV)
See B-274 in `docs/BEHAVIOUR-REGISTER.md`: seek a movie and watch for stalls afterwards; pause, seek, stay paused; start time of a movie; live zapping; a seek in a catch-up show; 4K remux on a 1 GB stick; playback speed 2x.

## Review fix R-01 (review of 14 Dec 2026)

- Fixed: `OnDemandLoadControl` kept `started` from the previous stream because Media3 calls `onPrepared` only for an idle player. It now remembers the period id of the started stream (`VodBufferLogic.startedFor`), so a new stream is "not started" again. `VodBufferLogicTest` 15/15 (kotlinc 2.0.21). `OnDemandLoadControl.kt` compiled only by CI. Device steps: B-274 step 5a.
