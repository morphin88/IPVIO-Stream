# T-403 – Sports Hub: eight tabs again, denser, several sports, all sports channels

## Goal
Task F7 of the maintainer's feedback after the first device test (`docs/redesign/FEEDBACK-1.md`): the Sports Hub was too large and had lost the tabs of the earlier version. Smaller and denser everywhere, the eight tabs back with Leagues and Teams apart, several sports at once, every sport visible on Channels and Archive, and the page "All sports channels" back.

## Critique before the change (impeccable critique, from code and pictures: 22 of 40)
- The overview shows 10 entries (7 different games) on 960x540 dp; the featured game alone takes a third of the screen (P1).
- Full-width rows of 48 dp with a lot of empty width; the schedule shows 8 games (P1).
- Four areas hide Live, Leagues, Teams and Favorites one level down (P1).
- Only one sport can be chosen (P1).
- Channel tiles and the list of all channels push everything below the fold (P2).

## Layout
Primary path: which game runs now and on which channel. Two columns of two-line cells (teams and score; competition and channel) read left to right, then down. One low strip leads the overview. Headings 16 sp, names 14 sp, second line 12 sp; keys 30 dp on TV, 48 dp on touch. On a phone held upright and beside an open page: one column.

## Numbers (pictures with invented data, 960x540 dp, TV)
| Page | Before | After |
|---|---|---|
| Overview: entries / different games visible | 10 / 7 | 19 / 17 |
| Schedule: games visible | 8 | 27 |
| All sports channels: channel rows visible | (no such page) | 8 |

## Affected files
- New: `SportAllChannels.kt`, `DictT403.kt` (6 texts in 16 languages), test `DictT403Test`.
- Rewritten: `SportHubLogic.kt` (tabs, sections, several sports).
- Changed: `SportHub.kt`, `SportBar.kt`, `SportUi.kt`, `SportToday.kt`, `SportSchedule.kt` (with the Archive tab), `SportMine.kt`, `SportChannels.kt`, `SportLeague.kt`, `SportMatch.kt`, `SportTeam.kt`, `SportWatch.kt` (sizes), `SportFilterLogic.kt`, `SportHubPrefs.kt`, `SportSettings.kt`, `SportQuick.kt`, `SportQuickLogic.kt`.
- Shared: `Lang.kt` (one call for the new texts).
- Tests adapted: `SportHubLogicTest`, `SportFilterLogicTest`, `SportArchiveLogicTest`; picture tool `docs/redesign/tools/SportShotTest.kt.txt`.

## Decisions (maintainer away, recommended solution taken)
- "All sports" is its own state: from there the first sport is the only one, more are added. (The playlist menu ticks everything under "All"; for sports that would mean unticking a dozen boxes first.)
- The choice of sports is now stored (`ipvio_sportset`, new key `sports`), like the playlist choice. No older version stored one; a single sport written alone is read as a choice of one. The key is in the backup with its file.
- The switch "In the archive only" of the schedule is gone, its place is the tab Archive. This also removes the case where it stayed on and hid coming games. Past days of the schedule still mark games found in an archive.
- "All sports channels" lists the sports channels; a channel counts for the sport of its name or group and of its shows. My teams shows the channels whose guide names a saved team, Calendar the games of your teams of seven days.
- Tabs and sections of the overview are ordered lists with fixed ids, so F8 can order and hide them. Nothing about order is stored yet.

## Data
Keys `start` and `hidden` keep the numbers of the eight tabs (the four-area version wrote the same numbers). New key `sports`. No other change.

## Audit after the change (impeccable audit, native; from code and pictures, no device): 16 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | State never by colour alone, tabs and keys announce their state, 48 dp on touch. Second lines are 12 sp: readable on a picture, from the sofa only a device shows it. |
| Performance | 3/4 | Cells in lazy rows, one background job per model as before; the channel page reads the guide only for rows on screen. Not measured. |
| Theming | 4/4 | Tokens only, `ui-check` clean. |
| Conformance | 3/4 | Back one level everywhere. Team names are cut on a phone in two columns. |
| Adaptivity | 3/4 | TV, weak device, phone landscape, tablet drawn; on the tablet with a page open the tabs scroll sideways. |

Found in the pictures and fixed: the sport keys on Channels and Archive had no name (weighted text in a sideways list); "Postponed" was cut in the time column; the page of a game kept its large score and crests.

## Test results
- `testDebugUnitTest` and `assembleDebug` without failures.
- `behaviour-check` 0 missing, `ui-check` nothing new, `focus-check` 0 findings, `untranslated-check` 0 findings, `protected-check` against `origin/dev` no change.
- Not run: any device.

## Not checked
- Ticking sports with the keys (the picture tool sends no keys into a menu), the Archive tab with hits (pictures show the empty state), "Calendar" of the channel page with keys.

## Status
Done in code and pictures, not device tested. Test steps: B-447, B-480 to B-485.
