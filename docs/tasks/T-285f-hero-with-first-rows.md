# T-285f – Big picture in the same frame as the first home rows

## Goal

At a cold start the big picture appeared about 0.4–0.6 s after the cached home rows and pushed them down. It should be drawn
in the same frame as the rows. Follow-up of T-285e; approved by the maintainer ("Yes, try it").

## Cause (measured)

The big-picture lookup did start while the cached rows were shown (48 candidates, cover index ready), but it first read the
full entry of the first title (a suspending file read) before showing anything. The full list arrived during that read and
cancelled the lookup, so the picture was only found by the next run, after the busy phase of taking in the full list.

## Changes

- `TrendingLogic.kt`: `quickPick` (pure): the first titles (up to 6) for which a check is true.
- `HomeScreen.kt`:
  - `heroSeed`: while the big picture's list is empty, the titles the stored cover index has a backdrop for are picked
    during composition (memory only) and drawn (`heroItems`). The header, the hero item and the hint use `heroItems`.
  - The lookup's first pass no longer suspends; the full-entry read of the first title (T-285d, description) moves after it.
- `app/src/test/.../TrendingLogicTest.kt`: 3 tests.

## Not changed

Playlist sources, player, EPG, preference names and keys, files and formats, backup, phone-remote routes, UI strings. The
focus effect at start-up still keys on the lookup's list (plan step 3 covers focus).

## Acceptance criteria

1. At a cold start with stored covers, the big picture is in the same frame as the cached rows.
2. The picture does not change title when the lookup ends or the full list arrives.
3. Without stored covers the page behaves as before (the picture comes with the lookup).
4. No crash in 6 cold starts.

## Risks

- The description may follow the picture by about 0.1 s (the full entry is read after the first pass). Seen on the TV.
- The pick reads the cover index on the main thread during composition: at most 48 memory lookups per change of candidates.

## Documentation

CHANGELOG (T-285f), BEHAVIOUR-REGISTER B-292, TESTING T117.

## Test results

- Gradle `testDebugUnitTest assembleDebug`: 1824 tests, 0 failures, 0 errors; build OK (13 Dec 2026).
- Smart TV Pro (192.168.68.125, Main profile, TMDB on), temporary timing-log build, 6 cold starts:
  - big picture drawn 1234–1312 ms after app start, 18–23 ms before the first poster is composed (before: 1.84–2.07 s);
  - the same six titles (first Garfield) in every run; the lookup took the same titles, no switch;
  - first frame (`am start -W`) 929–971 ms (unchanged range).
- Screenshots: 1.5 s skeleton; 1.7 s cached rows with the big picture (title, rating, buttons; backdrop fading in);
  1.8 s description shown; 2.2 s and 5 s full page, same title.
- Not tested: tabs, no stored covers, no TMDB key, Fire TV or a weak device.

## Status

Done, not committed.
