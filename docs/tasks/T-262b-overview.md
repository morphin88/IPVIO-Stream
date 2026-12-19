# T-262b: Sports Hub Overview (step 2 of T-262)

- **Status:** implemented, not device tested, not built. Branch from `claude/relaxed-fermi-dslro4` (step 1). No pull request.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 2. Decisions used: D1 (shared components as they are), D2 (session only), D3 (drop the "Sports" row, keep the news row). D5 (reminder, hide results, Archive) not approved and not built.

## Goal

A shorter, denser Overview with the sport bar: featured game and "Today for you", compact live cards, your leagues, coming up, today's results, news.

## Changes

- `SportFilterLogic.kt`: `BAR_TABS` now includes 0; new pure helpers `yourGames`, `leagueCounts` (`LeagueCount`), `yourLeagues`, `rows`.
- `SportUi.kt`: `MatchCard` got the parameter `compact` (private `CompactMatchCard`: competition and status, two team lines, play mark and star). Existing calls unchanged.
- `SportHub.kt`: `buildOverview` takes sport and "Favorites only" and filters every list off the main thread (counts for the bar ignore the chosen sport); `HubOverview` shows `HubSportBar`; new `HubOverviewBody`, `YourGamesPanel`, `CompactCardRows`. Featured crests 110 to 72. "Sports" row removed. "Coming up" is 3 rows instead of a card row; results and live cards 4 per row, up to 8 (before: a row of up to 30).
- `DictT262.kt` (new) and `Lang.kt`: two new texts ("Your leagues", "{0} live · {1} today"), 9 columns. "Today for you", "No games from your favorites today." and the other labels reuse existing keys.
- Not changed: storage, stored keys, player and IPTV code, `SportHubPrefs.kt`.

## Risks

- Focus path tab bar > sport bar > featured/"Today for you" and Down through the card rows: **unverified**.
- Fewer results and live cards are reachable on the Overview (8 instead of 30); the full lists are on Live and Schedule.
- The "Your leagues" tile shows the count in its name (up to 2 lines, long names are cut).
- Favourite leagues are shown in the order they were added, limited to 12.

## Test results

- `SportFilterLogicTest` and `SportHubLogicTest`: 30/30 (kotlinc 2.0.21, JUnit 4.13.2, run here).
- Syntax of `SportHub.kt`, `SportUi.kt`, `DictT262.kt` parsed with kotlinc (no syntax error; type errors expected without the Android classpath).
- behaviour-check 767 markers, 0 missing; ui-check 0 over baseline; protected-check (base `origin/dev`): no change; english-check: 0 new findings (1 MSG and 2 KEY are German translation keys passed to `HubLoading`/`Text`, allowed).
- Not run: Gradle, Compose compile, device. Device steps: B-351.
