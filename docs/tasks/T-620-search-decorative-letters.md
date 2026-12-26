# T-620 Search finds titles written in decorative letters

Finding S5-08 (`docs/audit/stage-5-parser-database.md`), plan P-18 (plan text in `docs/tasks/T-570-search-keys-temporary-files.md`).
Approved by the maintainer, including the new version of the search key file.

## Goal
A title written in full width, mathematical bold or italic, superscript letters, ligatures, letters in a circle or square,
small capitals or white letters on a dark square is found when plain letters are typed, and also when its name is copied
into the search.

## Prerequisite
S5-01 is done: T-570 is on this branch (`KeysRebuildLogic`, own temporary files for the rebuild).

## Change
- `SearchIndex.norm` (`SearchLogic.kt`): as before up to the removal of accents and symbols, then NFKD when the key is not
  already in that form, lower case one character at a time, marks removed and the same filter again. Circled letters are let
  through the filter. A table folds small capitals; the dark circled and squared letters are folded by their code.
- `SearchKeysLogic.VERSION` 2 to 3. A version 2 file is not opened, and `Catalog.rebuildKeys` (T-570) makes it again from
  the database. No user data is in this file. The database and its stamp are not changed.

## Decisions
- Symbols are left out **before** NFKD, as planned: the trademark sign does not become "tm", a small raised 3 stays left out.
- Also left out as before: circled digits, fractions, Roman numeral characters. NFKD would add text in the middle of a title
  and lose hits such as "rocky 2012".
- Full-width punctuation stays punctuation (a full-width "&" does not become "and").
- Look-alike letters of other alphabets are not folded.
- One difference for old hits, accepted with the plan ("circled letters are let through by name"): a circled letter was
  ignored before and now counts. A title with such a badge between two words is not found by the two words alone any more.
  Test `circledLettersNowCountAsLetters` records it.

## Affected files
`SearchLogic.kt`, `SearchKeysLogic.kt`; test `SearchDecorativeLettersTest.kt` (new).

## Not changed
Channel search and TV guide search have their own folding (`ChannelSearch.norm`, `ProgSearchLogic.norm`), and the word
suggestions show words as the title writes them. Not part of S5-08.

## Measurements (build host, not a device)
- Writing the keys of 469,768 generated titles (192,556 with non-ASCII letters), median of 7 runs after 4 warm-up runs:
  before 216 and 223 ms, after 216 and 229 ms. About the same.
- Folding 100,000 titles (plain, accented, Cyrillic, Arabic): after is not slower than before beyond the noise of single
  runs. Decorative titles cost more (about 85 to 140 ms per 100,000), because they take the extra NFKD step.
- Searching the packed keys (`SearchKeysMeasureTest`, 500,000 titles): the search code is unchanged, the key file has the same
  size (10,218,040 bytes), times vary between runs in both versions.
- Not measured: a Fire TV, and the one-time rebuild from a real database.

## Test results
- `SearchDecorativeLettersTest`, 8 tests (one of them measures only with `IPVIO_MEASURE=1`): every style, symbols left out,
  other alphabets unchanged, old hits still hits on a generated list, folding twice equals folding once for every code point
  up to U+2FFFF, a version 2 key file is refused and a new one opens.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,540 tests, 0 failed, 3 skipped; debug build ok.
- behaviour-check: 2,164 markers, **1 missing**, expected: B-417 still names `VERSION = 2` (see below; the register is a
  shared file and is not edited here).
- protected-check against `origin/dev`: no change. english-check against the branch start: no finding.
- Not run: device. The rebuild inside `Catalog` needs SQLite on a device.

## CHANGELOG
- Search: titles written in decorative letters (full width, bold or italic, raised letters, circled or boxed letters, small capitals) are now found with normal letters. After the update the first search of a large playlist takes a few seconds longer once (T-620). Not device tested.

## Behaviour register
**Required with the merge:** in B-417 change the marker ``const val VERSION = 2`` to ``const val VERSION = 3``; behaviour-check fails until then.

### B-909 Search finds titles written in decorative letters (T-620)

- Expected: a movie, series or channel whose name uses full width, mathematical bold or italic, raised letters, ligatures, letters in a circle or square, small capitals or white letters on a dark square is found by typing the plain letters, and by its copied name. Look-alike letters of other alphabets are not folded.
- Marker: `private fun darkLetter(low: Char): Char? = when (low) {` in `app/src/main/java/com/ipvio/stream/SearchLogic.kt`
- Marker: `java.text.Normalizer.Form.NFKD)` in `app/src/main/java/com/ipvio/stream/SearchLogic.kt`
- Test steps (**not device tested**): 1. Use a test M3U with the titles "Ｐｒｏｘｉｅｓ", "𝐏𝐫𝐨𝐱𝐢𝐞𝐬" and "ᴘʀᴏxɪᴇꜱ" as movies. 2. Search "proxies": all three are found. 3. Repeat with the list in memory mode (small list) and with a large list in database mode.

### B-910 Old search keys are made again once after the update (T-620)

- Expected: after an update from a version with key file version 1 or 2, the first search of a database playlist makes the keys again (a few seconds on a large list); later searches are as fast as before. Playlists, favourites and progress are not touched.
- Marker: `const val VERSION = 3` in `app/src/main/java/com/ipvio/stream/SearchKeysLogic.kt`
- Test steps (**not device tested**): 1. Install over the previous version with a large playlist. 2. Search a movie: found, the first search may wait a few seconds. 3. Search again: at once. 4. Close and start the app, search: at once. 5. Settings > Diagnostics shows no "Search keys not made again" line.

### B-911 What the search ignores stays ignored (T-620)

- Expected: a trademark or numero sign, an ellipsis, a small raised digit and a circled digit in a title do not get in the way: "title 2" finds "Title™ 2", "alien 1992" finds "Alien³ 1992". Accented and non-Latin titles are found as before.
- Marker: `if (java.text.Normalizer.isNormalized(key, java.text.Normalizer.Form.NFKD)) return key` in `app/src/main/java/com/ipvio/stream/SearchLogic.kt`
- Test steps (**not device tested**): 1. Search a title with an accent ("amelie") and a Russian or Arabic title: found. 2. With the test list, search "title 2" for "Title™ 2": found.

## TESTING
| T620 | Decorative letters in search (T-620): `SearchDecorativeLettersTest`. Rebuild inside the database: device only, steps in B-910 | exists; run with Gradle in the cloud session; not device tested |

## Website
No page affected.

## Manual test steps
The steps of B-909, B-910 and B-911.

## Status
Done in code, not device tested.
