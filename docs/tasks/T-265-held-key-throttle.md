# T-265: Shared held-key helper (R4)

- **Status:** done (local JVM checks run; Compose and device checks open, see test steps)
- **Depends on:** T-264.

## Goal
One shared helper for D-pad repeats after the reference `held_key_swallow.dart`: repeats are throttled, and a repeat that arrives as a new press (down within 90 ms of the previous up) counts as the same key. Used in the Live list, categories and card rows. `LiveHold`, `LongOkLogic`, `ColourKeyLogic` keep their behaviour. Check the register entries for Left/Right/Back closely (CLAUDE.md 7a regression note).

## Acceptance criteria
- Decision logic in a `*Logic.kt` with JVM tests. New register entry (not device tested).

## Risks
Swallowed single presses; broken category memory on Left.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## Done (what changed)

- `HeldKeyLogic.kt` (new, pure Kotlin): `HeldKeyLogic.Tracker` with `release` and `press`. A key-down is a repeat when its repeat count is above 0 or it comes within 90 ms of the key-up of the same key. A repeat is swallowed when the last let-through press of that key is less than 110 ms old. A non-repeat press is never swallowed. `isDpad` for the four arrow codes. Idea from VesperTV `held_key_swallow.dart` (GPL-3.0-only), re-implemented; the hold-acted swallow of the reference is not ported (no such hold on Left in IPVIO).
- `LiveTab.kt`: `liveChanHeld` (Live channel list) and `liveCatHeld` (Live category column) use the tracker. `LiveHold`, `holdJump`, `LongOkLogic`, `ColourKeyLogic` untouched. Live channel list: `LiveHold.lastRepeat` is still set for repeats; the wrap and Left-back-to-category branches run before the throttle.
- `CategoriesScreen.kt`: `catGridHeld` (Movies / Series title grid, arrows). The Movies / Series category column is left out: its `LazyColumn` line is the B-246 marker. In the grid, the Up-to-pills and Left-back-to-category branches run before the throttle; their lines are unchanged (B-001 marker).
- `HeldKeyLogicTest.kt`: 11 JVM tests.
- Register B-280, TESTING T98, TECH-DEBT 25, CHANGELOG (Unreleased).

Left/Right/Back entries checked against the change (kept): B-001, B-002, B-003, B-016, B-148, B-153, B-154, B-164, B-246, B-268, B-279.

## Test results

- Local, run: `HeldKeyLogicTest` 11/11 (Kotlin 2.0.21 compiler from the local Gradle install, JUnit 4.13.2; the compiler needed stub `org.jetbrains.annotations` classes because no annotations jar is installed here).
- Local, run: `.claude/scripts/behaviour-check.sh`, `english-check.sh`, `protected-check.sh`, `ui-check.sh`: see the commit report.
- Not run: Gradle, Android SDK, device. The Compose handlers are not compiled locally; CI build (`build.yml`, workflow_dispatch) is the compile check.

## Device test steps (Fire TV and Android TV, not device tested)

1. Live TV, a channel list with many channels: one Down moves one row; hold Down: steady movement, stops at the last channel, no jump.
2. Live TV category column: hold Down and Up the same way; a single Down on the last row still wraps to the first.
3. Movies > Categories: hold Down in the category column; a single Down moves one row.
4. Movies > a category: hold Right and Down in the title grid. A single Left in the first column goes back to the same category (B-001, B-002).
5. Quick double press of Down: both steps happen. A press pair closer than about 0.1 s may count as one; report it if a normal double press loses a step.
6. Live TV: Left from the channel list goes back to the same category (B-003); long OK on a channel still jumps to the last channel (B-164).

## Open

- Home and Browse card rows, `CatRow` Right repeats, the Movies / Series category column: not covered (TECH-DEBT 25).

## Review fix R-12 (review of 14 Dec 2026)

- Fixed: `HeldKeyLogic.Tracker` lets the first quick re-press (no repeat count, within 90 ms of the release) after a let-through press pass and throttles only from the second quick re-press in a row; a real press resets the run. `HeldKeyLogicTest` 14/14 (3 new, 2 changed). Device step: B-280 step 5.

## Review fix R-13 (review of 14 Dec 2026)

- Fixed: `HeldKeyLogic.Tracker.isRepeat` (read-only, same rule as `press`) replaces `repeatCount == 0` in the two edge-wrap conditions of `LiveTab` (channel list, category column). Left back to the category stays on `repeatCount == 0`. `HeldKeyLogicTest` 17/17. Device step: B-280 step 5a. R-19 (instant hold jump for such remotes) is not done: it changes how the list scrolls (see the review file).

## Review fix R-19

- \`LiveTab\` sets \`LiveHold.lastRepeat\` from \`isRepeat\` instead of \`repeatCount > 0\`, so remotes that fake a hold get the instant hold jump. Device step: B-280 step 5b.
