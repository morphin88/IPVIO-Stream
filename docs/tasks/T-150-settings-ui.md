# T-150 – Settings UI pass

## Goal

UI pass for the settings hub and its pages (tile grid, toggle and select rows, groups with one line of explanation) following `docs/UI-WORKFLOW.md`.

## Changes

- Expected files (to confirm): `SettingsHub.kt` and the settings pages it opens: TBD after the audit.
- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, tests: TBD.

## Not changed

Stored SharedPreferences names and keys, backup JSON keys, German UI keys, authentication and signing.

## Acceptance criteria

1. TBD after the audit and the approved plan.

## Risks

- Visible change: plan approval needed.
- Settings touch many stored values: any change of a key loses user data (CLAUDE.md section 5).

## Documentation

`docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`.

## Test results

- Everything: not run (plan only, no code written for this task yet unless stated in Goal).

## Status

Needs maintainer approval before implementation.

planned
