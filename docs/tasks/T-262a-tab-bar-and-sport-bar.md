# T-262a: Sports Hub tab bar and sport bar (step 1 of T-262)

- **Status:** implemented, not device tested, not built. Branch `claude/relaxed-fermi-dslro4` (from the plan commit of `claude/festive-feynman-kw9sms`). No pull request yet.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 1. Decisions used: D2 (sport bar and Favorites only: session only, nothing stored). D1 (corner radius) is not touched: the hub uses the shared `FilterPill` as it is.

## Goal

One sport bar under the tabs (All, sports with games and their numbers, "Favorites only"), the tab order of the draft with a reserved Archive index, and a quick settings button at the end of the tab bar.

## Changes

- `SportHubLogic.kt`: `TAB_COUNT` 8, `ARCHIVE = 7`, `ARCHIVE_READY = false`, `ORDER`, `available()`; `visible()` returns screen order and never shows the Archive yet. Stored values `start` and `hidden` keep their meaning (0 to 6 unchanged, 7 new).
- `SportFilterLogic.kt` (new, pure): `BAR_TABS`, `filter`, `counts`, `chips`.
- `SportBar.kt` (new): `HubSportBar`. Chips with `FilterPill`, the chosen chip carries the requester `sportReq` (Down from the tab bar).
- `SportHub.kt`: tab row in screen order; `HubMemory.favOnly`; Live and Schedule use the bar; Live loses its sport dropdown and star (competition dropdown stays); Schedule loses its sport dropdown and now also filters by "Favorites only"; the score overlay pill at the end of the tab bar is replaced by the quick settings button (opens Settings > Sports Hub, where `ScoreOverlayDialog` is still reachable); `SportHub` gets the parameter `onSettings`.
- `HomeScreen.kt`: passes `onSettings` (`SettingsNav.SPORT`).
- Not changed: `SportHubPrefs.kt`, `SportSettings.kt` (the list of tab names has 7 entries; Archive gets its name in step 7, where `ARCHIVE_READY` becomes true).

## Not in this step (plan)

Sport bar on Overview, Leagues, Teams, Favorites, Channels (steps 2, 5, 6; add the tab number to `BAR_TABS`). Quick settings panel (step 8). Archive (step 7). Sport dropdown composables `SportDropdown` and `SportFilter` stay in `SportUi.kt` (unused by the hub now).

## Risks

- Focus path Down/Up between tab bar, sport bar and content: unverified, device test needed.
- Before: Live remembered the favourites star only per visit; now "Favorites only" is shared by Live and Schedule and kept for the session (intended by the plan).
- The lit state of the score overlay icon (`SportAlerts.miniOn`) is no longer shown in the tab bar.

## Test results

- `SportHubLogicTest` and `SportFilterLogicTest`: 23/23 passed (kotlinc 2.0.21, JUnit 4.13.2, run here).
- behaviour-check: 759 markers, 0 missing; protected-check (against `origin/dev` and `HEAD`): no change; ui-check: 0 over baseline.
- Not run: Gradle, Compose compile, device. Device steps: B-350.
