# T-665: Details of the highlighted title above the grid

Status: implemented, in review.

## Goal

In a "Show all" list of Movies or Series the "Cinema" view shows one row of posters with large details below. The "Grid" view shows many posters, but no details. Wanted: the grid with a small details strip above the posters, below the filters.

## Changes

- `GridInfo.kt` (new): the strip. It reuses `HeroMetaLine` and the metadata of the Home preview; no new text and no new request type.
- `GridInfoLogic.kt` (new): where it is shown, its height and the rest before it changes.
- `BrowseScreen.kt`: the strip above the grid.

## Not changed

The "Cinema" view and its place as the default, the settings ("Titles per row" keeps its values), the filters, the keys, phones and tablets, Live TV.

## Acceptance criteria

1. Grid on TV: the strip shows the highlighted title; the filters stay above it.
2. "Titles per row" decides the number of posters.
3. OK, Back, Up to the filters and the sidebar work as before.

## Risks

- Everyone who uses the grid on TV sees the strip, with less room for posters (for the maintainer to confirm in the review).
- A title the cursor rests on loads its full metadata, as on Home. The result is stored on the device.

## Test results

- `testDebugUnitTest`: 4,853 tests, 0 failed. Two later runs, with only the width of the text changed, had one failure: `LiveMergeLogicTest.theRaceLosesChangesWithoutTheComparison`. It expects a race that only happens by chance. Run alone it failed in 2 of 4 runs with this change and in 1 of 4 runs on unchanged `dev` (7832e94f), so it does not come from this change.
- `assembleBench` builds. behaviour-check, ui-check, focus-check, untranslated-check, protected-check: clean.
- Smart TV Pro (27 Dec 2026, 8 titles per row): "NEW RELEASES" and "All Movies" on Movies, "TV SHOWS - CURRENT" on Series. The strip follows the cursor, OK opens the title and Back returns to its card, Up and Down between filters and posters work.
- Seen and not changed: after 12 fast Down presses the cursor was in the first column instead of the third. The build without the strip does the same.
- **Not device tested:** other values of "Titles per row", titles without a description or picture, "Weak device", the "Cinema" view, phones and tablets, Fire TV.
