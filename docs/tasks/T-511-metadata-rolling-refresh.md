# T-511 - Rolling refresh of the TMDB data

Implements the plan `T-226-genre-cache-rolling-refresh.md`, approved by the maintainer on issue #477.

## Differences from the first version of the plan (all approved, plan updated)

- The daily slice is a twentieth of the list (`MetaRefreshLogic.DAYS`).
- The budget counts titles, and counts what was fetched in the last 24 hours from the stored times.
- A failed request waits and is retried as in T-381.
- Titles that left the list are dropped from the index before each refresh. Their stored files stay.

## Tests

`MetaRefreshLogicTest`. The requests, the merge and the drop from the index are Android code and have no unit test.

- `MetaRefreshLogicTest`: 7 of 7. Full `testDebugUnitTest`: 3745 tests, 0 failed, 2 skipped; `assembleDebug` builds.
- `behaviour-check.sh`: 0 missing. `protected-check.sh`: passes.

## Device run (2026-12-23, Android TV 11, 2 GB, test build, real TMDB requests)

The build was made before the last rebase; the later change on `dev` in `Store.kt` concerns styles only. A finished list of 46,397 titles. The stored fetch times (index and title files) were moved back by 100 days, then put back after the run.

- First start: "Metadata refresh: 2320 due today, 2320 done, 46397 titles", which is `ceil(n / 20)`, finished within about 11 minutes of the start.
- Oldest first: the oldest stored times were taken (the time of a title file counts where the file was read before the plan).
- 2,101 found titles: the match did not change; in their files only rating (412), votes (420) and countries (1) changed, and no value became empty.
- 219 "not found" titles were searched again: 1 was found.
- No entry and no file was lost.
- Second start the same day: 0 TMDB requests, nothing fetched.

## Not tested

- A title removed at TMDB (404).
- "Metadata cleanup": no title was old enough to leave the index.
- A list in database mode, Stalker.
- A match corrected by hand, on purpose.
- The Diagnostics screen (the line was read from the log) and a refreshed title's page on screen.

## Limits

- The refresh runs once per start of the genre detection (app start, new or reloaded list), not on a timer.
- A list that holds only a part of the playlist and is not a database window (Stalker pages loaded on demand, a hidden language or a sublist) counts as the whole list. Titles outside it leave the index after 180 days; their files stay, so one that comes back costs one disk read and one details request.
