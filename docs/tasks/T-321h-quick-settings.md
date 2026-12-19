# T-321h: Sports Hub quick settings panel (chain T-321, restart)

- **Status:** implemented, **not built, not device tested** (no Gradle, no device here). Branch `claude/t-321h-quick-settings-r2` (from `claude/t-321g-favorites-channels-r2`). No pull request.
- **Goal:** the panel matches `docs/design/sports-hub/quick-settings.png` / `quick-settings.html` and fixes the findings of the real screenshot `real-app-2026-12-17/quick-settings.png` (1920 x 1080 = 2 x dp; draft px / 1.333 = dp).
- **Affected files:** `SportQuick.kt` (panel rebuilt; private `QuickRow`, `QuickTexts`, `QuickSwitchRow`, `QuickSelectRow`), `SportQuickLogic.kt` (`isNew`, `title`, `description`), `DictT321.kt` (+3 texts x 16 languages), tests `SportQuickLogicTest` (+4), `DictT321Test` (15 rows, +1 test), docs.
- **Not changed:** `ToggleRow`, `SelectRow` (Settings pages), `PillButton`, `FilterPill`, `TopTab`, `DropdownPill`, `FRow`, `TeamName`, the settings and their stored keys (`SportAlerts`, `SportHubPrefs`, `remindersOn`), row order, `SportHub.kt` (button, `onAll`), `OptionPopup`. No storage change.

## Differences found (draft and real screenshot against the old code) and what closed them
| # | Draft / real screenshot | Old code | Closed by |
|---|---|---|---|
| 1 | Panel 470 px = 352.5 dp (37 percent). Real app: about 380 dp (40 percent) | 380 dp | 352.5 dp |
| 2 | Hub behind the panel shaded 62 percent (draft overlay) | dim 0.25 | `setDimAmount(0.62f)` |
| 3 | Panel padding 30 / 28 px = 22.5 / 21 dp; left hairline only | 24 dp, hairline on all four sides | 22.5 / 21 dp, a 1 dp hairline strip on the left edge |
| 4 | Heading Outfit 30 px = 22.5 sp; real app very large (26 sp) | 26 sp | 22.5 sp `Tok.TextHi` |
| 5 | Sub line 18 px = 13.5 sp muted, then 7.5 dp | 15 sp | 13.5 sp `Tok.TextLow` |
| 6 | Row: min 49.5 dp, padding 12 / 6 dp, gap 10.5 dp, 4.5 dp corners, faint fill, no border; title 15 sp semibold, description 13.5 sp, value 15 sp; gap 6 dp between rows. Real app: 18 sp titles in rows with a border, rows 60 to 140 dp high, first row very large | `ToggleRow` / `SelectRow` (18 sp title, 15 sp description, 18 / 12 dp padding, border, 8 dp gap) | `QuickRow` (hub-local) |
| 7 | Focus: white fill, dark ink, zoom 1.03; real app: white and very large (large type plus the long description) | white fill, no zoom | `QuickRow`: white, `DS.FocusInk`, `focusScale(1.03f)`; the type is smaller so the row is no longer large |
| 8 | Description lines under every row incl. Delay ("Alert later, in step with the stream"), Score overlay ("Position on screen"), Start area ("Tab on opening") | `SelectRow` had no description | `QuickTexts` + `SportQuickLogic.description`; 3 new texts, 16 languages |
| 9 | NEW badge after "Reminder for games you marked" and "Hide results": gold outline 1.5 px, 14 px bold (10.5 sp), 6 px side padding | none | `QuickTexts` (`DS.Gold`, `DS.RadiusHub`, text is the existing "Neu" in every language, upper-cased); `SportQuickLogic.isNew` |
| 10 | Switch 46 x 26 px = 34.5 x 19.5 dp, 4.5 dp corners, knob 15 dp; no "On" / "Off" text. Real app: pill switch 54 x 30 dp with "An" / "Aus" next to it | pill switch + "An" / "Aus" | `QuickSwitchRow` (accent track, dark knob at the right; off: 22 percent white track, light knob) |
| 11 | Value in green, no caret. Real app: value with a caret | value + caret | `QuickSelectRow`: value 15 sp (`Accent2`, muted when the score overlay is off), no caret |
| 12 | "All Sports Hub settings": 39 dp row, 4.5 dp above, title and a right chevron. Real app: not visible (panel cut) | `PillButton` (light) with a down caret | `QuickRow` with `AIcon.Right` |
| 13 | Reminder row shows a selection "15 min before" (draft) | switch (built, decision D5) | **not changed, open decision D2** (see below) |
| 14 | Reminder description "Alert before kick-off" (draft) | long text: "Hint shortly before kick-off, also when the alerts for your teams are off" | **kept** (it explains the behaviour; shortening is a text change for the maintainer) |
| 15 | Title "Home tab" (draft) | existing key "Startbereich" = "Start tab" | **kept** (existing translation) |

