# T-371 – Enable or disable content types (Live TV, Movies, Series) per playlist (issue #440)

## Status

**Option B approved by the maintainer; implemented, not compiled, not device tested.** Defaults taken for the open questions: switches in the add screen too, existing labels reused (two new hint texts in `DictT371.kt`, assistant translations, not reviewed by native speakers), `ipvio_plmode` not added to the backup, no Stalker work (option B is source independent).
Decision needed from the maintainer: option B below (new stored per-type flags, storage change) or option A (bulk helper, no storage change). Section "Open questions" lists the rest.

ID note: T-370 is used twice on sibling branches (`plan/435-backup-save-no-picker`, `plan/437-subtitle-language-version`), T-369 twice, T-368 three times. T-371 was free on every `origin` branch when this file was written. Register (B-) and TESTING (T) numbers are not reserved here; take the next free ones when the work is implemented.

## Goal

Issue #440: three master switches (Live TV, Movies, Series) in the playlist add/edit view. One switch selects or clears everything of its type for that playlist. Individual categories stay changeable afterwards. Existing playlists and their saved selections stay unchanged. The setting is saved per playlist.

## Analysis (facts from the code, `origin/dev` 24ddead2)

### What already exists

1. **Per-category choice ("Choose content", T-109c / T-109d / T-109e / T-324 / T-343).**
   - One stored set per playlist: the category names the user **left out**. Everything else is kept; categories that are new since the choice stay kept (`ContentChoiceLogic`, `ContentChoiceStore`).
   - Storage: SharedPreferences `ipvio`, key `pl_choice_<hash of the normalised address>` (+ `_only` boolean), plus a names file `pl_choice_<hash>.cats` in `filesDir`. The hash has **no profile suffix** (`_p<ID>` is not used), and the file `ipvio` is **not** in `Backup.NAMES`, so the choice is not part of a backup. Both facts are existing behaviour; verified by reading `ContentChoiceStore.kt` and `Backup.kt`. Whether the choice should travel with the backup is **unverified / undecided** and is out of scope here.
   - Applied through the pseudo code `~cut:<id>` in the hidden set (`PlaylistMode.withMode` adds it), so the parser, the cache reader and the database build all skip those categories (`Models.kt:697`, `PlaylistCacheIO.kt:101`, `CatalogModeLogic.kt:269`). A changed choice has a new id, so stored caches and databases made with the old choice are not used.
   - UI: `ContentChoiceScreen.kt` (`ContentPicker`). Step 2 already has a **type filter (All / Live TV / Movies / Series)** and **"Select all" / "Select none" that act on what the filter and search show**. So today "only Live TV and Series" is possible in four presses: filter Movies, "Select none" (and with the language step, the languages first). It is reached when a playlist is added (only while the switch "Choose content before loading" is on) and later from Settings > Playlists > (playlist) > "Choose content" (`SettingsHub.kt:1690`, `PlaylistStore.rechoose`).
   - Category type is **not stored**; `Category.kind` is derived while scanning: for M3U by the majority of the entries in the category (`M3uParser.scanCategories`, a mixed category gets one kind), for Xtream exactly from the three API category lists (`XtreamApi.categoryChoices`).
   - Sources: M3U and Xtream use it. For a Stalker portal the choice path is **unverified**: the content question is started only for non-Stalker addresses in `PlaylistStore.load` (`StalkerLogic.parse(u) == null`), and `rechoose` needs a stored whole list (`gzFile`). Whether a Stalker portal has a stored list is not checked in this analysis.

2. **Per-playlist content mode `PlaylistMode` (already a per-type setting at Live / VOD level).**
   - Three values: `ALL` ("Live TV + Movies & Series"), `LIVE_ONLY`, `VOD_ONLY`. Storage: SharedPreferences `ipvio_plmode`, key `m_<hash of the address>`, int. Not profile-scoped, **not in the backup** (known, `docs/TECH-DEBT.md` item 4).
   - Applied through the pseudo codes `~live` / `~vod` in the hidden set (`LangTagLogic.NO_LIVE` / `NO_VOD`, `PlaylistMode.withMode`), the same road as the category choice, for **all three source types** (the filter works on `Item.kind`, not on categories). `LangTagLogic.hides` already receives the `Kind` of the entry, so Movies and Series can be told apart at the same place.
   - UI: add/edit view **already has the row "Playlist content"** in `PlaylistEditDialog.kt:122` and in the phone edit page (`PhoneEdit.kt`, `PhoneEditLogic`). The add screen (`AddPlaylistScreen.kt`) has no such row. Settings > Playlists shows the mode next to the address and a "Show all content" button when it is not `ALL` (`SettingsHub.kt:1651`, `:1683`). The sections use it to decide which playlists are eligible (`SectionSourceLogic.eligible(mode, section)`, Live vs Movies/Series).
   - A change takes effect without a download (`PlaylistStore.modeChanged`, `reloadOtherAsync`). The database mode excludes mode-hidden entries; only language-hidden entries stay in the database (`CatalogModeLogic.onlyLangHidden`). Exact behaviour of the database build for a **new** per-type combination is **unverified** and must be read before implementation.

