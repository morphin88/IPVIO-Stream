# T-332 Remove the colour keys section from General settings

- **Status:** Planned. Not started. Maintainer agreed ("mir egal", 2026-12-17).
- **Dependencies:** none. Check T-160 and T-165 (colour key popup) before change.

## Goal
Remove the colour keys section at the bottom of Settings > General. The app is used on phones, so the red, green, yellow and blue remote keys are not needed here.

## Affected files (to check)
- `app/src/main/java/com/ipvio/stream/SettingsHub.kt` (General page)
- `app/src/main/java/com/ipvio/stream/ColourKeyLogic.kt` and the colour key popup, only if the section is the only user

## Acceptance criteria
- The colour keys section is gone from General.
- Colour key actions that are used elsewhere (for example in the player) keep working.
- Removing the feature: `docs/BEHAVIOUR-REGISTER.md` entry removed in the same change, and the CHANGELOG says so (CLAUDE.md section 7a).

## Risks
- Removing a feature needs approval (section 6). The maintainer agreed to this task; confirm the exact scope before code change: section only, or the popup too.
- Phone-remote colour key routes (T-160) must not break.

## Test steps (maintainer)
1. Settings > General. The colour keys section must not appear, at the top or bottom.
2. Open a channel and use the remote buttons that worked before (if any). Nothing changes.

## Documentation needed
`docs/BEHAVIOUR-REGISTER.md`, `docs/FEATURES.md`, CHANGELOG.

## Test results
- Not run.
