# Start timing with the bench build (T-339)

Test builds only (debug and bench, `TestBuildLogic.allowed`). The build for users writes nothing.

## Why bench
The debug APK is debuggable, not R8-optimized and does not use the baseline profile. Its start time (cold start 6.5 s, Home rows 9.6 s on the Fire TV stick AFTKM) is not the time users see. The `bench` build type is optimized like the release (signed with the debug key, test app ID `com.ipvio.stream.test`); CI uploads it as the artifact `ipvio-stream-bench` only on manual runs of "Build APK" (Actions > Build APK > Run workflow, T-662): start it by hand on the branch you want to measure.

## Steps
1. Install the debug APK of a CI run once and add the playlist (as before). Then `adb install -r` the **bench** APK of the **same run**; the playlist stays (same signing key).
2. Run `tools\device-test\t339-start-perf.cmd` (optional `-StickIp <ip>`, `-Runs 3`, `-NoSports`). Do not touch the remote during a run. Per cold start it measures the three questions of the goal "the app opens and is usable at once":
   1. **Open:** `am start -W` time, first frame, stored list read, Home rows shown (lines `StartPerf`).
   2. **Usable right after the start:** arrow keys from 2 s after the start for 20 s; frame times from `dumpsys gfxinfo` (janky %, p90, p99, frames of 200 ms or more) and the `Choreographer: Skipped N frames` lines (a main thread that did not answer).
   3. **Sports Hub:** opened 45 s after the start by the test extra; time until the Overview shows games (`SportPerf shown`) and until all leagues are in (`all-leagues`). The hub must start on its Overview tab (Settings > Sports Hub).
3. Send `t339-start-perf-<date>-<time>\SUMMARY.txt` (one block per run and a median block).
4. Without the script: `adb shell setprop log.tag.StartPerf D` (Fire OS drops debug lines otherwise), `adb logcat -c`, start the app, then `adb logcat -d -s StartPerf:D`.

Standing check for `dev`: run it with a bench APK (manual run on `dev`) of every merge into `dev` that touches the start, Home or the Sports Hub, and keep the SUMMARY in `docs/quality/`. Compare medians with the run before.

## Lines (tag `StartPerf`; `at=` is milliseconds after process start)
| Line | Meaning |
|---|---|
| `onCreate-begin` / `onCreate-end` | start and end of `MainActivity.onCreate` |
| `onCreate steps: sum=N slow: a=N b=N` | main-thread time per init step (steps of 3 ms or more are listed, the sum includes all) |
| `step <name> N ms` | one line per slow step. `PlaylistStore.savedUrl (wait)` is the time the main thread waits for the playlist list that the `list-preread` thread reads |
| `first-composition-start` / `first-composition-applied` | first composition of the app, and when its changes were applied |
| `appcontent-inits-begin` / `-end` | the `remember` block of `AppContent` (settings, history, library, ...) in the first composition |
| `first-frame-drawn` | first draw of the window (same moment as the existing `Start:` line in Diagnostics) |
| `stored-list-read` | the stored list read at start has ended (`StartGate.listRead`) |
| `home-rows-shown` | Home showed its first rows (`StartGate.homeShown`, milestone U1) |

Not measured here: the large picture time and the full list time. Use the existing `Start:` and `Speed` lines of Diagnostics (see `docs/quality/fire-tv-t318-compare-2026-12-17.md`).

## Reading
- Gap between `onCreate-end` and `first-frame-drawn` = composition, layout and first draw.
- `first-frame-drawn` to `home-rows-shown` = the time the screen waits for the snapshot or the list.
- The process start to `onCreate-begin` gap is the system and class loading before the app code (not under app control).

## Main-thread stalls after the start (T-340)
Test builds only. `StallPerf` (started at the top of `onCreate`) writes two more kinds of lines to the same tag `StartPerf`:
| Line | Meaning |
|---|---|
| `stall at=N dur=N <handler and callback>` | one main-looper message that ran 100 ms or more. `at` is the end of the message in ms after process start; the text is what the looper prints (handler class and callback, for example a Compose `Recomposer`/`Choreographer` frame callback or a lambda of ours). |
| `frames first 30 s: total=N slow=N (P%) frozen=N max=N ms p90=N p99=N` | frame callback intervals from the process start until 30 s; slow = more than 25 ms, frozen = 100 ms or more. Written once. |

Run: `tools\device-test\t340-main-thread-stalls.cmd` (optional `-StickIp <ip>`, `-Runs 3`, `-Keys` for arrow keys from +2 s to +22 s). It does three cold starts and writes `t340-stalls-<date>-<time>\SUMMARY.txt` (stalls per run with the eight longest, slow-frame %, gfxinfo janky %, medians) plus the raw lines. Send that file.
Reading: a stall whose text names a `Choreographer` frame callback is composition/layout/draw work on the main thread (look at its `at=` against `home-rows-shown` and `stored-list-read`); a `Handler ... $$ExternalSyntheticLambda` is posted work; a stall at the time of a `GC` pause line points to memory. The `at=` values fit the other `StartPerf` lines.
Without the script: `adb shell setprop log.tag.StartPerf D`, `adb logcat -c`, cold start, wait 35 s, `adb logcat -d -s StartPerf:D | findstr "stall frames"`.
Note: the frame statistics keep a frame callback running for 30 s (test builds only).
