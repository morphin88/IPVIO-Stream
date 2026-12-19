# T-272: Playlist database as the default (T-271 packages P1, P2, P3)

- **Status:** implemented 2026-12-14, CI green, not device tested
- **Depends on:** T-271 (plan). Before T-273, T-274.

## Goal
- P1: `CatalogModeLogic.useDatabase` returns true for every playlist in release builds; the memory budget path stays as fallback.
- P2: start from the window file and open the database lazily; for small lists the window may equal the whole list; no rebuild of `List<Item>` from the database at start.
- P3: migration of existing users: a playlist in memory mode builds its database once in the background from `pl_<key>.m3u.gz` (`BUILD_FROM_STORED`), storage check `enoughStorage`, no file deleted, the `.bin` list shown meanwhile.

## Acceptance criteria
- JVM tests for the mode decision and the start decision (existing `CatalogModeLogic` tests extended).
- Ids unchanged (`url.hashCode()`, `"s_" + key`): favourites, history and resume points still match.
- Register entry (not device tested), ADR 0008 set to Accepted, PLAYLIST/ARCHITECTURE docs updated.

## Approval and decisions (maintainer, 2026-12-13)

- The maintainer approved the database rebuild after T-271 and delegated the decisions: "decide everything important", copying VesperTV code is allowed where needed (keep a KDoc origin line for verbatim ports, GPL-3.0-only).
- Decisions taken from the T-271 open questions: (1) the baseline is measured by the maintainer on device with the existing Diag start/load lines, before and after this update; (2) a one-time background database build on first start is acceptable for existing users; (3) the Xtream direct write (T-274) is done in this series, last, and only if T-272 and T-273 are green; otherwise it is left open.
- Still not allowed: deleting or renaming any existing user file (`pl_<key>.bin`, `pl_<key>.m3u.gz` stay; cleanup P7 stays off for at least one release), new or upgraded dependencies (framework SQLiteOpenHelper only), backup JSON changes, renaming SharedPreferences names or keys. A new preference key only if unavoidable, documented in the task file and in docs/ (protected area).
- The runtime fallback to the memory path (`DbFailed`) and the rollback switch `CatalogSwitch.DB_MODE` stay.
- Plan and facts: docs/tasks/T-271-playlist-database-plan.md, ADR docs/adr/0008-playlist-database-default.md (set to Accepted by T-272).

## What was done (2026-12-14)

- P1: `CatalogSwitch.everyPlaylist` (`EVERY_PLAYLIST = true`, rollback), `CatalogModeLogic.useDatabase(..., everyPlaylist)`; `PlaylistStore.buildOnce` now calls it (before it did not, it tested `forced` and `stillTooBig` inline). `DB_MODE` and the `DbFailed` fallback are unchanged. Low storage or a writer stop on a list that fits memory falls back to the memory path (`lowStorageFallsBack`); a list that does not fit keeps "not enough free storage".
- P2: a list that fits the memory budget gets a whole-list window (`holdsAll`, `windowBudgetFor`, `WHOLE_FACTOR = 5`), so memory and screens match the memory mode. Start is unchanged: the stored window is shown and the database is checked before it (a damaged database must be found first, else the window would show without its database); the check is now timed in Diagnostics ("Start: database checked in N ms"). The list is never rebuilt from the database at start. Not done: opening the database after the first frame (would need a repair path for a window whose database is gone).
- P3: `PlaylistStore.migrateLater` / `migrateFromStored`: after the stored list of a memory-mode playlist was shown, 60 s later (after `Calm.await`), build the database once from `pl_<key>.m3u.gz` (no download) when no load runs, one playlist without a sublist is shown, and `enoughStorage` holds; then write the window to `pl_<key>.bin`, set the marker (`afterStore`). The shown list is left alone; the next start uses window and database. One try per run (`migrationTried`). The test build keeps its own earlier path (`forced`).
- No new SharedPreferences name or key (the existing `pl_db_<key>` marker is used), no backup change, no dependency, no file deleted or renamed. Ids unchanged: nothing in this task touches the id code (`url.hashCode()`, `"s_" + key`); the writer round trip stays covered by the T-108 tests (a new id round-trip test was not added, **not run**).
- Screens that differ in the database mode: see TECH-DEBT row 27 (Movies duplicate rule in database Browse, category counts, Top lists on the window). Not fixed here.

