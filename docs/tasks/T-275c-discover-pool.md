# T-275c: IPVIO Discover candidate pool (not visible)

- **Status:** implemented on branch `claude/t-275-discover` (from `claude/vesper-refactor` d42e2f12 with T-275a/b merged in, decision of the maintainer of 17 Dec 2026: Discover is finished on this branch without waiting for Vesper in `dev`). No pull request (on request). Not called by the app yet: no menu, screen, dictionary row or call from `MainActivity`.
- **Parent:** T-275 IPVIO Discover. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`, sections 2a, 3, 5, 7. Previous step: `docs/tasks/T-275ab-discover-logic-and-store.md`.
- **Depends on:** T-275a (`DiscoverLogic.Candidate`), T-275b (`DiscoverPrefsLogic.FILE`). Used by T-275d (`DiscoverPool.off` when the main switch goes off) and T-275f (`DiscoverPool.get`, `topUp`, `release`).

## Goal

The list of playlist titles Discover may pick from, built from the TMDB slim index and resolved to playlist items in the database mode and in the memory mode, cached per playlist, with the runtime top-up and cancel, and blocked when the main switch is off. Light on a Fire TV stick: nothing at app start, background threads only, no copy of the whole list, bounded sizes.

## Facts from the code used here (checked on the branch, 17 Dec 2026)

- The slim index (`MetaRepo`, `files/meta3/_slim.idx`) is keyed by `Item.mk` (`KIND|title|year`) and is in memory once loaded; `MetaRepo.knownKeys()` gives the keys, `MetaRepo.cached(item)` the slim `Meta` (genre ids, rating, votes, runtime only after a detail request).
- Database mode (`PlaylistStore.dbKey != null`, the default since T-272): `Catalog.byMks(keys)` reads every entry of these title keys from `pl_<key>.db` (all languages and qualities). Home's Top lists and the T-291c genre groups read the same way (`HomeDb.lists`). `PlaylistStore.shownFilter()` applies the filters of the in-memory list. The plan named `DbMatch.lookup()` (title-name matching); `byMks` is the direct path because the slim keys are the item keys, so it is used instead.
- Memory mode: `PlaylistStore.channels` is the whole shown list (already filtered).
- The database stamp `Catalog.counts.keysStamp` changes with every new database content.

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/DiscoverPoolLogic.kt` | new, no Android imports: limits (`MAX_POOL` 12,000, `CHUNK` 400, `TOP_UP_MAX` 30), gate (`mayBuild` = main switch and key), movie and series keys, candidate from a title and its metadata (needs a TMDB match and a genre), one entry per TMDB title with the best language (`Collector`), cap by weighted rating, validity stamp and `stale` rule, cache file format (encode, decode, damaged lines skipped), top-up ids and runtime merge, English Diagnostics lines |
| `app/src/main/java/com/ipvio/stream/DiscoverPool.kt` | new: `get(c, on)` (build or read on `BgWork.io`, shared by parallel callers), `off()` (cancel and free), `release()` (free memory), `topUp(c, on, ranked)` (detail requests through `MetaRepo.extended`) |
| `app/src/main/java/com/ipvio/stream/Profiles.kt` | `SCOPED` gets `DiscoverPrefsLogic.FILE`: deleting a profile also clears its `ipvio_discover_p<ID>` (open point of T-275b). Nothing renamed; profile 0 is never deleted |
| `app/src/test/java/com/ipvio/stream/DiscoverPoolLogicTest.kt` | new, 15 tests |
| `docs/TESTING.md` (T182), `CHANGELOG.md`, `docs/tasks/WORK_STATE.md` | docs |

## How the pool is made

1. `get(c, on)`: with the main switch off a Diagnostics line "Discover off, skipped" is written, a running build is cancelled and the pool in memory is dropped; nothing is read or requested. Without a TMDB key (`MetaRepo.enabled()`) nothing happens either.
2. Stamp now: source (`db:<playlist key>:<keysStamp>` or, in the memory mode, `mem:<list identity>:<size>`), filters (hidden languages, parental control, ignored-categories version), number of movie and series keys with metadata.
3. The pool in memory is reused while `stale` is false. A build already running for the same stamp is awaited, not started twice.
4. Database mode: the cache file is read when its stamp is still valid. Otherwise the keys are read from the database in steps of 400 (`Catalog.byMks`), each entry passes `shownFilter`, then the slim metadata gives a candidate; one entry per TMDB title (best language of `LangVersions.pref()`), capped to 12,000 by weighted rating. Each step checks cancel and the heap (stops at 70 %, no file written).
5. Memory mode: one walk over `PlaylistStore.channels` (cancel and heap checked every 2,000 titles), same candidate rules; no file.
6. The file is written as a temporary file and renamed; pool files of other playlists are removed. Diagnostics line "Discover pool: N titles from M titles with metadata (database|memory) in X ms".

