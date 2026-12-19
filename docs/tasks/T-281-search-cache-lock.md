# T-281 – Search index built outside the look-up lock (ANR 09)

## Goal

ANR 09 shows `SearchCache.get` under `SearchScreen`. Checked in the code: yes, `SearchCache.build` and `SearchCache.suggest` were `@Synchronized` on the same object as `get`, and both built inside the lock (the live-only filter, `SearchIndex(t)` over the whole list, `WordSuggest(all)`). `SearchScreen` calls `get` while composing (`produceState(SearchCache.get(all), all)`), and `MainActivity` builds the index in the background at start-up. Opening Search while that build runs made the main thread wait for it. This matches the stack; the cause is confirmed in the code, not on a device.

## Changes

- `SearchScreen.kt`, `SearchCache`: the index, the live-only list (database mode) and the word suggestions are kept in `LastResults` (`ScreenCacheLogic.kt`, already tested: it builds outside its lock and locks only the look-up and the store). `get` only looks up and never waits. Builds run one at a time under a separate `buildLock` that `get` never takes, so two indexes of a very large list are never built at once (memory).
- Test: `SearchCacheLockTest.kt` (the same pattern with a slow build over 60,000 channels).

## Not changed

`SearchIndex`, `WordSuggest`, the search itself, the start-up prewarm in `MainActivity`, `SearchScreen` composition.

## Acceptance criteria

1. `SearchCache.get` holds no lock during a build (code; JVM test of the pattern).
2. Two callers that build at the same time build once and share the index (JVM test of the pattern).
3. Search results unchanged.

## Risks

- `clear()` no longer waits for a running build: a build that finishes right after a clear stores its index again (it is replaced with the next list). Before, `clear` waited for the build and then cleared. Effect: memory of one index kept a little longer in that rare case.
- `SearchCache` itself is not JVM-tested (it reads `PlaylistStore.dbKey`, Compose state); the test covers the pattern it uses.

## Documentation

B-286 (marker, step), `docs/TESTING.md` T111, CHANGELOG, WORK_STATE.

## Test results

- `SearchCacheLockTest` 2/2 and `ScreenCacheLogicTest` 6/6 with kotlinc 2.0.21 and JUnit 4.13.2.
- CI and checks: see WORK_STATE. Device: not tested.

## Status

Done in code, not device tested.
