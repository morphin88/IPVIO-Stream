# T-636 The first trailer holds the screen

## Goal
Moving through Home on a Shield stopped for 0.2 to 0.9 s after the cursor had rested on a title. Measured cause: the trailer's first
`WebView` starts the browser engine on the main thread, so the next key waits.

## Changes
| File | Reason |
|---|---|
| `TrailerWarmLogic.kt`, `TrailerWarm.kt` (new) | Starts the engine once per process at a quiet moment: its code in the background, then one `WebView` that is never shown and loads nothing |
| `MainActivity.kt` | Starts it |
| `TrailerPreview.kt` | An automatic trailer waits until no key was pressed for one second |

## Not changed
Settings, stored data, the trailer page, trailers started by a button, playback. No new dependency.

## Tried and dropped
Showing a small empty page, or one with moving content and a video, before the first trailer: no reliable gain.

## Risks
- The engine's own process (about 68 MB on the Shield) exists from the start instead of from the first trailer. So it is left out on weak
  devices, without a TMDB key and with both trailer switches off.
- A key in the moment of the preparation waits about 50 ms.

## Acceptance criteria
The test steps of B-971 pass.

## Documentation
CHANGELOG, B-971, TESTING T521.

## Test results (25 December 2026)
Shield (Android 11, real playlist, optimized build), same keys in every run, freezes over 100 ms when the first trailer starts:

| Build | Creating the web player | First picture of YouTube's player |
|---|---|---|
| before, run 1 | 801 ms (one freeze, not separable) | |
| before, run 2 | 199 ms | 337 ms |
| after, run 1 | none (41 ms at a quiet moment) | 339 ms |
| after, run 2 | none (49 ms at a quiet moment) | 105 ms |

- App memory on Home, one reading each: 275 MB before, 263 MB after (no increase seen).
- `testDebugUnitTest assembleDebug lintDebug`: 4,741 tests, 0 failed in the first full run; debug build ok; lint 17 errors, all existing.
- Later runs on the same computer: 1 failed, `LiveMergeLogicTest.theRaceLosesChangesWithoutTheComparison`. It fails there in the same way
  without this change (3 of 3 runs): it needs a race between threads to happen by chance.
- behaviour, ui, focus and untranslated checks: no finding.
- Not tested: phone, Fire TV, the "Trailer" button, a device without a TMDB key.

## Open
The first picture of YouTube's player can still hold the screen for about 0.3 s, once per start.

## Status
Done in code on branch `fix/trailer-freeze`.
