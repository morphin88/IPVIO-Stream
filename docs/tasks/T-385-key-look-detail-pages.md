# T-385 – Redesign pilot: movie and series page on TV in the key look

## Goal
Bring the maintainer's element choices (docs/redesign/STATUS.md, rounds 1 to 3) to the first real pages. Looks only: no button, key path or data changes.

## Affected files
- `KeyLook.kt` (new): `LocalKeyLook`, `KeyButton`, `KeyFocusFill`, `focusColors`, `keyEdge`, `keyClip`.
- `ThemeMath.kt`: `focusFillRgb`. `Ui.kt`: key tokens. `AppIcons.kt`: `Film`, `Restart`.
- `HomeParts.kt` (`HeroButton`, `DetailPill`), `Components.kt` (`PillButton`), `Dropdown.kt` (`FilterPill`, `OptionRow`): read `LocalKeyLook`; unchanged when it is false.
- `DetailScreen.kt`, `DownloadUi.kt`, `DetailTouchLogic.kt` (`keyLook`).
- `LocalPillButtons` (T-380) is gone: the series page no longer uses pills.

- Weak device: no shadows, no full-screen background on the series page, 960x540 background on the movie page.
- Series page: the episode area ended above the bottom edge at the default display size (also before this task); it now uses the UI scale and covers the page margin.

## Acceptance criteria
- B-620, B-433, B-134 and B-139 still hold. Phone and tablet unchanged. Other pages unchanged.

## Risks
- Movie page: the buttons are in one row instead of three, so Up and Down between button rows is now Left and Right.
- Icons without text are harder to learn; the name on focus and the screen reader text cover this.
- Performance on Fire TV is not measured.

## Status
Implemented on `redesign`. Not device tested.

Checks run: `testDebugUnitTest` (3123 tests, 0 failures, 2 skipped), `assembleDebug`, and pictures of the real screens with sample data (rest, focus on buttons, a second accent, weak device; TV size only). Phone and tablet were not drawn.