## Decisions / deviations (please check)
- **D2 decided (maintainer, 17 Dec 2026): keep the switch.** Original note: the reminder is a switch; the draft shows a lead-time choice ("15 min before"). The lead time is fixed at ten minutes in the code. A choice would need a new stored value (storage change, CLAUDE.md section 6) and new texts. Maintainer decides: keep the switch, or add a lead-time choice (for example 5 / 10 / 15 / 30 min).
- **NEW badges are static:** they never go away. Removing them later is one line (`SportQuickLogic.isNew`). A time-limited badge would need a stored "first seen" value (no storage change allowed here).
- **No "On" / "Off" word next to the switch** (draft); the state shows by knob position and colour. The real app and the old code had the word. Easy to bring back if the maintainer wants it for readability.
- **No caret on selection rows** (draft); the green value is the cue. The real app had a caret.
- **Dim 0.62:** the score overlay example (shown while the panel is open) sits under the shade and, in the bottom right corner, behind the panel; a left corner is easier to see.
- **Focus request** now sits on the first row itself (before: a wrapper `Box`), which is more reliable; still **unverified** on a device. No `trackFocus` on the rows (the hub's focus memory is not touched by the dialog).
- **Reminder text wraps to three lines** at 13.5 sp (the draft has a short text); rows have no fixed height, so nothing is clipped. With all seven rows the panel may scroll on 1080p (the column scrolls).
- Panel background is `Tok.GlassStrong` (94 percent) instead of the draft's 96 percent.
- New texts are written by the assistant, not checked by native speakers.
- Plain dp/sp (draft px / 1.333), as in T-321a to g. No new colours or radii (`DS.RadiusHub`, `DS.Overlay1`, `DS.Hairline`, `DS.Gold`, `AccentMark`, `Accent2`, `Tok.*`). `/impeccable` is not available as a tool here; the table above is the critique against the draft and the real screenshot. `/ui-system` read and followed.

## Risks
- Compose code not compiled here (CI or Android Studio compile it). Risky spots: `RowScope.QuickTexts` called inside the `RowScope` lambda of `QuickRow`; `Text(... raw = true ...)` named parameters; `focusZoom` on a row inside a `verticalScroll` column (the zoom overflow is 5 dp, the column has 21 dp padding); `Modifier.weight(1f, fill = false)` inside the title `Row`; `OptionPopup` anchored to the `Box` around the row.
- Focus path (unverified): first row on open, Down through the rows, Back closes; after closing the focus goes back as before (not changed here).

## Checks
- JVM: `SportFilterLogicTest` + `DictT321Test` + `SportQuickLogicTest` 143/143 (Kotlin 2.0.21 compiler from the local Gradle install + JUnit 4.13.2, not Gradle).
- Scripts: see the WORK_STATE entry.
- Not run: Gradle, lint, device.
