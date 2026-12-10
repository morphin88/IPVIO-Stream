# T-161 – Settings overview as one grid

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Requested by the maintainer ("a clear GRID, you cannot see all elements at once").

## Goal
The settings overview (22 tiles in 5 groups) fits one screen without scrolling.

## Change
- `SettingsHub.kt`: the five groups are five columns (heading on top, up to 4 tiles), the footer row below has About and Reset all on the left and Donate alone at the bottom right (always visible). `SettingsCard` got a `compact` mode for the narrow columns (smaller icon and padding, title 18, no arrow).
- Unchanged: page numbers, `SettingsGroups` contents, search results (still 4 per row), focus start tile, sub pages.

## Risks
- Tile width is about 300 design px: long titles may be cut with an ellipsis. **Unverified**: no device here.
- Focus moves by position (Left/Right between groups, Up/Down inside). Konto has 3 tiles, the others 4.
- 22 tiles must fit the height: estimated about 820 design px of 1080. **Unverified.**

## Test steps (maintainer)
1. Settings: all tiles and the 5 headings visible without scrolling; the footer row below.
2. The first tile "View" (English label) has the focus; Left/Right/Up/Down move as in the picture; OK opens the page, Back returns to the same tile.
3. Titles readable at 3 m, none cut in English and German; check a long language (e.g. Dutch).
4. Search: typing shows the tiles in rows of 4 as before.
5. Phone/tablet landscape: same grid.

## Tests
`SettingsGroupsTest` (JUnit, no Android): every page once, at most 4 per group, at most 5 groups. Not run here (no Gradle).
