# T-394 – Redesign: phone and tablet

## Goal
Package 8b of the redesign. Phone and tablet look like the same app as the TV: same shapes, colours, surfaces and icons, same page layout. Differences on purpose: buttons keep their text (there is no cursor), a pressed state instead of a focus, targets of at least 48 real dp. Landscape stays the default; held upright nothing may be broken. The TV does not change.

## Critique before the change (impeccable critique, from pictures and code: 19 of 40)
- Two looks next to each other: a pill "Watch now" beside square buttons, glass pills in the header beside a solid key, bordered tiles beside solid rows (P1).
- Held upright everything was tiny and overlapped: the sidebar 20 dp wide, header buttons over the title, settings tiles with one word (P1).
- The sidebar showed icons without names, and on touch nothing ever shows the names (P1).
- Text of 8 to 9 real sp and icons of 11 dp inside 48 dp buttons on a phone in landscape (P1).
- Date and clock unreadable on a bright banner (P2). Names of settings tiles cut off on a phone (P2).
- A finger got no answer from most elements: only the black film of the system default (P2).
- Hints for a remote ("OK", "Back = filter", arrow keys) on touch (P3).
- Setting rows, chips and the category search below 48 real dp (P3).
- Tablet: the page of a game covered the list (P3).

## Affected files
- New: `KeyPress.kt` (pressed look), `TouchLayoutLogic.kt`, `DictT394.kt` (6 texts, 16 languages), tests `TouchLayoutLogicTest`, `DictT394Test`.
- `KeyLook.kt`, `DetailTouchLogic.kt`, `DetailScreen.kt`: the key look no longer asks for the device; `DetailTouchLogic.iconOnly` answers the one question left, text or icon.
- `DesignK.kt`, `Ui.kt`, `MainActivity.kt`: scale, smallest text and "narrow" for touch; `touchDp`, `touchIcon`, `SidePanes`.
- `Sidebar.kt`, `Header.kt`, `HeaderCompactLogic.kt`, `HomeParts.kt`, `HomeScreen.kt`, `BrowseScreen.kt`, `CategoriesScreen.kt`, `LiveTab.kt`, `SearchScreen.kt`, `SettingsHub.kt`, `QuickPanel.kt`: sizes on touch and the upright layout.
- `SportHub.kt`, `SportUi.kt`, `SportBar.kt`, `SportTouchLogic.kt`: page of a game next to the list on a tablet.
- `MultiView.kt`, `PlayerGuide.kt`: touch wording of hints only.

## Decisions (maintainer away, recommended solution taken)
- The pressed look is the indication of the whole app on touch (`App()`), so every element has it and none needs its own code. Focus colour behind the content, a light film above for pictures, no motion.
- The closed sidebar carries the names below the icons on touch and is wider for it (phone 47 to about 75 real dp). It follows the longest name in the chosen language, within limits.
- Texts in design pixels never fall below 11 real sp on touch, except labels that are designed smaller.
- Upright a design pixel keeps the size it has in landscape. The page then shows less at once: tabs on a second line without the clock, three posters per row, two columns of settings, Live TV without the programme panel, search results below the input.
- Tablet held sideways: tapping a game opens its page at the right, the list stays and marks the game. Before the first tap the list has the whole width. Pages opened from there (team, league, channels) still cover the screen. No change to the page stack of the hub.
- The orientation setting is untouched.

## Data
No new stored keys.

## Audit after the change (impeccable audit, native; from code and pictures, no device): 17 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Targets of at least 48 real dp, larger text, spoken names for the icon buttons of the header. Names in the sidebar are 11 sp, long ones in some languages are cut. |
| Performance | 3/4 | The pressed look redraws only its element. Weak devices keep the plain surfaces. Not measured on a device. |
| Theming | 4/4 | No new raw colour or corner; one look on every device. |
| Conformance | 3/4 | Cutout and full screen as before, Back closes the page next to the list first. Detail pages have no visible Back button (as before; the system gesture does it). |
| Adaptivity | 4/4 | Phone and tablet in landscape, phone upright drawn. Tablet upright only covered by tests. |

## Checks
See `docs/redesign/STATUS.md`, package 8b. Not run: device.
