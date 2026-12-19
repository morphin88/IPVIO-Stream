# T-321a: Sports Hub Live tab (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321a-live-r2` (from `claude/t-321b-bars-r2`). No pull request.
- **Goal:** the Live tab matches `docs/design/sports-hub/live.png` / `live.html` and fixes the findings of the real screenshot `real-app-2026-12-17/live.png` (1920 x 1080 = 2 x dp; draft 1280 x 720 = px / 1.333 dp).
- **Affected files:** `SportUi.kt` (`LiveRow` rebuilt, new private `LiveTeam`, `LiveCrest`), `SportHub.kt` (`HubLive`: heading, dropdown, list, hint line), `SportBar.kt` (`HubChip` got `caret` and `height`, new `HubDropdown`), `SportFilterLogic.kt` (`longScore`, `liveBadge`, `liveNote`), `DictT321.kt` (new, 3 texts x 16 languages), `Lang.kt` (registration), tests `SportFilterLogicTest` (+9), `DictT321Test` (new, 7), docs.
- **Not changed:** `FilterPill`, `DropdownPill`, `FRow`, `TeamName` (used by other screens), the Live data and order (`liveOrder`), `hub.select` (OK), filters, empty page and "Next up", `ContentMemory` / `trackFocus` on rows, all protected keys and files.

## Differences found and what closed them
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 1 | Title "Live games" (Outfit 34 px = 25.5 sp), red dot, count right of it, dropdown on the right of the same line | small "Live now · 19" in muted text next to a pill on the left, no title | `HubLive` heading row: `Text("Live-Spiele")` 25.5 sp bold, 6 dp red dot (`DS.LiveRed`), count 15 sp `Tok.TextLow`, `HubDropdown` right |
| 2 | Dropdown "Competition: All" with caret, 39 dp, 4.5 dp corners | `DropdownPill` with grid icon and "All competitions", 42 dp pill (12 dp corners) | `HubDropdown` (hub-local, uses `HubChip` with `caret`): label "Competition: All" / chosen competition; popup `OptionPopup` unchanged |
| 3 | Rows are cards: faint background, 4.5 dp corners, 42 dp high, 4.5 dp gap | no background (`FRow` transparent) | `LiveRow`: `DS.Overlay1` background, `DS.RadiusHub`, `heightIn(min 42 dp)`, list gap 4.5 dp |
| 4 | Focus row: white, dark ink, scale 1.02 | `FRow`: lighter surface, light ink | own focus state in `LiveRow`: `DS.FocusFill` / `DS.FocusInk` on every part (crest, badge, channel text), `focusScale(1.02f)` |
| 5 | Columns 180 / 1fr / 100 / 1fr / 76 / 136 px (135 / 75 / 57 / 102 dp) | score 110 design px = 75 dp, but long scores in a 240 px column; badge 110 px | competition 150 dp (a bit wider than the draft: real screenshot truncated "CSA 3-Day Series Di..."), score 75 dp, badge 57 dp, channel cell 120 dp (room for bell and star) |
| 6 | Score column too narrow: cricket scores wrapped to 2-3 lines, row height jumped; the old rule only looked at the home score | `home.score.length > 6` | rule in `SportFilterLogic.longScore` (longer of both sides > 6 characters): the middle shows "vs", each team's score sits under its name (13 sp bold). One line each, columns stay put. The row grows by one small line only for those games |
| 7 | Minute badge green with 1.5 px border, no word "LIVE" | red "LIVE" badge plus the status as cut text "Start..." | green badge (`Accent2`, 1.1 dp border) with the status; a status longer than 6 characters shows "LIVE" in the badge and the full text small under the competition name (`liveBadge`, `liveNote`) |
| 8 | "2 channels" / "1 channel" in green with a play mark; "no channel" grey | play mark only, a "No channel" text repeated in every row without a channel | channel count via the existing texts "1 channel" / "N channels" (T-262f) and "No channel" in `Tok.TextLow` (grey, not repeated in green); count from `hub.chansShown(g).size` |
| 9 | Crest discs 40 px (30 dp) with faint disc and hairline, abbreviation inside | `TeamLogo` with plain text | `LiveCrest` (round, `DS.Overlay1`, `DS.Hairline`, abbreviation until the logo loads) |
| 10 | Key hint line at the foot: "OK: start channel \| Long OK: Match Center \| Menu: Remind me, Favorite" | none | hint row at the foot with two parts and a hairline between (texts "OK: start channel" and "Long OK: Match Center", 16 languages); hidden on touch. **Menu part not built**, see below |
| 11 | Long OK: Match Center | long OK did nothing on a Live row | `LiveRow(onLong = { hub.open(g) })` via `combinedClickable` (same mechanism as `FRow(onLong)`) |

## Decisions / deviations (please check)
- **Hint without "Menu: Remind me, Favorite":** "Remind me" is only offered before kick-off (T-262f D5), so there is nothing to remind on a running game; a favourite toggle for a single game does not exist (favourites are teams, leagues, sports). The hint shows only what works.
- **Dropdown fill:** draft `.dd` has a slightly stronger fill than the chips (8 % vs 5 %); I used the chip look (`HubChip`) for one consistent control. One line in `HubChip` if wanted.
- **Competition column 150 dp** instead of 135 dp (draft) because of the real screenshot. The name still truncates for very long names ("Major League 4-day ..."); the full name is in the Match Center.
- **Plain dp/sp** (draft px / 1.333), as in T-321b, not `dpx`.
- **Focus path:** the dropdown moved to the right, so Down from the chips on the left may skip it (the full-width rows are the nearest target there). It is reached with Right to "Favorites only", then Down, and Up from the first row. **Unverified, check on the device** (test step 10 of B-367). If it is a problem the fix is an explicit `focusProperties` on the chosen chip.
- `/impeccable` is not available as a tool here; the table above is the critique against the draft and the real screenshot. `/ui-system` read and followed (tokens, no new colours or radii; `DS.RadiusHub` from T-321b).

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `LiveTeam` (`Modifier.weight(1f, fill = false)` inside the `label` lambda declared in the `Row` scope), `.padding(size / 8)` (Dp / Int), `combinedClickable` + `onFocusChanged` order, scale 1.02 on full-width rows (the row grows over the page padding by about 5 dp each side, as in the draft).
- Rows with a long score are taller than the others (two lines of text); that is the rule, not a bug.

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` 84/84 (Kotlin 2.0.21 compiler from the local Gradle install + JUnit 4.13.2, not Gradle).
- Scripts: see the WORK_STATE entry.
- Not run: Gradle, lint, device.
