# T-129 Design stage C, package 8: Logo and app icons

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-7-logo` (from `ui/stage-c-6-numbers-calibration`). Depends on T-112 (chosen mark, `docs/brand/`). Approved by the maintainer (3 Dec 2026: "finish the complete UI adjustment yourself"); DESIGN.md section 5 asked for an approved task for exactly this.

## Goal
Replace the 3D ribbon play mark by the chosen mark (remote with a round hole and a white play sign, gradient `#4ADE80` to `#2DD4BF`) in the in-app mark, the app icons and the TV banner.

## Affected files
| File | Change |
|---|---|
| `docs/brand/make_assets.py` (new) | Renders the mark from the SVG numbers with Pillow (the plain renderers here lack SVG masks) and writes all files below; run from the repository root |
| `app/src/main/res/drawable/ic_brand_mark.png` | 256 x 256 mark, transparent (used by `BrandMark`, same file name and size, no code change) |
| `app/src/main/res/drawable/ic_logo_fg.png` | 432 x 432 adaptive icon foreground: mark inside the safe zone on the navy of `ic_launcher_background.xml` |
| `app/src/main/res/drawable/ic_logo_mono.png` (new), `ic_launcher_monochrome.xml` (new), `mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml` | Themed icon: white silhouette (before the themed icon reused the coloured foreground) |
| `app/src/main/res/drawable/banner.png` | 640 x 360 TV banner: mark left, "IPVIO" in white on IPVIO Navy |
| `app/src/main/res/mipmap-*/ic_launcher.webp`, `ic_launcher_round.webp` | Legacy launcher icons for Android 7.x (minSdk 24) |

Manifest components, package name and resource names that code refers to are unchanged (`R.drawable.ic_brand_mark`, `@drawable/banner`, `ic_launcher_foreground`).

## Not in this package
- **Manrope wordmark:** no new font (maintainer decision). The banner wordmark is set in Inter Bold (an installed OFL font, drawn into the image only; the app does not load it).
- The in-app text "IPVIO" next to `BrandMark` stays as it is.

## Risks
- Raster assets were rendered here and checked by eye on the banner and the foreground only (see Test results). Check the launcher icon and the banner on the real device.
- Fresh launcher icons appear after the update; launchers may cache the old one until a restart.

## Device test steps
1. Home screen of Fire TV / Android TV: the app tile banner shows the new mark and "IPVIO" on dark navy.
2. App icon in the app list (phone or tablet with the app, if used): the remote mark on dark navy, centred, not cut off by round or squircle masks.
3. Android 13 or later with themed icons: the icon is a single-colour silhouette.
4. Start the app (loading screen, profile picker): the mark at the top looks like the new one, not the old ribbon.

## Test results
- Rendered by `docs/brand/make_assets.py`; the banner and the adaptive foreground were opened as images and look right (mark centred in the safe zone, wordmark not overlapping).
- `.claude/scripts/protected-check.sh`: no change in protected identifiers.
- Not built, not device tested.
