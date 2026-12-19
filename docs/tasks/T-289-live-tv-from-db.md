# T-289 – Live TV from the database until the live list is in memory

Part of [T-284](T-284-plan-database-first-start.md), ADR 0009 decision 1 and 5. **Re-plan at gate G1** with the measured numbers before it starts.

## Goal

Live TV shows the groups and the channels of the last group within 2 s of a cold start (U3), even when the in-memory live list (about 56,600 channels) is not read yet. Zapping (CH+ / CH−) inside the group works from the first channel.

## Affected files (expected; verify)

`LiveTab.kt`, `Live.kt`, `LiveLogic.kt`, `GroupIndexLogic.kt` (T-264 group index), `Catalog.kt` (`categories(Kind.LIVE)`, `page`, `live`), `PlaylistStore.kt`, the zapping list handed to the player (read only in `PlayerScreen.kt`; a change there needs the maintainer's go, CLAUDE.md section 5).

## Step 1: analysis, then stop

1. Measured at G1: how long the live part of the start takes once T-288 is in. If the live list is in memory within 2 s, write that, close this task as not needed and report.
2. Otherwise list what Live TV needs before the list: group list in the user's order (`CatOrder`, ignored groups, private categories, parental control), the channels of one group in provider order, the last channel and the category memory (B-001 to B-003 and the Live entries of the register), favorites, the now-playing guide line.
3. Which of these the database can give today (`Catalog.page(Kind.LIVE, group, …)`, `categories`) and which need the full list (guide matching, genre rows T-277, quality bundles, Sports).
4. Plan the smallest change and the hand-over when the full list arrives (no focus jump, same position).

Push the analysis and stop for the maintainer's go.

## Acceptance criteria (step 2)

1. Same groups, same order, same channels per group as the in-memory path (JVM test with the 60,000-channel list of T-283 against a database stub or the pure ordering logic).
2. Category memory and the last channel unchanged (register).
3. CI green; U3 measured.

## Risks

Protected area (player and IPTV core). Parental control and private categories must apply before anything is shown. A focus jump at the hand-over would be a visible regression.

## Documentation needed

Task file, CHANGELOG, register, TESTING, WORK_STATE.

## Analysis (14 Dec 2026, code at `41f79250`; the maintainer's go covers step 2, gate G1 was skipped)

1. **Measurement:** none (G1 skipped, the Fire TV measurement is made at the end). By the estimate of T-288 the stored list of a list above 60,000 titles is read in about 4 to 5 s, so the live part is **not** in memory within 2 s (**unverified**; the task is done on that estimate and the maintainer measures U3 at the end).
2. **Over the snapshot today:** `HomeSnapshotLogic.computing` is true on every tab but Home while `data.partial`, so Live TV shows the skeleton until the stored list is shown. `LiveTab` takes `liveAll` and `groupsAll` from the home data; the focus state (`sel`, `hot`, rows) is remembered per composition, the channel rows of a normal group are keyed by position, not by list object.
3. **What the database gives:** `Catalog.live(hidden)` (T-108d) returns every live channel in playlist order, with the same addresses; its probe compares it with the in-memory list ("same as list: yes"). The grouping is the code of the in-memory path (`LiveHomeCache.build`, `GroupIndex.build`, order by `catOrder`). A click on a snapshot row already resolves by id in the database (T-287), so a channel click needs no new path. `PlayerScreen.kt` does not read `PlaylistStore.channels` (grep); it plays from `PlayReq` and `ZapContext.list`. **Not read here (unverified):** the guide matching (`Epg*`) and Sports Hub need the stored list and arrive with it.
4. **Chosen change (smallest):** over the snapshot, on the Live TV tab only, read the live channels once from the database in the background (`PlaylistStore.earlyLive`), build the index with `LiveHomeCache.build`, give them to `LiveTab` and do not show the skeleton for that tab (`HomeSnapshotLogic.computing(..., liveEarly)`). Favorites come from the same channels. The stored list replaces them when it arrives (same order, so the position stays). Everything else (the other tabs, the player, zapping code, `LiveTab` itself) is unchanged. No change to `PlayerScreen.kt`, `LiveTab.kt`, `Live.kt`, `LiveLogic.kt`. The existing behaviour is the fallback: `earlyLive` returns null when the database cannot serve the language choice or the heap is tight (`CatalogLiveLogic.fits`), then the skeleton stays as before.

## Changes (step 2)

- `HomeSnapshotLogic`: `LIVE_TAB`, `liveEarlyWanted`, `computing(..., liveEarly)`.
- `PlaylistStore.earlyLive(c)`.
- `HomeScreen`: `LiveEarly`, state `liveEarly`, the Live TV branch; Diagnostics line `U3a` (time of the database read, number of channels).
- Register B-300, TESTING T126, CHANGELOG.

- Follow-up commit: the read waits for `PlaylistStore.dbKey` (state, set by `enterEarlyDb` about 0.25 s after the start) instead of testing it once, so a press on the Live TV key before the database check still gets the early list.

## Known limits (named, not hidden)

- Not device tested: the time of `Catalog.live` for 56,600 channels on the Fire TV is unmeasured (the `U3a` line gives it); if it is above 2 s the gain is smaller than the goal.
- Memory: the early list is a second copy of the channels until the stored list replaces it (one query, guarded by `CatalogLiveLogic.fits` / `enoughHeap`).
- Hand-over: the list objects change (equal content, same order); `LiveTab` rebuilds its filtered list once (as on every first open). A visible jump is **unverified**; device step 5 of B-300.
- Channels added to an own list while the early list is on screen: own lists resolve by id against the list at hand; they resolve again against the stored list when it arrives.

## Test results

- `HomeSnapshotLogicTest` 29/29 (4 new) with kotlinc 2.0.21 and JUnit 4.13.2. Acceptance 1 (same groups, order, channels): the grouping code is the in-memory code and the channel list equals the stored one by the T-108d probe; no new equality test over a database stub was written (no Android-free database access).
- CI: see Status.

## Status

Done in code, not device tested. CI: see WORK_STATE.


## Handoff (paste into a new session: Sonnet, effort medium)

```text
Task T-289 on branch claude/vesper-refactor. Read docs/tasks/T-289-live-tv-from-db.md and do what it says.

Rules for this session (from the orchestrating session, plan T-284 / ADR 0009):
- Repository Emrodev/IPVIO-Stream, branch `claude/vesper-refactor` only. Read `CLAUDE.md`, `docs/tasks/WORK_STATE.md`, `docs/adr/0009-database-first-start.md`, `docs/tasks/T-284-plan-database-first-start.md` and your task file first. Conversation with the maintainer in German; everything in the repository in English.
- Work only on your task. Read the code you change and its callers; mark anything not verified as unverified. No storage format change, no renamed file or preference key, no new dependency, no workflow or Gradle change. If the task needs one of these, or a visible change your task file does not name: stop, write the finding into the task file, push it, and report.
- Before every push: `git fetch origin claude/vesper-refactor && git merge --no-edit FETCH_HEAD` (no rebase, no force push; others push to this branch).
- Tests: logic in `*Logic.kt` without Android imports, JVM tests under `app/src/test/java/com/ipvio/stream/`. Run the changed tests locally with kotlinc + JUnit if possible. Then start CI: `gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/vesper-refactor`, wait for the run of your head SHA (unit tests + assembleDebug) and fix until green; after 3 failed attempts revert and write why.
- Before reporting: `.claude/scripts/behaviour-check.sh`, `.claude/scripts/protected-check.sh`, `.claude/scripts/english-check.sh`, `.claude/scripts/ui-check.sh` for UI changes. Go through the register entries your change touches.
- Document: your task file (changes, test results, status), CHANGELOG `## Unreleased`, BEHAVIOUR-REGISTER, TESTING, one `## UPDATE` block at the top of `docs/tasks/WORK_STATE.md`. Numbers: see "Numbering" in T-284; take the next free one at the time you write.
- Report (German): commit SHA, CI run, which checks ran, what is not device tested, the device test steps and the measurement the maintainer's local Fire TV session should take. No pull request, no push to dev or main.
```
