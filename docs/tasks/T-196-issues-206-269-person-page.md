# T-196 – Person page: unavailable titles cannot be focused, cards too large (issues #206 and #269)

## Goal
#206 (Filmography tab): the D-pad cannot stop on titles that are not in the playlist, so it cannot pass them; and the poster cards are so large that only about three fit in a row. #269 is the same focus problem (reported again, with "3 titles that are not in the playlist" blocking the way). Neither issue has a comment from a reporter besides the issue text.

## Cause (read in `CastUi.kt`, matches the code pointers of #206)
- `MissingCard` was a plain `Column` without a focus target, so the grid focus search skipped it. Titles after a run of such cards could not be reached.
- The grid used `GridCells.Adaptive(150.dp)`. Not verified on a device which width the right column has; the layout is a 380 dp left column plus the rest, so about 480 dp at 960 dp screen width gives three columns.

## Changes
- `CastUi.kt`: `MissingCard` is focusable (`onFocusChanged` + `clickable { }`), shows the white focus frame (`DS.PictureFocusBorder`, `DS.FocusFill`, as `PosterCard`), scales like a focused card and is brighter while focused. OK does nothing.
- `CastUi.kt`: grid cell minimum 100 dp instead of 150 dp (`FILMO_CARD_MIN`).
- `docs/BEHAVIOUR-REGISTER.md` B-191, `CHANGELOG.md`.

## Not changed
- The cards of the Overview tab and other rows (`Modifier.width(150.dp)`), `PosterCard`, the focus request of the first card, the filter chips. Playlist titles open as before.
- #206 asks for five per row. At 480 dp that would make cards about 83 dp wide (too small to read titles); the chosen 100 dp gives four on that width and five from about 580 dp. If five is wanted at 960 dp, say so; it is a design choice.

## Acceptance criteria
1. The D-pad stops on every card of the Filmography grid and moves past dimmed ones.
2. OK on a dimmed card does nothing; OK on a playlist card opens it.
3. More cards per row than before; titles stay readable.

## Risks
- Focus order in a lazy grid is decided by Compose; the dimmed cards now take part. Needs a device check (also Fire TV).
- `clickable { }` makes the card a button for accessibility; it has no action.

## Tests
No JVM test: Compose UI and focus (device-only behaviour, CLAUDE.md section 17). `ui-check.sh`: no new raw colours or radii. `behaviour-check.sh`: see report. Device test steps in B-191.

## Status
implemented, not compiled, not device tested.
