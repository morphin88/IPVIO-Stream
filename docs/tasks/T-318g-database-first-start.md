# T-318g – Database-first start (design only, no app code)

Part of [T-318](T-318-fast-smooth-start.md), chain 3 row 7. Builds on ADR 0009 and T-284 to T-290. **Status: design written, waits for the maintainer's measurements of rows 1 to 6 and a separate approval. No app code was changed.**

## Goal

Decide whether, and in which steps, the start should read the in-memory window in chunks after U1 instead of in one piece, so that the whole start window is shown by the targets of T-318 (Fire TV stick ≤ 12 s, weak1 ≤ 20 s) without a long main-thread hand-over. This file only describes the options, the code they touch, the risks and the test steps. It does not start anything.

## What exists today (read in the code at `aec4bab`)

| Part | State | Where |
|---|---|---|
| Home rows from a small snapshot (U1) | done, T-285c | `HomeSnapshotLogic`, `PlaylistStore.readHomeSnapshot` |
| Database readable before the stored list (clicks, "Show all", detail page) | done, T-287 | `PlaylistStore.enterEarlyDb`, `HomeScreen` |
| Live TV over the snapshot from one database query | done, T-289 | `PlaylistStore.earlyLive`, `LiveTab` |
| Search opens when the database is readable; movie and series hits do not wait for the live index | done, T-290 | `SearchStartLogic.openAllowed` |
| Small start window for lists above 60,000 movies and series, and for weak devices | done, T-288, T-313 | `CatalogModeLogic.smallStart`, `windowBudgetFor` |
| One start queue, daily refresh in a calm moment, late init after the first frame | done, T-318c, d, f | `StartQueue`, `RefreshCalmLogic`, `LateInitLogic` |
| Whole in-memory window read in one piece, then applied in one `show()` and `rebuild()` | **still so** | `fromLocalRun` → `takePreread`/`readCache` → `show` → `rebuild` |
| Other tabs (Movies, Series, Settings, guide, sports) while `HomeData.partial` | show the skeleton, `HomeSnapshotLogic.computing` (`partial && tab != 0`, Live excepted) | `HomeSnapshotLogic.kt:88` |

So the first usable screens no longer depend on the window. What the window read still decides is: how long the other tabs show the skeleton, how long the features that need every channel at once (guide matching, genre rows, Sports Hub, quality bundles, live search index) wait, and one main-thread hand-over (`show`, `setItems`, `rebuild`) that grows with the window.

**Unverified:** every duration below. The measurements of rows 1 to 6 (`Start: stored list N items read in N ms, shown in N ms`, `Start: late init`, frame split) are the basis. Nothing was measured by a session. Do not start any subtask before they exist.

## Why a design before code

`PlaylistStore.channels` and `rawChannels` are read in about 20 files (24 places in `PlaylistStore.kt` alone, plus `SettingsHub`, `MainActivity`, `AutoTest`, `HomeScreen`, remotes and sync code). They assume one complete list that appears at once. A window that grows in chunks breaks that assumption. The IPTV core is protected (CLAUDE.md section 5) and large changes there need approval (section 6).

## Options

### A: Leave the start as it is (baseline)

If the numbers of rows 1 to 6 meet the targets (window shown ≤ 12 s / 20 s, frame targets met), T-318g is closed as not needed. Cost: none. This is the default until the numbers say otherwise.

### B: Read the window in two stages (recommended if A is not enough)

1. **Stage 1 (essential window):** live channels, every title the user refers to (favourites, My list, history, resume points, the snapshot ids) and the newest N titles per kind, N small (the weak window size of T-313). Applied with the existing `show()` as today. This is what a weak device already holds.
2. **Stage 2 (rest of the window):** the remaining titles, read after U1 in the start queue (`StartQueue`, new rank after language versions, waits for `Calm`), from the database (`Catalog.window` / `Catalog.page`) in chunks of a few thousand rows, merged into the list **once**, at the end, in one `setItems` (not per chunk), so no screen sees a list that changes under it while the user browses.

Why two stages and not a growing list: every reader of `channels` (about 20 files) keeps its contract "the list is complete for this start"; only the moment of completeness moves. A list that grows chunk by chunk would need a change in every reader, a focus-safety rule per screen and a re-sort rule (T-243 merge keys). That is the large rewrite ADR 0009 rejected.

Cost and effect (estimates, **unverified**): stage 1 is read about as fast as a weak window today; stage 2 runs in the background without the main thread. The user sees the other tabs earlier (they use the database paths already for large lists, T-287 to T-290) and features that need every channel arrive after stage 2. Memory: stage 2 never holds more than the window budget (`CatalogModeLogic.windowBudgetFor`), the same as today.

### C: Everything from the database, no in-memory window

