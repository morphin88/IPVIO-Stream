# T-116 Design stage B, package 3: Sport

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-3-sport` (from `ui/redesign`). Depends on T-112, T-113. Approved by the maintainer (stage B approved as a whole; plan confirmed: sports alert at the bottom, centred, strictly as in DESIGN.md 4.4).

## Goal
Move the Sports Hub files to the design tokens (DESIGN.md 2 to 4). Look only: no text, logic, focus order, focus requester, key handling or alert trigger changed.

## Affected files
| File | Change |
|---|---|
| `SportTab.kt` | Game, sport and channel cards: `RadiusCard`, hairline at rest, 4 dp white focus frame (`drawnBorder`), no brighter focus surface; sport list rows `RadiusField`, white focus, chosen sport keeps its accent line; correction rows white with dark ink; LIVE as outline badge; show progress 3 dp line without track; dialog `RadiusPanel` with hairline |
| `SportUi.kt` | `HubCardBox` with white frame and no shadow; `FRow` lighter surface without accent frame, `RadiusField`; match status LIVE outline, other status badges `RadiusBadge`; striped standings rows; card marks `RadiusBadge`; info panel `RadiusCard` |
| `SportTable.kt` | Table dialog `RadiusPanel`; close button a glass pill, white on focus; striped rows (new parameter `stripe` of `TRow`, the call order is unchanged) |
| `SportAlerts.kt` | Game alert: glass pill at the bottom, centred (before: box at the top right with an accent frame); mini score: glass pill in the corner chosen by the user (setting unchanged); score overlay settings window `RadiusPanel` glass |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-073, user line, status, handoff, lower baseline |

None of the four files is changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Interpretations and open points (tell the maintainer)
- **`FRow` is not white yet.** DESIGN.md 4.1 wants white rows with dark ink. The row contents set their own colours (also in `SportLeague.kt`, `SportMatch.kt`, `SportWatch.kt`, which are not in this package), so a white row would show white text on white. `FRow` therefore keeps the lighter surface and only loses its accent frame. White rows need the content colours of all `FRow` users: separate step.
- The game alert moved from the top right to the bottom, centred. This is the only change of place and was decided by the maintainer.
- Striped rows are new (before: none). The stripe is `DS.Overlay1` on every second row.

## Risks
- Visible change in the whole Sports Hub (approved).
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Sports Hub: move through the game cards. The focused card has a 4 dp white frame and small corners, grows a little, no green frame, no shadow. A live game shows "LIVE" as a red outline.
2. Sport list on the left: the focused row is white with dark text; the chosen sport has a thin green line when not focused.
3. A league page with standings: every second row is slightly lighter; the focused row is a lighter surface without a green frame; team names stay readable.
4. Open a table (league table dialog): rounded corners, striped rows, "Close" is a glass pill and turns white with dark text on focus.
5. Long-press a game and choose "Fix channel": the rows turn white with dark text on focus.
6. Trigger a game alert (Settings > Sports Hub > test, or a real goal): it appears as a glass pill at the bottom, centred, with the title, the text and "OK: to the game". It takes no focus.
7. Score overlay (from the player or the Sports Hub): the mini score is a glass pill in the chosen corner; the settings window has round corners; the chosen options still work.

## Test results
- Syntax check of `SportTab.kt`, `SportTable.kt`, `SportUi.kt`, `SportAlerts.kt` with kotlinc 2.0.21 (no Android classes): 22 errors before, 24 after. The two new ones are `i % 2` in lambdas of `itemsIndexed`/`items` (the lazy list classes are missing here, so `i` has no type); they are not real errors.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 325 → 301, raw radii 82 → 78 on this branch (baseline lowered).
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing (new B-073 below).
- `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no German word in added lines.
- Not built, not device tested. No JVM test (look only).
