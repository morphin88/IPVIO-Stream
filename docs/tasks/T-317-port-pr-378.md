# T-317 - Port of PR #378: one crash handler per process

**Status:** done in code (16 Dec 2026), **not device tested**, `Mem.kt` not compiled here (CI compiles it). Chain 2 row 9; plan in `docs/tasks/CHAIN-weak-devices-2.md`. Source: pull request #378 (its task ID T-265 and register ID B-277 clash with this branch). The pull request is untouched.

## Goal
`MainActivity.onCreate` calls `CrashLog.install` after every activity recreation; each call wrapped the previous default handler once more. The handler is installed once per process. The original handler still receives the exception; the stored crash record (`ipvio_crash`, `last`, `at`) is unchanged.

## Files
- `CrashHandlerLogic.kt` (new): `InstallOnce.runOnce`, synchronized, marked done after the installer returned.
- `Mem.kt`: `CrashLog.install` calls `once.runOnce { installHandler(ctx) }`; handler body unchanged.
- `CrashHandlerLogicTest.kt` (new, 3 tests).

## Decisions
1. **Guard in a `*Logic.kt` class instead of a bare flag in `Mem.kt`** (the PR's flag): same effect, but JVM-testable (CLAUDE.md section 17).
2. **Flag set after the installer returned** (as in the PR): a throwing installer can be retried.
3. **Left out: PR documentation** (its T-265 file, B-277, T95): ID clash. Own IDs: T-317, B-327, TESTING T154.
4. No storage, key, string or dependency change.

## Acceptance
- JVM: `CrashHandlerLogicTest` 3/3 (kotlinc 2.0.21 + JUnit 4.13.2).
- Device: register B-327.

## Risks
Very low. A handler installed by another component before the first call is still wrapped once, as before.
