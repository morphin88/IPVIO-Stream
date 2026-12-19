# T-227 – The same movie or series under different names is shown once (analysis and plan)

Branch `claude/vibrant-ride-7je3ep`. Renumbered from T-225 to T-227: T-225 is PR #329, T-226 is PR #332. Status: **analysis and plan, waiting for approval. Nothing implemented.**

Maintainer's request (11 Dec 2026, in German): movies and series still appear several times in the playlist because the
provider lists them under different names, for example "The Godfather DE" and "Der Pate". The same happens with series.
They should be merged.

## 1. What already exists

| Task | What it merges | Where | Key |
|---|---|---|---|
| T-099 (B-038) | the same title in several languages ("DE - Inception", "EN - Inception") | Home rows, "Popular", genres, Top lists, "All", categories, search, Browse language filter | `Item.mk` = kind + cleaned title + year (`LangMergeLogic.merge`, `LangVersions`) |
| T-076 (B-012) | the same film under different names ("Der Pate", "The Godfather") | **only** the category grid preview (`CategoriesScreen.kt`), the database category preview (`BrowseDb.kt`, F54) and "Top rated" (`HomeScreen.kt`) | TMDB id: the provider's (`Item.tmdb`, Xtream movies only) or the one in the metadata cache (`MetaRepo.cached(i)?.tmdbId`) |
| Home / search | the same movie in several qualities (HD, 4K) | Home, search | `mk + "|" + lang` (`PlaylistLogic.firstPerKey`) |

## 2. Why "Der Pate" and "The Godfather DE" still show twice

1. **The TMDB merge (T-076) only runs in three places.** Home rows, "Popular", genres, "All movies", "All series",
   provider categories on Home, search and the Movies/Series screens merge only by `Item.mk` (title + year). Two different
   titles never share `mk`, so both cards stay.
2. **Series have no provider TMDB id.** `XtreamLogic.movieEntry` writes `tmdb="…"`; `XtreamLogic.seriesOf` does not, and
   the series `Item` built in `Models.kt` (`emit(Item("s_$key", Kind.SERIES, …))`) has `tmdb = 0`. Series can only merge
   through the metadata cache. B-012 already says "Series are not covered yet".
