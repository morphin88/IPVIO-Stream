# T-268: Continuous MPEG-TS timestamps (P2)

- **Status:** implemented (timestamp splice only), not device tested. The resend drop is a decision: not done, see below.
- **Depends on:** T-267.

## Goal
After the reference `TsSplice` / `TsResend`, only for progressive live MPEG-TS (no HLS, no files): when timestamps jump back (encoder restart, provider source switch), offset so video and audio continue seamlessly. After our own reconnect, drop the seconds the server resends. Extractor or DataSource wrapper around Media3 `TsExtractor`, no new dependency. Timestamp maths in a `*Logic.kt` with JVM tests (jump back, jump forward, 33-bit wrap, several PIDs). PID/codec change following is optional.

## Risks
Corrupting healthy streams; A/V desync.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## Reference studied (VesperTV, read only)
- `TsSplice.java` (1070 lines): wraps the `TsExtractor` of the extractors factory. Three layers: `Timeline` (output side: every audio / video `sampleMetadata` time goes through one shared offset), `FilterInput` + `ProgramFollower` + `Rejoin` (input side: whole TS packets are re-PID'd so a new program with other PIDs or another codec is followed), `SplicingExtractor` (glue; a length-less input is "live", a file passes through; `seek()` resets the time base).
- `TsResend.java` (303 lines): a byte filter in `LiveReconnectDataSource`. It remembers the last decode time and PCR per PID, and after a reopen of its own data source drops packets until each PID passes where it stopped. Only a step back of at most 30 s counts as a resend.
- Wiring: `HttpVideoAsset` builds the extractors factory with `TsSplice.wrap(...)`; `LiveReconnectDataSource` and `Timeshift` own one `TsResend` each.

## Decisions
- **Part 1, jumps inside one connection: done.** Output side only (the `Timeline` maths), as a wrapper around Media3's `TsExtractor` in the same place the project already wraps Matroska (`CuelessMkvExtractor.Factory`). The bytes are never touched, so a healthy stream is read exactly as before; only a sample time that leaves its track's timeline (video more than 1.5 s back, audio more than 1 s back, any track more than 5 s ahead of the newest sample) is moved. It is the smallest change that fixes the still picture with sound on, and it carries no packet-level risk.
- **Part 2, drop the resent seconds: not done.** Reasons: (1) with T-267 each connection is its own item and its own extractor, so a drop would need the last decode time per PID of the *old* connection in the new one. That is state across items (the task rules forbid state per `MediaItem`), and it can only be gathered by parsing every packet of every live stream in a byte filter (a `DataSource` wrapper, or an `ExtractorInput` that TsExtractor peeks through, which breaks packet counting). (2) The only reopen inside one item is the Media3 load retry (`IptvLoadErrorPolicy`), which resumes at the byte position with a range request, not from the start of the stream, so no rewind is expected there; if a server does rewind, `Timeline` smooths it into a continuation, where the seconds play again (as before this task, but without the frozen picture). (3) I cannot measure whether the providers of IPVIO users resend at all, and a filter in front of every live stream is a risk to healthy playback that I cannot test here. Recorded as TECH-DEBT row 23; the `Live TS:` lines in Diagnostics will show how often jumps happen on real streams.
- **Part 3, PID / codec follow (`ProgramFollower`, `Rejoin`): not done** (optional in the task; needs the same input-side byte filter, see above).
- **33-bit wrap:** Media3's TS time adjuster already unwraps the counter, so an ordinary wrap arrives as a continuous time. The tests cover both a continuous time across the wrap (no jump) and an unwrapped wrap (a jump of one cycle, smoothed).
- **When it applies:** `TsSpliceSwitch.on` (`cur.live && cur.archive == null`, set in the same `LaunchedEffect(cur.url)` as `OnDemandLoadControl.setOnDemand`) and a connection without length. Movies, episodes, catch-up shows and files with a length pass through. HLS builds its own TS reader and never sees the wrapper. The live buffer of `LiveTimeshift` (`tap://`, no length) is covered like a live stream: it replays the same bytes, so the same jumps would show.
- **One-connection accounts:** the wrapper opens nothing; it only sees samples of an extractor that Media3 already created, so the guarantee of T-267 is unchanged. T-269 (`OnDemandLoadControl`) and T-270 (`FrameRateProbe`, which reads sample times through a player listener, after this wrapper) are not touched; the probe sees smoothed times, which only matters at a jump.
- **Departures from the reference:** a reset of the time base on the first load changes nothing (the reference also runs its "start at 0" rule there); the program-change window with smaller limits and the Send-log statistics are left out.

## What was done
- `TsSpliceLogic.kt` (new, pure): `Timeline` and `Track` maths ported from the reference (`Timeline`, `Track`), with the origin line in the KDoc.
- `TsSpliceExtractor.kt` (new): `Extractor` wrapper, `Factory` (wraps only `TsExtractor`, passes the other settings on), `TsSpliceSwitch`. Logs `Live TS: timestamps jumped ...` to Diagnostics.
- `PlayerScreen.kt`: the switch, the factory in the media source builder, one line in `LaunchedEffect(cur.url)` (about 4 lines).
- `Media3ContractTest.tsSpliceConstants_matchMedia3`, `TsSpliceLogicTest` (23 cases: jump back, jump forward, 33-bit wrap, several tracks, restart of the load, healthy streams untouched).
- Docs: CHANGELOG, B-278, TESTING T96, PLAYER.md, ARCHITECTURE.md, TECH-DEBT row 23.

## Limits (honest)
- Not compiled with the Android SDK and not run on a device here. Media3 behaviour (one time base kept after a jump, which times the TS reader hands over) is taken from the reference and read, not measured.
- A server that rewinds after a reconnect still plays the resent seconds twice (TECH-DEBT row 23).
- Constants (1.5 s, 1 s, 5 s) are the reference's; they were tuned there on real providers, not here.

## Test results
- `TsSpliceLogicTest` 23/23: run with the Kotlin 2.0.21 compiler from the Gradle install (`K2JVMCompiler`) and JUnit 4.13.2.
- Not run here: `Media3ContractTest`, Gradle build, device. CI is the build check.
- `behaviour-check.sh`: 779 markers, 0 missing. `english-check.sh`: no German word in added lines. `protected-check.sh`: no change in protected identifiers. `ui-check.sh`: 0 entries over baseline (no UI change).

## Device test steps (Fire TV / Android TV)
See B-278 in `docs/BEHAVIOUR-REGISTER.md`. Main case: a plain `.ts` live channel of a provider that switches sources or restarts encoders, for an hour with Diagnostics open at the end; plus 30 minutes of healthy channels and a movie, an episode and a catch-up show as controls.

## Review fix R-18 (review of 14 Dec 2026)

- Fixed: `TsSplice` jumps are logged through `TsSpliceLogic.JumpNotes` (3 lines per connection, one summary line from `seek` and `release` of the extractor). `TsSpliceLogicTest` 27/27.
