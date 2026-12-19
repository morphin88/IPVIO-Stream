# T-308 - Xtream API entries: keep only the fields the app reads

**Status:** part 1 done in code (16 Dec 2026), **not device tested**. Part 2 (items straight from the API fields) **not done**, see decision 2. Chain 2 row 4; plan in `docs/tasks/CHAIN-weak-devices-2.md`.

## Goal
The weak1 reload parse allocated 3,987 MB for a 75 MB list (71 % blocking garbage collection). The plan asks to build items straight from the API fields instead of an M3U text that `M3uParser` parses again.

## Findings (code, unverified on device)
- `XtreamApi.flat` read every field of every JSON entry into a `HashMap<String, String>` (table of 24). `XtreamLogic` reads 21 keys only. A `get_series` entry also carries plot, cast, director, genre, backdrop arrays, ratings and more; these were read into texts and dropped for every entry. The JSON side is larger than the 75 MB list text, so this is a likely large share of the allocation (**unverified**, no profile of the JSON read exists).
- After `flat`, the entry is written as get.php text, goes through `LinePipe` (streamed load) or the raw file, and `M3uParser.entries` splits it again (trim, substringAfterLast, attr substrings, catch-up regular expressions).
- The text is also the source of the stored `.m3u.gz` copy, of `Stats` byte sizes (`e.info.length + e.url.length + 2`), of the ids and of the streamed pipe.

## Files
- `XtreamFieldsLogic.kt` (new, pure): the 21 kept keys, `wanted(key)`, table size 16.
- `XtreamApi.kt`: `flat` skips every other key with `skipValue()` (no text made); table 16 instead of 24.
- `XtreamFieldsLogicTest.kt` (6 tests; kotlinc 2.0.21 + JUnit 4.13.2, not Gradle).

## Decisions
1. **Keep only the fields the builders read**, skip the rest. Reason: no change of any output (proved by the test: the five entry builders give the same text from a full and from a reduced entry), no storage or format change, small code change, and it removes the allocation that has no use at all.
2. **Items straight from the API fields: not done in this task.** Reason: the text is the single interface of four consumers (streamed `LinePipe`, raw file, `.m3u.gz` copy, `Stats` sizes) and of `M3uParser.entries`. A second structured path needs a new entry channel through the pipe, a tee for the text copy, exact byte sizes for the language counts, and a changed `Entry` type in the parser core. That cannot be compiled or run here (no Gradle, no device), and a mistake would change ids, counts or the stored list of every Xtream user. Better to measure first: the next weak-device run (`Frames:` lines, "Memory" lines, parse time) shows how much of the allocation is left after part 1. If it is still large, a follow-up task should do it in steps: (a) `Entry` gets optional pre-split fields, (b) the producer fills them, (c) a JVM test compares both paths on a generated API sample, (d) the text stays for the `.m3u.gz` copy only.
3. **Whitelist, not blacklist.** A new key the app starts to read must be added to `XtreamFieldsLogic.KEPT`; the test `everyReadKeyIsKept` and the same-text tests fail if a key is forgotten for the current builders.

## Acceptance (device)
Same entry counts, same channels, movies, series, episodes and catch-up as the build before, for an Xtream login on the API path. Weak device: less allocation during the API download (not measured).

## Risks
Not compiled (Android code in `XtreamApi.kt`; the edit is two lines). A provider that sends a needed value under a key that is not in the list (none known: the list is what `XtreamLogic` reads today) would lose it. `skipValue()` on an unwanted nested value is standard `JsonReader` behaviour.

## Storage
No SharedPreferences key, stored file, backup key or UI string changed. The list text and the `.m3u.gz` copy are byte-identical to before.
