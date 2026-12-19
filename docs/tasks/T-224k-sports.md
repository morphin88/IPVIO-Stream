# T-224k – Sports hub on phone and tablet (audit T1, T3, T4, T5)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 7).
Depends on: T-224a (PR #319: `touchMin`, `touchHeight`, `touchTarget`, `isTouch`). Branch `claude/t-224k-sports` is based on `claude/t-224j-settings` (PR #327): **merge only after #327** (and with it #326 to #319).

## Goal

The sports hub is usable by touch in landscape. Every change is guarded by `isTouch()`; TV and Fire TV keep their code path. The preferences `ipvio_sportfavs`, `ipvio_sportleagues`, `ipvio_sporthub` are not touched.

## Changes

| Finding | Change | File |
|---|---|---|
| T1 | The alert card jumps to the game on a tap (`pointerInput` + `detectTapGestures`, no focus); touch hint "Tap: to the game" (`DictT224k`) | `SportAlerts.kt`, `SportTouchLogic.kt`, `DictT224k.kt`, `Lang.kt` |
| T2 | already covered: `FilterPill` uses `touchHeight` since T-224a | - |
| T3 | Action row of the match page scrolls sideways on touch | `SportMatch.kt` |
| T4 | News dialog: text column scrolls on touch, "Close" stays below | `SportLeague.kt` |
| T5 | `FRow`, the "Fix channel" row and the hub sport row at least `touchMin()` high; `TableClose` uses `touchTarget()` | `SportUi.kt`, `SportTab.kt`, `SportTable.kt` |

Not in this task: T6 (header scrolls away), T7, T8 (also on TV), T9 (G5, Back on the hub). No protected name changed (no preference key, file name, route, manifest or German key); the German key of the new text is new, existing keys are unchanged.

## Checks

- Ran: `SportTouchLogicTest` + `DictT224kTest` 7/7 (kotlinc 2.0.21, JUnit from the Gradle lib folder); parse check of the six changed Compose files with kotlinc (no syntax error; unresolved Android symbols only); `behaviour-check.sh` and `ui-check.sh` (see commit message).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-237.
- Status: done, not device tested (maintainer tests together after T-224i, D3).
