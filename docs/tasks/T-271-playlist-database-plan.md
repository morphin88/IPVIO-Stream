# T-271: Playlist database as the default (D1, plan only)

- **Status:** plan written 2026-12-13 (plan only, no code change). Implementation needs separate maintainer approval (storage format, section 6 of CLAUDE.md).
- **Depends on:** none. Issues #217, #367.

## Goal
Write a plan (this file, plus an ADR draft if useful) after the reference model: database always, Xtream `player_api` straight into the database, categories fetched in parallel up to the account's connection limit, start from the database without rebuilding the list in memory. Covers migration of existing users, fallback and rollback, risks and measurement points.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## Plan (2026-12-13)

Facts below come from the code on branch `claude/vesper-refactor` and from the reference clone of VesperTV (read only). Anything not verified is marked **unverified**. The ADR draft is [ADR 0008](../adr/0008-playlist-database-default.md) (status Proposed).

### 1. What exists today (verified in code)

- The playlist database (ADR 0007, T-108) is built and on: `CatalogSwitch.DB_MODE = true` (`CatalogDb.kt`). One file `pl_<key>.db` per playlist, written by `CatalogWriter` into `pl_<key>.db.tmp` and renamed when complete; read-only readers through `Catalog`.
- It is used only in two cases (`CatalogModeLogic.useDatabase`): the shown titles do not fit the memory budget (`estimate > budget`), or the debug build forces it (`CatalogSwitch.forced`). Every other playlist uses the memory mode: all titles as one `List<Item>` in `pl_<key>.bin` (cache, `PlaylistCacheIO`) plus `pl_<key>.m3u.gz` (stored whole list).
- In the database mode memory keeps a window (`CatalogModeLogic.Window`, live channels, newest titles, every referenced title). `pl_<key>.bin` holds that window and is the fast start; the database opens on the first database read. Marker key `pl_db_<key>` in the existing `ipvio` preferences ties window and database together.
- Start path: `PlaylistStore.fromLocal` (`CatalogModeLogic.start`: STORED, BUILD_FROM_STORED, DOWNLOAD). Failure of the database mode falls back to the old path (`DbFailed` in `PlaylistStore.build`).
- Xtream today (`XtreamApi.write`): `player_api.php` answers are converted to text lines in get.php format, then the normal parser reads them, then (database mode) `CatalogWriter` writes rows. So Xtream does **not** go straight into the database; there is an intermediate text list and a second pass.
- Xtream download concurrency (`XtreamApi.write`): live runs on the calling thread, movies and series each on a thread of a pool of 2 (three parallel requests in total), each kind as one request without a category. A request per category is used only when at most `PER_CATEGORY_MAX = 60` categories are kept (content choice). A part that fails in parallel is asked again alone. The account's `max_connections` is **not read anywhere** (grep for `max_connections` finds nothing in `app/src/main`).
- Measurement logging that exists: `LoadProfile` (test builds, stack sampling, T-135), `LoadProfileLogic`, `PlaylistDiag`, `Diag.note` lines for the start (`CacheStartLogic`, T-241), the writer (`CatalogLogic.reportLine`, sort pass lines), `PlaylistStore` start timing ("Start: stored list N items read in X ms, shown in Y ms").
- Backup: `pl_<key>.db` is not in the backup by design (ADR 0007: rebuildable cache). `Backup.kt` `NAMES` lists only SharedPreferences stores.
- Issues: #217 (whole list re-read on every start; no comments) and #367 (list and auto genres lost after the TV is powered off; no comments). Both are consistent with the memory mode: a start that cannot use the cache (T-241 lists the reasons: language or content set differs, file damaged, too big, could not be written) reads or downloads the list again. #367 may also be a cache file that a TV power-off damaged mid-write: **unverified**, the T-241 Diagnostics line would show it.

### 2. Reference (VesperTV, read only)

- `dev-notes/catalog-save-speed.md`, `lib/services/catalog_database.dart`: the catalog is always in SQLite; every category's rows are written in one batch (multi-row INSERT, 999 / columns rows per statement because Android before 11 caps a statement at 999 bound values); redundant indexes dropped; WAL so reads go on while a save runs; a per-category signature (`category_sigs`) so an unchanged category is not rewritten.
- `lib/services/xtream_bulk_list.dart`: one `get_vod_streams` / `get_series` request without a category into a temporary file, indexed once by category (byte ranges), then each category decoded alone. Fallback to one request per category on any error, remembered per playlist for 7 days. Measured by the reference: 445 categories one by one about 20 min, whole list 5.3 s.
- `lib/services/playlist_session.dart`: `_categoryConcurrency` = the account's `max_connections` capped to 1..3 (3 if unknown); `_warmCategories` runs that many workers over the categories; with a downloaded list on disk two workers (one decodes while the other saves); a failed category is retried at most twice, then left alone until a forced update.
- The reference is a Dart / sqflite app. Nothing is ported as code; the ideas map onto our Kotlin code (see 4).