3. **Conclusion:** the request is half there. Live vs "Movies and Series together" exists as a playlist setting. Missing is **Movies and Series separately**, i.e. the combinations "Live TV + Series" (playlist A in the issue) and "Movies only" (playlist B; reachable today as "Movies & Series only" if the provider has no series). The category selection can reach the same result, but it is a per-category list, not a per-type setting.

### Behaviour of a bulk helper over the category selection (option A) – checked against the code

- A helper that selects or clears all categories of one kind would write the same `excluded` set as today. No new storage.
- **It is a one-time action, not a setting.** A category the provider adds later (new "Movies" category) is kept by design (`newCategories`, B-093 / B-094), so "Movies off" would silently come back for new categories. The user would see the master toggle as off but new Movies categories load. This conflicts with the examples in the issue.
- Kind is a majority guess for M3U; a category with mixed content gets one kind and is switched with it.
- Xtream: before the download only category names exist (counts unknown, `count = 0`); the toggle works on `kind` from the API, which is exact.
- It needs the category list of the playlist: in the edit view that means reading the stored list (seconds on a large list, the "Reading categories ..." state of `rechoose`). In the add flow the list is only known after the download (M3U) or after three API requests (Xtream), i.e. **after** the add form, not inside it.
- The type filter plus "Select none" in the existing screen is already this helper; option A would mostly move three buttons.

## Options

### Option A – bulk helper only (no storage change)

Add three toggle buttons "Live TV", "Movies", "Series" to the Choose content screens. Each toggles all categories of that kind through `ContentChoiceLogic.setKept`. A pure function `ContentChoiceLogic.toggleKind(cats, excluded, kind)` (state: all kept / some / none, same rule as `toggleLanguage`) carries the logic.

- Storage: none. Protected areas: none touched. Stays inside the approved Choose content flow.
- Does **not** meet the examples fully: not in the add/edit form, not persistent for new categories, needs the category list.

### Option B – per-type flags stored per playlist (storage change, needs approval) – **recommended**

Extend the existing content mode so that Live TV, Movies and Series are three independent flags per playlist.

- Storage (additive, nothing renamed): in the existing `ipvio_plmode` file a new key `t_<hash>` (int bit mask: 1 = Live TV, 2 = Movies, 4 = Series; absent = read the old `m_<hash>` and map `ALL` to 7, `LIVE_ONLY` to 1, `VOD_ONLY` to 6). The old key `m_<hash>` stays written (the nearest legacy value for the mask, or `ALL` when the mask is not representable) so a downgrade still opens the app and stays harmless. No migration job, no existing value rewritten.
- Applied through the hidden set like today. Existing combinations keep emitting exactly the same pseudo codes (`~vod`, `~live`, none), so **stored caches and databases of existing playlists stay valid** (no forced reload). Only the new combinations add new pseudo codes (`~movie`, `~series`) and therefore reload that one playlist from the stored list, once.
- UI: the "Playlist content" select row in the edit view and on the phone edit page becomes three toggle rows ("Live TV", "Movies", "Series", all labels already exist in the dictionaries as "Live TV", "Movies", "Series"); the add screen gets the same three toggles (advanced part of step 2) so a playlist can be added with only the wanted types. The "Choose content" screen stays as it is and still refines categories inside the allowed types. At least one type must stay on (as today `ALL` is the floor).
- Works for M3U, Xtream and Stalker alike (filter on `Item.kind`, no category list needed). Takes effect without a download.
- Effect on the section logic: `SectionSourceLogic.eligible` must read the flags (a playlist without Movies is not eligible for the Movies section).

### Comparison

| | A: bulk helper | B: per-type flags |
|---|---|---|
| Maintainability | Small: one pure function and three buttons | Moderate: one more small object next to `PlaylistMode`, same road through `withMode` |
| Stability | Low risk, same data as today | Touches the load path (`LangTagLogic.hides`, `PlaylistMode.filter`, `CatalogModeLogic`, cache signature); each is a one-line kind check but they are core code (CLAUDE.md section 5/6) |
| Complexity | Low | Medium (mask, legacy mapping, three UI places, sections) |
| Meets issue examples | Partly (not persistent, not in the add form) | Yes |
| Migration risk | None | Low: additive key, old key kept, existing combinations produce identical hidden sets |
| Effect on existing users | None until used | None until used; an existing "Live only" / "Movies & Series only" playlist shows the new toggles in the matching state |
| Approval needed (section 6) | Visible new buttons | Storage format, large-ish change in the IPTV core path, visible change |

