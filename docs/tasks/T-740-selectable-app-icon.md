# T-740: App icon to choose from

Status: implemented, approved by the maintainer on 2026-12-30. **Not device tested.**

## Goal

The user chooses the app icon and TV banner in the settings: the current logo (default) or one of seven more.

## Icons

Third set. The maintainer rejected a flat set and most of a 3D set, chose "variants of the current logo" and kept Soft and Night.

- Gold, Platinum, Crimson, Ice, Light: the original emblem (`docs/brand/ipvio-logo-source.png`) in other colours,
  `docs/brand/make_logo_variants.py`.
- Soft, Night: rendered with Blender, scenes `soft` and `disc` in `docs/brand/make_choice_icons.py`. Its other scenes are unused.

Pictures in `docs/brand/icons/`: per icon the adaptive picture (864 px = 108 dp) and the banner (640 x 360); overview `preview.png`.

## Implementation

| File | Change |
|---|---|
| `AndroidManifest.xml` | One `activity-alias` per icon, exactly one enabled. The real activity is now `.AppActivity`; `.MainActivity` is the alias of the original icon |
| `MainActivity.kt` and callers | Class renamed to `AppActivity` (file name kept), so notifications, Watch Next, autostart and preview cards open the app with every icon |
| `AppIconLogic.kt`, `AppIcon.kt` | List, order of the switch, `PackageManager` calls |
| `AppearanceStudio.kt`, `StudioPages.kt`, `StudioRows.kt`, `StudioValues.kt` | List "App icon" on Design and colour, picture in a row, undo |
| `SettingsReset.kt`, `SettingsHub.kt`, `DictT740.kt`, `Lang.kt` | Reset, settings search, texts |
| `res/` | Pictures, built by `docs/brand/make_launcher_icons.py` |

**Changed from the plan:** the plan kept `.MainActivity` as the activity and moved the start entry to a new name. Then every user's
home screen entry would have changed with the update. With `.MainActivity` as an alias the entry keeps its name, so the update
changes nothing for users who choose no other icon.

## Decisions

- No stored setting: Android remembers the entry. It is per device, for all profiles, and not part of a backup.
- The logo inside the app stays.

## Risks

- After a switch the home screen may need seconds or a restart; a pinned icon or its position can be lost.
- Fire TV: whether its home screen shows the changed icon or banner is **unverified**.
- Entries must never be removed or renamed (guarded by `AppIconLogicTest`).
- Launchers or scripts that start `com.ipvio.stream/.MainActivity` directly work only with the original icon; `tools/device-test` does so.
- The settings of Android and the installer always show the original icon.
- Translations are written by the assistant, not checked by native speakers.

## Manual test steps

1. Install 1.6, pin the app on the home screen, update: the icon is still in its place and starts the app.
2. Settings > Design and color > "App icon": eight rows with pictures, the cursor on the chosen one; Back returns to the row.
3. Choose every icon on Android TV, Fire TV and a phone: the app keeps running, the home screen shows icon and banner (restart if
   not), only one entry, it starts the app.
4. "Undo" and "Reset" on the page bring the previous and the original icon back.
5. With a changed icon: switch the profile, open a reminder, open a Watch Next card, restart the device (autostart on), update the app.
6. Settings search "icon" opens the page on this row.
7. Android 13+: themed icons on: the original and the five colour versions show the emblem, Soft and Night the play sign.
8. Android 7 (older Fire TV): icon with round corners, not cut off.

## Test results

- Run in the cloud session on 2026-12-30: `testDebugUnitTest` 5,295 tests, 0 failed, 3 skipped; `assembleDebug` succeeded; behaviour-check, ui-check,
  focus-check, untranslated-check and protected-check clean. Android Lint and a release build were not run.
- Nothing device tested: the switch itself, the home screens and the look of the list were not seen on a device.
