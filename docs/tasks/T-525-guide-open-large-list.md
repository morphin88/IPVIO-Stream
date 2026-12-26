# T-525 – TV guide: open without heavy work on the main thread

## Goal
The guide of the player opens faster with large playlists. Same content, same order, same start channel.

## Cause (performance audit, checked on `dev`)
`PlayerGuide.kt` sorted all row numbers by their distance to the current channel to take 80 of them (up to about 56,000 entries, on
the main thread), searched the running channel again on every recomposition, and built all categories while composing. The preload
asked for 80 channels, 8 at a time.

## Changes
- `GuideWindowLogic.nearestFirst`: the same order with two pointers, no sorting.
- The position of the running channel is remembered.
- The categories behind the first one or two are built in the background once a channel plays and no key is pressed for a
  moment, at background priority (`GuideCats`, per list object,
  favorites, own lists and category order), so the guide has them in its first frame. `PlayerScreen.kt` has one added line.
  Only if they are not ready yet do the first one or two stand alone for a moment; the guide then builds them at normal
  priority. The player's filtered channel list is kept (`PlayerOverlayLists`), so this is done once, not at every channel.
- Preload: the same 80 nearest channels as before; twice the rows on screen first, 8 at a time, the rest 3 at a time.

## Not changed
Look, keys, category content and order, program loading of the visible rows.

## Risks
- Opened within a few seconds after a channel starts (the first time for a list), the categories can follow a moment after the guide.
- Channels far from the start position are loaded ahead a little later than before (3 at a time instead of 8).

## Documentation
`CHANGELOG.md`, B-794.

## Test results
- Gradle `testDebugUnitTest assembleDebug`: 3,745 tests, 0 failed, 2 skipped; debug build ok.
- behaviour, ui, focus, protected, english and untranslated checks clean.
- Not run: device; no time was measured.

## Device measurement
Source: `SUMMARY-short.txt` in `docs/quality/fire-tv-gpu-sweep-2026-12-23-2114` (one run, Fire TV AFTKM, Android 11, against `dev`). TV guide: frame p95 28 ms in both builds. Screenshots of the guide showed no difference in
design. Zapping is not comparable (different frame counts).

## Status
Done in code. Frame times measured once on a Fire TV stick (above); the steps of B-794 were not all gone through.
