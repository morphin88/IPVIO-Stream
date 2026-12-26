# T-505: Area buttons of the phone remote are not cut off

Status: built, checked in a browser, **not device tested**.

## Goal

"TV guide" and "Sports Hub" (and their translations) are readable on narrow phones (open point of T-382).

## Affected files

- `RemoteLogic.kt` (CSS of `.qn` only; no route or parameter changed)

## Acceptance criteria

- No cut button name in any of the 16 languages on a 320 px wide screen.

## Risks

- The button block is one row taller, so the arrow pad stands a little lower.

## Test results

- `testDebugUnitTest`: 3710 tests, 0 failures, 2 skipped; `assembleDebug` passed (in a copy that uses a Maven mirror).
- Chromium, 320 and 390 px, 16 languages, mock TV: no cut name, no sideways scrolling.

## Device test steps

1. Open the phone page, tab "Remote": all five names are complete. 2. Each button opens its area on the TV.
