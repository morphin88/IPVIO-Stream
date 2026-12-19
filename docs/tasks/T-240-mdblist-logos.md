# T-240 MDBList ratings with logos, placed next to IMDb and Rotten Tomatoes

- **Issue:** #338 "MDBList ratings with logos, placed next to IMDb and Rotten Tomatoes" (type: enhancement, design decision)
- **Source:** `docs/tasks/ISSUE-DRAFTS-2026-12-11.md`, item 4 (file not present in the repository, **unverified**)
- **Status:** IMPLEMENTED on branch `claude/t-240-mdblist-row` (from `dev`), not device tested. Approved by the maintainer's decisions below (CLAUDE.md section 6).
- **Implementation (as built):** `MdbListLogic.chips()` (labels and values in `SHOWN` order; `line()` uses it), `rememberMdbRatings()` in `DetailScreen.kt` (replaces `MdbListLine`, same cache and conditions, now passed into the meta row), `HeroMetaLine(..., mdb)` and `ScoreRow(m, sp, mdb)` in `HomeParts.kt` (optional parameter with an empty default, so Home, Billboard and Search are unchanged). Register B-207 marker moved, B-258 added; TESTING T81; CHANGELOG; DESIGN 4.2 row.
- **Checks run:** `MdbListLogicTest` 28/28 (kotlinc 2.0.21, JUnit 4.13.2, org.json from Maven Central; not Gradle). `behaviour-check.sh` 729 markers, 0 missing. `english-check.sh origin/dev` 0 findings. `ui-check.sh` 0 over baseline. `protected-check.sh` no change. `DetailScreen.kt` and `HomeParts.kt`: no syntax error; full type check not possible here (needs Gradle and the Android classpath). **Not run:** Gradle, device, MDBList API (no key).
- **Open:** the row can get long on a narrow phone (no wrap yet, a single `Row`); check on the device (B-258 step 3). If it overflows, the next step is a wrap of the score group, to be decided.

## 0. Maintainer decisions (decided)

- **D1 layout: Option A.** IMDb, Rotten Tomatoes and the MDBList ratings are in the same row (not a second row). Needs wrapping on narrow screens and a device check.
- **D2 logos: no logos.** No licence or permission is obtained. If the MDBList API returns no logos, no logos are shown. Text only. Option L1 applies; L2 to L4 are dropped.
- **D3 TV focus: no.** The ratings are not focusable.
- **Q4 (API schema): not required.** The schema is not read for this task. With text only it is not needed.
- **Q5 brackets: no change.** The app keeps its plain style, no brackets.
- **Branch:** `claude/plan-338-mdblist-logos` (from `dev`). No pull request.
- **Depends on:** T-211 (MDBList integration, phases A and B, in `dev`), T-214 (IMDb rating as text), T-208/T-215 only as design references.
- **IDs:** T-240 is the next free task ID (`docs/tasks/` ends at T-239). `WORK_STATE.md` still says T-238, which is stale. Register and test-list IDs are not reserved yet: at the time of planning the register ends at B-257 and `docs/TESTING.md` at T80; they are taken when the implementation starts.

## 1. Goal

On the detail page, show the MDBList ratings (Metacritic, Letterboxd, Trakt, Roger Ebert, MyAnimeList) in the same visual place as IMDb and Rotten Tomatoes, with a brand logo where a logo may be used legally, and text only otherwise.

## 2. Current state (read from the code)

| Item | Where | Fact |
|---|---|---|
| IMDb and Rotten Tomatoes on the detail page | OMDb, via `Meta` fields `imdbRating`, `rtRating` (`HomeParts.kt` `ScoreRow`, line ~145 to ~180; expanded info card line ~858) | IMDb is text (`"IMDb 7.1"`, T-214). Rotten Tomatoes is `AIcon.Tomato` (own vector drawn in `AppIcons.kt`, line ~260) plus the percentage. |
| MDBList ratings | `DetailScreen.kt` line ~525 calls `MdbListLine(meta)`; composable at line ~1031 | Shown as one text line `"Metacritic 75 · Letterboxd 4.0 · Trakt 78%"` (`MdbListLogic.line`), on its own line below the meta line. It is not in the IMDb/RT row. This matches the issue's "not shown in that row". |
| Order and sources | `MdbListLogic.SHOWN` (`MdbListLogic.kt`, line ~28): metacritic, letterboxd, trakt, rogerebert, myanimelist. `HIDDEN`: imdb, tomatoes, popcorn, tmdb | Roger Ebert is already fetched and shown. IMDb and RT are never taken from MDBList (decision of T-211 phase A). |
| Logo files in the repository | none (search for imdb, tomato, metacritic, letterboxd, trakt, rotten, mdblist names) | No brand logo is bundled today. The only drawn "logo" is the tomato vector. |
| Licences | `THIRD_PARTY_NOTICES.md`: app code GPL-3.0; the section "Online services" names TMDB, OMDb, TheIntroDB; trademark note: IMDb, Rotten Tomatoes, TMDB, Android TV, Google TV, Fire TV "trademarks of their respective owners" | No licence or permission exists in the repository for any of the rating brands. The GPL of the app does not cover third-party logos. |
| MDBList API and logos | `api.mdblist.com` is allowed (README and SECURITY say so). The parser reads `source` and `value` only (`MdbListLogic.kt` line ~97). | **Unverified:** whether the API returns logo or image URLs. Nothing in the code or docs says so. The schema at `https://api.mdblist.com/schema/?format=json` must be read before any decision on fetched logos. |
| Tests | `MdbListLogicTest.kt`, `MdbListListsLogicTest.kt` (pure JVM) | Order and format of the text line are covered. |

