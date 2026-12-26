# T-372 – Series "Recently added" not newest first (issue #434)

## Goal

Series > "All series" sorted by "Recently added" (and "Last modified") shows the newest series first, as Movies do.

## Analysis (from the code)

- Movies get `added` from `get_vod_streams` (`XtreamLogic.movieEntry`, parser `Models.kt`). **Series never got one**: `XtreamLogic.lazyEntry` wrote no date and the series `Item` was built without `added`. `RecentSortLogic.newestFirst` and the database order `added DESC` therefore saw no date and fell back to reverse playlist order.
- Series have a date in `last_modified` (`XtreamLogic.Series.lastMod`), kept only in the separate `SeriesMod` file for the "Last modified" sort.
- The database already has the `added` column and the item cache format 6 stores `added`: no schema or storage change.

## Change

- `XtreamLogic.lazyEntry`: writes `added="<last_modified>"` when known.
- `Models.kt` series accumulator: reads `added` (newest value) into `Item.added`.
- Test: `SeriesAddedDateTest` (pure JVM).

## Not proven / open

- "Last modified" uses `SeriesMod`, which was not changed; its failure, if any, on a given playlist is **unverified**. With this change dated series are at least in the same order as "Recently added".
- Stalker, M3U and get.php lists: no series date source found; cause for those **unverified**. Ask the reporter: playlist type (Xtream API, get.php, Stalker, M3U) and one example series with its date.
- Needs a playlist reload (cached items have `added` 0).

## Risks

Home row "Recently added" for series changes order on Xtream lists (now dated). Intended.

## Test results

Not run: Gradle, JVM tests, device tests.

## Status

Implemented, waiting for build and device test.
