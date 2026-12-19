# Automatic test on the weak1 emulator, 16 Dec 2026 (after the chain T-300 to T-307)

Source: `autotest-1.txt` (phase 1: add, reload, cancel) and `autotest-2.txt` (phase 2: restart) sent by the maintainer. Test build (`com.ipvio.stream.test`, version 1.5.7 (23)), AVD `weak1`, same Xtream playlist as T-134. Numbers copied from the reports; not re-measured. **Unknown:** the exact commit of the APK and the AVD's RAM (the script writes both into `SUMMARY.txt` / `run.log`, which were not sent). The app heap limit was 603 MB, so this AVD is weak in CPU and RAM but **not** in heap size.

## Results

| Check | Result |
|---|---|
| Phase 1 | FAIL 1 of 21: "reload: list slimmed once" (0 times) |
| Phase 2 | FAIL 2 of 5: list shown only after 300 s; guide 0 channels |
| Add (first load) | 1,503 s, 61,632 titles in memory |
| Reload | 2,799 s |
| Restart to first titles (S1) | 383.9 s; Home rows (U1) 299.5 s |

## Findings

1. **T-300 works.** The list came through the API: 297,008 entries, 75 MB of text (T-134 through `get.php`: 1.83 M entries, 563 MB). 50,953 episodes instead of 1.43 M.
2. **The garbage collector stops the load most of the time.** Reload parse: wall 2,432 s, loading thread CPU 43 s, 109 blocking collections taking 1,728 s (71 % of the wall time, about 16 s each), 3,987 MB allocated for 75 MB of text (about 53 bytes per character). Collections of 16 s point to memory pressure of the whole device (swapping) next to a heap that may grow to 603 MB; the AVD's RAM is unknown. The database write (insert 656 s, ranks 119 s, indexes 87 s) is slow for the same reason (blocking collections stop every thread).
3. **The API path does the work twice.** `XtreamApi.write` reads each JSON entry into a `Map<String, String>`, writes it as M3U text, and `M3uParser` parses that text again with its regular expressions (`CatchupLogic.mentions`, `M3uParser.clean`, `LangTagLogic.stripDashTag` in the profile). VesperTV turns the JSON straight into its objects.
4. **The app draws about 13 frames per second all the time, each over 50 ms**: during the whole load and also idle after Home (phase 2, 11:03 to 11:05). Something animates without end (spinner, shimmer or loading bar; idle_live in `perf-trace-2026-12-16.md`). On a weak CPU this takes a core away from the load.
5. **The `Frames:` lines push the load lines out of the Diagnostics log.** One line every 10 s; the log keeps 300 lines (`DiagLogic.MAX`). The reload started about 10:03, the log of phase 1 begins at 10:32: the first 28 minutes are gone. The FAIL "list slimmed once" is very likely this: the slim line of the reload start was pushed out (the cancel step at 10:51 shows the same line). Likely a test artefact, not an app bug.
6. **The test build adds its own load.** Stack sampling took 651 s of the reload ("Profile parse: taking the samples took 651.0 s"); the database read, live and search key tests (`Database live test` 75 s) run during the start. User builds have none of this; the numbers above are worse than a release build would be (by how much is unknown).
7. **Restart:** the stored list (61,633 titles, of them 56,632 live channels) was read in 166.7 s (phase 1 read the same in 24.9 s), the database check took 22.8 s, one frame took 5.4 s. Database reads of the screens waited 2 to 10 s per 500 rows behind background reads (`Speed D1`). The guide was not there within 300 s because it starts after the list.

## Proposed next tasks (not started)

| ID | Subject | Why |
|---|---|---|
| T-308 | Xtream API entries straight into items (no M3U text in between) | finding 3; the biggest lever left for allocation and parse time |
| T-309 | Fewer allocations per line in `M3uParser` (ASCII fast paths for `CatchupLogic.mentions`, `clean`, `stripDashTag`, as T-135 did) | finding 2; helps M3U lists too |
| T-310 | Find and stop the endless animation (idle and during the load) | finding 4 |
| T-311 | `Frames:` lines: at most one per minute and none while a list loads, or a separate ring for them | finding 5; makes the autotest reliable |
| T-312 | Test build: profiler and read tests off in the autotest run (or only after the load) | finding 6; honest numbers |
| T-313 | Start on weak devices: no background database reads before the stored list and Home are shown; live channels read lean | finding 7 |

