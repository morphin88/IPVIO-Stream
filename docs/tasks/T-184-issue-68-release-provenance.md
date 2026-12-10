# T-184 – Release provenance, certificate digest in the README, pinned build.yml (issue #68)

## Goal
Users can check that a downloaded `IPVIO-Stream.apk` was built by this repository's release workflow and is signed with the project certificate. `build.yml` no longer uses floating action tags.

Approved by the maintainer (CLAUDE.md section 6: CI changes). Earlier proposal: `docs/tasks/T-027-issue-batch.md`, section "#68".

## Changes
1. `.github/workflows/release.yml`
   - New step "Attest build provenance" after "Create IPVIO-Stream.apk and update.json": `actions/attest-build-provenance@4d101475d8b20a2381f78447822ac1eab6504dd8 # v4.2.2`, `subject-path: IPVIO-Stream.apk`.
   - The `release` job gets `id-token: write` and `attestations: write` next to `contents: write`. The top-level `permissions: contents: read` is unchanged.
   - Signing, certificate guard and publish steps are untouched.
2. `README.md`: new section "Verify the APK" with the certificate digest `e447a64b67fa17ad8caf0372e93e8b52fc9809b9e4c17c75e8477538ebe8b560` (equal to `EXPECTED` in `release.yml`) and the commands `apksigner verify --print-certs IPVIO-Stream.apk` and `gh attestation verify IPVIO-Stream.apk --repo Emrodev/IPVIO-Stream`. The rest of the README is unchanged.
3. `.github/workflows/build.yml`: five floating references replaced by the SHAs `release.yml` already uses (same tags): `actions/checkout` v7.0.1, `actions/setup-java` v6.2.0, `gradle/actions/setup-gradle` v6.4.1, `actions/upload-artifact` v7.0.2 (twice). Steps and triggers unchanged.
4. `docs/RELEASE.md` (section "Build provenance"), `CHANGELOG.md`.

## Pinned SHAs
| Action | Tag | Commit SHA | Source |
|---|---|---|---|
| actions/attest-build-provenance | v4.2.2 | `4d101475d8b20a2381f78447822ac1eab6504dd8` | `git ls-remote` of the action repository (v4.2.2 and the moving tag v4 point to this commit) |
| actions/checkout | v7.0.1 | `3d3c42e5aac5ba805825da76410c181273ba90b1` | already in `release.yml` |
| actions/setup-java | v6.2.0 | `77dd5b2ce225ea11469928ac317850245a74ae78` | already in `release.yml` |
| gradle/actions/setup-gradle | v6.4.1 | `8da46b539cd8fe6ab27ca75128919a18d757604c` | already in `release.yml` |
| actions/upload-artifact | v7.0.2 | `cf430e030ddbb5b0abf93d22962f4752f3646cd9` | already in `release.yml` |

The four `release.yml` SHAs were not looked up again; their tag comments are those of the file.

## Acceptance criteria
1. After the next release from `main`, `gh attestation verify IPVIO-Stream.apk --repo Emrodev/IPVIO-Stream` succeeds on the downloaded release APK.
2. `apksigner verify --print-certs` on that APK prints the digest in the README.
3. `build.yml` still runs on push and pull request and builds both APKs.

## Risks
- The release job cannot be tested here. A wrong permission or input would fail the job after the build and before "Publish GitHub release", so nothing is published on failure. The next release is the first real test.
- The attestation step needs a GitHub plan that supports attestations for the repository (public repositories do). Unverified for this repository's settings.
- The attestation covers the APK built in CI. A manual release (docs/RELEASE.md fallback) has none.
- Pinned SHAs no longer follow the tags, so updates are manual (Dependabot is not configured here: unverified).

## Documentation
`README.md`, `docs/RELEASE.md`, `CHANGELOG.md`. No `docs/release-notes` change: the change is not visible in the app.

## Test results
- YAML syntax of `build.yml` and `release.yml`: parsed with Python `yaml.safe_load`, OK.
- Not run: Gradle, GitHub Actions (both workflows), `behaviour-check.sh` is not affected (no app code).
- `/pre-release-check`: not run (not a release).

## Status
implemented, workflows not run
