# T-390 – Redesign: Sports Hub with four areas in the key look

## Goal
Package 6 of the redesign. The Sports Hub shows at first glance what runs now, what comes next and on which channel. Eight tabs, a sport bar and a second channel page become four areas with one filter; every page of the hub uses the elements of the key look. Approved scope: `docs/redesign/FUNCTIONAL_PROPOSALS.md` section 1.

## Critique before the change (impeccable critique, from code and pictures: 18 of 40)
- Eight tabs plus a sport bar take two rows before the first game. "Overview", "Live", "Schedule" and "Archive" show the same games in different rows (P1).
- The rows name only the number of channels ("3 channels"), never the channel. That is the question a viewer has (P1).
- OK does different things: it starts a channel on one tab and opens a page on another (P1).
- Up to nine equal buttons on the page of a game, the main action does not stand out (P1).
- Eight kinds of game rows with different columns; scores do not stand under each other, digits have different widths (P2).
- One shared "last answer was fine" flag: one league that answers hides a service that is down; a link can open a hidden tab without a tab in the row (P2).
- "No games found today" is a dead end (P2). White focus with dark text next to the new pages (P2).

## Affected files
- New: `SportToday.kt`, `SportSchedule.kt`, `SportMine.kt` (areas), `SportStateLogic.kt` (states, main button), `DictT390.kt` (32 texts in 16 languages); tests `SportStateLogicTest`, `DictT390Test`; `docs/redesign/tools/SportShotTest.kt.txt` (pictures with invented leagues and teams).
- Rewritten: `SportHub.kt` (frame, areas, menu of a game), `SportHubLogic.kt` (mapping of the old tab numbers), `SportBar.kt` (`HubKey` and the controls), `SportUi.kt` (one game row, cards, states), `SportChannels.kt`, `SportTeam.kt`; page parts of `SportMatch.kt`, `SportLeague.kt`, `SportWatch.kt`.
- Changed: `SportData.kt` (answer and failure per league, no new addresses), `SportHubPrefs.kt`, `SportSettings.kt`, `SportQuick.kt` (area names only), `SportAlerts.kt` (look; the score overlay dialog has two more rows), `SportFilterLogic.kt`, `SportOverviewLogic.kt`, `SportArchiveLogic.kt`, `SportTouchLogic.kt`, `KeyLookPages.kt`.
- Removed: `SportTab.kt` (earlier channel page), `SportTable.kt` (its table dialog), `SportArchive.kt` (its search moved to the schedule).

## Where the contents of the removed page are now
| Earlier channel page | Now |
|---|---|
| Sports list, running and later shows, sports channels | Channels, with the filter of the hub |
| Calendar and games of your teams | My teams & leagues, "Next games of your teams and leagues" |
| Choose teams | "Find teams", page of a team |
| Choose leagues, results on or off, alerts and delay | Settings > Sports Hub, quick settings |
| Score window: names or logos, playing time | "Score overlay" dialog (settings and player) |
| Games by league with "Table" and "Correct channel" | Schedule, page of the league, page of the game > channels |

## Decisions (maintainer away, recommended solution taken)
- "All leagues", "Find teams" and "all running games" are lists one level below their area, not parts of one long page: with a remote the way past every team would be too long.
- The archives are searched on their own for past days only. For today the search starts with "In the archive only", because it reads the guide of up to 120 channels.
- "Hide results" left the page of the former Archive tab; it stays in the quick settings and the settings, and now also covers the report, the events and the form of a team.
- The service counts as down when at least half of the asked leagues do not answer, because some addresses are not verified.
- "No channel" is only said inside the 48 hours the hub reads from the TV guide.
- Tablet with list and page side by side, and portrait on the phone, belong to package 8b. The rows already have a two-line form for narrow screens (not drawn).

## Data
No new keys, no new sources, no change of the backup. `start` and `hidden` in `ipvio_sportset` keep the old numbers; an area writes all of its old numbers.

## Audit after the change (impeccable audit, native; from code and pictures, no device): 17 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Text at least 15 sp, state never by colour alone, tabs and switches announce their state, icon keys have a spoken name, 48 dp on touch. The columns of a row are read as one line without names. |
| Performance | 3/4 | One background job per game as before, plain hero and no news, squad or channel pictures on a weak device, no motion except the shadow of the focus. Not measured on a device. |
| Theming | 4/4 | Tokens only, `ui-check` clean, `RadiusHub` removed. |
| Conformance | 4/4 | Back goes one level everywhere, actions of the menu are visible keys on touch. |
| Adaptivity | 3/4 | Phone in landscape drawn; main button still a pill there (package 8b). Portrait and tablet not drawn. |

Polish: marks and channel keep their place so the scores align; buttons grew from about 10 to 14 sp; day and time no longer appear twice on the page of a game; a draw dims no team; the cursor goes to the tab when the pressed button disappears (retry, reset the filter).

## Checks
See `docs/redesign/STATUS.md`, package 6. Not run: device.
