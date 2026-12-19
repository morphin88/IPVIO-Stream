# T-285e – Stored trending list and a steady big picture

## Goal

The big picture and the "Top 10 today" row no longer wait for TMDB's trending list at every start (six requests, kept in
memory only), and the big picture no longer disappears or switches to another title when its candidate list changes during
the start. Approved by the maintainer ("store trending and keep the picture").

## Changes

- `TrendingLogic.kt` (new, pure): file format, 7-day limit, 6 h refresh age, which shown big-picture titles are kept.
- `Trending.kt`: `loadStored` (synchronised; reads `trending_v1.txt`), `known`, `claimRefresh` (once per process),
  `refresh` (writes the file, never changes the list in memory), `fetch` stores the file only when all six pages answered.
- `MainActivity.kt`: the launch thread reads the trending file first at normal priority, then the cover index at low priority.
- `HomeScreen.kt`: the trend state starts with the stored list; background refresh 15 s after start, not while the player is
  open, in a calm moment. Big picture: keeps its titles (same tab, all still candidates) and appends missing ones; otherwise
  the old titles stay until the first new one is found; two lookup passes (stored covers first, then file or network).
- `app/src/test/.../TrendingLogicTest.kt`: 8 tests.

## Not changed

Playlist sources, player, EPG, preference names and keys, existing files and formats, backup, phone-remote routes, UI strings.

## Acceptance criteria

1. Second and later cold starts: trending titles available before the cached home rows.
2. The big picture does not switch titles or vanish during the start (only the slideshow moves on).
3. A stored list older than 7 days is not used; one background fetch per start when older than 6 hours, not during playback.
4. No crash in 10 cold starts.

## Risks

- "Top 10 today" can show a list up to 7 days old (TMDB's list is weekly).
- The big picture keeps its titles for the session: new trending titles reach it at the next start.

## Documentation

`CHANGELOG.md`, `docs/ARCHITECTURE.md` (file list), `docs/BEHAVIOUR-REGISTER.md` (B-291), `docs/TESTING.md` (T116), this file.

## Test results

- Gradle `testDebugUnitTest`: 1821 tests, 0 failures (`TrendingLogicTest` 8/8). `assembleDebug` OK.
- Review: two reviewers (correctness/threads; flow/timing), then an agreement round. All 8 agreed fixes applied: short
  slideshows are filled up instead of kept short; same-tab check; synchronised file read (no second equal set that would
  rebuild the rows); the background fetch never changes the running list and runs once per start, not during playback;
  stored only when all six requests answered; 7-day limit; old titles stay until the first new one is found.
- Smart TV Pro (Android 14, 14,124 entries), release-like build, 12 cold starts with temporary timing logs:

  | Since app start | Before (T-285d) | After |
  |---|---|---|
  | Trending titles | 1.84–2.03 s (network) | 0.83–0.98 s (stored); first start without file 2.35 s |
  | First big picture | 1.86–2.07 s | 1.84–2.07 s |
  | Big picture changes during start | switched once in a screenshot | one set per start, no switch (log and screenshots at 1.9, 2.5, 4 and 7 s) |

  No crash. The big picture is **not** faster: the log shows its lookup starts only about 0.4 s after the cached rows are
  drawn (the screen is busy drawing them and taking the full list) and then takes 25 ms. Trending was not what it waited for.
- Not device tested: tab switching, no TMDB key, the 6 h refresh and the 7-day limit on the device, playback during the
  refresh, Fire TV.

## Status

Implemented, device tested on one TV. Not committed.
