# T-321i: Sports Hub Team Center (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321i-team-center-r2` (from `claude/t-321h-quick-settings-r2`). No pull request.
- **Goal:** the team page matches `docs/design/sports-hub/team-center.png` / `team-center.html` (draft px / 1.333 = dp).
- **Source honesty:** there is **no screenshot of the real app** for this page. The work is built from the draft and the code (`TeamCenterPage` in `SportLeague.kt`). The game page (`SportMatch.kt`, "Match Center") has no draft in this chain and is not touched.
- **Affected files:** new `SportTeam.kt` (hub-local `TeamHeaderLine`, `TeamFollowButton`, `TeamTabs`, `TeamBox`, `TeamFacts`, `FormBadge`, `TeamResultRow`), `SportLeague.kt` (`TeamCenterPage` header and Overview), `SportUi.kt` (`HubPageFrame` new parameter `heading`, default true), `SportFilterLogic.kt` (`teamResult`, `formStrip`, `recordNumbers`, `teamHeaderParts`, `recordLabel`), `DictT321.kt` (+4 texts x 16 languages), tests `SportFilterLogicTest` (+16), `DictT321Test` (19 rows, +1 test), docs.
- **Not changed:** `HubPanel`, `FilterPill`, `FavoriteButton`, `ResultRow`, `UpcomingRow`, `HubTabs` (other pages keep them), the League and Player pages, data fetching (`SportTeamData`), favourites storage, tabs content (Table, Schedule, Squad, Statistics), retry and empty state.

## Differences found (draft against the old code) and what closed them
| # | Draft | Old code | Closed by |
|---|---|---|---|
| 1 | Back pill alone on the top row | Back button with page title and league beside it | `HubPageFrame(heading = false)` |
| 2 | Round crest 116 px = 87 dp | `TeamLogo` 84 dp, abbreviation behind a logo | `LiveCrest` 87 dp (stand-in only until the logo loads) |
| 3 | Name 42 px = 31.5 sp, line "Bundesliga \| 4th \| Signal Iduna Park" with dim bars | name in the frame title (26 sp); line "standing · record · venue" above the tabs | `TeamHeaderLine`, `SportFilterLogic.teamHeaderParts` |
| 4 | "Follow" button, 52 px, 6 px corners, white on focus | `FavoriteButton` (hero pill) | `TeamFollowButton` (existing texts, see deviations) |
| 5 | Tabs: plain text, green underline, hairline under the bar, white on focus | `FilterPill` chips | `TeamTabs` |
| 6 | Four boxes of equal height 150 px, widths 0.8 / 1 / 1.25 / 1.45, gap 14 px | three panels, different content | `TeamFacts`, `TeamBox` |
| 7 | Position: "4." big, "51 points" | "Current position", rank 48 sp, points green | `TeamFacts` |
| 8 | Record W · D · L: three big numbers green / white / red | text "15 W · 6 D · 9 L" in grey | `recordNumbers`, `recordLabel` |
| 9 | Last 5 games: five W / D / L squares, "newest on the right" | last three games as rows | `teamResult`, `formStrip`, `FormBadge` |
| 10 | Next game: crest, "vs Eintracht Frankfurt", "Sat 26 Apr · 18:30"; the box is a link | text panel, not focusable | `TeamFacts` (focusable, OK opens the game) |
| 11 | "Latest results": heading and rows date / teams / score / W-D-L square, 60 px rows, white on focus | "Recent games" with `ResultRow` | `TeamResultRow` (also on the Results tab), heading "Latest results" |
| 12 | Only two result rows | five | **kept five** (scrolling page; more information) |
| 13 | No upcoming list | "Next games" with three rows | **kept**, moved below the results (removing it needs approval) |

## Critique (`/impeccable` was available as a skill; context loaded, read-only critique by hand against PRODUCT.md: Operate mode, TV remote, 3 m)
- **Colour is never the only cue:** W / D / L carry a letter; the record numbers are named by the label "Record W · D · L". Good.
- **Focus:** tabs, "Follow", "Next game" and the result rows are focus targets with the same white and dark-ink state as the rest of the hub; the three static boxes are not focusable (nothing to do there). Focus path from the tabs down goes to the nearest target: unverified on a device.
- **Reading distance:** body text is 15 to 16.5 sp, as in the draft; it is the same size as the other rebuilt screens. Not changed.
- **Hierarchy:** name 31.5 sp > big numbers 33 sp > box labels 15 sp; the big numbers are slightly heavier than the name. Matches the draft (Outfit 44 vs 42 px). Kept.
- **No new colours or radii:** `DS.Success`, `DS.Error`, `DS.Overlay1/3`, `DS.Hairline`, `DS.Gold`, `DS.RadiusHub`, `AccentMark`, `Tok.*`. `ui-check` 0 over baseline.
- **No change made after the critique.**

## Decisions / deviations (please check)
- **Button text:** "Favorit" / "Als Favorit merken" (existing texts, English "Favorite" / "Mark as favorite"), not "Follow" from the draft. A new text would be easy; the app calls the concept favourites everywhere else.
- **Points:** "51 Pts" (existing text "Pkt"), draft "51 points".
- **Font:** the app has no Outfit font; names and numbers use the app font, extra bold.
- **Record:** the numbers come from the text ESPN delivers ("15 W · 6 D · 9 L"); sports with two parts show two numbers (green, red) and "W · L". If ESPN gives no record, a dash.
- **Form strip:** only finished games with whole-number scores count (a cricket score like "180/5" does not); fewer than five squares when there are fewer results.
- **"Hide results" on:** the W / D / L squares in the result rows are hidden, but the "Last 5 games" strip still shows W / D / L (it reveals outcomes). **Decision for the maintainer:** hide the strip too while "Hide results" is on?
- Four new texts written by the assistant, not checked by native speakers; the Arabic and Hebrew "newest on the right" sentence is not checked against the mirrored layout.
- Box height is at least 112.5 dp, not fixed (a large font grows the row).

## Risks
- Compose code not compiled here. Risky spots: `Modifier.weight(1f, fill = false)` inside `TeamHeaderLine`; `IntrinsicSize.Max` with `fillMaxHeight()` children in `TeamFacts`; `LazyRow` with `focusRequester` on the first tab inside the dialog; `focusZoom` on the "Next game" box.
- Focus path (unverified): page opens on the first tab (Overview), Down into the Overview, Back closes.

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` 149/149 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).
- Scripts: behaviour-check 1133 markers 0 missing; ui-check 0 over baseline; protected-check (base 79191b7) no change; english-check TEXT/COMMENT/MSG 0 (KEY lines are German translation keys); focus-check 0; untranslated-check 0.
- Not run: Gradle, lint, device.
