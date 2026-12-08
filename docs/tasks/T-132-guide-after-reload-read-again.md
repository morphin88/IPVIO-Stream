# T-132 – TV guide after a database-mode reload: room for the guide, and the stored copy read until it is complete

Status: **done: option A and B on `feature/T-108-playlist-database`; automatic device test on 13945ae PASS (21/21, 5/5), 2026-12-04. Manual device steps (screens, real Fire TV) still open.**
Branch: plan on `claude/charming-turing-9fg6nb` (from `feature/T-108-playlist-database` 20cb773). The implementation goes onto
`feature/T-108-playlist-database`, the branch the automatic device test (T-110) watches.
Depends on: T-108 (database mode, F37, F42, F43, F47), T-110 (automatic device test). Follow-up option B (below) only if this
task does not make the device test pass.

## Problem

Automatic device test (T-110) on 2026-12-04, emulator with a 268 MB heap, 163,796 titles in memory:

- Phase 1 FAIL in 2 of 21 checks: "reload: guide there afterwards" and "cancel: guide back", both 67 of 2,920 channels, also
  after 300 s.
- Phase 2 (restart) PASS: guide 2,920 channels.

Diagnostics of the restart (maintainer, 2026-12-04):

```
10:52:36  Start: stored list 163796 items read in 9139 ms …
10:52:42  Guide: stored copy used, 965 channels, read in 914 ms, 19 min old
10:53:12  Guide: stored copy read again after memory got free, 1518 channels
10:53:44  Guide: stored copy read again after memory got free, 2920 channels
```

