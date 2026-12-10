# T-212 – Selectable UI styles (issue #300): plan and design proposal

Status: **approved as recommended (10 Dec 2026), pull requests into `dev`. T-212a to T-212d done. Not device tested; CI built T-212a and T-212b. Next: device test of B-209 and B-210 by the maintainer.**

## Goal
Answer issue #300 ("Modern UI themes and customizable app styles": minimalist, modern dark, premium large-screen; layout, colour scheme, menu style, home screen) with the smallest change that keeps today's look for existing users.

## Result of this step
- Plan and design proposal: `docs/design/issue-300-themes-plan.md` (what exists, impeccable critique with 11 findings, four style proposals with token tables, three options compared, recommendation, steps, risks, decisions, manual test steps).
- Visual sketch: `docs/design/issue-300-styles-sketch.jpg` (source `issue-300-styles-sketch.html`), four home screens side by side.

## Summary of the recommendation
Styles as **named presets over settings that already exist** (background, menu position and text, home "Big preview"/"Classic", banner, trailer, card picture, preview on highlight) plus two small style treatments (neutral quick tiles, kicker without bar). The colour theme is never changed by a style. One new key `look_style` in `ipvio_settings` (per profile); a missing key means today's look, so there is no migration. First version: IPVIO (default), Minimal, Modern dark; Cinema optional.

## Affected files (whole task; T-212a changed the first four and the test)
`StyleLogic.kt` (new, pure), `Look.kt`, `Store.kt`, `SettingsResetLogic.kt`, `SettingsHub.kt`, `ThemeCard.kt`, `DesignPreview.kt`, `Ui.kt`, `HomeParts.kt`, `Billboard.kt`, one new dictionary file; test `StyleLogicTest.kt`; docs `DESIGN.md`, `SETTINGS.md`, `FEATURES.md`, `BEHAVIOUR-REGISTER.md` (B-209, B-210), `TESTING.md`, `CHANGELOG.md`.

Not affected: player and IPTV core, `Backup.kt` `NAMES`, manifest, phone routes, existing preference keys and their meaning, existing dictionary keys.

## Subtasks
T-212a model and storage, T-212b style tab, T-212c treatments, T-212d docs (details in the plan, section 5). Each needs a device test before the next one.

## T-212a – model and storage (done)
- New `StyleLogic.kt` (pure Kotlin): styles IPVIO (0), Minimal (1), Modern dark (2) with the values of the plan's table, treatments `neutralTiles` and `kickerBar`, `sanitize`, `changes` (the list shown before OK, in display order), `matches`, `touchesOtherProfiles`.
- `Look.kt`: `styleIdx` state and `style` getter; `reset()` sets IPVIO. `Store.kt` (`AppSettings`): reads `look_style` in `init` (missing = IPVIO, nothing written) and `setStyle` stores it. `SettingsResetLogic.kt`: `look_style` in the Design reset group.
- Test `StyleLogicTest.kt` (13 tests). Run here with kotlinc 2.0.21 and JUnit 4.13.2 (no Gradle): `StyleLogicTest`, `SettingsResetLogicTest`, `LookDefaultsLogicTest`, 21/21 passed. `Look.kt` and `Store.kt` use Android/Compose and were not compiled here.
- No visible behaviour yet, so no register entry; B-209 (style tab) and B-210 (treatments) stay reserved for T-212b and T-212c.
- Device test for T-212a: update over an existing install; the look must be unchanged everywhere (nothing reads the style yet). Settings > Design and color > Reset still works.

