# T-295 – Billboard GPU load, stage 3: cross-fade and fade without an intermediate buffer

Depends on T-294 (the baked pictures) and T-292 (switch bit 4 = old layers). Next: T-296.

## Goal

The change from one title's picture to the next, and the fade-in and fade-out of the whole billboard, no longer need a buffer the size of the screen. Same length (600 ms, with "Motion" off 0) and same curve (`tween`, default easing) as the old `Crossfade`.

## Changes

- `BillboardBackdropBaked.kt`: with two baked pictures the old one is drawn opaque and the new one over it with the paint alpha `t`, both in the same draw step (`drawBackdrop`); the two `graphicsLayer` boxes (`BakedLayer`) of T-294 exist only with bit 4 set. A baked picture fading out to a title without a picture is drawn in the same pass with alpha `1 - t`.
- `Billboard.kt`, `HomeScreen.kt` (`BillboardLayer`): the fade of the whole billboard is the new parameter `fade` of `BillboardBackdrop` (before: `Modifier.graphicsLayer { alpha = fade() }` of the caller). In the baked way it uses `CompositingStrategy.ModulateAlpha` while only one opaque baked picture is drawn, otherwise `Auto` (the group buffer, as before). The old way (`LegacyBackdrop`) applies the same `graphicsLayer` as before.
- `BillboardBakeLogic.kt`: `liveShadeScale` and `modulateAlpha` (the two decisions of the draw step), tested.
- `BillboardInfo` keeps its own short cross-fade (450 ms); it is text over a small area, not a buffer the size of the screen.

## Why the result is the same (and where it is not)

- Opaque old picture plus new picture with alpha `t` gives `t * new + (1 - t) * old`. The old `Crossfade` drew both children with alpha over the background: `t * new + (1 - t)^2 * old + t * (1 - t) * background`, a small dip towards the background in the middle of the fade. The order of the maintainer ("old picture opaque, new one over it") removes the dip: **a slightly different look in the middle of a fade** (no darkening).
- `ModulateAlpha` for the whole billboard: the baked picture is one opaque draw, so the paint alpha equals the group alpha. The background fill under it (`holeBackground`, until T-296) has the same colour as the root background, so it adds nothing. With a hole, live shades, a live channel or a fade between two pictures the checks in `modulateAlpha` choose `Auto` (overlapping layers would differ).

## Not changed

Duration, curve, Motion off, trailer and live preview, calm mode, `BillboardInfo`.

## Acceptance criteria

1. Changing the title shows a cross-fade of 600 ms (none with Motion off); no dip towards the background.
2. Entering and leaving the Home billboard (520 ms) looks as before.
3. Bit 4 gives the old two-layer fade and the group buffer.
4. `BillboardBakeLogicTest` (3 new tests) passes.

## Risks

Compose behaviour of `ModulateAlpha` with `drawWithContent` cannot be checked here (no Android SDK): CI compiles, a device shows it. Fallback: bit 4.

## Documentation

CHANGELOG, register B-304, `docs/TESTING.md` T131.

## Test results

- `BillboardBakeLogicTest` 16/16 (13 of T-294 plus 3 new) run here with kotlinc 2.0.21 and JUnit 4.13.2 (not Gradle).
- Parser check of the changed files; no type check possible here. Not run: Gradle (CI, see below), device.

## Status

done in code (stage 3); CI and device test open.
