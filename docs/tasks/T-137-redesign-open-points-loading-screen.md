# T-137 Redesign open points: loading screen and logo centring

Status: implemented on `claude/integration-1.6-open-points` (5 Dec 2026), not built, not device tested.
Base: `integration/1.6` (contains `ui/redesign` and T-108). T-108 has priority: no line of T-108 is changed here.

## Goal
Take over the open loading-screen points of `docs/DESIGN.md` section 4 and the logo fault found on `integration/1.6`:
- the remote in the neon logo was off-centre (502/500 instead of 512/512 on the 1024 grid);
- the loading screen turns the emblem slowly (maintainer decision, replaces the breathing);
- the wordmark is beside the emblem, not under it;
- counts of channels, movies and series show during the load (maintainer decision: from the numbers the app already holds, no change to the playlist core).

## Maintainer decisions (5 Dec 2026)
- Manrope: no (keep Outfit, no new font).
- Logo on the loading screen: turns slowly.
- Counts: now, from the existing lists.
- Player parts: take over where they change only the look (own plan step, see the remaining list below).

## Affected files
| File | Change |
|---|---|
| `docs/brand/make_neon_logo.py` | Remote body moved to (512, 512); play button, keys and dot moved by the same offset (+10, +12). New `wordmark()` writes `ic_brand_wordmark.png` |
| `app/src/main/res/drawable/ic_brand_mark.png`, `ic_brand_lockup.png` | Re-rendered by the script (remote centred). Lockup no longer used by the code (kept, see below) |
| `app/src/main/res/drawable/ic_brand_wordmark.png` (new) | "IPVIO" alone, white, transparent |
| `app/src/main/java/com/ipvio/stream/Brand.kt` | New `BrandWordmark` composable; `BrandLockup` kept, now unused |
| `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt` | Emblem turns (12 s per turn, still with Motion off), wordmark beside it, counts line from `PlaylistStore.channels` (recounted every 5 s); breathing removed |
| `docs/BEHAVIOUR-REGISTER.md` | B-088 marker updated; B-089 new |
| `CHANGELOG.md` | Unreleased line |

## Checks
- Centre measured on the rendered PNG: ring 255.5 / 255.5, remote 255.5 / 255.5 (before: 250.5 / 249.5).
- Not run: Gradle build, Kotlin compile, unit tests (no Android SDK here).

## Risks
- `PlaylistStore.channels` is recomputed on each count; the count is taken every 5 s. On the Fire TV with a very large list this is a linear pass; check the load time (T-135 numbers) on the device.
- The design rule "Loading: spinner only, in accent" (DESIGN.md section 4) is overruled by the maintainer decision for this screen. DESIGN.md is not changed here (only the maintainer changes it): the maintainer should update the row.
- Wordmark height 34 dp and emblem 96 dp are estimates; tune on the device.

## Device test steps (maintainer)
1. Start a playlist load: the emblem turns slowly, the "IPVIO" wordmark stands to its right.
2. Settings > View > Motion off: the emblem and the progress streak stay still.
3. During the load the counts line grows: "N Sender · N Filme · N Serien". A category with 0 entries is left out.
4. On a 1080p TV: the emblem is sharp and the remote sits in the middle of the ring.

## Remaining from the redesign open list (not in this task)
- Manrope font: declined by the maintainer (no new font).
- Posters without title: titles stay (maintainer brief).
- Active tab dot: there is no active tab on the home screen.
- Simple mode channel numbers: the data has no channel number (T-131).
- Player parts (`PlayerScreen.kt` and related): planned as its own step, UI-only changes; needs an approved plan first (CLAUDE.md section 5).
- Settings screens, toggles and select rows, empty and error states: look already on the design tokens (T-122 to T-125); no further change found in this review.