### 3. Target model

Database always: every playlist, every size, keeps its titles in `pl_<key>.db`; memory keeps only the window the database mode already defines. The memory mode stops being chosen for new loads. Reasons:

- one code path to test instead of two (today every screen has a memory path and a database path, `BrowseDb`, `HomeDb`, `SearchDb`);
- no budget question, no "too big for this device's memory", no language question caused by memory;
- the start reads the small window file and the database opens lazily, so start time does not depend on playlist size;
- #217 / #367: the start source is a complete, verified database file, replaced only by rename, so a power-off during a refresh leaves the previous file in use.

Not in scope: the user data stores (favourites, history, resume points, settings stay in SharedPreferences and files, ADR 0003 still applies to them).

### 4. Work packages (task IDs left open)

| Pkg | Content | Main files | Risk |
|---|---|---|---|
| P1 Mode switch | `useDatabase` returns true for every playlist in release builds (the debug build already forces it). Keep `CatalogSwitch.DB_MODE` as the rollback switch. The memory budget code stays as the fallback path (G6 of T-108). | `CatalogModeLogic.kt`, `CatalogDb.kt`, `PlaylistStore.buildOnce` | medium: small lists now pay the write cost (S7) |
| P2 Start from the database | Start from the window file and open the database lazily (exists for the database mode). For small lists check whether the window equals the whole list, so the database open stays off the first frame. No rebuild of `List<Item>` from the database at start. | `PlaylistStore.fromLocal`, `CatalogModeLogic.start`, `Catalog` | medium |
| P3 Migration | See 5. | `PlaylistStore.fromLocal` | high for user data, mitigated by keeping every old file |
| P4 Xtream straight into the database | Today: player_api JSON, get.php-format text, parser, `CatalogWriter`. Target: `XtreamApi` rows go to `CatalogWriter` without the text list for movies and series (live channels stay in memory anyway). Needs a row builder shared with the parser so ids (`url.hashCode()`, `"s_" + key`) and `Item.mk` stay identical. Largest and riskiest package: IPTV core. | `XtreamApi.kt`, `XtreamLogic.kt`, `CatalogWriter.kt`, `PlaylistStore.build` | high |
| P5 Parallel categories | Read `max_connections` from the `user_info` the app already fetches in `XtreamApi.verify` (the field name is the standard Xtream one, **unverified** against our providers). Number of workers = `max_connections` clamped to 1..3, 3 if unknown, same as the reference. Used for the per-category path (content choice up to `PER_CATEGORY_MAX`). The whole-list requests stay (they use one connection per kind). Today live + movies + series already run as three parallel requests: on an account with 1 connection this can be refused; the existing retry-alone fallback covers it, but the worker count should follow the limit. | `XtreamApi.kt` | medium: provider limits differ |
| P6 Whole list without a category (reference `XtreamBulkList`) | Already how we load kinds with more than 60 categories. Possible later step: index the answer once and write per category with a signature so unchanged categories are not rewritten. Do not start before P4 is measured. | `XtreamApi.kt`, `CatalogWriter.kt` | medium; optional |
| P7 Cleanup of old files | `CatalogSwitch.CLEANUP_OLD_FILES` (off) deletes `pl_<key>.m3u.gz` once a database is verified. Turn on only after one release with the database as default has run on devices, never in the same release. | `CatalogModeLogic.cleanup` | high if too early |
| P8 Measurement | See 7. Runs before P1 (baseline) and after each package. | `Diag`, `PlaylistDiag`, `LoadProfile` | low |

Dependencies: P8 baseline, then P1 and P2, then P3 (before any release), then P5, then P4. P6 and P7 later. P1 must not ship without P3.

### 5. Migration of existing users

- No file is deleted, renamed or rewritten in place. `pl_<key>.bin`, `pl_<key>.m3u.gz`, `pl_<key>.db` keep their names and formats. The only new data is a database built from files that already exist.
- A playlist that is in the memory mode today has no database and no `pl_db_<key>` marker. `CatalogModeLogic.start` already handles it: `BUILD_FROM_STORED` builds the database from `pl_<key>.m3u.gz` without a download (T-108g G1); with no stored whole list the next load downloads. The existing `.bin` list is used for the first frame meanwhile (the forced debug path shows the same flow).
- The build runs once, in the background, with the storage check `CatalogModeLogic.enoughStorage`. If storage is too low, the playlist stays on the memory path (fallback below), with the existing message only where it already appears.
- Marker `pl_db_<key>` is an existing key in the `ipvio` preferences; no new SharedPreferences name or key is needed for P1 to P3 (**to be confirmed in the implementation task**). If a new key turns out to be needed, it needs approval (CLAUDE.md section 5).
- Backup and restore: the database is not in the backup, a restored phone has no database and builds it on first start from the downloaded list. Backup JSON keys are unchanged.
- Profiles: profile files use the suffix `_p<ID>`; `PlaylistStore.key` is per address, so the database follows the existing keying. Check that two profiles with the same address do not share a database file in a harmful way (**unverified**).

