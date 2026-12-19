# T-287 – Home usable during the snapshot: clicks, "Show all" and categories read the database

Part of [T-284](T-284-plan-database-first-start.md), ADR 0009 decision 1 and 3.

## Goal

While Home shows the snapshot (`HomeData.partial`, from T-285) and the playlist has a valid database, an OK on a card opens the title at once, and "Show all" and the category tiles open their pages. Nothing waits for the whole in-memory list.

## Affected files (expected; verify)

`HomeScreen.kt` (held click `HomeSnapshotLogic.Pending`, `snapOpen`, `snapPlay`, `snapResume`; "Show all" and categories disabled while partial), `HomeSnapshotLogic.kt`, `PlaylistStore.kt` (`catalog(c)`, `catalogNow()`, `dbKey` at start), `Catalog.kt` (`byId`, `byIdsShown`), `DetailScreen.kt` and what it reads at open (`LangVersions`, episodes), `BrowseDb.kt` / `CategoriesScreen.kt` (database pages).

## Steps

1. Find out whether `PlaylistStore.dbKey` and `catalog()` are usable before the stored list is shown (the start opens the database in `fromLocal` for `dbValid`). Write the answer into this file.
2. A click while partial: resolve the id with `Catalog.byId` (with episodes for a series) in the background, apply parental control and private categories, then open as today. Fall back to the held click of T-285 when the database is not there or the id is not found.
3. Detail page opened before the list is there: list what it reads from the in-memory list (versions, other languages, "More like this", episodes, favorites state) and make each part either read the database or appear when the list arrives. No part may block the first frame.
4. "Show all" and category tiles: open the database pages (`BrowseDb`) when a database is there; keep them disabled otherwise.
5. Resume and play from "Continue watching": the stored resume point must be used exactly as today (same entry, same episode).

## Acceptance criteria