## 3. Options

### Layout (maintainer decision D1)

- **Option A:** IMDb, Rotten Tomatoes and the MDBList ratings in one row. Matches the issue's example, but on a phone (`uiFactor` 0.72, see `docs/quality/mobile-audit-2026-12.md`) five to six chips plus the year, genre and length may not fit one line. Needs wrapping (`FlowRow`) and a device check.
- **Option B (recommended):** the existing IMDb and RT row stays as it is. The MDBList ratings go into a second row directly below it, with the same chip style. Lowest risk for the existing layout. Costs one extra line of height. Hidden without a key or when the call fails (as now).

Recommendation: **B**, because the existing row is not changed and the phone layout is the risk. Option A can follow if the maintainer wants one line.

### Logos (maintainer decision D2)

- **Option L1 (recommended for this task):** text only, as today, with a consistent chip style. No new files, no licence work, no new network host. Logos are then a separate task.
- **Option L2:** bundle brand logos in `res/drawable`. Needs a written permission or a licence from each brand owner (Metacritic, Letterboxd, Trakt, Roger Ebert, MyAnimeList, IMDb, Rotten Tomatoes). Without that, no. A new `THIRD_PARTY_NOTICES.md` section and a `licenses/` file would also be needed.
- **Option L3:** fetch logos from the MDBList API or another host at run time. Only possible if the API schema returns logo URLs (**unverified**). A new network host needs approval (CLAUDE.md section 10, `SECURITY.md`), a README privacy line and a cache. Not recommended before the schema check.
- **Option L4:** own drawn marks (like the tomato). Allowed only if they do not imitate a brand logo. Each mark needs a design decision (`docs/DESIGN.md`, `/ui-system`).

Recommendation: **L1 now**. Open a separate task for L2 or L3 once the licence question and the API schema check are answered.

### Logo-free design

Even without logos the chips need one visual rule: a short English label and the value (e.g. `Metacritic 75`), with the same colour and size as the IMDb text (`DESIGN.md` 4.2). The issue's example `[IMDb 7.1] [Tomato 92%] [Metacritic 75]` uses brackets; the app does not use brackets elsewhere (**to be checked in `DESIGN.md`**). Plan: no brackets, use the same separator as the rest of the detail page.

## 4. Affected files and reason

| File | Change | Reason |
|---|---|---|
| `docs/tasks/T-240-mdblist-logos.md` | new (this file) | task record (CLAUDE.md section 7) |
| `app/src/main/java/com/ipvio/stream/MdbListLogic.kt` | add a pure function that returns chips (label, value, source) in `SHOWN` order instead of one joined string; keep `line()` for any other caller | testable chip model without Android imports (CLAUDE.md section 17) |
| `app/src/main/java/com/ipvio/stream/DetailScreen.kt` | `MdbListLine` renders chips in a `FlowRow` (option B: second row under the IMDb/RT row) | visible placement change; the exact IMDb/RT row composable is **unverified** and must be read before editing |
| `app/src/test/java/com/ipvio/stream/MdbListLogicTest.kt` | new cases: chip order, empty list, no key, value formats, `trakt` percent | acceptance criteria 2 and 3 |
| `docs/tasks/T-211-mdblist-integration.md` | short pointer to T-240 | keep the history linked |
| `docs/BEHAVIOUR-REGISTER.md` | new entry for the second row (markers: the new chip call in `DetailScreen.kt`) and an update of the B-207 marker if the function moves | section 7a: every changed behaviour gets an entry |
| `docs/TESTING.md` | new test-list entry (JVM tests and device steps) | section 17 |
| `docs/DESIGN.md` | section 4.2: MDBList chip style and the "no brackets" rule, if option B is chosen | UI rule source (CLAUDE.md section 13) |
| `CHANGELOG.md` | entry under `## Unreleased` | section 7, every task |
| `README.md` (lines ~41, ~196, ~219) | only if the wording "Metacritic, Letterboxd and Trakt ratings on the detail page" changes | keep docs in line with code |
| `docs/FEATURES.md`, `docs/IPTV.md` | none expected | no change in data flow |
| `THIRD_PARTY_NOTICES.md`, `licenses/` | **only with option L2** | licence of any bundled logo |
| `app/src/main/res/drawable/*` | **only with option L2 or L4** | logo files |
| `DictMdbList.kt` | only if a new English label is needed (none planned) | translations: new German keys need all 16 languages (`TRANSLATION-QUEUE.md`) |
| `AppIcons.kt`, `HomeParts.kt`, `Config.kt` | none planned | the Home card and the OMDb code path are not part of the issue |

