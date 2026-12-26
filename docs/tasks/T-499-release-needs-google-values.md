# T-499 No release without the Google access data

- Goal: a release can never go out without `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` (feedback round 3, H10). Workflow change approved by the maintainer.
- Affected files: `.github/workflows/release.yml` (one new step after the Trakt check), `.claude/scripts/pre-release-check.py`, `docs/RELEASE.md`, `docs/GOOGLE_DRIVE.md`, `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-730), `docs/redesign/FEEDBACK-3.md`.
- Behaviour: the step checks both Google values and the Trakt ID for at least one ASCII letter or digit, because `app/build.gradle.kts` filters everything else out. It names every failing secret, prints no value and ends with exit code 1 before the build. Permissions, pinned actions, step order and publishing are unchanged.
- Second part: the pre-release check reported DictT392 to T405 as not registered in `Lang.kt`. Its `load_model()` only inlined loader functions with a block body, not with an expression body (`fun loadT392Texts() = I18nCore.load(DictT392)`). Both forms are read now.
- Acceptance criteria: missing or unusable value stops the release with the name of the secret; a dictionary that is loaded nowhere is still an ERROR.
- Risks: a release stops while a secret is not entered (intended). Whether a value is correct is not checked. No app code, no stored data.
- No JVM test: workflow and script only, no change in `app/src/main`.
- Test results: workflow YAML loads; the step run as shell with invented values: all set exit 0; ID empty, secret empty, only spaces, only forbidden characters, Trakt only spaces, all empty exit 1 with the matching names. Pre-release check against `origin/main`: 93 errors before, 24 after (version not raised: 2; copies in translations: 22). Throwaway copy without the calls `loadT393Texts()` and `loadT405Texts()`: both reported as ERROR. `behaviour-check` 0 missing markers. No Gradle run (no app code).
- Status: done; not run in GitHub Actions.
