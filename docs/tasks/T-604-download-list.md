# T-604: Download list: less work each second

Status: done, not device tested.

Goal: the same list, order and look with less work while a download runs. Finding S16-06.

Files: `DownloadStore.kt`, `DownloadUi.kt`, new `DoneListMemo.kt`, new `DownloadListSpeedTest.kt`.

## Done

- The stored list of finished downloads is decoded once per stored text (list page and detail page).
- `DownloadStore.Entry` is compared by content and the row callbacks keep their identity, so an unchanged row is skipped. What a row reads besides its entry (what it waits for, why it failed) is passed in by the list.

## Left out

- A lazy list for the rows: it changes the page layout and the cursor handling, not worth that risk for this gain.

## Test results

Run once for T-604, T-605 and T-606 together: `testDebugUnitTest` and `assembleDebug` successful, 585 classes, 4463 tests, 0 failures, 2 skipped. behaviour-check: 1 older marker moved (B-408, see T-605). protected-check against `origin/audit/night-2026-12-24`, ui-check, focus-check, untranslated-check and english-check: no finding. No device test, no pictures, no measurement.

## Texts for the shared files

### CHANGELOG.md

- The download list does less work while a download runs.

### docs/BEHAVIOUR-REGISTER.md

### B-884 The download list updates its changed rows (T-604)
- Expected: percent, size and state of a running or paused download keep changing; a waiting row shows what it waits for; a failed row shows the reason; Delete moves the cursor to the neighbour row, also inside a series.
- Marker: `data class Entry(val id: String` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `doneMemo.decode(` in `app/src/main/java/com/ipvio/stream/DownloadStore.kt`
- Marker: `rememberSame(rows.map` in `app/src/main/java/com/ipvio/stream/DownloadUi.kt`
- Device test: run two downloads and watch the percent; pause one; switch Wi-Fi off with "Wi-Fi only" on and check the waiting text; delete a row and an episode.
- **not device tested**

### docs/TESTING.md

| T484 | Download list: stored list decoded once, rows compared by content (`DownloadListSpeedTest`) |

### docs/WEBSITE.md

No page affected.

### docs/tasks/WORK_STATE.md

T-604 done (branch `audit/night-2026-12-24-t604`), device test open (B-884).
