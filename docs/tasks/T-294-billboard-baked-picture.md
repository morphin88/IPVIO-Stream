# T-294 – Billboard GPU load, stage 2: one baked opaque picture instead of five layers

Depends on T-292 (switch bit 2 = old drawing way) and T-293. Next: T-295.

## Goal

Per shown title, bake the background once, in the background thread, into one opaque bitmap (theme background, picture cut like `ContentScale.Crop`, reading shade, fade from the bottom, darkening) and draw it in one step. Before: per frame the picture layer, the reading shade layer and the fade layer (each with its own `graphicsLayer`) plus the background fill were painted over the whole screen. Approved visible change 2 of the maintainer's order (reduced resolution; the source is only w780 in the classic home, w1280 in the cinema view).

## Changes

- `BillboardBakeLogic.kt` (new, pure): `bakeSize(windowW, windowH, srcW)` (window size, at most 1280 x 720, not wider than the source picture but at least 640 wide), `cropRect` (same cut as `ContentScale.Crop`, TopEnd or Center), `cacheKey` (url, window size, variant cinema / classic, reading shade, darkening, theme background).
- `BillboardLogic.kt`: `FADE_CINEMA`, `FADE_CLASSIC`, `verticalFade(cinema)`: the stops of the fade from the bottom, moved unchanged from `BillboardBackdrop` (test `gradientStopsAreTheOnesOfBeforeT294`).
- `BillboardBake.kt` (new): `BillboardShades` (the shades with the stops of `BillboardLogic`, used for the baked bitmap **and** for the live way), `BillboardBake` (Coil decode with `allowHardware(false)`, ARGB_8888, `CanvasDrawScope` into an `ImageBitmap(hasAlpha = false)`, `prepareToDraw()`, LRU of 4, trace section `bb.bake`), `BakedDeck` (the picture on screen and the one before it).
- `BillboardBackdropBaked.kt` (new): `BakedBackdrop`: one draw step (`drawWithContent`, trace section `bb.draw`). No `AsyncImage`, no layer under the picture. The old picture stays until the new one is baked.
- `Billboard.kt`: `BillboardBackdrop` chooses `BakedBackdrop` or, with bit 2 of the mask, `LegacyBackdrop` (the old code, unchanged apart from sharing `backdropUrl`, `LiveBackdropBox` and the fade brush). The same function is used by the search (`SearchScreen.kt`, darkening 0.5 baked in), so the search gets the same way.
- `Mem.kt`: `Mem.trim` (called by `onTrimMemory`) empties the baked cache.

## Cases that keep the old look

- A trailer plays (hole in the background) or the calm mode fades the shades: no picture, the shades are drawn live in the same step (alpha in the brush, no layer), the hole stays.
- Live channel (72 % box with still, logo and `LivePreview`) and a title without any picture (`ArtPlaceholder`): same composables as before inside the old `Crossfade`; only the layers behind them are gone; the shades are drawn live over them.
- The first picture of a session: the shades and background are shown until it is baked (as the old way showed nothing until Coil had loaded).

## Known differences (small, named)

1. The picture is baked at at most 1280 x 720 (classic: about 780 x 439) and scaled up on screen with bilinear filtering (`FilterQuality.Low`). Before it was the source scaled directly. Not measured visually here; **needs the maintainer's before/after screenshots at 1080p and 4K**. The baked bitmap is ARGB_8888 (before the loader may have used RGB565 for backdrops), so gradients should be smoother, not worse.
2. Between two baked pictures the cross-fade is still the two-layer fade of the old way (T-295 replaces it). While it runs the layers use an alpha each, as the old `Crossfade` did. A fade interrupted by a new title restarts from the new pair (the old `Crossfade` blended three children smoothly): a small jump is possible when titles change faster than 600 ms (the 300 ms rest of T-293 makes that rare).
3. A change between a picture title and a live channel or a title without a picture: the old picture fades out only while its replacement fades in, the shades fade in with it; not tested on a device.
4. When the trailer ends, the calm mode takes 250 ms to wake; in that moment the picture comes back with its full shades (before: with partly faded shades).

## Open (not done in this stage)

- `Hero` (the slideshow at the top of Home, `HomeScreen.kt`): different structure (parallax of the picture while scrolling, horizontal, vertical and radial gradients, header and texts above it, only a banner high, visible only when the page is at the top, so not during the row navigation that was measured). Baking it would change the parallax or the gradients: **left as it is, decision needed**.

## Not changed

Prefs keys, cache file names, backup JSON, manifest, dependencies (Coil, Compose only), `PlayerScreen.kt`, playlists, EPG, `TrailerPreview`, `LivePreview`.

## Acceptance criteria

1. With mask 0 the billboard looks like before (check list in the register entry B-303); with mask 2 it is the old code.
2. Per frame the billboard is one `drawImage` (Perfetto: `bb.draw` short, no `bb.bake` while only moving).
3. The baked bitmap is opaque (`hasAlpha = false`) and `ARGB_8888`.
4. A memory trim empties the cache; the next title bakes again.
5. `BillboardBakeLogicTest` passes.

## Risks

Cannot be compiled here (no Android SDK): CI is the first compile of the Compose code. Looks: see "Known differences". Memory: at most 4 cached + 2 on screen bitmaps, about 3.7 MB each at 1280 x 720.

## Documentation

CHANGELOG, register B-303, `docs/TESTING.md` T130.

## Test results

- `BillboardBakeLogicTest` 13/13 and `BillboardLogicTest` 21/21 run here with kotlinc 2.0.21 and JUnit 4.13.2 (not Gradle).
- Parser check of the changed Compose files with kotlinc (no syntax errors); no type check possible here.
- behaviour-check, protected-check, ui-check: no new finding. Not run: Gradle (CI, see below), device, screenshots.

## Status

done in code (stage 2); CI, screenshots and device test open.

## Screenshot protocol for the maintainer (before / after)

Same device, same playlist, same titles, same output resolution for both builds. "Before" = the build of `6eab63ed` (head before T-292) or the new build with `--ei bb_mask 15` (all old drawing ways); "after" = mask `0`. Take each shot after the picture has rested 1 s (no fade running) and with the debug build's `adb exec-out screencap -p > name.png`. Do it at 1080p and, if the TV allows, at 4K output.

| # | Shot | Setup |
|---|---|---|
| 1 | Movie, cinema view | Settings > View: "Big preview"; rest on a movie with a TMDB picture |
| 2 | Movie, classic | Settings > View: "Classic" (same title) |
| 3 | Series | rest on a series card |
| 4 | Title without a picture | a title TMDB does not know (placeholder with initials) |
| 5 | Live channel | rest on a card of the Live TV row, preview off (Settings > Player: "Live preview on the home screen" off) |
| 6 | Trailer playing | rest on a title with a trailer, wait until the video shows |
| 7 | Calm mode | same, then wait 3 s without a key |
| 8 | Sidebar open | any title, sidebar open |
| 9 | Search | open Search, move to a result, the darkened picture behind the panel |
| 10 | Dark gradient detail | cinema view, title with a bright picture: look at the bottom fade and the reading shade for stripes |

Compare 1:1 (zoom on the bottom fade and the left reading shade). Report: stripes in a gradient, a visibly softer picture, a different crop (top-right alignment in classic, centred in cinema), a colour edge at the screen border (window background / root fill left out, T-296). Send the pairs and I note the result here.
