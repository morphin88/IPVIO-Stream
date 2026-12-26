# T-635: smoother channel list in Live TV

## Goal

Maintainer, 25 Dec 2026, Fire TV stick AFTKM (Android 11), playlist with 56,000 channels: stepping through the channels in
Live TV feels laggy; the background colour changes per channel. "Check whether that costs much memory; if so, remove it."
Release 1.6.

## Findings

### What ran on a focus move (read from the code, not profiled)

| Work | When | Cost |
|---|---|---|
| Two rows fade fill and scale for 160 ms, their content recomposes for the focus ink | every move | two rows |
| List scroll (`holdJump` jumps while the key is held) | every move | new rows are composed |
| Row guide look-up (`liveShows`) | row on screen, not while the key is held | off the main thread |
| **Backdrop: colour wash and faint logo of the channel, 700 ms fade** | channel rested for 200 ms | full screen, every frame of the fade |
| Info panel: 400 ms cross-fade, guide look-up, list of coming shows | channel rested for 200 ms | right part of the screen |
| Whole Live TV tab recomposed | never for a channel move | the focused channel is state read only by the panel |
| Live preview, billboard, palette from the logo | none in Live TV | the colour comes from a hash of the channel name (6 colours), no bitmap analysis |

The AFTKM has 2 GB, so "Device performance: Automatic" is memory tier 1 and the backdrop was on. "Weak device" already
had the plain background.

### Cost of the backdrop (calculated, 1920 x 1080 interface)

- Memory: one full-screen offscreen layer, 1920 x 1080 x 4 bytes = **7.9 MiB** of graphics memory, held while Live TV was
  open. Plus up to 360 x 360 x 4 = **0.5 MiB per channel** in the image cache for the large logo (a second decode beside
  the row logo; smaller logos take less). No palette, no own cache. The memory is not large.
- Time: during a fade every frame redrew the layer: plain fill, two radial gradients per channel (old and new, so four),
  two logos, two linear gradients, then the layer onto the screen: about **8 full screens (about 17 million pixels) per
  frame instead of 1**, for about 42 frames per step. Steps faster than the fade stack a third channel. At rest and while
  the key was held, the layer was still copied onto the screen in every frame: one extra full screen (2 million pixels).

### Measured

Skia software raster of the same layers in headless Chromium on the build container (4 server cores, **not** Android,
**not** the stick's GPU), median of 60 frames, two runs:

| Frame | Time |
|---|---|
| plain page | 0.4 to 0.5 ms |
| plain page plus the finished layer (old backdrop at rest) | 1.2 to 1.4 ms |
| fade frame (old backdrop during a step) | 31 to 35 ms |

It only shows that a fade frame is far more pixel work than a plain one. It says nothing about milliseconds on the stick.

### Since the last release

The backdrop is **not new**: `origin/main` (1.5.8) has the same colours, gradients, logo and fade. New since then in this
screen: the list of coming shows in the panel (T-472), the key look of the rows, the guide clock (T-568), and a still
"LIVE" sign instead of a pulsing one.

## Change

- `LiveNow.kt`: `LiveBackdrop`, its fade and tint removed.
- `LiveTab.kt`: the call removed. Nothing is drawn in its place: the window already paints the plain page colour
  (`MainActivity`, `holeBackground(Bg)`), so a second fill would only be extra work.

The large faint logo belonged to the same layer and is gone with it. Panel, rows, focus and layout are unchanged.
`docs/DESIGN.md` section 9 no longer lists the Live TV backdrop as a gap against "No glow".

## Not solved, not claimed

- An earlier run on this stick showed 48 to 61 % janky frames in the channel list in old and new builds. That this change
  lowers the number is **not shown**.
- While the key is held, the backdrop did not change, so there the gain is only the one full-screen copy per frame. The
  visible gain should be in single steps.
- Further candidates, not touched: the 400 ms cross-fade and the list of coming shows of the panel; the composing of new
  rows during a scroll. Measure on the stick first.

## Affected files

`LiveNow.kt`, `LiveTab.kt`, `docs/DESIGN.md`, `docs/BEHAVIOUR-REGISTER.md` (B-960), `docs/TESTING.md` (T510), `CHANGELOG.md`.

## Acceptance criteria

- [x] Per-channel background removed, plain background
- [x] Focus, keys, layout and panel unchanged in code
- [ ] Device check on the stick (B-960)

## Risks

The page looks plainer. Website screenshots of Live TV may still show the coloured background (unverified).

## Test results

Cloud container, 25 Dec 2026:

- `testDebugUnitTest assembleDebug`: build successful, 4,737 tests, 0 failed, 3 skipped.
- `behaviour-check.sh` (2,298 markers, 0 missing), `ui-check.sh` (nothing over baseline), `focus-check.py` and
  `untranslated-check.py` (0 findings).
- No new unit test: the change only removes drawing code, there is no logic to test.
- Not run: anything on a device or emulator.

## Status

Done in code, not device tested.
