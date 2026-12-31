# T-739 Discover results: rating row

## Goal
The two buttons that say "good" or "not good" are the main buttons of the Discover results (request of the maintainer, December 2026).

## Affected files
`DiscoverScreen.kt`, `DiscoverScreenLogic.kt`, `DiscoverFlowLogic.kt`, `DiscoverFlow.kt` (welcome marks), `AppIcons.kt` (thumb icons), `DictT275.kt`.

## Acceptance criteria
- Row 1: "Like", "Dislike", large, icon and text. Row 2: "Play", "More info", "Trailer", "My list", "Next".
- The actions behind the buttons, stored data and keys are unchanged.
- Posters and their names stay fully on the TV screen.

## Risks
- Height of the results was calculated, not seen: a long title, large text or a phone may need another look.

## Documentation
CHANGELOG, B-1151, DESIGN.md section 7, FEATURES.md, TESTING T739, WEBSITE.md.

## Device steps
1. TV: open Discover and get results. Two rows; posters and years fully visible. Repeat with large text.
2. Cursor starts on "Play". Up: rating row; only the button with the cursor looks filled. Left, Right, Down, to the posters and back.
3. "Like": similar titles, cursor stays. "Dislike": next title, cursor stays; the title is listed under "Dislike" in "Discover profile".
4. All three focus looks; Arabic or Hebrew; phone upright and landscape.

## Test results
See `WORK_STATE.md`. Not device tested.

## Status
Implemented, waiting for the device test.
