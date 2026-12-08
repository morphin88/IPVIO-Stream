# T-108 – Playlist titles in an on-device database instead of working memory

## Goal

Large playlists (500,000+ titles) load fully on TV sticks with little working memory, without the language question and without
the message "The chosen content is too big for this device's memory. Please choose fewer languages.".
Like the well-known IPTV apps, the titles are stored in an SQLite database on the device, and screens read only the titles they
show. The memory the app needs for the playlist then no longer grows with the size of the list.

**Speed is the top priority (maintainer, 2026-12-01).** The rebuild must not make the app slower anywhere, with any list size, and
should make it noticeably faster with large lists. See the section "Speed (mandatory)". It applies to every stage.

Maintainer decision (2026-12-01): option C of the analysis below, the full solution, on branch `feature/T-108-playlist-database`.

## Analysis (2026-12-01, facts from the code on `dev` c5707f3)

- The message users report is about the Java heap (RAM), not about storage. It is `PlaylistStore.MSG_TOO_BIG`
  (`PlaylistStore.kt:293`), raised by `buildOnce` when `LoadLogic.estimate` > `budget()` and by `guard()` when the heap is
  85 % full (`ParseStop`). In German the same word means memory and storage, so users read the text as "disk full".
- Budget: `LoadLogic.budget(maxHeap) = maxHeap * 0.40 / 0.65`. Heap 256 MB → about 157 MB of list; 512 MB → about 315 MB.
  `android:largeHeap="true"` is already set.
- Every shown title is one `Item` (`Models.kt:125`) in `PlaylistStore.rawChannels` (one `List<Item>`), with full `String`s for
  id, title, url (contains server, user, password), logo, group, plus the cached `mk`. Rough estimate 400–500 bytes per title
  (**unverified**, to be measured in T-108a). Episodes are already compact (`EpisodeTable`).
- Disk: the whole list is already stored gzip-compressed (`pl_<key>.m3u.gz`, about 10 %) plus the shown titles in
  `pl_<key>.bin` (`PlaylistCacheIO`, version 7). There is no database in the app (ADR 0003).
- Xtream logins are fetched via `player_api.php` and written as a get.php-format list (`XtreamApi.kt`); Stalker and M3U also end
  in the same parser (`M3uParser.parseStream`). So there is one parse path to feed a database.
- `List<Item>` is used in 54 source files. Most used: `HomeScreen.kt` (28), `PlaylistStore.kt` (20), `CategoriesScreen.kt` (17),
  `BrowseScreen.kt` (13), `SearchScreen.kt` (10), `LiveTab.kt` (10), `Boomer.kt` (10), `HomeParts.kt` (9), `LiveBundle.kt` (8).
  `PlaylistStore.channels` is read in 14 files.
- Item ids are `url.hashCode().toString()` (movies, live) and `"s_" + key` (series). Favorites, history, resume positions,
  "My list", Trakt and backups store these ids. **They must stay identical.**
- `minSdk = 24`, `targetSdk = 37`.

How other apps do it (closed source, so **unverified** in their code; commonly known behaviour): titles in SQLite, screens page
through the rows they show; Xtream apps often load one category at a time through the API. RAM use stays flat with list size.

## Design (proposal, to be confirmed in T-108a)

- **Database:** Android's built-in SQLite through `SQLiteOpenHelper` (framework API, no new dependency). Room would be a new
  dependency with an annotation processor (CLAUDE.md section 6) and is not needed.
- **One database file per playlist:** new file `pl_<key>.db` in `filesDir` (same `key(url)` as the existing files). No existing
  file, SharedPreferences name or key is renamed. The database is a cache of the provider's list: it is rebuilt from the provider
  and is **not** part of the backup (`Backup.kt` `NAMES` unchanged).
- **Tables (draft):**
  - `item(rowid, id TEXT, kind INT, title TEXT, title_norm TEXT, year INT, url_pre INT, url_suf TEXT, logo_pre INT, logo_suf TEXT,
    grp INT, quality TEXT, tvg_id TEXT, lang TEXT, src INT, added INT, tmdb INT, ord INT)`
  - `prefix(id INT, text TEXT)` – shared beginnings of stream and logo addresses (server/user/password once per playlist, like
    `EpisodeTable`), so the file stays small.
  - `grp(id INT, name TEXT, kind INT, lang TEXT, ord INT)` – categories with provider order.
  - `episode(series_rowid, season, num, title, url_pre, url_suf, quality, ...)` or the existing compact episode block as a BLOB
    (decide in T-108a by measurement).
  - `meta(key, value)` – language counts and bytes, EPG addresses, catchup info, parse report, format version.
  - Indexes: `id` (unique), `(kind, grp, ord)`, `(kind, lang)`, `tmdb`, `title_norm`. Search: FTS4 table or `title_norm LIKE`
    (FTS5 is **unverified** on Android 7 platform SQLite; FTS4 is available).
- **Write:** the parser hands entries in batches (e.g. 5,000 per transaction) to a `CatalogWriter` instead of collecting a list.
  Built into a temporary file and renamed when complete, so a crash or power loss never leaves a half list in use.
  All languages are written (with `lang`), so changing the language choice is a query, not a new parse.
- **Read:** a `Catalog` object with queries the screens need: categories per kind, a page of a category in the provider's or a
  sorted order, counts, title by id, titles by a set of ids (favorites, history, My list), search, rows for Home (newest, by TMDB
  id, by genre ids), language versions of a title (T-099). Filters (hidden languages, parental control, broken titles, ignored
  categories) become `WHERE` conditions where possible.
- **Live channels stay in memory** (proposal): they are usually a small part of the list and are read by EPG matching, zapping,
  the player guide, Sports Hub, live stills and Live TV genres on every frame or tick. They are loaded from the database into
  the existing `List<Item>` at start. Only movies and series (the bulk) move to paging.
- **Pure logic stays testable:** row encoding, prefix split and join, query building and paging maths go into `*Logic.kt` files
  without Android imports (CLAUDE.md section 17).
- **Switch during the work:** an internal switch (default off) chooses the old path (`List<Item>`) or the database. Every stage
  can be merged into `dev` and released without changing what users see, until T-108f turns it on.

## Speed (mandatory)

Maintainer requirement: speed is very important. Rules for every stage:

**Rule 0 – no stage may be slower.** Each stage's pull request contains the speed table below for the points it touches, old
path versus new path, measured on the same device with the same playlist. A point that is slower than the baseline blocks the
merge until it is fixed. "Not measured" is allowed only for points the stage does not touch.

### Speed targets

Baseline values are measured in T-108a on the old path and written into this table. Targets apply to a 500,000-title list and to
a small list (about 20,000 titles), on the weakest test device the maintainer has.

| # | What | Target | Baseline (T-108a): no device baseline, see question 7 and "T-108a results" |
|---|---|---|---|
| S1 | App start to the first screen with titles | not slower; with 500,000 titles at least 30 % faster | TBD |
| S2 | Open Movies or Series, open a category: first covers visible | at most 150 ms after the key press, no placeholder on the first screen | TBD |
| S3 | Hold the key down in a grid or row | no placeholder visible at normal key repeat; no frame drop caused by the database | TBD |
| S4 | Search: first results after a typing pause | at most 300 ms with 500,000 titles | TBD |
| S5 | Home: all rows filled | not slower | TBD |
| S6 | Back to the remembered category and title (B-001, B-002) | instant (page kept in memory) | TBD |
| S7 | First load: parse and write (download time excluded) | at most 1.2 × today; reloads not slower | TBD |
| S8 | Change the language choice | at most 2 s, no new parse | TBD |
| S9 | Zapping and player start | unchanged (live channels stay in memory) | TBD |
| S10 | Detail page with sources and language versions (T-099) | not slower | TBD |

### How the speed is reached (design rules)

1. **Never on the main thread:** no database call from the main thread or from composition. Debug builds turn on StrictMode for
   disk reads on the main thread, so a slip shows up at once (debug only, no effect on users).
2. **Keyset paging, no OFFSET:** pages are read with `WHERE (grp, ord) > (?, ?) ORDER BY grp, ord LIMIT n` (same for the other
   sort orders, each with its own index). `OFFSET` on 500,000 rows gets slower the further one scrolls.
3. **Read ahead:** the next and the previous page (at least two screens) are loaded before the focus reaches them. The visible
   pages and their neighbours stay in a small in-memory page cache, so going back and forth never waits.
4. **Precompute at load time, not at display time:** counts per category and language (`meta`), the Home rows (newest, popular,
   by genre, Top lists) as small id lists, the "one card per title across languages" key (T-099) as an indexed column, sort keys
   (normalised title, year, date added). Screens then read finished results.
5. **Bulk write fast:** one transaction per batch, prepared statements reused, indexes created after the insert, WAL journal,
   `synchronous=NORMAL` while loading. The old database stays in use until the new one is complete.
6. **Read only what is shown:** list queries read only the columns a card needs (no episodes, no long texts); episodes and
   language versions are read on the detail page.
7. **Same `Item` objects and stable keys** for cards, so Compose can skip unchanged cards as today (T-096 work stays effective).
8. **Fast start:** the database opens on a background thread; the first screen comes from small precomputed data (live channels,
   Home id lists), never from a scan of the whole table.
9. **One connection, warm statements:** a single shared database connection; the queries of the visible screen are compiled once.
10. **Weak devices first:** measured and tuned on the "Weak device" profile (`DevicePerf`) and the weakest real stick.

### How the speed is measured

- **Timing lines in Diagnostics** (`Diag.note`, numbers only, no addresses): start to first titles, category open, search,
  load parse and write time, and per screen the slowest database query. Added in T-108a to the **old** path first, so the
  baseline exists before anything changes; the new path writes the same lines.
- **Timing lines added (T-108b, first commit, old path):** Settings > Diagnostics > Log, each line starts with "Speed".
  Numbers only; never an address, a title or a search text.

  | Line | Point | Where it is measured |
  |---|---|---|
  | `Speed S1: app start to first titles N ms, M titles` | S1 | process start (`Process.getStartElapsedRealtime`) to the first frame after the first titles were handed to the screens; once per app start. If Android started the process earlier for background work, the wait is included. |
  | `Speed S2: category list filtered and sorted N ms, M titles` | S2 | Movies or Series category: filtering and sorting of the list (the part the database replaces); the screen time is the existing line `Opened Browse: N ms` |
  | `Speed S4: search index built N ms, M titles` | S4 | first search after a load (index built once) |
  | `Speed S4: search N ms, M hits` | S4 | one search after the typing pause (the 250 ms pause is not included) |
  | `Speed S7: list read and parsed N ms, M titles` | S7 | reading the downloaded or stored list and parsing it; download time not included |
  | `Speed S7: stored list written N ms, M titles` | S7 | writing `pl_<key>.bin` |
  | `Speed S8: language choice applied N ms, M titles` | S8 | changing the language choice in Settings, until the new list is shown |

  S5 (Home), S6 (back to the remembered title), S9 (zapping) and S10 (detail page) use the existing lines `Opened Tab 0`,
  `Opened Browse`, `Opened Player` and `Opened Detail` (`ScreenTimer`); S3 (holding a key) needs `dumpsys gfxinfo`.
- **A/B with the switch:** the internal switch (old path / database) makes old and new comparable on the same device and list.
- **Maintainer runs:** same device, same playlist, three runs each, median written into the stage's table in this file.
  Frame drops: `adb shell dumpsys gfxinfo com.ipvio.stream` after scrolling (optional).
- **JVM benchmarks** for the pure logic (row encoding, prefix split, paging maths) in `app/src/test`.

## Stages (subtasks; one new chat each)

| ID | Stage | Main files | Depends on |
|---|---|---|---|
| T-108a | Measure and decide: heap per `Item` and per 100,000 titles today (JVM measurement with a generated list), database size on disk per 100,000 titles with the draft schema. Add the Diagnostics timing lines to the old path and get the baseline S1–S10 from the maintainer. Answer the open questions below. ADR 0007 to "Accepted". Only app change: timing lines. | new JVM test/measurement under `app/src/test`, `docs/adr/0007-*.md`, this file | – |
| T-108b | Storage layer: `CatalogDb` (SQLiteOpenHelper, schema, version), `CatalogWriter` fed by `M3uParser.parseStream`, `CatalogLogic` (pure). Written next to the old cache, switch off, nothing reads it yet. | `Models.kt` (parser hook only), `PlaylistStore.kt` (write call), new `CatalogDb.kt`, `CatalogWriter.kt`, `CatalogLogic.kt` | a |
| T-108c | Read API `Catalog` with all queries listed above, plus JVM tests of `CatalogLogic`. Diagnostics line: database size and row count. | new `Catalog.kt`, `CatalogLogic.kt`, `Diag*` | b |
| T-108d | Live TV from the database into memory at start; all live features unchanged. | `PlaylistStore.kt`, `LiveTab.kt`, `ViewLive.kt` (read only of the list source) | c |
| T-108e | Movies and Series screens page from the database, one screen per pull request: Browse, Categories, Home rows (`HomeScreen`, `HomeParts`, `Billboard`), Search, Detail sources and language versions (`MovieSourcesLogic`, `LangVersions`), then the remaining readers (`Boomer`, `PrivateCats`, `TraktSync`, `ListImportApply`, `RemoteHub`, `RemoteMore`, `DoneListLogic`, `CreditsLogic`, `MultiLogic`, `SportWatch`). | listed files | c (d for mixed screens) |
| T-108f | Load flow on the database: no memory budget, no forced language question (language choice stays as a setting), stop writing `pl_*.bin`, free-disk check with the measured database size, switch on by default. | `PlaylistStore.kt`, `LoadLogic.kt`, `AddPlaylistScreen.kt`, `LoadingOverlay.kt` | e |
| T-108g | Update path and clean-up: first start after the update builds the database from the stored `pl_*.m3u.gz` (no new download); old files deleted only after the database is verified; fallback to the old path on any failure; remove `rawChannels` full list and dead budget code; texts about memory reviewed (UI strings, maintainer decision); docs. | `PlaylistStore.kt`, `PlaylistCacheIO.kt`, `Dict*.kt` (only if the maintainer approves text changes), docs | f |

Each stage: own pull request into `dev`, CI green, device test steps in the stage section of this file, behaviour check, and
the speed table for the points it touches (Rule 0).

## Open questions (maintainer; all answered 2026-12-01)

1. Framework SQLite without Room: **yes** (no new dependency).
2. Live channels stay in memory, only movies and series page from the database: **yes**.
3. Drop `pl_*.m3u.gz` after the switch: **yes**, in T-108g, after the database path has been released once.
4. Language question at the first load: **optional, never forced by memory**.
5. Search (FTS4 or normalised column with `LIKE`): **decided in T-108a by measurement**. Result: neither on its own; recommended
   are packed search keys (see "T-108a results", R5). Needs the maintainer's confirmation.
6. Hidden switch in Diagnostics to turn the database on before T-108f: **yes**. It needs one new UI text in all 14 languages.
7. Which device is the slowest one available for the speed measurements (model, RAM)? **Answered 2026-12-01:** no real old device is available to the maintainer. Only an Android Studio virtual device is available, and its timings are not reliable (fast when started without Android Studio, laggy with it). Consequences:
   - The app **must work on old devices as well as possible**. This is a requirement (maintainer, 2026-12-01).
   - Speed targets are checked against a **low-end profile** (256 MB heap limit, minSdk 24) and by JVM measurements in T-108a. Emulator numbers are only an indication and are not used as proof.
   - Device speed checks stay open until the maintainer or a tester has a real old device. Each stage lists its device steps as usual.

## T-108a results (2026-12-01)

Maintainer instruction for this stage: **no app change**. The Diagnostics timing lines planned for T-108a were therefore not
added (see "Not done in T-108a"). Everything below was measured on the JVM and with Python's `sqlite3` in the cloud workspace,
not on a TV device. Host timings are an indication only; a TV stick is many times slower (factor **unknown**, no device).
Ratios between variants carry over better than absolute numbers.

### How it was measured

- `app/src/test/java/com/ipvio/stream/PlaylistMeasureTest.kt`: generated list (fixed seed), 6 % live, 14 % series, 80 % movies,
  Xtream-shaped addresses (`http://server:8080/movie/user/pass/<id>.mkv`), TMDB poster addresses, pooled categories, quality and
  language, 1–4 word titles with some non-ASCII words. Measures the heap of the `List<Item>` on the JVM and computes the size on
  Android's runtime with a memory model (header 8 bytes, references 4 bytes, alignment 8; strings with only ASCII characters
  1 byte per character on Android 8+, always 2 bytes on Android 7). Series episodes are **not** in this heap measurement.
  Run: `IPVIO_MEASURE=1 IPVIO_MEASURE_DUMP=<file>` (the small tests always run, the large one only with the variable).
- `.claude/scripts/t108a-db-measure.py`: builds the draft database from the written list with SQL that Android 7 understands,
  adds 1–4 seasons with 6–24 episodes per series (37 per series on average, 2.6 million episodes at 500,000 titles), and
  measures size and queries. Page size 4096, WAL, 2 MB page cache, indexes after the insert.
- Kotlin 2.0.21 compiler and JUnit 4.13.2 from the Gradle installation; `Item` taken from `Models.kt` into a stub (Models.kt
  needs other app classes). JDK 21; heap after `System.gc()`.

