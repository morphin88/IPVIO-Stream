# T-318c - One start queue for every device

**Status:** done in code (16 Dec 2026), **not device tested**. Chain 3 row 3; plan: `docs/tasks/T-318-fast-smooth-start.md` (section T-318c) and `docs/tasks/CHAIN-fast-start.md`. Approved by the maintainer (16 Dec 2026): features come a few seconds later on strong devices.

## Goal
Background work no longer runs next to the first screens on strong devices. One queue, one job at a time, in a fixed order, each after U1 and a calm moment, with a time limit per job so a stuck one cannot block the rest.

## Files
- `StartQueueLogic.kt` (new): ranks and order, quiet time 3 s, calm cap 60 s, hold times, `nextId`, `slotFree`, `homeKeepsWaiting`, `homeWaitMaxMs`.
- `StartQueue.kt` (new): state and clock (`enter`, `leave`, `run`, `runSettled`).
- `MainActivity.kt`: source index, search index, genre detection, language versions, WorkManager setup thread, sports alerts, Trakt/MDBList, update check, other playlists use the queue.
- `PlaylistStore.kt`: database migration and shrink use the queue (`enter` / `leave` in `finally`).
- `StartupLogic.kt`, `Calm.kt`: the weak-only rules (`homeKeepsWaiting(weak,...)`, `awaitHomeOnWeak`, `updaterDelayMs`, `WEAK_UPDATER_DELAY_MS`, `WEAK_HOME_*`) are removed; the queue replaces them.
- Tests: `StartQueueLogicTest.kt` (new, 11), `StartupLogicTest.kt` (old weak-only tests removed). Register B-330 (new), B-317 and B-324 updated (markers), TESTING T157, CHANGELOG.

## Order (ranks)
source index 30, search index 31, genre detection 40, language versions 41, migration 50, shrink 51, WorkManager setup 60, sports 70, Trakt/MDBList 71, update check 72, other playlists 73.

## Decisions (with reasons)
1. **Own small queue with a ticket (`enter`/`leave`), not a single worker coroutine.** The jobs live in different places (Compose effects restarted by every list change, a `refScope` in the store, a plain thread). A shared slot with ranks needs no change of those scopes, and a cancelled job leaves the line in a `finally`. A single worker would need every job rewritten as a lambda handed over.
2. **Slot freed by a hold time, the job is not cancelled.** 45 s for jobs that end themselves; 2 minutes for migration and shrink (a full parse and write takes minutes, but the updater and the other jobs must not wait behind it for good); 5 s ("settle") for jobs that only start their own long job and return (genre detection, Trakt/MDBList) or never end (`SportAlerts.run` is a `while (true)` loop). Cancelling a half-done index build or migration would lose the work.
3. **Gate = Home's first rows (U1) on every device, with a cap.** 10 minutes on weak devices (as T-313), **3 minutes on others**: Home may never show (player first, add flow), and a strong device must not wait 10 minutes for the update check.
4. **Calm = 3 s without a key** (plan; before 2 s), at most 60 s, then the job runs anyway (unchanged cap: constant key presses cannot block a job for good). The calm wait happens while the job holds the slot, so no other job starts in a quiet moment the first one is waiting for.
5. **Existing delays stay** (2 s source index, 3 s search, 10/12/15/20 s sports/Trakt/update/others, genre delay of the device profile). They now only set the earliest moment; the queue decides the real order. Reason: smallest change; the old order is kept by the ranks.
6. **Not queued, on purpose:** the start-up load of the list (the start itself); the stored TV guide copy (already starts after at most 1.5 s on its own worker, plan: "early, right after U1"); private categories (privacy rule of T-313: they hide private titles on Home); the TMDB cover index (read at the start, feeds the first rows); category counts and top lists (they build Home rows, not background work); the daily playlist refresh (row 4 handles it); catch-up archive details (5 s, own scope, small).
7. **The WorkManager setup thread** (update check job, Drive backup timer, expiry) now waits in the queue via `runBlocking` on its own thread (same thread as before, no new thread). On strong devices it no longer runs at once; these jobs are periodic, a delay of seconds to at most 3 minutes is harmless.
8. **No stored state.** Queue state is memory only: no key, no file, no format change.

## Acceptance
- Behaviour as in B-330. JVM tests green. behaviour-check 0 missing. CI green.

## Risks
- Search, source choice on Play, genres and language versions appear a few seconds later on strong devices (approved). Search index: opening Search earlier builds the index itself (unchanged T-056 behaviour).
- A job whose hold time ran out overlaps the next job (by design, the alternative is a blocked queue).
- If Home never shows, jobs start after 3 minutes (10 on weak devices).
- Compiled by CI only (`StartQueue.kt`, call sites).

## Test results
- JVM (kotlinc 2.0.21 compiler jars from Gradle's lib folder + JUnit 4.13.2, not Gradle): `StartQueueLogicTest` 11/11, `StartupLogicTest` 26/26.
- behaviour-check 970 markers 0 missing (see report for the other checks).
- Not run here: Gradle build (CI), device.
- Device steps: B-330; bench script idle/start check (`weak1-autotest.cmd -StartOnly -Bench -Run <CI run id> ...`): Diagnostics start lines in order, frame times in the first 60 s after U1.
