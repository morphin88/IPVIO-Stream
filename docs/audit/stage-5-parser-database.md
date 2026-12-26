# Stage 5: parser, database, search index

- Read at commit `35a1a08d` (branch `audit/night-2026-12-24-s05`). All files of `stage-files.py 5` were read completely. Not read: none.
- Also opened: `SearchKeysLogic`, `SearchLogic`, `XtreamLogic`, `XtreamApi`, `LangMergeLogic`, `SeriesMod`, `SeriesModLogic` completely; the callers in
  `PlaylistStore`, `HomeScreen`, `SearchScreen`, `BrowseScreen`, `DiscoverPool`, `TraktSync`, `MdbListLists`, `Playback` in parts.
- Method: code reading. No build, no test, no device. Sizes and times are **estimates**, not measurements. One small Java program outside the
  repository checked two facts about characters (S5-07, S5-08).
- Paths are under `app/src/main/java/com/ipvio/stream/`. "Database mode" = the playlist is shown from `pl_<key>.db`.

Findings: 0 critical, 2 high, 6 medium, 7 low.

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S5-01 | `Catalog.kt:513-530`, `CatalogWriter.kt:409-411`, `SearchKeysLogic.kt:47`, `:88`, `:110` | Race, #473 candidate | high | A search that rebuilds the key file uses the same temporary files as a running database write. The new database is then thrown away, or the key file is mixed and titles are missing in search. Every database playlist rebuilds its keys once after the next release | Own temporary name for the rebuild; sync before the rename; after a failed rebuild do not try again on every search | Low. Clean the new name up too (`cleanupStale`, `deleteFiles`) | No format change |
| S5-02 | `HomeDb.kt:88-126`, `:149`, `HomeScreen.kt:399-408`, `:497-504` | Speed, memory | high | Playlist without dates (M3U, Stalker): the Home row "Recently added" reads **every** movie and series card and keeps them all to choose 40. It runs again while genres are being detected, up to once every 45 s | Read row number and category first, keep at most 40 candidates per category, then read only the cards needed. Keep the result while database and filters are the same | Medium: the order must stay equal; compare old and new on a generated list | No |
| S5-03 | `Catalog.kt:565-624`, `PlaylistStore.kt:161`, `BrowseDb.kt:223-226` | Data, UX | medium | A damaged database is noticed only when a page is read, and nothing reacts. Search shows no movies or series, category pages fall back to the titles in memory, until the app is started again | On a corruption error, drop the marker once and rebuild from the stored whole list (the way the start already uses) | Medium: must run once only and take the load lock | Core: contained |
| S5-04 | `XtreamApi.kt:297-335`, `:379`, `:403` | Bug, #473 candidate | medium | With "Download only the chosen categories" and at most 60 of them, a category whose answer is no list is skipped without a word. The load counts as complete and replaces the stored list | Write the number of skipped categories to Diagnostics. Whether to refuse the load needs a decision: some providers may answer an empty category this way | Low for the note; a refusal could block loads that work today | Note: no. Refusal: decision |
| S5-05 | `XtreamLogic.kt:63`, `:70-72`, `:111`, `:157`; `Models.kt:804` | Speed | medium | Regular expressions with a constant result or no possible hit run for every entry of a load | Build the start of the address once per load; look for `(` or `[` before the year pattern; build `title()` once | Low; same text must come out, test with odd logins | No |
| S5-06 | `CatalogIndex.kt:132-143`, `:226-232` | Data | medium | Portal title index: a failed write is swallowed, but the pages are stored as read. The titles stay missing in search, and a half-written block hides everything written after it | `append` returns success. On failure cut the file back to its old length and leave the pages unread | Low | No format change |
| S5-07 | `Models.kt:552-554` | Bug | medium | A playlist file that begins with a byte order mark: the first line is not recognised as header, so the guide address and the catch-up defaults of the list are lost | Remove U+FEFF from the first line | Very low | Parser: contained |
| S5-08 | `SearchLogic.kt:82-99` | Bug, #473 candidate | medium | Search does not fold decorative letters (full-width, bold, small capitals) and look-alike letters of other alphabets. "Proxies" typed on a keyboard does not find a title written that way | NFKD instead of NFD covers full-width and bold letters. Needs key file version 3, so S5-01 first | Low; keys are rebuilt once | Cache version, not user data |
| S5-09 | `CatalogIndex.kt:121`, `:185`, `:279-282` | Memory | low | From the first refresh on, one text "type, category, id" per title of the portal stays in memory while the index runs. About 20 MB at 200,000 titles (estimate) | Load only the ids of the category being refreshed | Low; one more file read per category | No |
| S5-10 | `Models.kt:635-644` | Memory | low | Every series starts with eight arrays for four episodes, although an Xtream or portal series has one placeholder. About 20 MB at 60,000 series (estimate) | Start with room for one | Very low | Parser: contained |
| S5-11 | `Catalog.kt:265-284`, `:335-355`, `:365-405`, `:513-530` | Speed, **unverified** | low | Long reads go through one cursor. Android fills it window by window and runs the query again from the start for each window. T-135 solved this for the rank passes only | Read in blocks by row number; measure first | Low | No |
| S5-12 | `CatalogWriter.kt:411-415`, `EpisodeSpillDb.kt:17` | Resource | low | When preparing a statement fails in the constructor, the opened database is not closed | Close it in the `catch` | Very low | No |
| S5-13 | `Models.kt:566-571` | Data | low | A list cut inside its last address gives an entry with a wrong address and id, and `ParsedPlaylist` cannot tell the caller. The checks before the parser catch most cases, see "Damaged and cut lists" | Covered by the size field planned for S2-05 | – | Plan (T-564) |
| S5-14 | `Models.kt:572` | Operation | low | Cancel is checked every 2,000 complete entries. A large file without entries (for example a web page) cannot be cancelled in the parser | Count lines, not entries | Very low | No |
| S5-15 | `CatalogIndex.kt:296` | Speed | low | A search in the portal index unpacks the whole file, also after the 500 hits it keeps | Stop reading at the limit | Low | No |