### R1 – Memory per title today (shown movies, series, live; without episodes)

| | Android 8 and later (model) | Android 7, minSdk 24 (model) | JVM measured (compact strings) | JVM measured (UTF-16, like Android 7) |
|---|---|---|---|---|
| `Item` in the list | 344 B | 501 B | 441 B | 605 B |
| plus cached `mk` (filled by sorting) | 399 B | 569 B | 512 B | 696 B |
| plus search key (`SearchIndex`) | about 44 B | about 60 B | 63 B | 73 B |

Same per-title values at 100,000 and 500,000 titles (the list grows linearly). Cross-check with the app's own measurement in
`LoadLogic.FACTOR` (283,000 titles, 230 MB list × 0.61 = about 496 B per title, with episodes): fits the model.

**Low-end profile (256 MB heap, minSdk 24), today:** the playlist may use 0.40 × 256 MB = 102 MB. At about 630 B per title
(Android 7, with `mk` and search key) that is **about 160,000 titles**; at about 440 B (Android 8+) about 230,000. A 500,000
title list needs about 315 MB (Android 7) or 220 MB (Android 8+) of heap: more than the whole heap. This confirms the analysis.

**Low-end profile, database path (proposal):** what stays in memory at 500,000 titles: live channels 30,000 × 569 B = 17 MB
(Android 7), packed search keys 9 MB (R5; 0 MB on the Java heap if memory-mapped), page cache (about 10 pages of 60 cards)
under 1 MB, Home id lists under 1 MB. **About 27 MB instead of about 315 MB.** At 800,000 titles about 43 MB.
Limit: live channels still grow with their number. A list with 200,000 live channels would need about 115 MB on Android 7,
so T-108d keeps a memory check for the live part.

### R2 – Database size on disk (500,000 titles; 100,000 gives the same per-title values)

| Variant | Size | Per title | Insert | Indexes |
|---|---|---|---|---|
| A: draft (address prefixes split, episodes as table rows) | 211 MB | 423 B | 4.7 s | 2.5 s |
| **B: prefixes split, episodes as one block per series** | **143 MB** | **286 B** | 4.3 s | 1.4 s |
| C: full addresses, episodes as block | 198 MB | 396 B | 4.3 s | 1.4 s |
| D: B plus FTS4 table | 152 MB | 304 B | 5.4 s | 1.4 s |
| E: B without episodes (titles only) | 93 MB | 185 B | 2.4 s | 1.4 s |

- Splitting address prefixes saves 28 % (B against C). Episodes as one block per series (encoded like `EpisodeTable`) saves 32 %
  against one row per episode (B against A). **Decision proposal: variant B.**
- Disk need: about 290 B per title with episodes. During a reload the old database stays in use until the new one is complete,
  so a reload needs about twice that free (about 290 MB at 500,000 titles). The free-space check (criterion 7) must use 2×.
- Today's disk use for comparison: the gzip copy is about 10 % of the list (about 80 B per title with the app's own numbers);
  the database is about 3.5 times larger. Dropping `.m3u.gz` (question 3) gives part of this back.

### R3 – Paging and lookups (variant B, 500,000 titles, host)

| Query | Time |
|---|---|
| First page (60 cards) of a category, index `(kind, grp, ord)` | 0.06 ms |
| Newest movies, page 1 | 0.06 ms |
| Newest movies after 100,000 titles: keyset with `added < ? OR (added = ? AND rowid < ?)` | 4.5 ms |
| same with `OFFSET 100000` | 2.8 ms |
| same with a precomputed unique rank column, `rank_new > ?` | **0.07 ms** (any depth) |
| `OFFSET 400000` on the rank column | 11.5 ms |
| 300 titles by id (favorites, history) | 1.2 ms |
| Counts per category, computed | 26 ms |
| All 30,000 live channels read (into memory) | 110–124 ms |

Findings:
- **Row values do not exist on Android 7** (see R4), and the `OR` form of keyset paging is not faster than `OFFSET`. Every sort
  order that is paged needs a **precomputed unique rank column** with its own index (design rule 4). Then a page takes the same
  time at any depth.
- Counts per category are precomputed into `meta` at load time (planned already; 26 ms on the host is too slow on a stick).
- Reading all live channels takes 110–124 ms on the host (Python, with conversion cost). On a stick this can be well over a second
  and would hurt S1. **Risk for T-108d:** measure there; fallback is a small binary snapshot of the live channels only (the
  existing `PlaylistCacheIO` format), read at start as today.

### R4 – SQLite on Android 7 (minSdk 24)

According to Android's documentation (**not checked on a device**), API 24 and 25 (also Fire OS 6) ship SQLite 3.9.2, API 26
3.18, API 28 3.22. Device makers can ship other versions. Rules for all stages, so the database works on the oldest devices:
- Not allowed: row values `(a, b) > (?, ?)` (3.15), UPSERT `ON CONFLICT DO UPDATE` (3.24), window functions (3.25), `RETURNING`
  (3.35), FTS5, JSON functions. Allowed: partial indexes, `WITHOUT ROWID`, WAL, FTS4, `ANALYZE`.
- FTS4 only with the default "simple" tokenizer on the folded `title_norm` (the "unicode61" tokenizer is **unverified** on
  Android builds).
- Android's `SQLiteDatabase` has no public API to add custom SQL functions, so the fuzzy search of `SearchIndex` (edit distance)
  cannot run inside SQLite.
- The measurement script uses only these features.

### R5 – Search (question 5)

Today's search (`SearchIndex.find`) finds a typed text **anywhere** in the folded title (`contains`), and with fewer than 3 hits
it adds titles with 1–2 typos (edit distance over all titles).

Two runs each, so the values are ranges (run-to-run noise about ±30 %):

| 500,000 titles, all hits | "night" | "amelie" | "the last" | no hit ("xqzv") |
|---|---|---|---|---|
| Today: `SearchIndex` in memory (JVM) | 11–13 ms | 11–13 ms | 10 ms | 62–69 ms (with typo pass) |
| SQL `title_norm LIKE '%…%'` | 56–65 ms | 59–69 ms | 51–60 ms | 41–48 ms |
| FTS4 word-prefix match | 4.9–5.6 ms | 4.9–5.6 ms | 1.6–1.9 ms | 0.02–0.03 ms |
| Packed search keys in memory (JVM) | 6.5–9.2 ms | 10.4–13.0 ms | 8.5–8.7 ms | 2.5–2.7 ms (without typo pass) |

- `LIKE` is about 5 times slower than today's search; on a weak stick this misses S4 (300 ms) with high probability.
- FTS4 is fast but finds only word beginnings: "man" no longer finds "Batman", so results differ from today (criterion 6).
  It also cannot do the typo pass. Disk +6 %.
- **Recommendation: packed search keys.** The folded titles of movies and series as one UTF-8 byte block plus 4 bytes per title
  (19 B per title measured, 9 MB at 500,000 titles, the same on Android 7 and 8+, against about 60 B per title today). Same
  results as today, including the typo pass, and about as fast as today. Written at load time as a file next to the database
  (new name, e.g. `pl_<key>.keys`) and read or memory-mapped when the search opens; memory-mapping keeps it off the Java heap
  (speed of memory-mapped reads on Android **unverified**, to measure in T-108c). This is a third option beyond the two in
  question 5, so it needs the maintainer's confirmation.

### R6 – Write speed (S7)

Variant B: 4.3 s insert plus 1.4 s indexes for 500,000 titles and 2.6 million episodes on the host. Not comparable with today's
parse time without a device. Precomputing rank columns adds about 2.6 s on the host per sort order (measured with a separate
`UPDATE`; writing the rank in the insert pass is cheaper and is the plan for T-108b). S7 stays open until a device measurement.

### Proposed final schema (to confirm before T-108b)

- `item`: as in the draft, plus one unique rank column per paged sort order (at least `rank_title`, `rank_new`, `rank_year`),
  `ord` per category, `merge_key` for one card per title across languages (T-099). Indexes: `id` (unique), `(kind, grp, ord)`,
  `(kind, lang)`, `(kind, rank_*)` per order, `tmdb` (partial, not null), `merge_key`.
- `episodes(series INTEGER PRIMARY KEY, pre INT, data BLOB)`: one compact block per series instead of one row per episode.
- `prefix`, `grp`, `meta` as in the draft; counts per category and language in `meta`.
- No FTS4 table; search through packed keys (R5).
- SQL limited to SQLite 3.9.2 (R4).

### Decisions after T-108a (2026-12-01)

The maintainer left these choices to the assistant ("you decide"). Decided as recommended:
1. **Schema:** the proposed final schema above is used in T-108b (episodes as one block per series, address prefixes split,
   rank columns per paged sort order, counts in `meta`, SQL limited to SQLite 3.9.2).
2. **Search:** packed search keys (R5), no FTS4 table, no `LIKE` search. Memory-mapping is measured in T-108c; if it is slow,
   the keys are read into one byte array (9 MB at 500,000 titles).
3. **Timing lines:** added as the first commit of T-108b (Diagnostics, numbers only, no addresses), on the old path first.
4. **Heap sizes of users:** optional; T-108b does not wait for them.

ADR 0007 is "Accepted" with these decisions.

### Not done in T-108a

- **Diagnostics timing lines** (S1–S10 on the old path): not added, because the maintainer asked for no app change in this
  stage. Without them and without a real old device there is no device baseline. Proposal: add the timing lines as the first
  commit of T-108b (small, numbers only, no addresses), so that testers with real devices can send them.
- **Device numbers S1–S10:** none (question 7). Emulator numbers are not used as proof.
- **Heap sizes of affected users:** the maintainer is asked for one or two Diagnostics lines "Memory budget … MB, heap … MB"
  from users who see the message.
- **ADR 0007** stays "Proposed" until the maintainer confirms the schema and R5.

## T-108b – storage layer (2026-12-01)

Goal: the database is written next to the old cache, with the final schema, without any change for users. Nothing reads it.
The maintainer left all technical choices to the assistant; each one is recorded here with its reason.

### Commits

1. Timing lines in Diagnostics on the old path (`SpeedLogic`, `SpeedLog`; lines listed in "How the speed is measured").
2. Storage layer: `CatalogLogic` (pure), `CatalogDb` (`SQLiteOpenHelper`, `CatalogSwitch`), `CatalogWriter`, parser hook,
   write call and clean-up in `PlaylistStore`.

### Decisions (assistant, maintainer left the choice; best balance of stability, speed, memory and risk)

| # | Decision | Reason |
|---|---|---|
| B1 | **Switch:** release builds never write the database. Only the test build (debug, own app id `com.ipvio.stream.test`, own data) writes `pl_<key>.db` while a playlist is parsed. `CatalogSwitch.READ` is `false`: nothing reads the file. Turned off in code with `WRITE_IN_TEST_BUILD = false`. | Users see nothing ("Interner Schalter aus"), but the writer can still be tested on a device. A hidden Diagnostics switch would need a new UI text in 14 languages (question 6); it comes with the reader. |
| B2 | **Fed by the parser:** `M3uParser.parseLines`/`parseStream` take an optional `sink`; every title that goes into the result is also handed to it, in the same order (series at the end). Default `null`: the parse result and the old path are unchanged. | The final load (T-108f) streams into the database instead of a list; the hook is the only parser change (task table). |
| B3 | **Same thread:** the writer works on the loading thread inside `buildOnce`, with no suspension point between the parse and `finish()`. | Android binds a transaction to its thread. |
| B4 | **Temporary file, no journal:** built in `pl_<key>.db.tmp` with `journal_mode=OFF` and `synchronous=OFF`, flushed (`fsync`), then renamed over `pl_<key>.db` in one step. The finished file has no journal and is never written again. | Fastest bulk write (design rule 5) and still safe: a crash, a cancel, a full disk or any error leaves the previous file (criterion 8). Replaces the "WAL while loading" idea: a throwaway file needs no journal, and a read-only file without WAL can be swapped without a stale `-wal` file. |
| B5 | **Item id index not unique.** | Found while measuring: the same address is often listed in several categories (same id), and `hashCode` ids can collide. A unique index would make the write fail. |
| B6 | **Rank columns** `rank_title`, `rank_new`, `rank_year` in `item` (movies and series; live channels have none). Rows are inserted with placeholder ranks of the same size; after the insert one sorted read per order and one update pass in rowid order write all three. Ranks are unique over the table, kinds stay together. | Measured on the host (300,000 titles): update pass 1.0 s, separate rank table 0.9 s, correlated update (T-108a) 2.6 s per order. Placeholders keep rows in place (file 4 % smaller, deep page 0.07 ms instead of 0.20 ms). Memory: 12 B per title while ranking (6 MB at 500,000). |
| B7 | **Rank meaning:** TITLE = lower-case title, ties in playlist order (same as "A–Z"); NEW = added date newest first, ties and undated in playlist order; YEAR = playlist year newest first, unknown last, ties in playlist order. Checked against the app's own sorts on the host (4,000 rows, mixed case, accents, missing years and dates): all three identical. | Same results as today (criterion 6). Known differences, for T-108e: (a) descending title pages reverse ties (today's descending sort keeps them in list order); (b) the year sort of Browse prefers the TMDB year, votes and score sorts use TMDB data: not in the database, T-108e decides; (c) a list without any added date is shown in reverse playlist order today: the reader pages `rank_new` backwards when `dated.*` in `meta` is 0. |
| B8 | **`merge_key`** = lower-case title + U+0001 + year (movies and series only) instead of `title_norm`. `CatalogLogic.mkOf` gives exactly `Item.mk`. | One column for T-099 (one card per title) and for the title order; search uses packed keys (R5), so `title_norm` is not needed. |
| B9 | **Episodes:** one block per series (`episodes(series, pre, data)`), format version 1: string table (labels, languages, unusual titles and qualities), then per episode season, number, flags, address end, quality code and all sources. `pre` = the address beginning most episodes share; others store their own. | Variant B of R2 (smallest). Keeps everything of an `Episode`, so T-108c can rebuild `EpisodeTable` exactly (round trip tested). |
| B10 | **Address prefixes:** up to 4,096 distinct beginnings (at least 10 characters, up to the last "/"); later ones are stored as full addresses. | Saves about 28 % (R2) and keeps the writer's memory small for M3U lists where every address has its own folder. |
| B11 | **Counts in `meta`:** `n.k<kind>`, `dated.k<kind>`, `n.k<kind>.<lang>`, `n.g<category>`, `dated.g<category>`; plus `schema`, `written`, `titles`, `episodes`, `groups`, `prefixes`, `hidden`, `lang.counts`, `lang.bytes`, `report`; `complete=1` is written last. | Design rule 4 (counts at load time, 26 ms on the host is too slow for a stick). A file without `complete` is never used. |
| B12 | **Indexes** (after the insert): `id`, `(kind, grp, ord)`, `(kind, lang)`, `(kind, rank_*)` per order (partial), `tmdb` (partial), `merge_key` (partial); then `ANALYZE`. Category pages sorted by rank use `(kind, grp, ord)` and sort the category; a `(kind, grp, rank_*)` index is added in T-108e only if a measurement asks for it (schema version 2 rebuilds the file). | Each extra index costs about 7.5 MB at 500,000 titles. |
| B13 | **Storage:** the writer starts only with at least 256 MB free and checks again every 5,000 titles; below that it stops and deletes its file. The file lives in the app's files as `pl_<key>.db` (counted in Settings > Memory > "Cache" > "Playlist cache"); removing a playlist deletes it; a stale `.tmp` is removed by the existing two-day clean-up. Not in the backup. | Debug-only stage: never fill a device. The real free-space check with the measured size comes in T-108f (criterion 7). |
| B14 | **Not in this stage:** packed search key file (T-108c, with its reader and the memory-mapping measurement), EPG addresses and catch-up info in `meta` (T-108d, live), writing all languages (T-108f: today the parse skips hidden languages, so the file holds what is shown), language per category. | One task, one problem; each needs its reader to be tested. |
| B15 | **Timing lines:** S1 counts from the start of the app process to the first frame after the first titles; S7 "list read and parsed" leaves out the time spent writing the database, which has its own line "database written" (insert plus ranks, indexes, meta). | The old-path numbers stay comparable in both builds. |

### Low-end profile check (256 MB heap, minSdk 24)

- Release build: the only added work is one `null` check per title and a few clock reads. No extra memory.
- Test build while writing: prefix table at most 4,096 short strings (under 1 MB), category map, one series' episode block at a
  time, 12 B per title for the ranks at the end (6 MB at 500,000 titles, while the old list is still in memory). SQLite's own
  memory (page cache about 2 MB, sorting for indexes) is native, not Java heap; how Android stores SQLite's temporary sort data
  is **unverified** (device step 6).
- SQL: only features of SQLite 3.9.2. Checked by `CatalogLogicTest` (no UPSERT, window functions, `RETURNING`, FTS5, JSON, row
  values) and by reading the SQLite 3.9.1 source (`instr`, `char`, `substr`, partial indexes exist). The statements were run
  with the host's SQLite (3.53); running them in a real SQLite 3.9 was not possible here.

### Host measurement (indication only, no device)

Python driving SQLite, 300,000 titles, rank columns in `item` with placeholders: insert 3.3 s, three sorted reads 1.0 s, rank update pass 1.0 s,
indexes 1.8 s, 266 B per title without episodes. A stick is many times slower (factor unknown). The device numbers come from the
"Speed S7" and "Database test write" lines.

