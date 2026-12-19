# T-340 Main-thread stalls right after the start: measure, then fix what the code shows

- **Status:** measurement code and one small priority change in code, **not built, not device tested**. Register B-388, B-389; TESTING T207.
- **Dependencies:** T-339 (`StartPerf`, bench build), T-337 (`SportWatch.prewarm` off the Default pool), T-318b/c (`Calm`, `StartQueue`).

## Problem (maintainer measurement, Fire TV stick AFTKM, Android 11, bench APK of `ce885764`, 61,600 titles, 56,600 live channels, 1,758 categories)
Open is fine (Home rows after about 2.3 s). **Use right after the start is bad:** 83 to 88 % janky frames, main thread stalls up to about 2 s. The cause is unknown. (Sports Hub channel hints after 8 to 11 s are **not** part of this task; follow-up only: the channel match starts when the hub opens, see below.)

## Analysis (code at `ce885764`; earlier analyses in T-277, T-285*, T-307f, T-313, T-318*, T-339 not repeated)
Checked in `HomeScreen.kt` (composition path), `BgWork.kt`, `LiveGenre.kt`, `SportWatch.kt`:

| Candidate | Finding |
|---|---|
| `remember` blocks with `filter`/`take`/`sortedBy` over large lists in Home | **Not a large-list cost.** The blocks at lines ~520 to 545 and ~595 to 610 work on history, favourites, `take(30)` rows and trend lists (tens of items), not on the 61,600 titles. The heavy ones (`buildHome`, `HomeDb.lists`, `LiveHomeCache.build`) already run in `produceState` on `Dispatchers.Default`/`BgWork.io`. `HomeCache.get` is an identity compare. |
| Home recomposing when the snapshot is replaced by the full list | **Plausible, unverified.** `all` changes from the snapshot to the full list; `HomeCache` misses and `buildHome` runs off the main thread, but the result swaps all rows at once (one large recomposition). Only a stall line with a Choreographer/Recomposer callback at the time of `stored-list-read` will show this. |
| `snapCounts` (`typeCounts`) | One `SharedPreferences` string decode, small. |
| **Background jobs at normal priority 2.5 s after the list arrives** | **Found.** `LaunchedEffect(live)` ran `LiveGenre.split(live)` and `LiveBundleLogic.bundle(live)` on `Dispatchers.Default` (threads at normal priority, one per core) and `SportWatch.prewarm(live)` on `Dispatchers.IO` (normal priority). Each scans all 56,600 channels (regexes, sorting, allocation). On a 4-core stick that is the moment the user starts to move, and the threads compete with the main and render thread for CPU and add GC pressure. The app already has the answer to this: `BgWork.io` runs the same IO pool at nice 5 (T-093). These three jobs did not use it. |
| `StartQueue` jobs, guide load, `MetaRepo.loadIndex`, image decoding, live preview | Not changed; the stall log (step 1) will show whether they matter. |

## Step 1: measurement (test builds only, nothing changes for users)
| File | Change |
|---|---|
| `StallPerfLogic.kt` (new, pure) | looper line parsing, stall threshold (100 ms), line format, `Frames` (slow > 25 ms, frozen >= 100 ms, p90, p99). |
| `StallPerf.kt` (new) | `Looper.setMessageLogging` times every main-looper message and logs those over 100 ms (`stall at=<ms after process start> dur=<ms> <handler and callback>`); a `Choreographer` frame callback counts frame intervals for 30 s and writes one `frames first 30 s: ...` line. Same tag as `StartPerf`. In the build for users `start()` returns at once. No new dependency. |
| `MainActivity.kt` | one line: `StallPerf.start()` at the top of `onCreate`. |
| `tools/device-test/t340-main-thread-stalls.ps1/.cmd` (new, separate from `t339-start-perf.ps1` so the maintainer's local fix of that file merges without conflict) | three cold starts; per run: number, sum and longest of the stalls, the eight longest with their text, slow-frame %, frozen frames, gfxinfo janky %, GC pause lines; medians. `-Keys` presses arrow keys from +2 s to +22 s. **PowerShell script not run** (no PowerShell, no device). |
| `docs/quality/start-perf-howto.md` | how to run and read the new lines. |

`Trace.beginSection` marks were not added: the looper text already names the callback, and a mark in a composable adds an import and noise to protected start code without a number to justify it. Add them after the first stall list shows where.

## Step 2: fix the code justifies
`HomeScreen.kt`, `LaunchedEffect(live)`: the three jobs above now run on `BgWork.io` (the IO pool at nice 5) instead of `Dispatchers.Default` / `Dispatchers.IO`. Results are identical (same functions, same order, same locks). Reason: a CPU-heavy scan over the whole live list must not compete with the main thread at normal priority. `SportWatch.prewarm` stays off the Default pool (T-337): `BgWork.io` is `Dispatchers.IO` with a lowered priority, not another pool.
- **Expected gain: not measured.** It lowers the share of CPU these jobs take from the main and render thread; it does not shorten the jobs. If they are not the cause, the stall log will say so.
- **Risk:** low. Live TV opened within the first seconds waits for the same lock as before; the job now runs at nice 5, so that first open may finish a little later than before if the job has not ended. Nothing is stored; no key or file changes.
- **No JVM test:** the change is a dispatcher choice in a composable (device-only behaviour); the moved functions are unchanged. Manual steps: B-389.

## Plan for larger steps (not implemented, decision for the maintainer after the stall list)
| # | Idea | Expected gain (**not measured**) | Risk |
|---|---|---|---|
| Q1 | Run `LiveGenre.split`, `bundle` and `SportWatch.prewarm` only after `Calm.await()` (no key for a while) or after the first 30 s | Removes the CPU competition during the first seconds completely | Medium: Live TV opened early waits for the job on its own thread (cold), so the first Live TV open could be slower; visible effect on users, needs approval |
| Q2 | Replace all Home rows of the snapshot by the full list in smaller steps, or keep the row objects when the visible titles did not change | Smaller recomposition at `stored-list-read` | Medium: Home is the first screen; identity rules of T-285; do after the stall list shows a Recomposer stall there |
| Q3 | Image decoding at start: smaller bitmap sizes for the first rows | Unknown | Low to medium; see T-307c |
| Q4 | Sports Hub channel hints take 8 to 11 s (follow-up, **not part of T-340**): the channel match starts when the hub opens. Start it earlier on a calm moment (the old T-322 step 2) | Hints earlier | Competes with the start; needs the stall numbers first |

## Acceptance
- Test build: `adb logcat -d -s StartPerf:D` shows `stall ...` lines (if any) and one `frames first 30 s` line after 30 s.
- Script: `SUMMARY.txt` as in `docs/quality/start-perf-howto.md`.
- App behaves as before; Live TV and Sports Hub results are the same.

## Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `StallPerfLogicTest` 7/7.
- Not run: Gradle, device, the PowerShell script.

## Decisions for the maintainer
1. Install the bench APK of the merge commit, run `t340-main-thread-stalls.cmd` (3 cold starts; once more with `-Keys`), send `SUMMARY.txt`. Compare janky % with the 83 to 88 % before.
2. After the numbers: approve Q1/Q2 or name the stall that dominates.
