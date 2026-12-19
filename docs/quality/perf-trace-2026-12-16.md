# Device trace comparison, 16 Dec 2026 (old → new)

Source: the maintainer's Perfetto traces on the device, reported in the chat on 16 Dec 2026. Numbers copied as reported; not re-measured here.

**Unknown in this file:** the exact builds compared as "old" and "new" and the scenario definitions (S2, S4, S5, nav, idle_live) were not given with the numbers. The comparison was made after the ANR fixes (T-277 to T-283) and the later work on `claude/vesper-refactor`; which commit "new" is must be added by the maintainer.

## Results

Frames slower than 16.7 ms (one frame at 60 Hz), counted per scenario.

| Scenario | `doFrame` > 16.7 ms (old → new) | `DrawFrame` > 16.7 ms (old → new) |
|---|---|---|
| S2 | 178 → 18 (of about 470) | 61 → 161 |
| S4 | 221 → 237 | 244 → 268 |
| S5 | 27 → 25 | 52 → 51 |
| nav | 287 → 275 | 306 → 296 |
| idle_live | 0 → 1 | no frames → 3 |

## Reading (maintainer)

- **S2:** the main thread is much faster (average `doFrame` 16.6 → 9.6 ms). The render thread gets worse (`DrawFrame` > 16.7 ms: 61 → 161). Looks like the load moved from the main thread to the render thread.
- **S4 and nav:** bad in both versions, 33–38 ms per `DrawFrame`. The change did not improve them.
- **S5:** unchanged.
- **idle_live:** the old build draws almost nothing; the new one has 223 `doFrame` calls while idle. Conspicuous: something keeps requesting frames with nothing on screen changing.
- **GC:** the GC sums contain overlapping, concurrent phases and must be read with care. S2 has fewer GC runs (45 → 25).
- **Frame timeline:** the traces contain none (`actual_frame_timeline_slice` is empty). The jank numbers are therefore derived from slice durations, not from the frame timeline.

## Open questions (not analysed yet)

1. idle_live: which state or animation requests the 223 frames while idle (candidates to check, unverified: a running animation or clock, a `produceState` / `LaunchedEffect` that writes state repeatedly, the live preview).
2. S2: what moved to the render thread (`DrawFrame` 61 → 161).
3. S4 and nav: GPU-bound `DrawFrame` 33–38 ms; see the billboard work T-292 to T-297 (measurement per `bb_mask` still open).
4. Record the build heads of "old" and "new" and the scenario steps next to these numbers.

## idle_live: code analysis (16 Dec 2026, no change made)

Question: what requests the 223 `doFrame` calls while idle in the new build. Analysis of `claude/vesper-refactor` at `58bbfd93`, without the trace and without the scenario definition. **No cause confirmed.** Nothing was changed.

What can request frames while nothing is pressed (checked in the code):

1. **Live preview on a `TextureView`** (`LivePreview.kt`, used by `LiveBackdropBox` in both billboard paths, `Billboard.kt`). Every decoded video frame updates the `TextureView`, which invalidates the view tree: one `doFrame` plus one `DrawFrame` per video frame. 223 frames are about 9 s of a 25 fps channel. If idle_live is "a live channel focused with its preview playing", the new numbers are the expected cost of a playing preview, and the old trace (no frames at all) means the preview did **not** play there. Unchanged by T-277 to T-297: the preview, its `TextureView` and its start rule (`liveOn = full && !hidden && PlaybackPrefs.homePreview`) are the same in the legacy and the baked billboard.
2. **Endless animations while composed.** `rememberInfiniteTransition` asks for a frame every vsync for as long as the composable is in the composition, even when it is hidden, covered or drawn with alpha 0. In the app: `Spinner` (`Ui.kt`, also inside `HubLoading`), `shimmerColor` / `SkeletonBox` (`Ui.kt`), `SkeletonHome` (`HomeScreen.kt`), the loading and reload bars (`LoadingOverlay.kt`), the preview in `ViewSettings.kt` and `DesignPreview.kt`. `Spinner` and `shimmerColor` keep running with "Animations: off" (they only stop moving). A loading state that stays composed on the idle screen would give a steady stream of cheap frames (matches: only 3 of the frames are slow).
3. **Not a source on its own:** the T-296 root background asks `BillboardCover` while drawing and reads the fade and picture states; that makes the root redraw when those states change, but does not request frames. `BakedDeck` animates only during a cross-fade (600 ms). The T-296 window-background listener removes itself after the third frame. T-297 (own layer) is off by default.

Changes between the old and the new code that could start such a source on the Live TV screen were not found in `LiveTab.kt`, `Billboard*.kt` or `HomeScreen.kt`; candidates stay 1 and 2 above.

### What decides it (please check in the two idle_live traces)

1. Which screen and focus idle_live is (Home with a live channel focused? Live TV tab? the player?), whether "Home preview" is on, and which builds or masks "old" and "new" are.
2. What the idle frames contain. Perfetto SQL:

```sql
-- direct children of each doFrame on the main thread: animation = an animation asked for the frame, traversal = a view invalidated it
select c.name, count(*) as n
from slice f join slice c on c.parent_id = f.id
where f.name like 'Choreographer#doFrame%'
group by c.name order by n desc;

-- TextureView updates (live preview) during the trace
select name, count(*) from slice
where name like '%updateTexImage%' or name like '%SurfaceTexture%' or name like '%TextureView%'
group by name;
```

If the doFrames are mostly `animation` without `TextureView` updates, it is case 2 (an endless animation stays composed); if each doFrame comes with a `TextureView` update, it is case 1 (the preview plays). For case 2, a debug build with Compose runtime tracing would name the composable, but that needs a new dependency (`androidx.compose.runtime:runtime-tracing`, approval needed, CLAUDE.md section 6).

### Possible follow-up (not done, needs a decision)

- Stop `Spinner` and `shimmerColor` animating at all with "Animations: off" (no infinite transition then). Saves frames only where a loading state stays on screen; not shown to be the idle_live cause.

