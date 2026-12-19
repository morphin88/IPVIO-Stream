# T-285 – Take PR #385 (home snapshot, calm start) into this branch, renumbered

Part of [T-284](T-284-plan-database-first-start.md), ADR 0009 decision 3.

## Goal

The work of open pull request #385 (branch `fix/t-259-startup-no-empty-flash`, head `1c7e8ce0acb0bb5ec50d5e5918ed1a1f2c62476f`, base `dev`, author frod73, CI green) is on `claude/vesper-refactor`, with numbers that do not collide, and builds together with T-262 to T-283.

## Affected files

From the PR: `HomeScreen.kt`, `HomeSnapshotLogic.kt` (new), `MainActivity.kt`, `Meta.kt`, `Nav.kt`, `PlaylistStore.kt`, `Profiles.kt`, `Sidebar.kt`, `SpeedLog.kt`, `StartKeysLogic.kt` (new), `StartupLogic.kt`, `Trending.kt`, `TrendingLogic.kt` (new), tests `HomeSnapshotLogicTest`, `StartKeysLogicTest`, `StartupLogicTest`, `TrendingLogicTest`, docs `CHANGELOG.md`, `ARCHITECTURE.md`, `BEHAVIOUR-REGISTER.md`, `TESTING.md`, task files T-275 to T-281 of the PR.

## Steps

