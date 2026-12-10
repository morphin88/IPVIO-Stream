# T-215 – Readable accent marks for low-contrast colour themes such as "Slate" (finding F5 of the T-212 plan)

## Goal
With the colour theme "Slate" (`Look.ACCENTS` index 11, colour 1 `#475569`, colour 2 `#E2E8F0`) the active menu icon and the kicker bar use colour 1, which is 1.65:1 to 2.45:1 against the dark backgrounds (below the 3:1 needed for non-text marks). Colour 2 is 1.23:1 against white, so highlighted text looks like the white focus. Make accent marks readable for every colour theme and background, including "Custom colours". Source: `docs/design/issue-300-themes-plan.md`, section 2, F5.

## Changes
- `app/src/main/java/com/ipvio/stream/ThemeMath.kt` (pure): a rule for the mark colour on the background, e.g. use colour 1 when it reaches 3:1 against the background, otherwise colour 2. No new colour values.
- `app/src/main/java/com/ipvio/stream/Look.kt` / `Ui.kt`: a token for that mark colour (computed from `Look`, like `Accent1`).
- `app/src/main/java/com/ipvio/stream/Sidebar.kt` (lines 329 and 353, active and remote-active ink and tint): use the mark token. Check the other places that draw `Accent1` on the page background (about 12 found by grep, including `Billboard.kt` `Kicker`) and move those that are marks on the background.
- Optional, separate decision: lift "Slate" colour 2 from `#E2E8F0` to a less white value (candidate `#B8C2D0`: 1.80:1 against white, at least 6.9:1 on every background). The preset index stays 11, so stored choices keep their meaning.
- Test: `ThemeMath` rule in a JVM test (existing test file for `ThemeMath`, or a new `*LogicTest`).

## Not changed
SharedPreferences names and keys (`look_accent` values and preset order stay), stored files, backup keys, manifest, phone routes, UI strings and dictionary keys, player and IPTV core.

## Acceptance criteria
1. For every colour preset and every background in `Look.BGS`, the mark colour is at least 3:1 against the background (JVM test over all combinations).
2. For the default colour theme (IPVIO green) the menu and kicker look exactly as today (colour 1 already reaches 11:1).
3. "Custom colours" with a dark colour 1 gets readable marks too.
4. No preset index moves; `look_accent` keeps its meaning.
5. `ui-check.sh` shows no new entry; focus stays white.

## Risks
- Visible change for users of "Slate" and of some dark custom colours (intended).
- Changing the "Slate" values themselves (optional part) changes how that preset looks everywhere; keep it a separate decision.
- Colour-1 fills behind text (buttons) are not marks and must not switch colour; the rule applies to marks on the background only.

## Documentation
`docs/DESIGN.md` 2.1 (mark colour rule), `CHANGELOG.md` line under Unreleased, `docs/TESTING.md` (new test), `docs/design/issue-300-themes-plan.md` (F5 resolved).

## Test results
- JVM tests: `AccentMarkTest` 6/6 passed with kotlinc 2.0.21 (no Gradle). The loop over all presets and backgrounds in `CoreLogicTest` needs `Look` (Compose) and runs in CI.
- Gradle build / CI: runs on PR #303.
- ui-check: 0 over baseline. behaviour-check: no new missing marker.
- Device test (TV, Fire TV): not run; steps in register B-213.

## Implementation (10 Dec 2026, maintainer: "start T-215")
- Measured first: colour 1 is below 3:1 for "Purple" on 9 of 10 backgrounds, "Slate" on all 10, and for most presets on "Vampire" and "Icebox". Only IPVIO green passes everywhere.
- `ThemeMath.markRgb` and `MARK_MIN` (pure), `Look.accentMark`, token `AccentMark` (`Ui.kt`).
- Marks moved to `AccentMark` in 18 screen files: `Sidebar.kt` (active and remote ink, tint), `SettingsHub.kt` (tile icons, notice stripe), `Header.kt` (popup selection tint, border, check), `HomeParts.kt` (TMDB star and value, star, "NOW" badge, progress lines), `HomeScreen.kt` (banner progress), `Billboard.kt` and `LiveNow.kt` (progress), `LiveTab.kt` (icons, selected category tint), `AddPlaylistScreen.kt` (stripes, step circle, choice dot), `ArchivePage.kt` (stripe), `HomeLayout.kt` and `MenuEditor.kt` (outline, dot), `ViewLive.kt`, `SportTab.kt`, `ContentChoiceScreen.kt`, `LoadingOverlay.kt`, `DetailScreen.kt` (selected borders and tints, loading lines), `MetaBadge.kt` (progress), `TopTab.kt` (underline).
- Kept on colour 1: fills behind text or a check (primary hero button, chips, checked boxes, grabbed editor row), gradients and team colours, the style cards. Not touched: `PlayerControls.kt`, `PlayerGuide.kt`, `PlayerArchive.kt` (player and EPG are protected).
- Optional part done on request (maintainer, 10 Dec 2026: "change the Slate preset colours too"): "Slate" is now #7C8BA1 / #B8C2D0 (was #475569 / #E2E8F0). Colour 1 reaches at least 3.6:1 on every background, so marks keep colour 1; text on it turns dark (ink, 5.5:1, as with IPVIO green); colour 2 reaches at least 6.9:1 on every background and 1.8:1 against white (was 1.23:1), so it no longer looks like the focus. Same index 11, so stored choices stay. Register B-216; tests in `AccentMarkTest` and `CoreLogicTest`.
- Docs: `docs/DESIGN.md` 2.1 and 8, register B-213, TESTING T44, CHANGELOG, plan (F5 resolved).
- Register B-077 (language list): its marker line now reads `lerp(Surf, AccentMark, 0.18f)`; the behaviour is unchanged.

## Status
Approved by the maintainer (10 Dec 2026) and implemented. Not device tested.
