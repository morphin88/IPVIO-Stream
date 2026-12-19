# T-224g – Detail page and person page on phone and tablet (audit M9, M10, M11, M23)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 9).
Depends on: T-224a (PR #319: `tapOrHold`, `touchHeight`, `isTouch`). Branch `claude/t-224g-detail` is based on `claude/t-224f-lists` (PR #323).

## Goal

Every action of the detail page and the person page is reachable by touch in landscape. Every change is guarded by `isTouch()`; TV and Fire TV keep their code path. D6: no trailer autoplay on touch.

## Changes

| Finding | Change | File |
|---|---|---|
| M9 | The header trailer (`TrailerPreview`, "Stop trailer" button) only exists when `DetailTouchLogic.autoTrailer(touch)`; the "Trailer" button always asks (in the app / YouTube) on touch (`trailerButtonAsks`) | `DetailScreen.kt`, `DetailTouchLogic.kt` |
| M10 | New `ActionRow`: `FlowRow` on touch, the old `Row` on TV; used for the three button rows and the two option rows (quality, language, source) | `DetailScreen.kt` |
| M11 | `EpisodeRow`: `tapOrHold` opens a menu (`OptionPopup`) with "Mark as watched" / "Mark as unwatched" and "Download", the actions of long OK and the Menu key; touch hint on the first episode (`DictT224g`) | `DetailScreen.kt`, `DetailTouchLogic.kt`, `DictT224g.kt`, `Lang.kt` |
| M23 | The profile column of the person page scrolls on touch (`verticalScroll`) | `CastUi.kt` |

Not in this task: M12 (Back works), M13 and M4 (control sizes, T-224a), M14, M15 (accepted or minor). Existing German keys are reused for the menu entries; no protected name changed (no preference key, file name, route, manifest or changed German key).

## Checks

- Ran: `DetailTouchLogicTest` (6) + `DictT224gTest` (4), 10/10 with kotlinc 2.0.21 and JUnit from the Gradle lib folder (a stub `I18nCore` in a scratch file). Syntax read of `DetailScreen.kt` and `CastUi.kt` with kotlinc: only unresolved Android/Compose symbols, no syntax error.
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-233.
- Status: done, not device tested (maintainer tests together after T-224i, D3).
