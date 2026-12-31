# T-663: Category rows show the newest titles first

Status: implemented, in review.

## Report

Movies, provider category "NEW RELEASES" (619 titles): the row starts with "My Spy: The Eternal City" (2024), its "Show all" page with "Ghost Soldier" (2026). New titles are not seen on the Movies page.

## Cause

The row got the group in playlist order and showed its first 60 titles. "Show all" opens the same group with the sort "Recently added". The row "Recently added" had the same difference and was changed for #125; the category rows of Movies and Series and the genre rows of Home were not.

## Fix

`RecentSortLogic.groupRows` picks the first 60 titles of each group in the order of `newestFirst`. It runs in the background with the Home data (`buildHome`), and with the database lists for genres of more than 60,000 titles (`HomeDb.Lists`).

The group itself stays in playlist order and is what "Show all" gets. That page sorts it itself and reads a list without dates from the end, so a sorted list would be shown the wrong way round there.

## Affected files

`RecentSortLogic.kt`, `HomeScreen.kt`, `HomeDb.kt`, `HomeParts.kt` (the 60 cards of a row are now one constant), `RecentSortLogicTest.kt`.

## Not changed

Storage, cache formats, preference keys, the order of the rows, the sort of the "Show all" page, collections, Live TV.

## Acceptance criteria

1. A category row and its "Show all" page (sort "Recently added") start with the same titles.
2. The same for the genre rows of Home and for playlists without dates.
3. Scrolling and returning to a card work as before.

## Risks

- Every user sees another order in these rows (approved by the reporter; for the maintainer to confirm in the review).
- With another default sort chosen in Settings > View, "Show all" follows that setting and the row stays newest first.

## Test results

- `testDebugUnitTest`: 4,852 tests, 0 failed. `assembleBench` builds.
- behaviour-check, ui-check, focus-check, untranslated-check, protected-check: clean.
- Smart TV Pro (27 Dec 2026, bench build): the rows "NEW RELEASES" (619 titles) and "EVENTS" (98) on Movies and "TV SHOWS - ENDED" (1155) on Series start with the same titles as their "Show all" pages; Back from a title returns to its card.
- **Not device tested:** genre rows on Home, a playlist without dates, a playlist with more than 60,000 movies and series, Fire TV.
