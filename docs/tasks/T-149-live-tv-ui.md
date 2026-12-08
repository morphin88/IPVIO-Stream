# T-149 – Live TV UI pass

## Goal

UI pass for the Live TV tab and views (rows, guide, categories) following `docs/UI-WORKFLOW.md`. The player and its channel info overlay are not part of this task.

## Changes

- Expected files (to confirm): `LiveTab.kt`, `ViewLive.kt`, `LiveNow.kt`: TBD after the audit.
- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, tests: TBD.

## Not changed

`PlayerScreen.kt`, `PlayerLive.kt` (player, protected), EPG core, stored names, German UI keys.

## Acceptance criteria

1. TBD after the audit and the approved plan.

## Risks

- Visible change: plan approval needed.
- Live TV is the most used screen; D-pad order must not change. Only a device test shows this.

## Documentation

`docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`.

## Test results

- Everything: not run (plan only, no code written for this task yet unless stated in Goal).

## Status

Needs maintainer approval before implementation.

planned
