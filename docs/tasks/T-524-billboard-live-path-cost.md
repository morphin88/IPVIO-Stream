# T-524 – Billboard: no full-window gradients per frame for stills, placeholders and the live preview

## Goal
The slow frames on Home get cheaper without any visible change.

## Cause (from the performance audit; not confirmed on a device)
`docs/quality/fire-tv-gpu-sweep-2026-12-17-1410`, part "rows" (GPU median / p95): picture off 16.9 / 18.4 ms, default with baked
pictures 18.5 / 72.7, baked plus one live gradient 41.3 / 74.2, old live drawing 72.7 / 93.1. Baking is almost free; one full-window
gradient costs about 23 ms. The slow 10 % of the default run cost as much as the old live drawing. The likely source is the path
without a baked picture (live channels, titles without picture): two full-window gradients per frame, a third one in the placeholder.

## Changes
- Test builds only: every frame is counted by the way the billboard was drawn (`none`, `baked`, `still`, `box`, `full`) together with
  the frames over 33 ms. Logcat line `IPVIO-AUTO: BBPATH ...` every 2 s; `t320-gpu-sweep.ps1` adds the lines up per mask and part
  (`BillboardPathLogic`, `BbPath`).
- While nothing moves (no baked picture, no fade, no trailer hole, no preview) the placeholder, still or logo and the shades are kept
  in one offscreen layer. This is a GPU bitmap made from the same drawing commands, so text, icon and right-to-left stay as they are;
  no second drawing of the placeholder in Android canvas code was needed.
- While a preview of a live channel runs, the two gradients are drawn over the video box only (72 % wide, 16:9, top end). Outside it
  there is only the theme background, on which gradients of the background colour change nothing. The darkening of the search is not cut.
- Test builds only: `bb_mask2` bit 32 draws as before, sweep preset `Still` (default, backdrop off, old way).

## Same picture, checked in the code (not on a device)
- The layer is filled with the background colour first, so the shades blend onto the same colour in the same order as before.
- Still to video: the layer goes off with the video view; outside the video box there is only the background colour.
- Fades between channels, to and from titles without a picture, trailer start and end, the search's darkening, cinema view,
  right-to-left and light designs use the same drawing code as before; a fade or a trailer hole switches the layer off.

## Not changed
Release behaviour apart from the drawing way above, `LegacyBackdrop`, `LightBackdrop`, the baked pictures, the live preview itself.

## Acceptance criteria
1. The screen looks as before (register B-799).
2. On the Fire TV the GPU p95 of the default run gets close to the median on live rows. **Open: needs the device sweep.**

## Risks
- The offscreen layer takes about 8 MB of graphics memory at 1080p while a still or a placeholder is shown.
- While a preview runs the video box is still shaded live in every frame (about half of the window); only a different preview
  surface could avoid that.
- Edge pixels of the cut may differ by one step of colour from dithering; not visible in theory, check on the device.

## Documentation
`CHANGELOG.md`, B-799, test row in `docs/TESTING.md`.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,744 tests, 0 failed, 2 skipped; debug build ok.
- behaviour-check, ui-check, focus-check, protected-check, english-check clean.
- Not run: device, screenshot comparison, the PowerShell script (no Windows).

## Device measurement
Source: `SUMMARY-gpu.txt` in `docs/quality/fire-tv-gpu-sweep-2026-12-23-2114` (one run, Fire TV AFTKM, Android 11, against `dev`). "Old" is the same build drawing as before (`bb_mask2` 32).

| Part "top" | Old | New |
|---|---|---|
| GPU median | 48.5 ms | 21.6 ms |
| GPU p95 | 56.9 ms | 30.5 ms |
| Frame p95 | 77 ms | 53 ms |
| Janky frames (`gfxinfo`) | 90.86 % | 26.43 % |

- Frames over 33 ms per draw way: old `full` 621 of 648; new `box` 111 of 285, `still` 26 of 42; `baked` (part "rows", old) 25 of 1190.
- Part "rows", almost only baked pictures: no difference (GPU median 16.5 against 16.6 ms, p95 18.8 ms both).
- Frames of 200 ms or more: 5 new, 4 old. Cause open.
- Screenshots of Home showed no difference in design.

## Status
Done in code. Measured once on a Fire TV stick (above). The cases of B-799 were not all gone through on the device.
