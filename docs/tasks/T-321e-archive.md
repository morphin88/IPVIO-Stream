# T-321e: Sports Hub Archive tab (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321e-archive-r2` (from `claude/t-321d-overview-r2`). No pull request.
- **Goal:** the Archive tab matches `docs/design/sports-hub/archive.png` / `archive.html` and fixes the findings of the real screenshot `real-app-2026-12-17/archive.png` (1920 x 1080 = 2 x dp; draft px / 1.333 = dp).
- **Affected files:** `SportBar.kt` (new `HubToggle`, `HubHint`), `SportUi.kt` (new `HubArchiveRow` on the `HubRowFrame` / `LiveTeam` pattern of T-321a/c/d), `SportArchive.kt` (day row, list spacing, search spinner, hint; private `ArchiveRow` removed), `SportFilterLogic.kt` (`archiveScore`, `archiveScoreBelow`, `archiveBadge`), `DictT321.kt` (+2 texts x 16 languages), tests `SportFilterLogicTest` (+8), `DictT321Test` (9 rows, +1 test), docs.
- **Not changed:** `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, `Badge`, the Archive data and matching (`SportArchiveLogic`, guide reading, ranking, order, `AppNav.archiveShow` hand-over, OK action), `hideResults` setting (`SportHubPrefs`), the sport bar, protected keys and files. The old combined hint text stays in `DictT262g` (no longer used, harmless).

## Differences found (draft and real screenshot against the old code) and what closed them
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 1 | Day chips: 36 dp high, 4.5 dp corners, 15 sp, chosen = green outline + faint fill, 9 dp gap. Real app: rounded pills with a grey fill for the chosen one | `FilterPill` (pill) | `HubChip(height = 36.dp)` (hub-local, same as the sport bar) |
| 2 | "Hide results" is a button with a text and a small switch (33 x 18 dp, green track, dark knob right). Real app: a pill with an eye icon | `FilterPill` with `Eye` / `EyeOff` icon | `HubToggle`: text + switch (on: accent track, dark knob right; off: faint track, light knob left), white on focus, `Role.Switch` |
| 3 | Rows are cards: faint fill, 4.5 dp corners, 42 dp, 4.5 dp gap, white with dark ink and zoom 1.02 on focus. Real app: transparent rows | `FRow` rows | `HubArchiveRow` on `HubRowFrame` (same look as Live / Schedule rows) |
| 4 | Time in bold (Outfit 22 px = 16.5 sp), competition muted 15 sp without a crest, 120 dp | time 17 sp, crest + name 210 dp | time 16.5 sp in a 66 dp column (12-hour times 15 sp); competition text only, 150 dp (see decisions) |
| 5 | Teams with crests, score column "– : –" 16.5 sp. Real app: cricket scores wrapped to two lines, row height jumped, team names cut ("Australian Capital Territory...") | `TeamName` x 2, score column 110 or 240 dp, `maxLines = 2` | `LiveTeam` x 2 (crest 30 dp), score column 66 dp, one line; a long score goes under the team names (`archiveScoreBelow`, as on Live and Schedule) |
| 6 | With "Hide results" on the draft shows "– : –" in every row | `scoreLine` (also "vs" for a game without a score) | `archiveScore`: hidden or no score gives "– : –", otherwise "2 – 1"; **a long score is never put under the names while the result is hidden** (that layout would reveal it) |
| 7 | Badge "ARCHIVE" in capitals, outlined green, 12 sp bold, 4.5 dp corners. Real app: "Archiv" in normal case with `Badge` | `Badge("Archiv", fg = Accent2)` | `archiveBadge(Lang.tr("Archiv"))` in capitals; ink colour on the white focus row (before: green on white) |
| 8 | Channel column 210 dp: muted name, then the badge. Real app: "UK: TNT SPORTS..." cut at 260 dp | 260 dp | 195 dp (channel name weighs less than the teams); the name ends with "..." and the badge keeps its place |
| 9 | "Search in archive ..." has no spinner (real app: plain text at the bottom of two rows) | text only | small spinner (18 dp) + text under the rows found so far |
| 10 | Key hints: two parts with a hairline between them, 22.5 dp above the edge. Real app: one line `OK: ... · Nur ...` at the very bottom edge (8 dp) | one `Text`, 8 dp padding | `HubHint(listOf("OK: von Anfang abspielen", "Nur Spiele auf Sendern mit Archiv"))` (12 dp above, 22.5 dp below); the two parts are new texts in 16 languages, made by splitting the existing hint translations at their separator |
| 11 | Real app: large empty area below two rows | list as is | **not changed**: the draft also pins the hint to the foot, and an area below a short list is the natural result of two games. Nothing is added to fill it (no invented content) |

## Decisions / deviations (please check)
- **Competition column 150 dp, not the draft's 120 dp:** the real screenshot cut names like "Women's National C..." at about 100 dp; 150 dp is the same as Live / Schedule. No crest (the draft has none, unlike Schedule).
- **Teams symmetric around the score** (home right-aligned, score centred, away left-aligned), as decided in T-321c, not the draft's left-aligned "Home - Away" block: the scores line up between rows and one rule serves Live, Schedule and Archive.
- **Score separator** stays " – " (`archiveScore` uses the same one as `scoreLine`); draft " : " is only used in the placeholder "– : –".
- **Badge ink on focus:** the draft turns the badge dark on the white row; so do I (the old `Badge` stayed green on white, low contrast).
- **No change to the empty area** (difference 11), see above.
- **`HubToggle` has no keyboard-hint or long-press;** OK switches it, like the old pill. The focus path from the day chips to the switch is the same row order as before (chips, then the switch).
- **New texts (16 languages, `DictT321`):** "OK: play from the start" and "Only games on channels with an archive" (split from the existing combined translation, so wording is unchanged). Not re-checked by native speakers.
- Plain dp/sp (draft px / 1.333), as in T-321a to d. No new colours or radii (`DS.RadiusHub`, `DS.Hairline`, `AccentMark`, `Accent2`, `Tok.*`). `/impeccable` is not available as a tool here; the table above is the critique against the draft and the real screenshot. `/ui-system` read and followed.

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `HubArchiveRow` calls the file-private `LiveTeam` and `HubRowFrame` (same file, `SportUi.kt`) with a `SportArchiveLogic.Hit<Item>` parameter on an `internal` function (`Hit` is a public class); `Modifier.clickable(role = Role.Switch, onClick = ...)` in `HubToggle`; `Modifier.size(width = ..., height = ...)`.
- Fixed channel column (195 dp) and the 150 dp competition column leave about 150 dp per team on a 960 dp screen: long team names end with "...". Unverified on a real screen.
- The day row has no sideways scroll (as before); with seven chips plus the switch it fits 960 dp only if the labels are short (unverified for long localised weekday labels).

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` 114/114 (Kotlin 2.0.21 compiler from the local Gradle install + JUnit 4.13.2, not Gradle).
- Scripts: see the WORK_STATE entry.
- Not run: Gradle, lint, device.
