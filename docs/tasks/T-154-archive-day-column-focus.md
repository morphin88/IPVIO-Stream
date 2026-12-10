# T-154 – Archive panel: the Day column cannot be reached with the D-pad (issue #231)

Status: implemented, approved by the maintainer (player file), not compiled, not device tested.
Numbering: T-153 and B-146 were used by #253 (now in `dev`). B-147 is taken in `dev` by T-157 (#209), so this task uses T-154 and B-154.

## Goal

In the Archive (catch-up) panel of the player, Left/Right moves the focus between Channels, Day and Shows, and Up/Down picks a day.

## Cause (read in the code, **unverified on a Fire TV**)

`PlayerArchive.kt`, three places:

1. Left/Right handlers called `requestFocus()` inside `runCatching` and returned `true` in every case. A failed focus move did nothing, and the normal focus search never ran.
2. The focus target of the Day column (`daySel`) sits on the selected day row only. While the programme of a channel loads (`progs == null`) the column shows a plain text without a focus target, so Right from the channels failed (slow on a Fire TV Stick).
3. The show list used `rememberLazyListState(start)` without a key. After a day change the old scroll position stayed, and the focus target (`progFirst`) could be a row that was not composed, so Right from the Day column did nothing. The day list could also have its selected row off screen.

## Changes

| File | Change |
|---|---|
| `PlayerArchive.kt` | `moveFocus`: focus the target; if its row is not composed, scroll to it and focus it a moment later; if there is no row, return `false` so the normal focus search runs. List states are hoisted. The show list gets a new state per day and channel, starting at the row that takes the focus. The loading text of the Day column takes the focus and hands it to the selected day when the days arrive |
| `ArchiveFocusLogic.kt` | New, no Android imports: start index, selected row, programme target, "may the key be used" |
| `ArchiveFocusLogicTest.kt` | New JVM tests (11) |

Unchanged: playback, archive URLs, `Catchup`, EPG loading, stored data, routes.

## Risks

- Player file (CLAUDE.md section 5/6): approved by the maintainer for this issue.
- Visible change: the Day column is reachable. The key now falls through to the normal focus search when no row can take the focus; the geometric search may then pick a neighbour column.
- The retry after `scrollToItem` (5 x 40 ms) is a timing assumption, not measured.

## Tests

`ArchiveFocusLogicTest`: written, **not run** (no Gradle here). Compose focus behaviour itself needs a device.

## Device test steps

See B-154 in `docs/BEHAVIOUR-REGISTER.md`.
