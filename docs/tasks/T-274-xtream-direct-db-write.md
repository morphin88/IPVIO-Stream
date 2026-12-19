# T-274: Xtream movies and series straight into the database (T-271 package P4)

- **Status:** second attempt implemented 2026-12-14 on the small design (stream the text through a pipe), JVM test run, not device tested, CI result below. First attempt (same day): abort rule, no code. Rollback: `XtreamPipe.ENABLED = false`.
- **Depends on:** T-272, T-273 (both green).

## Goal
`XtreamApi` rows for movies and series go to `CatalogWriter` without the intermediate get.php text list and second parse. A row builder shared with the parser keeps ids (`url.hashCode()`, `"s_" + key`) and `Item.mk` identical: JVM round-trip test comparing old path and new path on sample player_api JSON (movies, series, odd fields, missing fields). Live channels stay as today. Fallback to the old text path on any error. IPTV core: if the risk to playlist loading is unclear, apply the abort rule and leave the old path.

## Approval and decisions (maintainer, 2026-12-13)

- The maintainer approved the database rebuild after T-271 and delegated the decisions: "decide everything important", copying VesperTV code is allowed where needed (keep a KDoc origin line for verbatim ports, GPL-3.0-only).
- Decisions taken from the T-271 open questions: (1) the baseline is measured by the maintainer on device with the existing Diag start/load lines, before and after this update; (2) a one-time background database build on first start is acceptable for existing users; (3) the Xtream direct write (T-274) is done in this series, last, and only if T-272 and T-273 are green; otherwise it is left open.
- Still not allowed: deleting or renaming any existing user file (`pl_<key>.bin`, `pl_<key>.m3u.gz` stay; cleanup P7 stays off for at least one release), new or upgraded dependencies (framework SQLiteOpenHelper only), backup JSON changes, renaming SharedPreferences names or keys. A new preference key only if unavoidable, documented in the task file and in docs/ (protected area).
- The runtime fallback to the memory path (`DbFailed`) and the rollback switch `CatalogSwitch.DB_MODE` stay.
- Plan and facts: docs/tasks/T-271-playlist-database-plan.md, ADR docs/adr/0008-playlist-database-default.md (set to Accepted by T-272).

## Decision (2026-12-14, worker session): abort rule, no code change

No code was written and nothing was committed besides this note, so there is nothing to revert. The old path (`XtreamApi.write` text list, `M3uParser`, `CatalogWriter`) is unchanged and stays the default. Reasons, all verified in the code on `claude/vesper-refactor` (dec6fb8):

1. **The text file is the interface of the whole load, not an internal detail.** `downloadApi` returns `(File, Charset)`; six call sites pass that file on (`downloadWithRetry`, `downloadAsking` with its parallel language and content question, the get.php-aside fallback around `PlaylistStore.kt:1340`, `rechoose`, `load`, refresh of other lists). `buildOnce` uses `src.length()` for `skipCheck`, `enoughStorage`, `holdsAll` (T-272) and the whole-list window; it runs `scanStream` (language question) and `askContent` (`scanCategories`) as separate passes over `src`. A direct write has to replace or bypass every one of these, or fall back to the text path in each of those cases. The set of cases that still need text is large (any list that asks a question, any low-storage or `DbFailed` retry, any reuse of a finished raw file within `RAW_MAX_AGE`).
2. **The stored list `pl_<key>.m3u.gz` is still required.** It is written by the parse (`readFile(..., teeTo)`) and read by language change (`LangFilter.setAndApply`), `rechoose`, `BUILD_FROM_STORED` and the T-272 migration, and it is the rollback file (ADR 0008, P7 off). A direct path that skips the text would leave a stale `.m3u.gz` next to a new database, a user-visible regression, or it has to write the same text anyway, which removes most of the saving.
3. **Byte sizes come from the text.** `Stats` counts `info.length + url.length + 2` per entry; `langBytes`, the memory estimate (`LoadLogic.estimate`), the `.bin` header and the window budget (`holdsAll`, `RAW_TO_HEAP`) are derived from it. Identical sizes need identical text lengths, so a row builder must still produce the get.php-format text per row.
4. **The gain is unmeasured and probably small.** What a direct path would save is the raw-file write, its read and the line split. The dominant parse cost stays: kind and language detection, `clean()`, quality, series grouping (`SeriesKeyLogic`, season merge, split-off keys). Ids (`IdAlias.idOf(url)`, `"s_" + key`) and `Item.mk` come from that code; re-implementing it per row for a second source would be the real risk, and sharing it means feeding the same `Entry` (info, name, group, url) into the same body, which is what the text path already does. No baseline number (T-271 section 8, "request time per kind", "parse") exists yet on a device to show a gain.
5. **Not verifiable here.** No Gradle, no Android classpath: `XtreamApi` (android `JsonReader`) and `PlaylistStore.buildOnce` cannot be compiled or run here, and device behaviour of the language question, resume of a finished raw file and the fallback cannot be tested. A JVM round trip of the parser level could be written, but it would prove only the part that is identical by construction.

