# T-304 – Multi-row INSERT in the database writer

**Status:** skipped (16 Dec 2026, chain row 12). No code changed.

## Goal

Review R-22: write catalogue rows with fewer statements to shorten the "database written" step on weak devices.

## Affected files (if it were done)

`CatalogWriter.kt` (`add`, one `insItem.executeInsert()` per row), `CatalogLogic.kt` (`INSERT_ITEM`).

## Decision: skipped

The plan (`T-298-weak-device-playlist-import.md`, T-304) says: measure the "database written" and "insert" lines of `SpeedLog` after T-300 first and implement only if the insert is still a large share.

1. **No measurement exists.** The maintainer's figures from the weak device after T-300 are not in the repository. The condition of the plan is not met.
2. **The expected gain is small.** `insItem` is one compiled statement reused inside one transaction. Each row costs 26 bind calls (JNI) plus one execute. A multi-row `VALUES (...),(...)` statement binds the same number of values, so the bind calls do not shrink; only the execute and step calls per row do. SQLite allows 999 variables per statement (older Android versions), so at most 38 rows per statement.
3. **The risk is on the database write path.** Rows have optional bindings (year, quality, ranks only for movies and series), placeholder ranks equal to the rowid, the live range, the counters and the episode row per series. A batch buffer needs a flush on every error and stop path (`ParseStop`, `finish`). A mistake damages the catalogue database that every screen reads. The benefit is not measured, so the balance (CLAUDE.md section 14) is against it.

## Reopen when

A "database written" line from the weak device after T-300 shows the insert as a large share of the load. Then: batch of up to 38 rows (26 columns, limit 999), a JVM test for the batch SQL builder in a `*Logic.kt` file, and the register entry for the written rows.

## Documentation

This file, the chain table row, `WORK_STATE.md`. No CHANGELOG line (no change for users), no register entry (no behaviour changed).

## Test results

None needed: no code changed.
