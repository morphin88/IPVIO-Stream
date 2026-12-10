# T-220 – Banner text readable on bright pictures

## Goal
The maintainer (10 Dec 2026, screenshot of "Permafrost"): on bright banner pictures the description is hard to read on the home screen and the other start pages. Add something that looks good and keeps the text readable.

## Changes
- `app/src/main/java/com/ipvio/stream/BillboardLogic.kt`: `READ_SHADE`, the stops of the shade (position across the width, opacity of the theme background).
- `app/src/main/java/com/ipvio/stream/Billboard.kt` (`BillboardBackdrop`): parameter `readShade`; a horizontal gradient from the left in `Bg` with those stops, faded out with the calm trailer like the text.
- `app/src/main/java/com/ipvio/stream/HomeScreen.kt`: the home and tab banners pass `readShade = true`. The search screen does not (it has its own darkening).
- Test: `BillboardLogicTest` (2 cases).

## Design decision
A gradient in the theme background colour instead of black, a box or a text shadow: it reads like the page running into the picture (the same idea as the page vignette in DESIGN.md 4.6), adds no surface, no glow and no shadow (DESIGN.md 1 and 3), costs one gradient draw (fine on weak devices), and leaves the right part of the picture free. Contrast of the description (`Tok.TextMid`) on a white picture under the shade: about 4.9:1 at the middle of the screen, about 3.3:1 at the end of the longest lines. DESIGN.md 4.6 changed from "fade from the bottom only" by this request.

## Not changed
SharedPreferences, stored files, backup keys, manifest, phone routes, UI strings, player and IPTV core; the bottom fade and the calm trailer behaviour.

## Acceptance criteria
1. Bright banner pictures: title, meta line and description are readable.
2. The right part of the picture stays free.
3. The shade fades out with the calm trailer.
4. `ui-check.sh`: no new raw colour.

## Risks
Dark pictures get a little darker at the left (intended). Visible change for every user.

## Documentation
`docs/DESIGN.md` 4.6, register B-219, TESTING T48, CHANGELOG.

## Test results
- `BillboardLogicTest` 21/21 passed with kotlinc 2.0.21 (no Gradle).
- Browser mock with a bright picture: text readable with the shade, not without it.
- behaviour-check, ui-check: see WORK_STATE. Gradle build / CI: on the pull request. Device test: not run.

## Status
Implemented on request (maintainer, 10 Dec 2026). Not device tested.
