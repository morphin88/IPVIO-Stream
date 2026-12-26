# T-514 – Detail page: picture and shades in one layer

## Goal
Scrolling the detail page fills the screen less often. No visible change.

## Cause (performance audit, checked on `dev`)
`DetailScreen.kt` draws the backdrop picture and two or three full-screen shades under the scrolling list in every frame, without a
layer of their own.

## Changes
Picture and shades are one box with an offscreen layer while no trailer hole exists (the way `LiveBackdrop` does it). The trailer
placeholder, which draws nothing itself, stands after this box instead of between picture and shades.

The trailer placeholder draws nothing (it only reserves and measures the place of the web view under the app, and takes no
touch or focus), so its new place in the order shows in no state. The page colour is filled first inside the layer, so picture and
shades blend as before.

While a new screen fades in (`screenEnter`), picture and shades now fade as one group; before, each was faded on its own. This
lasts a fraction of a second and was not seen or compared on a device.

## Not changed
Picture, shades, trailer behaviour.

## Test
No JVM test: the effect is drawing on the device only. Manual steps: B-796.

## Risks
About 8 MB of graphics memory at 1080p while the page is open, also on weak devices (movie page).

## Documentation
`CHANGELOG.md`, B-796.

## Test results
Gradle unit tests and debug build (see the commit). Not run: device, no time or frame was measured.

## Device measurement
None usable: in `docs/quality/fire-tv-gpu-sweep-2026-12-23-2114` (one run, Fire TV AFTKM, Android 11, against `dev`) the two builds showed different films. The look of the detail page was not checked on the device.

## Status
Done in code, not device tested.
