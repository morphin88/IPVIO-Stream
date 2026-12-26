# T-610: a new sort or filter choice ends the running pass

Status: done, not device tested.

Goal: the second half of S10-12 (`docs/audit/stage-10-movies-series.md`). In Movies and Series a new sort or filter choice did not end the pass for the earlier choice, so the passes ran beside each other. Same result and order, nothing visible.

Files: `BrowseScreen.kt`, new `StopTickerLogic.kt`, new `StopTickerLogicTest.kt`.

## Done

- The list pass (memory mode) and the database pass ask every 500 titles whether their result is still wanted and end if not. Checked at the filter and at each sort key.
- The database pass needs no change in `BrowseDb.kt`: the check sits in the filter it already calls per card.

## Not interruptible

The sorting step itself and the reading of the ids from the database run to their end. A sign of work while computing is a visible change and was not added.

## Test results

`testDebugUnitTest` and `assembleDebug` successful: 598 classes, 4521 tests, 0 failures, 2 skipped. behaviour-check (no missing marker), protected-check against `origin/audit/night-2026-12-24`, ui-check, focus-check, untranslated-check and english-check: no finding. No device test, no pictures (nothing on screen changes), no measurement.

## Texts for the shared files

### CHANGELOG.md

- Changing the sort or a filter in Movies and Series several times in a row no longer lets the earlier calculations run on.

### docs/BEHAVIOUR-REGISTER.md

### B-890 A new sort or filter replaces the running one (T-610)
- Expected: after several quick choices in Movies or Series the list shows the last choice, in the same order as when it is chosen alone.
- Marker: `val stop: () -> Unit = { ensureActive() }` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Marker: `passOf(key, req.db?.category == null, stop)` in `app/src/main/java/com/ipvio/stream/BrowseScreen.kt`
- Device test: open "All movies" on a large list, change the sort several times quickly, then set and remove a filter.
- **not device tested**

### docs/TESTING.md

| T490 | Sort and filter pass: same result with the cancel check, ends within one block after a cancel (`StopTickerLogicTest`) |

### docs/WEBSITE.md

No page affected.

### docs/tasks/WORK_STATE.md

T-610 done (branch `audit/night-2026-12-24-t610`), device test open (B-890).
