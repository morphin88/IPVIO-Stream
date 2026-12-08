# T-131 Design stage C, package 10: Channel numbers in simple mode and grey error code

Status: implemented (4 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-9-open-points` (from `ui/redesign`). Approved by the maintainer (4 Dec 2026: "do the open points").

## Goal
DESIGN.md 4.6: simple mode = big channel numbers, name below. DESIGN.md 4.5: error state shows an error code in grey.

## Affected files
| File | Change |
|---|---|
| `Boomer.kt` | `BoomerTile(..., number)`: the channel row of the simple mode shows the position in the row as a big number (120 design pixels, name below) when logos are off, or as a glass pill in the corner of the logo when logos are on. Other rows (movies, series, continue watching) and the settings preview unchanged apart from the preview tiles 1 to 3 |
| `SportData.kt` | New `lastError`: short technical reason of the last failed load ("HTTP 503", exception class name), empty after a success |
| `Visuals.kt`, `SportUi.kt` | `ErrorState(..., code)` shows the code in grey below the text; `HubEmpty(..., code)` hands it on |
| `SportHub.kt` | The two "could not load data" states pass `SportData.lastError` |

## Interpretations (tell the maintainer)
- The playlist has no channel number (`Item` has none; reading `tvg-chno` would change the playlist core). The number shown is the **position in the row** of the simple mode, 1 to N. It changes when the user changes the list or its order; it is not a provider number. No number-key zapping exists, so the number only helps to talk about a tile ("number 3").
- The error code is the HTTP status or the exception class name of the last sports load. Other error states (playlist loading, player) have no code and show none.

## Not in this package (and why)
- **Loading screen counters** (channels, movies, series counting up): the playlist core (`PlaylistStore.kt`, protected, and rewritten by the open database branches `feature/T-108-playlist-database` and `feature/T-109-playlist-setup-choice`) does not publish live counts during the load. Adding hooks there now would conflict with those branches; do it after they are merged.
- **Active tab dot:** the header tabs exist only on the Home screen and each opens another screen, so no tab is ever active.
- **Manrope font:** maintainer decision (no new font). **Player files:** protected.

## Risks
- Visible change in the simple mode. No type check here; CI and Android Studio will show a compile error.

## Device test steps
1. Simple mode (Settings > Simple mode, turn on): the channel row shows big numbers 1, 2, 3 with the name below (logos off) or a number pill on the logo (logos on); OK still plays the tile.
2. Settings > Simple mode > edit: the three preview tiles show the numbers 1 to 3.
3. Sports Hub without network: "Could not load data" with a small grey line such as `UnknownHostException` below the text; with a server error `HTTP 503`; retry works.

## Test results
- Syntax check with kotlinc 2.0.21: 25 messages before and after, no new error.
- `.claude/scripts/ui-check.sh`: exit 0.
- Not built, not device tested.