## T-212b – style tab (done)
- `SettingsHub.kt` (`DesignPage`): new first tab "Style" (German key "Stil"); the other tabs move one position right. Three `ThemeCard`s (style background with the user's colour theme, check on the current style); highlighting sets the preview (background, menu position), shows the description and "Changes: …" from `StyleLogic.changes` (or "This style is set."), and, with more than one profile, that start page settings apply to all profiles. OK calls `AppSettings.applyStyle` and shows a toast. Name, description and change-list keys in `STYLE_NAMES`, `STYLE_DESCRIPTIONS`, `styleSettingLabel`.
- `Store.kt` (`AppSettings`): `styleValues()` (current values) and `applyStyle()` (existing setters: `setLook` with the user's accent, `SidebarPrefs.set`, `General.setHomeClassic`, `setHeroSec`, `setTrailerHome`, `setCardView` with the user's card size, `setPreviewStyle`, then `setStyle`).
- `DesignPreview.kt`: `menuPos` preview; the small screen now draws the menu left, right or at the top (current setting or highlighted style). Before, it always drew it on the left.
- `DictT212.kt` (12 texts, 16 languages, written by the assistant, native review open), registered in `Lang.kt`; `TRANSLATION-QUEUE.md` section. Reused existing keys: "Hintergrund", "Menü", "Immer mit Text", "Startseite", "Banner wechselt", "Trailer auf der Startseite", "Beim Markieren".
- German keys chosen by the assistant, because the style tab needs them (D7 asked the maintainer for them): "Stil", "Minimal", "Modern dunkel" and the rows in `DictT212.kt`. Changing a key before the release only means editing the row and the code line.
- Register B-209; `SETTINGS.md`, `TESTING.md` T43, CHANGELOG.
- Tests: `DictT212Test` (7). Run with kotlinc 2.0.21: `StyleLogicTest`, `SettingsResetLogicTest`, `LookDefaultsLogicTest`, `DictT212Test`, 28/28 passed; translations checked through `I18nCore.translate`. `SettingsHub.kt`, `Store.kt`, `DesignPreview.kt` and `Lang.kt` need Android/Compose and were not compiled here.
- Device steps: B-209 in `docs/BEHAVIOUR-REGISTER.md`.

## T-212c – treatments (done)
- `Ui.kt`: `DS.TileNeutral` (computed: `Tok.Card` to `Look.bg`, icon `Look.accent2`; no new colour value) and `DS.tileTone(hue)`, which returns it when `Look.style.neutralTiles` is set.
- `HomeScreen.kt`: the five quick tiles take their colours through `DS.tileTone`.
- `Billboard.kt` (`Kicker`): the accent bar is drawn only when `Look.style.kickerBar` is set; used by the home banner, the live banner, the classic home banner and the detail page.
- Icon colour: the plan said "accent icon"; colour 2 (highlight) is used instead of colour 1, because colour 1 of some themes is too dark on the background (finding F5, task T-215).
- T-213 (approved, implemented in the same PR) removed the kicker bar for every style, so the `kickerBar` flag and its branch are gone again.
- Register B-210, CHANGELOG. No new JVM test: the flags are tested in `StyleLogicTest`; the rest is Compose.

## T-212d – docs (done)
- `docs/DESIGN.md`: new section 2.6 "Styles" (table, rules, code anchors) and a status line in section 8; subsection rather than a new top-level section, so the section numbers other docs refer to stay.
- `docs/FEATURES.md`: row for the styles. CHANGELOG line.

## Dependencies
- Branch decision D6: pull requests into `dev` (`ui/redesign` no longer exists on the remote).
- IDs: renumbered on 10 Dec 2026 after `dev` took T-211, B-208 and TESTING T41 for the MDBList work: this task was T-211 and is now T-212 (B-208 -> B-209, B-209 -> B-210, TESTING T41/T42 -> T42/T43, `DictT211` -> `DictT212`); the follow-up tasks T-212 to T-216 became T-213 to T-217. Next free after this branch: T-218, B-211.

## Acceptance criteria (for the implementation)
- An updated install looks exactly as before; no key is written until the user picks a style.
- Picking a style changes only the settings listed in the plan's table; the colour theme never changes.
- The change list is visible before OK; nothing is written on highlight.
- `ui-check.sh` shows no new hard-coded colour or radius; focus stays white, 1.04, 160 ms.
- `StyleLogicTest` green in CI; device steps 1 to 10 of the plan pass on a TV and a Fire TV.

## Risks
See the plan, section 6 (overwriting hand-tuned settings, device-wide keys across profiles, menu on top, neutral tiles, translations).

## Decisions
D1 to D7 taken as recommended (plan, section 7). D8 (separate tasks for findings outside #300) is open.

## Documentation needed
Done for this step: plan, sketch, this file, CHANGELOG line, WORK_STATE entry. For the implementation: see "Affected files".

## Test results
- Plan step: documentation only.
- T-212a: JVM tests 21/21 passed with kotlinc 2.0.21 and JUnit 4.13.2 (no Gradle). Not run: Gradle build, CI, device.
