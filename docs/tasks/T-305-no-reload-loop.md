# T-305 - No endless reload loop after a low-memory end

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 3 (`docs/tasks/CHAIN-weak-devices.md`); plan in `docs/tasks/T-298-weak-device-playlist-import.md`.

## Goal
A load that was ended by the system (low memory, crash, power) and is continued automatically does not repeat the same heavy load. The continued attempt runs lean at once and the other background work waits for it.

## Files
- `LoadLogic.kt`: `leanResume(attempts)` (attempt 2 or later).
- `CatalogModeLogic.kt`: `leanLoad(..., resumedAfterEnd)`.
- `BgWorkLogic.kt`: `LIST_WAIT_RESUMED_MAX_MS` (15 min), `keepWaiting(..., resumedLoad)`.
- `PlaylistStore.kt`: `leanResume` flag set in `loadInner` (resumed and attempt 2 or later), cleared in `load`'s `finally`; `buildOnce` passes it to `leanLoad`; Diagnostics line.
- `MainActivity.kt`: `awaitListIdle` passes the flag (genre detection, search index, movie source index wait longer).
- Tests: `LoadLogicTest`, `CatalogModeLogicTest`, `BgWorkLogicTest`.

## Decisions
1. **Trigger is the attempt counter, not the exit reason.** `ApplicationExitInfo` exists only on Android 11+ (not on Fire OS 7) and is read asynchronously; `Pending.attempts > 1` is stored already, works everywhere and also covers crashes and power loss.
2. **`MAX_AUTO` stays 3 and `autoResume` is unchanged.** The loop is already bounded; the harm was that every attempt was equally heavy. With lean attempts 2 and 3 the load usually finishes. A new stop with a message would need a new UI string (translation keys, protected area).
3. **Background work waits up to 15 min (not 2 min) while a continued load runs.** Reason: a weak device needs minutes; the wait still ends, so a hanging load cannot stop the work for good.
4. **No storage change.** No key, file or backup name touched; the flag lives in memory only.

## Acceptance (device)
Diagnostics after an end during a load shows "continued load (attempt 2), lean mode"; the load finishes or ends with one "list read and parsed" line; a start by hand is not lean unless the device is weak.

## Risks
- A continued load on a normal device writes only the shown languages; a language change then needs a new load (same as T-301 on weak devices).
- Real kill behaviour on the weak device is **unverified**.

## Test results
`BgWorkLogicTest` (2 tests) and the `leanResume` rule: 4/4 with kotlinc 2.0.21 + JUnit 4.13.2 (stubs for `PlaylistError`, `ParentalLogic`, `Kind`). The new `leanLoad` assertion in `CatalogModeLogicTest` and the whole `LoadLogicTest` were not run here (need more stubs). behaviour-check, english-check, protected-check, ui-check: see below. Not run: Gradle, device.
