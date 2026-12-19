# T-328 Sports Hub shows only Tennis and Cricket (bug report)

- **Status:** Analysed. Hypothesis only. Needs a device check of the saved data.
- **Dependencies:** none. Shares the league settings with T-332 (no change to the keys).

## Goal
A new user sees all sports in the Sports Hub that are switched on in Settings, not only Tennis and Cricket.

## Findings (code on `dev`)
- Sports on/off is stored per profile in `ipvio_sportleagues`, key `off` (a list of league names that are switched off). See `SportLeagues` in `SportData.kt` (around line 670).
- On first start, all leagues in `SportData.EXTRA_NAMES` are added to `off` once (`seed` = 1). Other leagues are on by default.
- Tennis and Cricket are the only sports whose league names may not be in `EXTRA_NAMES`. **Unverified.** It is also possible that a stored `off` list from an older version still contains the other sports.
- The user's description (only after switching Tennis and Cricket off do other sports appear) fits a stored `off` list or a filter that uses the "on" state of leagues. This needs a device or data check.

## Affected files (to check, no change yet)
- `app/src/main/java/com/ipvio/stream/SportData.kt` (`SportLeagues`, `EXTRA_NAMES`, `SportData.LEAGUES`)
- `app/src/main/java/com/ipvio/stream/SportHub.kt` and the tab code that lists sports
- `app/src/main/java/com/ipvio/stream/SportSettings.kt`

## Acceptance criteria
- On a fresh install, every sport with at least one league that is on is shown in the Sports Hub.
- Existing user settings are kept (the key `ipvio_sportleagues` is protected, section 5; do not rename it).

## Risks
- Changing the seed logic changes what existing users see. This is user-visible and needs approval (CLAUDE.md section 6) before implementation.

## Test steps (maintainer)
1. Fresh install (or clear app data for the profile). Open Sports Hub. Count the sports shown.
2. In Settings > Sports Hub, switch one other sport on. Check that it appears in the Sports Hub.
3. Report the list of sports you see before any change, so the stored state can be compared.

## Documentation needed
CHANGELOG, `docs/BEHAVIOUR-REGISTER.md` entry for the sports list (if the behaviour changes).

## Test results
- Not run.
