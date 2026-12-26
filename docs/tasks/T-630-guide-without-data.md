# T-630 TV guide without data

Issue #525, both proposals. Approved by the maintainer on 25 Dec 2026 for release 1.6, including the change to the TV guide (protected area,
`CLAUDE.md` section 5).

## Goal
A playlist without guide data does not repeat "No guide data available" in every row, and says what to do.

## Change
- `GuideSetupLogic.kt` (new, JVM tested): when the panel shows and when Settings warns.
- `PlayerGuide.kt`: no channel of the shown category has a show (preload of the 80 nearest channels, and no channel of the list found in the
  loaded guide): one `HubEmpty` with "Set up guide" beside the channel column; the rows have no line of their own. Not while the guide loads.
  A row that gets a show after all removes the panel. Right on a channel goes to the button, Left on the button back to the channel.
- "Set up guide" closes the player into Settings > Live TV & guide (the way "All settings" in the guide already does).
- `SportUi.kt`: `HubEmpty` takes a modifier for its button.
- `SettingsHub.kt`: "No EPG address found" in the warning colour, with "Add an EPG address below."
- `DictT630.kt`, `Lang.kt`: 4 new texts. `Epg.kt`: the status text is now a constant (same text).

## Acceptance criteria
B-944 and B-945 in `docs/BEHAVIOUR-REGISTER.md`.

## Risks and limits
- "The list" is the category shown on the left. A category without data shows the panel although another category may have data.
- A channel beyond the 80 nearest that only has data from the provider's per-channel request (not in the loaded guide file) is not known in
  advance: the panel shows until such a row is scrolled to, then it goes away.
- A request that fails (no network) counts as no data.
- The detail field above the grid still says "No guide data available" for the selected channel.
- The other empty results in Settings ("No guide data received (…)") keep their colour: only the missing address was asked for.

## Test results
See "Checks" at the end. Not device tested.

## Checks (cloud session, 25 Dec 2026)
- `./gradlew testDebugUnitTest assembleDebug`: successful, 4641 tests, 0 failures, 3 skipped.
- `behaviour-check.sh` (0 markers missing), `ui-check.sh`, `focus-check.py`, `untranslated-check.py`, `protected-check.sh origin/dev`: clean.
- `english-check.sh origin/dev`: reports only the German translation keys in code.
- Not tested: the panel, its focus and the warning on an emulator or device.

## Status
Implemented, waiting for the device test.
