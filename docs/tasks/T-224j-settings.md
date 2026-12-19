# T-224j – Settings for setting up the app on phone and tablet (audit P1-P4, P6, P7, P13)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 6).
Depends on: T-224a (PR #319: `isTouch`, `touchHeight`). Branch `claude/t-224j-settings` is based on `claude/t-224i-search` (PR #326).

## Goal

Every setting needed to set the app up is reachable by touch and every row is fully visible in landscape. Every change is guarded by `isTouch()`; TV and Fire TV keep their code path. No stored value is touched: a hidden setting is only not shown, nothing is reset (the preference keys are unchanged).

## Changes

| Finding | Change | File |
|---|---|---|
| P1 | "Adjust screen" (edge calibration) hidden on touch (`SettingsTouchLogic.showEdgeCalibration`) | `SettingsHub.kt` |
| P13 | "Colour keys" section hidden on touch (`showColourKeys`) | `SettingsHub.kt` |
| P4 | `PillRow`: `FlowRow` on touch, the old `Row` on TV. Used for the clear-history row, both backup rows, the playlist action row, the learned 4K limit row, the reminder rows. Download title `weight(1f)` on touch instead of 420 dp | `SettingsHub.kt`, `SettingsExtra.kt`, `DownloadUi.kt` |
| P6 | Live view panel chips, segments and "Done" use `touchHeight(32.dp)` (P7 `StepButton` / `OptionRow`: already done by T-224a) | `ViewLive.kt` |
| P2 | Phone search card: height limit and `verticalScroll` on touch | `RemoteUi.kt` |
| P3 | Five hints that named long OK or the Menu key read "touch and hold" on touch (`SettingsTouchLogic.hint`); five new texts in `DictT224j.kt` (16 languages), registered in `Lang.kt` | `SettingsHub.kt`, `SettingsExtra.kt`, `DictT224j.kt`, `Lang.kt` |

Not in this task: P4 update card row (`UpdateCard.kt` is not in the file list of this task; its first element is a `weight` toggle that does not fit a `FlowRow`), the sidebar entry of the phone search (H2, T-224d), P5, P8 to P12, P14 to P17 (T-224k, T-224l or accepted in the audit). The Live TV settings hint "OK ... starts the best quality" in the bundle toggle now reads "Tapping starts the best quality" on touch. No protected name changed (no preference key, file name, route, manifest or German key).

## Checks

- Ran: `SettingsTouchLogicTest` (6) + `DictT224jTest` (4), 10/10 (kotlinc 2.0.21, JUnit from the Gradle lib folder); syntax read of the five changed Compose files with kotlinc (no parse error; unresolved Android symbols only).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-236.
- Open: native review of `DictT224j.kt`; `FlowRow` loses the vertical centring of the reminder row on touch (cosmetic); the phone search card height limit 460 dp is a guess (**unverified**).
- Status: done, not device tested (maintainer tests together, D3).