1. `git fetch origin pull/385/head:pr385`, then `git merge --no-ff pr385` into `claude/vesper-refactor` (keeps the author's commits). A trial merge on 14 Dec 2026 had conflicts in `HomeScreen.kt`, `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`; `PlaylistStore.kt` and `MainActivity.kt` merged without conflict (still read the result).
2. `HomeScreen.kt`: keep both sides. This branch moved work off the main thread (T-263 calm root, T-277 Live genre rows in the background, T-243/T-246 database rows); the PR adds `partial`, the snapshot, the held click and the skeleton rule. No list-size dependent work may come back into composition.
3. Renumber everything the PR adds (code comments, task files, docs) with this mapping, nothing else:

   | PR | here |
   |---|---|
   | T-275 … T-281 | T-285a … T-285g (same order) |
   | B-281 … B-287 | B-287 … B-293 (same order) |
   | TESTING T99 … T105 | T112 … T118 (same order) |

   Task files: `docs/tasks/T-285a-startup-no-empty-flash.md` … `T-285g-start-focus-sidebar-closed.md`. Change only lines the PR added; do not touch this branch's T-277 to T-281.
4. `PlaylistStore.homeSnap` in the database mode: check that the snapshot is still read before the stored list (`preread`) and dropped by `setItems`, also after `windowFromDb` and the T-272 migration (`migrateLater`).
5. Note in this file what is left for the maintainer: PR #385 itself stays open; closing it or not is the maintainer's decision.

## Acceptance criteria

1. Merge commit with the PR's commits; one follow-up commit for the renumbering and the conflict fixes.
2. All unit tests and `assembleDebug` green in CI.
3. `behaviour-check.sh` 0 missing; register B-287 to B-293 present, B-282 to B-286 of this branch unchanged.
4. No German term added (english-check), no protected identifier removed (protected-check).

## Risks

- `HomeScreen.kt` is large and both sides changed it; a wrong conflict fix can bring back an ANR (T-277) or a root recomposition (T-263). Read both diffs against `origin/dev` before resolving.
- The snapshot was tested with 14,124 entries; with 220,000 the partial phase lasts until the list is read (about 17 s today). That is expected until T-287 and T-288.

## Documentation needed

CHANGELOG (one line: Home snapshot taken over, renumbered), register, TESTING, ARCHITECTURE (start-up section), WORK_STATE.

## Changes (14 Dec 2026)

- Merge commit `35c677be` takes the PR #385 head `1c7e8ce0` (shallow clone deepened first, merge base `4fdd07d5`). Conflicts: `HomeScreen.kt` (5 hunks), `CHANGELOG.md`, `docs/ARCHITECTURE.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`. `PlaylistStore.kt` and `MainActivity.kt` merged without conflict and were read.
- `HomeScreen.kt` resolution: `buildHome` keeps this branch's `liveCached` and the live index (`LiveHomeCache`, T-264) and gets the PR's `partial` as an extra parameter; the skeleton line uses `StartupLogic.showSkeleton` (the old rule is part of it); the genre rows, the category rows and the favourite-category rows keep this branch's lazy keys and `contentType` (T-266, R-16) and take the PR's `snapOpen` / `snapBrowse` and the `!data.partial` guard for the genre rows. No list-size dependent work was added to composition: `LiveHomeCache` is built in `buildHome`, which runs on `Dispatchers.Default`.
- Renumbering in a second commit, only lines the PR added: T-275 to T-281 became T-285a to T-285g, B-281 to B-287 became B-287 to B-293, TESTING T99 to T105 became T112 to T118 (110 lines in 26 files, task files renamed with `git mv`). This branch's T-277 to T-281, B-281 to B-286 and T100 to T111 are unchanged.
- Step 4 (read by code, not run): `PlaylistStore.preread` reads the snapshot (`readHomeSnapshot`) before it starts the stored-list task; `setItems` clears `homeSnap` for every non-empty list, and `windowFromDb` reaches it through `show` and `rebuild`; `MainActivity` also calls `dropHomeSnap()` in the `finally` of the start-up load. `migrateLater` leaves the shown list as it is, so it does not touch the snapshot. **Not device tested.**

## Test results

- JVM: `HomeSnapshotLogicTest`, `StartKeysLogicTest`, `TrendingLogicTest`, `StartupLogicTest` 54/54 with the Kotlin 2.0.21 compiler and JUnit 4.13.2 from the Gradle installation (`DevicePerfLogic.kt` compiled with them). Not Gradle.
- behaviour-check: 849 markers, 0 missing. protected-check: no change. english-check against `e0cad4ba`: 0 new German terms (3 CODE hits are existing German UI keys "Meine Sender" and "Meine Liste" in lines the PR rewrote with `snapOpen`; 1 KEY). ui-check: 0 over baseline.
- CI `build.yml` (all unit tests and `assembleDebug`) run 49388153229 on `e286f56a`: green.
- Not run: Gradle locally, device tests.

## Left for the maintainer

- Pull request #385 itself stays open and untouched; closing it, or not, is the maintainer's decision. Its commits are now in this branch, so it would show as already contained after the work is merged to `dev`.
- The partial phase (clicks wait, categories do nothing) lasts until the whole list is read: about 17 s with 220,394 titles on the test TV until T-287 and T-288.

## Status

Merged and renumbered on `claude/vesper-refactor`; CI result and device test open. The maintainer's go for the new cache files `pl_<key>.home` and `trending_v1.txt` was passed on in the session brief.

## Handoff (paste into a new session: Sonnet, effort medium)

```text
Task T-285 on branch claude/vesper-refactor. Read docs/tasks/T-285-port-home-snapshot.md and do what it says.

Rules for this session (from the orchestrating session, plan T-284 / ADR 0009):
- Repository Emrodev/IPVIO-Stream, branch `claude/vesper-refactor` only. Read `CLAUDE.md`, `docs/tasks/WORK_STATE.md`, `docs/adr/0009-database-first-start.md`, `docs/tasks/T-284-plan-database-first-start.md` and your task file first. Conversation with the maintainer in German; everything in the repository in English.
- Work only on your task. Read the code you change and its callers; mark anything not verified as unverified. No storage format change, no renamed file or preference key, no new dependency, no workflow or Gradle change. If the task needs one of these, or a visible change your task file does not name: stop, write the finding into the task file, push it, and report.
- Before every push: `git fetch origin claude/vesper-refactor && git merge --no-edit FETCH_HEAD` (no rebase, no force push; others push to this branch).
- Tests: logic in `*Logic.kt` without Android imports, JVM tests under `app/src/test/java/com/ipvio/stream/`. Run the changed tests locally with kotlinc + JUnit if possible. Then start CI: `gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/vesper-refactor`, wait for the run of your head SHA (unit tests + assembleDebug) and fix until green; after 3 failed attempts revert and write why.
- Before reporting: `.claude/scripts/behaviour-check.sh`, `.claude/scripts/protected-check.sh`, `.claude/scripts/english-check.sh`, `.claude/scripts/ui-check.sh` for UI changes. Go through the register entries your change touches.
- Document: your task file (changes, test results, status), CHANGELOG `## Unreleased`, BEHAVIOUR-REGISTER, TESTING, one `## UPDATE` block at the top of `docs/tasks/WORK_STATE.md`. Numbers: see "Numbering" in T-284; take the next free one at the time you write.
- Report (German): commit SHA, CI run, which checks ran, what is not device tested, the device test steps and the measurement the maintainer's local Fire TV session should take. No pull request, no push to dev or main.
```