The Diagnostics lines of the reload in phase 1 are **not available yet** (console log on the maintainer's PC). The cause below
is read from the code and from the restart lines; it is confirmed for the restart, **unverified** for the reload.

## Cause (from the code)

1. On a heap below 400 MB a reload frees the guide at once (`PlaylistStore.slimForReload` → `releaseGuide`, F43).
2. After the reload (or after a cancel, `restoreAfterSlim` → `restartGuide`) `Xmltv.start` reads the stored copy
   (`EpgCacheLogic.read`). Every 2,000 shows it checks the heap after a real collection (`GcGate.tight(0.70)`, F39) and stops
   above 70 %. 67 channels × about 30 shows ≈ 2,000 shows: the read stopped at its first check.
3. The stored copy is read again at most 3 times, 30 s apart (F42, loop `while (cur.truncated && tries < 3)` in `Epg.kt`).
   About 30 s after the reload `topUpLater` (F53) puts the whole window into memory (110,727 → 163,796 titles), so the heap
   does not get freer during these 90 s. After the third try nothing reads the guide again until the next app start.
4. The stored file is not changed: only a download writes it, and the restart read 2,920 channels from it.

At the restart the same loop needed 2 of its 3 tries: it is close to the limit there too.

Side finding: the loop also runs 3 useless reads when the stored copy itself was saved as cut (the flag `truncated` mixes
"saved as cut" and "this read stopped for memory").

## Goal

After a database-mode reload, a failed reload and a cancelled reload, the full stored guide is shown again as soon as the memory
allows it, not only after the next app start.

## Plan (option A)

| File | Change | Reason |
|---|---|---|
| `app/src/main/java/com/ipvio/stream/EpgCacheLogic.kt` | `Data` gets `stopped: Boolean = false` (set only by `read` when `stop()` ended it; not written to the file, the file format and `VERSION` stay). New pure `retryDelayMs(attempt: Int): Long?`: 30 s for tries 1 to 3, then 60 s, then 120 s, until about 15 min in total; `null` = stop. | Separates "this read stopped for memory" from "stored as cut"; the schedule becomes testable on the JVM. |
| `app/src/main/java/com/ipvio/stream/Epg.kt` (`Xmltv.start`, `ONLY_CACHE` branch only) | The F42 loop runs while `cur.stopped` and `retryDelayMs(tries)` is not null (before: while `cur.truncated` and `tries < 3`). Each try waits `Calm.await()` after the delay (key presses first). Unchanged: `isActive` and `urlsKey` checks, a read replaces the guide only when it has more channels. One new Diagnostics line when it gives up: `Guide: stored copy still read only in part after N tries, X channels (memory)`. | The tries now cover the time of `topUpLater` and the following minutes; a copy stored as cut is no longer read again for nothing. |
| `app/src/test/java/com/ipvio/stream/EpgCacheLogicTest.kt` | New tests: a stopped read is `stopped` and `truncated`; a copy stored as cut and read in full is `truncated` but not `stopped`; `retryDelayMs` gives 30 s three times, then grows, and ends after about 15 min. | CLAUDE.md section 17. |
| `docs/BEHAVIOUR-REGISTER.md` | B-062: expected text "comes back from its stored copy within seconds" becomes "… as soon as memory allows, the app tries again for about 15 minutes"; new marker on the retry loop. | Section 7a. |
| `CHANGELOG.md`, `docs/tasks/T-108-playlist-database.md` (row F59 pointing here), `docs/tasks/WORK_STATE.md` | Entry. | Section 7, 8. |

Not changed: `PlaylistStore.kt` (`releaseGuide`, `restartGuide`, `topUpLater`), the network path of `Xmltv.start` (download
and parse), the guide file and its format, `AutoTest.kt` and its checks, UI texts.

Dropped from the first idea ("read again once the whole window is shown"): `topUpLater` runs 30 s to about 1 min after the
reload, inside the new tries; a separate start from `PlaylistStore` would add a second path for the same thing.

## Acceptance criteria

- Automatic device test (T-110), phase 1: "reload: guide there afterwards" and "cancel: guide back" PASS; phase 2 stays PASS.
- Diagnostics after a reload shows `Guide: stored copy read again after memory got free, <full count> channels`.
- A stored copy saved as cut is read once, not 4 times (no `read again` lines for it).
- JVM tests of `EpgCacheLogicTest` pass; behaviour check 0 missing.

## Risks

- **Heap stays above 70 % after the whole window is in memory:** then the tries end after 15 min with the guide still short.
  The new Diagnostics line shows it; next step is option B.
- **Cost of a try:** one read of the stored copy (914 ms at the restart above) and at most one forced collection (`GcGate`,
  at most every 5 s). About 12 tries in 15 min, each after a quiet moment (`Calm.await`). Ends as soon as the guide is complete.
- **A new start meanwhile** (other playlist, reload, `release`) cancels the job: the loop checks `isActive` as before.
- EPG is a protected area (CLAUDE.md section 5): the maintainer approved this plan on 2026-12-04.

## Option B (implemented 2026-12-04 after the test of option A)

Maintainer order after the automatic test of 9b17a4e (see Test results).

| File | Change | Reason |
|---|---|---|
| `app/src/main/java/com/ipvio/stream/CatalogModeLogic.kt` | `GUIDE_ROOM_SHARE = 0.5`, `windowBudget(budget, maxHeap)`: below 400 MB of heap (`freeGuideOnReload`) the window gets half the budget. | Measured: 40.8 MB of movies and series beside the whole guide worked (first load), 82.6 MB did not (reload, restart). Half the budget = 41.3 MB. |
| `app/src/main/java/com/ipvio/stream/PlaylistStore.kt` | `windowBudget()`; used by the parse window (`buildOnce`, via `refreshBudget`), the window read after a reload (`readWindow(wb)`, the quarter fallback stays `budget / 4`), `topUpLater` and `windowFromDb`; the Diagnostics mode line shows the window budget. `budget()` itself is unchanged, so the decision "fits in memory or database mode" and the language checks stay as they were. | One rule for every way the window is chosen; a restart reads the window stored by the last load, so it gets the same size. |
| `app/src/main/java/com/ipvio/stream/AutoTest.kt` (test build only) | Phase 2 check "restart: guide there, not cut": waits up to 5 min for a guide that is not cut (before: more than 0 channels and no read running). | A guide cut for memory passed before; with option A a read can run for up to 15 min. |
| `app/src/test/java/com/ipvio/stream/CatalogModeLogicTest.kt` | Tests for both heap sizes. | Section 17. |

Visible to users on devices with less than 400 MB of app memory: about 110,000 instead of 164,000 titles of this list in memory
after a reload or restart. All titles stay available: Browse, categories and search read the database; Home rows are built
from the titles in memory. Larger heaps are unchanged.

Before B, this section said:

On a heap below 400 MB the window budget of the database mode keeps room for the guide (estimate from the stored copy's size),
so fewer titles stay in memory after a reload; the rest still comes from the database. Visible to users (thinner lists in
memory), therefore not part of this task.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-062), `docs/tasks/T-108-playlist-database.md` (F59), `docs/tasks/WORK_STATE.md`.

## Before implementing

- If available, the Diagnostics lines `Guide:` and `Database mode:` of the phase-1 reload from `autotest-console.txt`
  (confirms step 2 and 3 of the cause).

## Device test steps

Automatic: the PC watcher (`t108-watch.sh`) runs T-110 on the new commit; the report lands in `device-reports`.

By hand (emulator 512 MB, test build):
1. Add the large playlist, wait until Settings > Diagnostics shows the full guide.
2. Settings > Playlists, reload the playlist. Wait 5 min. Diagnostics: "Schedule (EPG)" shows the full channel count; the log
   has `stored copy read again after memory got free` with the full count.
3. Reload again and cancel it while it reads. Same check as step 2.
4. Restart the app: guide complete within about 1 min (as before).

## Test results

Option B (2026-12-04):
- JVM: `CatalogModeLogicTest` 14/14 passed (2 new), compiled with kotlinc 2.0.21 together with the pure files it needs
  (`Models.kt`, `CatalogLogic.kt`, `LoadLogic.kt` and others without Android imports). Not run with Gradle.
- `PlaylistStore.kt`, `AutoTest.kt`: syntax check with kotlinc, no syntax errors. CI and the PC watcher build them.
- Behaviour check: 162 markers, 0 missing (B-062 marker changed from `readWindow(budget)` to `readWindow(wb)`, new marker); English and protected checks clean.
- Device, automatic test on 13945ae (2026-12-04, emulator 268 MB heap, report `device-reports/reports/` of 14:18): **PASS**,
  phase 1 21/21, phase 2 5/5. "reload: guide there afterwards" 2,920 of 2,920 channels after 2 s, "cancel: guide back" 2,920 of
  2,920 after 4 s, "restart: guide there, not cut" 2,920 channels, cut=false. Diagnostics: `110728 titles in memory (41.3 MB of
  82.6 MB budget)`; `Guide: stored copy used, 2920 channels, read in 1365 ms` after the reload (no retry needed).
- Not covered by the automatic test: Home rows with the smaller window, screens and focus, a real Fire TV device.

Option A:

- JVM: `EpgCacheLogicTest` 14/14 passed (4 new), compiled with kotlinc 2.0.21 together with `EpgCacheLogic`, `CatchupLogic`,
  `EpgMatchLogic`, `LangTagLogic`, `ParentalLogic` and a stub of `Kind` (`Models.kt` needs Android). Not run with Gradle.
- `Epg.kt`: syntax check with kotlinc, no syntax errors (the type errors come from the missing Android classpath). CI builds it.
- Behaviour check: 161 markers, 0 missing (new marker in B-062). B-031 and B-062 test steps: not run (device only).
- Device (automatic test on 9b17a4e, 2026-12-04, emulator 268 MB heap): **not solved.** Phase 1 FAIL 2 of 21 (same two
  guide checks, 67 of 2,920 channels after 300 s); phase 2 FAIL 1 of 5 ("restart: guide there", 1,335 channels). The report on
  `device-reports` was empty because a second emulator broke adb during phase 2; the result files were copied from the
  emulator by hand.
- Reading of that run: the reload used the whole budget at once (163,796 titles, no quarter, so `topUpLater` did not run);
  `stored copy used, 67 channels` at 11:58:10 and no `read again` line in the 6 min until the next reload: every retry stopped
  at the same point, the heap stays above 70 % with that window in memory. After the restart the same (1,335 channels, no
  `read again` line; `Database live test … not read (memory check)` also says the heap is full). Option A does not help on this
  device; option B is needed.
- Side effect of A in the test: `Xmltv.busy` stays true while the retries run (up to 15 min), and the phase 2 check
  `guideOk()` waits for `!busy`; before A it would have passed with 1,335 channels (it checks only for more than 0).

## Implementation notes

- As planned. Retry schedule: 11 tries at 30, 30, 30, 60, 60, 60, 120, 120, 120, 120, 120 s (870 s in total).
- `Calm.await()` waits at most `CalmLogic.START_WAIT_MAX_MS` per try, so key presses only delay a try, never stop it.
