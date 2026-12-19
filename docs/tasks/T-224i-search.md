# T-224i – Search on phone and tablet (audit M16, M18-M21)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 9).
Depends on: T-224a (PR #319: `isTouch`, `touchHeight`, `touchTarget`, `tapOrHold`). Branch `claude/t-224i-search` is based on `claude/t-224h-player` (PR #325).

## Goal

Search is fully usable by touch in landscape: type with the device keyboard, tap a suggestion or hit, clear, nothing cut. Every change is guarded by `isTouch()`; TV and Fire TV keep their code path. D9: device keyboard by default on touch; the setting "Device keyboard in search" and its preference key (`sys_kb`) are unchanged, only the effective value on touch changes.

## Changes

| Finding | Change | File |
|---|---|---|
| M16, D9 | `SearchTouchLogic.deviceKeyboard(setting, touch)` (= `LiveTouchLogic.deviceKeyboard`): field instead of the app keyboard on touch. The area under the field takes the free height and scrolls on touch (no fixed 290 area, no spacer) | `SearchScreen.kt`, `SearchTouchLogic.kt` |
| M18 | `MiniChip` takes `onLong` (`tapOrHold`): long press on a last-search chip removes it on touch | `SearchScreen.kt` |
| M19 | Heights through `touchHeight`: suggestion row, last-search chip, clear X, hero buttons; `touchTarget` on the "Clear history" / "Show all" links | `SearchScreen.kt` |
| M20 | Back leaves to Home at once on touch (`backLeavesAtOnce`) | `SearchScreen.kt` |
| M21, D9 | Guide search dialog: fills the screen with a 12 dp margin on touch, device keyboard, "Close" pill (existing entry "Schließen"), hit rows `touchTarget` | `GuideSearch.kt` |
| (same class as M21) | "Show all" last-searches dialog: 90 % of the height on touch instead of up to 640 dp | `SearchScreen.kt` |

Not in this task: M17 (accepted in the audit). No protected name changed (no preference key, file name, route, manifest or German key). No new text, so no new `Dict*` file.

## Checks

- Ran: `SearchTouchLogicTest` 4/4 (kotlinc 2.0.21, JUnit from the Gradle lib folder); syntax read of `SearchScreen.kt` and `GuideSearch.kt` with kotlinc (no syntax error; unresolved Android symbols only).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-235.
- Unverified: the device keyboard may cover part of the guide search hit list on some devices (no `imePadding` added, the repo uses none).
- Status: done, not device tested (maintainer tests together after T-224i, D3).
