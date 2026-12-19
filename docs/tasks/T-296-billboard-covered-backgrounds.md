# T-296 – Billboard GPU load, stage 4: do not paint covered backgrounds

Depends on T-294 and T-295 (the opaque baked picture) and T-292 (switch bit 8 = paint them again). Next: T-297 (only after the maintainer's measurement).

## Goal

Fills that nothing shows any more are not painted: the window background, the root background while the baked picture covers the whole screen, the fill behind the baked picture, and the colour gradient under a loaded card picture. No visible change.

## Changes

- `MainActivity.kt`: the theme's window background (`Theme.Material.NoActionBar`) is taken off after three drawn frames of the decor view (`window.setBackgroundDrawable(null)`, in a `post`, not during the draw). Until then it is there, so the start shows no other colour. Bit 8 puts the saved drawable back, also at run time (`BbSwitch.onChange`). The root `holeBackground(Bg, skipWhenCovered = true)` (`MainActivity.kt`, root `BoxWithConstraints`).
- `TrailerPreview.kt` (`holeBackground`): new parameter `skipWhenCovered`; the fill is left out in the frames in which `BillboardCover.covers` says yes. The hole for the trailer is unchanged.
- `BillboardBake.kt` (`BillboardCover`), `BillboardBackdropBaked.kt`: `BakedBackdrop` registers the check while it is composed (and removes it when it leaves). The check reads the same states as the draw step (fade value, hole, baked pictures) plus the bounds of the billboard, so it is right for the very frame being drawn: no frame with a gap, and the fill is back as soon as the billboard fades, a trailer plays, the picture is missing or the picture does not reach every edge (screen inset, sidebar layout). `BillboardBakeLogic.opaqueCover` is the rule (tested).
- `BillboardBackdropBaked.kt`: the own `holeBackground(bg)` of the baked backdrop is gone (the baked picture is opaque; without it the root background is the same colour). Bit 8 keeps it.
- `HomeParts.kt`: `RowPosterCard` and `LandscapeCard` paint the gradient behind the picture only until the TMDB picture is loaded (`onSuccess`; read while drawing, so no recomposition). Provider covers and logos (maybe with transparency) keep it. `PosterTile` (2:3, favourites and lists) too, only for TMDB posters of movies and series (not live logos).

## Not changed

Focus glow, border, zoom 1.04 / 1.12 and the darkening of the other cards (`DESIGN.md`). Screens other than Home and Search: their own backgrounds stay.

## Risks

- A black or wrong colour where a fill was left out. Guards: the window background is taken off only after three frames; the root fill is skipped only when the billboard paints the whole root rect opaque in the same frame; with a hole, a fade, a missing picture or a different layout the fill is painted.
- Whether the billboard covers the root rect on a given device (overscan / screen inset setting) is **unverified**: if not, the root fill stays and this part saves nothing. The measurement with bit 8 shows the difference.
- Other windows under the app (a trailer in a `WebView` under the compose view): the hole is unchanged; the WebView area outside the video was never visible.

## Acceptance criteria

1. No colour flash at the start; no gap or black bars on Home, Movies, Series, Live TV, Settings, Search, the player.
2. With the trailer playing, the video shows through the hole as before; after it ends the picture is back.
3. `--ei bb_mask 8` paints the window background, the root fill and the backdrop fill again.
4. `BillboardBakeLogicTest` (2 new tests for `opaqueCover`) passes.

## Documentation

CHANGELOG, register B-305, `docs/TESTING.md` T132.

## Test results

- `BillboardBakeLogicTest` 18/18 (16 + 2) run here with kotlinc 2.0.21 and JUnit 4.13.2 (not Gradle). Parser check of the changed files.
- Not run: Gradle (CI, see below), device, screenshots.

## Status

done in code (stage 4); CI and device test open.