## Decision note

- The `.bin` of a migrated playlist is rewritten (as every refresh does) and then holds the window; for a list that fits memory the window is the whole list. A rollback to an older build that has the database mode (all builds since T-108f) reads it; `.m3u.gz` stays.

## Device test steps (maintainer)

1. First start after the update with an existing playlist (memory mode, ideally one small and one large list), Settings > Diagnostics open: the list shows as before; "Start: stored list N items read in X ms, shown in Y ms". About a minute later: "Database mode: migration done, used from the next start (N titles, X ms)".
2. Restart: "Start: database checked in N ms (valid)"; favourites, My list, history and Continue watching are unchanged; a resume point resumes. Compare the "Start:" times with the old build (rule 0 of T-108: nothing slower).
3. Playlist refresh by hand: list shows, "Database mode: N live, N movies, N series; N titles in memory".
4. Low storage: "migration skipped, not enough free storage", the list keeps working on the memory path.
5. Check Movies "All movies" and a category against the old build (TECH-DEBT row 27).
6. `pl_<key>.bin` and `pl_<key>.m3u.gz` are still there.

## Test results

- `DatabaseDefaultLogicTest` 10/10: run with kotlinc 2.0.21 and JUnit 4.13.2 against the real `CatalogModeLogic.kt` with small stubs for `Item`, `Kind`, `LangTagLogic`, `CatalogLogic`, `CategoryCut`, `PlaylistError`, `PlaylistLogic`, `LoadLogic`. Not run with Gradle here. `CatalogModeLogicTest` (old) not run; its calls still compile (new parameter has a default).
- `PlaylistStore.kt`, `CatalogDb.kt`: parse-level check only (no syntax errors; the rest are missing Android classes). Not compiled.
- behaviour-check 798 markers, 0 missing; protected-check (against HEAD) no change; ui-check 0 over baseline; english-check no German word.
- CI: build.yml run 49228835567 on 724d851 (unit tests + assembleDebug): success. https://github.com/Emrodev/IPVIO-Stream/actions/runs/49228835567

## Review fix R-02 (review of 14 Dec 2026)

- Fixed: the migration held the load lock for the whole parse and every user action that needs the lock returned at once. `PlaylistStore.yieldToMigration()` cancels the migration (`migrationJob`, `cancel()` then `join()`) and waits until it has let go of the lock; `userBusy` (lock held by a real load, not by the migration) replaces `loadLock.isLocked` in the fire-and-forget callers. Rule in `MigrationLogic.userLoadStopsMigration`, `MigrationLogicTest`. Compiled by CI only. Device steps: B-282 step 8.

## Review fix R-03 (review of 14 Dec 2026)

- Fixed: `build()` got `memoryFallback` (default true); `migrateFromStored` passes false, so `DbFailed` stops the migration instead of the old memory-path parse. Rule `MigrationLogic.dbFailureFallsBack`, tests in `MigrationLogicTest` (5). Device step: B-282 step 9.

## Review fix R-07 (review of 14 Dec 2026)

- Fixed: `migrateLater` waits while `AppNav.playing` (looks every 10 s, checks again after taking the lock, no try used when it backs off); `buildOnce` frees the caches before a build only when `MigrationLogic.releaseCachesBeforeBuild` says so (not for the migration). Pressure-driven frees while parsing are unchanged. `MigrationLogicTest` (8). Device step: B-282 step 10.

## Review fix R-08 (review of 14 Dec 2026)

- Fixed: `migrateFromStored` stops before `writeCache` and the marker when `b.quarter` is true (`MigrationLogic.mayStoreWindow`). `MigrationLogicTest` (10). Device: review only (B-282 step 11).
