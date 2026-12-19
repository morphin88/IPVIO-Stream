# T-307d - Smaller billboard bake on weak devices

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 9; plan in `docs/tasks/T-307-home-start-memory.md`.

## Goal
Where memory is short, the baked Home billboard picture (T-294) uses less memory: the bake cache goes from about 15 MB (4 entries of up to 1280 x 720) to about 4 MB (2 entries of up to 960 x 540).

## Files
- `BillboardBakeLogic.kt`: `SMALL_MAX_W/H` (960 x 540), `SMALL_CACHE_SIZE` (2), `maxW/maxH/cacheSize(small)`, `bakeSize(..., small = false)`.
- `BillboardBake.kt`: `bake` reads `DevicePerf.profile.smallImages`, resizes the LRU cache (`fit`), asks Coil for the smaller source and bakes with the small size.
- `BillboardBakeLogicTest.kt`: 4 new tests (24/24 run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **Switch = `DevicePerf.profile.smallImages`** (set by "Weak device" and, since T-307c, by "Automatic" on tier 0), no new setting. Reason: one rule for "short on memory", "Strong device" stays sharp, no storage or string change.
2. **RGB_565 source decode not done** (the plan said "may"). Reason: the source is a photo that is drawn under dark gradients, 565 shows banding there; the source bitmap is freed right after the bake, and at 960 x 540 it is only about 2 MB for a moment. Not worth a visible loss.
3. **Cache resized, not recreated** (`LruCache.resize`): a changed setting takes effect at the next bake and evicts the oldest entries. Cached keys are unchanged (no size in the key): an entry baked large stays usable until evicted.
4. Tier 1 and 2 and "Strong device": unchanged (default `small = false`).

## Acceptance (device)
On a 1 GB device in "Automatic" (or "Weak device"): Home billboard shows, softer on a 1080p TV; "Memory after Home" (T-307a) shows the bake cache at about 4 MB or less. Other devices look as before.

## Risks
Softer picture on 1080p with a weak box (scaled up from 960 x 540). Measurement before and after is open.
