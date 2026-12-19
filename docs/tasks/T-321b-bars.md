# T-321b: Sports Hub shared tab bar and sport bar (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321b-bars-r2` (from `claude/affectionate-ramanujan-i2ezy4`, which holds the chain file). No pull request.
- **Goal:** the shared parts of every Sports Hub screen match the draft (`docs/design/sports-hub/part-tab-bar.html`, `live.png`) and the real screenshots of 17 Dec 2026 (`docs/design/sports-hub/real-app-2026-12-17/`).
- **Affected files:** `SportBar.kt` (new `HubTab`, `HubChip`, `HubIconButton`, `fadeEnd`; `HubSportBar` rebuilt), `SportHub.kt` (tab row), `SportFilterLogic.kt` (`chipCount`), `Ui.kt` (token `DS.RadiusHub`), `SportFilterLogicTest.kt`, docs.
- **Not changed:** `FilterPill` (Dropdown.kt) and `TopTab` (used app-wide), focus wiring (`sportReq`, `ContentFocus.req`, `tabChoice`, `enterRemembered`), stored tab indices, protected keys.

## Differences found (draft and real screenshot against the old code) and what closed them
| # | Difference | Closed by |
|---|---|---|
| 1 | Tab: real app showed a white filled tab. This is the focus state (focus lands on the chosen tab from the sidebar), not the chosen state; the draft focus is also white. But the draft focus has only rounded top corners and a 6 px radius, the old tab used a full rounded rectangle and 16/6 padding, text 18 design px | `HubTab`: top corners only, 8 dp padding, 15 sp, icon 15 dp, gap 5 dp, 2 dp between tabs |
| 2 | Chosen tab underline: draft 3 px (2.25 dp) green under the whole tab, text brighter; old one a 3 dp bar inset by padding | `HubTab` draws it at the bottom edge with `AccentMark` (theme accent, default brand green) |
| 3 | Quick settings button: bordered pill (FilterPill, 12 dp) in the scrolling row | `HubIconButton`: 37.5 dp square, hairline border, 4.5 dp corners, fixed at the right end outside the row |
| 4 | Sport chips: pills with 12 dp corners, count as "  N" in the same style | `HubChip`: 33 dp high, 4.5 dp corners, hairline border, count after the name in `Tok.TextLow`, medium weight |
| 5 | Chosen chip: white-ish fill | accent outline 1.5 dp, faint accent fill (14 %), white text (see decision below) |
| 6 | "Favorites only": FilterPill pill; real app: the chip row ran under it ("C...") | same `HubChip` shape with a star icon, 6 dp gap, 24 dp fade at the end of the chip row |
| 7 | Hairline between the tab bar and the sport bar (draft `border-top`) missing | 1 dp `DS.Hairline` line above the chip row |
| 8 | New token | `DS.RadiusHub` = 4.5 dp (draft 6 px / 1.333); `DS.RadiusCard` (6 dp) was the chain's suggestion, the maintainer's brief for this task says 4.5 dp |

## Decisions / deviations (please check)
- **Active chip text:** the brief says "green outline and green text". The draft PNG (pixels sampled at the "All" chip) and the HTML show white text (`#F4F6FB`) with a green outline and a faint green fill; I followed the draft. Changing it to green text is one line in `HubChip`.
- **Sizes in plain dp/sp** (draft px / 1.333), not `dpx()`: the real screenshot is 960 dp wide, so the draft sizes are already in dp. This makes the bars larger than before (tab text was about 10 sp); that is what the draft shows, to be confirmed on the TV.
- **Not built:** the "More 2" chip of the draft (a sport overflow chip) does not exist in the app; chips scroll instead.
- No zoom on focus for chips and tabs (the draft only changes the fill); old `FilterPill` zoomed 1.06.
- D1 (app-wide radius) stays open.

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `drawWithContent` + `CompositingStrategy.Offscreen` fade, `Row` with `enterRemembered` around a `LazyRow` (focus enter rule moved from the `LazyRow` to the outer `Row`; focus group behaviour should be the same, check Down/Up/sidebar entry on the device).
- The tab row no longer scrolls the quick settings button along: with many tabs the row scrolls, the button stays.

## Checks
- JVM: `SportFilterLogicTest` 68/68 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).
- Scripts: see WORK_STATE entry for this session.
- Not run: Gradle, lint, device.
