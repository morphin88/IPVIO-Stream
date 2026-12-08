# T-120 Design stage B, package 7a: Dialogs and messages

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-7a-dialogs` (from `ui/redesign`). Depends on T-112, T-113. Approved by the maintainer (stage B approved as a whole; package 7 split into 7a and 7b, 7a first; the phone edit address uses the second accent colour).

## Goal
Move the dialogs, info boxes and the language window to the design tokens. Look only: no text, logic, focus order, focus requester or key handling changed.

## Affected files
| File | Change |
|---|---|
| `UpdatePrompt.kt`, `WhatsNew.kt` | Window `RadiusPanel` with hairline; scrim as black alpha |
| `PhoneEdit.kt` | Window `RadiusPanel` with hairline; address in `Accent2`; error text `DS.Danger` |
| `RemoteUi.kt` | Card `RadiusPanel` on `Tok.GlassStrong` with hairline; scrim as black alpha; warnings `DS.Gold` |
| `LoadingOverlay.kt` | Slow-load hint `RadiusPanel` with hairline; reload box `RadiusCard` on `DS.Overlay1`; language rows: white focus with dark ink (name, count, code follow), chosen language keeps its accent surface and line, `RadiusField`, check box `RadiusBadge`; progress bars use `RadiusPillPercent` |
| `DriveUi.kt`, `VpnSettings.kt`, `TransferUi.kt`, `LiveSettingsUi.kt` | Info boxes `RadiusCard` on `DS.Overlay1`; warnings `DS.Gold`; error `DS.Danger`; transfer QR `RadiusCard` |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-077, user line, status, handoff, lower baseline |

None of these files is changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Not in this package
Loading screen counters and the update prompt "news" layout: own tasks. Package 7b (GuideSearch, FitCalibration, MultiView, DualView, Sidebar) follows as T-121.

## Interpretations (tell the maintainer)
- The language row focus used an accent frame before; it is now a white row. A chosen language keeps its accent surface when not focused.
- Warning colour changes from orange to the gold of the design; the light red errors become the standard error red.

## Risks
- Visible change in dialogs (approved).
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Start with a new update available: the update window has round corners (22 dp) and a thin line.
2. Settings > "What's new" (or after an update): same window look.
3. First load of a playlist with several languages: language rows; the focused row is white with dark text, the chosen ones keep the green surface; the progress line is thin.
4. Settings > Playlists > Reload: the box is a small-cornered panel.
5. Phone remote screen, Settings > VPN, Transfer, Drive, live settings: info boxes small-cornered, warnings gold, a running recording shows the red error colour.
6. Phone edit window: address in the second accent colour, error text red.

## Test results
- Syntax check with kotlinc 2.0.21: see the report of the session (no new error expected, no type check possible).
- `.claude/scripts/ui-check.sh`: exit 0, baseline lowered.
- Not built, not device tested.