### 6. Fallback and rollback

- Runtime fallback (exists): any failure of the database mode (`DbFailed`, writer not started, file not written, storage low, out of memory) parses the same file on the old memory path. Keep it for the whole first release.
- Switch rollback: `CatalogSwitch.DB_MODE = false` returns to the old behaviour everywhere. Because no old file is removed (P7 off), a user can go back with the next update without a download.
- A damaged or old-schema database is recreated (`CatalogDb.onUpgrade` / `onDowngrade` drop and recreate; the database is a cache).
- Rollback of a released version: the previous APK ignores `pl_<key>.db` and uses `.bin` / `.m3u.gz`, which stay unchanged. This is why P7 must wait one release.

### 7. Risks to user data

- The database holds no user data (favourites, history, resume points, My list, Trakt keys, settings stay in SharedPreferences). Worst case of a database defect: titles missing or wrong until it is rebuilt.
- Ids must stay `url.hashCode().toString()` and `"s_" + key`, else favourites and resume points no longer match. Already tested for the writer (T-108 G3); P4 must keep a round-trip test.
- Free storage: the database is about 23 to 33 percent of the list text on top of the stored list; on small devices a second large file can fill the disk. `CatalogModeLogic.neededBytes` applies; P7 later gives space back.
- Memory-mode behaviour that users know (a screen that reads the whole in-memory list) differs in the database mode where a screen reads the window only. T-108 lists which screens read the database (E13 to E20). The known open item is the "Movies" duplicate rule in the database mode (CHANGELOG, T-243 follow-up) and any screen not yet moved.
- A refresh while a list is shown: T-108 F25 and F34 (window chosen from the finished database) keep memory flat; check on a 256 MB heap device.
- A power-off during a write: the writer builds `pl_<key>.db.tmp` and renames; the temporary file is cleaned up after two days. This is the intended answer to #367.

### 8. Measurement points

Reuse what exists; no new logging format.

- Start: `Diag.note("Start: ...")` lines (T-241 context line, "stored list N items read in X ms, shown in Y ms").
- Load: `PlaylistDiag` summary; writer: `CatalogLogic.reportLine` (rows, episodes, bytes, insert / sort / index ms) and the sort pass lines; "Database mode: N live, N movies, N series; N titles in memory ..." (F9).
- Profile: `LoadProfile` on the fast / debug build (stack sampling) for P4 and P5.
- Add only counters for Xtream: request time per kind, number of workers, `max_connections` (a number, no account data), refused requests. Names of code and numbers only, nothing of the playlist or login.
- Before P1: record on at least one low-end TV (256 MB heap class) and one large list: cold start to first frame, start to first Movies row, full load time, peak heap, disk size.
- After each package: the same four numbers. Acceptance: no number worse than the baseline for lists that fit memory today (rule 0 of T-108: nothing may get slower).

### 9. Approval needed (separate, before implementation)

- Storage format change with risk to user data (CLAUDE.md section 6): P1 changes which playlists get a database file; P3 builds a database for existing users; P7 deletes files. Each gets its own approval.
- Large change of the IPTV core: P4.
- Visible effect on existing users: first start after the update builds a database (time and disk use).
- Any new dependency: **none is planned**. The framework `SQLiteOpenHelper` stays (ADR 0007). A database library such as Room or SQLDelight would be a new dependency and needs explicit approval; it is not recommended (annotation processing, no gain here).
- A new SharedPreferences name or key, if one turns out to be needed (section 5 protected area).
- Workflow or release changes: none planned.

### 10. Recommendation

Make the database the default for every playlist by changing the mode decision (P1, P2), with the existing database build and fallback, after a baseline measurement and the migration (P3); ship it in one release with the old files kept. Do the Xtream direct write (P4) and the account-limit-based parallelism (P5) afterwards, one at a time, each measured against the baseline.

### 11. Open questions for the maintainer

1. Which devices and list sizes form the baseline (at least one low-end TV and one list over 500,000 titles)?
2. Is a one-time background build of the database on first start acceptable for existing users with small lists (no visible change except disk use)?
3. Should P4 (direct write) wait until the database default has been released once?

### Checks run

Documentation only. Run: `.claude/scripts/english-check.sh` (see the commit). Not run: Gradle, unit tests, device tests (no code changed).
