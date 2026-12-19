# T-318e - Cheaper Home frame

**Status:** done in code (16 Dec 2026), **not device tested**, nothing measured. Chain 3 row 5; plan: `docs/tasks/T-318-fast-smooth-start.md` (section T-318e, analysis C2 to C4) and `docs/tasks/CHAIN-fast-start.md`. Approved by the maintainer (16 Dec 2026), also the visible change (vignette gone).

## Goal
Less work for the render thread and GPU on every Home frame: the Hero (slideshow at the top) is drawn as one baked picture, baked pictures do not need an upload on first draw, posters do not carry two fills under the loaded picture.

## Files
- `HomeFrameLogic.kt` (new, pure): Hero cache size, Hero key, hardware-copy rule, card underlay rule, parallax and strip rules.
- `BillboardBake.kt`: `HeroShades`, `bakeHero`, separate Hero cache (`peekHero`, counted in `count`/`bytes`, emptied by `clear`), shared `source()`, `finish()` = hardware copy.
- `HeroBaked.kt` (new): `HeroBakedPicture` composable (one draw step, parallax in the draw, fade between two baked pictures via `BakedDeck`).
- `HomeScreen.kt` (`Hero`): uses `HeroBakedPicture`; the old layers stay behind the mask bit.
- `Components.kt` (`PosterCard`), `DemoMode.kt` (`ArtImage` gets `onLoaded`): underlay only until the poster has loaded.
- `BillboardPerfLogic.kt`: bits 32 (`NO_HERO_BAKE`), 64 (`NO_HW_BITMAP`), 128 (`NO_LEAN_CARDS`); `describe` names them.
- Tests: `HomeFrameLogicTest` (new, 8), `BillboardPerfLogicTest` (updated: mask now cut at 255). Register B-332, TESTING T159, CHANGELOG.

## Decisions (with reasons)
1. **Hero bake size = the Hero box (window width x Hero height), capped by `BillboardBakeLogic.bakeSize`** (1280 x 720, 960 x 540 on a weak device). A full-width Hero of 1920 x ~600 bakes to about 1280 x 400 (2 MB). Same rule as the billboard, so no new size logic.
2. **A cache of its own (2 entries, 1 on a weak device)**, not the billboard cache: the billboard cache holds 4 (2) entries and a slideshow of 5 to 10 slides would push the billboard pictures out. A miss only costs a new bake from Coil's disk cache.
3. **Radial vignette dropped in the baked Hero** (plan). The two linear gradients keep their stops. It is the only visible difference; `bb_mask` 32 draws the old layers for comparison.
4. **No `background(Bg)` under the baked Hero.** The Hero box leaves it out in baked mode; the draw step fills the background itself only where needed: everything while no baked picture exists, and the strip at the top that the parallax frees.
5. **Parallax kept, applied in the draw step** (`translate(top = dy)`) to the baked picture, which now includes the gradients (before only the picture moved; the gradients stood still). Reason: one layer, no `graphicsLayer`. The visible difference is small (the left and top gradient move with the picture by up to 40 % of the scroll). Zero with "Motion: off", as before.
6. **Cut or fade as the slideshow decided** (`HeroSlideLogic.fadeMs`): `BakedDeck.show(img, fadeMs)`; two opaque pictures, the new one drawn with the fade alpha over the old (one pass, no layer).
7. **While the baked picture is not there, the live gradients are drawn** (background + two gradients, no picture). Before, the Coil picture popped in the same way. If a bake fails (picture cannot be loaded), the deck shows nothing and the gradients stay, like a failed picture before.
8. **Hardware copy on the bake thread** (`Bitmap.copy(HARDWARE, false)`, API 26+, `HomeFrameLogic.hardwareCopy`). The software bitmap is recycled after a successful copy (nobody else holds it). On `null` or any exception the software bitmap stays and gets `prepareToDraw()` as before. Reasons: no texture upload on the render thread at the first draw; memory moves from the Java heap to graphics memory (good for the 1 GB heap limit). Cache bytes in Diagnostics use `allocationByteCount`, which is valid for hardware bitmaps. The experimental `BillboardSurface` draws with a hardware canvas, which accepts hardware bitmaps.
9. **Cards: underlay dropped once the poster has loaded**, only for non-live cards (live logos are transparent, padded, `Fit`: keep them). A poster that fails keeps the underlay (`onSuccess` is the only trigger). `loaded` is remembered per poster address; the coil `crossfade` is off globally (`DevicePerf.kt`), so the underlay does not show through a fade. Risk: a poster with transparent areas now shows the row background there instead of the gradient (posters are opaque photos; judged small).
10. **Nothing stored.** No preference, file, key or backup field. The new mask bits live only in debug and bench builds.
11. Not done: cards' `focusZoom` layers, badges, and the billboard switch upload beyond the hardware copy (plan item C3 asked only for the underlay). The cross-fade of the billboard stays as T-295.

## Acceptance
- B-332 behaviour; `bb_mask` 32/64/128 restore the old drawing; JVM tests green; behaviour-check 0 missing; CI green.

## Risks
- Compose code compiled by CI only (`HeroBaked.kt`, `HomeScreen.kt`, `Components.kt`, `BillboardBake.kt`). The hardware bitmap path is **unverified on a device** (drivers that refuse `HARDWARE` copies fall back to software through the null/exception path).
- Visible: vignette gone, slightly different parallax. Approved.
- Whether the frame time falls is **not measured**; compare `bb_mask` 0 and 224 in the bench build.

## Test results
- JVM (kotlinc 2.0.21 compiler jars from the Gradle lib folder + JUnit 4.13.2, not Gradle): `HomeFrameLogicTest`, `BillboardPerfLogicTest`, `BillboardBakeLogicTest` 40 of 40.
- CI `build.yml`: run 49899578323 failed (`hardwareCopy` called on the wrong object), fixed in `0624b62`; run 49899927997 green (debug and bench build).
- Not run here: device.
- Device steps: B-332.