1. JVM tests for the decision "resolve from the database / hold the click / open at once" (`HomeSnapshotLogic` or a new `*Logic.kt`).
2. Register: B-288 (PR's B-282, held click) updated or a new entry; steps: cold start, OK on the first card within 2 s, the detail page opens with the same title, resume opens the same episode.
3. CI green. U2 measured by the maintainer (gate after T-288).

## Risks

A title resolved from the database can differ from the one the list would give (database merge rules, T-243): the same id must give the same title; versions and languages may differ until the list is there. Parental control must never show an adult title from the database.

## Documentation needed

Task file, CHANGELOG, register, TESTING, WORK_STATE.

## Findings (step 1, read in the code at `7dcee20b`)

- `PlaylistStore.dbKey` is set only in `rebuild()`, i.e. after the stored list is shown, so before this task `catalog()`, `DbMatch.byId`, `LazySeries.fromDb`, `LangVersions.loadDb` and `BrowseDb.open` all saw "no database" during the 16 s read. `Catalog.get(c, key)` itself was already usable: `fromLocal` opens the database for `dbValid` about 0.25 s after the start, and `Catalog.open` keeps it.
- Fix: `PlaylistStore.enterEarlyDb` sets `dbKey` and `shownHidden` in `fromLocal` right after the valid-database check (`Start.STORED`, marker set, header language choice equal, one playlist, no sublist, no list shown yet). `show()` / `rebuild()` set the same values again; `fromLocal` (wrapper around `fromLocalRun`) takes them back with `leaveEarlyDb` when it does not return `Local.OK`. `dbVodTotal` stays null until `rebuild()`, so the snapshot rows are built exactly as before. Nothing is stored.
- Other readers of `dbKey` over an empty window, read in the code: `syncRefs` / `adopt` need `primaryUrl` (null then) and return; `topUpLater` runs after the list is shown; `HomeScreen` `dbLists` already returns for `data.partial`; `BrowseDb.open` uses the database, `Playback.withLanguages` and the detail page read the database on a background thread; `SearchScreen` (lines 77/81) builds its live index over the empty list and builds it again when the list arrives (**unverified on the device**); `MainActivity` phone-remote "open category" can build a category placeholder from the database. Phone-remote readers (`RemoteBrowse`, `RemoteMore`) now also answer from the database in this phase (**unverified**).

## Changes (14 Dec 2026)

- `PlaylistStore.kt`: `fromLocal` wrapper, `fromLocalRun` (the old body), `enterEarlyDb`, `leaveEarlyDb`, flag `dbEarly` (reset in `rebuild` and `clear`). Diagnostics line "Start: database readable before the stored list …".
- `HomeSnapshotLogic.kt`: `Route`, `route`, `Outcome`, `afterLookup`, `browseAllowed`, `categoriesAllowed` (pure).
- `HomeScreen.kt`: the held click is resolved in the effect: with the database it is looked up by id (`snapshotTitle` = `DbMatch.byId` + private categories) on `BgWork.io` and opened with the same `onOpen` / `onPlayNow` / `onResume` as the full list; not found or no database: held as in T-285c. A click before the database check waits for `dbKey` (`snapshotFlow`) without recomposing. `snapBrowse` opens only database lists (`BrowseReq.db != null`) over the snapshot, `snapCats` needs the database; `catReqOf` builds no genre groups and no imported lists over the snapshot. Timing line `U2a` (click to resolved title).
- `DetailScreen.kt`: the language versions of a series are read again when `dbKey` changes (a page opened before the key was set).
- Not changed: `Catalog.kt`, `BrowseDb.kt`, `PlayerScreen.kt`, storage, files, keys, dependencies. "Continue watching" uses the entry of the card (`snapEntry`) as in T-285c; only the `Item` comes from the database.

## Test results

- JVM: `HomeSnapshotLogicTest` 25/25 (7 new) with kotlinc 2.0.21 and JUnit 4.13.2 (with `StartupLogic.kt`, `DevicePerfLogic.kt`), not Gradle.
- behaviour-check 857 markers, 0 missing (before adding B-295's markers: run again after). protected-check: no change. english-check: no new German term in the added lines (the listed findings are existing). ui-check: 0 over baseline.
- CI `build.yml` (all unit tests and `assembleDebug`) run 49393136766 on `d994f897`: green.
- Not run: device tests, Gradle locally. Register B-295 lists the steps. Not device tested: everything of this task.

## Risks left

- The title read from the database can differ from the one the list would give (merge rules, T-243); versions and languages may differ until the list is there. Compare step 9 of B-295.
- "Show all" over the snapshot falls back to the snapshot rows when `BrowseDb.open` returns null (a filter the database mode does not serve, a failing page): the page then shows only the snapshot titles until reopened. Same risk for the genre filters of the page, which are built from `req.items`.
- The categories page over the snapshot has no genre groups and no imported lists until reopened after the whole list is there.
- If the database became invalid after the check (file replaced), `Catalog.get` returns null and the click stays held.

## Status

Implemented, CI green, not device tested. Gate G0 skipped by the maintainer (they test at the end). Next task: T-288 (needs the maintainer's decision on the merge rules).

## Handoff (paste into a new session: Sonnet, effort medium)

```text
Task T-287 on branch claude/vesper-refactor. Read docs/tasks/T-287-home-clicks-from-db.md and do what it says.

Rules for this session (from the orchestrating session, plan T-284 / ADR 0009):
- Repository Emrodev/IPVIO-Stream, branch `claude/vesper-refactor` only. Read `CLAUDE.md`, `docs/tasks/WORK_STATE.md`, `docs/adr/0009-database-first-start.md`, `docs/tasks/T-284-plan-database-first-start.md` and your task file first. Conversation with the maintainer in German; everything in the repository in English.
- Work only on your task. Read the code you change and its callers; mark anything not verified as unverified. No storage format change, no renamed file or preference key, no new dependency, no workflow or Gradle change. If the task needs one of these, or a visible change your task file does not name: stop, write the finding into the task file, push it, and report.
- Before every push: `git fetch origin claude/vesper-refactor && git merge --no-edit FETCH_HEAD` (no rebase, no force push; others push to this branch).
- Tests: logic in `*Logic.kt` without Android imports, JVM tests under `app/src/test/java/com/ipvio/stream/`. Run the changed tests locally with kotlinc + JUnit if possible. Then start CI: `gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/vesper-refactor`, wait for the run of your head SHA (unit tests + assembleDebug) and fix until green; after 3 failed attempts revert and write why.
- Before reporting: `.claude/scripts/behaviour-check.sh`, `.claude/scripts/protected-check.sh`, `.claude/scripts/english-check.sh`, `.claude/scripts/ui-check.sh` for UI changes. Go through the register entries your change touches.
- Document: your task file (changes, test results, status), CHANGELOG `## Unreleased`, BEHAVIOUR-REGISTER, TESTING, one `## UPDATE` block at the top of `docs/tasks/WORK_STATE.md`. Numbers: see "Numbering" in T-284; take the next free one at the time you write.
- Report (German): commit SHA, CI run, which checks ran, what is not device tested, the device test steps and the measurement the maintainer's local Fire TV session should take. No pull request, no push to dev or main.
```