Result: the risk to playlist loading is not clear and the benefit is not measured, so the abort rule applies (T-271 plan, section 9: P4 is the largest IPTV core change).

## If this is picked up later (not before a device baseline)

- Measure first (T-271 P8 baseline plus the T-273 Diagnostics line): how long does the raw-file write, read and line split take on a large list compared with the parse itself? Only a clear share justifies P4.
- Smallest safe design: keep the text lines (get.php format) as the single format, but stream them from `XtreamApi` through a pipe into `readFile`'s `Reader`, so the raw file and its re-read are skipped while `M3uParser`, the `.m3u.gz` tee, byte sizes and ids stay untouched. The question passes (`scanStream`, `askContent`) and the reuse of a finished raw file keep the file path. This needs a design review of `downloadAsking` and `downloadWithRetry` first.
- Required test: the JVM round trip of this task (same player_api JSON with unicode names, duplicate ids, missing fields and hidden categories through the old and the new path, all `Item` fields, order and counts equal). Not written now because no new path exists.

## Test results

- No code changed, so no test was needed or run. `behaviour-check.sh` 802 markers, 0 missing; `english-check.sh` no German word; `protected-check.sh` no change; `ui-check.sh` 0 over baseline (all run, docs-only change).
- CI: docs-only commit; the last code commit 6c80940 (T-273) is green.

## Second attempt (2026-12-14, maintainer asked to do it now): small safe design

