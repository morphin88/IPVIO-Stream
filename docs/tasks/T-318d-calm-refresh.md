# T-318d - Daily playlist refresh in a calm moment

**Status:** done in code (16 Dec 2026), **not device tested**. Chain 3 row 4; plan: `docs/tasks/T-318-fast-smooth-start.md` (section T-318d) and `docs/tasks/CHAIN-fast-start.md`. Approved by the maintainer (16 Dec 2026): the list updates later.

## Goal
The silent refresh at the start (download, parse, database write of a playlist that is due, stored list already on screen) no longer runs next to the first screens. It waits for a calm moment and pauses while keys are pressed. Reload by hand, adding and switching stay at full speed.

## Files
- `RefreshCalmLogic.kt` (new): `isSilent`, `mayStart`, `pauseStepMs`, constants, Diagnostics lines, name of the test extra.
- `PlaylistStore.kt`: `awaitCalmRefresh` (wait inside `loadInner` instead of the fixed 4 s), `yieldToSilentWait` (called by `yieldToMigration`, so every viewer action reaches it), `pauseForKeys` at both parser guards (`guard`, `dbGuard`) and at the download chunk check, state flags `silentWaiting`, `silentAbort`, `silentRun`.
- `StartupLogic.kt`: `REFRESH_DELAY_MS` and `refreshDelayMs` removed (replaced); `StartupLogicTest.kt` three tests removed.
- `RefreshTestHook.kt` (new), `MainActivity.kt`: `--ez refresh_due true` (debug and bench builds only) marks the refresh as due.
- `tools/device-test/weak1-autotest.ps1`: switch `-RefreshDue` adds the extra to the measured restarts (not run here).
- Tests: `RefreshCalmLogicTest.kt` (new, 9). Register B-331, TESTING T158, CHANGELOG.

## Decisions (with reasons)
1. **The wait happens inside the load, with `loading = false`.** Moving the refresh out of the start call would make the second call read the stored list again as a "viewer load" (different error and cache handling, `usedCache` false). Inside the call all existing refresh rules stay (B-163, T-303, `shouldMarkRefreshed`). While waiting the list is not "loading": background jobs (`awaitListIdle`), Trakt sync, the screen keep-awake and the Home spinner must not follow a wait of up to 10 minutes. `loading` becomes true again when the work starts. The Home snapshot is dropped at the start of the wait (it is only used for an empty list).
2. **A viewer action ends the wait.** The wait holds the load lock; without a rule a reload by hand would return at once ("already loading") for up to 10 minutes. `yieldToMigration` (called by every action that needs the lock: reload, switch, add, change address, remove) now also calls `yieldToSilentWait`: the wait ends, the silent refresh returns `false` (day not marked, B-163 logic), and the action takes the lock (at most 2 s of waiting for it). A refresh that already downloads is not stopped (as before).
3. **Not while something plays, no cap for that.** The 10-minute cap applies to Home and keys only. During a playback the refresh waits for its end: a refresh next to a stream costs the stream more than a late refresh costs the list. The next start and the background job still refresh the list. Alternative (cap also while playing) rejected: it would parse a large list during a film on a 1 GB box.
4. **Pause by blocking sleep at the existing guards.** The guards (every 2,000 entries in the cache read, in `parseStream`) run on the refresh's own `BgWork.io` thread; no new thread or scope. At most 10 s per pause, 3 minutes in total, then the refresh runs on: constant key presses cannot stop it for good. Reason for the 10 s cap: a download connection must not idle for long (the existing retry resumes it if the server closes it).
5. **Only the silent refresh pauses** (`silentRun` is true only while it works; reset in `load`'s `finally`). Reload, add, switch and the WorkManager job are not paused. The final one-piece write of the stored list file (`writeCache`) has no guard and is not paused; the database write inside the parse is.
6. **Quiet times:** 60 s after U1 and 20 s without a key (plan); 1.5 s without a key to go on during the refresh (a key press means the viewer is moving through the screens; 1.5 s is longer than a held-key repeat gap and short enough that the refresh progresses).
7. **Other playlists** (`refreshOthersDue`, queue rank 73) start after this load returns, so they are later too. Reason: smallest change, they were sequential before.
8. **No stored state, no new key or file.** Test hook only in debug and bench builds (`TestBuildLogic`).

## Acceptance
- Behaviour as in B-331. JVM tests green. behaviour-check 0 missing. CI green.

## Risks
- The list is refreshed later on a normal day (60 s to 10 minutes after Home, later with many keys or a long playback). Approved.
- The silent load holds the load lock during the wait: other lock users (the WorkManager `Updater`, `refreshOthersDue`, `reloadOtherAsync`) see "busy". Viewer actions give way (decision 2); the background ones skip their turn.
- `startupPending` stays true until the load returns; it only matters for an empty list (not the case when the stored list is on screen).
- Compiled by CI only (`PlaylistStore.kt`, `MainActivity.kt`, `RefreshTestHook.kt`). The PowerShell switch was not run.

## Test results
- JVM (kotlinc 2.0.21 compiler jars from Gradle's lib folder + JUnit 4.13.2, not Gradle): `RefreshCalmLogicTest` 9/9, `StartupLogicTest` green (32 tests together).
- Not run here: Gradle build (CI), device, PowerShell script.
- Device steps: B-331; bench script `weak1-autotest.cmd -StartOnly -Bench -Run <CI run id> -RefreshDue ...`: Diagnostics "Refresh: silent update started after N s" (N at least 60), frames in the first 60 s after U1, key bursts during the refresh.