## High findings in detail

### S5-01 Search and database write share their temporary files

**When it happens.** `Catalog.search` rebuilds the keys when the key file is missing, has another version or another stamp (`Catalog.kt:499-502`). Version 2
came with T-368, which is still under "Unreleased" in the CHANGELOG (1.5.8 itself was not checked out, the history here is shallow). So after the next release the first search on every database playlist rebuilds. The silent refresh after the start
writes the database in the same minutes.

**Path, the write started first.**
1. `CatalogWriter.start` opens `pl_<key>.keys.tmp.1.tmp` and `.2.tmp` and fills them during the whole parse.
2. The search opens the same two files with `FileOutputStream`, which empties them. Both now write into the same files.
3. The rebuild ends first: it deletes the two files and renames `pl_<key>.keys.tmp`.
4. The writer calls `keys.finish`: `FileInputStream(p.file)` finds no file. `fail()` drops the finished database, `DbFailed` follows, and the whole list is parsed again
   on the memory path (`PlaylistStore.kt:2088-2094`, `:2294`). For a list that does not fit into memory, the refresh then ends with "too big" or with the slower repeat.

**Other order.** If the writer finishes while the rebuild is still running, it reads part files with the text of both. The check in `finish` (`row == p.n`) stops counting at the
expected number, so too many lines are not noticed. The key file then has a valid stamp and wrong keys, and titles are missing in search until the next full load.
That this order really produces a file that opens is **unverified**.
If the search starts first, `CatalogWriter.start` deletes the files of the rebuild, whose error handling can delete the writer's files.

**Why nothing else catches it.** The read lock of `Catalog` only covers the old database, not the files. No user data is lost and the next load repairs it.
It is rated high because the next release triggers the condition once for every user of the database mode.

### S5-02 "Recently added" reads the whole playlist

**Input:** database mode, no title has an added date.

1. `HomeDb.newest` reads the cards in blocks of 500. With dates it stops at 40. Without dates every card goes into `undated` (`:121`) and the loop runs to the end.
2. 60,000 titles are 120 queries and 60,000 card objects held at once, roughly 36 MB (estimate at 600 B each), for 2 × 40 cards.
3. `HomeDb.lists` keeps its result only while its inputs are equal. They include the number of titles with metadata and `Classifier.version` (`:149`). `HomeScreen` takes over a new
   `Classifier.version` every 45 s after 8 s without a key (`:399-408`) and builds the lists again.

So on a first evening with a new list, a stick repeats this read again and again while covers and genres load. It runs at low priority, but it shares the one database connection
with the visible pages. Xtream lists loaded through the API have dates and are not affected.

## Medium findings, input and reason

- **S5-03:** `openFile` reads only the version, `meta`, `prefix` and `grp`, so damage in the title table passes. The start check compares only the stamp. Android's standard error handler deletes a
  corrupt file (platform knowledge, not tried here). After that `Catalog.get` returns null while `dbKey` stays set, and the in-memory search index holds only live channels. The next start does repair it from `pl_<key>.m3u.gz`.
  No crash was found: every caller I opened catches the error.
- **S5-04:** `ask` returns false after its retries when the answer is not a list. `streamKind` drops this value for each category and returns true if any other category worked. The check in `writeMovies` and `writeSeries` only looks
  for "no title at all". Network errors and HTTP errors are thrown and are not affected. Same effect as S4-04, for Xtream.
