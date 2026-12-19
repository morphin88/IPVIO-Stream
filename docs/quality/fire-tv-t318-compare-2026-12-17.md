# Fire TV stick, T-318 comparison, 17 Dec 2026

Source: the maintainer's run files in `docs/quality/fire-tv-runs-2026-12-17/` (script `tools/device-test/t318-compare.ps1`,
five steps). Device: Fire TV stick AFTKM, Android 11, 1080p. Baseline = CI run 49888224342 (commit `253060f`, T-318a only).
New = CI run 49930126124 (commit `faf0014`, T-318b to f and T-319). Numbers copied from the files, not re-measured. This
file replaces the maintainer's German notes file of the same folder (CLAUDE.md section 4); its points are taken over below,
two of them corrected (see "Corrections").

## Results against the stick targets (bench build)

| Measure | Target | Baseline (step 2) | New (steps 4 and 5) | Verdict (new) |
|---|---|---|---|---|
| Cold start to first frame | ≤ 2.0 s | 634–637 ms | 589–889 ms | met |
| Home rows shown (U1) | ≤ 3.0 s | not read (no result files) | 1,094–1,236 ms (snapshot, 158 titles) | met |
| Whole start window shown | ≤ 12 s | not read | read 949–1,123 ms, shown 2,880–3,042 ms after it; first titles 4,764–4,900 ms after the app start (61,632 titles) | met |
| Arrow keys p95, early | ≤ 50 ms | 65 ms | 81 / 85 / 81 / 89 ms | **missed** |
| Arrow keys p95, settled | ≤ 33 ms | 23 ms | 77 ms, 73 ms during the refresh | **missed** |
| Frames ≥ 200 ms per key test | 0 | 3 early, 0 settled | 14 / 9 / 3 / 6 early, 4 / 2 settled | **missed** |
| Idle frames right after the key tests, 60 s | ≤ 20 | not run | 22 (step 4), 1 (step 5) | borderline |
| Idle after 2 min | ≤ 2 per min | not run | not measured separately | open |
| p95 during the daily refresh | ≤ 50 ms | – | 73 ms (refresh started 81 s after the start, the settled key test ran while it loaded) | **missed**, but no worse than without the refresh (77 ms) |
| Peak PSS | – | 308 MB | 279 MB | – |

Split of the frame time (median / p95, ms), bench, new build: main thread about 1.4 / 8–20, render thread about 7–10 / 19–22,
**GPU about 11–20 / 67–71** (early-1 of step 4: GPU median 51.5). The main thread is not the bottleneck; the GPU is, as on
16 Dec.

In-app frame line for the first 10 s after the start (new build): 75–78 frames, 74–77 over 16 ms, 46–47 over 50 ms, longest
474–516 ms.

## Findings

1. **Start targets met.** Cold start, U1 and the whole start window are well inside the targets on the stick. The start
   queue works as planned: late init after about 0.4 s, category counts 8.5–8.8 s after Home without touching the main thread.
2. **Moving on Home misses the targets.** p95 73–89 ms on the new build, frames of 200 ms or more in every key test. The GPU
   p95 of about 70 ms is the cause; it is the same in both builds early (66 ms baseline, 70 ms new).
3. **Baseline against new is not a fair comparison for the keys.** The baseline APK ignores the T-319 Home extra, so its key
   test never went back to the top of Home: it walked along the rows (screenshots: a row with the billboard, no Hero). The new
   build went back to the top every 15 s (screenshots: the Hero slideshow at the top). Settled GPU p95: 19.5 ms in the rows
   (baseline) against 67–68 ms with the Hero (new). This points at the top of Home (Hero picture and the scroll between Hero
   and rows) as the GPU cost; it is **not** proof of a regression. The debug runs show the same split (settled GPU p95 20.5 ms
   baseline, 68.3 ms new).
4. **The silent daily refresh started as designed** (81 s after the start, no keys for 20 s) and made no measurable
   difference to the key test that ran while it loaded.
5. **Playlist add (debug build, both runs):** 266 / 268 s; parse 64 / 73 s, database write 102 / 100 s. Outside the T-318
   goal.
6. **T-319 works:** in the bench build the result files come from the logcat copy (`files-ls.txt`: "Permission denied" on
   the shared folder), every key test of the new build ended on Home (tab 0, screenshots), phase b ended PASS in 1.5 minutes.

## Corrections to the maintainer's notes

- "The baseline build hung twice at the restart": not a hang. The baseline APK has no logcat copy of its result files and
  the shared folder is not readable on Fire OS, so the script could not see the end of phase b (the problem T-319 fixed).
  The second try of step 2 cost 25 more minutes for the same reason.
- "The new build is worse at the arrow keys": not shown, see finding 3.

## Open

- **4 crash or OutOfMemory lines** in logcat in both add runs (debug, baseline and new); `logcat-problems.txt` was not copied
  to the repository. The script now copies it (scrubbed).
- The weak-device profile does not apply on the stick (app heap 402 MB): the stick is not a 1 GB device for the app. weak1
  numbers are still missing.
- The provider's host name was in four app log lines of the copied files; replaced by `<provider>` here and in the script.
  It is still in the history of commit `38e0bfc` (and in older report commits); removing it from history would need a force
  push (maintainer's decision).

## Next

T-320: find which drawing step at the top of Home costs the GPU time (test-build switches and one measurement run with the
same key pattern for every switch), then make it cheaper. Within the T-318 approval (Home Hero and billboard may change
visibly for performance).
