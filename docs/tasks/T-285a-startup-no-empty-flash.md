# T-285a – Cold start: no "No channels yet" and no "Add playlist" when a playlist is saved

## Goal

A cold start with a saved playlist must go from the window straight to the loading skeleton and then to the home screen.

Measured on a Smart TV Pro (Android 14, debug build of `dev` 294acd73), 4 recorded cold starts, 13 Dec 2026:

- The first frame showed "No channels yet" with the "Add playlist" button for 0.5–0.8 s before the skeleton.
- Cause (logged): the home screen shows the skeleton only while `PlaylistStore.loading` is true. That flag is set in `loadInner`, and the start-up load is started by a `LaunchedEffect` after the first frame. At the first frame nothing said "a playlist is coming".
- Related, seen on the earlier `dev` (6 of 10 recorded starts while the TV was busy): the app opened the "Add playlist" screen although a playlist was saved. `adding` is decided at the first composition from `PlaylistStore.savedUrl`. The saved playlists are Compose state (`mutableStateListOf`) filled by the "list-preread" thread; a first composition whose snapshot was taken before that thread finished saw an empty list.

## Changes

- `MainActivity.kt`
  - `onCreate`: `if (!pick) PlaylistStore.savedUrl(this)` just before `setContent`, so the saved playlists are read before the first frame (fixes the race). Not on the profile picker path.
  - `AppContent`: local `startupPending` state, true from the first frame when a playlist is saved and no interrupted add is resumed.
  - Start-up `LaunchedEffect`: `startupPending` is cleared on every way out: resumed add, no saved playlist, the start-up load returning (also early returns and errors), cancellation.
  - Passes `startupPending` to `HomeScreen`.
- `HomeScreen.kt`: new parameter `startupPending` (default false); the skeleton branch uses `StartupLogic.showSkeleton`.
- `StartupLogic.kt`: `startupPending(hasSaved, resumeAdd)` and `showSkeleton(loading, startupPending, hasError, empty, computing)`. Pure logic.
- `StartupLogicTest.kt`: 10 tests.

## Review decisions (3 independent reviews, 13 Dec 2026)

- A stored "has playlist" flag was compared with the in-memory flag. All three reviews chose the in-memory flag: the skeleton must end when the start-up load returns, which only memory knows; a stored flag would still need that, adds a key to the protected `ipvio` prefs, and right after a box start with a late keystore it would show an endless skeleton instead of today's "Add playlist".
- No existing stored value can stand in for it: `persist()` writes `lists_enc` also for an empty list.
- `PlaylistStore.loading` is not reused as the flag: two early returns in `load()` would leave it set, and it also starts other work (Trakt sync, keep-awake).

## Dependencies

None.

## Not changed

- No SharedPreferences key, file name or format (CLAUDE.md section 5). No UI string.
- `PlaylistStore` load logic, the player, playlist sources and EPG.
- The gray window before the first frame, the skeleton length and the empty-rows hint while the home rows are built: separate tasks.

## Acceptance criteria

1. A cold start with a saved playlist never shows "No channels yet" or the "Add playlist" screen (10 recorded starts, at least 5 while the TV is busy).
2. A load error with an empty list still shows its error text, not the skeleton.
3. Without a saved playlist the app opens "Add playlist" as before.
4. An interrupted add is still resumed on the "Add playlist" screen.
5. The rule of the skeleton is unchanged when no start is pending (JVM test).

## Risks

- `savedUrl` before `setContent` runs the decrypt of the saved list on the main thread (or waits for "list-preread" doing it). The first composition did that already; the cost is measured on the TV (see test results).
- If the start-up load never returns, the skeleton stays. The load ends with the stored list, an error or the loading overlay, as before.

## Documentation

- `CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` B-287, `docs/TESTING.md` T112.

## Test results

- Gradle `testDebugUnitTest`: 1792 tests, 0 failures, 0 errors; `StartupLogicTest` 19/19 (13 Dec 2026).
- `.claude/scripts/behaviour-check.sh`: 758 markers, 0 missing. `protected-check.sh`: no change in protected identifiers. `ui-check.sh`: 0 entries over baseline. `english-check.sh`: no finding in this change.
- Code review by 2 independent agents: no correctness problem found; the comment, register, CHANGELOG and test findings are fixed.
- Device (Smart TV Pro, Android 14, debug build, saved playlist with 14,124 entries in database mode), 13 Dec 2026:
  - Criterion 1: 10 cold starts, all with a screen recording running (TV busy). In all 10 the first app frame is the skeleton, then the home. No "No channels yet", no "Add playlist" screen.
  - Before the change (same TV, same build type, 4 recorded starts): "No channels yet" showed for 0.5–0.8 s in all 4.
  - Cost of reading the saved list before the first frame: time to first frame (Android "Displayed") median 7330 ms after vs 7347 ms before (10 vs 6 starts, debug build): no measurable difference.
- Criteria 2–4 on device: not run (they need a playlist error, no playlist, and an interrupted add). Criterion 5: JVM test.

## Status

Implemented and device tested (criterion 1), branch `fix/t-259-startup-no-empty-flash`. Not committed.
