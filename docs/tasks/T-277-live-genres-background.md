# T-277 – Live TV genre rows and quality bundles in the background (ANR 01, 08, 10)

## Goal

Live TV must not freeze with a very large playlist (Fire TV, 56,632 channels, "Load everything"). ANR 01, 08 and 10 show `LiveGenre.matches` (through `SportLogic.isSportChannel`) under `LiveGenre.split` under `LiveTab`: the genre pass, patterns over every channel, ran on the main thread while composing (`remember(IdentityKey(live)) { LiveGenre.split(live) }`). The quality bundling (`LiveBundleLogic.bundle(rawList)`) also ran while composing, and it held its lock for the whole pass, so a small bundle on the main thread could wait for the pass over all channels that Home prepares in the background.

Approach taken from PR #257 (not the PR itself): `produceState` on `Dispatchers.Default`, keyed by the list identity, the result tagged with the list it was made from.

## Changes

- `LiveGenre.kt`: `split` runs one pass per list at a time under its own lock and keeps the cache lock only for the look-up and the store; new `cached(live)` (look-up only, safe while composing). Same three-entry cache as before.
- `LiveBundle.kt`: same split of locks for `bundle`; new `cached(items)` and `CACHE_MIN` (300, the former size limit of the cache). Lists up to 300 channels are bundled without any lock, as they were never cached.
- `LiveTab.kt`: genres through `produceState` in the background; until the result of the current list is there, no genre rows (first visit) – a result of another list is never shown. Bundles: a list up to 300 channels is bundled at once as before; a bigger one in the background, and until it is ready the unbundled channels of the same list show.
- `ListWorkLogic.kt` (new, pure): `forInput` (result only for its own list) and, for T-280, `interim`.
- Tests: `BigLiveList.kt` (generated 60,000 channels), `LiveGenreBackgroundTest.kt`.

## Not changed

Genre patterns, `SportLogic.isSportChannel`, bundling rules, Home prewarm (`HomeScreen.kt`, still in the background), category order (B-015), stored data, prefs keys, cache files.

## Acceptance criteria

1. No call of `LiveGenre.split` or of a bundle over more than 300 channels while composing `LiveTab`.
2. Same genre rows and the same bundles as before for the same list (JVM test with 60,000 channels).
3. The result is computed once per list and reused (JVM test).
4. `cached` does not wait while a pass runs (JVM test).
5. After a source or playlist change, no genre row of the previous list shows.

## Risks

- First visit of Live TV before Home's prewarm (2.5 s after the list) has finished: genre rows appear a moment later; a remembered genre category shows empty for that moment.
- "All channels" or a big genre with bundling on: for a moment the channels show unbundled (as in PR #257). Usually the Home prewarm has already bundled "All channels".
- Compose wiring compiled by CI only.

## Documentation

`docs/BEHAVIOUR-REGISTER.md` B-286 (new), `docs/TESTING.md` T107, `CHANGELOG.md` (Unreleased), `docs/tasks/WORK_STATE.md`.

## Test results

- `LiveGenreBackgroundTest` 6/6 with kotlinc 2.0.21 and JUnit 4.13.2, with a scratch stub of `Item` (Gradle runs the real one in CI).
- behaviour-check, english-check, protected-check, ui-check: see the commit report in WORK_STATE.
- CI `build.yml`: see WORK_STATE.
- Device: not tested.

## Status

Done in code, not device tested.
