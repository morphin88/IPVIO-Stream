# T-119 Design stage B, package 6: Playlist and import

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-6-playlist-import` (from `ui/redesign`). Depends on T-112, T-113. Approved by the maintainer (stage B approved as a whole; plan confirmed: layout stays, the connecting line between the steps is drawn).

## Goal
Move `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt` and `ListImportUi.kt` to the design tokens. Look only: no text, logic, focus order, focus requester, key handling, loading or QR code changed. The buttons and fields on these screens are already the shared components and took the stage A look.

## Affected files
| File | Change |
|---|---|
| `AddPlaylistScreen.kt` | Page background: vignette on the theme colour instead of a radial gradient tinted with the accent (DESIGN.md 4.6); the "Important to know" box: accent stripe on the left, no surface or frame (DESIGN.md 4.3); phone card `RadiusPanel` with hairline, inner fields `RadiusField`; QR focus frame 4 dp white; big QR scrim as black alpha; steps: outline numbers joined by a thin line (DESIGN.md 4.3), the rows between the steps are indented to the step text; warning colour `DS.Gold` |
| `PlaylistEditDialog.kt` | Dialog `RadiusPanel` with hairline; error text `DS.Danger` |
| `ListImportUi.kt` | Info boxes `RadiusCard` on `DS.Overlay1`; warning text `DS.Gold` |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-076, user line, status, handoff, lower baseline |

None of the three files is changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>` for `feature/T-108-playlist-database`, `feature/T-109-playlist-setup-choice`, `feature/T-111-start-snapshot-crash`, `claude/happy-galileo-45cmou`).

## Not in this package (and why)
Phone pairing layout "QR on the left, steps on the right" (DESIGN.md 4.6): today the steps are above and a small QR sits next to the address. Turning it touches the focus order (the QR is a focus target) and the small-screen layout. Own task.

## Interpretations (tell the maintainer)
- The line between the steps is drawn behind the block (`drawBehind`) from the first to about the last number. Its end is an estimate (48 dp above the end of the block). Look at it on a real screen.
- The rows between the steps (address and QR, code) are indented by 40 dp to the text of the steps so the line has a free gutter. On a very small screen the address can wrap earlier.
- The error text of the playlist edit dialog changes from a light red to the standard error red.

## Risks
- Visible change on the first-start screen and the edit dialog (approved).
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Add playlist screen (first start or Settings > Playlists > add): the background is the theme colour with slightly darker edges, no green glow. The "Important to know" box has a green stripe on the left and no box.
2. Phone card on the right: steps 1 to 4 are outline circles with a thin line between them; the address box and the code box line up with the step texts; the QR code can still be focused and the focus frame is white and 4 dp thick; OK opens the big QR on a dark background.
3. With no WLAN: the warning text is gold.
4. Edit a playlist (Settings > Playlists > Edit): round corners and a thin line; an invalid address shows a red message.
5. Settings > Import: the info boxes have small corners; the WLAN warning is gold.
6. Add a playlist as before (link, Xtream, Stalker): fields, buttons and loading still work.

## Test results
- Syntax check of `AddPlaylistScreen.kt`, `PlaylistEditDialog.kt`, `ListImportUi.kt` with kotlinc 2.0.21 (no Android classes): 18 errors before and 18 after, the same list, no new error.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 325 → 316, raw radii 82 → 81 on this branch (baseline lowered).
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing (new B-076 below).
- `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no German word in added lines; two `KEY` lines (existing UI texts, translation keys, text unchanged).
- Not built, not device tested. No JVM test (look only).
