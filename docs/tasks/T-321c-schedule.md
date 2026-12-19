# T-321c: Sports Hub Schedule tab (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321c-schedule-r2` (from `claude/t-321a-live-r2`). No pull request.
- **Goal:** the Schedule tab matches `docs/design/sports-hub/schedule.png` / `schedule.html` and fixes the findings of the real screenshot `real-app-2026-12-17/schedule.png` (1920 x 1080 = 2 x dp; draft px / 1.333 = dp).
- **Affected files:** `SportBar.kt` (new `HubDayChip`, `HubDayBar`), `SportUi.kt` (`ScheduleRow` rebuilt, reuses `LiveTeam` / `LiveCrest` of T-321a), `SportHub.kt` (`HubSchedule`: day bar, heading, hint line, OK action), `SportFilterLogic.kt` (`scheduleLead`, `Lead`, `dayHeading`), `Epg.kt` (`weekdayLabel`, `shortDateLabel`, `headingDayLabel`), `DictT321.kt` (+2 texts x 16 languages), tests `SportFilterLogicTest` (+9), `DictT321Test` (5 rows, +1 test), docs.
- **Not changed:** `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, the Schedule data (leagues, fetch, order `scheduleOrder`), day memory (`HubMemory.day`), reminders (`toggleGameReminder`, Menu / long OK), `ContentMemory` / `trackFocus`, all protected keys and files. `DateSelector` (SportUi.kt) has no caller any more; left in place (dead-code removal is a separate change).

## Differences found and what closed them
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 1 | Day chips: two lines (bold day name, date under it), 99 x 45 dp, 4.5 dp corners, chosen = green outline + faint fill, 9 dp gap, square 45 dp calendar button. Real app: one-line pills ("Gestern", "Sa. 19.12.") with a dropdown pill "Do. 17.12." | `DateSelector` with `FilterPill` pills and `DropdownPill` | `HubDayBar` + `HubDayChip` + a square calendar button with `OptionPopup` (whole range, as before) |
| 2 | Heading "Today – Saturday, 19 April", 22.5 sp bold, no count. Real app: "Heute · Donnerstag 17.12.2026 · 48" in small text with the key hint on the right | rel + `fullDayLabel` + count, 17 sp, hint at the right | `SportFilterLogic.dayHeading` + `headingDayLabel`; the count is on the sport chips ("All 42"), not repeated |
| 3 | Rows are cards (faint fill, 4.5 dp corners, 39 dp min, 6 dp gap), white + scale 1.02 on focus | transparent `FRow` rows | `ScheduleRow`: same card pattern as `LiveRow` (`DS.Overlay1`, `DS.RadiusHub`, `focusScale(1.02f)`, ink on every part when focused) |
| 4 | First column: time (Outfit 26 px = 19.5 sp). Real app mixed a LIVE badge with a cut status ("Cent...") and plain text ("Kuwait won by") | `MatchStatus` (red LIVE + cut status, or muted text) | one rule `scheduleLead`: time before the start, else ONE outlined badge (live green like the Live tab, finished muted, postponed warning, cancelled error); a status longer than the badge shows a code (LIVE / FT / PPD / CANC) and the full text small under the competition name |
| 5 | Competition: crest 22.5 dp + name 15 sp muted | `TeamLogo` 24 dp, 210 dp wide | `LiveCrest` 22 dp, 150 dp column (as Live) |
| 6 | Real app: cricket scores wrapped to 2 to 3 lines, row height jumped (same as Live) | `home.score.length > 6` in a 240 dp column | `SportFilterLogic.longScore` (as Live): "vs" in the middle, the scores under the team names, one line each |
| 7 | Dash "–" between the teams before the start | `scoreLine` gave "vs" | "–" in muted ink for a game with no score; the score (21 sp bold) otherwise |
| 8 | Channel count green ("2 channels", "1 channel"); bell left of it | play mark + bare number, "No channel" 13 sp | same texts and look as Live: play mark, "N channels" 15 sp green; "No channel" grey; bell and star before it |
| 9 | Key hints at the foot: "OK: Match Center \| Menu: Remind me \| Left / Right in the day row: change day". Real app: hint at the top right of the heading line | one text "OK: Spiel öffnen · Menü: Erinnern" next to the heading | foot row with two parts and a hairline (hidden on touch); third part not built, see below |
| 10 | OK opens the Match Center | `hub.select`: running game with a channel starts it, else the Match Center | `hub.open(g)` for every row (see decision) |

## Decisions / deviations (please check)
- **OK behaviour change:** the brief and the draft say "OK opens the Match Center". Before, OK on a running game that had a channel started the channel. Now OK always opens the Match Center; starting a running game stays on the Live tab (OK there). Register B-368 says so. If you want the old behaviour back, change `hub.open(g)` to `hub.select(g)` in `HubSchedule` and the hint text.
- **Third hint part not built** ("Left / Right in the day row: change day"): Left / Right only moves the cursor between the chips, OK chooses the day; the hint would be wrong. Making the focus choose the day is a behaviour change that needs a decision.
- **Teams centred, not left-aligned:** the draft sets "Home – Away" left-aligned in one block; I used the symmetric layout of `LiveRow` (home right-aligned, score / dash in the centre, away left-aligned) so that scores line up between rows and one rule serves both tabs. Same visual for a game before the start.
- **First column 78 dp** (draft 63 dp): room for the badge "Finished" and for a 12-hour time; a 12-hour time ("03:30 PM") uses 15 sp instead of 19.5 sp.
- **Codes FT / PPD / CANC** are not translated (internationally used abbreviations; no new texts needed). They only appear when the real status text is longer than 8 characters; the full text is under the competition name.
- Plain dp/sp (draft px / 1.333), as in T-321a and b. No new colours or radii (`DS.RadiusHub`, `DS.Warning`, `DS.Error`, `Accent2`).
- `/impeccable` is not available as a tool here; the table above is the critique against the draft and the real screenshot. `/ui-system` read and followed.
- **Focus path (unverified):** the day row is a horizontally scrolling `Row` as before; Down from the sport bar and Up from the first row should behave as before (`trackFocus` on every chip and the calendar button). Check on the device (B-368 step 10).

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `ScheduleRow` uses `favKeys(...).tapOrHold(...)` after `trackFocus()` exactly like `FRow` (order copied); `Modifier.weight(1f)` on the `LazyColumn` so the hint stays at the foot; `HubDayChip` `widthIn(min = 99.dp)` inside a `horizontalScroll` row.
- Rows with a long score or a status note are one small line taller than the others; that is the rule.

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` 94/94 (Kotlin 2.0.21 compiler from the local Gradle install + JUnit 4.13.2, not Gradle).
- Scripts: see the WORK_STATE entry.
- Not run: Gradle, lint, device.
