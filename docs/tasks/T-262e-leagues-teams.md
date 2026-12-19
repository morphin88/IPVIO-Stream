# T-262e: Sports Hub Leagues and Teams (step 5 of T-262)

- **Status:** implemented, not device tested, not built. Branch `claude/t-262e-leagues-teams` (from `claude/t-262d-schedule`). No pull request.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 5. Decisions used: D1, D2, D4. D5 not approved and not built.

## Goal

Leagues as a logo grid with the standings beside it, Teams as a crest grid with search and a league filter, both following the sport bar.

## Changes

- `SportFilterLogic.kt`: `BAR_TABS` now `0..4` (Leagues is tab index 3, Teams 4, as in `HUB_TABS`); pure `splitLeagues` (top leagues by `SportData.POPULAR`, else the first 8), `chosenLeague` (choice falls back when the sport changes), `teamsView` (search by name or abbreviation, favourites first).
- `SportLeague.kt`: `HubLeagues` and `HubTeams` rebuilt, new private `TileRow` (equal-width columns, last row padded). Leagues: grid 4 per row, chips for other competitions, standings with league dropdown (`standingsItems`, unchanged); OK on a tile or chip opens the League Center, OK on a row the Team Center. Teams: `Field` search (48 dp), `DropdownPill` league, grid 6 per row, "My teams" row kept above while nothing is searched.
- `SportHub.kt`: both tabs get the sport and favourites state and `sportReq`.
- `DictT262.kt`: one new row, "Other competitions" (see `TRANSLATION-QUEUE.md`). Other texts reuse existing keys.
- Tests: `SportFilterLogicTest` (15 new, one old assertion updated for the new bar tabs). Register B-354 (B-350 marker updated), TESTING T174, CHANGELOG.

## Visible changes

- Leagues: one grid of top leagues instead of one logo row per sport; the sport bar chooses the sport. Leagues of a sport beyond the top ones are chips; before they were all tiles.
- Teams: the league pills row is a dropdown; the grid has 6 per row (was 7); new search field.
- On both tabs the numbers in the sport bar are leagues per sport (there are no games to count).

## Left out, on purpose

No D5 features. "Favorites only" on Teams filters the grid to favourite teams of the chosen league; favourites of other leagues stay in "My teams".

## Risks

- Grid and table widths on a phone, the focus path (sport bar > grid / search > table), and the standings request per chosen league on a Fire TV Stick are **unverified**.
- `Field` in a `Row` inside the tab: the on-screen keyboard behaviour is the shared one (B-005 style), not re-tested here.
- Kotlin `smart cast` of `cur` in the table row lambda is written with `?.let`; not compiled.

## Test results

- behaviour-check 777 markers, 0 missing; ui-check 0 over baseline; protected-check clean; english-check only translation keys.
- JVM tests run with the Kotlin 2.0.21 compiler jar from `/opt/gradle-8.14.3/lib` (no download needed) and JUnit 4.13.2: `SportFilterLogicTest` 42/42 (includes the 8 T-262d tests that were unrun before), `SportHubLogicTest` 13/13.
- Not run: Gradle, Compose compile, device. Device steps: B-354.
