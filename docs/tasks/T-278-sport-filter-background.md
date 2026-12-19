# T-278 – Sports channel filter in the background (Sports Hub tab and channel picker)

## Goal

The Sports Hub must not freeze with a very large playlist. `SportTab` filtered every live channel with `SportLogic.isSportChannel` (two patterns per channel) in `remember(live)` while composing, and the channel picker of "Watch live" did the same when the sports channels were not ready yet. Part of the ANR series 02, 04, 06 (stack `SportLogic.isSportChannel`).

## Changes

- `SportWatch.kt`: new `sportChannelsInBackground(live)` (stored result or filtered once and stored, background only); `ChannelPicker` gets its list through `produceState` in the background; until it is there the list is empty, no new element; focus goes to the first row when the list arrives.
- `SportTab.kt`: the sports channels through `produceState`, the same store as the hub prewarm (T-232) and "Watch live", so one pass per list. The "No sports channels found" state shows only after the filter has finished.
- `SportWatchLogic.kt`: `SigOnce` keeps signature and value in one volatile reference; before, a reader on another thread could pair a new value with the old signature. Needed now that background jobs read it.
- Test: `SportBackgroundTest.kt`.

## Not changed

Sports patterns (`SportLogic`), the matching of games to channels, the hub prewarm, stored data.

## Acceptance criteria

1. No `isSportChannel` pass over the whole list while composing `SportTab` or `ChannelPicker`.
2. Same sports channels in the same order as before (JVM test: equal to the Live TV sport genre row, which uses the same filter).
3. One pass per list, reused afterwards (JVM test).
4. `SigOnce.peek` never returns the result of another signature, also with a writer on another thread (JVM test).

## Risks

- Opening the hub before the filter is done: the sports channel count and rows appear a moment later.
- The channel picker opened before the filter is done shows an empty list for that moment.

## Documentation

B-286 (marker and steps added), `docs/TESTING.md` T108, CHANGELOG, WORK_STATE.

## Test results

- `SportBackgroundTest` 3/3 and `SportWatchLogicTest` 7/7 with kotlinc 2.0.21 and JUnit 4.13.2 (`Item` stubbed).
- CI and checks: see WORK_STATE. Device: not tested.

## Status

Done in code, not device tested.
