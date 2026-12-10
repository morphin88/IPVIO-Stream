# T-151: TV guide time window and guide focus

Status: implemented, unit tests pass locally, tested by the contributor on two Android TV devices (1.5.5 and 1.5.6 builds).

The "Last modified" sort for TV shows that was first part of this task is now its own task, T-159, in a separate pull request.

## Goal

1. The TV guide keeps a steady time window while moving through channels and shows, and long shows that started
   before the window stay visible.
2. Moving Left/Right in the guide reaches the running show and the channel name in one press.
3. The info panel names the channel when there is no programme data.

## Affected files

| File | Reason |
|---|---|
| `GuideWindowLogic.kt` (new) | Pure logic: window anchor at the current half hour, label shift of shows that started earlier, window for a selected show, Left at the window edge |
| `PlayerGuide.kt` | Uses `GuideWindowLogic`; programme blocks not clamped by the row width (`wrapContentWidth(unbounded = true)`); label offset; Right from the channel to the running show; Left at the window edge to the channel; the panel shows the channel and its current show, or "No guide data available" |
| `docs/BEHAVIOUR-REGISTER.md` | Entry B-148 |

## Acceptance criteria

- Up/Down in the guide does not move the time window; the window stays at the current half hour.
- A show that started before the window (e.g. a film from 17:30 at 18:30) shows its title at the window's left edge.
- Selecting a running show keeps the window at the current time, not at the show's start.
- Right from a channel name focuses the running show; Left from the first show in the window focuses the channel name.
- A channel without programme data shows its name and "No guide data available" instead of the key hints.

## Risks

- Left at the window's left edge now goes to the channel name; older (catch-up) shows are reached with the seek keys
  (one day back) or by moving the window, not by Left.
- `PlayerGuide.kt` is a protected file (CLAUDE.md section 5). The change is limited to the guide's window, focus and
  info panel; playback is not touched.
- No new UI text: the panel uses existing dictionary keys.

## Tests

- `GuideWindowLogicTest` (15 tests). Full unit test run: see the pull request.
- `.claude/scripts/behaviour-check.sh`: all markers present.
- Manual on TV: see the test steps of B-148 in `docs/BEHAVIOUR-REGISTER.md`.
