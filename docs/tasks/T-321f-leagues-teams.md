# T-321f: Sports Hub Leagues and Teams tabs (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321f-leagues-teams-r2` (from `claude/t-321e-archive-r2`). No pull request.
- **Goal:** the Leagues and Teams tabs match `docs/design/sports-hub/leagues.png` / `leagues.html` and `teams.png` / `teams.html` and fix the findings of the real screenshots `real-app-2026-12-17/leagues.png` and `teams.png` (1920 x 1080 = 2 x dp; draft px / 1.333 = dp).
- **Affected files:** `SportUi.kt` (new `HubTile`, `hubStandingsItems`; private `HubCardFrame` got `padH`, `HubRowFrame` got `fill`), `SportLeague.kt` (`HubLeagues`, `HubTeams` rebuilt; private `TileRow` removed), `SportBar.kt` (`HubDropdown`: blank label and `height`; `HubHead`: `size`, `raw`), `Ui.kt` (`Field`: optional `leading`, `textSize`, `padStart`), `AppIcons.kt` (new `AIcon.Search`), `SportFilterLogic.kt` (`standingsColDp`, `standingsFontSp`, `showGroupName`), `DictT321.kt` (+1 text x 16 languages), tests `SportFilterLogicTest` (+6), `DictT321Test` (10 rows, +1 test), docs.
- **Not changed:** `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `LogoTile`, `HubCardBox`, `standingsItems` (League Center, Team Center), the data (`SportStandings`, `splitLeagues`, `chosenLeague`, `teamsView`, favourites), the sport bar, OK actions (`HubPage.League`, `HubPage.Team`), protected keys and files. Defaults of `Field`, `HubDropdown`, `HubHead` are unchanged (new parameters only).

## Differences found (draft and real screenshot against the old code) and what closed them
### Leagues
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 1 | Tiles: 4 per row, 96 dp high, round crest 39 dp with the abbreviation, name 15 sp in up to two centred lines, 9 dp gap, white 4 px frame and zoom 1.04 on focus. Real app: 150 dp tiles with a 64 dp logo, the abbreviation drawn under the logo ("CHA", "PRE" behind it), logo cut by the tile, name below | `LogoTile` (`HubCardBox`, `TeamLogo` draws the text and the image on top of each other), `TileRow` with 14 dp gap | `HubTile` on `HubCardFrame` (same card as the Overview) with `LiveCrest` (abbreviation only until the logo has loaded, logo inside the disc); `HubGrid` 4 per row, 9 dp gap |
| 2 | Star on a favourite: dark round badge (22.5 dp) top right with a gold star | 18 dp gold star over the logo | badge in `HubTile` |
| 3 | Heading "Top leagues" 22.5 sp bold above the tiles. Real app: none | no heading | `HubHead` "Popular leagues", only when top leagues exist (existing text "Popular leagues", see decisions) |
| 4 | "Other competitions": heading 18 sp, chips 36 dp high, 4.5 dp corners, 7.5 dp gap, **wrapping** into lines. Real app: a scrolling row, the last chip ("Liga MX") cut at the edge | `HubSectionTitle` 21 sp, `LazyRow` of `FilterPill` | `HubHead(size = 18.sp)` + `FlowRow` of `HubChip(height = 36.dp)` (favourite = green outline as before) |
| 5 | "Table" heading 22.5 sp bold at the left, the league dropdown at the right of the same line (neutral chip, league name and a caret). Real app: the dropdown ("Premier League" with a grid icon, green) at the left and "Tabelle" as small grey text beside it: looked detached | `DropdownPill` + the text "Table" 16 sp muted | heading line: the text "Table" + `Spacer(weight)` + `HubDropdown("", name, ..., height = 36.dp)` (blank label shows the name alone) |
| 6 | Table header muted: "#", "Team", columns; rows 31.5 dp, every second row striped, crest per team, the last column bold (Pts), row under the cursor white. Real app: the header shows the season title in green ("2026-27 English Premier") instead of "Team"; rows 62 dp wide columns | `standingsItems` (shared) | `hubStandingsItems` on `HubRowFrame` (new `fill` parameter for the stripes): header "Team" muted, 24 dp `LiveCrest`, last column bold, columns 39 dp (34 dp with five or more, `standingsColDp`); group name only with several groups (`showGroupName`) |
| 7 | Draft: both halves start at the same height under the sport bar (9 dp), no gap rows (2 dp before) | 8 dp content padding, 2 dp between rows | 9 dp top padding in both halves; left heading min height 45 dp = dropdown 36 dp + 9 dp, so tiles and table start on the same line; no gap between rows |
| 8 | Focus frame of a tile at the screen edge | page padding outside the `LazyColumn`: the zoomed frame at the left edge was cut by the list bounds | page padding moved into the list `contentPadding` (left list: start 48 dp, end 15 dp; right: start 15 dp, end 48 dp = the draft's 30 dp gap) |

### Teams
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 9 | Search field over the full width, 42 dp high, magnifier, hint "Search team ... (phone keyboard works)" 15 sp, dropdown "League: All" 42 dp at its right. Real app: field 420 dp wide and tall with the 20 sp hint "Search", the dropdown (green, grid icon) beside it | `Field(width 420 dp, height 48 dp)` + `DropdownPill` | `Field(Modifier.weight(1f), height 42 dp, textSize 15 sp, padStart 13.5 dp, leading = AIcon.Search)` + `HubDropdown` (label "League", `height = 42.dp`); new text for the hint |
| 10 | Grid: 6 per row, tiles 93 dp, crest 43.5 dp, 9 dp gap, 12 dp under the search line, no heading. Real app: 12 dp gap but a 21 sp league heading ("Bundesliga") between the search line and the grid: spacing differs from the draft, 150 dp tiles with the logo above the text | `HubSectionTitle` + `LogoTile` in `TileRow` | `HubGrid(teams, 6)` of `HubTile` (crest 43.5 / 93 dp), 12 dp top padding, no league heading while "My teams" is not shown |
| 11 | "My teams" (favourites of all leagues) | heading 21 sp + `LazyRow` of 150 dp tiles | `HubHead` "My teams" (`size = 18.sp`) + a 6-per-row `HubGrid` of `HubTile`; the league name becomes a sub-heading only in this case |

## Decisions / deviations (please check)
- **"Popular leagues" instead of "Top leagues":** the existing, already translated text "Popular leagues" (used on the Overview) is used; no new text.
- **No "All leagues" button** on the Leagues heading (the draft has one): all leagues are already on this tab (tiles plus wrapping chips), there is nothing to open. Not invented.
- **Teams dropdown shows the league, not "All":** the draft shows "League: All", but the data model loads the standings of one league at a time (a cross-league list would need a request per league). Not changed (data is protected by the task scope); the dropdown reads "League: Bundesliga".
- **League heading removed from Teams** (real app had "Bundesliga" above the grid, the draft has none; the dropdown names the league). Only kept as a sub-heading while "My teams" is shown above, so the two grids can be told apart.
- **Table crest 24 dp** (draft 21 dp): real team logos are small and detailed; the real screenshot showed them at about 26 dp.
- **Last column bold** is a rule by position (draft: "Pts"); for a sport whose last column is not the points the bold column is just the last one.
- **Table columns 34 dp with five or more columns** (draft has 3 columns at 39 dp). Six provider columns (Premier League) leave about 100 dp for the name on half a 960 dp screen: long short names end with "...". Unverified on a screen.
- **Dropdowns are neutral** (not green): the draft `.dd` is neutral; the old pills were green because `active = true`.
- **Favourite league chips keep the green outline** (before: `FilterPill(active = fav)`), the draft shows plain chips. Kept so a favourite stays visible in the chip area.
- **Tile text width:** 3 dp side padding in the tile (draft 6 dp) so "Conference League" and "Champions League" fit in two lines at 15 sp (about 85 dp text width). A single long word can still break; unverified.
- **`Field` extended, not replaced:** optional `leading`, `textSize`, `padStart` (defaults 20 sp / 20 dp as before, so every other field is unchanged). Writing a second text field in the hub would have duplicated the keyboard and focus handling.
- **New text (16 languages, `DictT321`):** "Search team ... (phone keyboard works)". Written by the assistant, not checked by native speakers. The claim "phone keyboard works" is from the draft (the system keyboard of the phone remote); not checked on a device here.
- Plain dp/sp (draft px / 1.333), as in T-321a to e. No new colours or radii (`DS.RadiusHub`, `DS.Overlay1`, `DS.Gold`, `Tok.*`). `/impeccable` is not available as a tool here; the tables above are the critique against the draft and the real screenshots. `/ui-system` read and followed.

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `HubCardFrame` new parameter order (`padH` before the content lambda, all callers use a trailing lambda); `FlowRow` with `@OptIn(ExperimentalLayoutApi::class)` inside a `LazyColumn` item (same API as `DiscoverScreen.kt`); `hubStandingsItems` as `LazyListScope` extension calling the file-private `HubRowFrame` / `LiveCrest` (same file); the new `when` branch `AIcon.Search` (the `when` in `AppIcons.kt` must stay exhaustive).
- Focus path (unverified): Leagues: sport bar, tiles, chips (left), table rows (right, the dropdown sits above them and is reached from the table's first row by Up). Teams: sport bar, search field, dropdown, grid.
- The table header and the "Table" line are not part of the scrolling list (as before), so with a long table only the rows scroll.

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` 121/121 (Kotlin 2.0.21 compiler from the local Gradle install + JUnit 4.13.2, not Gradle).
- Scripts: see the WORK_STATE entry.
- Not run: Gradle, lint, device.
