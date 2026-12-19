# T-249: Run the local check scripts in the PR checks

**Status:** done in code, not run in GitHub yet
**Depends on:** `.claude/scripts/*`, `docs/TESTING.md`.

## Goal

Run the existing project check scripts on every pull request, so the rules in CLAUDE.md are checked automatically and not only by hand: the behaviour register (section 7a) first, then language and protected-identifier checks. Each script already exists in `.claude/scripts/`.

## Affected files

- `.github/workflows/pr-checks.yml` (new steps; needs approval, section 6).
- Scripts used: `.claude/scripts/behaviour-check.sh` (first), `.claude/scripts/english-check.sh`, `.claude/scripts/protected-check.sh`, `.claude/scripts/ui-check.sh` (candidates, to be decided with the maintainer).

## Acceptance criteria

- Each script that fails on the diff of a pull request makes the `PR checks` job fail, and it is listed as a required check (T-248).
- A pull request that only changes docs passes.
- Each script's output shows in the job log.
- Scripts are run on the same base as the pull request (`fetch-depth: 0`, base and head SHA).

## Risks

- The scripts must be checked to read only the diff, not the whole repository. Otherwise old findings block unrelated pull requests (see `ui-check-baseline.txt`).
- `behaviour-check.sh` checks markers only. It is not a device test (CLAUDE.md 7a).

## Documentation needed

- `docs/TESTING.md` (CI section and test list)
- `CHANGELOG.md` (only if the change is visible to users; CI-only changes are listed as internal)
- `docs/tasks/WORK_STATE.md` (handoff)

## Test results

`pr-checks.yml` job `rule-checks`: behaviour-check (blocking), protected-check (blocking), english-check (report). The three scripts were run locally against `origin/dev` before adding them: behaviour 732 markers, 0 missing; protected no change; english report only.

Not run: Gradle (no SDK here), GitHub Actions (runs after the push).
