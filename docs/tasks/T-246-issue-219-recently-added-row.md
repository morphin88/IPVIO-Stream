# T-246 – "Recently added" row keeps one provider category at the front (issue #219)

Goal: the home row "Recently added" (Movies and Series) shows the newest titles across all provider categories, in the same
order as the "Recently added" page. Issue #219 reports that one provider category stays at the front. Issue #125 (closed, T-058)
asked for the same thing; its fix is on `dev` (`ba99c3b`, `RecentSortLogic.newestN`), so the reporter is on a build that has it.

Branch `claude/issue-219-recently-added` from `dev` (72576b3). No pull request. Task ID T-246 (next free after the T-231
entry in `WORK_STATE.md`). Status: **analysis and plan done, implementation waiting for the maintainer's decision** (CLAUDE.md
section 6: a change of what the home screen shows is a visible change for existing users).

## Analysis (from the code, not reproduced on a device or with the reporter's playlist)

| # | Where | What the code does | Effect on the row |
|---|---|---|---|
| 1 | `HomeScreen.kt` (`buildHome`, `HomeData.rowMovies`) | The row source is `rm` = the whole movie list (`LangVersions.merge(PrivateCats.filter(moviesAll))`), with no per-category step. | The row is global, not per category. |
| 2 | `HomeScreen.kt:390-391` | `newMovies = RecentSortLogic.newestN(rowMovies, 40) { it.added }` | Top 40 by `added`. |
| 3 | `RecentSortLogic.kt` `newestN` | If no item has `added > 0`, it returns `items.takeLast(n).asReversed()`. | With no dates (provider without `added`, M3U, older cache) the row is the **last 40 entries of the playlist**. Providers list categories in blocks, so this is always the last category. This matches the symptom "one category at the front that does not change". |
| 4 | `RecentSortLogic.kt` `newestN` / `newestFirst` | With dates, ties keep playlist order. | If a whole category is imported with one `added` value, the first category in playlist order among the newest values wins the front. Row and page agree here. |
| 5 | `HomeScreen.kt:503` (header tab "Neu hinzugefügt") vs `HomeScreen.kt:923` (row "more") | The header tab passes `db = vodDb` (database mode, whole database). The row's "more" action passes `rowMovies` **without** `db`. | **Only in database mode** the row and the page read different sources: the row reads the in-memory window (`PlaylistStore.channels`, `CatalogModeLogic.Window`), the page reads the database. Not verified on a device. |

Note on the "page": `BrowseScreen.kt:402` (`RecentSortLogic.newestFirst`) also returns the reversed playlist when there are no dates
(point 3). So for an undated playlist the page shows the same last category first. The reference "page" is therefore not a fix
for undated lists by itself.

Which case applies to the reporter is **unknown**. Cases 3 and 5 both fit the symptom and need different fixes. Point 4 (a batch
of equal dates) is a less likely cause and is not changed by any option below.

Stale reference: the older table in `WORK_STATE.md` and `T-202-issues-216-to-286-state.md` names T-167 for #219. T-167 is now a
different task (settings tab bar, `docs/tasks/T-167-settings-tab-bar-focus-and-row.md`). The earlier A/B/C analysis of #219 is not in
the repository (no branch or file found), so its options are not reused here.

## Options (decision for the maintainer)

| Option | Change | Affects | Risk | Test |
|---|---|---|---|---|
| **A** | Undated lists: the row takes the newest by playlist position, spread across provider categories (round robin over the categories, newest category block first) instead of the last 40 entries. The page gets the same order (`newestFirst`, undated branch). | Undated playlists (point 3): row and page. | Visible change for every undated playlist. The existing test `newestN_withoutDates_isLastEntriesReversed` encodes the current behaviour and must be changed with it. Needs a rule for "newest category" when there is no date. | JVM `RecentSortLogicTest` (new cases); device: undated Xtream/M3U list. |
| **B** | Database mode: the row reads the whole database like the header tab (`db = vodDb` at `HomeScreen.kt:923` and `:929`). | Database-mode playlists only (point 5). Row and page then show the same titles. | Low: only the source of the row changes, no stored format. The row may need a moment to load from the database (same as the header tab). | Device: a large playlist in database mode, compare the row with the page. JVM: the choice of source is in a pure helper if one is added. |
| **C** | No code change yet. Get the facts first: the reporter's playlist type (Xtream / M3U), whether it has the "added" date, and whether database mode is on (Settings > Diagnostics). | Nothing. | None. | Maintainer or reporter answers. |

**Recommendation:** C first (no risk, decides between A and B), then implement only the cause that is confirmed. If the reporter's
playlist is in database mode, option B is the small fix. If it has no dates, option A changes the rule for every undated list and
needs the maintainer's explicit approval for the new order.

## Questions for the maintainer (before any implementation)

