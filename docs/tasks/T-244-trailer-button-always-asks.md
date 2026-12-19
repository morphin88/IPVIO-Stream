# T-244: Trailer button always asks (issue #339)

**Status:** implemented on branch `claude/issue-339-trailer-choice` from `dev`. Not compiled with Gradle, not device tested. No pull request yet.

## Goal

The "Trailer" button on the detail page (also from the cinema view) opens the choice "Play in app" / "Open with YouTube" on every device. Before, with "Play trailers automatically" on (default), TV opened YouTube at once, so the choice never appeared on TV. Maintainer decision (issue #339): option A, the button always asks; the setting controls only the preview behind the header.

## Cause (verified in code on `dev`)

- `DetailScreen.kt` (Trailer button): with `General.trailerPreview` on, the button called `openTrailer` directly (T-032).
- `DetailTouchLogic.trailerButtonAsks(autoSetting, touch)` returned `!autoSetting || touch`, so on TV with the setting on it never asked.
- `General.trailerPreview` also drives the header preview (`trailerOk`), so one switch controlled two things.

## Affected files

- `app/src/main/java/com/ipvio/stream/DetailTouchLogic.kt`: `trailerButtonAsks()` now takes no parameters and returns `true` (the rule is pure and testable; the setting is no longer an input).
- `app/src/main/java/com/ipvio/stream/DetailScreen.kt`: the Trailer button branch opens the choice menu via the rule; the header preview (`trailerOk`, `trailerAuto`) is unchanged.
- `app/src/test/java/com/ipvio/stream/DetailTouchLogicTest.kt`: the old YouTube-at-once test is replaced by `trailerButtonAlwaysAsksInTheAppOrOnYoutube`.
- `docs/BEHAVIOUR-REGISTER.md`: B-233 updated (TV part, marker); new entry B-262.
- `docs/TESTING.md`: row T85.
- `CHANGELOG.md`: entry under Unreleased.
- `docs/tasks/WORK_STATE.md`: handoff update.

No change to `TrailerDialog.kt`, `TrailerLogic.kt`, `PlayerScreen.kt`, the playlist or IPTV core, SharedPreferences keys or stored data.

## Acceptance criteria

- TV, setting on (default): "Trailer" shows the menu; "Play in app" plays in the app; "Open with YouTube" opens YouTube.
- TV, setting off: same menu.
- Touch: same menu as before.
- Header autoplay (2 s) still follows its own setting.
- Cinema view: same menu; Back returns to the cinema view.
- JVM test for the rule passes.

## Risks

- Reverses the T-032 decision: users who wanted the direct YouTube path need one more press. Option C (remember the choice) was not chosen.
- The row on TV is already full; the menu must still fit on Fire TV (device test).
- Focus on the first menu entry on TV (remote) must work.

## Checks

- `.claude/scripts/behaviour-check.sh`: see the report in the final message.
- JVM test `DetailTouchLogicTest` compiled and run with the local Kotlin compiler 2.0.21 (`kotlin-compiler-embeddable` from the Gradle distribution) and JUnit 4.13.2: 6 of 6 tests passed. Not run with Gradle (Claude cannot run Gradle here).
- Not run: Gradle build, lint, detekt, ktlint, device tests.

## Test steps for the maintainer

1. Setting "Play trailers automatically" on (default). Open a movie with a trailer and press "Trailer": the menu "Play in app" / "Open with YouTube" appears. Choose "Play in app": the trailer plays in the app; Back returns to the detail page.
2. Same movie, "Trailer" > "Open with YouTube": YouTube opens; Back returns to the detail page.
3. Setting off: "Trailer" shows the same menu.
4. Cinema view: open a title, press "Trailer": the menu appears; both choices work; Back returns to the cinema view.
5. Phone or tablet (touch): the menu as before.
6. Fire TV: the menu fits the button row; the first entry has focus; Back closes the menu without starting anything.

## Documentation

`CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` (B-233, B-262), `docs/TESTING.md` (T85), this file.

## Status of tests

| Check | Result |
|---|---|
| `DetailTouchLogicTest` (JVM, local kotlinc 2.0.21 + JUnit 4.13.2) | 6 of 6 passed |
| Gradle unit tests / build / lint | not run |
| Device or Fire TV | not run (B-262 "not device tested") |
