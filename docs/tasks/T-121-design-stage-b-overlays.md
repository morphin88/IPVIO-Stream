# T-121 Design stage B, package 7b: Search window, calibration, multi view and sidebar

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-7b-overlays` (from `ui/redesign`). Depends on T-112, T-113. Approved by the maintainer (stage B approved as a whole; package 7 split, 7b second).

## Goal
Move `GuideSearch.kt`, `FitCalibration.kt`, `MultiView.kt`, `DualView.kt` and `Sidebar.kt` to the design tokens. Look only: no text, logic, focus order, focus requester or key handling changed.

## Affected files
| File | Change |
|---|---|
| `GuideSearch.kt` | Window `RadiusPanel` with hairline; hit rows `RadiusField`, white with dark ink on focus (title and second line follow) |
| `FitCalibration.kt` | Colours only: `DS.Danger`, `DS.Success`, `Tok.TextMid`, black alpha |
| `MultiView.kt` | Tile frame corners `RadiusCard`; hint text `Muted` |
| `DualView.kt` | Corners `RadiusCard`; stream label as a `Tok.GlassStrong` pill; error scrim `DS.Scrim`; tip `Tok.TextMid`; the `Accent2` frame for "sound on" stays (a state, not focus) |
| `Sidebar.kt` | `Tok.TextMid` ink, `RadiusField` rows, `DS.Hairline` lines, black alpha gradients (already white focus) |
| `Ui.kt` | `DS.Success`, `DS.SuccessSoft` (same lines as T-118) |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-078, user line, status, handoff, lower baseline |

None of these files is changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Not in this package
Calibration "corners only", big channel numbers, `PlayerGuide.kt` (protected).

## Interpretations (tell the maintainer)
- The guide search hit row had a lighter grey on focus; it is now white with dark text.
- The stream label in the dual view is now a pill (was a 6 dp dark rectangle).
- The sidebar ink is `Tok.TextMid` (slightly lighter than the old grey).

## Risks
- Visible change (approved). No type check here; CI and Android Studio will show a compile error.
- `DS.Success` is added in T-118 and here with the same text; the merge should take it once.

## Device test steps
1. Guide: open the search (the guide search window): round 22 dp window with a thin line; move down the hits: the focused row is white with dark text, others faint.
2. Settings > General > Screen margin: red outer frame, white frame, green dots, text readable.
3. Multi view (2x2 or 3 tiles): focused tile has a white 4 dp frame with small corners; hint text grey.
4. Dual view: stream name in a glass pill at the top left; a failed stream shows a dark scrim with a light tip; the chosen "sound" tile keeps its coloured frame.
5. Sidebar (left, right, top): focus is a white row with dark text, active entry has the tinted surface; the darkening behind the expanded bar still shows.

## Test results
- Syntax check with kotlinc 2.0.21: see the session report.
- `.claude/scripts/ui-check.sh`: exit 0, baseline lowered.
- Not built, not device tested.
