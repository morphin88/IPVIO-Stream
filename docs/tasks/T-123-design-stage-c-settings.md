# T-123 Design stage C, package 2: Settings (toggle and select rows, chips, swatches, cards)

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-1-screens` (from `ui/redesign`). Depends on T-113. Approved by the maintainer ("do everything, also stage C"). `SettingsHub.kt` is also changed by the playlist branches: expect a merge conflict there.

## Goal
Move the shared settings controls and cards in `SettingsHub.kt` to DESIGN.md section 4: toggle row 22 dp, select row 6 dp, both white with dark ink on focus; chips and swatches with the white focus; settings tiles 6 dp. Look only: no text, logic, focus order or key handling changed.

## Affected files
| File | Change |
|---|---|
| `SettingsHub.kt` | `ToggleRow`: `RadiusPanel`, white fill and dark ink on focus (title, explanation, "An/Aus"), switch track follows; `SelectRow`: `RadiusCard`, white fill and dark ink, value and caret follow; `ChoiceChip`: pill, white focus; `Swatch`: 4 dp white focus border; `SettingsCard` tiles `RadiusCard`, 4 dp white frame on focus; page card `RadiusPanel`; log box white 4 dp focus; info boxes `Overlay1`, warnings `DS.Gold`, errors `DS.Danger`; dialog `RadiusPanel` with hairline |

## Not in this package
Per-screen contents of each settings page (they use these controls and follow automatically). Preview thumbnail sample colours stay (they are a sample picture).

## Risks
- Visible change on every settings page (approved). The old accent frame on a focused row is gone; focus is a white row.
- No type check here; a compile error is possible.

## Device test steps
1. Settings overview: tiles with small corners, the focused tile has a white 4 dp frame.
2. Any toggle row (Settings > General): at rest dark surface with 22 dp corners; focused = white with dark text and a readable switch. OK still toggles.
3. Any select row: at rest plain surface with 6 dp corners; focused = white with dark text and value; OK opens the list.
4. Choice chips (Settings > View): white pill on focus, chosen one lighter with a check mark. Colour swatches: white 4 dp border on focus.
5. Settings > Diagnostics log: white 4 dp frame when focused.

## Test results
- Syntax check with kotlinc 2.0.21: 155 messages before and after (together with T-122), no new error.
- `.claude/scripts/ui-check.sh`: exit 0, baseline lowered.
- Not built, not device tested.