1. Which playlist does the reporter of #219 use: Xtream API, M3U, or another type? Does it have dates on the "Recently added" page (the page sorts by the provider's date)?
2. Is the reporter's playlist in database mode? The Diagnostics log has "Database mode" lines when it is on (`PlaylistStore.kt`). If the reporter can send that log, the cause is decided.
3. Expected order for undated lists (option A): should the row show the newest category block first, or spread the first titles across all categories (round robin)?
4. Approve option B (database mode row reads the database like the header tab) for the device test, if question 2 says yes?

## Planned files (only after approval)

| File | Change | Reason |
|---|---|---|
| `app/src/main/java/com/ipvio/stream/RecentSortLogic.kt` | option A only: undated branch of `newestN` / `newestFirst` | pure logic, JVM-tested |
| `app/src/main/java/com/ipvio/stream/HomeScreen.kt` | option B only: `db = vodDb` on the two row actions (`:923`, `:929`), plus the row source in database mode | source of the row |
| `app/src/test/java/com/ipvio/stream/RecentSortLogicTest.kt` | new cases for the chosen rule | section 17: every change has a test |
| `docs/BEHAVIOUR-REGISTER.md` | new entry B-264 (expected order of the row, code markers, device steps) | section 7a |
| `CHANGELOG.md` | line under Unreleased, English, "Not device tested" | section 7 |
| `docs/TESTING.md` | test entry T83 | test list |
| `docs/tasks/WORK_STATE.md` | handoff (done) | section 8 |

Protected areas (section 5): none of the above is a SharedPreferences key, stored file, backup key, manifest component or player file.
Section 6 applies (visible change): the maintainer must approve the option before code changes.

## Checks done in this step

- Code read and verified as in the table above (`HomeScreen.kt`, `RecentSortLogic.kt`, `BrowseScreen.kt`, `CatalogModeLogic.kt`, `PlaylistStore.kt`).
- No code, register, CHANGELOG or test changed yet. Nothing built, no JVM test run (no code changed for the test).
- `behaviour-check.sh` and `english-check.sh` run on this change (see the report in the chat).

## Test steps for the maintainer (for the device, after the chosen option is implemented)

1. Xtream playlist with dates, Movies: open the home screen; the first cards of "Recently added" match the first titles of the "Recently added" page (header tab).
2. Same for Series.
3. Database mode on (large playlist): compare the row with the "Recently added" page. Titles of more than one provider category should appear at the front.
4. Undated playlist (M3U or Xtream without `added`): the row no longer shows only the last category of the playlist (only if option A is approved).
5. Parental control "never on the home pages": no adult title appears in the row.

## Risks

- Option A changes the row for every undated playlist (visible, approval needed).
- Option B depends on the database read finishing; a slow database could show the row later than now.
- No device or reporter data yet: the cause is **unverified**.

## Implementation (approved in the chat, 13 Dec 2026: option B plus round robin)

Maintainer decision: option B for the database mode, and for undated lists the round robin over the provider categories.
The maintainer said the playlist type is unknown, so the choice is the one that fits the app best.

**Assumptions (named as the maintainer asked):**
- The reporter's playlist type is unknown. The rule must work for dated and undated lists, in the database mode and out of it.
- Round robin applies only when no title has a date, as the maintainer decided for undated lists. Dated lists keep the newest-first order.
- The "Recently added" page for undated lists keeps its old order (last playlist entries first). So the row and the page can differ for undated lists. Open for the maintainer.
- Adult titles stay out of the row when parental control keeps them off the home pages (`noAdult`).

**Changed files**
- `RecentSortLogic.kt`: `homeRowN` (row order: `newestN` with dates, round robin without) and `roundRobin` (pure). `newestN` is unchanged, the database window still uses it.
- `HomeDb.kt`: `HomeDb.newest(kind, noAdult)` reads the database in the page's order (stored order or `select`, as `BrowseDb.open` for a whole kind); with dates it stops after 40 shown titles, without dates it rounds over all shown titles. `Lists` gets `newM` and `newS`; `lists()` fills them.
- `HomeScreen.kt`: the row uses `dbLists?.newM` / `newS` (database mode), otherwise the in-memory list through `homeRowN`. The row's "More" action and the tab row pass `db = BrowseDbReq(kind, null)`, as the header tab does.
- `RecentSortLogicTest.kt`: 5 new tests (11 in total).
- `docs/BEHAVIOUR-REGISTER.md` B-264, `docs/TESTING.md` T83, `CHANGELOG.md` line, this file, `WORK_STATE.md`.

**Checks**
- `RecentSortLogicTest` 11/11 run with the Kotlin 2.0.21 compiler from the Gradle install (`kotlinc` not installed; classes compiled with `K2JVMCompiler`).
- `HomeDb.kt` and `HomeScreen.kt`: no parse errors in a syntax pass; full compile needs the Android SDK (not run).
- `behaviour-check.sh`: 707 markers, 0 missing.
- Not run: Gradle, device tests, `protected-check` and `english-check` (see WORK_STATE).

**Test steps** are in B-264 in `docs/BEHAVIOUR-REGISTER.md`.

