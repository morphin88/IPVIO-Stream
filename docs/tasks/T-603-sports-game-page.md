# T-603 Sports game page and channel lists

Findings S18-05, S18-07 and the rest of S18-06 (`docs/audit/stage-18-sports-screens.md`), and the lost cursor when the focused game
leaves "Live" (found in T-594). Not device tested.

## Cause and change
| Finding | Cause | Change |
|---|---|---|
| S18-05 game page opened before the start never shows statistics or events | the loop ends after one answer for a game that does not run | the details are asked again when the state of the game changes; the 30 s loop runs while the game runs |
| S18-07 titles and channels classified again about once a minute | no result is kept | `SportTextMemo` / `SportCategoryMemo` keep the sport of a show title, of a channel name with its category, and the search text of an entry (also in `rememberSportShows` and the search) |
| S18-06 rest: "All sports channels" filters and maps at every redraw, the Channels tab counts at every redraw | built while composing | remembered until the list or the filter changes |
| "Live": the focused game ends, the cursor goes to the sidebar | its cell is removed | the next game still in the list takes the cursor (else the one before) |

Requests to the sports source: a running game is asked every 30 s as before. A game that does not run is asked once per state while
its page is open (before: once per page). No request while another page of the hub lies above or the app is not visible (before: the
loop of a running game went on).

## Affected files
`SportMatch.kt`, `SportChannelShows.kt`, `SportAllChannels.kt`, `SportChannels.kt`, `SportToday.kt` (the Live cursor), `SportGamePageLogic.kt`,
`SportTextMemoLogic.kt` (both new), `SportGamePageLogicTest.kt` (new), `docs/redesign/tools/SportFocusTest.kt.txt` (two cases).

## Test results (24 December 2026)
- `testDebugUnitTest` with `assembleDebug`: successful. 576 classes, 4,409 tests, 0 failures, 2 skipped.
- protected-check, ui-check, focus-check, untranslated-check, english-check: clean. behaviour-check: 1 marker of B-367 changed (below).
- Changed at the merge: the kick-off case looks for the English tab label (the tool runs in English); run again, same result.
- `SportFocusTest`: kick-off with the page open shows the "Statistics" tab (old code: not). On "Live" the cursor stays in the list
  when its game ends (old code: sidebar). The eight cases of the tool pass.
- Pictures of the channels tab, "All sports channels", favorites and overview: only times and progress bars differ.
- Not checked: the number of requests was not counted on a running page (read from the code), no speed measured for the kept results.

## Not done
- "Live": when the last game of the list ends, the cursor is still lost (the empty state has its own button).
- `SportShowGroupLogic.group` still reads the kind patterns each time, and the team names are still matched per show.
- A game of a switched-off league does not change its state on an open page, so S18-05 stays there until the page is opened again.

## Texts for the shared files

### CHANGELOG.md
- Sports Hub: a game page opened before the start now shows statistics and events once the game runs. On "Live" the cursor stays in the list when its game ends. Less work for the sports lists with a large TV guide (T-603, B-883). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-883 Sports Hub: game page follows kick-off, cursor stays on Live (T-603)

- Expected: a game page open before the start gets the statistics and event tabs after the start. A covered or invisible page asks the service for nothing. On Live the cursor moves to the next game when its game ends.
- Marker: `LaunchedEffect(g.key, g.state, onScreen, owner)` in `app/src/main/java/com/ipvio/stream/SportMatch.kt`
- Marker: `SportGamePageLogic.heir(cursor.games, keys, cursor.game)` in `app/src/main/java/com/ipvio/stream/SportToday.kt`
- Marker: `SportCategoryMemo.of(s.prog.title, s.ch.title + " " + s.ch.group)` in `app/src/main/java/com/ipvio/stream/SportChannels.kt`
- Test steps (**not device tested**): 1. Open a game page shortly before the start and wait: the tabs appear. 2. Live: stay on a game until it ends: the cursor is on a neighbour, not in the sidebar. 3. Channels tab and "All sports channels": same entries as before.
- Status: JVM tests for the rules; **not device tested**.

Changed marker of B-367 (replace the old `hubCells(shown, per, ...)` line for `SportToday.kt`):
- Marker: `GameCell(g, hub, if (g.key == heir) seen.focusRequester(heirFocus) else seen)` in `app/src/main/java/com/ipvio/stream/SportToday.kt`

### docs/TESTING.md
| T483 | Sports game page and lists (T-603): `SportGamePageLogicTest` (page on screen, asked once per state, neighbour for the cursor, kept results equal fresh ones, in the same order). Two cases in `docs/redesign/tools/SportFocusTest.kt.txt`. Device steps: B-883 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-603 (B-883, TESTING T483): S18-05, S18-07 and S18-06 in its files, lost cursor on Live; unit tests and debug build green, not device tested.

## Status
Done on the branch; device test by the maintainer open.
