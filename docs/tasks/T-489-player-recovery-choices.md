# T-489 – Ways out when the player is stuck for good

## Goal
A playback that cannot go on by itself says so and offers what to do next.

## Cause
- The stall watchdog reconnects a movie twice and then does nothing more: the loading circle, or the text of the last retry, stays for ever.
- Final errors only said "Go back with the Back key."
- When a Stalker portal gave no address for a channel, the player kept playing the channel before under the new name.

## Changes
- `app/src/main/java/com/ipvio/stream/PlayerRecoveryLogic.kt` (new, no Android): next step for a stall, buttons, start position, key rule.
- `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`: state "stuck", focus, "Try again"; the stream before stops when there is no address.
- `app/src/main/java/com/ipvio/stream/PlayerOverlays.kt`: the buttons in the message box.
- `app/src/main/java/com/ipvio/stream/DictT489.kt`, `Lang.kt`: two new texts in all languages (not checked by native speakers).

## Not changed
Number and timing of the automatic retries, the unlimited reconnects of live channels, automatic source change, Boomer mode.

## Acceptance criteria
1. A movie that stalls for good shows the buttons after the last retry; "Try again" goes on at the same place.
2. A dead channel shows the buttons; Back leaves.
3. A channel without an address is silent.

## Risks
Player core. On a live channel with an error, OK now presses the focused button instead of opening the bar.

## Documentation
`CHANGELOG.md`, B-637 in `docs/BEHAVIOUR-REGISTER.md`; the marker of "Automatic retries" follows the changed line.

## Test results
- Unit tests: 3,744 run, 0 failed (`PlayerRecoveryLogicTest`).
- Emulator (Android TV, mock provider): criteria 1 to 3 fail in `dev` and pass here.
- Not run: "Other source", "Previous channel", the keys at the ends of the row, a real provider, a real TV.

## Status
Needs maintainer approval (player core, visible change). Done in code.