**Recommendation: B.** The issue asks for a playlist setting, and the app already has the right mechanism for it. A category selection cannot express "never load Movies from this playlist" because new categories always come back selected. Option A is the fallback if the maintainer does not want a storage change; it can still ship later as a convenience inside Choose content.

## Affected files (option B; nothing is changed yet)

| File | Reason |
|---|---|
| `PlaylistMode.kt` | read and write the mask (`t_<hash>`), legacy mapping from `m_<hash>`, `withMode` and `filter` per kind |
| `LangTagLogic.kt` | two more pseudo codes (`~movie`, `~series`), `hides` and `PSEUDO` by kind |
| `PlaylistModeLogic.kt` (new, pure Kotlin, no Android imports) | mask <-> legacy mode mapping, "at least one type", pseudo codes for a mask; the JVM tests run on it |
| `PlaylistEditDialog.kt`, `PlaylistManageLogic.kt` | three toggle rows instead of the select row; draft and change detection |
| `PhoneEdit.kt`, `PhoneEditLogic` (and the phone edit page) | same on the phone page; the transfer carries the mask (the phone-remote route and its parameters stay, a new field is additive) |
| `AddPlaylistScreen.kt` | the same three toggles at add time; stored after "Add" |
| `SettingsHub.kt` | the line "address · type · mode" and "Show all content" must read the mask |
| `SectionSourceLogic.kt`, `AreaSource.kt` | eligibility per section from the flags |
| `PlaylistStore.kt` | `modeChanged`, `replaceAddressAsync` (copies the mode to the new address, line ~2724) use the mask |
| `CatalogModeLogic.kt` | check that mode-hidden Movies / Series are excluded from the database like Live / VOD today |
| `Dict*.kt` (all dictionary files) | new texts, see below |
| `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`, `docs/FEATURES.md`, `CHANGELOG.md`, `docs/ARCHITECTURE.md` (storage list) | documentation |

## Not changed

- No SharedPreferences name or key is renamed or removed (`ipvio_plmode` `m_<hash>` stays; `pl_choice_*` stays). Backup JSON keys and `Backup.NAMES` are not touched (adding `ipvio_plmode` to the backup is a separate, undecided item of `TECH-DEBT.md`).
- Phone-remote routes (`/r`, `/b/CODE`) unchanged; only an additive field on the edit page payload.
- `PlayerScreen.kt`, playlist source readers (Xtream, Stalker, M3U) and EPG are not edited; the change sits at the existing hidden-set / kind filter.
- The Choose content screens keep their behaviour (B-093, B-094).
- No German UI string is changed. No dependency, Gradle or workflow change.

## New UI strings (all dictionary files; labels need a maintainer decision)

German text is the translation key. Proposed keys (each also needs the English column; all other dictionaries from the usual translation workflow, see `docs/tasks/TRANSLATION-QUEUE.md`):

1. Section label for the three toggles. Proposal: the existing key behind "Playlist content" is reused as the heading.
2. Toggle rows: "Live TV", "Movies", "Series" (the keys exist in the dictionaries; **no new key needed** for the labels).
3. Hint when the user tries to switch off the last type: new key, English proposal "At least one content type must stay on."
4. Optional helper text under the toggles, new key, English proposal "Switched-off types are not loaded from this playlist. Categories can still be chosen in Choose content."
5. The old three mode labels (English: "Live TV + movies & series" and the two "only" variants) stay in the dictionaries; they are still used for the summary line in Settings > Playlists unless the maintainer wants a new summary form ("Live TV · Series").

Decision for the maintainer: toggle labels as proposed, one helper text yes/no, wording of the "last type" hint. No UI wording is final until decided (CLAUDE.md section 5).

## Tests (pure Kotlin, JUnit, no Android imports)

New `PlaylistModeLogicTest.kt` (in `app/src/test/java/com/ipvio/stream/`):

1. Legacy mapping: `ALL` -> mask 7, `LIVE_ONLY` -> 1, `VOD_ONLY` -> 6; no `t_` key uses the old value.
2. Reverse: mask 7, 1, 6 give the old mode and the **same pseudo codes as before** (so existing caches stay valid); 3 and 5 give new codes.
3. "At least one type": mask 0 is refused and corrected to the previous value.
4. `LangTagLogic.hides` per kind for each mask (Live, Movie, Series entries).
5. `SectionSourceLogic.eligible` for every mask and section.
6. Toggle sequence: switch off Movies, then Series, then try the last type; the result.
7. Draft change detection in `PlaylistManageLogic` for a mask change (extends `PlaylistManageLogicTest`).

