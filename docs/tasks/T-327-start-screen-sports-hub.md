# T-327 App starts in the Sports Hub (bug report, tester build)

- **Status:** Analysed. Not reproduced on `dev`. Waiting for the maintainer to confirm which build was installed.
- **Dependencies:** none. Independent of T-328 to T-335.

## Goal
The app must start on the normal start page, not on the Sports Hub.

## Findings (code on `dev`, commit b8ece62)
- The start page is read from `General.startTab` (`General.kt`) and resolved by `SettingsLogic.resolveStartTab`. It only accepts menu IDs 1 to 4, otherwise it falls back to 0 (Start). The Sports Hub (`MenuLogic.SPORT` = 10) cannot be a start page through this path.
- `MainActivity.kt` (around line 585) switches the tab to `MenuLogic.SPORT` when `AppNav.testSportSignal` is set. That signal is only set by `AutoTest.keyTestExtras` (`AutoTest.kt`, line 129) when the intent carries the extra `autotest_sport`. `keyTestExtras` only runs in test builds (`TestBuildLogic.allowed`).
- Working hypothesis: the tester build was started by the device test script, or a launch intent still carries the test extra. This is **unverified**.

## Affected files (to check, no change yet)
- `app/src/main/java/com/ipvio/stream/MainActivity.kt` (lines 126, 162, 585 to 590)
- `app/src/main/java/com/ipvio/stream/AutoTest.kt` (lines 126 to 130)
- `app/src/main/java/com/ipvio/stream/General.kt`, `SettingsLogic.kt`

## Acceptance criteria
- A normal start (launcher icon, no test extras) opens the saved start page.
- Test builds keep their test start behaviour (T-319, T-322).

## Risks
- Changing the test extras affects the device test scripts (`tools/device-test`). Do not change the script behaviour without checking it.

## Test steps (maintainer)
1. Install the build from the launcher. Do not use the device test script. Open the app. The start page must be shown.
2. Set Settings > Start page to Live TV. Close and reopen the app. Live TV must open.
3. Check whether the installed build is a test build (BuildConfig type in the About screen, or the test build name). Report it.

## Documentation needed
CHANGELOG (if a fix is needed). Nothing else.

## Test results
- Not run. No device available.
