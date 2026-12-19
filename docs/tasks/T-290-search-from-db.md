# T-290 – Search usable at once: no wait for an in-memory index

Part of [T-284](T-284-plan-database-first-start.md), ADR 0009 decision 1. **Re-plan at gate G1** with the S6 trace.

## Goal

Search opens within 2 s of the tab key and shows hits for "news" within 1 s of typing (U4), on a cold start and later. Today: 10.5 s / 10.6 s to the first open; a frame of about 5 s was seen on the first open before T-281 (**unverified** after T-281).

## Affected files (expected; verify)

`SearchScreen.kt` (`SearchCache`, `produceState` of the index, word suggestions, `progHits`), `SearchLogic.kt` (`SearchIndex`), `SearchKeysLogic.kt` and `Catalog.search` (database search keys `pl_<key>.keys`), `MainActivity.kt` (index prewarm, `DevicePerf.searchDelayMs`, `Calm.await`), `PrivateCats.kt` (`visible`, filter of the whole list in composition when private categories exist).

## Step 1: analysis with evidence, then stop

1. From the maintainer's S6 trace after T-281: the longest main-thread slices on the first open and the code behind them (`mapping.txt`). Without a trace: ask the orchestrating session for one; do not guess.
2. Check `PrivateCats.visible(PlaylistStore.channels)` in `SearchScreen` composition: on a cache miss it filters the whole list on the main thread.
3. In the database mode movies and series are found in the database; live channels only through the in-memory index of `SearchCache`. Check whether `Catalog.search` (keys file) can find live channels with the same rules (`SearchLogic` matching, private categories, parental control) and how fast.
4. Plan the smallest change.

Push the analysis and stop for the maintainer's go.

## Acceptance criteria (step 2)

1. Same hits, same order as today for a fixed list (JVM test, `SearchLogicTest` or a new one).
2. No main-thread work that grows with the list size on the first open (comment the evidence in the task file).
3. CI green; U4 measured.

## Risks

Different hits are a visible change. Programme hits (guide) may come later than name hits; that has to be named in the register.

## Documentation needed

Task file, CHANGELOG, register, TESTING, WORK_STATE.

## Analysis (14 Dec 2026, code at `54a9f83b`; the maintainer's go covers step 2)

1. **S6 trace:** not available. The 5 s frame of the first open is **unverified** after T-281; no claim about it. What the code shows:
   - `MainActivity`: `tab == 4 && hasChannels`: the Search tab is not shown at all until the stored list is shown (about 4 to 5 s after T-288, 16 s before). Over the home snapshot the tab was the skeleton.
   - `SearchScreen` `found`: `val idx = index ?: return`: even the movie and series hits (database search keys, `SearchDb.find`, 41 to 65 ms on the host, T-108) waited for the in-memory index of the live channels (`SearchCache.build`: a pass over the list, then `SearchIndex`).
2. **`PrivateCats.visible(PlaylistStore.channels)` in composition:** with private categories (or parental) active, a cache miss filters the whole in-memory list on the main thread (`PrivateLogic.visible`); it grows with the window (62,000 titles for a list above 60,000, about 220,000 for a list that holds everything).
3. **Live channels in the database:** the search keys (`pl_<key>.keys`, `Catalog.search`) hold movies and series only (`SearchKeysLogic.Hits(movies, series)`); live channels are found only by the in-memory index. Matching live channels in the database would need another query path with the `SearchLogic` rules (a visible risk: different hits) or a keys-file change (protected, storage format). **Not done**; the live channel hits keep the index.
4. **Chosen change (smallest):** (a) the Search tab opens when the database is readable (`SearchStartLogic.openAllowed`); (b) movie and series hits do not wait for the index (`canSearch`, `waitsForIndex`, `pauseMs`); the live hits follow when the index is there, without a new pause; (c) the list without private categories is made in the background (`PrivateCats.visiblePeek` for the first frame). `Catalog.search`, `SearchLogic`, `SearchKeysLogic`, `SearchDb` are unchanged; the final hits are the same.

## Changes (step 2)

- New `SearchStartLogic.kt` (pure) and `SearchStartLogicTest` (5).
- `SearchScreen`: `all` from `produceState`, `found` as above. `PrivateCats.visiblePeek`. `MainActivity`: `searchOpen` for the three places that tested `hasChannels` for tab 4.
- Register B-301, TESTING T127, CHANGELOG.

## Known limits (named, not hidden)

- Not device tested; U4 is measured by the maintainer (`U4` line). The time of the first database query on the device is unmeasured.
- Over the snapshot the live channel row, "Recently watched" and word suggestions need the list: they come a few seconds later. Programme hits (guide) need the list as before.
- With private categories active and no cached list, the first frame has an empty list (index of an empty list is built once and replaced), then the filtered list.
- Search while the list is not there and the database is not valid or in the memory mode: unchanged (the tab opens with the list).

## Test results

- `SearchStartLogicTest` 5/5 (kotlinc 2.0.21, JUnit 4.13.2). Acceptance 1 (same hits and order): `idx.find`, `SearchDb.find` and the merge code are untouched; no new equality test. Acceptance 2: the one main-thread pass that grows with the list on the first open that the code shows (`PrivateCats.visible`) is moved to the background; other passes were already in `produceState` (T-281).
- CI: see WORK_STATE.

## Status

Done in code, not device tested.

## Handoff (paste into a new session: Sonnet, effort medium)

```text
Task T-290 on branch claude/vesper-refactor. Read docs/tasks/T-290-search-from-db.md and do what it says.

Rules for this session (from the orchestrating session, plan T-284 / ADR 0009):
- Repository Emrodev/IPVIO-Stream, branch `claude/vesper-refactor` only. Read `CLAUDE.md`, `docs/tasks/WORK_STATE.md`, `docs/adr/0009-database-first-start.md`, `docs/tasks/T-284-plan-database-first-start.md` and your task file first. Conversation with the maintainer in German; everything in the repository in English.
- Work only on your task. Read the code you change and its callers; mark anything not verified as unverified. No storage format change, no renamed file or preference key, no new dependency, no workflow or Gradle change. If the task needs one of these, or a visible change your task file does not name: stop, write the finding into the task file, push it, and report.
- Before every push: `git fetch origin claude/vesper-refactor && git merge --no-edit FETCH_HEAD` (no rebase, no force push; others push to this branch).
- Tests: logic in `*Logic.kt` without Android imports, JVM tests under `app/src/test/java/com/ipvio/stream/`. Run the changed tests locally with kotlinc + JUnit if possible. Then start CI: `gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/vesper-refactor`, wait for the run of your head SHA (unit tests + assembleDebug) and fix until green; after 3 failed attempts revert and write why.
- Before reporting: `.claude/scripts/behaviour-check.sh`, `.claude/scripts/protected-check.sh`, `.claude/scripts/english-check.sh`, `.claude/scripts/ui-check.sh` for UI changes. Go through the register entries your change touches.
- Document: your task file (changes, test results, status), CHANGELOG `## Unreleased`, BEHAVIOUR-REGISTER, TESTING, one `## UPDATE` block at the top of `docs/tasks/WORK_STATE.md`. Numbers: see "Numbering" in T-284; take the next free one at the time you write.
- Report (German): commit SHA, CI run, which checks ran, what is not device tested, the device test steps and the measurement the maintainer's local Fire TV session should take. No pull request, no push to dev or main.
```
