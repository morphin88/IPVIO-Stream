# T-320 - GPU cost at the top of Home

**Status:** T-320a done in code (17 Dec 2026), **not device tested, the PowerShell script not run**. T-320b step 1 and 2 (split and candidate bits, see below) are done in code, **not device tested**; the default change (T-320c) waits for the stick numbers. Follows `docs/quality/fire-tv-t318-compare-2026-12-17.md` (moving with the arrow keys on Home: frame time p95 73-89 ms, GPU p95 about 70 ms, main thread p95 8-20 ms; with the key test staying in the rows the settled GPU p95 was 19.5 ms, with a return to the top of Home every 15 s it was 67-68 ms). The cause at the top of Home is a suspicion, **not proven**.

## T-320a - test-build switches and a sweep script (the app for users does not change)

### Goal
Find out which drawing step at the top of Home (and while scrolling between the Hero and the rows) costs the GPU time. Test builds get switches for every step (new bits of `bb_mask`), the device script measures every mask with the same key pattern in one run.

### Files
- `BillboardPerfLogic.kt`: new bits above 128, `DIAGNOSIS`, `CANDIDATES`, `sweepMasks()`, `describe()` names. Existing bits and meanings unchanged.
- `BillboardPerf.kt`: `set` also logs `BBMASK <n>` to logcat (tag `IPVIO-AUTO`), so the script can check that the mask arrived (test builds only: `set` is not reached otherwise).
- `HeroBaked.kt`, `HomeScreen.kt`, `Look.kt`, `Billboard.kt`, `MainActivity.kt`: one `BbSwitch.off(...)` test at each step below. With mask 0 every line behaves as before.
- `HeroSlideLogic.kt`: `pausedByKeys` (pure rule for the bit HERO_CALM_KEYS).
- `BillboardPerfLogicTest.kt`, `HeroSlideLogicTest.kt`: JVM tests.
- `tools/device-test/t320-gpu-sweep.ps1` and `.cmd` (new). Register B-335, `docs/TESTING.md` T162, CHANGELOG line.

