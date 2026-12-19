# T-253: OSV-Scanner for dependencies

**Status:** blocked, decision needed
**Depends on:** `docs/SECURITY.md`, `docs/quality/`, `docs/TESTING.md`.

## Goal

Check the Gradle and GitHub Actions dependencies for known vulnerabilities (OSV-Scanner, named in CLAUDE.md section 11). Run it on a schedule and when dependency files change. The project has no lock file in the files checked so far (**unverified**).

## Affected files

- `.github/workflows/osv-scan.yml` (new workflow; needs approval, section 6).
- `docs/quality/` (baseline report, dated).
- `docs/SECURITY.md` (dependency section).

## Acceptance criteria

- The scan runs weekly and when `gradle/libs.versions.toml` or `app/build.gradle.kts` change.
- Findings of the first run are recorded as **existing** in `docs/quality/`.
- A new high-severity finding fails the job; lower ones are listed only.

## Risks

- Needs a lock file or a supported manifest to find dependencies reliably. Without it, the scan can miss transitive libraries (**unverified** for this project).
- Adding a workflow is a CI change (section 6).

## Documentation needed

- `docs/TESTING.md` (CI section and test list)
- `CHANGELOG.md` (only if the change is visible to users; CI-only changes are listed as internal)
- `docs/tasks/WORK_STATE.md` (handoff)

## Test results

No lock file in the repository (`gradle.lockfile` not present), so OSV-Scanner would miss Gradle dependencies. Decide: add Gradle dependency locking (approval, section 6), or scan only the GitHub Actions.

Not run: Gradle (no SDK here), GitHub Actions (runs after the push).