### Design as built
- Text stays the single format. `XtreamPipeLogic.kt` (pure Kotlin): `LinePipe` (bounded queue of 64 K-character chunks between one producer thread and the parser's `Reader`), `XtreamPipe` (switch `ENABLED`, `eligible`, `sizeEstimate`, `orNull`, Diagnostics lines). No port from VesperTV, so no origin line.
- `PlaylistStore.buildStreamed` (called first in `loadInner`, else the old `downloadAsking`/`downloadWithRetry` + `build` run unchanged): eligible only when the load would go straight to `downloadApi` (login marked for the API, or categories chosen: `chosenCut`), no content question pending (`chooseFor`), no language question requested, no fresh raw file to reuse (`rawReusable`, same rule as `downloadApi`), a stored list exists. `XtreamApi` is **not changed**: `write` already takes a `Writer`; it runs on a thread named `xtream-pipe` and writes to the pipe; the T-273 gate stays inside `XtreamApi`.
- `buildOnce` got two parameters (`pipe`, `pipeSize`): the parse reads `readThrough(pipe.reader, ...)` (the tail of the old `readFile`, so the `.m3u.gz` tee is made from the same text; the tee file is dropped on error as before). It refuses before any request (`PipeUnfit`) when a question or counting pass would be needed (content question, `askFirst`) or when the load would not use the database. The consumer does not overwrite the download phases.
- The producer starts with the first read (`onFirstRead`): a refusal costs no request. It ends the stream only after `write` returned, the list has entries (as `downloadApi` checks: no entries is an error, so an empty answer can never replace the database) and the series times (`SeriesMod.save`) are stored. Errors go to the consumer (`PipeBroken`) at its next read, also with chunks queued.
- Fallback: any error other than a cancel (producer, parse, storage, memory, `DbFailed`, `AllLangsFull`, `ParseStop`) stops the producer (interrupt, join up to 15 s so the old path never runs beside it and breaks the connection limit), `buildOnce` has aborted the database writer (`.tmp` removed, old database stays), and `buildStreamed` returns null: the same load runs the old file path with all its retries and questions. Diagnostics: "Xtream: streaming stopped (...), loading through the file".
- Sizes: `src.length()` (storage check, window size) is replaced by 12 times the stored list `pl_<key>.m3u.gz` (`sizeEstimate`; the stored list exists by the eligibility rule; same factor as the existing code uses for stored lists). Byte sizes of the language question and estimate (`Stats`) come from the same lines in the parser. The loading screen shows the bytes produced so far, no percentage (total unknown): a visible but minor change; the maintainer's rule was to avoid visible changes, so this is listed in the CHANGELOG.
- Lone surrogates: the file path turned them into `?` (UTF-8 write, read); the pipe does the same, including a pair split between two chunks.
- Small shared helpers extracted from `downloadApi` without a change of behaviour: `apiProgress`, `chosenCut`, `rawReusable`; `readFile` split into `readFile` + `readThrough`.

### What the gain is (honest)
- Skipped: write and re-read of the whole raw list. Not skipped: movies and series still go to temporary files (parallel download) and are copied into the pipe after the channels, so only the channel part overlaps with the parse. Gain **unmeasured**; the device steps below measure it.
- Cost on a failure: the load runs again through the file (a second download). This includes a failure after the database was already written (for example no window fits next to a shown list).

### Test results
- `XtreamPipeTest` 15/15 (kotlinc 2.0.21, JUnit 4.13.2, org.json 20250517; the real `XtreamPipeLogic.kt`, `XtreamLogic.kt`, `Models.kt` and the other Android-free sources, scratch `IdAlias` stub without aliases). A mutation (lone low surrogate passed through) makes the test fail, so the comparison has teeth.
  1. Round trip: same sample player_api JSON (live, movies, series; unicode names, an emoji, duplicate ids, missing id/name/category, a name with comma and quote, `category_ids` as list, hidden categories) through the old path (UTF-8 temp file, read, parser) and the new path (pipe on a thread, parser) gives equal `Item`s (all fields, order), sink order, counts, byte sizes, EPG addresses, catch-up data, equal stored text and equal gzip bytes; with languages hidden and `allLangs` both ways; with 1- and 7-character chunks and one slot; with 20,000 movies.
  2. Pipe error mid-stream and before the first line: the parse fails with `PipeBroken` (cause kept), `XtreamPipe.orNull` returns null after stopping the producer, and the file path gives the complete list. No end of stream without `finish`. Cancel passes on. The parser stopping frees the producer. The producer starts only on the first read.
- Not covered by the test (no Android classpath): `XtreamApi` HTTP and `android.util.JsonReader` (unchanged; the test builds the lines with the same `XtreamLogic` builders from the same JSON read with `org.json`, and reads objects like `XtreamApi.flat`), and `PlaylistStore.buildStreamed`/`buildOnce` wiring. `PlaylistStore.kt` was checked with kotlinc only for syntax (the set of type errors without the Android classpath equals the set before the change, apart from the added call sites of the same unresolved names). **Unverified** until CI and the device.
- CI: build.yml run 49235624685 on a6ee033 (unit tests + assembleDebug): success. https://github.com/Emrodev/IPVIO-Stream/actions/runs/49235624685 , artifact ipvio-stream-debug id 16727321193.
- Checks run before the commit: `behaviour-check.sh`, `english-check.sh`, `protected-check.sh`, `ui-check.sh` (see the report).

### Device test steps (maintainer)
1. Refresh a large Xtream playlist that loads through the API (login marked for the API after a get.php failure, or with a content choice): Diagnostics shows "list streamed into the parser (no raw file)"; compare the load time and the "list read and parsed" Diag line with the previous APK; the list is complete.
2. Language change and content choice (Settings): both still work.
3. Favourites and resume points still match their titles.
4. Airplane mode in the middle of a load: "streaming stopped ..." appears, the load goes through the file and ends with a complete list or the usual error; the old list stays usable.
5. New Xtream playlist (content question) and a refresh with the language question: loaded as before, no "streamed" line.
6. If anything looks wrong: set `XtreamPipe.ENABLED = false` and rebuild (only rollback needed).

## Review fix R-14 (review of 14 Dec 2026)

- Fixed: `XtreamPipe.orNull` passes on the producer's `PlaylistError` (seen as `PipeBroken` with that cause, `XtreamPipe.isProviderError`) after `stop`; I/O, parse and storage errors and a consumer-side `PlaylistError` keep the file path. `XtreamProviderErrorTest` 5/5 (kotlinc, scratch `PlaylistError` stub). Device step: B-284 step 6.
