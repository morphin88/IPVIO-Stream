# T-307a - Diagnostics line "Memory after Home"

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 6; plan in `docs/tasks/T-307-home-start-memory.md`.

## Goal
Numbers for every memory holder on Home (table in the plan), as the baseline for T-307b to T-307g.

## Files
- `HomeMemoryLogic.kt` (new, pure Kotlin): `Reading`, `line`, `DELAY_MS`.
- `HomeMemory.kt` (new): reads `Runtime`, `Debug.getNativeHeapAllocatedSize`, `Debug.MemoryInfo`, the window size (`PlaylistStore.unfilteredChannels().size`), `MetaRepo.slimCount()`, the Coil memory cache, `BillboardBake.count()/bytes()`, `PlaybackPrefs.homePreview`.
- `Meta.kt`, `BillboardBake.kt`: one read-only accessor each. `HomeScreen.kt`: one call after the U1 milestone.
- `HomeMemoryLogicTest.kt` (new): 3 tests.

## Decisions
1. **Trigger:** the existing U1 effect (first rows shown) starts a 3 s timer; `noteOnce` makes it once per process. Reason: the maintainer wanted the state after Home settled, and U1 already exists; no new hook in the start path.
2. **Thread:** the reading runs on a background-priority thread (`Debug.getMemoryInfo` is slow). Reason: no main-thread cost on a weak CPU.
3. **Window size** = `unfilteredChannels().size` (the list held in memory, before parental filtering). Reason: that is what holds the heap.
4. No storage, no UI string (Diagnostics lines are English only).

## Acceptance (device)
One "Memory after Home" line per cold start with all values; no second line after returning to Home.

## Risks
Almost none: reads only. `BillboardBake.bytes()` takes a snapshot of the 4-entry cache.
