# T-283 – Safeguards for the ANR fixes T-277 to T-281: tests with 60,000 channels and a register entry

## Goal

JVM tests that show, with a generated list of 60,000 live channels, that the background versions give the same results as before (genres, sports channels, parental filter) and that results are reused instead of computed again; one behaviour register entry for "Live TV, Sports and Search do not freeze with a very large playlist".

## Changes

- `app/src/test/java/com/ipvio/stream/BigLiveList.kt`: generated 60,000-channel live list (sports, movies, documentary, kids, news, music, adult and plain categories, quality variants).
- Tests: `LiveGenreBackgroundTest` (T-277), `SportBackgroundTest` (T-278), `ParentalInterimTest` (T-280), `SearchCacheLockTest` (T-281). Each was added with its task.
- `docs/BEHAVIOUR-REGISTER.md` B-286 with markers of T-277 to T-281 and device test steps, **not device tested**.
- `docs/TECH-DEBT.md` row 32: storing genre, sports and adult flags in the database (follow-up, needs its own approval).

## Not changed

No code in `app/src/main` in this task.

## Acceptance criteria

1. Same genre rows, sports channels and parental filter result as the former code for 60,000 channels: `LiveGenreBackgroundTest.split_givesTheSameGenresAsBefore`, `SportBackgroundTest.sportsFilter_sameChannelsAsTheLiveTvSportRow`, `ParentalInterimTest.switchingParentalOn_neverShowsAnAdultTitle_thenTheSameListAsBefore`.
2. Reuse instead of a new pass: `LiveGenreBackgroundTest.split_isComputedOnce_andReusedForTheSameList`, `…bundle_sameResultAsBefore_cachedOnlyForBigLists`, `SportBackgroundTest.filteredOncePerList_thenReused`, `SearchCacheLockTest.twoBuilders_buildOnce_andShareTheIndex`.
3. B-286 exists with device steps and is marked not device tested.

## Risks

The tests compile `Item` from a scratch stub locally (the real `Models.kt` needs most of the app); CI compiles them with the real `Item`. `SportWatch` (T-279) and the Compose wiring are covered by CI compilation only.

## Documentation

B-286, `docs/TESTING.md` T107 to T111, TECH-DEBT row 32, WORK_STATE.

## Test results

All four test classes, plus `SportWatchLogicTest` and `ScreenCacheLogicTest`: 27/27 with kotlinc 2.0.21 and JUnit 4.13.2 (see WORK_STATE). CI: see WORK_STATE.

## Status

Done.