**Rebuild rule:** other playlist content or filters, or the titles with metadata grew by 10 % or 1,000 (whichever is smaller; the genre detection went on). Fewer titles with metadata do not force a rebuild.

**Not filtered at build time on purpose** (they change without a new pool; T-275f filters per request): private categories (`PrivateCats`, by `group`), watched titles and "not interested" (`DiscoverLogic.Exclusions`), adult titles when parental control is switched on later (`Exclusions.adultOff`; parental control is also part of the stamp).

## Stored data (new, nothing renamed)

- File `files/discover/pool_<playlist key>.tsv` (playlist key = `PlaylistStore.key(url)` as unsigned number), database mode only, at most one file. Header `ipvio-discover-pool<TAB>1<TAB><metaCount><TAB><source><TAB><filters>`, then one line per title: item id, `t`/`m`, TMDB id, genre ids, runtime, rating, votes, group, title. A cache only: deleting it costs one rebuild. About 1 MB for 12,000 titles.
- Not in `Backup.NAMES` and not meant to be (a cache; T-275h adds only `ipvio_discover`, decision D5).
- No existing file name, preference name or key changed.

## Acceptance criteria (of c)

1. Main switch off: no build, no read, no request; a running build stops; log line "Discover off, skipped". Met in code (`get`, `off`); `mayBuild` tested. Not run on a device.
2. Only titles of the shown playlist: database mode reads the database of the shown playlist with its filters; memory mode the shown list. Met in code; not run on a device.
3. Output carries playlist item ids; TMDB ids are only for matching. Met (test `poolFeedsTheEngine_itemIdsOnly`).
4. Bounded: pool at most 12,000 entries, top-up at most 30 requests, database read in steps of 400. Met (tests for cap and top-up; constants).
5. Nothing at app start: there is no caller yet; T-275f calls `get` when the screen opens. Met (no call site; `grep DiscoverPool` finds only the new files).
6. Cache is rebuilt when the playlist, the filters or the metadata change clearly. Met (test `stale_*`).

## Test results

- `DiscoverPoolLogicTest` 15/15, together with `DiscoverLogicTest` 19/19 and `DiscoverPrefsLogicTest` 12/12 (46/46), kotlinc 2.0.21 and JUnit 4.13.2. Gradle not run.
- `DiscoverPool.kt` compiled with kotlinc 2.0.21 against small stubs of the app classes it uses and the bundled kotlinx-coroutines jar (type check only, no Android classpath): no error. `Profiles.kt` change not compiled here (one list entry, a `const val` of the same package).
- `behaviour-check.sh` 905 markers, 0 missing; `english-check.sh origin/claude/vesper-refactor` no finding; `protected-check.sh origin/claude/vesper-refactor` only the new name `ipvio_discover` (from T-275b, reason D1); `ui-check.sh` 0 over baseline.
- CI `build.yml` run 49999131567 on d1bc8070 (unit tests and debug build): green.
- No register entry: nothing user-visible (CLAUDE.md section 7a). Profile delete now also clears the Discover file of that profile; that file is not written by anything yet.

## Open points

- **Measurement:** time and heap of the first build on the maintainer's large list (database mode, Fire TV stick) are not measured. The Diagnostics line gives the time; take it when T-275f exists.
- **Auto update** (`autoUpdate`, default off): rebuilding after a playlist update is not wired; the pool is checked against the stamp when Discover opens, so it is never stale, only possibly slower on the first open after an update. Wire it in T-275f if the first open is too slow (call `DiscoverPool.get` after a playlist load when `on && autoUpdate`).
- **Transient memory during a build:** before the cap, one candidate per TMDB title with metadata is held (up to about 66,000 small entries for a list above 60,000 titles). The heap check stops the build at 70 %.
- **Coverage line** (plan section 4, "metadata coverage low"): the share of titles with metadata is for the screen (T-275f); `stampNow` has the count of keys with metadata, the total comes from `PlaylistStore.dbVodTotal` or the list.
- T-275d must call `DiscoverPool.off()` when the main switch goes off; T-275f calls `release()` when the screen closes.
