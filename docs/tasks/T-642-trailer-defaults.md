# T-642 Trailers off for new installs

## Goal
Trailers on the detail page and on Home default to off for new installs (maintainer decision, December 2026). An existing install keeps its trailers on, once. Part 2 (long OK on a Home title opens "Play trailer") is not in this task yet.

## Changes
| File | Reason |
|---|---|
| `TrailerDefaultLogic.kt` (new) | Migration rule: new install off, existing install keeps on once. Pure logic |
| `General.kt` | Defaults `false`; migration runs before the keep-awake writes (they would make a new install look existing) |
| `TrailerDefaultLogicTest.kt` (new) | The rule |
| `BEHAVIOUR-REGISTER.md` (B-967), `TESTING.md` (T517), `CHANGELOG.md`, `WORK_STATE.md` | Documentation |

## Not changed
`StyleLogic.kt`: the presets still set `trailerHome` as before (`Values.trailerHome = true` default). Applying a style that has it on still turns it on. **Open decision.**

## Assumption (unverified)
A new install has an empty `ipvio_general` file before the first `General.init`. Checked in the code: DevicePerf and Parental write there only on user actions. Not checked on a device.

## Risks
- Reset settings turns trailers off for an existing install too (the keys are reset to the new default).
- A backup from before T-642 that lacks the trailer keys restores "off" on a new install and "on" on an existing one, through the same rule.

## Acceptance criteria
B-967 steps 1 to 5 on a Fire TV or Android TV.

## Status
Part 1 (defaults and migration) in code on branch `claude/trailer-defaults-off`. Not built here (no Gradle). Part 2 open.
