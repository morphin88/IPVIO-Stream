# T-430 – Appearance: seven styles, preview while marking, "While loading" removed

Source: `docs/redesign/FEEDBACK-1.md`, task F11. Branch `redesign-b-f11`.

## Goal

- Remove the group "While loading" from Appearance > View.
- More styles that are clearly different, plus one for weak devices.
- Marking a value (display size, font size, font and similar) shows it in the preview; OK keeps it, Back drops it.

## Affected files

`StyleLogic.kt`, `StudioTrial.kt` (new), `StudioRows.kt`, `StudioPages.kt`, `StudioValues.kt`, `AppearanceStudio.kt`, `ViewLive.kt`, `DictT430.kt` (new).
Small changes in shared files: `Ui.kt` (radius tokens follow the style), `Look.kt` and `KeyLook.kt` (flat style), `Header.kt` (search as magnifier), `Dropdown.kt` (`onMark`), `Sidebar.kt` (`preview`), `Store.kt` (card size in a style, `setGrid` removed), `BrowseScreen.kt` (placeholders), `MainActivity.kt` (design scale), `Lang.kt`.

## Decisions

- Stored style numbers 0 to 2 keep their meaning; new ones are appended. No new preference key.
- A style now also sets the card size (before: never).
- The studio keeps the size it opened with: an Android dialog is built anew when its density changes, which closed the open list.
- `grid_cols` / `grid_rows` stay in storage and reset; nothing shows them any more.
- On a weak device the value preview waits 500 ms (150 ms elsewhere). Colour lists keep the old rule (only OK).

## Risks

- Corner tokens act on the whole app, also the player buttons of F12 and F13 (`DS.RadiusKey`). Round buttons built with `RadiusPillPercent` or `CircleShape` are not affected.
- The design scale fix in `MainActivity.kt` acts on every screen.

## Test results

- `testDebugUnitTest`: 3310 tests, 0 failures, 2 skipped. `assembleDebug`: success.
- `behaviour-check` 0 missing, `ui-check` 0 over baseline, `focus-check` 0, `untranslated-check` 0, `protected-check` against `origin/dev` no change. `english-check` lists only German translation keys.
- Pictures (Roborazzi): all seven styles on the start page, style list with preview, display size and font marked and confirmed, View page, weak device, phone landscape.
- Not tested on a device.

## Open

- Device test steps: register B-530 to B-532.
- In "Compact", channel cards on the start page cut long names (the existing card size "Small").
- Translations written by the assistant, not checked by native speakers.

## Status

Built, not device tested.
