# T-387 – Redesign: one quick settings panel for every page

## Goal
The panel that opens at the right of the Sports Hub becomes the shared pattern (docs/redesign/FUNCTIONAL_PROPOSALS.md, section 5): one implementation in the key look, also on the start page, in Live TV and in the TV guide. Only settings that exist already, no new keys.

## Critique before the change (impeccable critique, from pictures of the old state and the code)
1. Two copies of the same panel (`SportQuick.kt`, `CatQuick.kt`) and a third, different window at the gear of the guide; a fourth ("View" in the header) was never shown.
2. Four different buttons for the same thing: square with a hairline, pill, gear, none. None of them had a name, on screen or for screen readers.
3. The page behind was dimmed by 62 percent, so the effect of a change was hard to see. That defeats the purpose of the panel.
4. The panel was slightly transparent: text of the page shone through behind the rows.
5. White focus with dark text; the maintainer finds that hard to read. The focused row grew over its neighbours.
6. Touch: no close button and a tap next to the panel did nothing; only the system Back closed it. The panel ignored the app's display scale, so it was too large on a phone.
7. Two rows of the Categories panel were called "Title sort" and "Sorting": unclear which is which.
8. Switches did not announce on or off to screen readers.

## Affected files
- New: `QuickPanel.kt` (button, panel, rows), `QuickPages.kt` (start page, Live TV, guide), `QuickPanelLogic.kt` (which rows, settings page), `DictT387.kt` (2 texts in 16 languages), tests `QuickPanelLogicTest`, `DictT387Test`.
- `SportQuick.kt`, `CatQuick.kt`: now only the list of rows. `SportHub.kt`, `SportBar.kt` (old button removed), `CategoriesScreen.kt`.
- `Header.kt` (button at the end, unused "View" window removed), `HeaderCompactLogic.kt`, `HomeScreen.kt`, `LiveTab.kt`, `LiveTouchLogic.kt`, `SectionPlaylistUi.kt` (list surface in the key look).
- `PlayerGuide.kt`, `PlayerScreen.kt` (one argument: leave the player to the settings), `Nav.kt`, `MainActivity.kt`.

## Decisions (maintainer away, recommended solution taken)
- "Preview on highlight" is not on the start page panel: the rows of the start page do not use it (`expand = false`). "Classic" start page is left out as well, because it is approved for removal.
- Movies and Series start pages have no button yet. They were not in the task; the header takes a panel with one parameter (`quick`).
- Live TV has no header. The button stands at the top right above the info panel, the only free place that is the same for every category.
- "All Live TV settings" in the guide stops the channel and opens the settings, because the settings cannot open over the player.
- Zoom and row height of the guide open a list instead of stepping through on every OK: the same behaviour as every other row.
- On a phone in landscape it stays a panel at the right (not a sheet from below); descriptions are left out there so the rows fit.

## Audit after the change (impeccable audit, native; from code and pictures, no device)
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Button named, switches announce their state, 48 dp on touch. The other header icons still have no name (existing). |
| Performance | 4/4 | No blur, no motion; the shadow is off on a weak device. Not measured on a device. |
| Theming | 4/4 | Tokens only, `ui-check` clean. |
| Conformance | 3/4 | Back closes only the panel. Lists inside the panel are popups of the app, not system menus. |
| Adaptivity | 3/4 | TV and phone landscape drawn; tablet and right-to-left not drawn. Seven Sports Hub rows scroll on a phone. |

Fixed in polish: scale of the panel on phones, close button and tap outside, name of the button runs to the left so it stays on the screen, unused imports.

## Risks
- Closing the player from the guide into the settings is new code in `MainActivity.kt` and not device tested.
- Up from the first card row of Live TV > "Home" now reaches the button (before: nothing).

## Status
Implemented on `redesign`. Not device tested. Device steps: B-621.

Checks run: `testDebugUnitTest`, `assembleDebug`, `behaviour-check.sh` (3 markers missing, the same as before), `ui-check.sh` (nothing new). Drawn: start page, Live TV, TV guide, Sports Hub on a weak device, start page, Live TV and guide on a phone; the key path to the button and back on the start page and in Live TV. Not drawn: the open panel of the Categories page (the picture tool has no focus there, known from T-386), option lists inside the panel, several playlists, guide to settings.
