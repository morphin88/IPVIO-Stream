# T-285b – Home: skeleton while the rows are built, not the "no movies or series" page

## Goal

After the playlist is ready at a cold start, the home must show the loading skeleton until its rows are built, never a page with only "Customize home" and the hint "This playlist contains no movies or series. You'll find Live TV on the left."

Measured on a Smart TV Pro (Android 14, playlist with 14,124 entries), 13 Dec 2026: that page showed for about 1 s on a release-like build (about 3 s on the debug build), on every start.

Cause (logged and confirmed in the code by two reviews): before the stored list is published, `all` is empty and `produceState` in `HomeScreen` builds the home rows from it. When the list arrives, `produceState` restarts but keeps that empty result until the real rows are built. `computing` was true only when nothing was built and nothing kept, so the page showed the empty result: no rows, the "Customize home" pill and the hint.

## Changes

- `HomeScreen.kt`: `computing` = `StartupLogic.homeComputing(all.isEmpty(), data.byId.isEmpty())`. It includes the old rule.
- `StartupLogic.kt`: `homeComputing(listEmpty, rowsEmpty)`. Pure logic.
- `StartupLogicTest.kt`: 4 tests.

## Review decisions (2 independent reviews, 13 Dec 2026)

- The rule cannot get stuck: `buildHome` fills `byId` from every entry of a non-empty list (in database and memory mode), `keepLiveLists` keeps `byId`, and the in-memory home cache matches by list identity, so the empty result is never reused for a real list.
- Needed even with a later home cache: first start, after a reload, whenever a cache is missing.

## Dependencies

Builds on T-285a (same files, `StartupLogic.showSkeleton`). Both are uncommitted on branch `fix/t-259-startup-no-empty-flash`.

## Not changed

- No stored data, no UI string, no change to how the rows are built.
- A playlist that really has no movies or series still shows the hint once its rows are built.

## Acceptance criteria

1. A cold start with a saved playlist that has movies or series never shows the page with only "Customize home" and the no-movies hint (5 recorded starts).
2. The skeleton ends when the rows are built (no longer start-up than before).
3. A playlist without movies or series still shows the hint.

## Risks

- If building the rows failed silently, the skeleton would stay instead of the empty page. An exception there ends the app as before.

## Documentation

- `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-288, `docs/TESTING.md` T113.

## Test results

- Gradle `testDebugUnitTest`: 1796 tests, 0 failures, 0 errors; `StartupLogicTest` 23/23 (13 Dec 2026).
- `behaviour-check.sh`: 760 markers, 0 missing. `protected-check.sh`: no change. `ui-check.sh`: 0 entries over baseline. `english-check.sh`: no finding in this change.
- Device (Smart TV Pro, Android 14, release-like build signed with the debug key, built locally only; same playlist), 13 Dec 2026, 8 cold starts with timing log lines (3 of them recorded on video):
  - Criterion 1: the no-movies page never showed. The log shows the skeleton with `computing=true` from the moment the list is published until the rows are built; the videos show skeleton, then rows.
  - Criterion 2: rows on screen 2.8–3.4 s after launch, the same range as before the change (2.7–3.4 s, 5 starts). No time is lost and none gained; the about 1 s page is replaced by the skeleton.
- Criterion 3 (playlist without movies or series): not run on the device; covered by the rule (an empty list is never "computing") and the JVM test.

## Status

Implemented and device tested (criteria 1–2), uncommitted.
