# T-301 - One parse per load

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 2 (`docs/tasks/CHAIN-weak-devices.md`); plan in `docs/tasks/T-298-weak-device-playlist-import.md`.

## Goal
A memory-tight load never starts the parse again (before: `ParseStop`, then `AllLangsFull` / the database retry in `build`, up to three parses).

## Files
- `CatalogModeLogic.kt`: `Window.dropVod()` / `vodOff` (drop every kept movie and series, keep none from then on; live and user titles stay), `leanLoad(tier, maxHeapMb)`, `LEAN_HEAP_MB` = 256.
- `PlaylistStore.kt`: `dbGuard` calls `dropVod` after the cache release fails to relieve the heap and before `ParseStop`; `buildOnce` sets `all = false` on a weak device (`leanLoad`).
- `CatalogModeLogicTest.kt`: four new tests.

## Decisions
1. **Last step before `ParseStop` is `dropVod`, not a smaller floor.** Reason: the window floor (200 per kind) can still be too much on a 192 MB heap; dropping all movies and series needs no new parse because the database already holds every row. `ParseStop` stays only when live channels alone are too much.
2. **Weak device = `Mem.tier == 0` or heap at most 256 MB.** Reason: reuses the existing tier (1.5 GB or less, low-RAM flag) plus the heap value of the plan; no new setting.
3. **Weak device writes only the shown languages from the start.** Reason: `AllLangsFull` was the second parse; the existing fallback path (`allLangs = false`) already works. Cost: a language change there needs a new load (as before F10), documented in B-309.
4. **No change of stored data.** No key, file or backup name touched.

## Acceptance (device)
Diagnostics: at most one "list read and parsed" line per load; the T-134 list loads on the weak device or an emulator with a 192 MB heap; own titles still show.

## Risks
- Home rows and the Movies / Series pages read from the database after such a load (T-287 to T-291 paths); slower than from memory. Whether every screen copes with a window without movies is **unverified** (the plan's "window falls back to live channels plus user's titles" is the VesperTV approach).
- Language change on a weak device needs a new load.

## Test results
- `CatalogModeLogicTest` 27/28 with kotlinc 2.0.21 + JUnit 4.13.2 (not Gradle), stubs for `Item`, `Kind`, `CatalogLogic`, `PlaylistLogic`. The four new tests pass; the one failure (`reloadLinesCarryRealNumbers`) is caused by the stub of `CatalogLogic.mb` (returns Long, real code a String), not by this change.
- behaviour-check 905 markers, 0 missing (B-309 markers added); english-check and protected-check against the previous commit clean; ui-check 0 over baseline.
