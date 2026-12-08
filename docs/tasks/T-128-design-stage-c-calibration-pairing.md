# T-128 Design stage C, package 7: Calibration corners and phone pairing layout

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-6-numbers-calibration` (from `ui/redesign`). Depends on T-121, T-119. Approved by the maintainer (3 Dec 2026: "finish the complete UI adjustment yourself, all rounds in one").

## Goal
DESIGN.md 4.6: picture size calibration = corners only; phone pairing = QR code on the left, steps on the right.

## Affected files
| File | Change |
|---|---|
| `FitCalibration.kt` | The red outer edge and the white safe frame are drawn as four corner marks each (red 48 dp arms, white 72 dp arms) instead of full rectangles; the four green dots stay; keys, values and saving unchanged |
| `AddPlaylistScreen.kt` | Phone card: the QR code (150 dp, the card's only focus target, white 4 dp frame, OK = big QR) sits on the left, the four steps on the right. Texts, code, address and the big-QR dialog unchanged |

## Not in this package
- **Big channel numbers in simple mode:** the channel data (`Item`) has no channel number, only a title. A number would have to be invented (position in a row), so nothing was changed. Needs a decision which number to show (provider number from the playlist would have to be parsed in the playlist core).
- **Loading screen counters:** the playlist core (protected) does not publish live counts.

## Interpretations (tell the maintainer)
- The calibration text says "a white frame with four green dots". With corner marks the "frame" is its four corners; the text is a translation key and was not changed.
- The phone card is now wider in use: on a narrow screen (`compact`) the card is not shown, as before.

## Risks
- Visible change on both screens (approved). No type check here; CI and Android Studio will show a compile error. The syntax comparison shows 6 new messages in `FitCalibration.kt`, all "none of the candidates applicable" for `/` on values the compiler cannot type without the Android classes (same kind as the existing line 62).

## Device test steps
1. Settings > General > Screen margin: four red corner marks at the picture edge, four white corner marks with a green dot each; Left/Right/Up/Down moves the white corners inward/outward; OK saves; values are the same as before.
2. First start / Add playlist, right card "Easier with the phone": the QR code is on the left with a white frame on focus (OK = big QR), the steps 1 to 4 on the right with the line between the numbers. Scan the QR with a phone: the page opens; the code still works.

## Test results
- Syntax check with kotlinc 2.0.21: see Risks (benign messages only).
- `.claude/scripts/ui-check.sh`: exit 0.
- Not built, not device tested.
