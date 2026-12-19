# T-285d – Start-up timing lines and the stored covers read at launch

## Goal

Steps 1–2 of the agreed start-up plan (after T-285c): measure the start-up steps, and have the stored covers, backdrops and
ratings (the TMDB index `meta3/_slim.idx`) in memory before the cached home rows are drawn, so the cards no longer wait for
them and the big picture does not look up titles one file at a time.

## Changes

- `SpeedLog.kt`: `sinceStart` writes a timing line counted from the start of the app process (Settings > Diagnostics > Log).
- `Meta.kt`: `loadIndexLocked` logs how long the index read took and when it was ready.
- `MainActivity.kt`: `onCreate` starts the index read on a low-priority thread "meta-index" next to the list read. The objects
  with screen state that the read touches (`MetaRepo.indexReady`, `Classifier.version`, `Diag.history`) are created on the
  main thread first. The existing read in the first screen stays; it waits for this one and then does nothing.
- `HomeScreen.kt`: the big picture looks up its titles in the stored index first (only titles with a backdrop); the first
  picture still reads its full entry so its description shows with it. Timing lines for the trending titles and the first
  big picture (once per process).
- `Nav.kt`: two flags in `HomeFlags` so each timing line is written once per process.

## Not changed

Playlist sources, player, EPG, preference names and keys, file names and formats (the index file is read as before),
phone-remote routes, UI strings.

## Acceptance criteria

1. The index is ready before the cached home rows are drawn on the test TV.
2. Cards in the cached rows have their info at their first frame (no 250 ms wait and file read).
3. No crash in 10 cold starts; no change in what the home page shows.
4. Timing lines appear in Settings > Diagnostics > Log.

## Risks

- One more thread at start: the first frame (the skeleton) can come later on weak TVs. Measured: about +110 ms on the test TV.
- Screen state touched by a background thread during the first frame: avoided by creating it on the main thread first
  (review finding).
- The big picture uses the stored index even without a TMDB key (cards already did).

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-290), `docs/TESTING.md` (T115), this file.

## Test results

- Gradle `testDebugUnitTest`: 1813 tests, 0 failures, 0 errors. `assembleDebug` OK. `behaviour-check.sh`, `ui-check.sh`,
  `protected-check.sh`: no finding. `english-check.sh`: only the German UI keys in code strings (allowed).
- No JVM test: the change is the start order of a thread and a lookup order on screen (device-only); the pure parts did not change.
- Code review (separate reviewer): 1 medium (`Classifier` state could be created on the reading thread during the first
  frame), 2 low (thread priority; the first big picture's description came 700 ms later). All three fixed.
- Smart TV Pro (Android 14, 14,124 entries, 9,450 stored covers), release-like build, 5 cold starts before and 5 after,
  times since the app process started:

  | | Before | After |
  |---|---|---|
  | Stored covers ready | 1.73–1.85 s | 1.08–1.30 s (read takes 0.9–1.1 s) |
  | Cached rows: first card has its info | no, waits 250 ms + file read | yes, at its first frame |
  | Trending titles (network) | 1.87–2.06 s | 1.84–2.03 s |
  | First big picture | 1.87–2.08 s | 1.86–2.07 s |
  | First frame (`am start -W`) | 823–990 ms | 941–1122 ms |

  No crash. The big picture is not faster: it is found about 20 ms after the trending titles arrive from TMDB, so the
  trending request is what it waits for (finding for the next step). Poster images still fade in after the rows (image decode).
- Not device tested: Fire TV, a weak device, a fresh install without an index file, the profile picker start.

## Status

Implemented, device tested on one TV. Not committed.
