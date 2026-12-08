# T-135 – Load speed of very large playlists: parser without per-entry regular expressions, sort passes once, load profile

Status: **implemented on `claude/t108-database-performance-input-jsicf2`, measured on the Fire TV Stick 4K** (fast build of
ad6a0ce, CI run 47513386869, 2026-12-05). Titles, order and episodes after the load: **not checked yet** (test step 3). Depends on: T-134 (fast test build, timing lines), T-108 (database mode, pull request #215). Next after the handoff of
2026-12-05 ("load speed of very large playlists").

## Goal

First load of a list with up to 500,000 titles in at most 5 minutes on a Fire TV Stick 4K (maintainer). No parallel parsing
(maintainer decision 2026-12-05).

Starting point (commit 7529b0b, 563 MB Xtream list, 297,656 titles, 1,428,867 episodes): app start to first titles 558 s;
download 68 s, gap before the parse 39 s, parse 252 s, insert 52 s, ranks 61 s (sort passes 53.6 s), indexes 12 s, stored
list 19 s.

## Analysis

1. **The parse is slow per entry, not because of memory.** The counting pass of d025bce ("list checked", 122 s) read the same
   file with an almost empty heap and did little more than read, split lines and classify each entry; the plain category scan
   before the parse reads the file in under 39 s. So classifying 1.83 million entries cost about 85 s without memory
   pressure, about 45 µs per entry. On a PC the whole parse of a similar list takes about 5 s.
2. **Regular expressions per entry.** Every episode line ran at least two regular expressions (`SE_REST` for season and
   episode, `LANG` for the language code at the start of the name); entries in a category without a language tag ran four more
   (`ParentalLogic` twice on an empty text, `TAG_START`, `TAG_END`); entries in a category with a quality word ("HD", "4K", …)
   ran up to three more on "name category". On Android every call goes through ICU: a native matcher per call, the text copied
   into it, the matcher released later by the runtime. The PC benchmarks of earlier rounds ran Java's own regular expressions,
   which are cheap on the JIT, so they could not show this. **Not measured on the device yet**: the load profile below shows the
   real share.
3. **Sort passes.** "title all 20.9 s" against "title first row 2.3 s" (and 32.3 s against 2.1 s for the merge pass): one whole
   sorted run costs about 2 s, the rest is Android running the sorted query again for every further 2 MB cursor window.
4. **Search keys while writing.** Every movie and series title went through `java.text.Normalizer` and a regular expression
   (`SearchIndex.norm`), both native calls on Android, although almost all titles are plain ASCII.

## Changes

| File | Change | Reason |
|---|---|---|
| `ParseFastLogic.kt` (new, pure) | hand-written forms of `SE_REST`, `LANG`, `TAG_START`, `TAG_END` and the three quality patterns; they decide only on plain ASCII and answer UNSURE at the first other character, then the caller runs the regular expression as before | analysis 2; Android's `\s`, `\d`, `\w`, `\b` and case folding differ from Java's only outside ASCII, so the result is always the one of the regular expression on the device |
| `Models.kt` (`M3uParser`) | `seMatch` and the episode language code (`langPrefix`) use the fast forms; the quality of an entry is the higher of the level of its name and the level of its category, the category level kept per category | none of the quality patterns can match across the space of "name category", so this equals the old result |
| `LangTagLogic.kt` | `detectTagged` uses the fast forms; `of` skips the adult check for an empty category (it can never match one) | analysis 2 |
| `SearchLogic.kt` (`SearchIndex.norm`) | plain ASCII: the lower-case text, without the decomposition and the regular expression | analysis 4; same result |
| `BrowseDbLogic.kt`, `CatalogWriter.kt` | the title and merge passes are sorted once into a temporary table (`temp.rank_pass`, row number in sort order) and read back in blocks of 10,000 rows by row number | analysis 3; each block fits one cursor window |
| `LoadLogic.kt` (`scanGroups`) | the category of an `#EXTINF` line is read once (it was read before and after `trim`) and a run of equal names is made lower case once | the scan before the parse reads the whole file; same result |
| `LoadProfileLogic.kt` (new, pure), `LoadProfile.kt` (new), `LinePump.kt`, `PlaylistStore.kt` | test builds only (debug and `fasttest`): a load profile for the steps "category scan", "parse", "database" and "stored list": stack samples of the loading thread and the reader thread every 50 ms, processor time of the app and the thread, the runtime's garbage collection (count, time, blocking), allocated memory, heap, reader and parser waiting times; lines "Load stats …" and "Profile …" in Settings > Diagnostics > Log | the next measurement shows where the remaining time goes on the device, instead of guessing from PC numbers |
| `PlaylistStore.kt` | timing lines "list categories scanned" and "provider categories asked" | the 39 s between download and parse are split |

The build for users never starts the profile (`LoadProfile.on`); its other changes are the same results with less work.
Reading the lines: "Load stats parse" covers the whole parse step **including** the database insert, which runs on the same
thread (the "Speed S7: list read and parsed" line leaves the insert out); "Load stats database" covers ranks, indexes and the
meta data; "app CPU" counts every thread of the app (reader, garbage collection, user interface).

## Expected (not measured)

- Sort passes: 53.6 s → about 5–6 s (one sort per pass plus reading).
- Parse and insert: less, by an unknown amount (ICU calls per entry removed; measured on the PC: 19 % faster with Java's
  regular expressions, which are far cheaper than ICU's).
- The profile costs a little time itself: the line "taking the samples took" gives it.

## Checks

- Host: the new parser gives a byte-identical result on a generated list of 200,000 entries (episodes, tags, quality words,
  umlauts, Greek letters) against the parser of 84eba72 (`kotlinc` 2.0.21, pure files). `temp.rank_pass` keeps the order of
  both sorted passes (Python `sqlite3` 3.53, 300,000 rows, the same statements); Android 7 has SQLite 3.9.2, where
  `INSERT … SELECT … ORDER BY` inserts in the same order (**not checked on 3.9.2 itself**).
- JVM tests (`kotlinc` 2.0.21 with the pure files, not Gradle): 806 tests green, among them the new `ParseFastLogicTest`
  (every fast form against its regular expression on fixed, random and token-built texts with and without non-ASCII; the
  parser's episode match, quality, `detectTagged`, category scan and search key against the old code) and
  `LoadProfileLogicTest`. 33 test files need Android classes and run in CI only.
- Behaviour check: 163 markers, 0 missing. Protected check: no change. English check: no finding.
- Android files (`CatalogWriter`, `LoadProfile`, `PlaylistStore`) compile only in CI.

## Risks

- The fast forms are exact only if the reasoning about ASCII holds for ICU; any other character goes to the regular expression.
- `temp.rank_pass` uses about the memory of one sorted pass in SQLite's temporary storage (as the sort did before).
- Test builds: the profile pauses the loading thread for a moment every 50 ms.

## Test steps (maintainer)

1. CI run of this branch: artifact `ipvio-stream-fasttest`; uninstall the old test app if Android refuses the install.
2. Add the same large playlist (first add). Afterwards Settings > Diagnostics > "Open on phone": send the whole log of the
   load with the times of the lines (about 150 lines: "Speed", "Database", "Load stats", "Profile" and the lines between them;
   the times show the about 55 s of the last measurement that no step line covers).
3. Open a series with many episodes, Movies sorted A–Z and "Newly added": same as before (titles, order, episodes).

## Measurement (2026-12-05 12:30, fast build of ad6a0ce, CI run 47513386869)

Same list and device as before: Xtream `get.php`, 563 MB without a known size, 1,830,345 entries → 56,607 live, 187,270
movies, 53,779 series (297,656 titles, 1,428,867 episodes); Fire TV Stick 4K, heap 384 MB, budget 236 MB. Database mode,
language count skipped. Maintainer: "much faster than before"; the first patience quote (shown after 5 minutes of loading,
`LoadFun.QUOTES_AFTER`) appeared shortly before the end.

| Step (line times) | 7529b0b | ad6a0ce | Change |
|---|---|---|---|
| Download (12:30:10 – 12:31:17) | 68 s | 66.7 s | – |
| Category scan (a full read of the file, only for a list without a known size) | ~39 s (with the network) | 28.8 s | −10 s |
| Provider categories (network) | (in the 39 s) | 0.15 s | – |
| List read and parsed, without insert | 252 s | 116.2 s | **−136 s** |
| Insert | 52 s | 45.2 s | −7 s |
| Parse step wall ("Load stats parse", parse + insert) | ~304 s | 161.4 s | **−143 s** |
| Ranks: sort passes / update / orders | 53.6 / 6.4 / 0.8 s | 9.6 / 6.4 / 1.0 s | **−44 s** |
| Sort passes: title first row / all, merge first row / all | 2.3 / 20.9, 2.1 / 32.3 s | 2.3 / 4.1, 2.2 / 5.0 s | |
| Indexes | 12 s | 12.7 s | – |
| Stored list written | 19 s | 20.2 s | – |
| App start to first titles ("Speed S1") | 558 s | 382 s | −176 s |
| **Download start to first titles** | ~503 s | **~308 s** (12:30:10 – 12:35:20) | −195 s |

**The about 55 s that no step line covered are not app work.** "Speed S1" counts from the app start; here the app started at
about 12:28:58, "Add playlist" opened at 12:29:25 and the download started at 12:30:10, so about 72 s were the maintainer
entering the playlist. The load itself (download start to first titles) took about 308 s: 66.7 + 28.8 + 0.15 + 161.4 + 30.6
+ 20.2 s, the line times leave no gap. The goal of 5 minutes is missed by about 8 s for this list.

### What the profile shows

- **Parse step (161 s):** the loading thread used 149 s of processor time, the parser never waited for lines (0.0 s) while the
  reader waited 95 s for the parser: the parse is still the bottleneck, purely by processor time on one thread. 30.6 % of the
  samples are in `parseLines$emit` (the database insert: `toUtf8Bytes` 5.6 %, `nativeBindString` 3.9 %,
  `nativeExecuteForLastInsertedRowId` 3.7 % self). Regular expressions still take about 9.6 % self (`MatcherNative.setInputImpl`
  3.7 %, `PatternNative.openMatcherImpl` 3.0 %, `MatcherNative.findImpl` 2.9 %), about 15 s; app frames with the most samples:
  `LangTagLogic.stripDashTag`, `M3uParser.clean`, `M3uParser.videoExtBefore`, `M3uParser.attr`. String copies
  (`fastSubstring` 8.3 %, `arraycopy` 2.7 %) and 4,643 MB allocated (262 collections, 48.7 s on the collector threads, 3
  blocking ones with 4.2 s) are the rest of the cost of creating strings per entry.
- **The app line numbers cannot be read against the source:** the fast build is shrunk by R8, which renumbers the lines of
  inlined code (for example `CatalogWriter.write:471` in a file of 419 lines). The method names are right; the line numbers
  need the R8 mapping file, which CI does not keep (only the APK is uploaded).
- **Reader thread:** 75 % parked (waiting for the parser), gzip copy 5.9 %. Not a limit.
- **Category scan (28.8 s):** pure reading and line splitting (`readLine` 18 %, UTF-8 decoding 18 %, `indexOf` 17.5 %,
  `startsWith` 16.6 %, file reads 13 %), 1,021 MB allocated. It reads the whole file a second time.
- **Database (30.6 s):** `nativeExecuteForChangedRowCount` 66 % (index creation and the rank update).
- **Stored list (20.2 s):** 81 % in `PlaylistCacheIO.str` (UTF-8 encoding of each string, `toUtf8Bytes` 42.8 % self).
- The profile itself cost 5.6 s of sampling (0.3 + 5.0 + 0.2 + 0.1 s) on the sampled threads; the user build does not have it.

### Estimate for 500,000 titles (not measured)

The steps after the download scale with the number of entries. With 1.68 × the entries of this list and the same speed: about
240 s × 1.68 ≈ 405 s after the download, plus about 112 s of download at the same bandwidth: **about 8.5 minutes**. The goal
needs about 40 % less time per entry, not only the 8 s of this list.

### Decision (maintainer, 2026-12-05)

The speed is good enough: about 5 to 7 minutes for a list with hundreds of thousands of titles is accepted; a bigger list may
take longer, and the download depends on the user's connection. **No further load speed work for now.** The proposals below
are parked (not approved, not started); T-136 was not created.

### Next step (proposal, parked)

1. **T-136: category scan during the download (about −29 s, no change of results).** The scan exists only for a list without a
   known size (`missesCategories`: cut list check; `vodViaApi`: movie and series categories). The download is limited by the
   network (8.4 MB/s), so scanning the lines while they are written to the file costs no wall time; `scanOf` then finds the
   result for the same file and does not read it again. This alone brings this list to about 279 s. Small, inside
   `PlaylistStore.downloadList` and `LoadLogic.scanGroups` (the scan logic stays the same and stays tested).
2. **Stored list after the first titles (about −20 s for the user).** Write `PlaylistCacheIO` in the background once the titles
   are shown, or encode plain ASCII strings without `toUtf8Bytes`. Touches the stored cache format only if the encoding
   changes, so the second variant needs approval; the first one does not change the format.
3. **Parse during the download (up to −67 s).** The parse reads the finished file today. Still one parsing thread, so it fits
   the "no parallel parsing" decision, but it changes the core load path: plan first, approval.
4. **Remaining per-entry cost in the parse:** the regular expressions of `stripDashTag` and `clean` (about 15 s), fewer string
   copies per entry, and the insert (45 s). For exact line numbers, CI should keep the R8 mapping file of the fast build
   (`app/build/outputs/mapping/fasttest/mapping.txt`) as an artifact: a change of `build.yml`, approval needed.

1 + 2 + 3 together: about 308 − 29 − 20 − 60 ≈ 200 s for this list, about 5.5 minutes estimated for 500,000 titles; step 4 is
needed for the full goal.
