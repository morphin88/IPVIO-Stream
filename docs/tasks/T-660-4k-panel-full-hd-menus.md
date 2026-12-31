# T-660 4K TV with Full HD menus is taken for a Full HD screen

## Problem
On a 4K TV a movie with a 4K source and another one started with the other one, with the notice that 4K does not suit the device.
"This device:" (Settings > Player > Source & quality) is built from the same value.

## Cause
`DeviceCaps.init` takes the screen height from the display modes only. Android TV often draws its menus at 1920x1080 on a 4K
panel and then lists only that mode. Read over adb on an Android TV 11 with a 4K panel: one mode 1920x1080, `vendor.display-size`
empty, `sys.display-size` = 3840x2160, HEVC decoder up to 4096x2176.

## Change
- `Playback.kt`: on a TV, `vendor.display-size` and `sys.display-size` are read too. Both, on every Android version: the TV above
  fills only the second one, although it runs Android 11 (Media3 `getCurrentDisplayModeSize` reads only the first one there).
- `PlaybackLogic.kt`: `QualityLogic.screenHeight` takes the largest of the modes and the stated sizes. It can only raise the value,
  and only on a TV. The 4K decoder check is unchanged.

## Acceptance criteria
- Modes 1080, `sys.display-size` 3840x2160, 4K decoder: quality limit 4K. Without the decoder: Full HD.
- Phone, tablet, and a TV with both properties empty or unreadable: as before.

## Risks
- Visible effect (CLAUDE.md section 6, needs the maintainer's approval): "Automatic" now starts 4K sources on such TVs. A provider
  connection that is too slow for 4K then stutters; the existing fallback and the learned limit apply.
- A box that states a fixed 4K size while a 1080p screen is connected would get 4K too.
- **Unverified:** smoothness of real 4K playback on such a TV.

## Test results
- `testDebugUnitTest` 4844 tests, 0 failed, 3 skipped; `assembleDebug` builds.
- Android TV 34 emulator (1080p, property cannot be set there): "This device: Full HD screen · 4K decoder: yes", as before.
- Android TV 11 with a 4K panel: release 1.6 shows "This device: Full HD screen · 4K decoder: yes", a debug build of this
  branch "This device: 4K screen · 4K decoder: yes". So the app itself can read the value. 4K playback was not tried.

## Status
Done. Screen detection checked on a 4K TV; 4K playback not tried.
