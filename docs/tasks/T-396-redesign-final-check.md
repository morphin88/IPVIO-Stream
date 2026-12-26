# T-396 – Redesign: final check of all pages together

## Goal
Package 9b, the last one of the redesign: look at every page side by side, fix what does not fit, check the weak-device version of every page, write the test list for the maintainer (`docs/redesign/TESTLISTE.md`) and order the CHANGELOG.

## What was drawn
About 280 pictures of the real app with sample data (`OverShotTest.kt.txt`), plus windows, TV guide, archive, player, setup and the appearance studio:

| Look | Device | Language | Pages |
|---|---|---|---|
| bright accent `#FDD835` | TV | German | all, with the cursor in several places |
| very dark accent `#1A1040` | TV | Ukrainian (long words) | all |
| default, weak device | TV | Arabic (mirrored) | all |
| very dark accent | phone, landscape | Ukrainian | all, at rest |
| default | phone, landscape | Arabic | all, at rest |
| bright accent | tablet, landscape | French | all, at rest |

## Categories page without a cursor
**The picture tool was wrong, not the app.** On a device every frame ends with a layout. In Robolectric a layout only happens while a picture is taken, so the effect that asks for the focus ran before the first row existed. The movie and series pages opened by a key had the same gap. The tool now lays out after the callbacks of every frame; with the app code unchanged the cursor is on the first category, on "Play" and moves as expected (compared with the old behaviour in the same run). The page now also waits up to 300 ms for its first row instead of trying once, for lists that take longer than a frame.

## Findings (critique and audit), all fixed
| # | Severity | Finding | Fix |
|---|---|---|---|
| 1 | P1 | The plain version for weak devices was only used when "Weak device" was chosen by hand. The decision for the redesign was that it comes by itself with little memory | "Automatic" on memory tier 0 (about 1.5 GB or less) reduces the visuals (`DevicePerfLogic`), texts adapted, B-461 |
| 2 | P1 | Arabic, Hebrew: title and description stood on the bright side of the picture, because the shade was always on the left | `sideGradient`, also in the baked pictures, B-462 |
| 3 | P1 | A very dark own colour made the main button darker than the buttons next to it | `ThemeMath.visibleFillRgb`, B-463 |
| 4 | P2 | Arrows ("Show all", end of a row, Back) pointed the wrong way in Arabic and Hebrew | `AppIcon` mirrors them |
| 5 | P2 | Name of the quick settings button ran out of the picture in Arabic and Hebrew; the names of the detail keys the same way | placed by `layoutDirection` |
| 6 | P2 | "On" / "Off" next to every switch broke in two in Ukrainian | as wide as the longer word |
| 7 | P2 | The date at the top used the language of the device, not of the app; in Arabic it would have been cut off | `Lang.locale()`, no clipping of tall letters |
| 8 | P2 | Texts only in English or half translated: search on the Categories page, "Show episodes" in Downloads, private categories, Trakt state, last error of Drive and recordings | `DictT396.kt` and existing keys |
| 9 | P2 | Cut words: names of settings tiles, filter tiles of the search, "Finished" in the Sports Hub | second line, whole tile width, column grows |
| 10 | P3 | Same thing, different look: empty pages of Downloads and Archive, page titles in three sizes, "Show all" in the search and two German words for it, font of the search key on the Categories page | shared parts and one word |
| 11 | P3 | Live TV: "Home" had the number 0, "Search channels" had a pencil | no number, magnifier |
| 12 | P3 | Playlists page: "Edit on the phone" stood there twice and looked like a second main action | once, normal button with the phone icon |
| 13 | P3 | Search: "12 hits in 1 categories" | only the number of hits |
| 14 | P3 | Weak device: the genre badge still faded, placeholders without a picture had a gradient | plain |
| 15 | P3 | Archive: line of the empty description field | only with a description |

## Scores
- `impeccable critique`: 29/40 (visibility of state 3, real world 3, control 3, consistency 3, error prevention 3, recognition 2, efficiency 3, minimal 3, recovery 3, help 3). Weakest point: icons without text on TV, chosen by the maintainer; the name appears on focus.
- `impeccable audit` (native): 17/20. Accessibility 3 (names for icon keys, TalkBack not tried), performance 3 (nothing measured on a device), theming 4, conformance 3 (own components by decision), adaptivity 4.
- `impeccable polish` done. `overdrive` not used.

## Weak devices, read through the code
Checked every gradient, shadow, animation and large picture in `app/src/main`. Every page follows `DevicePerf.reduceVisuals` or gets it through shared parts (`keyGlass`, `keyEdge`, `Look.motion`, `captionShade`, `playerFoot`). Left on purpose: the movie page keeps two gradients over a picture of half size, otherwise its text is hard to read; small placeholders under a card while its picture loads.

## Not done
- No device. Not drawn: update window, running downloads, results of Discover, real audio and subtitle tracks, line-ups, player on a tablet and upright, open system keyboard.
- Other open decisions are in `docs/redesign/TESTLISTE.md`.

## Risks
- Finding 1 changes what existing users with little memory see. "Strong device" brings the full look back; one value in `DevicePerfLogic.profile` undoes it.
- The baked pictures are made again when the text side changes (language switch).

## Checks
See `docs/redesign/STATUS.md`, section T-396.

## Status
Done in code, not device tested. Device steps: B-461 to B-463 and `docs/redesign/TESTLISTE.md`.
