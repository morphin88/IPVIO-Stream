# T-141 – Extra playlist memory check decides on the live heap (PlaylistStore.kt heapTight(0.6))

## Goal

When a playlist load adds further playlists ("extra" playlists), the check "not enough memory for another playlist on this device" must decide on the live heap, not on uncollected garbage. On Android `System.gc()` normally does not collect, so `Mem.heapTight(0.6)` can read garbage as used memory and stop the extra playlists too early.

Origin: pull request 207 (old "T-109" memory guard, closed 2026-12-07). Its guard change is already on `dev` through T-108 (F26, `GcGateLogic.kt`, `heapGate`). The one place that was not covered is the extra-playlist loop. Not seen on a device: the early stop is derived from reading the code (**unverified**).

## Changes

- `app/src/main/java/com/ipvio/stream/PlaylistStore.kt` (extra playlist loop, `Mem.heapTight(0.6)` near line 2358 on `dev`): decide after a real collection, using the existing gate from T-108 (`GcGateLogic.kt`) or a collecting variant of the check. Exact form: TBD after reading the loop and its callers.
- `app/src/main/java/com/ipvio/stream/Mem.kt` (only if a new helper is needed instead of the existing gate): TBD.
- `app/src/test/java/com/ipvio/stream/` : a JVM test for the decision logic if it is put into a `*Logic.kt` file without Android imports: TBD.
- `docs/BEHAVIOUR-REGISTER.md`: entry for the changed behaviour, with device test steps.

## Not changed

- Player and IPTV core beyond this one check: `PlayerScreen.kt`, playlist sources (Xtream, Stalker, M3U), EPG.
- The memory guard of the main load (`guard()`, database mode): already done in T-108.
- SharedPreferences names and keys, stored file names, cache formats, backup JSON keys.
- UI strings (the existing message text for "not enough memory for another playlist" and its translation key stay as they are).
- Manifest components, phone-remote routes.

## Acceptance criteria

1. The extra-playlist check no longer stops on uncollected garbage: a heap that is tight only because of garbage passes after a real collection.
2. A heap that is still tight after the collection still stops the extra playlists with the same message as today.
3. The collection does not run on the main thread and not more often than the gate allows (no repeated full collections in the loop).
4. A JVM test covers the decision (tight before and after collection, tight only before collection, not tight), or the task states why not.
5. No change to the main load guard, the database mode or any stored data.
6. `.claude/scripts/behaviour-check.sh`, `protected-check.sh <base-ref>` and `english-check.sh` run and their results are reported.

## Risks

- `PlaylistStore.kt` is a protected area (IPTV core); one small change only, no refactoring.
- A forced collection on a weak device (Fire TV stick) costs time; the existing gate limits how often it runs.
- Extra playlists may now load where they were refused before. On a very small heap this could end in an out-of-memory stop later in the load instead of an early message. TBD: check how the loop and the main guard react.
- The early stop was never seen on a device; the benefit is **unverified**.

## Documentation

- `CHANGELOG.md`: one line under "Unreleased" when implemented.
- `docs/BEHAVIOUR-REGISTER.md`: new or changed entry for extra playlists under memory pressure.
- `docs/TESTING.md`: the new test, if one is added.
- `docs/tasks/WORK_STATE.md`: update at the end of the session.

## Test results

- JVM test: not run.
- `behaviour-check.sh`: not run.
- `protected-check.sh`: not run.
- `english-check.sh`: not run.
- Gradle build and device test (Fire TV with a large main playlist plus an extra playlist): not run.

## Status

Needs maintainer approval before implementation (touches `PlaylistStore.kt`, an IPTV core file, CLAUDE.md sections 5 and 6).

planned
