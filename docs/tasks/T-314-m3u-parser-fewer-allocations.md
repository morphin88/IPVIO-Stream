# T-314 - Fewer allocations per line in the playlist parser (chain 2 row 5, plan name "T-309")

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled with Gradle (no Android SDK). Plan: `docs/tasks/CHAIN-weak-devices-2.md`, row 5 ("T-309" in the chain table; the ID T-309 is already used by another task file, so the work is filed as T-314).

## Goal
Weak1 profile of a parse: `CatchupLogic.mentions` (20 % of one parse), `M3uParser.clean`, `LangTagLogic.stripDashTag`, `String.charAt` and ICU regular expressions per line. Cut the per-line work and allocations of these places without changing any result.

## Files
- `ParseFastLogic.kt`: new `prefixEnd` (`^\s*[A-Za-z]{2,3}\s*[|:]\s*`), `dashTag` (`^\s*([A-Za-z]{2,4})\s*[-–]\s+`), `containsFold` (one pass for several words, any case).
- `CatchupLogic.kt`: `mentions` uses one pass over the line instead of three case-folding `contains` searches.
- `LangTagLogic.kt`: `stripDashTag` tries `dashTag` first; `CODES` is now `internal` (test reads it).
- `Models.kt` (`M3uParser`): `clean` uses `removePrefix` (fast path, regex fallback) and `trimEnds` (index limits instead of two copies and a vararg array); `mayHaveTag` uses `containsFold`.
- `ParseFastLogicTest.kt`: 5 new tests (15/15 in the file).

## Decisions
1. **Same pattern as T-135:** a hand-written matcher answers YES/NO for plain ASCII and UNSURE otherwise; UNSURE runs the old code, so the result is the old result on every device (Android `\s`/case folding differ from Java only outside ASCII).
2. **`containsFold`** is exact for ASCII. A non-ASCII character that folds to an ASCII letter (U+0130, U+0131, U+017F, U+212A) with no word found gives UNSURE; other non-ASCII text (most titles) stays on the fast path.
3. **Dash tag:** the en dash is part of the pattern; it is handled in the fast path. Any other non-ASCII character where `\s` could decide gives UNSURE.
4. **`CatchupLogic.fromInfo` and its attribute regular expressions are not touched:** they run only for lines that mention catch-up (a small share on most lists); `mentions` was the per-line cost.
5. Not done: `M3uParser` line splitting, `Entry` objects, `TitleText` and `BRACKETS`/`TAGS`/`SPACES` (already guarded by cheap conditions, T-068). No allocation measurement exists; the gain is **unverified** until the next weak-device run.
6. No storage, key, format or UI string change; no new dependency.

## Acceptance
- Results are byte-identical: the new tests compare each function with its regular expression over 60,000 generated texts each (ASCII, non-ASCII spaces, en dash, folding characters).
- Device: load times of a large M3U/Xtream list not slower; the loaded list identical (counts).

## Risks
Low. The fast paths only replace the cheap answer; any doubt runs the old code. Speed gain not measured.

## Test results
- `ParseFastLogicTest` 15/15 and the related parser tests (`CatchupLogicTest`, `LangTagLogicTest`, `IndianLangTagTest`, `M3uNameLogicTest`, `M3uGroupLogicTest`, `ParseSpeedLogicTest`) 48/48, run with kotlinc 2.0.21 + JUnit 4.13.2, not Gradle.
- Not run: Gradle build, device. CI result: see the chain table.
