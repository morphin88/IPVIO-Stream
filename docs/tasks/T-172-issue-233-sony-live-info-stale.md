# T-172: Live event info stays old after restart on Sony Android TV (issue #233)

**Status:** option B approved by the maintainer and implemented (not compiled, not device tested). Earlier: analysed, plan only. The cause is not confirmed; it needs a device check and the Diagnostics log. A fix would touch the refresh bookkeeping (`PlaylistRefresh.markFor`), which needs the maintainer's approval (CLAUDE.md section 6).
**Issue:** #233, "Live event info stays old after restart on Sony Android TV until the playlist is updated by hand".
**Behaviour entries:** B entries for the refresh plan exist (search `refresh` in `docs/BEHAVIOUR-REGISTER.md`).

## Goal

After a restart the live event information (from the playlist or the guide) is current without a manual update.

## Checked on origin/dev (a791ba3)

- Startup: the stored list is shown first; the silent refresh runs only when `refreshDue` says so (`MainActivity.kt`, `SettingsLogic.refreshDue`, default daily at 04:00).
- Background job: `Updater.kt` / `UpdateWorker` (hourly) calls `PlaylistStore.refreshCacheOnly`; it marks the refresh only on success.
- The guide (`Epg.kt`, `EpgCacheLogic`): a stored guide younger than 12 h with the same channel signature is used without download; the worker does not download the guide.
- Open point from the issue: `PlaylistStore.loadInner` returns true when the stored list is shown, also if the download failed. Then `PlaylistRefresh.markFor` marks the day as refreshed although the new data did not arrive. This was not verified yet (code path around `loadInner`, `usedCache`, `ok`).

## Verified in a later session (code read, still no device)

- Open question 2 of the issue is answered: yes. `PlaylistStore.loadInner` ends the failed-download branch with `usedCache` (value `true` when the stored list is on screen), and `MainActivity` (startup `LaunchedEffect`) then runs `if (ok && !skip) PlaylistRefresh.markFor(ctx, u)`. A failed start refresh therefore counts as done for the day.
- A successful download already calls `markFor` inside `loadInner`, so the call in `MainActivity` only has an effect in the failure case. Memory stops (`ParseStop`) mark themselves on purpose and are not affected.
- Size of option B: about 10 lines. A pure function `StartupLogic.shouldMarkRefreshed(loadReturned, skipped, refreshError)` returning `loadReturned && !skipped && refreshError == null`, used in `MainActivity` instead of `ok && !skip`, plus 3 tests in `StartupLogicTest`. It was drafted and checked against `behaviour-check.sh` (367 markers, 0 missing), but not pushed, because this bookkeeping needs approval first (see Status). Ready to apply on approval; reserved IDs for it: B-163.

## Most likely reading (unverified)

Two things can combine: (1) the background worker does not run on that device (battery restrictions), and (2) a failed startup refresh still marks the day as done, so the next start skips the download until the next day. Both are consistent with "only after a manual update".

## Options

**A: verify first.** Check in the Diagnostics log whether the start refresh failed and whether `markFor` ran. No code change.
**B: do not mark the refresh as done when the download failed.** Small change in `loadInner`/`load` (return value and `markFor`), with a JVM test for the decision if moved to pure logic. Protected: the refresh and the stored list (CLAUDE.md section 5 and 6). Needs approval.
**C: guide cache shorter (for example 2 h) for live events.** Changes the guide cache; visible and affects load on the provider. Not recommended before A.

**Recommendation:** A, then B if the log confirms the failed start refresh marks the day as done.

## Affected files (for B)

- `PlaylistStore.kt` (`loadInner`, `load`), `MainActivity.kt` (the `markFor` call after `load`).
- Test: pure decision for "mark refreshed" in a `*Logic.kt`, JVM test.

## Open questions

1. Which device logs can the reporter send (Diagnostics export)?
2. Does the live event info come from the playlist or from the guide? The issue does not say.
3. Approve B after A?

## Test steps for the maintainer

1. On the Sony TV: close the app in the evening, open it the next day after 04:00. Note whether the live events are new.
2. Settings > Diagnostics: the start lines show whether a refresh ran and failed.
3. Disable battery restrictions for the app and repeat (tests the background job).

## Test results

- Checks run: code read on `origin/dev` (a791ba3). No build, no JVM test, no device test.

## Implementation

Files: `StartupLogic.kt` (`shouldMarkRefreshed`), `MainActivity.kt`, `StartupLogicTest.kt` (3 tests, not run), B-163, CHANGELOG. Checks: `behaviour-check.sh`. Not run: Gradle, tests, device.
