# T-359 – Live TV: Left and Right return to the focused channel (issue #432)

## Goal

In Live TV, Left from the channel list and then Right must land on the channel that was focused, not on the first channel.

## Changes

- `app/src/main/java/com/ipvio/stream/LiveChanReturnLogic.kt` (new): picks the row to focus from the channel last focused per category. No Android imports.
- `app/src/main/java/com/ipvio/stream/LiveTab.kt`: remembers the focused channel per category (`chanMemo`, session only) and `enterChannels()` focuses that row through a new focus requester (`backReq`); it scrolls only when the row is off screen.
- `app/src/test/java/com/ipvio/stream/LiveChanReturnLogicTest.kt` (new): 5 JVM tests.

## Not changed

- `PlayerScreen.kt` (protected area): the channel list inside the player (second half of #432) is left for a separate task.
- SharedPreferences keys and `LiveMemory`: the memory is in memory only, nothing is stored.

## Acceptance criteria

1. Left and then Right focuses the same channel (emulator: Cooking Channel, row 20, stays focused).
2. Leaving a category and coming back focuses the channel last focused there.
3. A category without a remembered channel starts at the first channel.
4. `behaviour-check.sh` passes; the Left-key category memory still works.

## Risks

- The memory is per category name within the session; after a restart the list starts at the first channel as before.

## Documentation

`CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-409.

## Test results

- `LiveChanReturnLogicTest`: 5 tests, 0 failures (run 2026-12-20).
- Emulator (Android TV, replica mock): criteria 1 and 2 pass (before the fix: focus jumped to row 1, "Love Nature 4K").
- Full unit test suite and behaviour check: see the pull request.
- Real device: not run.

## Status

done (emulator), not device tested