Recommended order: T-311 and T-312 first (cheap; make the next measurement readable), then T-310, T-308, T-309, T-313. Before T-308: send `SUMMARY.txt` and `run.log` of this run (AVD RAM, heap limit, commit).

## Quick run (phases a and b), 16 Dec, after chain 2

Emulator Weak1G, SDK 36, 967 MB RAM, but `dalvik.vm.heapsize` 576m (the AVD's `vm.heapSize=256` was ignored), so the app heap was
603 MB. The app still took the weak-device path (tier 0 by RAM: small window, only the shown languages written).

| Step | Before (first run) | Quick run |
|---|---|---|
| Add playlist, whole | 1503 s | 836 s, of which about 389 s waited for the content question (answered by hand) |
| Download (API, 297,008 entries, 78 MB) | | 29 s |
| Parse | | 245 s; GC 109 s, blocking GC 39 s; allocated 1,399 MB (before 3,987 MB); heap peak 81 MB |
| Database insert (295,616 titles, 50,953 episodes) | | 163 s |
| Guide after add | | 2,791 channels in 18 s |
| Restart: list shown | 166 s | 74 s (Home rows at 23 s) |
| Restart: guide | | 0 channels after 8 min (FAIL); no guide line in the log |

Findings:

1. **The content question waits for a person.** A playlist added with "Choose content" on asks for categories before parsing;
   the autotest did not answer it. This most likely explains the earlier 90-minute hang at step 1/6 (no crash, no ANR, low
   memory). The autotest now answers it with "Load all".
2. **Endless redraw on the restart screen:** `Frames:` lines show about 12 frames per second for 8 minutes, every frame over
   50 ms, while the database category count runs (345 s for movies, 500-row reads of 2 to 4 s each). Open.
3. **Guide missing after the restart:** unknown cause. The force-stop came 22 s after the guide was loaded, so the stored copy
   may not have been written; then the network load should have run. The live file now shows the guide state.
4. **Stored list read 5.3 s but shown after 61 s.** Open; probably the busy main thread (finding 2).
5. **Database insert 163 s** is now the largest part of the add after the parse. Candidate: multi-row inserts (VesperTV).

## Quick run 2 (phases a and b, test answers the content question), 16 Dec

- Add: 494 s, of which 29 s download (was 836 s with the content question answered by hand). Guide after add: 2,791 channels.
- Restart: list shown after 58 s (Home rows at 20 s). Third run in a row with **no guide after the restart**.
- Live file at the end of phase b: `guide=0 (busy=true, "Noch nicht geladen")`, heap 187 MB (45 MB after Home). The guide job ran
  for 8 minutes without reaching the network step (that step sets the status to loading), so it was still inside the read of
  the stored copy. The growing heap fits a slow read. Likely cause: CPU starvation. The guide job runs at lowered priority
  (`BgWork`, nice 5) while the main thread draws about 12.5 frames per second without pause (every frame over 50 ms; no `loops=`
  suffix, so not an infinite transition of T-310) and the database category count runs (367 s for movies). **Not proven**: the
  next run logs "Guide: reading the stored copy (N MB, …)" and the read time, and saves a screenshot and the CPU per thread
  after phase b (`after-phase-b\`).
- `dumpsys gfxinfo` failed ("Failure while dumping the app"): the app did not answer, which also points to a busy main thread.
  The script now falls back to the app's `Frames:` lines for the T-310 check.
- Heap stayed 603 MB: the image has Google Play, so no `adb root`. The app still took the weak path by its RAM.
- The T-312 check was a false alarm ("stack samples off" is the T-312 note itself); fixed in the script.
- Open: what draws 12 frames per second after the restart (candidates: the live preview on Home, a focused row's animation, a
  recomposition loop). The screenshot and thread list of the next run should show it.

## Quick run 3: cause of the endless redraw and the missing guide, 16 Dec

- `after-phase-b\top.txt`: whole device 100 % CPU, 81 % system; the emulator's graphics composer 66 %, `kswapd0` 12 % (swap
  717 of 742 MB used), the app itself only 9 %. `threads.txt`: the app's background threads at nice 5 are runnable (`R`) with
  0 % CPU, so they starve while the screen is drawn.
- `screen.png`: Home with the slideshow; the active dot under the big picture is the slideshow bar. With "Automatic" on a 1 GB
  device `reduceVisuals` is false, so the bar was animated on every frame (an `Animatable` over the slide time) without the
  T-310 rule; it is not counted in `loops=`, which is why the `Frames:` lines had no suffix.
- Guide: "Guide: reading the stored copy (21 MB, ONLY_CACHE)" came at 17:26:04, 6.5 min after the start, so the job had waited
  for CPU before it could even open the file. A starved background, not a wrong guide path.
- Change: on low memory (the T-310 STEPPED rule) the bar now moves once per second (`LoopAnimLogic.barFill`); strong devices and
  "Weak device" are unchanged. Expected on the next run: no `Frames:` lines while Home stands still, the guide read within
  seconds of the restart. **Not measured yet.**

## Quick run 4: after the stepped slideshow bar, 16 Dec

Phase b PASS (3 of 3). Restart on weak1 (967 MB RAM, app heap 603 MB):

| | Quick run 3 | Quick run 4 |
|---|---|---|
| Home rows shown (since app start) | 24.6 s | 23.0 s |
| Whole list shown | 85 s (read 6.0 s, shown after 70.9 s) | 23 s (read 5.7 s, shown after 9.9 s) |
| Guide | missing (read began after 6.5 min) | stored copy read in 4.0 s, 35 s after the start |
| Category counts (movies) | 298 s | 5.5 s |
| `Frames:` lines in the minutes after the start | about 740 janky frames per minute, without end | 2 lines; the last 182 frames in one minute |

The endless redraw of the slideshow bar was the main cause of the slow restart: once it stopped, the background work finished in
under a minute. Still open: about 10 s from the process start to the first stored covers (before anything is shown), and some
frames per minute remain on Home (slide changes, bar steps). The heap was still 603 MB (no `adb root` on this image).

## Fire TV stick, quick run, 16 Dec

Device: 1,669 MB RAM, app heap 402 MB, so not a weak device: the app holds the whole list (295,830 titles) in memory.

- Phase a PASS: 373 s. Content question answered after 5 s; download 100 s (slower line than the PC); parse 92 s (GC 87 s of
  186 s wall); database 146 s, of which insert 93 s, ranks 37 s, indexes 14 s (the emulator on the PC needed 4 s for the ranks:
  the stick's CPU is much slower). Guide from the network 98 s, 2,791 channels.
- Phase b PASS: list after 19 s (app start to first titles 26.8 s), stored list of 295,830 items read in 9.5 s, guide stored copy
  read in 3.2 s, category counts 8.3 s. Afterwards the start window was rewritten to 61,632 titles (T-288), so the next start
  reads less: not measured.
- No "home rows shown" line and "Category counts: started without Home" in both phases: Home was most likely not drawn. The
  script hung on `am start -W` at the start of phase b (it waits for the first frame); together this points to the screen being
  off or the screensaver on. The script now wakes the device, limits every risky adb call in time, and measures two restarts.
- Cold start time and arrow-key responsiveness: not measured (the script stopped before).

## Fire TV stick, start test (TV on), 16 Dec

- Cold start to the first frame (`am start -W`): 6,677 ms.
- Arrow keys right after the start: 36 keys, 1,651 frames, 99.94 % janky, frame time p50 57 ms, p95 85 ms.
- Arrow keys once loaded: 40 keys, 1,777 frames, 100 % janky, p50 61 ms, p95 73 ms.
- Idle on Home: 1,840 frames in 60 s (about 30 per second, every one janky).
- The stick is not a weak device (tier 1, heap 402 MB), so the B-321 step rule does not apply: the slideshow bar still moves on
  every frame there. A second candidate is the live preview of a focused live channel (on by default on tier 1, T-307g): about
  30 frames per second is the frame rate of a video. Not decided yet; the screenshot and thread list of this run show which.
- Every frame takes about 60 ms, so drawing Home itself is expensive on this GPU; as long as something redraws all the time,
  keys feel slow.
- Script bug: "restart 1 of 0". The internal counter `$restarts` had the same name as the parameter `-Restarts` (PowerShell
  names ignore case), so only one restart ran. Fixed.
- Decided from `after-phase-b\` of that run: no video plays (no ExoPlayer playback or codec thread; `RenderThread` at 26 % CPU),
  and the slideshow bar is visible half filled. So the smooth slideshow bar is the redraw source on the stick too. The bar now
  moves in one-second steps on every device below memory tier 2. The screenshot also showed the menu on the left open: the key
  test had pressed Left once too often. The key test now presses only Down, Right and Up.