If option A is chosen instead: `ContentChoiceLogicTest` gets `toggleKind` tests (all kept -> none, none -> all, some -> all, other kinds untouched, categories without a match untouched).

Claude cannot run Gradle here; tests count as passed only when CI or the maintainer shows it. Pure logic may be compiled with `kotlinc` outside Gradle as in earlier tasks.

## Behaviour register

- New entry (next free B-number): per-type switches per playlist (expected behaviour, markers `PlaylistModeLogic`, the three toggle rows, device steps below). Marked **not device tested** until the maintainer tests.
- Re-check B-093 and B-094 (Choose content), the entries for "Playlist content" / "Show all content", and the section eligibility entries. Run `.claude/scripts/behaviour-check.sh` and report the result.

## Acceptance criteria

1. The playlist add screen and the edit view (TV and phone edit page) show switches for Live TV, Movies and Series.
2. A switched-off type is not loaded or shown from that playlist (Home, the three sections, search, favorites lists keep their entries but the items do not show) and takes effect without a download.
3. Switching a type back on shows it again from the stored list.
4. At least one type must stay on.
5. After the update every existing playlist shows the same effective state as before (all on, or Live only, or Movies & Series only) and is **not** reloaded.
6. The Choose content screens still work and refine categories inside the allowed types; existing `pl_choice_*` choices are unchanged.
7. The selection is stored per playlist address and survives a restart; an address change keeps it (as the mode does today).
8. Works for M3U, Xtream, Stalker; in database mode and in memory mode.
9. Logic tests pass in CI.

## Risks

- Touches the load path and the cache signature (hidden set). Mitigation: existing combinations produce unchanged pseudo codes; test 2 proves it.
- The Kind of an M3U entry decides what a "Movies" or "Series" switch hides; misclassified entries (series detection by name pattern) follow the existing rules. Not new, but now visible to the user.
- The mask must stay in step with the section eligibility and the phone edit page payload; a stale phone page (older cached JS) must not send a wrong value. Mitigation: the legacy `mode` field is still accepted and mapped.
- Downgrade after use: the old app reads `m_<hash>` only; the plan keeps that key as a harmless legacy value.
- Database mode for new combinations is unverified (see above); needs a read of `CatalogModeLogic` and `PlaylistStore.rebuild` before coding.
- UI: the add screen is long on a phone and tight on a TV; focus order of three more rows must be checked on device (see `docs/DESIGN.md`, skill `/ui-system`).

## Documentation

`CHANGELOG.md` (Unreleased), `docs/BEHAVIOUR-REGISTER.md` (new entry), `docs/TESTING.md` (new test row), `docs/FEATURES.md` (playlist settings), `docs/ARCHITECTURE.md` or the storage list (new key `t_<hash>` in `ipvio_plmode`), `docs/TECH-DEBT.md` item 4 (backup note stays). Release notes only when a release is prepared (CLAUDE.md section 18).

## Device test steps (maintainer, after implementation)

1. TV, Xtream login: Settings > Playlists > Edit > switch off Movies. Home, Movies, Search show no movies; Live TV and Series work; no download started.
2. Switch Movies on again: movies are back at once.
3. Try to switch off the last remaining type: refused with the hint.
4. Add a new M3U playlist with Live TV and Series on, Movies off: after loading, no movie rows. Repeat with a Stalker portal.
5. Playlist with a stored Choose content selection: choice survives a type toggle (open "Choose content": the same selection).
6. Restart the app: the switches keep their state. Change the address of the playlist: the switches keep their state.
7. Update from the previous version with one playlist on "Live TV only": after the update the Live TV switch is on, the others are off, and the list did not reload.
8. Phone edit page: change the switches, "Save": the TV shows the same state.
9. Memory mode and database mode (Settings > Performance, if present): repeat step 1.
10. Section pages: a playlist with Movies off is not offered in the Movies section.

## Open questions for the maintainer

1. Option B (recommended, storage change) or option A (bulk helper only)?
2. Should the add screen get the switches too, or only the edit view (the issue says "add/edit view")?
3. Label wording and helper text (section "New UI strings").
4. Should `ipvio_plmode` join the backup with this change? (Currently it is not; separate decision.)
5. Is a Stalker portal in scope for the per-category part? Only matters if option A is chosen.

## Test results

Implemented on top of `origin/dev` 24ddead2. Register B-419 and TESTING T230 added (numbers may need renumbering at merge: sibling branches). Not run: Gradle, JVM tests (`PlaylistModeLogicTest`, `DictT371Test` written), compile (no kotlinc here), device tests. Check results are in WORK_STATE.
