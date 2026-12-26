# T-362 – Always show playback options on title pages

## Goal

Let users choose the language version, quality or source before every play without pressing "Playback options" first.
Requested by a user who wants to pick the language each time a title has several versions.

## Changes

- `Store.kt`: new profile setting `playOptsOpen` (pref key `play_opts_open` in `ipvio_settings`, default false) and `setPlayOptsOpen`.
- `SettingsExtra.kt`: switch "Always show playback options" in Settings > Audio & subtitles, below the audio languages.
- `DetailOptionsLogic.kt`: `openAtStart(alwaysShow)`, the start state of the options on a title page.
- `DetailScreen.kt`: `showOptions` starts from `openAtStart(AppSettings.playOptsOpen)` instead of `false`.
- `SettingsResetLogic.kt`: `play_opts_open` is reset with the audio settings.
- `DictT362.kt` and `Lang.kt`: the two new texts in all 16 languages.
- `PlayOptionsOpenTest.kt`: JVM tests.

## Not changed

- The options themselves (which dropdowns exist and what they do), the player (`PlayerScreen.kt`), playlist sources, backup format (the key lives in the existing `ipvio_settings` file, which already travels).
- Existing SharedPreferences keys.

## Acceptance criteria

1. Switch off (default): title pages behave as before.
2. Switch on: a title with more than one source, quality or language version opens with its options shown; Play keeps the focus.
3. "Hide options" still closes them on that page.
4. A title with a single version shows no options button and no empty row.
5. The setting is per profile and is reset by Settings > Audio & subtitles > Reset.
6. The new texts exist in all 16 languages.

## Risks

- Visible change only for users who switch it on. The options row makes the page longer; on small screens the description moves down.
- Translations written by the assistant, not checked by native speakers.

## Documentation

- `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` (B-411).

## Test results

- `./gradlew testDebugUnitTest assembleDebug`: 2841 tests, 0 failures, 2 skipped (2026-12-20).
- `.claude/scripts/behaviour-check.sh`: 1263 markers, 0 missing (with the three B-411 markers).
- `tools/device-test/eval-language-versions.sh` on the Android TV emulator (replica mock): 4 passed, 0 failed (no regression in T-356).
- Emulator, replica mock: switch off shows only "Playback options" on Michael; switch on shows "Hide options" and "Source: Automatic" with "2 sources", Play focused; "Hide options" closes them; Shyam Chalisa (one source) shows only Play.
- Not tested: series page with language versions, second profile, real device.

## Status

Implemented, pull request into `dev`. Needs maintainer approval (visible new setting, CLAUDE.md section 6).