3. **M3U and Stalker send no TMDB id.** Only the metadata cache can give one.
4. **A bare language code at the end of the title is not removed.** `Models.clean` and `MatchLogic.searchTitle` remove
   "DE - …", "DE | …", "[DE]", "(GER)", but not a bare " DE" at the end. "The Godfather DE" stays the title, its `mk`
   differs from "The Godfather", and the TMDB search runs for "The Godfather DE" (may find nothing or the wrong film).
   `LangTagLogic.detectTagged` also does not read the bare end code, so the language comes from the category or is "?".
   (Unverified whether the maintainer's playlist really writes the code like this; see question Q1.)
5. **The metadata cache only fills in the background** (`Store.kt`, the metadata pass): it needs metadata on, a
   playlist of at most 60,000 movies and series (`MAX_TITLES`), and time. Before a title is matched, there is no id to
   merge by.
6. **Database mode** (large playlists, `CatalogDb`/`BrowseDb`/`HomeDb`): Home rows and lists are computed from the
   `merge_key` column (title + year) and the `dup`/`mkid` flags written when the playlist is stored. The TMDB id of the
   provider is in the `tmdb` column; the cached TMDB ids are not in the database.

## 2a. Findings in a sample playlist (maintainer's M3U, 11 Dec 2026)

Anonymised; the file is not in the repository. An M3U export of an XUI panel: 5,469 live channels, 13,191 movie entries
(10,198 distinct names), 136,713 episode lines of 3,906 series, German categories only. Attributes: `tvg-name`, `tvg-logo`,
`group-title`, some `tvg-id`, `timeshift`. **No TMDB id**, so in M3U mode only the metadata matching (TMDB key) can merge
different names. The same panel through the Xtream login sends `tmdb` for movies (T-076), and maybe for series (T-227d).

- The "Der Pate" / "The Godfather DE" pattern does **not** occur in this list: every title is German ("Der Pate (1972)",
  no English copy). That pair must come from another playlist or another login (unverified, asked the maintainer).
- Movies: copies under the **same** name (genre category + "Ultra HD" + a collection + "Alle Filme (2026)") are already one
  card on Home (`firstPerKey` by `mk` + language) and are offered as sources. 114 names differ only in the year: all
  checked ones are remakes ("Aladdin (1992)" / "(2019)") and must stay apart (the year in `mk` does that).
- **Name rules are not safe:** 26 movie pairs and about 70 series pairs have the form "Name" / "Name - Subtitle" with the
  same or a neighbouring year, and almost all are different works ("Smile (2021)" / "Smile - Siehst du es auch? (2022)",
  "Dexter" / "Dexter: New Blood", "Charmed" / "Charmed - Zauberhafte Hexen"). Only one is the same show ("Darkwing Duck" /
  "Darkwing Duck - Der Schrecken der Bösewichte", 86 episodes each). This confirms: merge different names only by TMDB id,
  never by a name rule.
- Series spelling variants: "Avatar - Der Herr der Elemente" and "Avatar – Der Herr der Elemente" (hyphen against en
  dash) have different `mk`, so two cards. "One Piece" / "ONE PIECE" already share `mk` (lower case). Added to T-227a: the
  `mk` fallback of the identity key treats the dash variants as the same (merge key only, not ids).
- 20 series exist twice, in "Serien" and "Serien - UHD" (HD and UHD copies, e.g. "Stranger Things" 84 lines = 2 × 42).
  In M3U mode the parser joins them into one series. **Through the Xtream login** each is a separate provider series in
  another category, so T-067 splits them into two series with the same name and language, and `LangMergeLogic.merge`
  keeps both: two cards on Home. The provider series TMDB id (T-227d) merges them through T-227a; without it they stay two.

## 3. Goal

A movie or series that the provider lists under different names is one card wherever T-099 already merges languages
(Home rows, "Popular", genres, Top lists, "All", categories, search, Movies/Series screens), in the app language when that
version exists. The other names / languages stay reachable on the detail page ("Source" for movies, "Language" for
series), exactly like T-099. Every version keeps its id: history, progress, "My list", downloads and stored choices keep
working.

## 4. Plan

### Merge key (new, pure logic)

`TitleKeyLogic.identity(kind, providerTmdb, cachedTmdb, cachedOk, mk)`:

1. provider TMDB id → `movie:238` / `tv:1396` (exact, no network);
2. otherwise the cached TMDB id, **only when the match is trusted** (see "Wrong matches" below);
3. otherwise `mk` (title + year) as today.

### Subtasks

| ID | Change | Files | Risk |
|---|---|---|---|
| T-227a | Merge by identity key in memory mode: `LangMergeLogic.merge` gets a second key; entries with the same TMDB key collapse to one (preferred language, then first in playlist order), entries with only `mk` keep today's rule (two series with the same name in one language stay apart, T-067). `LangVersions.build` indexes by identity key too, so `others`, `inLang`, `langsOf` find versions with another title. Call sites unchanged (`LangVersions.merge`). | `LangMergeLogic.kt`, `LangVersions.kt`, new `TitleKeyLogic.kt` + tests | medium: false merges (see below) |
| T-227b | Detail page: "Source" (movies) and "Language" (series) list versions under another name. When two versions share a language, the label shows the other title ("English · The Godfather · FHD"). | `Playback.kt` (`Sources.withLanguages`), `MovieSourcesLogic.kt`, `DetailScreen.kt` | low; saved source choice may fall back to "Automatic" once (same as T-099) |
| T-227c | Rebuild of Home when new TMDB ids arrive: the background pass already raises `version`; check that Home and search re-merge then and that `LangVersions` is rebuilt (today it is built once per list object). | `MainActivity.kt`, `HomeScreen.kt`, `LangVersions.kt` | low; cost of a rebuild with 60,000 titles (measure on device) |
| T-227d | Series TMDB id from Xtream: read `tmdb` / `tmdb_id` from `get_series` (unverified that every panel sends it), write it on the series placeholder line, carry it into the series `Item`. | `XtreamLogic.kt`, `Models.kt` (series emit), tests | medium: parser change in the protected IPTV core (section 5); no cache format change (the `tmdb` field exists since cache version 7) |
| T-227e | Bare end code for TMDB matching only: `MatchLogic.searchTitle` removes a trailing bare language code ("The Godfather DE" → "The Godfather") when the code is upper case, known (`LangTagLogic.CODES`, today private), the rest of the title is not all upper case ("AMONG US") and the title has more than one word. **`Models.clean` and `Item.mk` stay unchanged**: series ids are `"s_" + key` from the cleaned title, so changing `clean` would lose history, progress and "My list" of those series. Language detection (`detectTagged`) stays unchanged too, because it would move titles under the shown/hidden language filter. | `MatchLogic.kt` + tests | low; the TMDB cache of these titles keeps its old (wrong or missing) result until it is matched again (see Q4) |
| T-227f | Database mode: apply the identity key to the rows and pages read from the database (provider `tmdb` column + cached ids), the way F54 already does for the category preview (`BrowseDbLogic.firstPerKey`). Counts ("123 movies") may still count both versions. | `HomeDb.kt`, `HomeDbLogic.kt`, `BrowseDb.kt`, `BrowseDbLogic.kt` | medium-high; separate subtask after a-c are device tested |

Order: T-227e and T-227a first (they fix the reported case in memory mode), then b, c, d; f last.
Dependencies: b and c need a; f needs a.

### Wrong matches (the main risk)

`MatchLogic.pick` takes the **first TMDB hit** when no hit has the same name. Merging on such an id would hide a
different film behind another card. Two options:

- **Option A (no format change):** a cached id counts for merging only when the year matches (movies: `Item.year` equals
  `Meta.year`; series: both versions have the same cached id and the same first-air year, or the title equals the other
  title after cleaning). Simple, but series without a year rarely merge through the cache.
- **Option B (recommended):** the metadata cache stores whether the hit had the same name (`MatchLogic.sameTitle`) as a
  new JSON field `exact`. Only exact or provider ids merge. Old cache entries lack the field and count as not exact until
  they are matched again. This is an additive change of a cache file format (section 6: needs approval); no user data is
  lost, an old app version ignores the field.

### What does not change

- No stored data, no SharedPreferences key, no backup key. Item ids, series ids, history, progress, "My list",
  downloads stay as they are.
- `Models.clean`, `Item.mk`, `merge_key` in the database, language detection.
- Provider categories of one language ("EN | Action") keep their titles (merging happens inside each category, as T-099).
- Live TV is not touched.

### Limits (to state honestly in CHANGELOG and release notes)

- Titles merge only when the provider sends a TMDB id or the metadata matching found the title. Without metadata
  (no TMDB key, switched off, playlist over 60,000 movies and series, or no TMDB hit) different names stay separate.
- Right after a playlist load the cards may still show twice until the background matching reaches them.

## 4a. Dependencies on open pull requests

| PR | Content | Why it matters here |
|---|---|---|
| #329 (T-225, open, code) | Genre detection finishes: genres and countries in one step, misses stored, no endless retries | More titles get a cached TMDB id, so more titles can merge through the cache (M3U, Stalker, series). Per the PR, the matching runs only with the user's own TMDB key. |
| #332 (T-226, open, plan only) | Rolling refresh of the TMDB cache, nothing expires for display | Without it every cache entry expires after 30 days, so merged cards would split into two again about once a month until the title is matched again. Its `MATCH_V` retry and daily request budget are the way to re-match titles for Q4 without a wave of requests. |

Notes for the review of #329:
- #329 stores "results but no match" as not found (`MatchLogic.pick(...) ?: run { … }`). On `dev`, `MatchLogic.pick` returns null only for an empty list and otherwise takes the first TMDB hit, so that branch practically never runs and wrong first hits are still stored. The wrong-match safeguard of this plan (option A or B) is still needed.
- #329 uses register entry B-232, which `dev` already uses (T-224f). It needs a new number.

Suggested order: #329 (after the B number is fixed), then #332, then T-227e and T-227a. The provider-id part of T-227a (Xtream movies, `Item.tmdb`) does not depend on either PR and could go first.

## 5. Tests

- JVM: `TitleKeyLogicTest` (provider id wins, cached id only when trusted, `mk` fallback, movie and series keys
  separate), extended `LangMergeLogicTest` ("Der Pate" de + "The Godfather" en → one card in the app language; same
  language, same TMDB id → one; same name, same language, no id → both stay), `MatchLogicTest` for the end code ("The
  Godfather DE" → "The Godfather"; "Among Us", "AMONG US" and single-word titles unchanged), `XtreamLogicTest` for the series
  `tmdb` attribute.
- Register: B-012 and B-038 extended or a new entry B-240; TESTING T64.
- Device (maintainer): steps below.

## 6. Device test steps (draft)

1. App language German, Xtream playlist with "Der Pate" (DE) and "The Godfather" (EN). Home > Movies: one card, German.
   Search "pate" and "godfather": one hit each time, the same card.
2. Open it: "Source" lists the German and the English version. Play each: the chosen one plays.
3. A series under two names (e.g. "Haus des Geldes" / "Money Heist"): one card; detail page "Language" opens the other one;
   Back returns.
4. Continue watching and history of a version watched before: still there and resumes.
5. Two different films with the same name and no TMDB id stay two cards.
6. M3U playlist: after the background matching (Settings > Diagnostics shows the phase) the duplicates merge.

## 7. Decisions (11 Dec 2026)

The maintainer asked the assistant to decide and to run each subtask in its own session (Sonnet, medium effort).

- Q1 (name format): not known, so both forms are covered: tags that are already removed ("DE - …", "[DE]") and the bare
  end code ("… DE", T-227e).
- Q2 (where): everywhere T-099 already merges (Home rows, "Popular", genres, Top lists, "All", categories, search,
  Movies/Series screens), memory mode first.
- Q3 (wrong matches): **option B**, the `exact` flag in the metadata cache. Additive JSON field, old app versions ignore it,
  no user data lost. Implemented in T-227g after #329 is merged, because #329 changes the same code in `Meta.kt`.
- Q4 (re-match): no extra wave of requests. Old entries count as not exact until the title is matched again: when its
  detail page is opened (the existing match check in `extended()`), or by the rolling refresh of T-226 (#332), whose
  details answer has `title` and `original_title` to compute the flag without an extra request.
- Q5 (database mode): later, T-227f after a, b and g are device tested.

### Subtasks as decided

| ID | Content | Depends on | Register / TESTING |
|---|---|---|---|
| T-227a (**done**, 11 Dec 2026) | Identity key and merge in memory mode (`TitleKeyLogic`, `LangMergeLogic`, `LangVersions`). Merges by the **provider** TMDB id only; the cached id goes through one function `trustedCachedId(...)` that returns 0 until T-227g. | – | B-240, T64 |
| T-227d | Series TMDB id from Xtream `get_series` | – | B-241, T65 |
| T-227e | Bare end code removed for the TMDB search only (`MatchLogic.searchTitle`) | – | B-242, T66 |
| T-227b | Detail page lists versions under another name | T-227a merged | next free then |
| T-227g | Option B: `exact` flag in the metadata cache, `trustedCachedId` uses it, Home / search / `LangVersions` rebuilt when new ids arrive (former T-227c) | #329 and T-227a merged | next free then |
| T-227f | Database mode | a, b, g device tested | next free then |

T-227c is folded into T-227g (without trusted cached ids there is nothing to rebuild for).
a, d and e touch different files and run in parallel; each branch starts from this branch (it holds this plan) and
expects trivial conflicts in CHANGELOG, register, TESTING and WORK_STATE with the others.

## 8. Status

**T-227d done (11 Dec 2026, branch claude/t-227d-series-tmdb-id, B-241, T65, not device tested):** `XtreamLogic.Series.tmdb` (new `tmdbOf`), written on the placeholder line, read in `Models.kt` into `SeriesAcc.tmdb` (first non-zero) and `Item.tmdb`. No cache or database change: `PlaylistCacheIO` (version 7) and `CatalogWriter` already store `Item.tmdb`; `LazySeries` and `MultiLogic` use `copy`. Not verified: whether every panel sends `tmdb` in `get_series`.
**T-227e done (11 Dec 2026, branch `claude/t-227e-end-code-search`)**: `MatchLogic.searchTitle` removes a bare upper case end code (`LangTagLogic.isCode`, new accessor; `CODES` unchanged). Word-like codes (IT, US, AT, UK, DE, ES) are allowed in upper case only; "Stephen King's IT" is a known cost. B-242, T66, `MatchLogicTest` 12/12 (kotlinc 2.0.21). Not run: Gradle, device. Old cache entries keep their result until T-227g / T-226.

Analysis, plan and decisions written. T-227a, T-227d and T-227e started in their own sessions (11 Dec 2026). b, g, f wait for their dependencies. No checks run here (docs only).

**T-227a done** (branch `claude/t-227a-merge-by-tmdb-id`): `TitleKeyLogic.kt` (provider key, `trustedCachedId` = 0), `LangMergeLogic.merge` / `versions` take an optional `idKey` and a `grouper` (an id-less title joins the group of a sibling with the same `mk` that has an id), `LangVersions` uses the identity key for `merge`, `others`, `inLang`, `langsOf`. Call sites unchanged. Tests: `TitleKeyLogicTest`, `LangMergeLogicTest` 26/26 with kotlinc 2.0.21. Not run: Gradle, device (B-240). Known limit: two different series without ids and the same name, one of whose language versions has an id, are grouped with that id.

Speed (T-227a review): `normKey` is one pass without regex and returns the same String when nothing changes; the group of each entry is computed once per `merge` / `versions` / `LangVersions.build` call (arrays by list index). **Speed was not measured on a device** (Fire TV, 60,000+ titles): please check Home loading time.
