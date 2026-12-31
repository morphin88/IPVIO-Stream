# T-664 Sports Hub: only cricket, no games, no tables

- Goal: the Sports Hub shows the games, tables and pages of all ESPN leagues again.
- Cause: `site.api.espn.com` answered every request of the contributor with "403 Access Denied" (checked 2026-12-27; other projects report it since about 2 December 2026). On 2026-12-28 both hosts answered identically from another network, so the refusal does not happen everywhere. Cricket was the only sport on `site.web.api.espn.com`, which still answers and has the same paths. The refused requests became empty lists, so the league page said "No games today.".
- Affected files: `EspnLogic.kt` (new, all ESPN addresses), `SportData.kt`, `SportLeague.kt`, `SportMatch.kt`, `EspnLogicTest.kt`, docs.
- Change: all ESPN requests use `site.web.api.espn.com`. The leader lists ("statistics") are asked for soccer only: for the NFL, the NHL and college football the answer is 12 to 28 MB in a form the app does not read; NBA and MLB have no lists there.
- Acceptance criteria: today's games, tables, match details, team, player and news pages load for the ESPN leagues; cricket is unchanged.
- Risks: the addresses are unofficial and can change again. No stored data is touched.
- Not part of this task: the league page says "No games today." also when the service does not answer.
- Documentation: `CHANGELOG.md`, B-991, TESTING T542. No website page is affected.
- Test steps: 1. Sports > Overview: games of several sports, no line "The results service is not responding right now.". 2. Leagues: the Premier League table is shown. 3. Leagues > NFL on a game day: the games are listed and a table tab is there. 4. Open a game, a team, a player. 5. Premier League: top scorers are shown.
- Test results: 4,854 unit tests, 0 failed, 3 skipped. Real answers of the new address checked for 13 leagues from a PC. Android 14 TV, bench build: steps 1 to 3 pass (NBA, NHL and cricket on the Overview, the Premier League table, 9 NFL games with a table), and the game page of step 4. **Not device tested:** team page, player page, top scorers.
- Status: done, waiting for review.
