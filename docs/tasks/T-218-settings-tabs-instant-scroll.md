# T-218 – Settings tab row scrolls at once

## Goal
On settings pages with tabs side by side, the row slid slowly behind the cursor (app-wide soft scrolling `SmoothSpec`), so the focused tab was not visible right away. The maintainer (10 Dec 2026): the cursor must be visible at once.

## Changes
- `app/src/main/java/com/ipvio/stream/SettingsTabs.kt` (`SettingsTabBar`): the tab row is wrapped in `CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec)`, the existing spec of the add-playlist screen and the playlist dialog (no animation, small margin). Only the row's horizontal scrolling is affected; the page keeps its own scrolling.

## Not changed
SharedPreferences, stored files, backup keys, manifest, phone routes, UI strings, player and IPTV core. B-180 behaviour (one row, focus back to the chosen tab).

## Acceptance criteria
1. Right/Left through the tabs of "Design and color", "Player" and "View": the focused tab is fully visible at once.
2. The page content below scrolls as before.
3. B-180 test steps still pass.

## Risks
Low. The same spec is already used on two screens.

## Documentation
Register B-217, CHANGELOG.

## Test results
- JVM tests: none (focus scrolling of a Composable).
- behaviour-check: no new missing marker. ui-check: 0 over baseline.
- Gradle build / CI: on the pull request.
- Device test: not run.

## Status
Implemented on request (maintainer, 10 Dec 2026). Not device tested.
