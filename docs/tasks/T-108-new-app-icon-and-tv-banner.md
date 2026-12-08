# T-108 – New app icon and TV banner

Branch `claude/wonderful-noether-19frel`. Maintainer's request (4 Dec 2026, in German): new logo for the TV app. The maintainer picked their own artwork (remote with play button and six colour keys in a neon frame), with two edits: the colour keys glow less, and the glow around the remote's outline is removed. Then: "create the banner and the rest".

## Goal
App icon (launcher, all densities) and the Android TV / Fire TV banner show the new logo.

## Change
| File | Change |
|---|---|
| `docs/brand/app-icon-source.png` | New: the approved artwork, 1254 × 1254 px, black background |
| `docs/brand/make_icons.py` | New: builds every file below from the artwork (Pillow, numpy); run from the repository root |
| `res/drawable/ic_logo_fg.png` | Adaptive icon foreground, 432 px (108 dp); the logo is 232 px wide, inside the 66 dp safe circle, so round and square launcher masks do not cut it |
| `res/drawable/ic_launcher_background.xml` | Colour `#01040E` → `#000000` (the artwork's background) |
| `res/drawable/ic_launcher_foreground.xml` | Comment only |
| `res/mipmap-*/ic_launcher.webp`, `ic_launcher_round.webp` | Legacy icons for Android 7 / 7.1 (minSdk 24), 48–192 px; round version with a circular mask |
| `res/drawable/banner.png` | TV banner 640 × 360: logo left, "IPVIO" right in Orbitron Black (weight 900, 2 px stroke) |
| `docs/brand/fonts/` | Orbitron (SIL Open Font License, `OFL.txt`); used only to draw the banner image, not bundled in the app |

| `res/drawable/ic_brand_mark.png` | In-app mark (`BrandMark` in `Brand.kt`: sidebar, home, loading screen, add playlist), 256 px RGBA: the rounded square opaque, the glow around it as soft transparency (maintainer decision, 4 Dec 2026) |
| `Brand.kt` | KDoc only |

Unchanged: file names, manifest (`android:icon`, `roundIcon`, `banner`), all code.

## Follow-up (maintainer, 4 Dec 2026)
- Banner shows only "IPVIO" ("STREAM" removed). Font changed from Inter to Orbitron after a comparison of seven fonts; the maintainer asked for it a little bolder (weight 900 plus a 2 px stroke).

## Risks
- Visible to every user (launcher and TV home). No data or code affected.
- The `monochrome` layer (Android 13 themed icons) still uses the foreground image, which is opaque; a themed icon shows a plain square. This was the same before.
- The artwork is a raster image; at 48 px the six keys are only a coloured spot.

## Tests
No unit test possible (resources only, CLAUDE.md section 17). Images checked visually here (preview of foreground, banner and every mipmap size). Behaviour check: 92 markers, 0 missing; no register entry touched. Not built, not device tested.

## Device test steps
1. Install the debug build on Fire TV: the app row shows the new banner (logo + "IPVIO"), not cut, sharp.
2. Android TV / Google TV: home screen "Apps" row shows the banner; Settings > Apps shows the round icon, the logo not cut by the circle.
3. Android phone or tablet (optional): launcher icon with round and squircle masks, logo complete.
4. Open the app: the sidebar, the home screen, the loading screen and "Add playlist" show the new logo (remote in the neon frame) instead of the play symbol; the glow has no dark box around it.

## Status
Implemented, not built, not device tested.
