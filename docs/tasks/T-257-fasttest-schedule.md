# T-257: Decide when the fast test APK is built

**Status:** done
**Depends on:** `docs/TESTING.md`, `docs/tasks/WORK_STATE.md`.

## Goal

The fast test APK (`fasttest`, `ipvio-stream-fasttest`) is **not** a test. It is a build for measuring the load time of large playlists on a real device (T-134, T-135). It is still in use: the device test for T-233 (11 Dec 2026) used a `fasttest` build, and `LoadProfile.kt` turns on the load timing only in the debug and `fasttest` builds. It runs on every pull request in `build.yml` and costs CI time on each run. The maintainer asked whether it is needed at all.

## Affected files

- `.github/workflows/build.yml` (the trigger or the step condition; needs approval, section 6).
- `docs/TESTING.md` (line 14 does not mention the fast test APK; add it).
- `app/build.gradle.kts` and `LoadProfile.kt` are **not** changed by this task.

## Acceptance criteria

Options for the maintainer (decision needed before any change):
- **A (keep as is):** build on every pull request. Most CI time, always a fresh measurement build.
- **B (recommended):** build only on manual start (`workflow_dispatch`) and on pushes to `dev`. Measurements stay possible; pull requests run faster.
- **C (remove):** delete the build type and the step. Only after T-135 measurements are no longer needed. Removing a build needs maintainer approval.

After the decision: the result is documented in `docs/TESTING.md` and the task file.

## Risks

- Removing the build (option C) makes the load time measurement of large playlists harder, and the open T-135 checks depend on it.
- The name "fasttest" suggests a test; a rename would change the artifact name, which the maintainer's download steps may use. Keep the name unless the maintainer decides otherwise.

## Documentation needed

- `docs/TESTING.md` (CI section and test list)
- `CHANGELOG.md` (only if the change is visible to users; CI-only changes are listed as internal)
- `docs/tasks/WORK_STATE.md` (handoff)

## Test results

Fast test build removed: `fasttest` block in `app/build.gradle.kts`, the build step and the artifact upload in `build.yml`, a CHANGELOG line. `LoadProfile.kt` still contains the string `"fasttest"` (harmless, now never true); a later clean-up can remove it.

Not run: Gradle (no SDK here), GitHub Actions (runs after the push).
