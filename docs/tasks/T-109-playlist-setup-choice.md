# T-109 – Choose languages and categories before a playlist is loaded

Status: **T-109a, T-109b and T-109c written (6 Dec 2026)**, behind the switch "Choose content before loading" (default off). Not compiled, not device tested: waiting for the maintainer's test. T-109d and T-109e written the same day on the maintainer's order (no measurement; he chooses by the switch and compares).
Branch: `feature/T-109-playlist-setup-choice`, started from `feature/T-108-playlist-database` (its state at commit 4a1b0d4
plus this plan). Depends on T-108 (database mode); T-108 is finished and tested first.

## Goal

When a playlist is added, the app first looks at it quickly (seconds, not minutes), shows the languages it found and asks
which ones the user watches; then it shows the categories it could not assign to a language, grouped by their common
beginning ("4K", "NETFLIX", "24/7" …), and the user keeps what he wants. Only the chosen content is read and stored, so a
large playlist loads much faster, needs less memory and less storage. The choice is easy and fast with a remote (no lag),
with "select all", "select none", a filter by type and a search field.

Maintainer's wishes (2026-12-02, in his words, summarised): recognise every language of the playlist from the category
prefixes ("US", "DE", "BE", "AR" …); ask "which languages do you watch?" (for example German and English) and drop every
other language; then ask which of the remaining unidentified categories to keep; group categories by pattern into folders
with their sub-categories (for example "4K" with 30 categories inside); buttons "select all" / "select none", filters, a
search field ("24/7" finds every 24/7 category). It does not have to be perfect: a few categories the app cannot assign are
fine, as long as nothing is dropped without the user seeing it.

## What exists today (checked in the code)

- `M3uParser.scanStream` counts titles and bytes per language in one pass; `PlaylistStore.askLanguages` / `LangAsk` and
  `LoadingOverlay.LangPicker` show a language question, but only when the shown languages do not fit into memory.
- `LangFilter.hidden` (preferences `ipvio_lang`) is the hidden-language set; it is **global**, not per playlist. The parser
  leaves hidden languages out (`LangTagLogic.hides`).
- Language detection (`LangTagLogic.detect` / `of`): codes and words in the category name ("DE |", "ARABIC"), tags in titles.
  **No script detection**: a category written in Arabic, Cyrillic, Greek … letters is "?" (unknown). On the maintainer's
  562 MB list 190 MB were "?" (log line "memory: … per language: ? 190.3 MB, en 50.4 MB …").
