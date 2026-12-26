# T-490 Sports Hub: crash on open, several channels per game, channel window (feedback H1)

**Status:** built and checked here; **not device tested**.

## Goal
Feedback H1 of `docs/redesign/FEEDBACK-3.md`.

## Done
- **Crash** (`IllegalArgumentException`, duplicate lazy-list key): reproduced on Robolectric with the same headline twice in the
  news row. Headlines stand once; keys of game rows, team pages, squads, table groups and guide entries are unique
  (`SportListLogic`, `LazyKeysLogic`).
- **Crash line**: class, method and line; the R8 mapping id once, shortened (`CrashFramesLogic`).
- **Several channels per game**: `ipvio_sportfix` / `m` keeps one line per channel, old entries read the same (`SportFixLogic`).
  The page removes single channels; "Assign automatically" removes all.
- **Channel window** (`SportChannelPicker.kt`): search over every channel (name and category, sports first, built in the
  background), per row logo, name, category, current programme with time and progress, description under the cursor, next one.
- **Speed**: guide scan at the priority of background work, text of each guide entry prepared once, title pattern once per
  title, slot sorting off the main thread, sort keys of "On TV" computed once. Same results.

## Affected files
`SportData.kt`, `SportWatch.kt`, `SportChannelPicker.kt`, `SportChannelPickLogic.kt`, `SportListLogic.kt`, `SportLeague.kt`,
`SportUi.kt`, `SportChannels.kt`, `SportChannelShows.kt`, `SportShowGroupLogic.kt`, `SportMatch.kt`, `SportBar.kt`,
`SportLogic.kt`, `SportHub.kt`, `CrashFramesLogic.kt`, `DictT490.kt`, `Lang.kt`.

## Measurements
Synthetic data on the build machine (56,000 channels, 23,000 sports channels, 149,000 guide slots; more slots than in the
user's log), warm runs: collect + text preparation + word index about 2.3 s before, 1.3 s after. The user's 7.3 s on the
emulator were not reproduced; the effect there is **unverified**. Channel search over 60,000 names: 22 ms per keystroke (JVM).

## Risks
Older app versions read only one line per game (the last one), which is still a valid choice.

## Test results
On the merged branch: `testDebugUnitTest` 3681 tests passed, `assembleDebug` passed; `behaviour-check` 0 missing, `ui-check`, `focus-check`,
`untranslated-check` without findings. `protected-check` against `origin/dev` lists no change of this task. Pictures (Roborazzi):
channel page and window on TV, large text, phone landscape.

## Device test steps
Register B-640 to B-644.
