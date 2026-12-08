# T-138 Player look: design tokens (step 1 done, rest needs decisions)

Status: steps 1 and 2 implemented on `integration/1.6` (5 Dec 2026), not built, not device tested. Maintainer decisions: see "Decisions" below.
Scope: player UI only (`Player*.kt`). Player logic, playback, EPG and IPTV core are not touched (CLAUDE.md section 5).

## Step 1 (done): exact matches only
Raw colours that are identical to an existing token (same ARGB value), so nothing looks different:
| Value | Token | Uses |
|---|---|---|
| `0x14FFFFFF` | `DS.Overlay1` | 1 (`PlayerLive.kt`) |
| `0x33FFFFFF` | `DS.Overlay3` | 2 (`PlayerLive.kt`) |
| `0x40FFFFFF` | `DS.GlassLine` | 2 (`PlayerControls.kt`, `PlayerGuide.kt`) |
Checks: `ui-check.sh` baseline lowered (player files now 86 colours / 14 radii in total, down from 91). Not compiled here.

## Step 2 (done): focus, tokens, pills
Maintainer decisions (5 Dec 2026): 1 white focus; 2 and 4 left to the assistant; 3 no preference; 5 follow the design rules.
- Focus border of player controls, archive rows, guide rows and guide blocks: white (`DS.FocusFill`) instead of the green accent (rule: focus is white, DESIGN.md section 1 and 3). A focused guide cell now has a grey overlay (`DS.Overlay3`) instead of a green tint.
- `PT.Live` (live red) = `DS.Error`. `PT.Ink` (dark text on white focus) = `DS.FocusInk`.
- `RoundedCornerShape(50)` (10 places, all round buttons and pills) = `RoundedCornerShape(DS.RadiusPillPercent)`. The same shape for round buttons; for boxes that are not square the ends may differ slightly (not measured).
- `RoundedCornerShape(6.dp)` = `DS.RadiusBadge` (same value).
- Left as they are: the translucent overlays (about 84 colours), the guide block palette (`BlockBase`, `BlockPast`, `BlockLine`, no token equals them), the progress and track colours. These need a palette decision if you want them changed.
- Not checked on a device: whether the white focus stays readable on bright video backgrounds.

## Test steps (maintainer)
1. Play a live channel: the focused control button has a white ring (not green). The LIVE badge is the error red.
2. Open the guide (EPG) during playback: the focused channel row and the focused programme block have a white border.
3. Open the archive list: the focused row has a white border.
4. Round buttons and pills keep their round shape.
5. Pause and resume: focus colour stays white.
