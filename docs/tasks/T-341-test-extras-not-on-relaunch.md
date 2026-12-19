# T-341 App opens the Sports Hub after every restart (test builds)

- **Status:** fix in code, **not built, not device tested**. Follow-up of T-327 (not reproduced then). Register B-390, TESTING T208.

## Problem (maintainer, 18 Dec 2026)
After every restart of the app the Sports Hub opens instead of the start page.

## Analysis (code at `ce885764`)
- The start page cannot be the Sports Hub: `SettingsLogic.resolveStartTab` accepts only the menu numbers 1 to 4, otherwise Start. The hub's own start tab (`SportHubPrefs.startTab`) only applies after the hub is open.
- The only code that selects `MenuLogic.SPORT` at start is the `LaunchedEffect(AppNav.testSportSignal)` in `MainActivity.kt`. The signal is raised by `AutoTest.keyTestExtras` when the launch intent carries `autotest_sport`, in `onCreate` and `onNewIntent`, in test builds only (debug and bench).
- The device scripts (`t339-start-perf`, `t322-sport-perf`) start the app with that extra. The system keeps the first intent of the task. When the process is ended and the app is opened again from Recents or the apps row (or the instance is restored), the system hands that intent back to `onCreate`, extras included, so every restart opened the Sports Hub. **Unverified on the device** (inferred from the code; it fits "since the script runs", test builds only).
- If the installed build is the store/release build, this is not the cause: `keyTestExtras` returns at once there. Then please say so.

## Fix
`KeyTestLogic.honourOnCreate(flags, hasSavedState)` (pure): `onCreate` acts on the test extras only when the instance is new and the intent is not marked as started from history (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`). `onNewIntent` is unchanged, so the scripts still work (their start while the app is running, and the cold start by `am start`, carry no history flag).

## Risks
- A script start that the system reports as from history would be ignored; `am start` does not set that flag. Not verified on the device.
- Not compiled with Gradle (CI is the check).

## Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2): `KeyTestHonourLogicTest` 4/4. Not run: Gradle, device.

## Test steps (maintainer)
1. Run a script that opens the Sports Hub (`t322-sport-perf.cmd`). Press Home, remove the app from Recents or force stop, open it from the launcher or the apps row: it opens the start page.
2. Run the script again: it still opens the Sports Hub (`autotest_sport` works).
