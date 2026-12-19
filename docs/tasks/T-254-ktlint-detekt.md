# T-254: ktlint and detekt with a baseline

**Status:** blocked
**Depends on:** `docs/TESTING.md`, `docs/quality/`, `docs/TECH-DEBT.md`.

## Goal

Add the two Kotlin code checkers named in CLAUDE.md section 11. ktlint checks formatting, detekt checks code smells and likely bugs. Both start with a baseline of the current state, so that only new findings fail.

## Affected files

- `gradle/libs.versions.toml` and `app/build.gradle.kts` (plugins; needs approval, section 6: new dependencies).
- `config/detekt/detekt.yml` (new, rule selection).
- `.editorconfig` (ktlint settings, if needed).
- `.github/workflows/build.yml` or `pr-checks.yml` (new step; needs approval).
- `docs/quality/` (baseline reports).

## Acceptance criteria

- ktlint and detekt run on every pull request and fail only on findings that are not in the baseline.
- No project-wide auto-formatting (CLAUDE.md 11): ktlint runs in check mode only.
- Plugin versions are checked for compatibility with the Kotlin and AGP versions in use before they are added.
- Each suppression has a written reason in the code or the config.

## Risks

- Two new Gradle plugins can change build time and need a compatible Kotlin version (**unverified** for this project).
- Auto-format would touch many files and is forbidden without approval.
- Tools that run only in CI cannot be checked by the assistant; the maintainer confirms on the first run.

## Documentation needed

- `docs/TESTING.md` (CI section and test list)
- `CHANGELOG.md` (only if the change is visible to users; CI-only changes are listed as internal)
- `docs/tasks/WORK_STATE.md` (handoff)

## Test results

Adding the ktlint and detekt Gradle plugins cannot be compiled here, so a broken build could not be ruled out. Needs a first run on CI and your approval of the new dependencies.

Not run: Gradle (no SDK here), GitHub Actions (runs after the push).
