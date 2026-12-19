# T-297 – Billboard GPU load, stage 5: own hardware layer (plan only)

Depends on T-292 to T-296. **Implemented as an experiment behind bit 16 (`OWN_LAYER`), off by default** (approval given by the maintainer on 15 Dec 2026, "all approved"; whether it becomes the default depends on his measurement).

## Goal

If after T-293 to T-296 the target is not met (median `DrawFrame` at most 5 ms, at most 10 % janky frames, p50 at most 17 ms, p95 at most 33 ms), put the baked billboard picture on its own layer: a `SurfaceView` behind the compose view, drawn only when the title changes (`lockHardwareCanvas`), so the display compositor puts it together with the app window and the app paints only rows, cards and text per frame.

## What was built

- `BillboardSurface.kt`: a `SurfaceView` at index 0 of the activity's content frame (under the Compose view), `setFixedSize` to the baked bitmap, the picture drawn once per title with `lockHardwareCanvas` (trace `bb.surface`). `sync` attaches or removes it with the bit; the window gets `PixelFormat.TRANSLUCENT` while it exists. Only after the first frames (T-296 hook), never in a release build.
- `BillboardBackdropBaked.kt`: with the bit, Compose draws neither picture nor fill in the billboard's place while `BillboardBakeLogic.layerShowing` (the layer holds exactly this title's picture, no fade between pictures, fully faded in, the billboard covers the whole window); in every other frame Compose draws the picture as before, so a late or lost surface never leaves a hole. The root fill is skipped by the T-296 rule, which the full-window cover guarantees. With the bit a title change is a **cut** (no cross-fade), the fade of the whole billboard and the calm mode and trailer keep the Compose way.
- Tests: `layerShowing`, `coversWindow` in `BillboardBakeLogicTest`.

## Plan (original)

1. `BillboardSurface`: a `SurfaceView` in the activity's content frame under the `ComposeView`, next to the trailer `WebView`. Z-order: video `WebView` / live preview `TextureView` / player surfaces must stay above or below it as today (the trailer plays "under" the compose view through a hole, T-032). The Compose window background above it must be transparent where the picture shows (the root fill skip of T-296 becomes a hole, like the trailer's).
2. On a new baked bitmap (`BakedDeck.show`), draw it once into the surface (`lockHardwareCanvas`, `drawBitmap`, `unlockCanvasAndPost`). The cross-fade then needs either two surfaces with the surface alpha or drawing the blend frame by frame into the surface (this uses the GPU again for 600 ms).
3. Calm mode, trailer hole and Search keep the compose way (bit 16 only for Home).
4. Fade in and out of the billboard (`fade()`): `SurfaceView.setAlpha` is supported but forces a composition layer.

## Risks (to check on the Fire TV)

- Order with the trailer `WebView`, the `LivePreview` `TextureView` and the player surface; the hole logic of `TrailerHole` assumes the video is the only thing below the compose view.
- Devices where SurfaceFlinger falls back to GPU composition (many overlays, alpha on a surface, rounded corners): then the layer costs what it saves. Fire TV generations differ; unverified.
- Behaviour when the page changes and when the app returns from the background (surface lifetime: `surfaceCreated`, `surfaceDestroyed`, the bitmap must be drawn again).
- Touch: `SurfaceView` and the hit test; screenshots of the screen (`PixelCopy` shows surfaces, `View.draw` does not).
- A change of the view hierarchy of the activity: `Manifest components` and `MainActivity` structure are protected (CLAUDE.md section 5 and 6): approval needed.

## Acceptance criteria

1. Bit 16 set: the billboard looks like without it (apart from the cut); no black or empty area, also after Home -> player -> back and after the app went to the background. 2. Perfetto: `DrawFrame` median lower than with mask 0. 3. Bit 16 not set: the view does not exist.

## Measurement plan for the Fire TV (same plan for every stage)

Per mask `0`, `1`, `2`, `4`, `8` and `15` (all old; `31` behaves like `15` until this stage exists), same playlist, same device, same output resolution:

```bash
adb shell cmd package compile -f -m speed-profile com.ipvio.stream
adb shell am force-stop com.ipvio.stream
adb shell am start -n com.ipvio.stream/com.ipvio.stream.MainActivity --ei bb_mask 0
# wait 60 s, then
adb shell dumpsys gfxinfo com.ipvio.stream reset
# Home: one row, 10 cards one by one to the right; then Right held for 5 s; then Down 5 rows
adb shell dumpsys gfxinfo com.ipvio.stream
```

Plus a 12 s Perfetto trace while Right is held (sections `bb.bake`, `bb.switch`, `bb.draw`; `DrawFrame` and `eglSwapBuffers` of the RenderThread). Settings > Diagnostics > Log shows `Billboard mask: <n> (...)` and the `Frames:` lines of the run.

## Status

done in code as an experiment (bit 16); **nothing of it is verified**: the order with the trailer WebView, `LivePreview` and the player, the transparent hole through an opaque Compose window, and the compositor behaviour on a Fire TV can only be seen on the device. CI compiles it. If it shows a black or empty billboard, leave the bit off.
