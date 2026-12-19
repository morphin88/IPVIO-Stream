# T-307f - Start work one after the other on weak devices

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 10; plan in `docs/tasks/T-307-home-start-memory.md`.

## Goal
On a weak device the first frame and the stored list read get the CPU before the cover index and the update jobs.

## Files
- `StartupLogic.kt`: `indexKeepsWaiting`, `updaterDelayMs`, constants, `StartGate.listRead` (memory only).
- `MainActivity.kt`: `weakStart` (same rule as `CatalogModeLogic.weakWindow`), flag set when the list read ends, index thread waits, updater thread sleeps first.
- `StartupLogicTest.kt`: 4 new tests.

## Decisions
1. **What is moved:** the TMDB cover index (waits for the list read, at most 6 s) and `updater-apply` (8 s after the first frame, before the 15 s update check). **Not moved:** `Lang.prewarm` (the first frame needs the dictionary; a later start would push the parse onto the main thread) and `Trending.loadStored` (small file, T-285e, needed before the first screen).
2. **Index waits for the list read, not for the first Home rows (U1):** Home waits for the index only 1.5 s and `INDEX_WAIT_MS`; waiting for U1 would make every first row appear without covers. A 6 s cap keeps a stuck list read from holding the index back for good.
3. **Weak = tier 0 or heap up to 256 MB** (`CatalogModeLogic.weakWindow`), not the "Device performance" setting. Reason: it is known in `onCreate` before `DevicePerf.init`, and it is the same rule as the small start window.
4. Not touched: `Calm` (key-based waiting) - the 8 s delay is fixed and short; the update check later still waits for calm as before.
5. No stored value, no new string.

## Acceptance (device)
Weak device: U1 not later than before, "stored covers ready" later but present, update check and backup still run. Other devices unchanged.

## Risks
Covers and ratings of the first rows appear a moment later (rows update when `indexReady` turns true). Measurement before/after open.