### Drawing steps that can cost GPU time (code as of this change; line numbers move)
Top of Home (tab 0, list item `hero`):
1. **Hero picture**: `HeroBakedPicture` (`HeroBaked.kt`) draws one opaque baked bitmap (the Hero's size, full width, gradients inside) with `drawImage`, `FilterQuality.Low`, in a `drawBehind`. At 1080p about 1920 x 750 pixels of fill rate per frame, and it is redrawn on every scroll frame (the parallax offset is read in the draw step). Switches: `NO_HERO_PIC` (off), `HERO_LOW_RES` (candidate, bake at half width and height, scaled up when drawn).
2. **Slide change (cross-fade)**: `BakedDeck.show` draws two full pictures with alpha for `HeroSlideLogic.fadeMs` (300 ms on memory tier 2 with motion on, else a cut). The slideshow runs while keys are pressed (any key restarts it, `HeroSlideLogic.running`). Switches: `HERO_CUT` (candidate, always a cut), `HERO_CALM_KEYS` (candidate, no change within 5 s of a key).
3. **Parallax**: `HomeFrameLogic.parallaxPx` pushes the picture down by 40 % of the scroll and fills the freed strip with the background (`HeroBaked.kt`, `translate` plus `drawRect`). Switch: `NO_PARALLAX` (candidate).
4. **Hero layer**: `graphicsLayer { alpha = ... }` on the whole Hero box (`Hero` in `HomeScreen.kt`) for the trailer hole, plus `clipToBounds`. The alpha is 1 almost always. Switch: `NO_HERO_LAYER` (candidate, the layer exists only while a trailer hole is set).
5. **Hero text and buttons**: `Crossfade(tween(0))` with kicker, title (80 sp, extra bold), meta line, up to 3 lines of description, then two `HeroButton`s with focus scale, clip, background and border, and the slide dots. Text is cheap to draw but is redrawn when the Hero scrolls. Switch: `NO_HERO_TEXT` (off; the buttons stay because `ContentFocus.req` and `HeroFocus.second` need them).
6. **List layer**: the Home `LazyColumn` has `graphicsLayer { alpha = 1f - calmA() }` (calm trailer fade). With alpha 1 no offscreen buffer is needed, but the whole list is one render node that has to be re-recorded. Switch: `NO_LIST_LAYER` (off; the calm fade of the list is gone).
7. **List clip**: `drawWithContent` with `clipRect(top = ...)` while the billboard of a focused row shows (`HomeScreen.kt`, the list). Switch: `NO_LIST_CLIP` (off).
8. **Billboard of a focused row** (`BillboardLayer`, shown when a row is focused, fade 520 ms): the full-screen baked backdrop (`BillboardBackdrop`, already reduced by T-292 to T-297; own bits exist) and the info text (`BillboardInfo`: `graphicsLayer` alpha group while fading, `Crossfade` 450 ms between titles). Switches: `NO_BB_BACKDROP`, `NO_BB_INFO` (off).
Scroll between Hero and rows:
9. **Scroll animation of the focus steps**: `PivotSpec` (Home rows, `Billboard.kt`) and `SmoothSpec` (`MainActivity.kt`) animate each focus step (260 ms `FastOutSlowIn`); the Hero is taller than 45 % of the screen, so the move between the Hero and the first row scrolls a large area for about 15 frames. Switch: `SCROLL_CUT` (candidate, `snap()`, no animation).
10. **Focus scale of cards and buttons**: `focusZoom` (`FocusZoom.kt`, scale in the draw step of an own layer) for posters (`Components.kt`), wide cards (`WideCard`), live cards, buttons; `focusScale` caps at 1.04 and 0 with motion off. A scaled layer with a rounded clip and a bitmap needs a clip mask per frame. Switches: `NO_CARD_ZOOM` (off, every element), `NO_WIDE_ZOOM` (candidate, wide cards only).
Already covered by older bits (not repeated): baked billboard (NO_BAKE), cheap fade, covered backgrounds, own layer, Hero bake, hardware bitmaps, card underlay.

Unverified: whether Compose re-records the list's display list on every scroll frame (items placed with `placeWithLayer` or not) and whether the rounded-clip scaled layers cost more than the Hero picture. The numbers decide.

### Bits (all in `bb_mask`, test builds only: debug and bench, `TestBuildLogic.allowed`)
| Bit | Value | Kind | Effect |
|---|---|---|---|
| NO_HERO_PIC | 256 | off | Hero draws only the background |
| NO_HERO_TEXT | 512 | off | no Hero title, meta, description (buttons stay) |
| NO_CARD_ZOOM | 1024 | off | no focus scale on any card or button |
| NO_LIST_LAYER | 2048 | off | no `graphicsLayer` on the Home list |
| NO_LIST_CLIP | 4096 | off | no clip below the billboard edge |
| NO_BB_INFO | 8192 | off | no billboard info text |
| NO_BB_BACKDROP | 16384 | off | no billboard picture |
| HERO_LOW_RES | 32768 | candidate | Hero baked at half width and height |
| HERO_CUT | 65536 | candidate | Hero cut at a slide change |
| HERO_CALM_KEYS | 131072 | candidate | no slide change within 5 s of a key |
| NO_WIDE_ZOOM | 262144 | candidate | wide cards without focus scale |
| NO_PARALLAX | 524288 | candidate | Hero does not move with the scroll |
| NO_HERO_LAYER | 1048576 | candidate | Hero layer only with a trailer hole |
| SCROLL_CUT | 2097152 | candidate | focus scroll without animation |
`CANDIDATES` = 4161536 (the seven candidates together). Sweep list: 0, each bit alone, 4161536 (16 masks).

### Decisions (with reasons)
1. **Switches read at the draw or composition step with `BbSwitch.off`** (the mask is a Compose state), like the existing bits, so a mask change recomposes only where it is read. No new storage; release builds keep mask 0.
2. **NO_HERO_TEXT keeps the buttons.** Removing them would leave `ContentFocus.req` without a target, and `requestFocus()` on a detached requester throws; a crash would waste a sweep run.
3. **NO_CARD_ZOOM is in the shared `focusScale` function** (one line) instead of every card, so it covers all elements; test builds only, the diagnosis may look flat.
4. **HERO_LOW_RES changes the bake size and so the cache key** (`heroKey` holds the size), so the two never mix. Not a quality decision: T-320b decides from the numbers.
5. **`BBMASK <n>` line in logcat:** the mask was only in the in-app Diagnostics log; the script needs a way to see that the intent extra reached the app. Mask 0 is the start value and gives no line.
6. **Sweep script copies the pure parsing functions of `weak1-autotest.ps1`** (that script runs its main part when loaded; dot-sourcing is not possible).
7. **A plain hashtable for the mask names**, an ordered dictionary takes an int as a position.
8. **Key patterns:** top = Down and Up alternately (Hero buttons and the first row), back to Home every 15 s; rows = two Down presses to reach the rows, then six Right, six Left. 400 ms per key, 30 s each, as the earlier key tests. The test build with `autotest_home` before each part, gfxinfo reset after the positioning.

### Acceptance
- JVM: `BillboardPerfLogicTest` (existing tests kept, the one that cut 256 changed to the first number above all bits) and `HeroSlideLogicTest` pass.
- Mask 0 behaves as before (checked by reading: every new line is `BbSwitch.off(bit)`-guarded or `... && !off`).
- Maintainer: `tools\device-test\t320-gpu-sweep.cmd -Run <CI run>` gives `SUMMARY-gpu.txt` with 16 masks x 2 parts and a screenshot per row; every non-zero mask is reported by the app (no WARN).

### Risks
- Compile errors in the app code are possible until CI has run (no Gradle here).
- The PowerShell script was not run on Windows; the first run may need small fixes (see the checks below).
- `snap()` for `scrollAnimationSpec` (SCROLL_CUT): the type of the property is `AnimationSpec<Float>`; checked by CI only.
- A slow sweep: 16 masks, about 45 minutes; the playlist add (about 5 minutes) can be skipped with `-SkipAdd` when the test app of the run already holds the playlist.
- No change to `.github/workflows`, signing, versions, dependencies, stored keys, files or formats.

### Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `BillboardPerfLogicTest` + `HeroSlideLogicTest` 21/21.
- See `WORK_STATE.md` (41) for the CI run and the script checks.

## T-320b - split of the billboard backdrop (test builds only, the app for users does not change)

### Result of the T-320a sweep (stick, bench, CI run 50005316174)
Only mask 16384 (NO_BB_BACKDROP) helps: part "top" frame p95 73 -> 19 ms, GPU median 45.6 -> 4.6 ms, GPU p95 53 -> 11.7 ms; part "rows" frame p95 85 -> 12 ms. Every other switch leaves p95 at 65-89 ms. So the cost is inside the billboard backdrop, and a GPU median of 45 ms means something costs on every frame.

### What the code does (line numbers of this commit)
- `HomeScreen.kt:1584` `BillboardLayer` draws `BillboardBackdrop(...)` while a row is focused; `liveOn = full && !hidden && PlaybackPrefs.homePreview`, `trailerOn = General.trailerHome && ...`, `readShade = true`.
- Default path `BakedBackdrop` (`BillboardBackdropBaked.kt:45`): a baked opaque picture per title (hardware bitmap, `drawBackdrop`), cross-fade 600 ms (`BillboardSettleLogic.fadeMs`), fade of the whole billboard through `graphicsLayer` (`CompositingStrategy.ModulateAlpha` only when a baked picture alone shows, else `Auto` = an offscreen buffer while the alpha is below 1).
- **Live channel** (the first row on Home was Live TV, so the key test was on live items): the baked picture is not used. `BillboardBackdropBaked.kt:127` calls `LiveBackdropBox` (`Billboard.kt:135`): a 72 % wide 16:9 box with the still (`LiveStills`) or the logo, and on top `LivePreview` (`Billboard.kt:143`). The live shades (reading shade, bottom fade) are drawn live over it every frame in `drawBackdrop` (`shades.draw`), not baked.
- **`LivePreview` (`LivePreview.kt`)**: starts after `BillboardLogic.LIVE_PREVIEW_DELAY_MS` = 1.5 s of rest on the channel (`LivePreview.kt:73`), creates an own `ExoPlayer` (`:100`), up to 1280x720 and 4 Mbit/s, muted, audio track disabled. The video goes to a **`TextureView`** (`:150`, `setVideoTextureView`), faded in with `graphicsLayer { alpha }` (500 ms). A TextureView is a hardware layer owned by the view tree: every decoded video frame (up to 25-30 per second) makes the window redraw, and with a `graphicsLayer` alpha it is composited through an extra layer. Because the page above it (shade gradients, the whole Home list, the Hero) is part of the same window, **the whole window is drawn again for every video frame**, so the GPU cost does not depend on a key press. This fits a GPU median of 45 ms in "top" and 4.6 ms with the backdrop off. **Not proven**; the masks below decide.
- A still of the channel is taken 3 s after the first frame with `LiveStills.captureTexture` (`LivePreview.kt:139`, `TextureView.getBitmap`) once per channel.
- **Trailer** (`TrailerPreview.kt`): a `WebView` in the activity's content frame under the Compose view (header comment of the file), only for movies and series, so it is not part of the Live-first-row key test.
- **Key behaviour:** each focus change to another channel disposes and creates a new `ExoPlayer` after the 1.5 s rest (`remember(item.id)`), so a key every 400 ms never reaches the 1.5 s: during the key test the preview should not start at all except in rests. If the video plays in the test, the cost could also come from the player creation, the still and the cross-fade (`Crossfade(childItem)` with `fadeMs` 600 ms) every 400 ms: a new `Crossfade` layer pair while keys arrive faster than the 600 ms fade. Not proven.
- Weak spots in the code worth the split: (a) the TextureView above, (b) `Crossfade` of live items (two `LiveBackdropBox` with their own `AsyncImage` and `LivePreview` composed at once during the fade), (c) the live shades drawn over the box on every frame with `CompositingStrategy.Auto` of the billboard fade, (d) the large still picture (`ContentScale.Crop` of the whole 72 % box).

### Bits (in `bb_mask`, test builds only; next free bits from 4194304)
| Bit | Value | Kind | Effect |
|---|---|---|---|
| NO_LIVE_PREVIEW | 4194304 | off | `LivePreview` is not composed (still and logo stay) |
| NO_TRAILER | 8388608 | off | no trailer preview behind the billboard (both backdrop paths) |
| NO_BB_PIC | 16777216 | off | backdrop picture not drawn: baked picture, live still and logo; the theme background is drawn |
| NO_BB_FADE | 33554432 | off and candidate | the cross-fade between titles is a cut (both paths, `fadeMs` 0) |
| NO_READ_SHADE | 67108864 | off | no reading shade (not drawn live, not baked: other cache key) |
| LIVE_LATE | 134217728 | candidate | live preview starts after 3 s of rest (`LivePreviewLogic.LATE_DELAY_MS`) instead of 1.5 s |
| LIVE_KEYS | 268435456 | candidate | every key on Home (`Billboard.keyTick`) disposes the live preview; it starts again after the delay (`LivePreviewLogic.keyEpoch`) |
| LIVE_SURFACE | 536870912 | candidate | the live video goes to a `SurfaceView` (`setVideoSurfaceView`, part of Media3, no new dependency): no window redraw per video frame; no shade over the video (a surface is a hole in the window), no still capture, hidden until the first frame |
`BACKDROP_CANDIDATES` = 973078528 = LIVE_LATE + LIVE_KEYS + LIVE_SURFACE + NO_BB_FADE ("all backdrop candidates"). Sweep list (`BillboardPerfLogic.backdropSweepMasks()`, script `-Preset Backdrop`, 12 masks): 0, 16384, each of the eight bits, 16 (existing OWN_LAYER: the baked picture in an own layer behind the window, prepared in T-297, **not** in the combination because it is a different, older idea), and 973078528.
Not made as a bit: "baked backdrop drawn once as a hardware bitmap without a per-frame layer" - the baked picture already is a hardware bitmap since T-318e (`NO_HW_BITMAP` exists), and OWN_LAYER is its layer variant; both are in the sweep or the old bits. "Cross-fade cut on weak devices" is NO_BB_FADE.

### Decisions
1. **Bits read where each part is composed or drawn** with `BbSwitch.off`, like T-320a; `NO_BB_PIC` is in `drawBaked` (draws the theme background with the same alpha) so the opaque-cover logic of T-296 stays consistent.
2. **LIVE_KEYS uses a key epoch as key of `remember`/`LaunchedEffect`** instead of a timer: the existing early return `if (!started) return` then disposes the player (its `DisposableEffect` is after it). One pure function (`keyEpoch`) is tested.
3. **LIVE_SURFACE hides the surface with `visibility`** until the first frame (alpha of a surface is not reliable); the still capture is skipped. A visible limit for T-320c: no shade over the video.
4. **NO_BB_FADE changes the fade of titles only**, not the fade-in of the whole billboard (`fade` from `HomeScreen`, 520 ms); that is a further candidate if the numbers point to it.
5. **Default unchanged.** T-320c chooses from the stick numbers.

### Acceptance
- JVM: `BillboardPerfLogicTest` (24/24 together with `HeroSlideLogicTest`).
- Mask 0 behaves as before (every new line is guarded by `BbSwitch.off(bit)`; `readShade0` renamed parameter only).
- Maintainer: `t320-gpu-sweep.cmd -Run <CI run> -SkipAdd -Preset Backdrop`; `SUMMARY-gpu.txt` with 12 masks and no WARN.

### Risks
- Compile errors possible until CI has run (no Gradle here); `AndroidView` with a `SurfaceView` and an `update` lambda is the least checked line.
- The PowerShell script was not parsed by this session (no PowerShell here; brace and bracket counts balanced); PowerShell 5.1 syntax kept.
- If the key test stays on the live row, a plain live preview may never start (1.5 s rest needed); then LIVE_* bits show no difference and the cost is in the other parts (`NO_BB_PIC`, `NO_BB_FADE`, `NO_READ_SHADE`). The `logcat` or the screenshots of the run show whether the video played.
- No change to `.github/workflows`, signing, versions, dependencies, stored keys, files or formats; `PlayerScreen.kt` untouched.

### Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `BillboardPerfLogicTest` + `HeroSlideLogicTest` 24/24.
- See `WORK_STATE.md` (42) for the CI run and the script checks.

### Result of the T-320b sweep (stick AFTKM, Android 11, bench of CI run 50041582520, 17 Dec 2026 12:38)
Files: `docs/quality/fire-tv-gpu-sweep-2026-12-17/backdrop-run-1238/` (the T-320a run of the same day is in `t320a-run-0944/`).
Same key pattern as T-320a (one key every 400 ms, 30 s per part). Frame time p95 / GPU p95 in ms:

| Mask | Switch | top | rows |
|---|---|---|---|
| 0 | default | 77 / 52 | 85 / 73 |
| 16384 | whole backdrop off | **19 / 11** | **12 / 18** |
| 4194304 | live preview off | 73 / 66 (GPU median 39 -> 12) | 85 / 74 |
| 8388608 | trailer off | 73 / 58 | 85 / 73 |
| 16777216 | backdrop picture not drawn (still baked) | 73 / 58 | 85 / 73 |
| 33554432 | backdrop cut, no cross-fade | 77 / 58 | 101 / 85 |
| 67108864 | reading shade off (baked without it) | **44 / 25** | **57 / 46** |
| 134217728 | live preview late (3 s) | 69 / 59 | 85 / 73 |
| 268435456 | live preview stops on keys | 73 / 65 | 85 / 73 |
| 536870912 | live preview in a SurfaceView | 73 / 64 | 85 / 74 |
| 16 | own layer for the picture | 77 / 54 | 101 / 86 |
| 973078528 | all backdrop candidates | 69 / 66 | 101 / 84 |

The default row matches the T-320a run of the morning (73 / 53 and 85 / 74), so a single run is repeatable to a few ms.

Reading of the numbers (code reading, **not proven**):
- Drawing the picture, the cross-fade, the trailer and the live preview are not the cost: switching each off leaves p95 where it was.
  The live preview only lowers the GPU median at the top (it draws video frames), not the p95.
- What `NO_BB_BACKDROP` removes besides them is the work for every new title: the Coil decode of the source picture, the software bake
  of a window-sized bitmap with its gradients (`BillboardBake.render`) and its hardware copy (`finish`, an upload of about 8 MB on
  this stick). The key pattern rests 400 ms, longer than `BillboardSettleLogic.SETTLE_MS` (300 ms), so every key starts one bake.
  `NO_BB_PIC` still bakes (no gain); a bake without the reading shade is one gradient pass less (half the cost). This fits the bake
  and the upload as the cost, competing with the frames for CPU, memory and GPU.
- Not usable as they are: the whole backdrop off removes the picture; the reading shade off makes the billboard text hard to read
  (`shot-m67108864-rows.png`).

### Status
T-320b: done, sweep run on the stick (17 Dec 2026). T-320c (bake candidates: hardware copy off, half-size bake, longer rest before a
title change, reading shade drawn live instead of baked; then the default change) not started.

## T-320c step 1 - test-build switches for the billboard bake and a sweep preset (the app for users does not change)

### Goal
The T-320b sweep left the work for each new billboard title as the suspect (Coil decode of the source picture, the software bake with its gradients, the hardware copy). Step 1 adds candidate switches to measure fixes, plus the two older bits that were never swept. Step 2 (changing a default) waits for the stick numbers.

### Files
- `BillboardPerfLogic.kt`: new `BillboardBakeMask` (second mask, bits, parsing, names, `sweepPairs`), `BakeIdleLogic`, `EXTRA2` / `PROP2`, `describe(mask, mask2)`, `bakeSweepPairs()`.
- `BillboardPerf.kt` (`BbSwitch`): state `mask2`, `on2(bit)`, both extras read in `fromIntent`, both properties in `fromProperty`, a `BBMASK2 <n>` log line.
- `BillboardBakeLogic.kt`: `bakeSize(..., half)`, `srcMaxW/H(small, half)`, `cacheKey(..., half)`, `modulateAlpha(..., shadeLive)`. `BillboardSettleLogic.kt`: `SETTLE_LONG_MS`, `waitMs(..., longRest)`.
- `BillboardBake.kt`: `bake(..., half)`, `source(..., half)`, `BillboardShades.drawRead`. `BillboardBackdropBaked.kt`: the four bits applied. `HomeScreen.kt`: one argument for the settle wait. `MainActivity.kt`: one argument for the property read.
- Tests: `BillboardPerfLogicTest`, `BillboardBakeLogicTest`, `BillboardSettleLogicTest`. `tools/device-test/t320-gpu-sweep.ps1` (`-Preset Bake`). Register B-365, TESTING T184, CHANGELOG line.

### Mask design (decision and reason)
`bb_mask` is an `Int`; bits up to 536870912 are used and only 1073741824 is free, so four bits do not fit. Options: (a) widen to `Long` (state, parser, intent extra, property, every old test and the script's `--ei` would change; an `--ei` extra read as a long needs care); (b) a second extra `bb_mask2` / property `debug.ipvio.bb2`. **Chosen: (b).** No old bit value, type or command line changes, so the T-320a/b presets run unchanged (the script sends `bb_mask2` only when it is not 0). One rule makes older command lines safe: an intent with `bb_mask` and without `bb_mask2` sets mask2 to 0 (the app may still hold a mask2 from an earlier start of the same process). The property for mask2 is read only when the start intent has neither extra. Release builds never read either extra (`allowed`). The script's check line for mask 2 is `BBMASK2 <n>`, a line of its own, so the old check of `BBMASK <n>` keeps working; `describe` and the Diagnostics line name both masks (`Billboard mask: 64 + 5 (...)`).

### Bits of the second mask (`bb_mask2`)
| Bit | Value | Effect |
|---|---|---|
| BAKE_HALF | 1 | the picture is baked at half the window width and height; the source is decoded at most half of `maxW/maxH` (640 x 360, small devices 480 x 270); drawn scaled to the full size as before; `|half` is part of the cache key |
| SETTLE_LONG | 2 | the billboard follows the focus after 700 ms of rest instead of 300 ms (`BillboardSettleLogic.SETTLE_LONG_MS`) |
| SHADE_LIVE | 4 | baked without the reading shade (the cache key already holds the shade flag); the reading shade (`BillboardLogic.READ_SHADE`, same colour) is drawn as one gradient in the draw step over the baked picture(s) |
| BAKE_IDLE | 8 | a decode and bake start only after 300 ms without a key (`Billboard.keyTick` unchanged for one `BakeIdleLogic.REST_MS`); a new title cancels the wait; the old picture stays meanwhile |
`BillboardBakeMask.ALL_CANDIDATES` = 15. Sweep list (`BillboardBakeMask.sweepPairs()`, script `-Preset Bake`, 10 runs, mask:mask2): 0:0, 16384:0 (whole backdrop off), 2:0 (NO_BAKE, the old live drawing), 64:0 (NO_HW_BITMAP, no hardware copy), 0:1, 0:2, 0:4, 0:8, 0:15, 64:15 (no hardware copy with all four). The default list, `-Preset Backdrop` and plain `-Masks 64,16384` stay as they were; `-Masks "64:15"` is new.

### Decisions
1. **SHADE_LIVE draws the shade once, after the pictures and inside the billboard's own layer**, so it fades with the whole billboard. Over a cross-fade between two pictures one gradient is exact (the shade blends towards the background colour, which is linear in the picture; the fade of two pictures is a mix). Over the fade of the whole billboard (`graphicsLayer` alpha) two draws (picture and shade) are not the same as one when drawn with paint alpha: the compositing strategy is `Auto` (a group buffer while the alpha is below 1) instead of `ModulateAlpha` (`BillboardBakeLogic.modulateAlpha(..., shadeLive)`). The trailer hole and the calm fade use the live shades that exist already, so they are unchanged (the baked path is not used then). A baked picture fading out to a title without a picture also draws the read shade, weighted with the fade, as an approximation of the shade it used to carry. With the own layer (bit OWN_LAYER) SHADE_LIVE is ignored (the layer holds the baked picture alone). With the search darkening (`dim` above 0, not on Home) the order is picture, fade, darkening, then the reading shade, so the left side is a little lighter than baked; Home has `dim` 0.
2. **BAKE_HALF halves the result of the normal rule** (computed with the doubled source width, because the source is decoded at half), so the same window gives exactly half of today's size, never below 2.
3. **BAKE_IDLE is kept, it does not duplicate SETTLE_LONG.** SETTLE_LONG delays the title change (picture and info text) after the focus; BAKE_IDLE lets the info text follow after 300 ms as today but holds back the decode and bake while keys keep coming. With a key every 400 ms the settle fires (300 ms), the bake then waits for 300 ms of quiet and is cancelled by the next title: the picture never changes while the test presses keys. That tests the "work per title" suspect more strongly than SETTLE_LONG (700 ms still lets one bake start per key at 800 ms spacing or slower). A real user would see the old picture with a new title text until the keys rest; only a measurement mode.
4. **No default change.** Step 2 chooses from the stick numbers.

### Risks
- Compile errors in the app code are possible until CI has run (no Gradle here).
- The PowerShell script was not run, and not parsed (no PowerShell in the cloud session): brackets balanced; PowerShell 5.1 syntax kept (no `?.`, no ternary, no `-Parallel`).
- The look of SHADE_LIVE is not compared on a device (the register steps ask for it). The group buffer during the 520 ms fade-in of the billboard costs GPU time that the normal path does not have (candidate cost, visible in the numbers).
- No change to `.github/workflows`, signing, versions, dependencies, stored keys, files or formats; `PlayerScreen.kt` untouched.

### Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `BillboardPerfLogicTest`, `BillboardBakeLogicTest`, `BillboardSettleLogicTest`, `HeroSlideLogicTest` 66/66.
- See `WORK_STATE.md` (45) for the other checks and the CI run.

### Status
Step 1 done in code, **not device tested, script not run**. Step 2 (default change) not started: it waits for the numbers of `-Preset Bake`.