Closest to the reference app (T-271). Every screen reads pages. Rejected for now: needs a change in every one of the 57 reads of `channels`, the player zapping list and guide matching. Not a refactor but a rewrite (CLAUDE.md section 2). Revisit only if B is not enough and the maintainer asks for it.

### D: Faster reader of `pl_<key>.bin`

Rejected in ADR 0009: a new file format is a protected change and the gain is a few seconds at best.

## Recommendation

A first. If the numbers of the maintainer show the whole-window target missed, then B in three subtasks, one session and one approval each. C and D are not planned.

## Affected code (for B; all read, none changed)

| File | Why | Protection |
|---|---|---|
| `PlaylistStore.kt` (`fromLocalRun`, `show`, `rebuild`, `setItems`, `earlyLive`, `windowFromDb`, `shrinkStoredLater`) | window read, hand-over, stage 2 | IPTV core |
| `Catalog.kt` (`window`, `page`, `live`, `byIds`) | stage 2 reads, same ordering and parental rules | IPTV core |
| `CatalogModeLogic.kt` | stage sizes, rule "which stage" (pure, JVM test) | none |
| `HomeSnapshotLogic.kt` (`computing`, tab rules) | other tabs while stage 2 runs | none |
| `StartQueueLogic.kt` / `StartQueue.kt` | new job after language versions | start queue (own work, T-318c) |
| `HomeScreen.kt`, `LiveTab`, `SearchScreen.kt` | hand-over at stage 2 end: no focus jump, same position | UI |
| `PlayerScreen.kt` | **not touched**; the zapping list is handed over as today | protected |

## Storage impact

**None.** Stage 1 and stage 2 read the existing database and window file. No SharedPreferences name or key, stored file name, backup JSON key or file format is created, renamed or changed. If a stage-size value turns out to need storing, it is a new key and is documented in the subtask. The small window written by `shrinkStoredLater` (T-288) keeps its format.

## Subtasks (only after approval)

| Id | Subject | Depends on | Output |
|---|---|---|---|
| T-318g1 | Pure rules: stage sizes, order, when stage 2 may run (`CatalogModeLogic` or a new `*Logic.kt`), JVM tests; Diagnostics lines for both stages | numbers of rows 1 to 6 | no behaviour change |
| T-318g2 | Stage 1 as the start window; stage 2 read from the database in the start queue, applied once | g1 | new start order, register entry |
| T-318g3 | Hand-over without focus jump on Home, Live TV, Search; features that need every channel wait for stage 2 and say so in the register | g2 | UI check on device |

## Risks

- Title differences between database and memory paths (merge keys, T-243): stage 2 must give the same titles as the stored window. JVM test with a fixed list.
- Parental control and private categories must apply to both stages before anything shows (privacy rule of T-313).
- A list that completes while the user browses can move a row or focus: one hand-over, tested on the stick.
- Guide matching, genre rows, Sports Hub and quality bundles read all channels: they run after stage 2 (register entries name the delay).
- Memory on 1 GB boxes: stage 2 must not hold both the old and the new list at once (swap, then free).
- Protected core: any change in `PlaylistStore`/`Catalog` needs the maintainer's explicit go per subtask (CLAUDE.md sections 5 and 6).

## Device test steps (for each subtask, later)

1. `tools\device-test\start-test.cmd` (Fire TV stick) and `tools\device-test\weak1-autotest.cmd -StartOnly -Bench -KeepAvdConfig` (weak1), same playlist, CI run of rows 1 to 6 as baseline.
2. Diagnostics: `Start: stored list ... read in ... ms, shown in ... ms` before and after; both stages named; the whole window shown time against the targets table of T-318.
3. Cold start, press keys from the first second: no focus jump when stage 2 lands; Movies and Series tabs, Live TV zapping, Search and the guide behave as in the register.
4. Private categories and parental control: nothing hidden appears at either stage.
5. Playlist reload, adding a second playlist and a sublist: the database path is left (`dbKey` null) and the start works as today.

## Decisions taken in this session (with reasons)

| Decision | Reason |
|---|---|
| Recommend "A first, then B" and not C or D | Best balance of data safety and stability (CLAUDE.md section 14): B changes only the moment the list is complete; C is a rewrite; D needs a new file format. |
| Apply stage 2 once, not per chunk | The 20 files that read `channels` keep their contract; no focus or ordering surprises. |
| No new stored value | Hard limit of the chain; nothing needs it. |
| No register entry, no TESTING row, no new CHANGELOG feature | No behaviour changes in this row; the CHANGELOG gets one documentation line. |

## Test results

None. No app code changed. `.claude/scripts/behaviour-check.sh`, `english-check.sh` and `protected-check.sh` run for this change (see WORK_STATE).

## Status

Design written (16 Dec 2026). Waits for the maintainer's numbers and a separate approval. Nothing implemented.
