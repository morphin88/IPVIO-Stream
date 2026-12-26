# T-404 – Sports Hub: arrange it yourself, with a live preview

## Goal
Task F8 of the maintainer's feedback after the first device test (`docs/redesign/FEEDBACK-1.md`): the user decides which tabs and parts of the Sports Hub are shown, in which order and how large, in the studio of "Customize home", with a live preview, undo and reset.

## Shape (before building)
Only what has a visible effect:
- Tabs: order, show or hide (the last one stays), start tab.
- Overview: the five parts in order, each on or off; "Today for you" beside the featured game.
- Size: Compact (default, as before), Normal, Large.
- Game lines: crests, channel name, league.
Left out: "Hide results" (already in the quick settings and on the settings page), sports and competitions (settings page), sizes per tab.

## Access
Pencil key beside the tabs, button "Customize Sports Hub" on Settings > Sports Hub, settings search.

## Data
File `ipvio_sportset` (already in the backup, per profile). Keys `start` and `hidden` as before. New, additive: `taborder`, `sections`, `sectionsOff`, `yours`, `density`, `rowCrests`, `rowChannel`, `rowLeague`. Unknown ids are dropped, missing ones keep their default place (`SportHubLogic.order`). "Reset all settings" restores the arrangement, including `start` and `hidden`, which it did not reset before; sports, leagues, alerts and favorites stay.

## Affected files
- New: `SportCustomize.kt` (rail and preview), `DictT404.kt` (19 texts in 16 languages), tests `SportLayoutTest`, `DictT404Test`.
- Changed: `SportHubLogic.kt`, `SportHubPrefs.kt`, `SportHub.kt`, `SportToday.kt`, `SportUi.kt`, `SportSettings.kt`, `SportQuick.kt`.
- Shared files, small additions only: `StudioLogic.kt`, `StudioPages.kt`, `StudioValues.kt`, `AppearanceStudio.kt`, `MainActivity.kt`, `SettingsHub.kt`, `SettingsReset.kt`, `Lang.kt`.

## Decisions (maintainer away, recommended solution taken)
- The preview always shows invented games, so every part is visible and nothing is requested. Other tabs than Overview and Live show the tab's name over sample games, not the real page (the real pages load from the results service).
- "Large" puts games and "Today for you" in one column; in two columns names were cut.
- A part that is on but has nothing today is simply not there; if none of the chosen parts has anything, the overview says so with "Customize".

## Also fixed
- The status column of a game is as wide as the longest status word of the language ("Verschoben" was cut).
- Checked at the code: the sport list is a focusable popup (`AppPopup`) that takes the cursor, so keys do not reach the page below; the picture that showed otherwise came from the picture tool.

## Audit (impeccable audit, native; from code and pictures, no device): 16 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Rows and eye keys name their state; arrows instead of keys on touch. The preview is drawn small, so it shows arrangement rather than readable text. |
| Performance | 3/4 | Preview without requests and without channel matching. Not measured. |
| Theming | 4/4 | Tokens only, `ui-check` clean. |
| Conformance | 3/4 | Same keys as "Customize home". |
| Adaptivity | 3/4 | TV, weak device, phone landscape drawn; tablet not drawn. |

## Test results
- `testDebugUnitTest` and `assembleDebug` without failures.
- `behaviour-check` 0 missing, `ui-check` nothing new, `focus-check` 0 findings, `untranslated-check` 0 findings, `protected-check` against `origin/redesign` no change. Against `origin/dev` it lists preferences that `dev` gained after `redesign` branched; `dev` was not merged.
- Not run: any device.

## Not checked
Remote control on a device, touch on a phone (taps and arrows), Arabic or Hebrew mirrored, tablet.

## Status
Done in code and pictures, not device tested. Test steps: B-490 to B-493.
