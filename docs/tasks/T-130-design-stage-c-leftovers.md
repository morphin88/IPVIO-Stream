# T-130 Design stage C, package 9: Leftover colours and radii

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-8-leftovers` (from `ui/stage-c-7-logo`). Approved by the maintainer (3 Dec 2026: "finish the complete UI adjustment yourself").

## Goal
Move the last hard-coded colours and radii outside the player files, `Ui.kt`, `Look.kt` and `Brand.kt` that the stage B and C packages did not reach.

## Affected files
| File | Change |
|---|---|
| `Header.kt` | Round and tab icons `Tok.TextMid`; glass line `DS.GlassLine`; pill radius token; the notification list panel `RadiusPanel` on `Tok.GlassStrong` with a hairline; notification dot `DS.Error` |
| `Dropdown.kt` | Filter pill, chip and filter button colours as `DS.Overlay*` and white alpha, pill radius token (values within a few percent of the old ones) |
| `SportWatch.kt`, `UpdateCard.kt` | Pill and card radius tokens |
| `.claude/scripts/ui-check-baseline.txt` | Lowered |

## Not in this package (and why)
- `HomeScreen.kt` quick tile colours, `Boomer.kt` highlight colours, `SettingsHub.kt` sample colours: identity or user-setting colours, kept as data.
- Player files: protected.

## Risks
- Small colour shifts on header and filter pills (alpha rounded to the token values). No type check here.

## Device test steps
1. Header (Home, Movies, Series): tabs, search pill, round buttons look as before; the notification bell opens a panel with 22 dp corners and a thin line.
2. Movies filter pills (year, genre): at rest, chosen and focused look as before (white on focus).

## Test results
- Syntax check with kotlinc 2.0.21: same list before and after, no new error (see the session report).
- `.claude/scripts/ui-check.sh`: exit 0, baseline lowered.
- Not built, not device tested.
