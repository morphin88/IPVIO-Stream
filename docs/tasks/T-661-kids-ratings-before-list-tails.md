# T-661 Kids hub stays empty until every list is loaded

## Problem
The Kids hub was switched on and showed "No kids titles in this playlist", although the playlist has many family and animation
titles. Settings showed the lists still loading and no line about age ratings.

## Cause
`SmartCatFetch.restart` asked the age ratings only after `run` had loaded every page of every list (up to 2,950 requests, with
pauses during playback and key presses). Without a rating no title is in the hub. Seen on an Android TV 11 with release 1.6:
118 of 118 lists with their first pages, the loading still running, no age rating asked. A few minutes later the line
about age ratings appeared (several thousand to ask) and the hub filled: the lists were what it had waited for.

## Change
- `SmartCatLogic.next(..., beforeAges)`: ends after the first round of every list and the complete "adult animation" list.
  That list stays complete before the first rating, as before, so it keeps blocking the same titles.
- `SmartCatFetch.restart`: with the Kids hub on, that part, then the age ratings, then the remaining list pages. With the hub
  off, as before. The number of requests is the same.

## Risks
- Visible effect (CLAUDE.md section 6, needs the maintainer's approval): with the Kids hub on, pages 6 to 25 of the smart
  collections arrive after the age ratings instead of before them.
- Not changed: the empty page says "No kids titles in this playlist" also while ratings are still to come.

## Test results
- `testDebugUnitTest`: 4,843 tests, 0 failed, 3 skipped; `assembleDebug` succeeded. The change is not device tested.

## Status
Done in code. Device test open.
