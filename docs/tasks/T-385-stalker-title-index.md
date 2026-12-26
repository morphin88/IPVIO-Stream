# T-385 – Slow title index of a Stalker portal

## Goal

The first load of a Stalker portal reads only page 1 of each movie and series category, so search cannot find titles
that were never loaded without asking the portal (T-356, T-365, T-384). This task reads every further page slowly in the
background, keeps the titles compressed on the device and lets search find them at once, without a portal request once
the index is complete. The user asked for a slow index ("slowly index"), compressed, of the whole catalogue.

Measured on the copy of the real portal (snapshot, page 1 of 123 categories): about 198,000 titles, about 14,000 pages.
As the app's M3U lines about 34 MB; compressed (gzip) about 5 MB.

## Changes

- `CatalogIndexLogic.kt` (new, pure): file line format, category state, next step (first pass, free check against the list, refresh, read again, weekly probe, idle),
  progress, time left, "complete", the Settings line.
- `CatalogIndex.kt` (new): the background run (one request every second, pauses while something plays or a portal search
  runs, 60 s back-off on 429 or no answer), the gzip file `stalker_index_<key>.gz` (one gzip member per write) and the
  state file `stalker_index_<key>.tsv`; `find` streams the file for a search text.
- `CatalogIndexUi.kt` (new): the line and bar under the active Stalker playlist in Settings > Playlists.
- `StalkerApi.kt` (protected area, additions only): `indexPage`, one page of a category sorted by date added, as index rows.
- `StalkerFind.kt`: search looks in the index first; a complete, fresh index needs no portal search.
- `PlaylistStore.kt` (protected area, two lines): start the index when a list is shown; stop it after a new Stalker download.
- `SettingsHub.kt`: the line under the playlist; a "Title index" row in Diagnostics.
- `DictT385.kt` (new), `Lang.kt`: 4 texts in 16 languages.
- `docs/testing/mock/replica.py`: `replica_max_total` (small categories, a full index in minutes); planted titles also
  near the end of small categories.

## Not changed

Playlist cache format, backup (the index is not backed up: it can be read again), Xtream and M3U lists, the player.

## Acceptance criteria

1. On a Stalker list the index reads one page per second, category by category, from page 2.
2. Settings > Playlists shows "Title index: n/total pages · time left" with a bar; "Title index paused" while something
   plays; "Title index: N titles, complete" at the end.
3. After an app restart the index goes on where it stopped.
4. Search finds titles from the index at once; with a complete index it sends no portal request.
5. Keeping it up to date costs few requests. Each list load brings the title count of every category for free:
   - the count fits the index (up to one page of 14 titles apart): no request;
   - it grew: the category is read from page 1 until a title the index has;
   - it shrank by more than a page: only that category leaves the file and is read again, at most every 2 weeks;
   - titles are still missing after a refresh (a hole further down): that category is read again, at most every 8 weeks.
   Without a list load, page 1 of each category is asked once a week.
6. A category missing from the list for 2 weeks leaves the index with its titles.

## Risks

- Requests on a single-device account: one per second, none while something plays; first pass about 4 hours on the real
  portal.
- Storage: about 5 MB for the real portal (estimate from page 1 of each category).
- Search reads the whole file for each search text (streamed, no memory kept): time on slow devices not measured.
- New stored files (needs the maintainer's approval, `CLAUDE.md` section 6).
- "Complete" covers the categories that were not fully loaded at the first load; fully loaded ones are in the list itself.

- A removed title can stay in search: up to 14 per category are not noticed by the count, and more than that can take up
  to 2 weeks. Play then shows the portal's error. A check when the title is opened is not built: portals that do not
  support the `movie_id` request would make working titles look removed.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-444), this file.

## Test results

- `testDebugUnitTest`: 3153 tests, 0 failures (2026-12-21), `CatalogIndexLogicTest` 28 tests. `assembleDebug` built. `behaviour-check.sh`: B-444 and B-414 markers found; 3 markers were already missing on `dev` (Mem.kt, LiveRecoverLogic).
- Emulator (Android TV, replica mock with `"replica_max_total": 70`, 124 categories), 2026-12-21:
  - one request per second, page 2 to 5 of each category; Settings showed "Title index: 303/579 pages · 4:36 left"
    with a bar; about 10 minutes later "Title index: 6353 titles, complete";
  - after an app restart, Search "altruists": "42 more titles from the portal" about 4 s after typing, **0** search
    requests to the portal.
  - Found while testing and fixed: the page count of a category that ended early kept the list's old, larger total, and
    a reload kept old page counts (progress showed 5893/14199).
  - App killed during the index (`am force-stop` at 216/579 pages) and started again: it went on (263, then 301 of 579),
    not from the start.
- Independent code review (subagent, one round): 2 blocking findings, both fixed. (1) A write cut off by a crash would
  make every later gzip member unreadable while the state still counted those pages as read: the state now stores the
  file length it belongs to; a longer file is cut back at start (those pages are read again), a shorter one starts the
  index again. (2) A restart of the index did not wait for the old run, so two runs could write the same files: the new
  run now waits for the old one.
- Pause while playing, emulator, 2026-12-21: 5 requests in 5 s before, 0 in 10 s while a channel played, 5 in 5 s after.
- Delta update, emulator, 2026-12-21 (complete index, 120 categories; Reload in Settings > Playlists):
  - list unchanged: **0** index requests after the list load;
  - every category cut from 70 to 30 titles: the categories were read again one at a time, 2 requests each; the removed
    titles left the file (56 to 16 per category), no duplicates;
  - 28 new titles in one category: 4 requests, all found;
  - 28 titles missing in the middle of a category: one refresh (2 requests), then the category was read again (4 requests).
  - Found while testing and fixed: a state line that could not be read made the index read that category again on top of
    its old titles (duplicates). Titles without a readable state now leave the file at start.
- Found by reading the code again and fixed: a refresh stopped by a missing answer left a gap; a category with one page
  that grew was read only to page 1; a title known from another category ended a refresh; a read error while a category
  was dropped from the file could lose other titles; the state file is now replaced as a whole.
- Real device and real portal: **not tested.**

## Status

Done on the emulator. Needs the maintainer's approval (protected areas, new stored files) and a test on the real portal.