- `GroupPatternLogic.analyze` groups category names with a 2–3 letter prefix and a separator ("FR - SPORTS") into folders (#96).
- `IgnoredGroups` (preferences `ipvio_ignored`): categories hidden **after** loading (they are still read and stored).
- `XtreamApi.liveCategoryNames` / `vodCategoryNames` / `seriesCategoryNames` (`get_*_categories`) are small requests; the
  load already uses them to check get.php lists (T-067, F29).
- `LoadLogic.scanGroups` (T-108 F29): one read of a downloaded list for its categories.

## User flow (proposal)

1. **Add playlist** → "Analysing playlist …" (a few seconds).
   - Xtream login: the category names come from `get_live_categories`, `get_vod_categories`, `get_series_categories`
     **before** the list is downloaded (seconds). Title counts per category are not known then (shown as category counts).
   - Plain M3U address or uploaded file: the list must be downloaded first; then one fast read collects every category with
     its number of entries (`scanGroups` extended with counts).
   - Stalker portal: categories from the portal's genre lists where the code has them (**unverified**, checked in T-109a);
     otherwise as M3U.
2. **Step 1 – "Which languages do you watch?"**: one row per detected language with its number of categories (and titles
   when known), sorted by size; the device language and English are preselected. "Select all", "Select none", "Next".
   Every category of a language that is not chosen is dropped. Categories of no language go to step 2.
3. **Step 2 – "Categories without a language"**: folders by common beginning (see "Grouping"), each with a check box for the
   whole folder and its categories inside (open with OK/right); a filter row "All / Live TV / Movies / Series"; a search field
   at the top ("24/7"); "Select all", "Select none" for what is shown (search or filter applied); counts on every row.
   Default: everything in step 2 is **kept** (nothing disappears unless the user removes it).
4. **Load**: only the chosen categories are read and stored (see "Loading"). The choice is shown once more in one line
   ("2 languages, 312 of 1,749 categories") with "Change" and "Load".
5. **Later**: Settings > Playlists > (the playlist) > "Choose content" opens the same two steps with the current choice. A
   change reads the stored list again (no download); newly chosen content appears, removed content goes.
6. **New categories of the provider** at a later update: a category of a chosen language is kept automatically; an unknown
   new category is kept (default) and counted in the playlist settings ("3 new categories" → "Choose content").

Skip: "Keep everything" on step 1 loads as today (T-108 decides the mode). A user who never sees the steps (update from an
older version) keeps exactly today's behaviour.

## Design

### Language detection (T-109a)

- **Script detection** in `LangTagLogic` (pure): when no code or word is found, the letters of the category name decide by
  their Unicode script (`Character.UnicodeScript`, available on Android 7): Arabic → "ar", Cyrillic → "ru" (also Ukrainian,
  Bulgarian, Serbian: shown as "Cyrillic" in the list), Greek → "el", Hebrew → "he", Devanagari → "hi", Thai → "th",
  Han → "zh", Hangul → "ko", Hiragana/Katakana → "ja". A name needs a clear majority of letters in one script.
- **Prefix codes** are already detected (2–4 letter codes before "|", ":", "-"); T-109a extends the code table only where
  the maintainer's list shows unknown prefixes (from its category names; numbers only in the log).
- Risk (approval needed, see "Decisions"): script detection changes the language of titles that were "?" until now. A user
  who hid "?" (or showed only "?") would see different titles after the update. Proposal: the new detection applies to
  every list, and an existing hidden "?" also hides the newly detected script languages once (migration, one time).

### Grouping (T-109a)

- Extend `GroupPatternLogic`: a folder is the leading token of a category name before a separator ("4K| SPORTS",
  "NETFLIX - MOVIES", "24/7: KIDS") **or** its first word when at least two categories share it ("NETFLIX MOVIES",
  "NETFLIX SERIES"); tokens like "4K", "UHD", "FHD", "HD", "VIP", "24/7" count as words. A folder needs at least 2
  categories; the rest stay single rows. Folders sorted by size, categories in provider order.
- Pure logic with tests on the maintainer's category names (exported as names only, no addresses) and generated lists.

### Search and selection model (T-109a)

- One precomputed lower-case, accent-free search key per category (as `SearchIndex.norm`), so typing filters 2,000 names in
  well under a frame; filtering runs off the main thread with a short pause after typing.
- Selection state as a set of excluded category keys (`kind|name`) plus excluded languages; folder state derived (all / some /
  none). "Select all / none" act on what is visible.

### Screens (T-109b)

- TV first: one focusable list (`LazyColumn` with stable keys), folders open in place, D-pad: OK toggles, right opens a
  folder, left closes it; the search field and the buttons at the top; never more than one recomposition per key press.
- Phone: the same screens on the phone add page (`/r` page) are **not** in scope (protected route); later task if wanted.
- New UI texts in all 14 languages (list below), drafted by the assistant, marked "not reviewed by native speakers".

### Loading (T-109c)

- New per-playlist choice (new preference keys in the existing `ipvio` file: `pl_choice_<key>`; nothing renamed): chosen
  languages, excluded categories, "made at" stamp. The global `LangFilter` stays for lists without a choice.
- The parser leaves excluded categories out like hidden languages (new optional parser parameter, **IPTV core: approval**);
  the load report counts them ("left out: N by your category choice").
- T-108 interaction: with a choice, the database stores **only the chosen content** (that is where the time is saved); a later
  change of the choice reads the stored list again (minutes for a very large list, no download). Without a choice, T-108's
  "every language in the database" (F10) stays.
- Optional later (T-109d, own approval): for Xtream logins download only the chosen categories through the API
  (`get_live_streams&category_id=…` etc.) instead of the whole get.php list: smaller and faster download, but a different
  download path for these users.

## Decisions (maintainer, 2026-12-02: every recommendation approved)

1. **Approved:** languages **and** categories, languages first, as described. (Only categories: 1,749 check boxes on the
   maintainer's list; only languages: 190 MB stay "?".)
2. **Approved:** preselected languages are the device language **and English**. _Replaced by T-731: everything starts selected._
3. **Approved:** unknown categories are kept by default.
4. **Approved:** script detection for every list, with the one-time migration of a hidden "?".
5. **Approved:** with a choice the database stores the chosen content only (fast load; a later change reads the stored list
   again); without a choice F10 stays.
6. **Approved:** T-109d (download only the chosen categories through the Xtream API) later, as its own task.

## New UI texts (English wording; keys and all 14 languages in T-109b)

"Analysing playlist …"; "Which languages do you watch?"; "Categories without a language"; "Select all" / "Select none"
(reuse existing dictionary keys where they exist); "Choose content"; "Keep everything"; "{0} languages, {1} of {2}
categories"; "Search categories"; "{0} new categories". Final list in T-109b.

## Stages

| ID | Stage | Main files | Depends on |
|---|---|---|---|
| T-109a | Pure logic: script detection, grouping, search keys, selection model, choice storage format; JVM tests; measured on the maintainer's category names | `LangTagLogic.kt`, `GroupPatternLogic.kt`, new `ContentChoiceLogic.kt` | T-108 |
| T-109b | Screens (TV), texts in 14 languages, behaviour-register entries | new `ContentChoiceScreen.kt`, `AddPlaylistScreen.kt`, `LoadingOverlay.kt`, `Dict*.kt` | a |
| T-109c | Load flow: analysis before the download (Xtream API) or after it (M3U), parse-time exclusion, per-playlist choice, settings entry, T-108 interaction | `PlaylistStore.kt`, `Models.kt` (parser hook), `XtreamApi.kt` (read only), `SettingsHub.kt` | b |
| T-109d | Optional: Xtream download of the chosen categories only | `PlaylistStore.kt`, `XtreamApi.kt` | c, own approval |

## Acceptance criteria

1. Adding the maintainer's 562 MB Xtream playlist shows step 1 within 5 s after "Add" (before the download).
2. Choosing German and English and keeping the unknown categories loads only those; the load is clearly faster than without a
   choice (numbers in the speed lines) and the playlist shows no title of another detected language.
3. Every category the app could not assign appears in step 2; nothing is dropped without being shown.
4. Folders: "4K…", "NETFLIX…", "24/7…" style categories appear as folders with their categories inside.
5. Search "24/7" lists every category containing "24/7" within one frame of the pause; "Select none" removes exactly those.
6. Moving through 2,000 category rows with the remote shows no stutter on the weak test device (release build).
7. "Choose content" in the settings changes the choice without a download; favorites, history, resume points stay.
8. A user who updates and never opens the screens sees no change.

## Risks

- Language assignment of former "?" titles changes (decision 4).
- Parser change in the IPTV core (exclusion hook): covered by equivalence tests like T-108 (same titles for the kept content).
- Xtream category names from the API and the group names in get.php may differ slightly (spacing, case): matched with the
  normalisation `LoadLogic.normGroup` already used by the T-067 check; unmatched API names are shown, never silently dropped.
- More UI text: translations need the maintainer's review.

## Documentation

This file; `docs/FEATURES.md`, `docs/IPTV.md` (load flow), `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`, `CHANGELOG.md`
per stage.

## Test results

- T-109a (5 Dec 2026, `integration/1.6`, not built, not device tested):
  - Script detection `LangTagLogic.detectScript`, used in `LangTagLogic.of` (behaviour B-090); tests `LangScriptTest.kt`.
  - Pure logic `ContentChoiceLogic.kt`: folders (prefix, then first word from two categories on), search key without accents (every word must match), selection model (dropped categories, select all and none on what is visible, folder state), stored form (URL-encoded, comma separated). Tests `ContentChoiceLogicTest.kt`.
  - Not run here: the JVM tests (no Android SDK and no Kotlin compiler set up in this session). To be run in Android Studio / CI.
  - Open in T-109a: measurement of the grouping on the maintainer's category names (562 MB list), and the one-time migration of a hidden "?" (decision 4).
- T-109b (screens, texts in 14 languages): not started. Needs the screens on the device.
- T-109c (load flow, parser hook in the IPTV core): not started. Needs a device test with the maintainer's list.
- T-109d (Xtream, only chosen categories): not started. Needs its own approval.

- T-109b + T-109c, first version (6 Dec 2026, branch `claude/bold-wozniak-dzicyo` from `integration/1.6`, not compiled, not device tested):
  - Maintainer decision (6 Dec): the question comes **every time a playlist is added, whatever its size** (no size limit). The switch stays, default off (decision of 5 Dec).
  - Flow: `PlaylistStore.loadInner` arms `chooseFor` for a playlist that is added now (not resumed, no stored choice); `buildOnce` calls `askContent` after the download and before the parse: one read `M3uParser.scanCategories` (every category as the parser names it, with kind, entries and language), then `ContentChoiceScreen.kt` (step 1 languages, step 2 categories without a language). The answer is stored per playlist (`ContentChoiceStore`, key `pl_choice_<hash>` in the `ipvio` preferences).
  - Exclusion: the choice travels in the hidden set as the pseudo code `~cut:<id>` (`LangTagLogic.isPseudo`, `CategoryCut`), so every cache and database made with another choice is invalid. Applied in the parser (`Models.kt`), the cache reader (`PlaylistCacheIO.kt`) and the database window (`CatalogModeLogic.Window.offer`). Excluded categories are not written to the database.
  - Not done: the final summary line with "Change" (the plan's step 4), "Choose content" in the playlist settings for a later change (plan point 5), new-category counter (point 6), T-109d, one-time migration of a hidden "?". The question comes after the download, not before it (the download is the same size; only the read and the database write shrink).
  - Texts: `DictT109.kt`, 16 rows in 14 languages (drafts, not reviewed by native speakers). Tests: `ContentChoiceLoadTest.kt`, `DictT109Test.kt` (not run: no Android SDK or Kotlin compiler here). Behaviour B-093.
  - Open for the device test: how long the category read takes on the 562 MB list (log line "categories read for the content choice"); how long the whole load takes with a typical choice.

- T-109 completion (6 Dec 2026, same branch; not compiled, not device tested):
  - Screen redesigned on the maintainer's wish: one choice set (the dropped categories). Step 2 shows **every** category (not only those without a language), in folders by prefix ("DE", "FR" ...), each with its language code; the search finds characters and prefixes ("24/7", "DE |", "|"; case and accents ignored, every typed word must be part of the name); "Select all" / "Select none" act on the shown categories; a folder row toggles its shown categories. A language tile keeps or drops all categories of its language (`toggleLanguage`). Pure logic with tests in `ContentChoiceLogic.kt` / `ContentChoiceLoadTest.kt`.
  - Plan point 5 done: Settings > Playlists > "Choose content" (`PlaylistStore.rechoose`): scans the stored whole list (`pl_<key>.m3u.gz`), asks with the current choice, stores it and reads the stored list again (`LangFilter.setAndApply`). Needs the stored whole list; otherwise a message asks for one reload.
  - Plan point 6 in the form that is possible without touching the parser: the names of all categories seen at choice time are stored (`pl_choice_<hash>.cats` in the app files); on the next "Choose content" the categories not in it are counted ("N new categories", filter "New categories") and stay selected. There is **no automatic counter in the playlist row**: it would need a category scan at every reload.
  - Decision 4 done: one-time migration of a hidden "?" (`LangFilter.init`, flag `script_migrated`); behaviour B-097.
  - Not covered: the one-line summary with "Change" before loading (replaced by the "Load" button on both steps and the counter "N of M categories selected"), a category of a language the user dropped that appears later stays selected (a new category is always kept).
  - Texts: `DictT109.kt` now 22 rows in 14 languages (drafts, not reviewed by native speakers).

- T-109e + T-109d (6 Dec 2026, not compiled, not device tested; maintainer order: no measurement, he decides by trying; approval for the Xtream download path given in the same order):
  - T-109e: `loadInner` calls `downloadAsking` for an Xtream login that was just added: `XtreamApi.categoryChoices` (three small requests) gives the categories (names as group-title; counts unknown, shown blank); the question opens at once, the get.php download runs in `async` meanwhile; Back cancels it (`dlAbort`, checked by `cancelled()`). If the provider gives no categories the old way follows (question after the download).
  - T-109d, behind its own switch "Download only the chosen categories" (default off, needs the first switch): the question first, then `download()` uses `downloadApi(..., cut)`: `XtreamApi.write` with `streamKind` (up to 60 chosen categories of a kind: one request each with `&category_id=`; more: whole kind, dropped skipped). The choice carries the flag `pl_choice_<hash>_only`; reloads use the same path; the stored list holds only the chosen categories, so "Choose content" reads the categories from the provider and downloads again. API failure: whole get.php list, choice applied while reading. M3U, files and Stalker are unchanged.
  - Matching: `CutSet` compares names exactly and through `LoadLogic.normGroup` (the provider's category names and the list's group titles can differ in case, spaces and quotes).
  - Risks: **unverified** whether a provider honours `category_id`; the filter also works if it does not. Series episodes are lazy in this path (as for API logins today). The question before the download needs the provider's category requests to work with the login (otherwise old way).


## Update: first-install default and tiles

- The switch "Choose content before loading" is on until the user switches it by hand (`choose_content_set`); an earlier auto-written off value is ignored. "Download only the chosen categories" stays off.
- Step 2 shows tiles (four per row, compact buttons), the biggest first; folder tiles open with OK, OK held selects or drops a whole folder. Not device tested.
