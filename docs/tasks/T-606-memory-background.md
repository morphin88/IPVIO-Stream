# T-606: Memory and background work

Status: done, not device tested.

Goal: less memory and main-thread work, nothing visible. Findings S1-22 (= S9-12), S10-15, S11-13 (rest), the `PreviewRow.kt` point of T-585 (S1-11 left out).

Files: `Mem.kt`, `WatchNext.kt`, `SeriesMod.kt`, `LazySeries.kt`, `PreviewRow.kt`, new `MemoryKeepLogic.kt`, new `MemoryKeepLogicTest.kt`.

## Done

- S1-22: the pass over the list for Watch Next runs on its writing thread. With Watch Next off it did not run before either.
- S10-15: the "last modified" dates are freed on a memory trim; a read that overlaps a save or trim is not kept.
- S11-13: on a memory trim and on a new list (`ScreenCaches.clear`) only the three series used last keep their episodes; the others are loaded again when opened. `LazySeries.clear()` (no caller) is replaced by this, because a full clear could drop the open series.
- PreviewRow: the Discover pool it loaded is freed again when Discover was not visited.

## Left out

- S1-11: the German addition to the stored crash kind. Proposal: `ImportFiles.crashText` replaces " (Speicher voll)" in the report text; that file is not in this task, the stored text stays.
- S21-08 (unused `Mem.imageDecoders`): as asked.

## Test results

Run once for T-604, T-605 and T-606 together: `testDebugUnitTest` and `assembleDebug` successful, 585 classes, 4463 tests, 0 failures, 2 skipped. behaviour-check: 1 older marker moved (B-408, see T-605). protected-check against `origin/audit/night-2026-12-24`, ui-check, focus-check, untranslated-check and english-check: no finding. No device test, no pictures, no measurement.

## Texts for the shared files

### CHANGELOG.md

- Less memory use and less work when leaving the app.

### docs/BEHAVIOUR-REGISTER.md

### B-886 Freed memory is loaded again when needed (T-606)
- Expected: after a memory shortage or a new list, an opened series shows its episodes and Resume works; Watch Next and the recommendation row are updated when leaving the app.
- Marker: `LazySeries.trim()` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Marker: `SeriesMod.trim()` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Marker: `if (DiscoverSession.profile < 0) DiscoverPool.release()` in `app/src/main/java/com/ipvio/stream/PreviewRow.kt`
- Device test: play an episode, press Home, check Watch Next and the recommendation row, return and resume; sort series by "Last modified".
- **not device tested**

### docs/TESTING.md

| T486 | Memory: series kept after a trim, stale reads dropped (`MemoryKeepLogicTest`) |

### docs/WEBSITE.md

No page affected.

### docs/tasks/WORK_STATE.md

T-606 done (branch `audit/night-2026-12-24-t604`), device test open (B-886).
