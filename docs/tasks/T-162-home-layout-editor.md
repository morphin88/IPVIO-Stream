# T-162 – Home layout editor with live preview

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Requested and approved by the maintainer (9 Dec 2026, after a screenshot of the old edit mode).

## Goal
One simple editor for the home screen rows (also used by Boomer mode), without the edit bars on the real home screen.

## Problems of the old edit mode (screenshot, 9 Dec 2026)
- A bar with three buttons above every row, inside the real home screen; the search and clock header floated between the bars.
- The real titles stayed focusable while editing.
- "Done" and Back ended on the home screen instead of the Settings page.
- Moving a row far meant scrolling through poster rows and pressing "Up" once per place.

## Change
- `HomeLayout.kt`: `BlockLayoutPage` is the editor. One row per block: OK picks the row up (accent fill), Up/Down moves it, OK or Back drops it; the pill at the right shows and switches "Gezeigt"/"Versteckt". Phones and tablets also get "Hoch"/"Runter" pills. A live miniature of the screen (slideshow, tiles, clock, poster rows) sits on the right; it follows the order and leaves hidden rows out; the focused or picked-up row is outlined and named below.
- `HomeLayout.kt`: `HomeEdit` and `HomeEditBar` are removed. `HomeScreen.kt`: the edit bars are removed; the "Startseite anpassen" button at the end of the home screen opens Settings > Startseite anpassen. The Settings button "Direkt auf der Startseite bearbeiten" is gone.
- `Boomer.kt`: only the intro text changed; the editor is shared.
- Stored data (`ipvio_homelayout`, `ipvio_boomerlayout`, keys `order`, `hidden`) is unchanged.

## Risks (all **unverified**, no device here)
- Focus stays on the moved row after Up/Down (keyed rows in a Column).
- Back drops the picked-up row first (a `BackHandler` inside the Settings page).
- The list is up to 16 rows and may scroll a little on small screens.
- Removing the edit mode on the real home screen is a removal of a feature (CLAUDE.md section 6): approved by the maintainer.

## Test steps (maintainer)
See register entry B-160.

## Tests
No pure logic was added (the move and visibility logic is `BlockLayout` in `HomeLayout.kt`, which needs a Context); the manual steps above stand in (CLAUDE.md section 17).
