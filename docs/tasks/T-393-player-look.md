# T-393 – Redesign: player bar, menus and overlays

## Goal
Package 8 of the redesign. The player gets the key look with the same layout and the same operation. Everything must be readable on bright and dark pictures.

## Critique before the change (impeccable critique, from code: 22 of 40)
- The bar dimmed a fixed 320 dp from below; the channel name and the "Recently watched" row stood where the gradient was still almost transparent: unreadable on a bright picture (P1).
- White focus with dark text next to the new pages (P1).
- The menu "Settings" was one list of up to 21 rows; sound was not in it, "Tech info" stood before the sleep timer (P1).
- The name of a key stood at the far left edge, up to a screen width away from the key (P2).
- Values that step in place had the arrow of a submenu (P2). On, off and chosen were words only (P2).
- Six different surfaces for messages, seek display, digits and notices, some half transparent over the picture (P2).
- Play / Pause differed from the other keys only by size (P2).
- Warnings lay across the title when the bar was open (P3).

## Affected files
- `PlayerTheme.kt`, `PlayerControls.kt`, `PlayerPanels.kt`, `PlayerSettingsPanels.kt`, `PlayerOverlays.kt`, `PlayerLive.kt`, `PlayerArchive.kt`, `PlayerTech.kt`, `SubSearchUi.kt`, `MultiView.kt`, `DualView.kt`: look.
- `PlayerScreen.kt`: drawing, the three menu levels, `panelGrand`. `PlayerScreenTypes.kt`: `Panel.MORE`, `Panel.SECOND`, `MenuEntry.on`.
- New: `PlayerMenuLogic.kt` (with `PlayerBarLogic`), `DictT393.kt` (2 texts, 16 languages), tests `PlayerMenuLogicTest`, `DictT393Test`, `docs/redesign/tools/PlayerShotTest.kt.txt`.
- `Ui.kt`: the unused circle `Spinner` removed.

## Decisions (maintainer away, recommended solution taken)
- The first menu level has at most seven rows (`FUNCTIONAL_PROPOSALS.md`, section 5). "Audio & subtitles" opens the existing panel, no second operation next to it. The quick settings panel (`QuickPanel`) is not used here: it is a window of its own and would dim the picture and take the keys from the player.
- A running extra picture has its own menu. Turning it off takes one more OK than before.
- On touch a short name stands below the keys. The transport keys (previous, back, play, forward, next) have none, their icons are known.
- The end time moved from below the keys to the remaining time, because the names of the keys need that line.
- The favorite star in the bar is accent instead of gold: "on" looks the same on every key. In lists it stays gold.
- Weak device: the bar appears without a fade.

## Not changed
Playback, buffers, decoder, switching, reconnecting, track choice, key handler, timers, order of effects, `BoomerPlayerOverlay` and the `Boomer.enabled` branches. The diff of `PlayerScreen.kt` was read line by line for this. Behaviour that did change, on purpose: the menu levels above, and the cursor returns to the keys "Quality" and "Extra picture" after their menu closes (before, it was lost for "Quality").

## Data
No new stored keys.

## Audit after the change (impeccable audit, native; from code and pictures, no device): 17 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Every key has a spoken name, switches report their state, text on the dimming has at least 6:1 on a white picture. The timeline has no spoken value (as before). |
| Performance | 3/4 | Position is still read only where it is drawn; no blur, no glow under the timeline, two gradients instead of two larger ones, none on a weak device. Not measured on a device. |
| Theming | 4/4 | 33 raw colours and 3 raw corners fewer, baseline lowered. |
| Conformance | 4/4 | Back closes one level, 48 dp on touch, cutout handled by the app frame. |
| Adaptivity | 3/4 | TV, weak device, phone in landscape and mirrored drawn. Tablet and long languages not drawn. |

Polish: letters in place of a missing logo in lists, key hints of the remote hidden on touch, loading and errors move up on a phone while the bar is open, warnings below the title.

## Checks
See `docs/redesign/STATUS.md`, package 8. Not run: device.
