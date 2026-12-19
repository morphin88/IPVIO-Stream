# T-302 + T-307e - Lean start window on weak devices

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 4; plans in `docs/tasks/T-298-weak-device-playlist-import.md` and `docs/tasks/T-307-home-start-memory.md`.

## Goal
Memory held by the window does not grow with the list on a weak device, also at a first load (size unknown).

## Files
- `CatalogModeLogic.kt`: `smallStart(vodTotal, weak)`, `wholeWindow(.., weak)`, `weakWindow(tier, heapMb)` (= `leanLoad` without a resumed load).
- `PlaylistStore.kt`: `weakWindow()` helper; used in `windowBudgetFor`, `shrinkStoredLater` and the build budget.
- `CatalogModeLogicTest.kt`: two tests.

## Decisions
1. **Weak device = same rule as T-301** (tier 0 or heap up to 256 MB). Reason: one definition, no new setting.
2. **Other devices unchanged, also at a first load with unknown size.** Reason: a small list on a strong device would otherwise show a reduced window until `growStored` restores it; visible change without a memory problem.
3. **VesperTV's cap of 300 items per category is not ported.** Reason: it needs changes in every screen that keeps a category (unverified), outside "smallest change"; the small window already bounds memory. Open for a later task.
4. **No storage change.** The stored window file keeps its name and format; `shrinkStoredLater` rewrites it smaller on a weak device (existing mechanism, T-288).

## Acceptance (device)
Weak device: Diagnostics "Start: window of N titles" with N bounded for a small list too; Home, Movies, Series, Search, own titles work.

## Risks
Small lists on a weak device read Home rows and pages from the database (T-287 to T-291 paths, so far only used above 60,000 titles). Unverified for small lists.

## Test results
- The new rules (`smallStart`, `wholeWindow`, `weakWindow`) run as a copy of the three functions with JUnit: 2/2 (kotlinc 2.0.21, not Gradle, not the real test class). Not run: `CatalogModeLogicTest` as a whole, Gradle, device.
- behaviour-check 911 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline.
