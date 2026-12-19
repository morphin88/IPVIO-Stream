# T-313 - Start on weak devices: background jobs after Home

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Chain 2 row 6; plan in `docs/tasks/CHAIN-weak-devices-2.md`.

## Goal
On a weak device the stored list read and the first screens come first; background jobs that walk the whole list wait for Home's first rows.

## Analysis (what was already there)
- Category counts (`CatCounts`) already wait for Home (`homeDone`, T-286). Cover index waits for the list read (T-307f). Search index is on demand on weak devices. Genre detection, source index, shrink and migration had only fixed delays and `Calm`.
- The guide (`Xmltv.start` in `PlaylistStore`) already starts when the list is shown (delay capped at 1.5 s); on weak1 the list was shown at 384 s, after the test's 300 s limit. Nothing to change (finding was a timing artefact).

## Files
- `StartupLogic.kt`: `homeKeepsWaiting`, `WEAK_HOME_WAIT_MAX_MS` (10 min), `WEAK_HOME_POLL_MS`, `StartGate.weak`, `StartGate.homeShown`.
- `Calm.kt`: `awaitHomeOnWeak()`.
- `MainActivity.kt`: `StartGate.weak` set at start; genre detection, language versions and source index wait.
- `HomeScreen.kt`: sets `StartGate.homeShown` at milestone U1.
- `PlaylistStore.kt`: `migrateLater` and `shrinkStoredLater` wait.
- `StartupLogicTest.kt`: 4 new tests (31/31 run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **One flag, one cap instead of new timers:** weak = same rule as the small start window (T-302), flag set at U1. Cap 10 minutes because Home took 300 s on weak1 and may never show (player open); a job must not wait for good.
2. **Private categories not delayed:** `PrivateCats.reload` hides private titles from Home rows; a delay could show them. Privacy beats speed.
3. **Database check not made parallel to the list read (not done):** the read path depends on its result (`enterEarlyDb`, migration choice), and the check opens the shared database object; a parallel start risks a double open or a wrong path for every user. Reopen only if a weak-device run shows the check (22.8 s) is the main wait.
4. **Live channels read lean:** `earlyLive` already reads live channels in one query (T-289); no change.
5. No storage, key or UI string change.

## Acceptance (device)
See register B-324.

## Risks
Language versions and source index appear later on weak devices (up to the time Home needs). Unverified on device.
