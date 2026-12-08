# T-136 Neon remote logo in the app and on the loading screen

Status: implemented (5 Dec 2026), not built, not device tested.

Renumbered on 2026-12-05 from T-132 / B-046 (IDs already used on the T-108 branch) when `dev` was merged into `integration/1.6`.
Branch: `ui/logo-only` (from `origin/dev`), pull request into `dev`. Requested by the maintainer: use the logo from the screenshot in the app (sidebar or while a playlist loads) with the bold "IPVIO" wordmark, and in better resolution than the screenshot.

## Goal
Show the neon ring with the remote (the screenshot logo) as the in-app mark, and on the loading screen with the bold "IPVIO" wordmark. The screenshot is only 473 x 1024 px, so the mark is redrawn from its geometry and rendered at 1024 px and reduced to 512 px (no upscaling of the screenshot).

## Decision taken (please confirm)
- The in-app mark replaces the earlier mark (remote with a round hole and a white play sign). That mark stays in the launcher icons, the themed icon and the TV banner. Reason: the request names the in-app places only, and launcher icons are a separate, visible change (CLAUDE.md section 6). Open decision for the maintainer.
- The wordmark is "IPVIO" in Inter Black, white (an installed OFL font, drawn into the image; the app does not load it). Manrope is not used (no new font).

## Affected files
| File | Change |
|---|---|
| `docs/brand/make_neon_logo.py` (new) | Renders both PNGs with numpy and Pillow (2x supersampling, block average) |
| `app/src/main/res/drawable/ic_brand_mark.png` | Replaced: 512 x 512 neon emblem (was 256 x 256 rounded-square app icon). Used by `BrandMark` in the sidebar, home screen, add playlist dialog and the picker dialog of the loading screen |
| `app/src/main/res/drawable/ic_brand_lockup.png` (new) | Emblem with bold "IPVIO", 1006 x 419 px, transparent |
| `app/src/main/java/com/ipvio/stream/Brand.kt` | New `BrandLockup` composable (same pattern as `BrandMark`); KDoc of `BrandMark` corrected (no lettering next to it) |
| `app/src/main/java/com/ipvio/stream/LoadingOverlay.kt` | Loading screen uses `BrandLockup` with height 80 dp (was `BrandMark` 64 dp), same pulse while moving |
| `docs/BEHAVIOUR-REGISTER.md` (B-088 new), `CHANGELOG.md` (Unreleased) | Documentation in line with the code |

Not changed: launcher icons (`ic_launcher*`, the app icon from `docs/brand/make_icons.py`), manifest, preferences, player, IPTV core. No version change, no release notes (no release is prepared).

## Acceptance criteria
- Sidebar (left, right, top), home screen, add playlist dialog and the loading screen's picker show the neon emblem.
- The loading screen ("Loading playlist") shows the emblem with "IPVIO" on the right, centred vertically, and the progress line below as before.
- No hard-coded colour in Kotlin (the logo is an image; `ui-check.sh` unchanged).

## Risks
- The logo is a raster image: it is sharp at the sizes used (512 px for at most 72 dp on xxhdpi), but it does not scale to a larger size without quality loss.
- The lockup's wordmark is part of the image, so it cannot follow a language or a font setting. "IPVIO" is a brand name, so this is intended.
- On the TV home screen (launcher) the old mark stays until the maintainer decides on the launcher icons.

## Checks run here
- `docs/brand/make_neon_logo.py` runs and writes both files (sizes above). The result was opened as an image on a dark background and checked by eye: ring, remote, keys, play sign and wordmark are complete; the play triangle corners are sharp.
- `.claude/scripts/behaviour-check.sh`: 0 missing markers (B-088 added).
- `.claude/scripts/ui-check.sh`: exit 0 (no new hard-coded colour or radius).
- Not run: Gradle build, Kotlin compile, unit tests (no Android SDK here; the change is a resource plus one composable and one call site; no pure-Kotlin logic was added, so no JVM test was written).

## Device test steps (maintainer)
1. Build and install the debug app. Start it: the loading screen shows the neon emblem with "IPVIO" in bold white to its right, and the thin progress line below. The emblem and the wordmark are sharp, not blurred.
2. Load a playlist (or use the existing one): during the load the emblem still pulses as before; when the load ends, the app opens without a flash.
3. Open the sidebar (expanded with text and collapsed, left, right and top position in Settings > View): the neon emblem shows at the top, and the menu items work as before.
4. Home screen: the emblem at the start of the top bar (72 dp) shows the new mark.
5. Add playlist screen (Settings > Playlists > add): the emblem at the top (36 dp) shows the new mark.
6. Check on a 1080p and a 4K TV: no visible blur on the emblem at the sizes above.
7. Check the launcher icon and the TV banner: they still show the old remote mark (expected, see open decision).

## Open decisions for the maintainer
- Launcher icon, themed icon and TV banner: keep the earlier mark or switch to the neon mark (then `make_neon_logo.py` would need a square launcher version and a banner; a separate task).
- Whether the sidebar's collapsed bar should use the lockup (it currently uses the emblem only, since the bar is narrow).
