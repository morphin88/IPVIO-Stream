# T-118 Design stage B, package 5: Simple mode and downloads

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-5-boomer-downloads` (from `ui/redesign`). Depends on T-112, T-113. Approved by the maintainer (stage B approved as a whole; plan confirmed with both decisions below).

## Goal
Move `Boomer.kt` (simple mode) and `DownloadUi.kt` to the design tokens. Look only: no text, logic, focus order, focus requester or key handling changed.

## Maintainer decisions
1. The enlargement of a simple-mode tile on focus stays 1.06 (it is a user setting for people who see badly), not the central 1.04.
2. The simple-mode highlight colour (red, yellow, ...) stays the user's colour and is not turned white (accessibility setting, not a design choice).

## Affected files
| File | Change |
|---|---|
| `Boomer.kt` | Tile: card colour `Tok.Card`, corner `DS.RadiusPanel * k`, animation with `focusTween()`; screen and preview backgrounds `Bg`; texts `Tok.TextMid`, `Muted`; warning colour `DS.Gold`; player channel name as glass pill; selection list rows (`PickRow`): white focus with dark ink (text, check and plus follow), `RadiusPanel`, logo box `RadiusCard`. The user highlight (colour, thickness, inner line, enlargement) is untouched |
| `DownloadUi.kt` | Four dialogs `RadiusPanel` with hairline; episode picker rows: white focus with dark ink, chosen rows in green (`DS.Success`, `DS.SuccessSoft`) with a dark check mark, `RadiusField`, check box `RadiusCard` |
| `Ui.kt` | Only added tokens `DS.Success` (#22C55E, DESIGN.md 2.1) and `DS.SuccessSoft`, no existing token changed |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-075, user line, status, handoff, lower baseline |

Not changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Not in this package (and why)
- Big channel numbers with the name below (DESIGN.md 4.6, simple mode): changes the tile layout and needs a number per channel. Own task.
- Downloads as a ring that fills (DESIGN.md 4.5): today the button shows the text "Loading N %". Own task.
- `SelectRow` and other rows in `SettingsHub.kt`: locked, stage C.

## Interpretations (tell the maintainer)
- `Boomer.COLORS` (the highlight colour choices) are user choices, not design values; they stay the only raw colours in `Boomer.kt`.
- The tile card colour and the simple-mode backgrounds now follow the chosen theme (`Tok.Card`, `Bg`) instead of fixed dark values.
- The green of a chosen episode is a little stronger (#22C55E instead of #6BD39A).

## Risks
- Visible change in the picker lists and the episode dialog (approved). Simple-mode tiles keep their look; only the card colour changes.
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Settings > Simple mode: the preview with three sample tiles still shows the middle one highlighted in your colour, thickness and inner line; the preview panel has round corners.
2. Settings > Simple mode > choose channels: move through the list. The focused row is white with dark text, dark check or plus; other rows are plain.
3. Start simple mode: the tiles look as before (highlight colour, thickness, enlargement unchanged). Switch the enlargement off and on in the settings: it still grows by about 6 % when on.
4. Play a channel and switch: the channel name shows as a glass pill at the bottom for 3 seconds. A channel that does not play shows the dark message and returns to the tiles after 6 seconds.
5. A series with several episodes: open the download dialog for episodes. The focused row is white with dark text; a chosen row shows a green box with a dark check mark and green text; a chosen and focused row shows dark text.
6. The other download dialogs ("Understood", variant choice): round corners (22) and a thin line.

## Test results
- Syntax check of `Boomer.kt`, `DownloadUi.kt`, `Ui.kt` with kotlinc 2.0.21 (no Android classes): 16 errors before and 16 after, the same list, no new error.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 325 → 305, raw radii 82 → 79 on this branch (baseline lowered).
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing (new B-075 below).
- `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no German word in added lines.
- Not built, not device tested. No JVM test (look only).
