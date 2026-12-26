# T-388 – Redesign: Appearance studio and settings pages in the key look

## Goal
Package 4 of the redesign. The four Appearance pages (View, Design and colour, Customize Home, Menu) get one sensible logic: settings in a rail, the real app next to it, changing at once. The other settings pages move to the new elements without a change of layout. Movies and Series get the quick settings button.

The critique before the change (14 of 40) and the place of every setting are in `docs/redesign/APPEARANCE.md`.

## Affected files
- New: `StudioLogic.kt` (pages, frame, order, undo), `ViewLive.kt` (state, rewritten), `StudioValues.kt` (all settings as one value for undo), `AppearanceStudio.kt` (window, rail, explanation), `StudioRows.kt`, `StudioPages.kt`, `DictT388.kt` (36 texts in 16 languages); tests `StudioLogicTest`, `DictT388Test`.
- Removed: `ViewSettings.kt`, `DesignPreview.kt`, `MenuEditor.kt`, `ThemeCard.kt` (three kinds of preview pictures and their pages).
- `MainActivity.kt` (links open the studio, way back, scaled app), `HomeScreen.kt` (brings the block into view, frame, quick settings of Movies and Series), `HomeParts.kt`, `Sidebar.kt`, `Look.kt` (trial colours), `HomeLayout.kt`, `Store.kt`, `Nav.kt`, `BrowseScreen.kt`.
- `SettingsHub.kt`, `SettingsTabs.kt`, `Ui.kt` (`ListButton`), `QuickPanel.kt`, `KeyLookPages.kt`, panels in `DriveUi.kt`, `LiveSettingsUi.kt`, `VpnSettings.kt`, `ListImportUi.kt`.
- `SettingsReset.kt`, `SettingsResetLogic.kt`: a reset covers exactly what the page shows. `QuickPanelLogic.kt`, `QuickPages.kt`.

## Decisions (maintainer away, recommended solution taken)
- The preview is the app itself, scaled, not a drawing of it. The layout stays that of the full screen, so it is exact.
- Page numbers 2, 3, 4 and 17 are kept. Stored keys, defaults and the backup are unchanged.
- "Reset this page" of the studio works without a question, because Undo takes it back.
- "Preview on focus" is with the lists: the home screen never opens cards, so the old page showed an effect that does not exist.
- "Columns" and "Rows" only drew the grey loading placeholders. They are kept and named for that. Recommendation: remove them.
- "Classic" stays: the later instruction says that no setting is removed.
- With the button, the header of Movies and Series can show the search as a magnifier in languages with long tab names (`HeaderCompactLogic`, existing rule).

## Audit after the change (impeccable audit, native; from code and pictures, no device)
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Rows announce switch and choice, eye keys have name and state, 48 dp on touch, text scales to the largest size. The preview itself is not read out. |
| Performance | 3/4 | Colours are tried after 200 ms of rest, jumps without animation, no trailer or channel preview; weak device without trial colours and with a still banner. The app behind stays composed at full size. Not measured on a device. |
| Theming | 4/4 | Tokens only, `ui-check` clean, one raw colour less. |
| Conformance | 3/4 | Back goes one level everywhere. Lists are popups of the app. |
| Adaptivity | 4/4 | TV at 85 and 130 percent with the largest text, phone landscape and Hebrew drawn. Tablet not drawn. |

Fixed in polish: rail mirrored in right-to-left languages, default scrolling in the rail (the app-wide centring moved it at every step), explanation follows the state of the row, empty home rows say why they are not to be seen.

## Risks
- The window covers everything around the preview; next to a camera cutout the position is computed from the place of the app on the screen. Not device tested.
- Closing the studio restores the area it was opened from; new code in `MainActivity.kt`.

## Open
- `RestTouchLogic.menuHintKey` and `SettingsTouchLogic.LIVE_CONTROL_DP` are only used by tests now (clean-up in package 9).
- The dialogs of the settings (PIN, playlist edit) follow in package 7. The simple mode page keeps its editor (package 5).
- The quick settings panel (T-387) is not mirrored in Arabic and Hebrew: a dialog does not take over the text direction by itself. One line, see `AppearanceStudio`.

## Status
Implemented on `redesign`. Not device tested. Device steps: B-445.

Checks run: see `docs/redesign/STATUS.md`, package 4.
