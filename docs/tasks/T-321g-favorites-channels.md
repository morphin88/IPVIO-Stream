# T-321g: Sports Hub Favorites and Channels tabs (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321g-favorites-channels-r2` (from `claude/t-321f-leagues-teams-r2`). No pull request.
- **Goal:** the Favorites and Channels tabs match `docs/design/sports-hub/favorites.png` / `favorites.html` and `channels.png` / `channels.html` and fix the findings of the real screenshots `real-app-2026-12-17/favorites.png` and `channels.png` (1920 x 1080 = 2 x dp; draft px / 1.333 = dp).
- **Affected files:** `SportUi.kt` (new `HubAddTile`, `HubFavNextRow`, `HubChannelTile`, `HubBroadcastRow`; `HubCardFrame` now `internal` with `padV`, `gap`, `exact`; `HubRowFrame` now `internal` with `onMenu`; `LiveCrest` now `internal`), `SportLeague.kt` (`HubFavorites` list, `FavTeamCard` rebuilt, `FavNextRow` removed), `SportChannels.kt` (`HubChannels` list; private `ChannelTile` removed), `SportFilterLogic.kt` (`favLiveBadge`, `favWhen`, `favSub`, `favCardWidth`), `Epg.kt` (`weekdayShort`, `dayNumLabel`), `DictT321.kt` (+2 texts x 16 languages), tests `SportFilterLogicTest` (+9), `DictT321Test` (12 rows, +1 test), docs.
- **Not changed:** `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `HubCardBox`, `LogoTile`, `MatchRow`, `HubSectionTitle` (no caller left on these two tabs, other screens still use them), the data (`SportHubFavs`, `SportTeamData`, `SportWatch.slots`, the reminder keys), the sport bar, the empty state of Favorites, OK actions, protected keys and files.

## Differences found (draft and real screenshot against the old code) and what closed them
### Favorites
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 1 | Heading "My teams" 22.5 sp bold, count line "3 of 5 · Right: more" muted 15 sp after it. Real app (empty): star icon and the heading "My favorites" were not shown (empty state only) | star icon 30 dp + "My favorites" 24 sp + sub-tabs as `HubTabs` | heading line: "My teams" (or the chosen sub-tab name) + `favSub` line; the sub-tabs stay as `HubChip` at the right of the same line (see decisions) |
| 2 | Three cards and the "Add" tile (90 dp) fill the width, 9 dp gap | `LazyRow` of 262 dp cards, 170 dp "Add" card | `BoxWithConstraints` + `favCardWidth` (804 dp content: 229 dp cards), `LazyRow` with the page padding as `contentPadding` |
| 3 | Card: 160 dp high, 4.5 dp corners, hairline, crest 42 dp (abbreviation only without a logo), name 17 sp bold, position and league 15 sp muted, form squares 22.5 dp with 4.5 dp corners, LIVE badge red outlined with the minute, score "0 : 1 at Bayern"; focus: white 4 px frame, zoom | `HubCardBox` (14 dp padding, 52 dp logo, 26 dp squares, `MatchStatus`) | `HubCardFrame(exact)` with `LiveCrest`, same texts, `favLiveBadge`, red badge (`DS.LiveRed`) |
| 4 | Next game on a card: "Today 21:00 · Barcelona", "Tue 21:00 · Real Madrid" | `dayTime`: "Tu 22.12. 21:00 · ..." | `favWhen` (today word, weekday; no dot on a card) |
| 5 | "Add" tile: dashed outline (2 px, 25 percent white), plus 27 dp, text under it; white fill on focus | solid card with a plus | `HubAddTile` (dashed `drawBehind`) |
| 6 | "Next games ..." heading 22.5 sp, rows 42 dp with card fill, 6 dp gap: time bold (16.5 sp), match, competition muted, "3 channels" in light green at the right, white with dark ink on focus | `FRow` rows without background | `HubFavNextRow` on `HubRowFrame`; day and time by `favWhen` ("Today 21:00", "Tue 22 · 21:00") |
| 7 | Real app (empty state): the dashed boxes are the existing empty state; the draft has no empty state and shows the dashed boxes only as the "Add" tile | | **empty state not changed**; the dashed "Add" tile is new (difference 5) |
| 8 | Other favourites (draft has none) | `LogoTile` in a `LazyRow` | same tiles as Leagues and Teams (`HubTile`, 6 per row), "Add" as the last cell |
| 9 | "Live now" and "Latest results" (not in the draft) | `MatchRow` | `HubHead` + `LiveRow` / `ScheduleRow` (the rows of the Live and Schedule tabs) |

### Channels
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 10 | Heading "Sports channels now" 22.5 sp and "All sports channels >" as a button on the same line (real app: fine) | `HubSectionTitle` (`FilterPill`) | `HubHead(action = ...)` (`HubMore`) |
| 11 | Tile 112.5 dp: channel name 18 sp bold centred on a faint field, hairline, show 15 sp semibold, time 15 sp muted, thin accent line along the foot (no track), white frame and zoom 1.04 on focus. Real app: 3-line text block with a grey track | `HubCardBox` (name, show, time, track) | `HubChannelTile` on `HubCardFrame(exact)` |
| 12 | 4 tiles per row, 9 dp gap (draft 10.5 dp) | `Row` with 14 dp gap | `HubGrid(4)` |
| 13 | Rows of "Upcoming broadcasts": 45 dp, card fill, 6 dp gap, time 18 sp bold, competition muted, show 15.75 sp, channel muted, bell. Real app: rows without background or separation | `FRow` rows | `HubBroadcastRow` on `HubRowFrame` |
| 14 | A show that is not today (draft shows today only) | time replaced by `dayTime` text in a 150 dp column | time (18 sp) with a small day label ("Tue 22", 12 sp) under it |
| 15 | Real app: sport chip row cut by "Favorites only" ("C...") | `LazyRow` with half chip | **already closed by T-321b** (fade at the end of the row, `HubSportBar`); not touched here |

## Decisions / deviations (please check)
- **Sub-tabs kept (Competitions, Players, Sports):** the draft shows only "My teams"; removing the other three favourite lists would remove a feature (CLAUDE.md section 6). They are `HubChip`s at the right of the heading line; the heading shows the chosen name. Needs the maintainer's eye: draft and real app differ here by design.
- **Count line "3 of 5 · Right: more"** shows only with more than three teams (`favSub`); "3" is the number of cards across (always three), not a count of the visible cards while scrolled. Two new texts, 16 languages.
- **Cards 160 dp fixed height** (draft 214 px): with a large system font or a long standing text the content could be clipped (unverified).
- **Zoom space:** the page padding sits in the list `contentPadding` (cards) or on the items, so the zoomed frame at the left edge is not cut (as on T-321f). The card row scrolls under the screen edge.
- **Upcoming game on a card:** the card's own first upcoming game as before; only the text format changed.
- **No star on the rows:** all games on this tab are favourites, a star would be on every row.
- **Channels bell** stays at the right as in the draft; the reminder logic (Menu key, long OK, toast, bell colour) is unchanged.
- **Tile progress line without a track** (draft), the old track is gone.
- **Row spacing 6 dp** (draft 8 px).
- New texts are written by the assistant, not checked by native speakers.
- Plain dp/sp (draft px / 1.333), as in T-321a to f. No new colours or radii (`DS.RadiusHub`, `DS.Overlay1`, `DS.Hairline`, `DS.LiveRed`, `AccentMark`, `Accent2`, `Tok.*`). `/impeccable` is not available as a tool here; the tables above are the critique against the draft and the real screenshots. `/ui-system` read and followed.

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `HubCardFrame` new parameters (`padV`, `gap`, `exact` before the content lambda; all callers use a trailing lambda); `weight(1f)` inside the fixed-height tile (`exact` uses `Modifier.height`, so the column has a bounded height); `BoxWithConstraints` inside a `LazyColumn` item; the `when` on `Any?` cells in `HubGrid` (`SportData.League`, `SportHubFavs.PlayerFav`, `SportData.Sport`); the `HubHead(... onAction = ...)` named call.
- Focus path (unverified): Favorites: sport bar, heading chips, cards, "Add" tile, game rows. Channels: sport bar, "All sports channels", tiles, rows.
- The heading line carries the heading, the count line and four chips: long translations could cut the count line (it has an ellipsis).

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` 131/131 (Kotlin 2.0.21 compiler from the local Gradle install + JUnit 4.13.2, not Gradle).
- Scripts: see the WORK_STATE entry.
- Not run: Gradle, lint, device.