- **S5-05:** once per load. Live entries: 2 patterns for the constant user name and password. Movies: these 2, the file extension, and the year up to three times. For 60,000 channels and 60,000 titles this is about 400,000 runs. Time not measured. `XtreamLogic.kt` belongs to T-545.
- **S5-06:** needs full storage while the small state file can still be written, or space that becomes free later in the same run. If the state cannot be written either, the next start cuts the file back correctly (`CatalogIndexLogic.recovery`).
- **S5-07:** checked: neither Java's nor Kotlin's `trim` removes U+FEFF. `XtreamLogic.looksLikeM3u` already allows for it, the parser does not. For Xtream logins the guide address is built from the login, so only plain M3U lists are affected. If the file has no header line, its first channel is lost.

## #473: title "Proxies" not found on Xtream

The title was followed from the answer to the query: `XtreamApi.flat`, `XtreamLogic.movieEntry` or `lazyEntry`, `M3uParser`, `TitleText.title`, `CatalogWriter.write`
(`keys.add`, line 136), `SearchKeysLogic.keyOf`. Stored title and typed text go through the same function, `SearchIndex.norm`. **I found no step that loses a title written in plain letters, so the cause is not proven.**
T-368 (punctuation, spaces) and T-509 (order only) are sound. Remaining candidates:

| Candidate | How to tell |
|---|---|
| The title is not in the stored list (S5-04, or the portal or provider left it out) | It is missing in its category too |
| Decorative or foreign letters in the name (S5-08) | It is in the category; copying its name into the search finds it |
| Mixed key file (S5-01), only in versions with T-368 | Found again after a full reload |
| Hidden by language choice, adult, broken, ignored or private filter | Missing in the category too; the search gives no hint |
| Another entry with the same TMDB id is shown instead (`LangMergeLogic.merge`), when both match the text | A different title appears once |

The useful question to the reporter is whether the title is visible in its category.

## #479: the row dates

- The stored date is right for Xtream lists loaded through the API: `last_modified` becomes `added=`, the parser keeps the newest value, and the database stores it.
- In this commit "Last modified" does nothing in the database mode for such a list. `BrowseDb.runPass` (`BrowseDb.kt:167-189`) reads cards without episodes, but `SeriesMod.of` takes the series id from the
  placeholder address in the episodes. It then tries the name, and an API list has no dates by name. Every series gets 0, so the order stays that of "Recently added".
- According to stage 10, #506 falls back to the stored date. The two orders are then the same for API lists (S10-04). Nothing further to fix in this stage.

## T-522 step 1: reuse the category answers

**Safe, under these conditions.** `fetchOrder` (`PlaylistStore.kt:1012-1035`) and `XtreamApi.categories` ask for the same three lists, but keep different things.

1. Keep the order movies, series, live. The first occurrence of a name wins, and the value is its position in the provider's list. `categories` drops empty entries and loses that position, so it has to be kept separately.
2. Keep the untrimmed name as key. The list itself carries the cleaned name, so names with outer spaces or quotes sort to the end today. Changing the key would fix that, but it is visible: decide separately.
3. Reuse only answers of the same load through the API. Lists from `get.php`, and any answer that failed, still ask as today.
4. Movies and series are read on helper threads and can be read twice (parallel, then alone): use the last good answer.
5. An empty result must not replace the stored order (S2-13, planned in T-549). Do T-549 first; it changes the same lines.

Gain: three small requests per load. It also removes the wrong identifier of S4-13 for this case. Steps 2 and 3 of the plan still need the measurement.

## Damaged and cut lists

| Case | What happens |
|---|---|
| Download shorter than announced | Refused before the parser (`IncompleteDownload`) |
| No size announced, end looks cut | Refused by `tailLooksCut` |
| Cut or damaged `pl_<key>.m3u.gz` | Reading it throws; the start goes on to the download. No partial list is shown |
| Raw file short after a power cut | Accepted if younger than 12 hours (S2-05). T-547 closes the gap for new downloads |
| Cut exactly between two entries, no size announced | Cannot be seen by the parser; taken as complete |
| Broken lines inside the list | Only the entry concerned is skipped |

## Checked, no finding

- **Main thread:** all reads of `Catalog` I followed run in the background; `offMain()` watches the read functions.
- **Cursors:** all closed with `use`. Connections: only S5-12.
- **Regular expressions in the parser:** the season and episode pattern, tags and prefixes have hand-written checks in front (T-068, T-135). Left over: S5-05.
- **Large lists:** the database write streams entry by entry. It holds no second copy of the titles, only 4 bytes per title for the keys.
- **Replacing the database:** temporary file, sync, rename, keys last. A cut in between leaves old keys with another stamp, which leads to a rebuild (S5-01).

## Known, not listed again

- JSON to M3U text and back, and the second write of every row for the ranks (T-522); S2-05, S2-13, S4-13, S4-24.
- `BrowseDb.runPass` reading every card for a filter or sort: S10-11, S10-14.
- Title ids are 32-bit hashes, so two addresses can collide. Changing them would lose favourites and progress: protected, not proposed.

## Suggested order

S5-01 before the next release, then S5-08 (uses the same rebuild). S5-02 next. S5-04 at least as a Diagnostics line, because it helps to decide #473.
