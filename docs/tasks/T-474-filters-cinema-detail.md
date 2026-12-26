# T-474: Rating list, cinema view, button order, episode rows (feedback G5)

Status: implemented, checks run here, **not device tested**.

## Goal

From the second device test (`docs/redesign/FEEDBACK-2.md`, task G5, approved by the maintainer): the rating filter as a list again;
Up in the cinema view reaches the filters and the quick settings button stands in their row; black buttons together after "Play";
the marked episode big at once, without animation.

## Causes

- **Up:** no rule; the geometric focus search could pick the quick settings button, the only element of its row.
- **Episodes:** a wait of 350 ms, then a size animation and a zoom, plus animated scrolling.
- **Empty result (found on the way):** the cinema view was composed even without hits and its last detail page covered "No results".

## Changes

- `BrowseScreen.kt`: `DropdownTile` for the rating; quick settings at the end of the filter row; explicit Up and Down paths.
- `FilterWindows.kt`: `RatingWindow` removed (no text belonged to it alone).
- `DetailButtonLogic.kt` (new, with test): order of the buttons; `DetailScreen.kt` draws in that order.
- `DetailScreen.kt`, `EpisodeNavLogic.kt`: row big at once; on the two-column page the list is placed by the focus
  (`requestScrollToItem`, second place), other layouts scroll at once.
- `docs/redesign/tools`: `BrowseShotTest.kt.txt` (new), an episode walk in `DetailShotTest.kt.txt`.

## Checks

- `testDebugUnitTest`, `assembleDebug`, `behaviour-check`, `ui-check`, `focus-check`, `untranslated-check`, `protected-check`: see
  the session report.
- Pictures (Robolectric, invented data): cinema view with the cursor on filters and on quick settings, panel open and closed,
  chips, no result, grid, movie and series page, episodes walked, weak device, phone in landscape.
- Not pictured: the open rating list (the tool draws pop-ups black; choosing "≥ 6" with keys worked). Not run: held keys, the
  series page inside the cinema view, anything on a device.

## Device test steps

B-590 to B-593 in `docs/BEHAVIOUR-REGISTER.md`.
