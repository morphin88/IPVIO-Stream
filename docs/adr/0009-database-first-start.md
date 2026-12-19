# ADR 0009: Database-first start (usable within 2 s)

## Status

Proposed (2026-12-14). Plan and task split: [T-284](../tasks/T-284-plan-database-first-start.md). Extends ADR 0007 and ADR 0008. Decision 2 (small start window) implemented in T-288 on 14 Dec 2026 for lists with more than 60,000 movies and series (lists up to that keep the whole window), not device tested; the maintainer accepted the visibility of the database merge rules (T-243) and decided that device tests of T-243, T-272 and T-288 are mandatory before `dev`. Each task needs the maintainer's go before it starts (CLAUDE.md section 6: IPTV core, visible effect).

## Context

- Maintainer's measurement on a Fire TV (AFTKM, Android 11), release-type builds, median of 5 runs, a playlist with about 56,600 channels, 188,000 movies and 54,000 series:

  | Value | old (`4fdd07d5`) | new (`6eacfcd2`) |
  |---|---|---|
  | Start to first titles | 17.9 s | 18.3 s |
  | Start to Home visible | 34.6 s | 38.0 s |
  | Search, first open | 10.5 s | 10.6 s |

- Goal set by the maintainer: the app is **usable within 2 s** of a cold start. The reference VesperTV is usable within about one second (maintainer's observation, not measured by us).
- Why the database of ADR 0008 did not change the start (read in the code at `181a419e`):
  - A database-mode list that fits the memory budget keeps every title in its window (`CatalogModeLogic.holdsAll`, `WHOLE_FACTOR = 5`; budget = 61.5 % of the heap, `LoadLogic.budget`, the app has `largeHeap`). This was chosen so every screen behaves as in the memory mode (ADR 0008, T-272 P2).
  - The start therefore still reads the whole stored window from `pl_<key>.bin` (`PlaylistStore.fromLocal` → `readCache` → `PlaylistCacheIO.read`): device log "stored list 220394 items read in 16451 ms", about 75 µs per title.
  - The app is built around one in-memory list, `PlaylistStore.channels` (57 reads in 19 files: Live TV, guide matching, zapping, Sports Hub, search, Home, parental and private filters). Screens wait for it.
  - The database is opened read-only without WAL (`Catalog.openFile`), so Android gives it one connection and every query waits for the one before it. The category card counts (`CatCounts.prefetch`, 8 s after the list is shown, 8.9 s on the device) run on the same connection as the Home database lists (`HomeDb.lists`). Whether Home waits for them is **unverified**.
- VesperTV (read-only reference, T-271): the catalog always lives in SQLite and each screen reads the category or page it shows; nothing is loaded whole at the start.
- Open pull request #385 (`fix/t-259-startup-no-empty-flash`, base `dev`) shows Home rows from a small per-profile snapshot (`pl_<key>.home`, at most 1,500 entries) about 1.3 s after launch (Smart TV Pro, 14,124 entries). It does not shorten the list read; while the list loads, clicks wait for it and categories do nothing.

## Decision (proposed)

1. **No screen needed in the first 2 s waits for the whole in-memory list.** Home, a title's detail page, Movies and Series categories, Live TV and Search read the database (or the Home snapshot) until the list is there.
2. **Small start window in the database mode** (T-288: for lists with more than 60,000 movies and series; lists up to that keep the whole window). Memory keeps live channels, the newest movies and series and every title the user refers to (favorites, My list, history, resume points), as for lists that do not fit memory today. The full-list window (`WHOLE_FACTOR`) is no longer used for the start.
3. **Home snapshot of PR #385** is taken over into this line of work (renumbered) and its waiting clicks are resolved from the database.
4. **Background work after the start does not block the foreground.** Category counts start after the Home database lists; foreground database reads do not queue behind long background reads.
5. Features that really need every channel at once (guide matching over all channels, Sports Hub, programme hits in search) may arrive a few seconds after the start. Each such delay is named in the behaviour register.
6. **No storage format change, no renamed file or preference key, no new dependency.** New files only as caches that are rebuilt when missing (the snapshot of PR #385). Any change beyond this stops the task and goes back to the maintainer.
7. The runtime fallback to the memory path and `CatalogSwitch.DB_MODE` stay.

## Consequences

- Movies and series screens use the database paths for every large playlist. These paths merge titles differently from the memory path (T-243: the memory path keys a title by name and year, the database by `merge_key`). That difference becomes visible to more users and needs the maintainer's decision in T-288.
- The first start after the update still reads the old full window once; the small window is written then and used from the next start.
- More code paths depend on the database being valid at the start; the existing check (`dbValid`, about 250 ms on the device) stays.
- Every task is measured on the Fire TV by the maintainer's local session (the cloud sessions have no device access).

## Alternatives considered

- **Only PR #385:** Home looks ready after about 1.3 s but stays unusable for about 17 s on this playlist. Rejected as the only step.
- **A faster reader for `pl_<key>.bin`** (parallel chunks, lazy strings, memory mapping): at best a few seconds less, still far above 2 s with 220,000 titles, and a new file format is a protected change. Not chosen.
- **Rewriting the app around the database at once:** too large and too risky for one step (CLAUDE.md section 2, "refactor, do not rewrite"). Replaced by the task split in T-284.