### Speed table (Rule 0)

| Point | Old path | New path | Note |
|---|---|---|---|
| S7 parse | not measured (no device) | unchanged in release (writer off) | test build: "list read and parsed" excludes the write time |
| Others | not touched | not touched | nothing reads the database |

### T-108b device test steps

Release build (what users get):
1. Start the app with a playlist. Settings > Diagnostics > Log: one line "Speed S1: app start to first titles … ms, … titles".
2. Open Movies, open a category: "Speed S2: category list filtered and sorted … ms". Change the sort: one more line.
3. Search for a word: "Speed S4: search index built …" (first search only) and "Speed S4: search … ms, … hits". The search text
   must not appear anywhere in the log.
4. Reload the playlist: "Speed S7: list read and parsed …" and "Speed S7: stored list written …". There must be **no** line
   starting with "Database test write".
5. Change the language choice in Settings: "Speed S8: language choice applied …".

Test build (debug, app "IPVIO Stream" with the id `com.ipvio.stream.test`):
6. Load or reload a playlist (a large one if possible). The log shows "Speed S7: database written … ms" and
   "Database test write: N titles, N episodes, N MB, insert … ms, ranks … ms, indexes … ms". The app must not close and the
   playlist must look exactly as before. Note the numbers and the size.
7. Settings > Memory > "Cache": "Playlist cache" is larger by about the database size.
8. Start a reload and press cancel during "reading titles": no "Database test write" line; the playlist stays as it was.
9. Remove the playlist (Settings > Playlists): "Playlist cache" goes down by the database size.
10. Optional with a computer (adb): `adb shell run-as com.ipvio.stream.test ls -l files/` shows `pl_<number>.db` and no
    `.db.tmp`, `-journal` or `-wal` file after a finished load.

Each step: **not device tested.**

## T-108c – read API (2026-12-01)

Goal: the queries the screens will need, the packed search keys (R5) and a Diagnostics line with size and rows, without any
change for users. `CatalogSwitch.READ` stays `false`: no screen reads the database. Only the test build (the only build that
writes it) reads it, in the background, for Diagnostics lines. The maintainer left all technical choices to the assistant;
each one is recorded here with its reason.

### What was added

- `CatalogLogic` (pure, JVM tests): `Row`, `rowFor` (writer side) and `toItem` (reader side, its inverse), page SQL per sort
  order with keyset paging, `Page`, position maths (`keyBefore`, `indexOfKey`, `rankBase`, `pageOf`, `window`), id chunks
  and result order, language versions (`mergeKeyOfMk`, `firstPerLang`), episodes back into `EpisodeTable` (`episodeTable`),
  counts from `meta` (`MetaCounts`), the Diagnostics line (`sizeLine`).
- `Catalog` (Android): one read-only connection per database file, opened on first use and closed when the file is replaced
  or deleted (`drop`). Queries: `categories(kind)`, `count`, `page` (category or whole kind; provider, A–Z, newest, year;
  both directions), `pageAt` (page at a display position), `byId` (optionally with episodes), `byIds`, `byRowids`,
  `versions(mk)`, `episodes(id)`, `search(q)`, `rowCount()`. `CatalogProbe` (test build): read test after a load.
- `SearchKeysLogic` (pure, JVM tests): writer, file format, reader (memory-mapped or arrays), search with the same results as
  `SearchIndex.find` for movies and series, typo pass included.
- `CatalogWriter`: writes `pl_<key>.keys` with the database (stamp in `meta` `keys`); `PlaylistStore`: deletes the key file with
  the playlist, starts the Diagnostics lines (test build only).

### Decisions (assistant, maintainer left the choice; best balance of stability, speed, memory and risk)

| # | Decision | Reason |
|---|---|---|
| C1 | **Read API split:** SQL texts, row conversion and paging maths in `CatalogLogic` (pure); cursors, the connection and threads in `Catalog`. The writer now builds its row with `CatalogLogic.rowFor`, the reader turns it back with `toItem`. | Writer and reader share one tested encoding; a round-trip test proves that a stored title gives the same `Item` (same id, so favorites, history and resume positions match) and the same `Item.mk`. |
| C2 | **Number arguments are cast:** every number in a page query is `CAST(? AS INTEGER)`. | **Found on the host before any device run:** Android's `rawQuery` binds every argument as text. A plain column converts the text (affinity), but `+kind = ?` and `+rank_title > ?` (used to steer the index choice) compare an integer with a text and matched nothing: those pages were empty. With the cast all 32 page variants return exactly the expected order (see "Host check"). A test forbids a bare `?` next to a `+column`. |
| C3 | **Packed search keys memory-mapped:** the key file is mapped, and the search copies 64 KB pieces into one reused array and scans that (the inner loop never calls the mapped buffer per byte). If mapping fails, the keys are read into arrays. Switch: `Catalog.MAPPED_KEYS`. | Host, 500,000 titles: the same speed as arrays (table below), 0.13 MB Java heap instead of 10.9 MB, opening in 0.1 ms instead of 19 ms. Per-byte access to a mapped buffer is slow on older Android runtimes (**unverified** on a device), the piece copy avoids it. The device line "Search keys test" compares both; if mapped is more than 20 % slower there, `MAPPED_KEYS` is set to false. |
| C4 | **Key file:** `pl_<key>.keys` next to the database, written while the database is written. Keys of movies and series go to two temporary part files (`.keys.tmp.1.tmp`, `.keys.tmp.2.tmp`), so the writer keeps only 4 bytes per title in memory. Layout: header with a stamp, then per kind row numbers, key starts and the UTF-8 keys. The same stamp is stored in `meta` (`keys`); the key file is renamed into place after the database, and a file with another stamp is ignored. | A crash between the two renames leaves an old key file that is never used with the new database. New file name only, nothing renamed (protected areas). The files start with `pl_` and end in `.tmp` while unfinished, so the existing "Playlist cache" size and the two-day clean-up cover them. |
| C5 | **Positions without counting:** `ord` is 1 … n inside a category and the ranks of a kind are `base … base + n − 1` (movies first, series after them). For a category in provider order and a whole kind in a rank order, the page at any position is one keyset query, and the position of a title follows from its key. A whole kind in provider order and a category in a rank order page forward from a key (their keys have gaps). | Restoring the remembered title (B-001, B-002) and jumping in a long grid without `OFFSET` (design rule 2). |
| C6 | **Category in a rank order:** no new index in this stage. The query uses `(kind, grp, ord)` and sorts the category. | Host: small categories under 0.1 ms; an 85,000-title category 19–52 ms per page (temporary sort). On a stick this can miss S2 (150 ms). The test build's read test reports "category A-Z" for the largest movie category on the device. Rule for T-108e: above 100 ms there, add `(kind, grp, rank_*)` indexes (schema version 2, the file is rebuilt; about 7.5 MB per index at 500,000 titles). |
| C7 | **Id lookups:** `byId`/`byIds` return the first row of an id in playlist order (the same address can be in several categories), in the order the ids were asked, in chunks of 500 (SQLite 3.9.2 allows 999 arguments). | Same as `firstOrNull { it.id == id }` on the list today. **Finding for T-108e:** `Boomer.kt` and `HomeScreen.kt` use `associateBy { it.id }` (the last row wins); each screen keeps its own rule when it moves. |
| C8 | **Language versions** by `merge_key` and kind, the first row per language in playlist order. | The same as `LangMergeLogic.versions`. Live channels have no versions stored. |
| C9 | **Episodes** are never read by a page (design rule 6); `byId(id, withEpisodes = true)` and `episodes(id)` read the block and return an `EpisodeTable`. | **Finding for T-108e:** cards show the season count (`seasonCount`), which needs the block; series pages either read the blocks of the page (one query) or a season count column is added. |
| C10 | **Diagnostics line** through `Diag.note` (Settings > Diagnostics > Log), English, numbers only, test build only: "Database: … MB, search keys … MB, N rows (live, movies, series), N episodes, N categories, counted in N ms" once per app start and after every load; after a load also "Database read test: …" and "Search keys test: …" with timings. Runs on the background dispatcher (`BgWork.io`). `rows` is counted in the file and compared with `meta` ("expected N" when they differ). | No new UI text (no translation), no address, title, category name or user search. The read test gives device numbers for the new path before any screen uses it (Rule 0). |
| C11 | **Main thread:** every read checks the thread; the test build stops with an error, a release build writes one Diagnostics line and goes on. One connection per file with a read/write lock, so `drop` never closes a connection during a query. | Design rules 1 and 9. A non-WAL Android database has one connection anyway. |
| C12 | **Not in this stage:** filters (hidden languages, parental control, broken titles, ignored and private categories) as `WHERE` conditions, Home rows (newest, TMDB ids, genres), TMDB id lookups, live channels. | The file holds only the shown languages today (B14); the filters differ per screen and are tested with the screen in T-108e; live channels are T-108d. |

### Measurements (host, indication only; a stick is many times slower, factor unknown)

Packed search keys, generated list of T-108a, 500,000 titles (469,768 movies and series), two runs, median of 5 per value:

| | Value |
|---|---|
| Key file | 10.9 MB, 23 bytes per title, written in 0.5 s |
| Open: arrays / mapped | 18.6–18.7 ms / 0.07–0.12 ms |
| Java heap: arrays / mapped | 10.9 MB / 0.13 MB |

| Search (µs) | `SearchIndex` today | arrays | mapped, 64 KB pieces (C3) | mapped, per byte (exact pass only) |
|---|---|---|---|---|
| "night" (23,000 hits) | 28,400–31,300 | 10,400–11,800 | 13,600–23,000 | 11,000–11,900 |
| "amelie" (23,000 hits) | 13,700–29,200 | 12,900–13,300 | 13,900–14,100 | 14,800–15,700 |
| "the last" (283 hits) | 9,800–10,200 | 9,600–10,400 | 9,500–10,900 | 12,000–12,100 |
| "e" (326,000 hits) | 32,300–34,300 | 11,400–11,800 | 13,100–13,200 | 19,800–20,700 |
| "xqzv" (no hit, typo pass) | 115,800–122,400 | 122,900–125,500 | 99,900–148,700 | not comparable |

The hits are identical to `SearchIndex.find` (checked in every run and in `SearchKeysLogicTest`). The typo pass costs the same
as today. On the JVM the per-byte access is fast because of the JIT; Android's runtime is the open point (device line).

Host check of the SQL (Python `sqlite3` 3.53, 200,000 rows, arguments bound as text like Android): all 32 page variants (4
orders × category/whole kind × 2 directions, movies and series) paged with the real statement texts give exactly the order of a
plain `ORDER BY`; plans: category provider order `item_kgo` (0.04–1.5 ms per page), whole kind `rowid` or `item_rt/rn/ry`
(0.3–3 ms), category in a rank order `item_kgo` plus a temporary sort (C6). Id, row number, version and episode lookups use
`item_id`, the row number, `item_mk` and the episode key. Running the statements in a real SQLite 3.9 was not possible here.

### Low-end profile check (256 MB heap, minSdk 24)

- Release build: no new work (the report returns at once; the writer is off; no file is read).
- Test build while reading: prefixes (at most 4,096 short strings, under 1 MB), categories (about 100 B each), counts per
  category as two int arrays, one page of 60 titles (about 35 KB). Search keys mapped: 0.13 MB heap (arrays fallback: about
  23 B per title, 11 MB at 500,000). SQLite's page cache is native memory. The read test runs at background priority.
- Writing: 4 bytes per title more for the key row numbers (2 MB at 500,000), key text goes straight to disk.
- SQL: only SQLite 3.9.2 features (`CatalogLogicTest` checks every statement, also no `OFFSET`); `CAST` exists in every version.

### Speed table (Rule 0)

| Point | Old path | New path | Note |
|---|---|---|---|
| All S1–S10 | not touched | not touched | no screen reads the database; release unchanged |
| S2, S4, S10 (preview) | – | test build: "Database read test", "Search keys test" | device numbers for T-108e; not used by a screen yet |

### T-108c device test steps

Release build (what users get):
1. Load or reload a playlist, open Movies, a category and search. Settings > Diagnostics > Log: **no** line starting with
   "Database" or "Search keys". Everything looks and works as before.

Test build (debug, app id `com.ipvio.stream.test`):
2. Reload a playlist (a large one if possible). After "Database test write: …" the log shows "Database: … MB, search keys … MB,
   N rows (live …, movies …, series …), … episodes, … categories, counted in … ms". N must equal the titles of "Database test
   write" and the line must **not** contain "expected".
3. A little later: "Database read test: first page … ms, category A-Z … ms, deep A-Z page … ms, newest … ms, … by id … ms,
   versions … ms, … episodes … ms" and "Search keys test: … titles, … MB, load arrays … ms, load mapped … ms; many hits (…)
   arrays … ms, mapped … ms; no hit arrays … ms, mapped … ms". Please send both lines (they decide C3 and C6).
4. Close the app completely and start it again: one "Database: …" line (no read test). The app must not close.
5. Search, Movies and Series behave exactly as before (the screens still use the old path).
6. Remove the playlist (Settings > Playlists): "Playlist cache" in Settings > Memory goes down by the database and key size.
7. Optional with a computer (adb): `adb shell run-as com.ipvio.stream.test ls -l files/` shows `pl_<number>.db` and
   `pl_<number>.keys` after a finished load, and no `.keys.tmp` or `.tmp` part files.
8. Start a reload and cancel it during "reading titles": no new "Database: …" line from that load; the previous files stay.

Each step: **not device tested.**

## T-108d – live channels from the database (2026-12-01)

Goal: everything the live features need can come from the database, read in one query into the existing in-memory
`List<Item>` (ADR 0007, question 2: live channels stay in memory). EPG addresses and catch-up details are stored in `meta`
(B14). A memory check for the live part (R1) and device numbers for the start (R3). `CatalogSwitch.READ` stays `false`: the
release app neither writes nor reads the database; Live TV, EPG matching, zapping, the player guide, Sports Hub, live stills
and Live TV genres still use today's list unchanged. The maintainer left all technical choices to the assistant; each one is
recorded here with its reason.

### What was added

- `CatalogLiveLogic` (pure, new file, JVM tests `CatalogLiveLogicTest`): live range (`Range`), EPG and catch-up encoding for
  `meta`, the live query, the memory check, the comparison with the in-memory list, the Diagnostics line.
- `CatalogWriter`: writes `live.first`, `live.last`, `epg` and the catch-up rows `cu.0000` … into `meta`; `finish` takes the EPG
  addresses the playlist is shown with.
- `Catalog.live(hidden)`: all live channels in playlist order plus EPG addresses and catch-up details (`LiveSet`), or null
  (other language choice, memory check, heap tight). `CatalogProbe.live`: device timing and comparison (test build).
- `CatalogLogic.META_SQL` leaves out the catch-up rows (read only by the live read).
- `PlaylistStore.buildOnce` (test build only, inside `if (cw != null)`): passes the EPG addresses to the writer and the live
  channels of the parsed list to the probe.

### Decisions (assistant, maintainer left the choice; best balance of stability, speed, memory and risk)

