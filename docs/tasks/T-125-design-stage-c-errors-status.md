# T-125 Design stage C, package 4: Error states and status colours

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-3-errors-status` (from `ui/stage-c-2-toasts-empty`). Depends on T-124. Approved by the maintainer ("tackle error states and status colours").

## Goal
DESIGN.md 2.1: error `#FF4D4F`, warning `#FFB020`, success `#22C55E`, the same in every theme. DESIGN.md 4.5: error state = large text on the left.

## Affected files
| File | Change |
|---|---|
| `Ui.kt` | New tokens `DS.Error` (`#FF4D4F`) and `DS.Warning` (`#FFB020`) with KDoc. `DS.Danger` and `DS.Gold` are not changed (Gold stays for stars, 4K and ratings) |
| `Visuals.kt` | New `ErrorState`: warning icon and large title on the left, text below, optional action |
| `SportUi.kt` | `HubEmpty` with the warning icon (failed load, 4 call sites) uses `ErrorState`; status badge colours |
| 22 screens and dialogs | Failure text and icons `DS.Danger` to `DS.Error`; warning text and icons `DS.Gold` to `DS.Warning`; good states (list reachable, permission granted, address check ok, win) to `DS.Success` instead of the accent: `AddPlaylistScreen`, `BrowseScreen`, `Boomer`, `Components`, `DetailScreen`, `DownloadUi`, `FitCalibration`, `HomeParts`, `ListImportUi`, `LiveSettingsUi`, `LoadingOverlay`, `PhoneEdit`, `PlaylistEditDialog`, `RemoteUi`, `SectionPlaylistUi`, `SettingsExtra`, `SettingsHub`, `SportMatch`, `SportUi`, `SportWatch`, `TransferUi`, `VpnSettings` |

## Not in this package
- The grey error code of DESIGN.md 4.5: none of the error sites has a code to show (only "ESPN does not answer"), so none is invented. Own task when the load errors carry a code.
- Player error texts (protected player files) and `PlayerTheme.kt`.
- Per-user highlight colours stay as they are (Settings > View).

## Interpretations (tell the maintainer)
- Red cards, "live" badges, the rejected address and failed loads are errors; "Hidden", dead links, "no Wi-Fi" and the like are warnings; stars, 4K and ratings stay gold.
- The status colours do not follow the colour theme (as in DESIGN.md 2.1).

## Risks
- Visible colour change on messages (approved). No type check here; CI and Android Studio will show a compile error.

## Device test steps
1. Sports Hub with no network: "Could not load data" is large text on the left with a warning icon and the retry button.
2. Settings > Playlists with a wrong address: the failure line is bright red (`#FF4D4F`).
3. No Wi-Fi at Settings > Import or phone transfer: the hint is orange-yellow (`#FFB020`), not the old gold.
4. A movie with a dead link: the warning icon and the "disturbed" badge are orange-yellow; favourite stars and 4K stay gold.
5. Settings > Playlists: a reachable list shows a green status.

## Test results
- Syntax check with kotlinc 2.0.21: 239 messages before and after, no new error.
- `.claude/scripts/ui-check.sh`: exit 0.
- Not built, not device tested.
