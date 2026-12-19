# T-256: Dependabot and pin build.yml actions to commit SHAs

**Status:** done in code (Dependabot); pins already in place
**Depends on:** `docs/RELEASE.md` (if it mentions the action versions), `docs/TESTING.md`.

## Goal

Keep GitHub Actions and Gradle dependencies up to date with Dependabot, and pin the actions in `build.yml` to commit SHAs like `release.yml` already does. CLAUDE.md section 12 lists the `@v4` tags in `build.yml` as an open item.

## Affected files

- `.github/dependabot.yml` (new; needs approval, section 6).
- `.github/workflows/build.yml` (pin `actions/upload-artifact` and others to SHAs, like `release.yml`).
- `.github/workflows/pr-checks.yml` (already pinned; check).

## Acceptance criteria

- `build.yml` uses commit SHAs for all actions, the same as `release.yml`.
- Dependabot opens update pull requests for `github-actions` and `gradle` weekly.
- No pull request is merged automatically; each update goes through the normal checks.

## Risks

- Dependabot creates many pull requests at first; set a limit.
- A pinned SHA must be updated by hand or by Dependabot, otherwise it gets old (accepted trade-off).

## Documentation needed

- `docs/TESTING.md` (CI section and test list)
- `CHANGELOG.md` (only if the change is visible to users; CI-only changes are listed as internal)
- `docs/tasks/WORK_STATE.md` (handoff)

## Test results

`.github/dependabot.yml` added (weekly, `dev` as target, 5 open pull requests each). Correction: `build.yml` is **already** pinned to commit SHAs (the open item in CLAUDE.md section 12 is out of date). Only `dependabot.yml` was needed.

Not run: Gradle (no SDK here), GitHub Actions (runs after the push).
