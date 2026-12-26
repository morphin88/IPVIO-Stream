# T-484 Bench build not on pull requests

Was T-481, which the help QR code task also uses; T-482 and T-483 were taken by open pull requests.

- Goal: shorter CI on pull requests (maintainer decision, 23 December 2026).
- Affected files: `.github/workflows/build.yml`, `docs/quality/start-perf-howto.md`, `docs/ARCHITECTURE.md`, `CHANGELOG.md`.
- Acceptance: a pull request run has unit tests and the debug APK only; a push to `dev` and a manual run also have the bench APK; a new commit of a pull request cancels its older run.
- Risk: a mistake that only shows with the release optimization is now seen after the merge into `dev`, not on the pull request.
- Documentation: see affected files.
- Test results: YAML parsed locally. CI: see the pull request. The `dev` and manual cases run only after the merge.
- Status: done in code.
