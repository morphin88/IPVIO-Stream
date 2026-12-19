# ADR 0008: Playlist database as the default for every playlist

## Status

Accepted (2026-12-13, maintainer approval for the database rebuild). Points 1 to 4 and 6 are implemented by task T-272 (packages P1 to P3 of T-271); point 5 (Xtream direct write, parallel categories) follows in T-273 and T-274. Extends ADR 0007.

## Context

- ADR 0007 added the playlist database (`pl_<key>.db`, framework SQLite, no new dependency). It is on (`CatalogSwitch.DB_MODE = true`) but release builds use it only when the shown titles do not fit the memory budget; the debug build forces it.
- Every other playlist uses the memory mode: all titles as one `List<Item>` in `pl_<key>.bin`, with the stored list `pl_<key>.m3u.gz`. Every screen therefore has a memory path and a database path.
- Issues #217 (the whole playlist is read again on every start) and #367 (list and auto genres lost after the TV is powered off) point at the start source and at the cache, which the memory mode depends on.
- Xtream loads through an intermediate get.php-format text list and a parser pass before the database writer runs. The account's connection limit is not read; live, movies and series are requested in parallel.
- Reference: the open-source app VesperTV keeps its catalog in SQLite for every playlist, writes per category in batches, loads Xtream lists in one request, and limits parallel category requests to the account's connection limit (read only; no code copied by this ADR).

## Decision (proposed)

1. The database is the storage of every playlist's titles, in every build and for every size. Memory keeps the window of ADR 0007.
2. Start uses the stored window and a verified database; the database opens lazily. The list is not rebuilt in memory at start.
3. Existing users migrate without deleting or renaming any file: the database is built once from the stored whole list (no download) or at the next load.
4. The runtime fallback to the memory path and the switch `CatalogSwitch.DB_MODE` stay for the first release as the rollback.
5. Xtream movies and series go into the database without the intermediate text list (later step, IPTV core, own approval). Category requests use as many connections as the account allows, at most 3, 3 when unknown.
6. Old files are cleaned up only one release later (`CLEANUP_OLD_FILES`).
7. No new dependency. Room or any other database library is not part of this decision and would need its own approval.

## Consequences

- One path to test and maintain; no memory budget question for titles.
- A first start after the update builds a database: time and disk use, visible to existing users.
- Small lists pay the write cost they did not pay before; this must be measured against the baseline (rule 0 of T-108).
- Rollback stays possible because the old files stay.
- Open: exact keys for the marker (the existing `pl_db_<key>` is expected to be enough), profile sharing of a database file, the `max_connections` field of our providers (unverified).
- Details, packages, risks and measurement points: `docs/tasks/T-271-playlist-database-plan.md`.

## Implementation notes (T-272, 2026-12-14)

- Mode: `CatalogSwitch.everyPlaylist` (`EVERY_PLAYLIST = true`, rollback switch) makes `CatalogModeLogic.useDatabase` true for every playlist in every build. `CatalogSwitch.DB_MODE` still switches the whole database mode off.
- Window: a list that fits the memory budget (`CatalogModeLogic.holdsAll`, by the last known language sizes, else by the size of the list text) gets a window budget of `WHOLE_FACTOR` times the budget, so no title is left out and memory use equals the memory mode. Other lists keep the window of ADR 0007.
- Start: unchanged for a playlist with a database (stored window, database checked first). A playlist in the memory mode starts from its stored list as before and builds its database once in the background (`PlaylistStore.migrateLater`, 60 s after the start, one try per run, only when no load runs, one playlist without a sublist is shown and `CatalogModeLogic.enoughStorage` holds). The running app keeps the shown list; the next start uses the window and the database.
- Fallback: low storage or a writer error on a list that fits memory throws `DbFailed`, the load goes on the memory path (`CatalogModeLogic.lowStorageFallsBack`). A list that does not fit memory keeps the "not enough free storage" message.
- Not changed: no file is deleted or renamed (`CLEANUP_OLD_FILES` off), ids, preference names and keys, backup JSON, dependencies.
