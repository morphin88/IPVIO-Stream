# T-133 – Fast signed test build of T-108 for the users who reported the problem

Status: **waiting** for the users' feedback on the test build (maintainer decision, 2026-12-04). Not planned in detail yet.
Depends on: T-108 (pull request #215, draft), T-132.

## Background

On 2026-12-04 the maintainer sent the users whose very large playlist did not load the **test build** of T-108 (debug APK of CI
run 47342750451, commit 32292ad, package `com.ipvio.stream.test`, installed next to the normal app). That build is slower than
a release: no R8 optimization (`app/build.gradle.kts`), debuggable, the database probes run on every load
(`CatalogSwitch.write`), and the database mode is forced for every list (`CatalogSwitch.forced`).

## Goal

When the users give the green light ("it works"), build the **fast version** for them: a signed release build of
`feature/T-108-playlist-database` (same package and key as the normal app, so it replaces it and keeps the user data),
published as a GitHub **pre-release** (the app ignores pre-releases in its update check, `AppUpdate.kt`; `--latest=false`).
No change to `main`, `dev` or the version number.

## Open decision (maintainer)

- Way 1 (recommended): a new manually started workflow (`workflow_dispatch`, branch to choose) that builds the signed release
  APK with the signing secrets and creates the pre-release. Needs approval (CLAUDE.md section 6: CI and signing). The
  maintainer starts it (cloud sessions may not create releases).
- Way 2: signed build in Android Studio (Build > Generate Signed APK), only if the release key is available locally.

## Next step

Maintainer reports the users' feedback; then plan way 1 or 2 here and get approval.
