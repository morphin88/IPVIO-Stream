# T-386 – Redesign: home, movies, series, categories and Live TV on TV in the key look

## Goal
Bring the element choices (docs/redesign/STATUS.md, rounds 1 to 3) to the start page, Movies, Series, Categories, the title list and Live TV. Looks only: no button, key path, order or data changes. The shared parts (sidebar, header, cards, rows, channel rows) are ready for the next pages.

## Critique before the change (impeccable critique, from pictures of the old state and the code)
1. Four focus looks on one page: white fill, white frame, accent frame (category tiles and rows), white pill.
2. The header mixes a black field, separate pills and a capsule; nothing groups them.
3. "Show all" is grey text without a surface, so it does not look like something to press.
4. Channel tiles and channel rows are outlined or translucent boxes with small logos; the logo is what people look for.
5. Channel rows show four lines at 11 to 13 sp in the small size, too small for 3 m.
6. Gradients and pictures under the text of quick tiles and category tiles compete with the posters.
7. A weak device still paints the glow behind Live TV and the category background picture.

## Affected files
- `KeyLook.kt` (`KeyLookScope`, `keyGlass`, `KeyWell`, `keyButtonColors`, `controlColors`, `keySurface`, `keyCategoryInk`, `KeyProgress`, `captionShade`, `dimsRow`), `KeyLookPages.kt` (new: which home areas have moved), `Ui.kt` (tokens, `FocusButton`), `Components.kt` (`PillButton`, `SmallPill`, `Badge`, `KeySign`, `LiveCard`), `Dropdown.kt`.
- `Sidebar.kt`, `Header.kt`: key look on every page on TV, also on pages that have not moved yet.
- `MainActivity.kt` (switches the pages), `HomeScreen.kt`, `HomeParts.kt`, `HeroBaked.kt`, `BrowseScreen.kt`, `CategoriesScreen.kt`, `LiveTab.kt`, `LiveNow.kt`, `ViewLive.kt`.

## Decisions
- The now panel on the right of Live TV stays, so the channel column is about 290 dp wide. The two columns of choice 15.6 do not fit; the same content stands in one column next to the logo.
- "Show all" keeps its text and adds the number only when the opened list is exactly the known list. Rows read from the database show no number.
- Quick tiles and category tiles lost the picture and the gradients under the text. The colour of the area stays in the icon.
- Settings, Sports Hub and Archive keep their old content look until their own package; only sidebar and header are new there.
- Phone and tablet keep their look (no cursor), as in T-385. In landscape they were drawn and look clean.

## Endless frames on the start page (note in NIGHT-RUN.md)
Not an app bug. The page scrolls the focused row into place. The picture tool ran frame after frame without a layout in between (measured: the list was drawn twice while thousands of scroll steps ran), so the scroll worked with an old position and swung around its target. A device does a layout in every frame. With the frame clock paused in the tool the page comes to rest and the picture is drawn. The tool is fixed.

## Audit after the change (impeccable audit, native; from code and pictures, no device)
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Icon buttons have names, focus text at least 5:1. Next show is 13 sp in channel rows. |
| Performance | 3/4 | Less drawing than before (no gradients under tiles, still LIVE mark); not measured on a device. |
| Theming | 4/4 | Tokens only, `ui-check` clean. |
| Conformance | 3/4 | Back, long OK and Menu key unchanged; TV rules win over Material. |
| Adaptivity | 3/4 | TV and phone landscape drawn; tablet not drawn. |

Fixed in polish: clock and date were unreadable on bright banner pictures (now on glass), text in the focused small channel row was too tight, year picker lost its focus look on the main chip.

## Risks
- `LocalKeyLook` changes `Badge`, `PillButton` and the filters also on the movie and series page (T-385).
- Performance on Fire TV is not measured.

## Open
- In the picture tool the Categories page shows no focus after it opens. The state before this task does exactly the same. Whether a device does it too is unknown: check that the first category is focused.

## Status
Implemented on `redesign`. Not device tested. Device steps: B-443.

Checks run: `testDebugUnitTest` (all passed), `assembleDebug`, `behaviour-check.sh` (3 markers missing, the same as before), `ui-check.sh` (nothing new), pictures of home, Movies, title list, Categories, Live TV (normal and small rows), weak device, phone landscape. Not drawn: category tiles, quick tiles, Favorites, year picker, "View" panel, right-to-left.
