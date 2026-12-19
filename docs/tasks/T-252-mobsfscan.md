# T-252: mobsfscan security scan in the PR checks

**Status:** done as report only
**Depends on:** `docs/SECURITY.md`, `docs/quality/`, `docs/TESTING.md`.

## Goal

Add the static security scanner mobsfscan (named in CLAUDE.md section 11) to pull requests. It finds insecure patterns in the Android code, such as cleartext traffic, weak crypto and exported components. Relevant for the open items in CLAUDE.md section 10 (plain HTTP phone remote, plaintext fallback in `Secrets`).

## Affected files

- `.github/workflows/pr-checks.yml` (new job; needs approval, section 6).
- `docs/quality/` (baseline report, dated).
- `docs/SECURITY.md` (new section on the scanner).

## Acceptance criteria

- The job runs on each pull request, uploads a report, and reports only findings that are new compared with the baseline.
- Existing findings are recorded as **existing** in the baseline file, not suppressed without a written reason (CLAUDE.md 11).
- Tool version is checked for compatibility before it is added (CLAUDE.md 11).

## Risks

- Adding a new tool is a dependency change (section 6). Approval needed.
- Many findings are false positives for an IPTV app (e.g. plain HTTP by design for the local phone remote). Each suppression needs a written reason.
- The scanner itself must be pinned to a version, not "latest".

## Documentation needed

- `docs/TESTING.md` (CI section and test list)
- `CHANGELOG.md` (only if the change is visible to users; CI-only changes are listed as internal)
- `docs/tasks/WORK_STATE.md` (handoff)

## Test results

`pr-checks.yml` job `mobsfscan`, semgrep 1.172.0 and mobsfscan 1.2.0 pinned. Local run: 13 rule groups with findings, 2 of them errors (cleartext traffic in the manifest, which is the documented phone-remote HTTP; task hijacking in the manifest), 3 Kotlin files with parser warnings. Not blocking, because the existing findings would fail every pull request.

Not run: Gradle (no SDK here), GitHub Actions (runs after the push).
