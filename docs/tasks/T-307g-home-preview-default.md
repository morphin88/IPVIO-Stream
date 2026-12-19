# T-307g - Live preview on Home off by default on weak devices

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain row 11; plan in `docs/tasks/T-307-home-start-memory.md`.

## Goal
On a weak device the live preview on Home (a second connection and decoder) is off unless the viewer switched it on.

## Files
- `DevicePerfLogic.kt`: `homePreviewDefault(mode, tier)`, `homePreviewValue(stored, mode, tier)`.
- `Playback.kt`: `PlaybackPrefs.init` uses the stored `home_preview` value if the key exists, otherwise the device default; `homePreviewDefault(ctx)`; private `perfMode`.
- `SettingsReset.kt`: the player reset writes the device default instead of `true`.
- `DevicePerfLogicTest.kt`: 2 new tests (8/8 run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **"Never changed" is told apart without a new key:** `SharedPreferences.contains("home_preview")`. The key is written only by the toggle and the reset, so a missing key means the viewer never chose. No storage change; existing key and values untouched.
2. **Who gets "off":** "Weak device" and "Automatic" on memory tier 0. "Strong device" and tiers 1 and 2 stay on (as before). Reason: same rule as T-307c; the viewer who chose "Strong device" decided against savings.
3. **A stored value always wins**, also a stored `true` (a user who switched it on keeps it). A user who switched it off stays off.
4. **Reset** writes the device default (off on a weak device), so "back to the defaults" matches the first start. The key is not deleted.
5. The default is computed when the app starts. Changing "Device performance" later does not change an unset preview until the next start (smallest change; the toggle in Settings still works at once).
6. No UI string changed (protected translation keys).

## Acceptance (device)
Weak device, fresh install: Home shows the still picture or logo for a highlighted channel, no preview plays, Settings > Player shows the switch off. Switch it on: preview plays and stays on after restart. Normal device: unchanged (on).

## Risks
Users on weak devices who never opened the setting lose the preview after the update (they can switch it on). Unverified on device.
