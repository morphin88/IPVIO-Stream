# T-654: TheSportsDB without pictures, whole rounds on the league page

## Goal
1. Show no crests or badges from TheSportsDB. Its terms (https://www.thesportsdb.com/docs_terms_of_use.php, updated 14 December
   2026) forbid using artwork of unknown licence in published apps.
2. Fill the league page: the free key returns one game each for "next" and "last" of a league.

## Affected files
`SportSourceLogic.kt`, `SportsDbLogic.kt`, `SportExtraSources.kt`, `SportData.kt`, `SportLeague.kt`, `SportsDbLogicTest.kt`.

## Acceptance criteria
B-979.

## Risks
- `eventsround.php` was not found in the documentation read on 26 December 2026; it answered with a whole round (10 games) in a test
  with the free key. It may be limited later; the page then shows the last and next game again.
- Two more requests per opened league page (cached for 30 minutes).
- Open: the terms require a Premium or Business subscription for publishing an app that uses the API on an app store. Decision of
  the maintainer, not part of this task.

## Documentation
CHANGELOG, B-979, TESTING T529, WEBSITE row T-647.

## Test results
16/16 logic tests (kotlinc 2.0.21, JUnit 4.13.2). behaviour-check, ui-check, focus-check, untranslated-check without findings.
Android files were not compiled here. Not device tested.

## Status
Implemented (approved by the maintainer), in review.
