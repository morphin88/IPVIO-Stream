# T-117 Design stage B, package 4: View settings previews

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-4-view-settings` (from `ui/redesign`). Depends on T-112, T-113. Approved by the maintainer (stage B approved as a whole; plan confirmed, including the white focus frame in the design preview).

## Goal
`ViewSettings.kt` and `DesignPreview.kt` consist almost only of small pictures of the app (mini screens, the design preview panel). Make the pictures show the new look and use tokens instead of raw colours and radii. Look only: no logic, no selection behaviour, no hover/preview logic, no text changed.

## Affected files
| File | Change |
|---|---|
| `DesignPreview.kt` | Panel `RadiusPanel` with `Tok.GlassStrong`; highlighted sample card with a 4 dp white frame (before: accent frame) and `RadiusCard`, progress as a 3 dp line without track (accent); "4K" as outline badge in the accent; "Play" and "My list" buttons as glass pills (accent only on the play icon); raw whites to `DS` overlays and alpha values |
| `ViewSettings.kt` | Mini screen `RadiusCard` on `Surf` with a hairline; tiles, banners and bars use `RadiusCard`, `DS.RadiusPillPercent` and `DS` overlays; the cinema and banner pictures fade from the bottom only (DESIGN.md 4.6); chosen category row in the mini list is white with dark ink |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-074, user line, status, handoff, lower baseline |

Not changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Not in this package (and why)
The real controls of the page (`ViewChip`/`ChoiceChip`, `Swatch`) live in `SettingsHub.kt`, which is locked. Their focus look follows in stage C, after the playlist branches are merged into `dev`.

## Interpretations (tell the maintainer)
- The design preview no longer shows the chosen accent as a focus frame (the app does not do that any more). The accent shows in the progress line, the 4K badge, the play icon, the dots and the "Highlight" line.
- The mini screen background is the theme surface (`Surf`) instead of a fixed dark blue, so it follows the chosen theme.
- The picture of the "Cards" tab detail card keeps its left-to-right shade (it is a card with text on top, not the billboard).

## Risks
- Visible change only in the pictures of the settings page. Nothing changes in the real app.
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Settings > Design and color: move over the colour choices. The preview panel shows a sample card with a white frame; the colour shows in the progress line, the "4K" outline, the play icon and the dots. "Play" and "My list" are both glass pills.
2. Same page: the panel has round corners and a thin line; with a choice highlighted its line takes the accent colour as before.
3. Settings > View > Cards, Sidebar, Grid, Start page, Categories: the mini TV has small corners and a thin line; tiles and bars have small corners.
4. View > Start page: in the mini pictures of the banner and of the cinema view the picture is free on top and fades only at the bottom.
5. View > Categories (list): the chosen row of the mini list is white with a dark bar.
6. Choosing a setting still changes the mini picture at once (hover) and OK still applies it; "Start live preview" still opens the real app.

## Test results
- Syntax check of `ViewSettings.kt` and `DesignPreview.kt` with kotlinc 2.0.21 (no Android classes): 37 errors before, 36 after (one fewer), no new error.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 325 → 292, raw radii 82 → 68 on this branch (baseline lowered).
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing (new B-074 below).
- `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no German word in added lines.
- Not built, not device tested. No JVM test (look only).