Not touched (protected, CLAUDE.md section 5): SharedPreferences names and keys (`ipvio_mdblist`, `ipvio_keys`), backup keys, cache file names (`mdbl_` prefix), `ipvio_importedlists`, phone-remote routes, the player and the IPTV core.

## 5. Acceptance criteria

1. With an MDBList key and a title that has ratings, the detail page shows IMDb, Rotten Tomatoes and the MDBList ratings in one row (option A, decision D1).
2. Order is fixed: Metacritic, Letterboxd, Trakt, Roger Ebert, MyAnimeList, then any other shown source. IMDb and RT are never repeated from MDBList (`HIDDEN` unchanged).
3. Values keep their format: Trakt with `%`, others as they are now. A value outside 0 to 100 is still skipped (existing rule).
4. No key, no ID, a failed call or still loading: the row is empty and nothing else moves (no spinner, no error).
5. With option L1 no logo file, no new network host and no new permission is added (checked in the diff).
6. The chips wrap on a phone and do not push the action buttons out of view (device check, `uiFactor` 0.72).
7. Focus and touch: the ratings are not focusable on TV (decision D3).
8. `behaviour-check.sh` finds all markers; the new register entry has device steps and is marked **not device tested** until a device run.
9. JVM tests for the chip logic pass in CI (`MdbListLogicTest`). Report which checks ran.

## 6. Risks

- **Licence (logos):** brand logos without permission are a legal risk for an open-source app. Not an option for this task without a written licence.
- **API schema unverified:** the field names of one rating object (`source`, `value`) are still **unverified** (T-211 open item). A logo field may exist but is unknown.
- **Layout on phone:** five or six chips in one row can overflow. Option B avoids that; option A needs a device check.
- **Extra height:** a second row moves the content under the banner down on every title with ratings. Check the Home and detail pages on a small screen.
- **Focus on TV:** the chips are text. If they become focusable, the focus order and `focusZoom` rules apply (`DESIGN.md` section 3 and the focus entries of `docs/BEHAVIOUR-REGISTER.md`). Keep them unfocusable in the first step.
- **German in the chip labels:** the labels are brand names (English). No German keys are added.
- **Stale ID records:** `WORK_STATE.md` says the next free ID is T-238 while T-239 already exists. Fix in the handoff entry of this task.
- **Visible change:** needs maintainer approval before implementation (CLAUDE.md section 6).

## 7. Documentation needed

- `CHANGELOG.md`: "Unreleased" entry, English, no German terms.
- `docs/BEHAVIOUR-REGISTER.md`: new entry (expected behaviour, code markers, device steps, **not device tested**).
- `docs/TESTING.md`: new test entry.
- `docs/DESIGN.md` 4.2: chip style of the MDBList row (if option B).
- `docs/tasks/WORK_STATE.md`: handoff entry for this plan.
- `README.md`: only if the wording of the ratings line changes.
- Release notes (`docs/release-notes/`): only when this ships in a release (CLAUDE.md section 18).

## 8. Open questions (for the maintainer)

- **D1 layout:** option A (one row with IMDb, RT and MDBList) or **option B (second row, recommended)**?
- **D2 logos:** text only for now (**L1, recommended**), or is there a licence or written permission for the brand logos (L2)? Is fetching logos from a new host acceptable (L3)?
- **D3 TV focus:** should the MDBList chips be focusable on TV (for the detail page focus rules), or stay text only as now?
- **Q4 (unverified fact):** does the MDBList API return logo or image fields? Needs a read of `https://api.mdblist.com/schema/?format=json` before L3 is considered. Not done in this plan step (no network call was made for this plan).
- **Q5:** the issue's example uses brackets `[IMDb 7.1]`. Keep the app's current plain style (recommended) or follow the example?

## 9. Test steps for the maintainer (after implementation)

1. Settings > API keys: save a valid MDBList key.
2. Open a movie with known ratings (for example one with Metacritic and Letterboxd). Check that the second row shows the MDBList ratings in the order from section 5.
3. Open a series and an anime with a MyAnimeList rating.
4. Remove the MDBList key: the second row disappears; IMDb and RT row unchanged.
5. Turn off the network: the row is empty, the page still loads.
6. On a phone or the emulator in portrait and landscape: no overflow, no hidden action buttons.
7. On a TV or Fire TV: focus moves as before (up and down over the buttons, no focus on the chips unless D3 says so).

Not run in this planning step: Gradle, JUnit, device, the MDBList API (no key), the behaviour-check script (plan only, no code changed).
