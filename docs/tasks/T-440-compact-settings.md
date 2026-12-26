# T-440 Compact settings pages (feedback F10)

## Goal
Feedback F10 (`docs/redesign/FEEDBACK-1.md`): a lower search field, a settings overview whose descriptions are readable and aligned in all languages, and denser sub pages, above all "API keys". Input by phone and large text must keep working.

## Affected files
- `SettingsHub.kt`: overview header and tile grid, sub page header and spacing, shared rows, API keys page.
- `SettingsDensity.kt`, `SettingsDensityLogic.kt` (new): measures of the dense pages, row layout of the overview.
- `SettingsTabs.kt`, `Components.kt` (`PillButton`, `SmallPill`), `Ui.kt` (`Field`): read the measures; outside a settings sub page nothing changes.
- `SettingsDensityLogicTest.kt` (new), register, CHANGELOG, DESIGN.md.

## Acceptance criteria
As in F10. No setting removed, no stored key or text changed.

## Risks
- Windows opened from a settings page (for example "Edit" of a playlist) inherit the dense measures.
- The overview grid is laid out row by row now; D-pad movement must be checked on a device.
- Merge: F11 and F13 may touch `Components.kt`, `Ui.kt` or `LivePage`; the changes here are a few lines each.

## Documentation
B-540, CHANGELOG, DESIGN.md (row "Settings density").

## Test results
- `testDebugUnitTest` and `assembleDebug` passed (3303 tests before the last edit counted 0 failures, 2 skipped; the run after it exited 0).
- `behaviour-check` 0 missing (two markers updated: B-159, B-206), `ui-check`, `focus-check`, `untranslated-check` without findings, `protected-check` against `origin/dev` without changes.
- `english-check` lists only existing German dictionary keys on lines that moved.
- Drawn and looked at (Robolectric): overview in English, German, Ukrainian and Arabic, at the largest font size, weak device, phone landscape; API keys, General, Player, Live TV, Playlists, Profiles, Sports Hub, Backup, Memory.
- **Not checked:** device (Fire TV, phone), D-pad movement over the new grid and to the search field, the search results view, tablet, a phone held upright.
- At the largest font size the overview and "API keys" scroll.

## Status
Done, not device tested.
