# T-594 Sports Hub screens: crash in "Assign channel", lost cursor, archive search, league and team page

Findings S18-01, 02, 03, 04, 08, 09, 10, 11 (`docs/audit/stage-18-sports-screens.md`). S18-05, 06, 07 belong to another session.

Done. The work of a stopped session was reviewed and checked. Not device tested.

## Cause and change
| Finding | Holds? | Change |
|---|---|---|
| S18-01 old search texts with a new channel list | yes, from the code; the crash was **not** reproduced | `SportPickTexts` keeps the texts together with their list; a new list gets new texts |
| S18-02 archive search done without a guide | yes, from the code | the day counts as searched only when at least one guide had a past show; otherwise the search runs again when a guide is loaded |
| S18-03 cursor lost when games move | yes, reproduced | the row with the cursor keeps its key (`SportListLogic.holdRow`), the cell belongs to its game; the row is scrolled into sight when it moves |
| S18-04 cursor lost when the archive show is found | yes, reproduced | one call of `GameCell`, with `archive` |
| S18-08 game menu changes under the cursor | yes, reproduced | rows are keyed by their action; "Watch" stays once it is there |
| S18-09 league page keeps an old score | yes, reproduced | newest scores of the feed, days with a running game are loaded again |
| S18-10 same game on two days | from the code; **not** reproduced. Only sports without days: team leagues are made distinct already | the day is part of the key; both rows stay (as decided for T-565) |
| S18-11 "Try again" on the team page | yes, reproduced | the cursor goes to the tabs, the page shows that it loads |

No text, key, stored name or format changed.

## Affected files
`SportChannelPicker.kt`, `SportSchedule.kt`, `SportUi.kt`, `SportListLogic.kt`, `SportToday.kt`, `SportLeague.kt`, `SportHub.kt`,
`SportScreenLogic.kt` (new); tests `SportScreenLogicTest.kt`, `SportHeldRowTest.kt` (new); `docs/redesign/tools/SportFocusTest.kt.txt` (new:
remote keys on the real pages, prints where the cursor is).

## Test results (24 December 2026)
- `testDebugUnitTest` with `assembleDebug`: successful. 562 test classes, 4,346 tests, 0 failures, 0 errors, 2 skipped.
- behaviour-check: 2,063 markers, 0 missing. ui-check: 0 entries over the baseline. focus-check: 0 findings. untranslated-check: 0 findings.
- protected-check against the merge base: no change. Against `origin/dev` it reports `pref "ipvio_fallbacks"`; that difference is already on the audit branch (`dev` has moved), this branch does not touch it.
- english-check: no new German in comments or identifiers. It lists the German keys that `SportFocusTest` looks for on screen.
  Changed at the merge: the tool runs the app in English and looks for the English labels; run again, same results.
- `SportFocusTest` (remote keys on the real pages), old code and new code:

| Finding | Old code | With the change |
|---|---|---|
| S18-01 | `IndexOutOfBoundsException` after the list was replaced | hits of the new list |
| S18-02 | stays empty after the guide is loaded | the game appears |
| S18-03 | cursor on the sidebar | stays on its game, in sight |
| S18-04 | cursor on the sidebar | stays on its game |
| S18-08 | the cursor is on "Switch to channel" after the channel is found | stays on "Remind" |
| S18-09 | new score not shown | new score shown |
| S18-10 | crash "Key ... was already used" (tennis, two days) | both rows shown |
| S18-11 | cursor stays on "Try again", no loading line | cursor on the tabs, loading line |

- Pictures (`SportShotTest`, `SportCustomShotTest`), old and new code: the differences looked at (schedule, overview, league page, channels tab, all sports channels, a second overview, game page, tablet) are clock times and progress bars only. The other differing pictures were not looked at one by one.
- `AppShotTest` and `SportShotTest` in `docs/redesign/tools/` do not fit the app any more (`MetaRepo.provMem` is an `LruCache`, `Xmltv.publish` takes `(Job, EpgCacheLogic.Data, String?)` and ignores a null job). They ran from corrected copies; the tools are not in this task.

## Risks
- A provider with an archive but without past shows in its guide: the search of a day runs again each time the tab is opened (guides are cached for
  10 minutes).
- A league page with a running game sends one request per interval of the feed (30 to 60 s), answered from the cache when the feed was faster.

## Found on the way, not fixed
- When the focused game itself leaves the list (it ends on "Live"), the cursor is still lost.
- A league that is switched off: a game that starts while its page is open is not noticed until the page is opened again.
- `docs/redesign/tools/AppShotTest.kt.txt` and `SportShotTest.kt.txt` no longer run: `MetaRepo.provMem` is an `LruCache` now, and `Xmltv.publish`
  takes `(null, EpgCacheLogic.Data, null)`.

## Texts for the shared files
### CHANGELOG.md
- Sports Hub: "Assign channel" no longer ends the app when the playlist is refreshed during a search. The cursor stays on its game when games start, end or are found in the archive, and on its action in the menu of a game (T-594, B-874). Not device tested.
- Sports Hub: the archive is searched again when the TV guide was not loaded yet, the league page follows running scores, and "Try again" on a team page shows that it loads (T-594, B-874). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-874 Sports Hub: the cursor stays on its game, the channel window survives a refresh (T-594)

- Expected (cursor): on Live, Overview, Schedule and Archive the cursor stays on its game when games are added or leave above it, and stays in sight. In the menu of a game it stays on its action when a channel is found.
- Expected (channel window): a playlist refresh during a search shows the hits of the new list.
- Expected (archive): a search without any guide is repeated when a guide is loaded. The league page follows running scores. "Try again" on a team page moves the cursor to the tabs and shows the loading line.
- Marker: `value?.of(p.ordered) == null` in `app/src/main/java/com/ipvio/stream/SportChannelPicker.kt`
- Marker: `SportListLogic.holdRow(it, rows, HubCellFocus.held, key)` in `app/src/main/java/com/ipvio/stream/SportUi.kt`
- Marker: `if (read) SportArchiveMemory.finish(day)` in `app/src/main/java/com/ipvio/stream/SportSchedule.kt`
- Marker: `GameCell(g, hub, mod, archive = archive)` in `app/src/main/java/com/ipvio/stream/SportSchedule.kt`
- Marker: `val games = loaded?.let { current(it) }` in `app/src/main/java/com/ipvio/stream/SportLeague.kt`
- Test steps (**not device tested**): 1. Archive tab: move into the list while it is still searching; the cursor stays on its game. 2. Live with running games: wait for a start or an end; the cursor stays. 3. Schedule, yesterday: the cursor stays when the archive mark appears. 4. Hold OK on a game right after the start of the app: the cursor stays on its row when "Watch live" appears. 5. "Assign channel": search, refresh the playlist from the phone, search again. 6. League page with a running game: the score changes. 7. Team page without internet: "Try again".
- Status: JVM tests for the rules; **not device tested**.

### docs/TESTING.md
| T474 | Sports Hub screens (T-594): `SportScreenLogicTest` (search texts only with their own channel list, guide with past shows), `SportHeldRowTest` (row with the cursor keeps its key, keys unique in 3,000 generated changes). `docs/redesign/tools/SportFocusTest.kt.txt` presses remote keys on the real pages. Device steps: B-874 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-594 (B-874, TESTING T474): S18-01, 02, 03, 04, 08, 09, 10, 11 fixed; unit tests and debug build green, not device tested. S18-05, 06, 07 open.

## Status
Done on the branch; device test by the maintainer open (steps in B-874).