| # | Decision | Reason |
|---|---|---|
| D1 | **Live query:** rowid order (= the order the parser handed the channels over = the order of the in-memory list). The writer records the first and last live rowid; when the live rows lie close together (span at most 4 × count, typical for Xtream: live first) one rowid range scan with `+kind` reads them without a sort; otherwise (M3U lists that mix live and films, or an older test file without the range) the `(kind, …)` index and a sort by rowid. | Host, 500,000 rows, 30,000 live: range 50 ms, index 73 ms (live first); mixed list: range 76 ms (whole table), index 100 ms. On a stick a whole-table scan reads the full file (about 145 MB at 500,000 titles) from flash, so the range is used only when it is short. Same order as today, so channel numbers, zapping and the guide see the same list. |
| D2 | **EPG addresses** in `meta` `epg`, in order: the list `epgFor(url, list addresses)` gives, the same that `pl_<key>.bin` stores after a load. | B14. Small (a few addresses). The value can contain a login (Xtream `xmltv.php`); it stays in the app's private files like the `.bin` today and is never written to a log or a Diagnostics line. |
| D3 | **Catch-up details** in `meta` rows `cu.0000`, `cu.0001`, … of at most 100,000 characters, one channel never split; left out of the `meta` read at every open. The `.cu` file (`Catchup.saveParsed`) stays unchanged and is still what `Catchup` reads. | B14 asks for `meta`. One value for 30,000 channels with templates can be several MB, and Android's cursor window is 2 MB per row: a single value could not be read back. Rows keep the open fast. |
| D4 | **Memory check (R1):** 600 B per live channel (Android 7 measurement 569 B, rounded up). Read only when the channels need at most a quarter of the heap and at most half of the free heap; while reading, every 5,000 rows, stop when less than 24 MB is free. Otherwise `null`: the caller keeps the old path. | Low-end profile (256 MB heap): up to about 111,000 live channels (64 MB). A list with more needs a decision in T-108f (live-only language choice or the snapshot of D7); until T-108g the old path is always there as the fallback. |
| D5 | **Check in the test build:** after every load the channels read from the database are compared with the parsed list (every field, same order), plus EPG addresses and catch-up details; the line says "same as list: yes" or the first differing position. Once per app start only the read time. | Proves on a device that the database gives exactly today's list before anything uses it. Numbers only. |
| D6 | **Start wiring in T-108f, not now.** `Catalog.live(hidden)` is the ready entry point; nothing calls it outside the test probe. | Until T-108e/f movies and series still come from `pl_<key>.bin`, which also holds the live channels. Reading the live channels from the database at start as well would be a second read on top of the `.bin`: slower S1, against Rule 0, with no gain. T-108f stops writing the `.bin` and then starts from the live read plus the small Home lists (design rule 8). |
| D7 | **Fallback for R3 (fixed now, built only if needed):** if the device line "Database live test" at start shows more than 300 ms, or more than 10 ms per 1,000 channels, T-108f adds a live-only snapshot in the existing `PlaylistCacheIO` format (new file name `pl_<key>.live`, nothing renamed), written with the database and read at start as today; the database stays the source. | A sequential binary read is the fastest start known in this app; the database read cost is unknown on a stick (host numbers include Python's conversion). Deciding by a measured line keeps the code small if the database is fast enough. |
| D8 | **No schema version change:** only new `meta` keys. An older test file without them uses the index path and reads no EPG addresses or catch-up details until the next load. | The file is a cache; no rebuild needed for the test build. |

### Low-end profile check (256 MB heap, minSdk 24)

- Release build: no added work (the probe and the reference list exist only inside `if (cw != null)`, test build).
- Test build: the reference list holds only references (4 B per channel). The probe reads a second copy of the live channels
  for a moment (30,000 channels: about 18 MB), only after the memory check of D4 (at most half of the free heap); then it is
  dropped. The catch-up rows are read once per probe.
- SQL: `rowid BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)`, `+kind`, `ORDER BY rowid`, `substr`: all in SQLite 3.9.2
  (R4); every number argument cast (C2, test). Run on the host's SQLite 3.53; a real SQLite 3.9 was not available here.
- Main thread: every read goes through `Catalog.query` (thread check, C11); the probe runs on `BgWork.io`.

### Speed table (Rule 0)

| Point | Old path | New path | Note |
|---|---|---|---|
| S1, S9 | not touched | not touched | release unchanged; live channels still from the `.bin` |
| S1 (preview) | – | test build: "Database live test" once per start, in the background | decides D7 |

### T-108d device test steps

Release build (what users get):
1. Load or reload a playlist, open Live TV, zap up and down, open the player guide, Sports Hub and a channel with archive
   (catch-up). Settings > Diagnostics > Log: **no** line starting with "Database". Everything works as before.

Test build (debug, app id `com.ipvio.stream.test`):
2. Reload a playlist with live channels (a large one if possible). After "Database read test: …" the log shows
   "Database live test: N channels in … ms (… ms per 1,000, range or index), same as list: yes, EPG addresses … (same),
   catch-up … (same), about … MB, fits: yes". N must equal "live …" of the "Database: …" line. Please send this line;
   "same as list: no" or "(differ)" is an error.
3. Close the app completely and start it again: one "Database live test: …" line without "same as list". Please send it
   (it decides D7: above 300 ms or 10 ms per 1,000 channels the live snapshot is built in T-108f).
4. Live TV, EPG, zapping, the player guide, Sports Hub, live stills, Live TV genres and catch-up work exactly as before.
5. Optional, a very large live list (over 100,000 channels): the line says "not read (memory check …)" and the app does not
   close.

Each step: **not device tested.**

## T-108e – Browse from the database (first part, 2026-12-01)

Goal (this part only): the Browse view pages from the database in the test build: a provider category and a whole kind ("All
movies", "Newly added"), the sorts the database can give, read ahead, a page cache, the remembered title kept. Release builds
neither write nor read the database (`CatalogSwitch.READ` stays false). The other screens of T-108e (Categories, Home rows,
Search, Detail sources and language versions, remaining readers) follow in their own parts. The maintainer left all technical
choices to the assistant; each one is recorded here with its reason.

### What was added

- `BrowseDbLogic` (pure, new file, JVM tests `BrowseDbLogicTest`): id query, selection (duplicates, one card per title across
  languages, sort), writer passes for the new columns, pages to read ahead and to drop, old-path reasons, Diagnostics lines.
- Schema 2 (`CatalogLogic`): columns `tgrp`, `mkid`, `lid`, `dup`; `item_kgo` covers them; `CatalogWriter` fills them in the
  rank step and stores the language numbers in `meta` (`lids`).
- `Catalog`: `browseIds`, `category(kind, name)`, `cards` (a page with episodes), `idsOf` (test build check).
- `BrowseDb.kt` (Android, new file): `BrowseDbReq`, `BrowsePaged` (a `List<Item>` with a page cache), `BrowseDb.open`.
- `BrowseScreen`: database list when possible, read ahead on every focus step, skeleton cards for pages not read yet, back to
  the old path when a page fails. `BrowseReq.db` is set by `MainActivity` (provider category) and `HomeScreen` ("All",
  "Newly added"); the Category pill keeps it. `CatalogSwitch.browse`, `PlaylistStore.hiddenNow`, `PlaylistStore.sublistOn`.

### Decisions (assistant, maintainer left the choice; best balance of stability, speed, memory and risk)

| # | Decision | Reason |
|---|---|---|
| E1 | **Switch:** `CatalogSwitch.browse` = test build and `BROWSE_IN_TEST_BUILD` (true). Release never reads the database. | "Interner Schalter": users see no change; the test build shows the new path on a device. |
| E2 | **Ids first, cards by page:** one query per opened list and sort reads only numbers (row number, title group, newest rank, merge group, language number, duplicate flag) for the whole list; the cards are read 60 at a time by row number. | Exact count ("N Titel"), exact positions (remembered title, focus counter) and every sort from one read, without `OFFSET` (rule 2). Memory: about 21 B per title while selecting, then 4 B per title (400,000 movies: 8 MB for a moment, then 1.6 MB) instead of about 450 B per `Item`. |
| E3 | **Schema 2:** `tgrp` (same number for the same lower-case title, in title order), `mkid` (same number for the same kind and `merge_key`), `lid` (language number, list in `meta` `lids`), `dup` (1 = a movie whose title and language already appeared earlier in the playlist). `item_kgo` becomes `(kind, grp, ord, tgrp, rank_new, mkid, lid, dup)`, so the id read never touches the table; it is forced with `INDEXED BY`. The writer computes the columns after the insert with two sorted reads (title pass, merge pass) and writes them in the existing rank update pass. | `dup` is not local to a category (today `firstPerKey` runs over all movies before the categories are formed), so it must be known per row; strings (`merge_key`, title) are never read on the Browse path. Old test files (schema 1) are ignored and rebuilt at the next load (cache, D8 rule). Host, 500,000 rows: title pass 0.7 s, merge pass 0.8 s, longer update 1.9 s, file 111 MB; writer memory +13 B per title (6.5 MB at 500,000, test build). |
| E4 | **Category A–Z (finding of C6):** no extra `(kind, grp, rank_*)` indexes. The category is read once per open from the covering index and sorted in memory (packed `long` keys), not once per page. | Host: 81,000-title category 56–63 ms including the Python fetch (old per-page temporary sort: 19–52 ms per page). Rule kept: if the device line "Speed S2: database list … (category …)" shows more than 100 ms for the ids, the next part adds indexes. |
| E5 | **Orders from the database:** "Newly added", "A–Z", "Z–A", "Playlist". "Popularity", both rating sorts and both year sorts use TMDB data (`MetaRepo`, also the TMDB year first) that is not in the database: old path. | Same results as today (criterion 6). T-108f must solve them before the in-memory list goes (open point). |
| E6 | **Same list as today:** movies drop `dup`; then one card per title across languages with the app language first, otherwise the language of the version first in playlist order (lowest row number) – exactly `LangMergeLogic.merge` over the same scope (the category, or the whole kind); Z–A keeps ties in playlist order via `tgrp` (fixes B7 (a)); "Newly added" without any dated title in the list is reverse playlist order (B7 (c)). | Proven on generated lists against the real old-path functions (`BrowseDbLogicTest`, whole kind and every category, all four orders). |
| E7 | **Old path kept (first part):** rating, year, genre, country or language filter; a source filter or several playlists shown; a sublist; a portal with categories loaded on demand; parental control hiding adult titles; hidden broken titles; ignored categories; private categories for a whole kind; genre, Top, history, search and imported lists (no `BrowseReq.db`); another language choice than the database's; a missing category. The test build writes "Browse database: old path (reason)". | These filters need title text, ids or TMDB data per title; doing them as `WHERE` conditions is the next part (the finding "filters as WHERE" stays open for them). Defaults (no filter) use the database. |
| E8 | **Cards equal the old cards:** a page reads its rows and the episode blocks of its series in one more query (`episodesInSql`), so series cards show "N seasons · M episodes" and the detail page has the episodes. | Finding of C9; no extra column needed. Episode tables are compact (about 20 B per episode). |
| E9 | **Check before showing (test build):** the database list is compared with the old path's list (all ids up to 50,000 titles, otherwise the count and the first 2,000); any difference keeps the old list and writes the position. | A difference never reaches the screen, and the line tells where the two paths differ. Costs time only in the test build (not counted in the speed line). |
| E10 | **Read ahead and cache:** pages of 60; on every focus step the page of the focus, the one before and the next two are read (at least 120 cards ahead); at most 12 pages are kept, the farthest dropped first. The pages around the remembered position are read before the list is shown, so the first screen has no placeholder and the remembered title gets the focus. The list object with its pages is kept for the return from the detail page (S6). A card not read yet is a focusable skeleton of the same size, so held keys keep moving. | Design rules 3 and 7. Cache at most 720 cards (well under 1 MB without episodes). |
| E11 | **Threads:** the id read, the selection and the first pages run on `Dispatchers.Default` (Catalog checks the thread, C11); later pages on `BgWork.io`; only the cache update runs on the main thread. A page that fails (playlist reloaded meanwhile, connection closed) switches the view back to the old path. | Design rule 1; no crash when the file is replaced. |
| E12 | **Whole kind, very large lists (Rule 0 risk):** the id read of a whole kind reads every movie's numbers (host, 400,000 movies: 50 ms in SQLite, 258 ms with the Python fetch). If the device line is slower than the old path's "Speed S2: category list filtered and sorted" for the same list, the next part stores the finished orders per kind at load time (design rule 4). | No device numbers yet; the rule decides by measurement, like D7. |

### Low-end profile check (256 MB heap, minSdk 24)

- Release build: no added work (`CatalogSwitch.browse` is false; `BrowseReq.db` is only a small object).
- Test build, Browse: id read about 21 B per title for a moment (whole kind with 400,000 movies: 8.4 MB, then 1.6 MB kept),
  at most 12 pages of cards. The old list still exists in this stage (it goes in T-108f), and the check computes the old list
  once more (test build only).
- Test build, writer: +13 B per title for the new columns (6.5 MB at 500,000), plus a small language map.
- SQL: `INDEXED BY`, `IN (…)`, `substr`, `instr`, `char` exist in SQLite 3.9.2; every number argument is `CAST(? AS INTEGER)`
  (test). Run on the host's SQLite 3.53 (plan: "COVERING INDEX item_kgo"); a real SQLite 3.9 was not available.

### Speed table (Rule 0)

| Point | Old path | New path | Note |
|---|---|---|---|
| S2 | "Speed S2: category list filtered and sorted" (release and test build) | test build: "Speed S2: database list N ms, M titles (category or whole kind, ids N ms for N rows, first page N ms)" | no device numbers; E4 and E12 decide by these lines |
| S3, S6 | not measured | read ahead and page cache (E10) | device test steps 4 and 5 |
| Others | not touched | not touched | release unchanged |

### T-108e device test steps

Release build (what users get):
1. Movies > Categories, open a category, change the sort, open a title and go back; "All movies" from the top of Movies. Settings >
   Diagnostics > Log: **no** line starting with "Browse database" or "Speed S2: database". Everything looks and works as before.

Test build (debug, app id `com.ipvio.stream.test`):
2. Reload the playlist once (the database must be rebuilt in schema 2; before the reload the log shows "Browse database: old path
   (no database)").
3. Movies > Categories, open a large category (sort "Newly added"). The log shows "Speed S2: database list … ms, … titles
   (category, ids … ms …, first page … ms)" and "Browse database check: … same as list: yes". Count and order look exactly as
   before. Please send both lines (they decide E4).
4. Hold Down in the grid for a few seconds: no grey placeholder cards at normal key repeat; the focus keeps moving.
5. Open a title in the middle of the list, go back: the same title has the focus at once (S6). Repeat in the cinema view
   (Browse > View > "Cinema").
6. Change the sort to "A–Z", "Z–A" and "Playlist": each time a new "Speed S2: database list …" and "… same as list: yes".
   "Popularity" or "Rating: best first": "Browse database: old path (sort)".
7. Series > Categories, open a category: series cards show seasons and episodes; open a series: episodes are there.
8. Movies > "All movies" with a large list: send the "Speed S2: database list … (whole kind …)" line and, from the release build or
   with the sort "Popularity" in the test build, the old line "Speed S2: category list filtered and sorted …" (they decide E12).
9. Turn on a filter (Rating "≥ 7"): "Browse database: old path (filter)", the list is as before.
10. Optional: while a category is open in the test build, reload the playlist from another screen and come back: the list is
    shown again (old path after "Browse database page not read: …"), the app does not close.

Each step: **not device tested.**

## T-108e (rest), T-108f, T-108g – database mode, its screens, update path (2026-12-01, one run)

Maintainer order (2026-12-01, evening; no questions possible, the assistant decides for the best balance and records every
decision): rest of T-108e, then T-108f and T-108g on this branch; no merge, no pull request. The clean-up of old files is built
but stays **off** until a version was released once. All three stages are in one commit series on the branch; their
decisions, checks and device steps are below, one part per stage.

### The central decision (applies to all three stages)

| # | Decision | Reason |
|---|---|---|
| F1 | **Two modes.** *Memory mode*: the shown languages fit the memory budget ([`LoadLogic.budget`]) → today's path, unchanged (`pl_<key>.bin`, `List<Item>`, every screen as before, no database written in release). *Database mode*: they do not fit (the case that asked for languages or ended with "too big") → all titles go into `pl_<key>.db`; memory keeps a **window** (F4). The memory budget is no longer a refusal, only the point where the mode changes. | Rule 0 and "same results as the old path" can only be guaranteed where the old path runs: in the memory mode it **is** the old path. Where the old path fails (lists too big), the database mode replaces a failure, so no screen can get slower or worse than today. 54 files read the in-memory list (Analysis); converting all of them at once without a device test would risk regressions for every user, not only for those with very large lists. |
| F2 | **Switch on by default** (`CatalogSwitch.DB_MODE = true`); `false` gives the old path everywhere (language question, old message). **Test build:** database mode for every playlist (`FORCE_DB_IN_TEST_BUILD = true`), so the maintainer can test the new path with any list. | Maintainer order: switch on by default. Forcing it in the test build makes the new path testable without a huge list; release users with lists that fit see no change. |

### T-108e (rest) – screens in the database mode

What reads the database (only while `PlaylistStore.dbKey` is set, i.e. one playlist shown on its own in the database mode):

| # | Decision | Reason |
|---|---|---|
| E13 | **Browse** (provider category, "All", "Newly added") always reads the database in the database mode; only several playlists, a source filter, a sublist or a portal with categories loaded on demand keep the window ([`BrowseDbLogic.dbModeReason`]). No E9 comparison in this mode (the window is not the whole list). | The database is the only complete source in this mode. The test build's memory-mode comparison (E9) stays for `FORCE_DB_IN_TEST_BUILD = false`. |
| E14 | **Filters as a pass, E7 and E5 solved:** rating, year, genre, country, parental control, broken titles, ignored categories, private categories (whole kind) and the sorts "Popularity", both rating sorts and both year sorts are done in **one pass** over the cards of the selected rows (500 per query, no episodes): the same filter lambda as the old path (`keepOf`, shared code) plus the filters `PlaylistStore.channels` applies (`shownFilter`); keeps only row numbers and one `double` key per title, then a stable sort ([`BrowseDbLogic.sortByKeys`] = `sortedBy`/`sortedByDescending`). | A `WHERE` condition cannot express TMDB data (in `MetaRepo`, not in the database) or the parental and ignore patterns (regex over title and category). The pass gives exactly the old filter and sort on the whole list, with memory of 12 B per title. Cost: one read of the list's rows (seconds for a whole kind of 400,000 on a stick, **unverified**); only when a filter or TMDB sort is chosen. |
| E15 | **Language filter:** the language is put first in the preferred languages of the selection (one card per title, `select`), then only rows of that language number are kept ([`onlyLang`]). | Same as `inLanguage` + `i.lang == lang` of the old path, without reading titles. |
| E16 | **(Counts and preview refined by E29, 2026-12-02.)** **Categories page:** provider categories of the database in provider order and the user's order (`catOrder`, as `providerGroups`), without ignored and (with parental control) adult categories; each has its window titles or one placeholder ([`CatPlaceholder`], never shown as a card); the count is the database's number of entries; the preview of the selected category (list view) is its last 40 entries newest first, read from the database ([`dbPreview`]). Auto-genres use the window. | Every category must be reachable, with its real size. **Known difference:** the count is entries, not cards after "one card per title" and duplicate removal (counting those for every category would read every row). |
| E17 | **Detail page:** movie sources and language versions from every entry of the title in the database ([`Catalog.sameTitle`], [`MovieSourcesLogic.fromRows`] = the same order as `Sources.withLanguages`, proven by a test); kept per title for Play, which runs on the main thread. Series language versions from [`Catalog.versions`] ([`LangVersions.loadDb`]). | S10; the window does not hold every version. |
| E18 | **Search:** movies and series from the packed search keys of the database (same hits as `SearchIndex.find`, T-108c), at most 2,000 per kind read as cards ([`SearchDb`]); live channels keep the in-memory index. Private categories, parental control, broken titles and ignored categories filtered as before. | R5. The cap keeps a one-letter search from reading most of the list; the result rows show far fewer anyway. |
| E19 | **(Partly replaced by E22–E26, 2026-12-02.)** **Home rows, genres, Top lists, "Because you watched", trending, Billboard:** from the window. The "Newly added" rows equal the whole list's (the window keeps the newest per kind, test `datedWindowGivesTheSameNewestRowAsTheWholeList`); favorites, My list, history and resume rows are complete (F4). Top lists and genres are computed over the window (the newest titles). | Building them from the database would need TMDB data for every title (the genre detection works on the list in memory). Documented limit of the database mode; in the memory mode unchanged. |
| E20 | **(Partly replaced by E24, E27, E28, 2026-12-02.)** **Remaining readers:** `ListImportApply` matches against the whole database in parts ([`ListImportLogic.matchChunks`], same result as the whole-list match, test) in the background. `Boomer`, `PrivateCats` (ids for history), `TraktSync`, `RemoteHub`, `RemoteMore`, `DoneListLogic`, `CreditsLogic`/`LibMatch`, `MultiLogic` and `SportWatch` work on the window (live channels complete). | Live features (Boomer, SportWatch, remote live lists) are complete because every live channel is in memory. Trakt and person pages match only titles in memory: documented limit (a Trakt title outside the window is found once it was opened, or at the next load if it is in the history). `MultiLogic`: several shown playlists never use the database mode (F7). |
| E21 | **E12 (whole-kind speed rule) closed:** in release the database is read only in the database mode, where the old path does not exist (it failed); in the memory mode Browse stays on the old path. | Rule 0 cannot be broken by a path that only replaces a failure. The test build's numbers still come with the "Speed S2: database list" line. |

### T-108f – load flow on the database

| # | Decision | Reason |
|---|---|---|
| F3 | **When the mode is chosen:** in `buildOnce`. Unchosen languages and a large file: the existing quick scan; estimate over the budget → database mode (no question). Languages chosen (no scan today): the parse runs as today; if it stops at 85 % heap (`ParseStop`), the same file is parsed again in the database mode instead of "too big". A language question the user asks for still appears; when the chosen languages still do not fit, the database mode follows. | No extra pass for lists that fit (S7 unchanged); the language question stays as a setting (question 4). |
| F4 | **Window** ([`CatalogModeLogic.Window`]): every live channel; every title in favorites, My list, history, resume points and imported lists; movies and series newest first (date added; a list without dates keeps its end, as "Newly added") until 50 % of the budget (movies 60 %, series 40 %; at least 2,000 each); 600 B per title, 24 B per episode (R1). Kept in parse order. A title opened from the database and then added to favorites, My list or played joins the window at once ([`PlaylistStore.adopt`]). | Bounded memory (at most half of today's budget for movies and series) and every user reference keeps working (rows, resume, history), so no user data looks lost. |
| F5 | **Mode marker:** new key `pl_db_<key>` in the existing `ipvio` preferences = the stamp of the database the stored window belongs to; removed by a memory-mode load and when the playlist is removed. `pl_<key>.bin` keeps its format (the window is a normal stored list). | No stored format or existing key changes (protected areas). The stamp ties window and database together (the key file uses the same stamp, C4). |
| F6 | **Free storage:** before a database-mode load, about 313 B per title × 2 (temporary file, index sort) + 256 MB, titles estimated from the list size ([`CatalogModeLogic.neededBytes`]). Too little: the existing message "not enough free storage" (`PlaylistLogic.NO_SPACE`, translated); the writer also stops below 256 MB while writing (B13). | Criterion 7. No new UI text. |
| F7 | **Database mode only for one playlist shown on its own without a sublist.** Further shown playlists and previews are parsed on the old path (`build(db = false)`). | `MultiLogic` merges in-memory lists; the database holds one playlist. |
| F8 | **Write in release only in the database mode.** | Writing the database for lists that fit would cost load time (S7) for no use. |
| F9 | **Type counts** of a database-mode playlist are the playlist's real counts (the window is smaller). Diagnostics: "Database mode: N live, N movies, N series; N titles in memory (… MB of … MB budget), N only in the database". | The playlist settings show the real sizes. Numbers only. |
| F10 | **(Replaced by F13–F20, 2026-12-02.)** **Languages:** the database holds the shown languages (as B14); changing the language choice re-parses the stored whole list (as today) and chooses the mode again. Writing all languages for an S8 change without a parse is **not** done. | S8 is not slower than today; writing all languages would make the file and the write larger for every user of the database mode. Open for a later task. |
| F11 | **UI texts:** none changed. The language question's "very large for this device – loading can take long" stays true. The old message stays for the fallback (G2). | No translation work; no text became wrong. |
| F12 | **Threads:** every database read in the new screens runs on `BgWork.io` or `Dispatchers.Default` (`Catalog` checks the thread, C11); Play reads only the sources kept by the detail page. | Design rule 1. |

### T-108g – update path, fallback, clean-up

| # | Decision | Reason |
|---|---|---|
| G1 | **Start rule** ([`CatalogModeLogic.start`]): a stored list in the memory mode is used as today; a database-mode window with a valid database (complete, same stamp) too; a window without a valid database, or the test build with a memory-mode list: the database is built from the stored whole list `pl_<key>.m3u.gz` (no download); nothing to build from: download. | Criterion 4: no new download after the update. Release users with lists that fit never take this path. |
| G2 | **Fallback on any failure:** the database mode failing (writer not started, file not written, storage) parses the same file again on the old path (language question / old message as before); building from the stored whole list failing uses the stored list. | Maintainer order: fall back to the old path on any failure. |
| G3 | **Ids unchanged:** the database stores the same ids (`url.hashCode()`, `"s_" + key`, round trip tested since C1). | Favorites, history, resume points, My list, Trakt keep working (criterion 3). |
| G4 | **`pl_<key>.bin` is not retired** (amends ADR 0007): it is the fast start in both modes (the window in the database mode, like D7's snapshot). | S1 not slower: reading the window snapshot is today's fastest start; the database opens on the first database read. |
| G5 | **Clean-up built, switched off** (`CatalogSwitch.CLEANUP_OLD_FILES = false`, maintainer decision): when on, after a database-mode load with a verified database, `pl_<key>.m3u.gz` is deleted ([`CatalogModeLogic.cleanup`]); a language change then downloads again. | Disk space after the first released version; until then the update path (G1) needs the file. |
| G6 | **Dead budget code and texts kept:** `LoadLogic.budget`, the language question and `MSG_TOO_BIG` are still used (mode point, fallback). | Removing them would remove the fallback (G2). |

### Low-end profile check (256 MB heap, minSdk 24)

- Memory mode: unchanged (no added work in release; one preference read per start).
- Database mode at 256 MB heap: budget 157 MB; window at most about 79 MB for movies and series (about 130,000 titles at 600 B)
  plus live channels (as today); parse: one title at a time plus the window heap and the series accumulators (as today); writer
  +13 B per title for the rank step (B6/E3, 6.5 MB at 500,000). Browse id read 21 B per title for a moment; the pass of E14
  12 B per title plus 500 cards at a time; search: memory-mapped keys (0.1 MB), at most 2 × 2,000 cards; detail: the title's
  entries only.
- SQL: no new statement types (the queries of T-108c/e: `IN (…)` with cast numbers, `merge_key = ?`); SQLite 3.9.2.
- Main thread: no database read; Play uses the sources the detail page kept (E17).

### Speed table (Rule 0)

| Point | Memory mode (release, lists that fit) | Database mode (lists that do not fit; test build: all) | Note |
|---|---|---|---|
| S1 | unchanged | stored window read as today's stored list (smaller) | no device numbers |
| S2 | unchanged | "Speed S2: database list …"; with a filter or TMDB sort also "Browse database pass: …" | old path fails for these lists |
| S4 | unchanged | packed keys (T-108c host: as fast as today's index) | "Speed S4: search" line |
| S5 | unchanged | Home rows over the window (smaller than the list) | |
| S7 | unchanged (no database written) | parse + database write ("Speed S7: database written") | old path failed |
| S8 | unchanged | re-parse as today | F10 |
| S9 | unchanged | unchanged (live channels in memory) | |
| S10 | unchanged | one query per title for sources and versions | "Opened Detail" |

### T-108e (rest) device test steps (test build, database mode is forced)

1. Movies > Categories (list view): every provider category of the playlist, each with "N" titles; the preview on the right
   shows covers of the selected category. Tile view: the same counts.
2. Open a large category: "Speed S2: database list …" in the log; scroll; open a title and go back (focus on the same title).
3. In that category choose "Popularity", "Rating: best first", "Year: newest first", then a filter (Rating ≥ 7, a genre, a
   year range, a language): each time a list without placeholders and a log line "Browse database pass: N titles read, N kept
   in N ms". Please send the lines for a large category and for "All movies".
4. Search a common word and an exact title: movies and series from the whole playlist (also titles never opened); live channels
   as before.
5. Open a movie that exists in several qualities or languages: "Source" lists all of them; play one. A series in several
   languages: "Language" shows the others.
6. Settings > Parental control on (hide adult titles): adult categories disappear from the categories page; Browse lists have no
   adult titles.
7. Import a Letterboxd file (Settings > lists): the toast counts titles found in the whole playlist.

### T-108f device test steps

Release build (memory mode; a playlist that fits):
1. Load and reload a normal playlist: everything as before; the log has **no** "Database mode" line; Settings > Memory: no
   database size increase.

Test build (database mode for every playlist):
2. Add or reload a playlist: no language question; the log shows "Database mode (test build): N live, N movies, N series; N
   titles in memory (… MB of … MB budget), N only in the database" and "Speed S7: database written …". Please send both.
3. Home: rows filled; "Newly added" row shows the newest titles; Continue watching, My list, favorites and history complete.
4. Open a title from a category that is not in the Home rows, add it to My list and to favorites: Home shows it at once.
5. Live TV, EPG, zapping, Sports Hub: as before.
6. Close the app completely and start it again: the playlist appears as fast as before; "Database: …" line once.
7. Optional, a really large playlist in the **release** build (one that showed the language question or "too big"): it loads
   without the question; "Database mode: …" line (without "(test build)").
8. Optional, nearly full storage: "not enough free storage" message, the previous playlist stays.

### T-108g device test steps

1. Install the test APK **over** an older test build that has a loaded playlist (same app id `com.ipvio.stream.test`): the
   first start shows the playlist without a download; the log shows "Database mode: database built from the stored list (no
   download)" and then "Database mode (test build): …". Favorites, history, resume points and My list are unchanged.
2. Settings > Memory: the old playlist files are still there ("Playlist cache" did not shrink: clean-up is off).
3. Optional (adb): delete `files/pl_<number>.db` of the test build and restart: the database is rebuilt from the stored list,
   no download.
4. Optional: airplane mode, delete the database as in 3 and remove `pl_<number>.m3u.gz`: the start downloads (or shows the
   network error) and the app does not close.

Each step: **not device tested.**

## T-108 F10, E19/E20, E16 – every language in the database, Home and other readers over the whole database (2026-12-02)

Maintainer order (2026-12-02; no questions possible, the assistant decides for the best balance and records every decision):
1. F10: the database mode writes every language; a language change becomes a query (S8 target at most 2 s), the window in
   memory must follow. 2. E19/E20: Home rows, genres, Top lists, "Because you watched", Trakt, person pages and the phone
   remote see the whole database; where that is not certain to give the same results, the window stays as the fallback.
3. E16: check the counts on the categories page and align them if possible without a speed loss. Clean-up (G5) stays off.
Device tests only in the final test (maintainer decision 2026-12-02). Commit `507a2e5` and the documentation commit after it.

### F10 – every language in the database

| # | Decision | Reason |
|---|---|---|
| F13 | **F10 replaced:** in the database mode the parser hands on the titles of hidden languages as well and the database keeps every language (switch `CatalogSwitch.allLangs`, on; `false` = the shown languages only, as before). Memory (the window) and every screen still show only the chosen languages. | Maintainer order. A language change can then be served from the file without reading the whole list again. |
| F14 | **Series stay exact:** the series grouping depends on which languages are read (the same name in two languages is one series in an episode list, two series with different keys for Xtream placeholders, T-067). The parser therefore groups the series of each hidden language on its own ("partition", map key prefix, the id `"s_" + key` stays without it) and the series of the shown languages jointly as before. For every series name it records the languages it occurs in; the distinct language sets of names in two or more languages go into `meta` `lang.cross` (at most 1,000 sets and 63 languages, else unknown). | The titles of the shown languages are exactly those of a normal parse (test `CatalogAllLangsTest`, every choice of 4 languages, episode lists and placeholder lists). Ids, favorites, history, resume points and My list are unchanged. |
| F15 | **When a language change is a query** ([`CatalogModeLogic.servesChoice`]): the content mode must be the same, and for every name in several languages the languages shown now equal those shown at write time, or at most one of them is shown now and at most one was shown then. Otherwise (for example a series name in German and English, both shown after the change while only one was shown before) the stored whole list is parsed again, exactly as before F10. | Only then is the stored grouping the grouping a parse would make. The test checks every served choice against a real parse and that some choices are refused. A content-mode change ("Live TV only", "Combine seasons") always parses again. |
| F16 | **Language change from the database** (`PlaylistStore.windowFromDb`, `Catalog.window`): one pass over row number, kind, date and episode count of the shown languages in row order (`SELECT … LEFT JOIN episodes … WHERE lang NOT IN (…) ORDER BY rowid`), the same window rules as the parse ([`CatalogModeLogic.Window.offerRow`], test: same rows as `offer` on the items), then the kept rows as cards with episodes. The window is stored as `pl_<key>.bin` with the new choice, the type counts are updated, the mode marker stays (same database). The playlist stays in the database mode even if the new choice would fit into memory; the next load chooses the mode again (F1). Heap above 80 % while reading: the old way (parse). | No parse, no download; the same window a parse would keep, so Home, rows and references behave the same. Switching to the memory mode would mean reading every title of the new choice into memory now; the next load does that anyway. |
| F17 | **Memory fallback:** when the heap fills up while every language is parsed (`ParseStop`), the same load runs again with the shown languages only (as before F10, line "Database mode: memory tight with every language, …"). | Series of hidden languages are collected while parsing (compact accumulators); on a small heap that could otherwise turn a working load into a failure. |
| F18 | **Readers leave hidden languages out:** Browse (rows of hidden language numbers dropped before the selection, [`BrowseDbLogic.withoutLids`], test against the old path), search (before the 2,000 cap), category counts (per-language counts per category in `meta` `l.g<grp>`), category preview, detail sources and language versions, list import, Trakt, person pages, Home lists (`PlaylistStore.shownFilter` includes the language). A file written with the shown languages only behaves as before. | Every screen shows the chosen languages only, as in the memory mode. |
| F19 | **Schema 3:** `episodes.n` (episode count, for F16 without decoding) and `item.lib` (title key hash, E23/E24) with the partial index `item_lib`. A test database of schema 2 is not used; the first start builds it again from the stored list without a download (G1). | Cache file; no user data in it. |
| F20 | **Cost:** the database file, the search keys and the write time grow with the hidden languages (every title is written). The free-storage check already counts the whole list text (F6), so it needs no change. In the memory mode nothing is written in release (F8 unchanged). | The database mode replaces a failure ("too big") or the language question; the old path does not exist for these lists (E21). Device numbers come with the final test ("Speed S7: database written"). |
| F21 | **(2026-12-02, after the maintainer's first emulator test: "too big" still shown on an Android 7.1 TV emulator with 512 MB RAM.)** In the database mode a tight heap while parsing (85 %) no longer stops the load at once: the window is made smaller ([`CatalogModeLogic.Window.shrink`]: the movie and series memory in use is halved and the oldest titles dropped, the minimum per kind goes down to 200) and the parse goes on; only when nothing is left to drop does it stop as before (then F17, then the old message). Diagnostics line "Database mode: memory tight while reading (heap N of N MB, N titles in memory, N live), …". | The window's size is an estimate (600 B per title) and does not count the list still on screen during a reload, the live channels, the parser's series collection or SQLite; on a small heap the 85 % guard was reached before the window cap. Cause on the emulator **not confirmed** (no log yet); the line shows the numbers at the next test. Test `shrinkDropsTheOldestDownToTheTightMinimum`. |
| F22 | **(2026-12-02, maintainer approval for the parser change: "move the episodes to storage".)** The maintainer's log (Android 7.1 TV emulator, heap 268 MB, Xtream get.php list of 562 MB, 56,607 live channels) showed the heap at 228 MB with only the live channels and 200 movies and series in memory: the parser keeps every episode until the end of the list (series are built at the end), and this list has millions of episode lines. In the database mode the memory guard now first asks the parser to move what every series has collected to a temporary file ([`EpisodeSpill`], `pl_<key>.eps.tmp`, one block of at most 500 episodes per series per move, [`EpisodeSpillDb`]); the parse goes on and moves again whenever the heap gets tight; only when the heap is still tight right after a move is the window made smaller (F21). At the end each series gets its blocks back in order plus what is still in memory, so the series are the same (ids, episodes, variants, order; test `EpisodeSpillTest`). The file is deleted after the parse (and by the stale-file clean-up after a crash). Lines "Database mode: memory tight while reading (heap …), episodes moved to storage, load goes on" and "Database mode: N episodes kept in storage while reading (N times)". | Without it no list with millions of episode lines can load on a small heap, in either mode. Only the database mode uses it, and only when the heap gets tight, so lists that fit pay nothing (Rule 0). Blocks per series instead of one row per episode: the host check showed that one row per episode needs either a large sort (Android's SQLite sorts in working memory) or millions of random reads (3,000,000 rows: 8.6 s read through an index on the host). Storage: about the size of the episode lines while reading; the load stops as before when less than 256 MB is free. **Not device tested.** |
| F23 | **(2026-12-02, second emulator log: "episodes moved to storage" once, then "load failed: OutOfMemoryError" two minutes later, no "Speed S7" line, so during the parse.)** The database-mode guard now acts at 75 % heap use instead of 85 % (the general guard keeps 85 %), it also runs every 200 series while the series are built at the end of the list (it can move the episodes of the series not built yet; the spill reads again from the current series when blocks were added, [`EpisodeSpillDb`] `dirty`), and an `OutOfMemoryError` in the database mode is reported ("Database mode: out of memory while reading …") and the load is tried once more with the shown languages only (as F17). | The 15 % left at 85 % (40 MB of 268 MB) was not enough for one guard interval of 2,000 entries plus the series building, which had no check at all. Test `EpisodeSpillTest` (moves while the series are built). Cause of the OutOfMemoryError **not confirmed**: the next log shows whether the moves now keep the heap below the limit. |
| F24 | **(2026-12-02, third emulator log: one move, then the window at its minimum with 205 MB "used", and the second try "tight" one second after its start.)** On Android `System.gc()` normally does not collect (libcore runs a collection only right after `runFinalization`), so every heap check of the guards counted garbage as used memory. The database-mode guard now decides on the live heap: above 75 % it runs a real collection (`Runtime.getRuntime().gc()`) before deciding, at most every 5 checks while the heap stays above 75 % (the runtime collects in between), and again after every move and every shrink step. | 205 MB "used" with only the live channels and 400 titles in memory, and 213 MB one second into a new parse, can only be uncollected garbage. The general guard of the memory mode has the same flaw (pre-existing, not changed here: the memory mode stays unchanged; open point for the maintainer). |
| F25 | **(2026-12-02, maintainer test after a restart: "too big" and "Playlist: none" while the titles were shown.)** A database-mode load while a list is shown (the update after the start, a reload) keeps that list in memory until the new one is ready. The new window now gets only the budget left beside the shown list ([`CatalogModeLogic.refreshBudget`], at least a quarter), the caches the app can rebuild are freed first (images, metadata, guide and screen caches, search index, person-page index), and once more before the guard gives up. | The log showed the window at its minimum and the heap still tight: the shown list, its caches and the new window together. Not confirmed by a log (the start had rolled out of the 60-line log); see E31. |
| F26 | **(2026-12-02, maintainer: "loading takes almost 10 minutes"; maintainer approval for the memory-mode change.)** Forced collections are rationed ([`GcGate`]): at most one every 15 s in the database-mode guard and every 5 s in the general guard, at once only when the heap is above 95 %. The general guard (memory mode too) now uses a real collection (`Runtime.gc`) instead of `System.gc()`, so it no longer stops a load ("too big") because of garbage. Diagnostics line "Database mode: N forced memory collections while reading". | The host parses a similar 430 MB list (1.82 million entries) in 5.3 s; the emulator needed 331 s. F24 forced a full collection every 10,000 entries while the heap stayed above 75 % (most of the read), about a second each on a weak device. Device numbers decide whether more is needed (next: the two pre-passes over the file, 35 s, and the rank pass, 44 s). Test `GcGateLogicTest`. |
| F27 | **Storage check:** a database-mode load needs 90 % of the list text plus the 256 MB reserve ([`CatalogModeLogic.neededBytes`]), from the measured list (database and keys 23 %, episodes moved to storage about 30 %, compressed copy 10 %, on a reload the previous files 33 %). | The old estimate asked for 1.3 GB for the 562 MB list (121 MB database) and would have shown "not enough free storage" on sticks with enough space. |
| F28 | **Parser: episode lines of one series repeat its name:** the cleaned name, its year or country and its key are kept from the line before (`memoRaw`); the series title is made only for a new series; the episode label is reused while language, quality and category stay; the language count builds its key only for a new name. | Host: the 430 MB test list (1.82 million entries) 5.3 → 4.5 s. Same result: a SHA-256 over every title, episode and variant of 24 generated lists and the test list is identical before and after (`bench/Digest.kt` in the session scratchpad; existing parser tests green). |
| F29 | **One read of the downloaded list for both checks** (live categories cut off, movie and series categories missing from get.php) instead of two ([`LoadLogic.scanGroups`], kept per file). | Maintainer log: 16 s + 19 s for the two reads of 562 MB. Test `ScanGroupsTest` (same categories as the two reads). |
| F30 | **Episode blocks written without rebuilding the addresses:** for the compact [`EpisodeTable`] the writer takes beginning and end of each address as stored ([`CatalogLogic.encodeTable`], [`PrefixTable.idOfPrefix`]) instead of building every address and splitting it again (twice per episode). Same bytes and prefix ids (test `EncodeTableTest`). | The largest Kotlin cost of the writer: host 540 → 118 ms for 1.5 million episodes. |
| F31 | Diagnostics line "Database ranks: sort passes N ms, update N ms, stored orders N ms". | The 44 s rank step on the emulator cannot be split by host measurements (SQLite itself is fast there: 1.6 s for every pass on 297,000 rows). |
| F32 | **Rank step with two sorted reads instead of five:** the title rank and the title groups come from the same read (`TITLE_PASS_SQL` has the order of `rankQuery(TITLE)`); the NEW and YEAR ranks are sorted in memory from the date and the year the writer keeps per row while inserting ([`CatalogLogic.ranksDesc`], 20 B per row). | The emulator spent 44 s in the rank step. Same ranks: test `RanksDescTest` against a sort by kind, key and row number; the SQL orders checked on the host's SQLite (NULL, 0 and negative years, ties). |
| F33 | **Typo pass of the search with a pigeonhole pre-filter:** with at most k edits one of k + 1 pieces of the search text appears unchanged in the title, so the distance table is computed only for titles that contain one of the pieces (ASCII titles; others as before). | "Search: no hit" took 576–981 ms on the emulator (every title through the table). Same hits: tests `typoPassWithPiecesEqualsTheSearchIndex` (300 random typo searches) and the existing comparison with the search index. |
| F34 | **(2026-12-03, maintainer log: the first load took about 4 minutes (parse 173 s, write 64 s); the update right after it, and the later ones, stopped every time with "window at its minimum" at 200–210 MB of 268 MB.)** While a list is shown (an update after the start, a reload), the parse keeps no window (`Window(keep = false)` only counts); after the database is written the window is chosen from it ([`Catalog.window`], the language-change path), when the parser's memory is free again. The memory checks of that read decide after a real collection. If no window fits beside the shown list even then, the shown list stays and the update reports "too big" (no old-path read). Line "Database mode: window of N titles read from the new database in N ms (a list was shown while reading)". | The shown list (110,000 titles and 56,607 live channels) plus a second window with the same 56,607 live channels plus the parser did not fit into 268 MB. Test `countingWindowKeepsNothing`. |
| F35 | An update that stopped for memory while a list is shown counts as this period's update: the next try is at the next planned update. | The log showed the same failing update at 8:21 and 9:24 (several minutes of work each). |
| F36 | **(2026-12-03, maintainer log of a reload: with F34 the parse held no window ("0 titles in memory"), yet 202–205 MB of 268 MB stayed after a real collection: the shown list and what the app derived from it.)** A reload of the shown database-mode playlist first reduces the in-memory list to its live channels and the user's titles (`slimForReload`; Movies and Series pages, categories and search read the database anyway, only the Home rows are thinner for the minutes of the reload), drops the soft copy of the whole list kept for a fast switch (`stash`) and the kept Home data (`HomeCache.clear`), and frees the caches. After the reload the window comes from the new database (F34); a failed or cancelled reload shows the stored list again (`restoreAfterSlim`). Line "Database mode: memory keeps N titles (live channels and your titles) while the playlist is read again". | The parse itself needs little memory now; the old list and its copies did not fit beside it. Device-only behaviour (lists shown, memory): device steps in the final test. |
| F37 | **(2026-12-03, maintainer log of a reload with F36, run 47084358817: the first reload attempt kept 0 titles and still stopped ("window at its minimum", 206 of 268 MB after a real collection and after the episodes went to storage); the retry with the shown languages worked, so the reload took 7 minutes instead of 4. The first load at the same point had 187 MB with 112,827 titles in memory. The difference: the TV guide (3,062 channels) was loaded after the first load and was in memory during the reload; the cache release (`Epg.trim`) frees only the per-channel cache, not the guide.)** When the database-mode guard has nothing left to drop, it also frees the TV guide held in memory ([`Xmltv.release`]; the stored copy in the cache folder stays). The next shown list restarts the guide from the stored copy (`epgSig` reset); a failed load that shows no new list restarts it too (`restartGuide`). Line "Database mode: TV guide freed from memory while reading (N channels, N shows), read again after the load". Also: the load line after a window read from the database now gives that window's size and dropped titles (before: "0.0 MB …, 0 only in the database"), and the window line says when only a quarter of the budget fitted. | **Unverified** that the guide is the whole difference (its size was not measured; the new line gives the number of shows). For a few minutes of a reload the guide can be empty on Live TV; it comes back from the stored copy. Test `reloadLinesCarryRealNumbers`; the release itself is device-only (memory). |
| F38 | **(2026-12-03, maintainer log of run 47093151960: the reload finished in one attempt, no "load stopped"; but the window read from the new database got only a quarter of the budget (83,487 titles, 20.6 MB, instead of 110,727 titles, 41.3 MB after the first load), and this smaller list is stored and used at the next start.)** When the whole window does not fit after the reload, the caches and the TV guide are freed first ([`Xmltv.release`], F37) and the whole window is read again; only then a quarter. The line "window of N titles read from the new database …" says "memory tight: quarter budget" when the quarter was still needed. | **Unverified** how much the guide frees here (the line "TV guide freed from memory …" gives its size). Costs one more window read (about 10 s on the emulator) only when the first one does not fit. Device-only (memory). |
| F39 | **(2026-12-03, maintainer log of run 47093151960: guide status "truncated, memory tight", 3,048 of 3,062 channels; maintainer: "you decide", EPG is a protected area.)** The memory check of the guide reads (download every 5,000 shows, stored copy) decides after a real collection, forced at most every 5 s ([`GcGate`], the same rule as the playlist guards since F26, maintainer approval 2026-12-02). Before: `Mem.heapTight(0.70)` counted garbage as used memory. | Same limit (70 %), only garbage no longer counts. A guide that really does not fit is still cut as before. `GcGate` is covered by `GcGateLogicTest`; the guide read itself is device-only. A stored guide that was cut stays cut until its next download (12 h, or Settings > Live TV & guide > "Reload"). |
| F40 | **(2026-12-03, automatic device test T-110, phase 1: "cancel: list back — 56608 titles (before: 83488)".)** A reload cancelled by the user left the shown list at its live channels and the user's titles: the restore of the stored list (`restoreAfterSlim`, F36) read it with the read guard of the cancelled load, which stopped at once. The restore now runs without that job; line "Database mode: stored list shown again after the reload stopped". | Found by the automatic test, not in the manual runs (nobody cancelled there). Device-only (cancel). |
| F41 | **(same run: "window of 83488 titles … quarter budget" again after F38, even with the guide freed.)** After a reload the window read from the new database built a second copy of every live channel while the shown list still held the first (56,607 channels, about 34 MB estimate). The window read now takes the shown list's item where the new card is equal (`Catalog.window(reuse = …)`), the new one is garbage at once. | **Unverified** that this alone gives the whole budget; the automatic test checks it ("reload: whole budget"). Same items as before (equal by value). |
| F42 | **(same run: "reload: guide there afterwards — 2036 of 2996 channels".)** The stored guide was read right after the reload while the heap was still full; the read stopped at 70 % (F39, real collection) and the guide stayed at 2,036 channels until the next start, shown as not cut. The stored copy is now read again up to 3 times, 30 s apart, while the read stops early; a read only in part is shown as cut. | The automatic test now requires 90 % of the channels after a reload and after a cancel. EPG is a protected area: same maintainer decision as F39 ("you decide"). |
| F43 | **(same run: first reload attempt "out of memory while reading (heap 198 of 268 MB, 0 titles in memory)", then the retry with the shown languages: 2 reads.)** On a heap below 400 MB a database-mode reload frees the TV guide at once (about 100,000 shows), so the reload reads with the same memory as the first load (which never failed). Larger heaps keep the guide while reading (F37 stays the last step). | Visible on weak devices: Live TV has no guide for the minutes of a reload; it comes back from the stored copy right after. Test `guideFreedOnReloadOnlyOnSmallHeaps`. |
| F44 | **(Review 2026-12-04.)** A reload of a playlist whose list was reduced for the reload (F36) always shows the new list, even when it has the same ids as before (`CatalogModeLogic.showAfterLoad`). | Before, an unchanged playlist kept the reduced list (live channels and the user's titles) until the next start: Movies and Series almost empty after a reload with no changes on the server. Test `aListReducedForTheReloadIsAlwaysReplaced`. |
| F45 | **(Review.)** For a playlist that was in the database mode already, the mode marker is moved to the new database as soon as it replaced the previous one (right after `CatalogWriter.finish`), not only at the end of the load (`CatalogModeLogic.markEarly`). A playlist in the memory mode until now keeps marker 0 until its load ends. | A load that failed after that point (no window fitting, the category order, the system ending the app) left the marker of the replaced database: the next start rebuilt the database from the older stored list (minutes) instead of showing the stored window with the database already in use in that session (the F36 restore shows it so). Test `theMarkerFollowsTheNewDatabaseOfADatabaseModePlaylistAtOnce`. |
| F46 | **(Review.)** Browse in the database mode opens the database again after a page failed (at most `BrowseDbLogic.MAX_REOPEN` = 3 times), instead of falling back to the in-memory window for the rest of the session. | After a reload replaced the database, an open Browse view lost its pages (closed database) and showed only the window's titles. Test `browseOpensTheDatabaseAgainAfterAPageFailedInTheDatabaseMode`. |
| F47 | **(Review.)** Freeing the guide (F37/F43) also stops a guide load that is running (the parse checks its job every 500 shows; the stored-copy retries of F42 and the publish check it too), and a stopped load counts as freed, so the guide is started again after the reload (`CatalogModeLogic.guideRestart`). | Before, a running guide parse kept its memory while the reload read, and when nothing was on screen yet no new start came: the guide stayed empty until the next app start. Test `theGuideComesBackWhenItsLoadWasStopped`. |
| F48 | **(Review.)** `refreshCacheOnly(db = …)`: only the active playlist may use the database mode (F7); further shown playlists, the extras refresh and other playlists are refreshed on the old path, as their loads are. | A background refresh of a playlist shown next to the active one could store it as a database-mode window, which then showed only part of its titles. One-line parameter; no JVM test possible (Android code), device step in B-062. |
| F49 | **(Review.)** Only a parse that may ask stops for the language question (`dbGuard(askable = …)`); a language question the user asked for is asked in the database mode too (`CatalogModeLogic.askFirst`). | The database retries of `build()` run with `ask = false`; an `AskAgain` from them ended the load with "loading failed (AskAgain)". In the test build (and for a playlist that stays in the database mode) the question asked from Settings never appeared (B-051 says it still does). Test `aRequestedLanguageQuestionIsAskedInTheDatabaseModeToo`. |
| F50 | **(Review.)** A database-mode load that stops for storage (episode storage or the writer's storage check) ends with the existing "not enough free storage" message (`CatalogModeLogic.noSpace`), not with "too big for this device's memory". | `ParseStop("storage")` was reported as "too big", which sent the user to the language choice instead of freeing storage. Test `aFullStorageSaysSoInsteadOfTooBig`. |
| F51 | **(Review.)** At a cold start that builds the database from the stored whole list, the "still too big" decision (R5) uses the language sizes from the stored list's header (`CatalogModeLogic.stillTooBig`). | Before, the sizes were known only once a list was shown, so a cold start first parsed the whole list into memory, failed, and parsed it again into the database (two reads of a 500 MB list). Test `aPlaylistThatStaysTooBigGoesStraightIntoTheDatabase`. |
| F52 | **(Review.)** Deleting a playlist's files also deletes what a load stopped by the system left: the temporary episode storage, the temporary database and the key writer's parts. | These files (up to hundreds of MB) stayed in the app folder after a crash or a kill during a load. Device-only (files); step: remove the playlist after a load cancelled by force-stop, the app folder holds no `pl_<key>*` file. |
| F53 | **(Review and handoff item "window after a reload".)** Memory while the window is read after a reload: the id set of the previous list (about 10 MB for 110,000 titles) is dropped when the list is replaced or reduced; the writer frees its per-row arrays after `finish`; the window read keeps only the chosen row numbers (`Window.picked`) while the cards are built; kept database results of the categories page are released with the other caches. When the window still had to be read with a quarter of the budget, the whole window is read again in the background 30 s after the reload once the remote is quiet (`topUpLater`; reuses the titles in memory, F41), and shown and stored when it keeps more titles (`CatalogModeLogic.topUpBetter`). That read does not hold the load lock (a load, a playlist switch or a filter change would be refused meanwhile, as they use `tryLock`): a load that starts stops it within 20,000 rows (`Catalog.window(stop = …)`), and its result is used only when the shown list, address and languages did not change meanwhile. | The handoff's open item: after a reload the window held 83,488 titles instead of about 110,000, and this smaller window was stored for the next start. Tests `theWholeWindowReplacesTheQuarterOnlyWhenItKeepsMore`, `pickedGivesTheRowsAndNumbersOfTheWindow`; the stop and the lock are Android code (SQLite, coroutines), device step in B-062. Not measured on a device. |
| F54 | **(Review.)** The category preview from the database shows one card per TMDB title across the pages it reads (`BrowseDbLogic.firstPerKey`, the rule of `TopRatedLogic.collapse`). | The preview showed the same film several times when the provider lists it in several entries (the memory mode collapses them). Test `aCategoryPreviewShowsTheSameFilmOnceAcrossItsPages`. |
| F55 | **(Review, own finding.)** The background read of the whole window (F53) does not hold the load lock while it reads: every load, playlist switch and filter change takes that lock with `tryLock` and would have been refused (a reload by the user did nothing for up to the length of the read). A load that starts stops the read at its next check (`Catalog.window(stop = …)`, every 20,000 rows and every card batch); the result is shown only under the lock and only when address, languages and the shown list did not change meanwhile. | Found while checking F40 (the loads use `tryLock`). Android code (SQLite, coroutines): device step in B-062 (reload again within a minute after a reload: it starts at once). |
| F56 | **(Speed, handoff item "search without a hit 330–550 ms, target 300 ms".)** The typo pass of the packed search keys finds the keys that hold a piece of the search text (F33) in one scan over the key bytes with a table of the pieces' first bytes, and checks only those. The pieces are whole characters as UTF-8 bytes (`SearchKeysLogic.textPieces`; a cut never splits a surrogate pair), so keys and search texts in any script are filtered; before, every key was scanned 4–5 times and keys or texts with letters other than a–z got the whole distance table for every key. | Host measurement, 300,000 keys (70 % Latin, 30 % Cyrillic/Arabic), JIT / interpreted (`-Xint`, closer to a debug build): searches without a hit 55–88 ms → 6–15 ms / 4.6–5.5 s → 0.52–0.85 s; a Cyrillic search with typos 135 → 36 ms / 17 s → 2.4 s; the exact pass alone 15 ms / 0.37 s. Same hits: tests `typoPassInEveryScriptEqualsTheSearchIndex`, `typoPassWithPiecesEqualsTheSearchIndex`, `sameHitsAsTheSearchIndex`. Not measured on a device. |
| F57 | **(Speed, handoff item "first page after a reload 434–506 ms (cold)".)** That number is the test build's database read test (`CatalogProbe`), which started right after the database was written, next to the window read of the reload: on a one-core device it competed for CPU and read every live channel again (tens of MB on a 268 MB heap) while the window was chosen. The read test now waits until the load lock is free (at most 15 minutes, `CatalogModeLogic.probeWaits`) and the remote is quiet. Test build only; the app for users never runs it. | The measurement timed the competition, not the page, and took memory from the window read of the reload (one of the things holding memory after a reload, open item 2). Test `theDatabaseReadTestWaitsForTheLoadButNotForever`. The user-facing first page is the "Speed S2 … first page" line of Browse; not measured on a device. |
| F58 | **(Speed, handoff item "parse 160–180 s".)** Host profile of a synthetic Xtream list (3 % live, 10 % movies, the rest episode lines; interpreted, as close to a debug build as the host gets): 41 % of the parse time was the season/episode pattern `^(.*?)[\s._-]*[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})`, whose lazy start tried every place of every episode name. `M3uParser.seMatch` searches the same rest of the pattern from the first place a match can start (the separators in front of the first "S"/"s" followed by a digit; the jump counts any digit and any kind of space, so Android's wider `\s`/`\d` cannot be skipped) and gives the same groups; a line break character before the numbers still means no match, as the old `.` (Android's line terminators). Also: `isVideoFile` checks only the places before the end and before a "?" instead of every "." of the address; the quality word check of a category runs once per category; the cross-language record skips the repeated name and language of the next episode line. | Host, 200,000 entries (48 MB): JIT 380 → 270 ms, interpreted 27.4 → 21.9 s (wall time, profiler on). Same results: tests `episodeMatchEqualsTheOldPattern` (the old pattern on fixed and 20,000 random names), `videoFileCheckEqualsTheOldLoop`, `crossLanguageRecordIgnoresOnlyRepeatedPairs`, and the existing parser tests. Not measured on a device. Database write (rank step) unchanged: its sorts run inside SQLite (native memory); moving them into the app would cost heap while writing, the scarce resource on these devices. |
| F59 | **(Automatic device test 2026-12-04: "reload: guide there afterwards" and "cancel: guide back", 67 of 2,920 channels after 300 s.)** The stored guide read after the reload stopped at its first memory check, and the F42 retries (3 in 90 s) ended while `topUpLater` filled the memory again. Done in **T-132** (`docs/tasks/T-132-guide-after-reload-read-again.md`): the stored copy is read again for about 15 min (`EpgCacheLogic.retryDelayMs`) while a read stops for memory; a copy stored as cut but read in full is not read again. The automatic test on 9b17a4e showed the heap stays above 70 % with the whole window: **option B** (T-132) halves the window budget below 400 MB of heap (`CatalogModeLogic.windowBudget`). | Test `retryDelay_startsWith30sThenGrowsAndEndsAfterAbout15Minutes` and 3 more in `EpgCacheLogicTest`. Device: next run of the automatic test. |

**Debug build note (2026-12-02):** on the host the same SQLite work takes 0.5 s (insert), 1.6 s (ranks), 0.9 s (indexes); the
emulator's test build needed 41 s, 44 s and 4 s. Native SQLite work (indexes) is only 4 times slower there, Kotlin and JNI work
30 to 80 times: the test APK is a debug (debuggable, not optimised) build. The release build is expected to be several times
faster; Rule 0 and the "2 minutes" target must be measured with a release build on the device. Download time (1.5 min for
562 MB in the maintainer's network) is outside the app's control.
| E30 | **"All movies"/"All series" from a stored order:** the writer stores the Browse order of each whole kind in every database order (`ord` table, schema 4, parts of 100,000 row numbers), made with the same selection as the reader ([`BrowseDbLogic.select`]) for the language choice and the app language of the load; opening the whole kind reads that array ([`Catalog.storedOrder`]) instead of every row (3.4 s for 187,042 movies on the emulator, E12). Another language choice, another app language or a language filter: computed as before ([`BrowseDbLogic.storedUsable`]). | E12's rule ("store the finished orders per kind at load time") applied after the first device number. Cost: one selection per kind and order while writing (in memory, on the numbers the rank pass has). |
| E31 | **Small fixes from the same test:** (a) leaving a Browse view while it is read no longer falls back to computing the old-path list ("old path (LeftCompositionCancellationException)"); (b) in the database mode the in-memory search index holds only the live channels (movies and series are searched in the database; before: 2.1 s and several MB for 110,000 titles); (c) the Diagnostics log keeps 300 lines instead of 60, so the start of a long load is still there; (d) **maintainer decision 2026-12-02:** a playlist being added whose stored list is already shown stays in the playlist list when the update afterwards fails ([`LoadLogic.keepAfterFailedAdd`]); the error is shown as an update error. This also applies to the memory mode. | (a), (b) found in the log; (c) the start had rolled out; (d) before, the playlist was shown but not saved ("Playlist: none" after the next start). |
| E32 | **(Maintainer requirement 2026-12-02: "the playlist must never load twice".)** Every successful download of a playlist counts as its refresh (`PlaylistRefresh.markFor` after a successful network load in `loadInner`): adding a playlist and reloading by hand too, not only the start and the background job. | Found in the maintainer's test: after adding the 562 MB list, the next app start downloaded and read it again (about 7 minutes), because the refresh time was never recorded for an added playlist (the daily plan saw "never refreshed"). Pre-existing for every playlist; the next scheduled refresh (daily by default) still happens. Device-only behaviour (stored time, start flow): no JVM test; device steps in B-059. |

Host check (SQLite 3.53, 500,000 titles, Python fetch included, indication only): the window pass reads 500,000 rows in
266 ms (200,000 rows of the shown languages in 159 ms); reading 130,000 kept rows by row number takes 204 ms (without
building the cards). A weak stick is several times slower (factor unknown); for a 500,000-title list S8 may be above 2 s
there, but there is no parse of the whole list any more (today: the whole list is read and parsed again). **Not measured on a device.**

### E19/E20 – Home and the remaining readers over the whole database

| # | Decision | Reason |
|---|---|---|
| E22 | **Top lists ("Top rated · Movies/Series") over the whole database** ([`HomeDb.lists`]): only titles with metadata can be in a Top list, so the keys the metadata store knows ([`MetaRepo.knownKeys`]) are looked up by `merge_key`, every entry of those titles is read (all languages and qualities, [`Catalog.byMks`]) and Home's steps run on them ([`HomeDbLogic.rows`]: one entry per title and language, private categories, one card per title across languages, no adult titles on Home), then the same Top list step. Read in the background; until it is done Home shows the window's lists. | Each step works per title group and keeps the playlist order, so on complete groups it gives the whole list's result restricted to them (test `rowsOnCompleteGroupsEqualTheWholeListRestricted`). |
| E23 | **Trending row ("Top 10 today") over the whole database:** the trending names are looked up with the title key (`lib`), then their whole groups as in E22 ([`HomeDbLogic.trendOf`], test). | Same proof as E22. |
| E24 | **"Because you watched", similar titles on the detail page, person pages over the whole database** ([`DbMatch`]): the TMDB titles are looked up by the title key hash (`lib`, [`CatalogLogic.libHash`]); the real title is compared, the candidates are filtered as the in-memory list and taken in playlist order ([`LibMatch.findWith`], test against `LibMatch.Index`). The title a person page was opened from is found in the database when it is not in memory. | Exact, and one indexed query per title instead of an index of the whole list in memory. |
| E25 | **Automatic genres follow the whole playlist:** in the database mode the genre detection and the genre rows are allowed only when the playlist's movies and series in the shown languages are at most 60,000 (`PlaylistStore.dbVodTotal`, the real type counts), as the memory mode decides on the whole list; the Settings hint uses the same number. | The window must not switch genres on for a list the memory mode would refuse. Small difference: duplicates of the same movie count each (the memory mode counts the first per language). |
| E26 | **Window kept (fallback):** "Newly added" rows (already equal to the whole list, F4), the rows of the first three provider categories (shown when automatic genres are off), the big preview candidates, Continue watching, My list, favorites, history (complete, F4), Live TV and every live feature (complete). Opening a provider category row's "more" still shows the window titles of that row. | Reading whole categories for Home rows would add database reads to every Home build (S5) for rows that show a few titles; the categories page and Browse already show the whole category (E13, E16). |
| E27 | **Trakt sync and list import** in one pass over the database in parts, filtered as the in-memory list ([`DbMatch.hits`], [`TraktSyncLogic.plan`] with a matcher, test: same plan as on the whole list). The list import now also applies the in-memory filters (shown languages, parental control, broken titles, ignored categories), which its database path of T-108e did not. | Exact; one read of the database per sync instead of one per Trakt entry. |
| E28 | **Phone remote:** search reads movies and series from the database as the TV search (E18, live channels from memory); episodes and Play of a title that is not in memory read it from the database, Play first adds it to the window ([`PlaylistStore.adopt`], as a title opened on the TV) and the TV starts it as soon as it is there; the movie and series categories of the configure page come from the database with the counts of E29. | The phone sees what the TV shows. |

### E16 follow-up – counts on the categories page

| # | Decision | Reason |
|---|---|---|
| E29 | **Card counts as the old path:** the categories page shows the number of cards of each category (one entry per title and language for movies, one card per title across languages, shown languages), counted in one background pass per kind over the covering index ([`BrowseDbLogic.cardCounts`], test: equal to the size of the old path's category list for every category, language choice and preferred language). Counted a few seconds after the playlist is shown and kept per database, language choice and app language ([`CatCounts`]); until then the page shows the entries of the shown languages, as before, so opening the page never waits. A category without a card is left out (as the old path). The preview of a category shows the old path's cards (merged, newest first) instead of raw entries. | No speed loss on the page (Rule 0); exact numbers once counted. **Remaining difference:** titles hidden by a title-level filter (an adult title in a category that is not adult, "hide broken titles") are not subtracted (as before). Host: the count pass reads 410,000 movie rows in 281 ms. |

### Low-end profile check (256 MB heap, minSdk 24)

- Memory mode: unchanged (no added work in release; no new reads).
- Database-mode parse: series of hidden languages are collected while parsing (compact accumulators, about 20–30 B per
  episode), plus one map entry per series name for F14. If the heap fills up, F17 parses again with the shown languages.
- Language change (F16): 21 B per row for the pass is not kept (streamed); the window itself as at load time (at most half the
  budget); the old window is released first when the heap is tight (existing rule in `reapplyLanguages`).
- E29: 21 B per row of a kind plus 8 B sort key for the count pass (about 12 MB at 410,000 movies, freed after the pass).
- E22: one card per entry of the titles with metadata (usually a few thousand). E24: one indexed query per TMDB title.
- SQL: `LEFT JOIN` on a primary key, `NOT IN` with text arguments, `IN` with text arguments plus `CAST(? AS INTEGER)`, a
  partial index used through `lib = …`; all in SQLite 3.9.2.
- Main thread: no database read (every new read runs in `BgWork.io`, `Dispatchers.Default` or the remote's server thread).

### Speed table (Rule 0)

| Point | Memory mode | Database mode | Note |
|---|---|---|---|
| S1 | unchanged | unchanged (window from `pl_<key>.bin`) | |
| S2 | unchanged | Browse: hidden language rows dropped from the id read (cheaper selection) | |
| S5 | unchanged | Home from the window as before; Top lists and trending row follow in the background | "Home (database): …" line |
| S7 | unchanged | larger write (every language); F17 fallback | "Speed S7: database written" |
| S8 | unchanged | no parse when the database serves the choice (F15): "Database mode: language choice applied from the database, … in N ms" and "Speed S8: …" | host indication above; device not measured |
| S10 | unchanged | sources and versions filtered by language (same queries) | |
| Categories page | unchanged | counts from memory (E29), no wait | "Category counts (database): …" |

### Device test steps (final test; test build forces the database mode)

F10 (languages):
1. Settings > Playlists > "Content languages": hide one language that has no series also in a shown language (for example a
   language with only live channels or movies). The change is applied quickly; Settings > Diagnostics > Log shows "Database
   mode: language choice applied from the database, N titles in memory (N rows read) in N ms" and "Speed S8: language choice
   applied …". Movies, Series, search and Live TV no longer show titles of that language. Please send both lines.
2. Show the language again: same lines, the titles are back; favorites, history, resume points and My list unchanged.
3. Show two languages that share series names (for example German and English): the log shows "Database mode: this language
   choice needs a new parse (series in several languages)" and the list is parsed as before (loading screen).
4. Movies > Categories after a language change: categories of a hidden language are gone; counts follow the choice.
5. Detail page of a movie in two languages, one of them hidden: "Source" lists only the shown language.

E19/E20 (whole database):
6. Home: "Top rated · Movies" and "Top rated · Series" may change a few seconds after the start; the log shows "Home
   (database): Top lists from N titles with metadata …". Titles outside the newest ones can appear.
7. "Top 10 today" row: trending titles that are older than the newest titles appear too.
8. Play a movie, return to Home: the row of similar titles ("Because you watched …") can show older titles of the playlist.
9. Open a person from a detail page: the filmography marks titles of the whole playlist as available.
10. Trakt (Settings > Trakt > sync now) and a Letterboxd import: the counts of titles found include titles outside the newest.
11. Phone remote: search an old title (not in the Home rows), start it from the phone: the TV plays it; a series shows its
    episodes on the phone. Configure page: Movies and Series categories with counts.
12. A playlist with at most 60,000 movies and series: automatic genres work as before; with more: Settings shows the "too big for
    automatic genres" hint.

E16 (counts):
13. Movies > Categories (list view), a few seconds after the start: the counts equal the number of cards when the category is
    opened (scroll to the end of a small category to compare). The log shows "Category counts (database): N categories of
    movie counted in N ms". The preview on the right shows one card per title.

Each step: **not device tested.**

## T-108 review (2026-12-02, maintainer order "go through T-108 again, optimise, fix what you can")

Code review of the whole branch against `main` (assistant's review tool, high level, 9 findings), each finding checked in the
code before it was changed.

| # | Finding (checked) | Fix |
|---|---|---|
| R0 | The Category pill of a Browse view kept showing the previous category when the list came from the database (the kept paged list was reused for the same filter key, the request was not compared). | `BrowseState.lastReq`: the kept list is reused only for the same request. |
| R1 | Looking a title up by id took the first row of the id; with every language in the database (F14) a series id exists once per language, so a hidden-language row could be taken and then dropped (phone remote episodes and play, the origin title of a person page). | `Catalog.byIdsShown` / `CatalogLogic.firstShownRows`: the first row in a shown language, with episodes (`DbMatch.byId`). Test `CatalogRefsTest`. |
| R2 | A series opened from a database list (search, Top lists, trending, person pages, similar titles) had no episodes and could not be played. | `LazySeries`: a database-mode series without episodes is a placeholder whose episodes are read from the database when it is opened or played (a provider placeholder among them is then loaded as before). |
| R3 | Titles added to favorites, My list or the history were kept in memory only until the next start (the stored window was not rewritten), and titles referred to without opening them (long press, phone, list import, Trakt) never joined it. | `PlaylistStore.syncRefs`: after every shown list, after an import, a Trakt sync and a reference without a detail page, the missing references are read from the database (shown languages, with episodes) into the window. Line "Database mode: N of your titles read from the database into memory". |
| R4 | An `OutOfMemoryError` of a memory-mode read ended as "too big" without trying the database mode. | `build`: also retried into the database (`lastBuildDb` keeps a database-mode failure from being retried). |
| R5 | A playlist that was in the database mode and still does not fit (stored language sizes) was first read into memory on every reload with chosen languages, failed and was read again. | `buildOnce`: straight into the database mode (`stillTooBig`). |
| R6 | Genre, country, year and language choices of a database Browse list came from the window only. | `BrowseFacetsDb`: genres and countries from the titles with metadata (whole title groups), years from the database plus metadata years, languages from the per-language counts in `meta`; kept 10 s. Small difference: a title whose metadata year differs from its playlist year can add both years. |
| R7 | The card count of the categories page (a full read of each kind) could run while the user moves through the first screens. | It waits for a calm moment (`Calm.await`, T-096). |
| R8 | `dbVodTotal` stayed after all playlists were removed. | Reset with `dbKey`. |
| R9 | Stale documentation (architecture line, `CatalogSwitch` and `CatalogWriter` KDoc) said only the test build writes the database. | Describes the database mode. |

Checked and kept: everything else the review read. Not device tested.

## Changes

TBD per stage (see the table). This planning step changes only documentation:
- `docs/tasks/T-108-playlist-database.md` (this file), `docs/adr/0007-playlist-titles-in-sqlite.md`, `docs/adr/README.md`,
  `docs/tasks/WORK_STATE.md`, `CHANGELOG.md` (one internal line).

## Not changed

- SharedPreferences names and keys, stored file names `pl_<key>.bin`, `.m3u.gz`, `.m3u`, `.part`, `.info` (old files are read for
  the update path and only deleted in T-108g after approval), backup JSON keys and `Backup.kt` `NAMES`.
- Item ids (`url.hashCode().toString()`, `"s_" + key`) – favorites, history, resume positions, My list, Trakt depend on them.
- `PlayerScreen.kt`, EPG parsing, Xtream/Stalker/M3U download and API code (they keep producing the same list text).
- Phone-remote routes, manifest components, UI strings (unless approved in T-108g).

## Acceptance criteria

1. A playlist with 500,000 titles (and one with 800,000) loads completely on a device with a 256 MB heap limit, without the
   language question and without "too big for this device's memory".
2. Heap used by movies and series after the load does not grow with the list size (measured on 100,000 and 500,000 titles;
   target values set in T-108a).
3. Favorites, history, resume positions, My list, Trakt and backups work unchanged after the update (same ids).
4. Updating from 1.5.x keeps all data and does not download the playlist again (database built from `pl_*.m3u.gz`).
5. Time from app start to the first screen with titles is not slower than today (measured before in T-108a and after in T-108f).
6. Search, category order, sort orders, language filter, parental control, broken-title filter, ignored categories, one card per
   title across languages (T-099) and multi-playlist view give the same results as the old path on the same list.
7. Before a load, the free disk space is checked against the expected database size; a full disk gives the existing "Not enough
   free storage" message, never a crash or a half list.
8. A crash or power loss during the load leaves the previous database in use.
9. Every touched entry of `docs/BEHAVIOUR-REGISTER.md` passes (at least B-001, B-002, B-003, B-005, B-006, B-012, B-013, B-015,
   B-026, B-033, B-034, B-037, B-038, B-039, B-040, B-041 to B-045); new entries for the new behaviour.
10. Speed: every point S1–S10 meets its target on the slowest test device, with the measured numbers in this file (Rule 0).

## Risks

- **Size of the change:** 54 files read `List<Item>`. Mitigation: stages, switch off until T-108f, one screen per pull request.
- **Disk use:** the database is larger than the gzip copy. On sticks with little free storage this could cause a real "not enough
  storage" error. Mitigation: prefix tables, measure in T-108a, free-space check (criterion 7), drop `.m3u.gz` (question 3).
- **Speed (highest risk for the maintainer):** paging can show placeholders while scrolling and queries can be slower than a list
  in memory, above all on weak sticks and for screens that today compute over all titles (Popular, Top lists, genres, T-099).
  Mitigation: section "Speed (mandatory)" – design rules 1–10, baseline first, Rule 0 per stage. The focus-restoring behaviour
  (B-001, B-002, B-003) needs the page that contains the remembered title (kept in the page cache).
- **Writing speed:** inserting 500,000 rows on a slow stick can take longer than building the list in memory. Batched
  transactions, indexes created after the insert, measured in T-108b.
- **Data loss on update:** old cache files are kept until the database is verified (T-108g).
- **Profiles and several playlists shown at once (`src`):** to be checked in T-108c; **unverified** how profiles map to playlist
  files today.
- **ADR 0003** ("no database") is superseded for playlist titles only; user data stays in SharedPreferences.

## Documentation

`docs/adr/0007-playlist-titles-in-sqlite.md` (new), `docs/ARCHITECTURE.md` (storage chapter), `docs/IPTV.md` (load flow),
`docs/TESTING.md` (new tests), `docs/TECH-DEBT.md`, `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md` per stage.

## Test results

- Planning step: no app code changed. Behaviour check: not needed for documentation only (no marker touched); not run.
- T-108a (2026-12-01): `PlaylistMeasureTest` 5/5 small tests passed; large measurement run with `IPVIO_MEASURE=1` (results in
  "T-108a results"); `t108a-db-measure.py` run at 100,000 and 500,000 titles. Run locally with the Kotlin 2.0.21 compiler from
  the Gradle installation and a stub of `Item`; not run through Gradle. No device test. Behaviour check: see WORK_STATE.
- T-108b (2026-12-01): `CatalogLogicTest` 16/16 and `SpeedLogicTest` 4/4 run locally (Kotlin 2.0.21 compiler of the Gradle
  installation, JUnit 4.13.2; `CatalogLogicTest` with a stub of `Item`, `Episode`, `Variant`, `EpTitles` taken from `Models.kt`).
  Kotlin syntax check (parser) of every changed file: no errors. `CatalogDb` and `CatalogWriter` type-checked against
  hand-written stubs of the Android classes they use (not the real `android.jar`). The schema, rank and page SQL ran on the
  host's SQLite with 4,000 rows: rank orders equal the app's sorts, pages use the indexes. Not run through Gradle or CI yet.
  No device test. Behaviour check: 100 markers, 0 missing (new B-046, B-047).
- T-108c (2026-12-01): `CatalogLogicTest` 16/16, `CatalogReadLogicTest` 12/12, `SearchKeysLogicTest` 5/5, `SearchLogicTest`
  3/3, `PlaylistMeasureTest` 5/5 (small part), `SearchKeysMeasureTest` (measurement with `IPVIO_MEASURE=1`, two runs, results
  above) run locally with the Kotlin 2.0.21 compiler of the Gradle installation and JUnit 4.13.2 (stub of `Models.kt` up to
  `StringPool`). `Catalog`, `CatalogDb` and `CatalogWriter` type-checked against hand-written stubs of the Android classes
  (not the real `android.jar`). SQL checked on the host's SQLite 3.53 (see "Host check"); this found and fixed C2. Gradle
  build and all unit tests in CI green (run 46724923916, artifact `ipvio-stream-debug`). No device test. Behaviour check: 104 markers, 0 missing (new B-048).
- T-108d (2026-12-01): `CatalogLiveLogicTest` 10/10, `CatalogLogicTest` 16/16, `CatalogReadLogicTest` 12/12 run locally
  with the Kotlin 2.0.21 compiler of the Gradle installation and JUnit 4.13.2 (real `Models.kt` and its pure dependencies, no
  stub). Live query variants and the `meta` statements run on the host's SQLite 3.53 (D1 numbers). `Catalog`, `CatalogWriter`
  and `PlaylistStore` not type-checked locally (no `android.jar`); CI run 46730705874 (workflow_dispatch on e07ed0e): build
  and all unit tests green, artifact `ipvio-stream-debug`. No device test. Behaviour check: 107
  markers, 0 missing (new B-049). Protected check against `origin/dev` and English check clean.
- T-108e first part, Browse (2026-12-01): `BrowseDbLogicTest` 7/7 (old-path comparison on 14 generated lists, whole kind and
  every category, four orders), `CatalogLogicTest` 16/16 (insert has 25 columns), `CatalogReadLogicTest` 12/12,
  `CatalogLiveLogicTest` 10/10, `LangMergeLogicTest` run locally with the Kotlin 2.0.21 compiler of the Gradle installation and
  JUnit 4.13.2 (real `Models.kt` and its pure dependencies), 53 tests in total. SQL on the host's SQLite 3.53 at 500,000 rows (E3,
  E4, E12 numbers; covering index plan). Android files only syntax-checked locally (no `android.jar`). CI run 46762581561
  (workflow_dispatch on 0c2a828): build and all unit tests green, artifact `ipvio-stream-debug`.
  No device test. Behaviour check: 111 markers, 0 missing (new B-050).
- T-108e rest, T-108f, T-108g (2026-12-01): `CatalogModeLogicTest` 8/8 and `CatalogScreensLogicTest` 5/5 (new), with every
  JVM test class that compiles without Android (107 classes, 702 tests, among them `BrowseDbLogicTest`, `CatalogLogicTest`,
  `CatalogReadLogicTest`, `CatalogLiveLogicTest`, `LangMergeLogicTest`, the parser tests) run locally with the Kotlin 2.0.21
  compiler of the Gradle installation and JUnit 4.13.2: all green. Android files not compiled locally (no `android.jar`); CI:
  see WORK_STATE. Behaviour check: 124 markers, 0 missing (B-047 changed, new B-051, B-052, B-053). Protected check against
  `origin/dev`: no change in protected identifiers. CI run 46767703305 (workflow_dispatch on 61c5df7): unit tests and debug
  build green, artifact `ipvio-stream-debug` = test APK. No device test.
- F10, E19/E20, E16 (2026-12-02): new `CatalogAllLangsTest` (7; every served language choice equals a real parse, on
  placeholder and episode lists), `HomeDbLogicTest` (5; Home steps on complete groups, trending, genres rule, `LibMatch`
  lookup, Trakt plan with a matcher), `BrowseDbLogicTest` +3 (hidden languages, card counts, count SQL), `CatalogLogicTest`
  (26 insert columns). Every JVM test class that compiles without Android: 923 tests run locally (Kotlin 2.0.21 compiler of
  the Gradle installation, JUnit 4.13.2, org.json 20250517): all green. Android files not compiled locally; CI: see
  WORK_STATE. SQL of F16 and E29 run on the host's SQLite 3.53 (plans: rowid scan with primary-key join, covering index,
  `item_lib`). Behaviour check: 138 markers, 0 missing. CI run 46816316317 (workflow_dispatch on 507a2e5): unit tests and
  debug build green, artifact `ipvio-stream-debug`. No device test.
- Review and speed round F44–F58 (2026-12-04): new `CatalogReviewFixesTest` (11) and `ParseSpeedLogicTest` (3, the old
  season/episode pattern, video file loop and cross-language record as references), `SearchKeysLogicTest` +1 (typo pass in
  every script against `SearchIndex`). Every JVM test class that compiles without Android: 961 tests run locally (Kotlin
  2.0.21 compiler of the Gradle installation, JUnit 4.13.2): all green. Host measurements with a scratch benchmark (300,000
  search keys; synthetic Xtream list of 200,000 entries; JIT and `-Xint`), numbers in F56 and F58. Android files compiled by CI
  only: runs 47296638816 (1c4d718), 47299888599 (249a514), 47301438030 (f58ea15) and the final run 47301977381 (f52fdf2, artifact
  `ipvio-stream-debug` = test APK) green.
  Behaviour check: 160 markers, 0 missing (B-057 marker, B-062 text and markers updated). English check: no finding outside
  translation keys. No device test.
- Known differences left open after this round (decision of the maintainer, see WORK_STATE): Browse in the database mode
  applies the parental, ignored-category and broken-link filters after the duplicate merge (the memory mode filters first: a
  title whose chosen language version is filtered while another version would pass is hidden instead of shown in the other
  language; a fix needs the filter facts as database columns, a storage format change); a search keys file that is missing
  (a crash between the database and the keys rename) gives an empty movie and series search until the next load.

### Fire TV Stick 4K, test build, 2026-12-05 (maintainer)
Heap 384 MB, same Xtream list (563 MB, 297,645 titles, 1,428,867 episodes), first add: list read and parsed 386,635 ms,
database written 170,186 ms (insert 90,900, ranks 65,623, indexes 12,514), stored list written 31,349 ms, app start to first
titles 754,612 ms; window 220,622 titles (123.9 MB of 247.8 MB budget); guide loaded. Debug build (slower than a release,
see T-133); release build not measured.

### Check of a user's architecture proposal (2026-12-05, no app change)
A user sent a generic blueprint for a new IPTV app (Room 3, FTS5, Hilt, about 20 modules). Compared with this branch:
- Already done here: SQLite for titles, keyset paging without `OFFSET`, no database reads on the main thread, streaming parser,
  batched writes, precomputed counts and orders, no image crossfade on TV.
- Not usable here: FTS5 and UPSERT (not in the SQLite 3.9.2 of Android 7, `minSdk 24`; a bundled SQLite is a new dependency),
  Room and Hilt (rewrite, new dependencies), generation upserts (favorites hang on the item id, not on the row; the file is
  rebuilt per load).
- Baseline profile: `app/src/main/baseline-prof.txt` already marks every method of the app as hot (wildcard rule).
- Search: substring match on folded keys, so "bbc one" already finds "UK| BBC ONE FHD"; no prefix stripping needed.
- Writer pragmas: host measurement (Python sqlite3 3.53, 297,000 rows with this schema, journal off): insert 0.5 s, sorted
  passes 0.4 s, rank update 0.3 s, all indexes 0.8 to 1.0 s, ANALYZE 0.1 s. `cache_size` 16 MB or 32 MB and `temp_store=MEMORY`
  changed nothing beyond noise. The 170 s "database written" on the Fire TV is therefore spent outside SQLite (Kotlin side per
  row, debug build, garbage collection near the heap limit), not in SQLite's page cache. No pragma change made.
- `mmap_size` for the read connection: not done; reads are not the reported problem and whether Android's SQLite allows memory
  mapping is **unverified**.
Conclusion: the first lever for the 12.6 min first load is the release build (T-133: R8, not debuggable, no test probes);
measure that before changing code. Then T-109 (load fewer languages).

## Status

Needs maintainer approval before implementation of each stage (storage format, IPTV core, CLAUDE.md sections 5 and 6).
Option C approved in principle by the maintainer on 2026-12-01. T-108a done (measurements, no app change); decisions recorded in
"Decisions after T-108a". T-108b done on the branch (timing lines; storage layer written by the test build only). T-108c done
on the branch (read API `Catalog`, packed search keys memory-mapped, Diagnostics lines in the test build; no screen reads the
database); not device tested. T-108d done on the branch (live channels, EPG addresses and catch-up details from the database,
memory check, "Database live test" line in the test build; nothing outside the test probe reads it); not device tested.
T-108e first part done on the branch (Browse pages from the database in the test build, schema 2); not device tested.
T-108e rest, T-108f and T-108g done on the branch in one run (database mode for lists too big for memory, its screens, update
path, clean-up built but off); not device tested.
F10 (every language in the database, language change as a query), E19/E20 (Top lists, trending, similar titles, person
pages, Trakt, list import, phone remote over the whole database; genres follow the whole playlist) and the E16 counts done on
the branch (2026-12-02); not device tested. Device tests of all T-108 stages come once at the end (maintainer decision).
Next: maintainer runs the T-108b, T-108c, T-108d and T-108e device test steps and sends the "Database …", "Search keys test" and
"Database live test" lines; then T-108e (Movies and Series screens page from the database).
Review and speed round F44–F58 done on the branch (2026-12-04); not device tested. Next: the maintainer's device test with the
test APK of the final CI run (B-062 steps and `tools/device-test/t108-autotest.sh`).
