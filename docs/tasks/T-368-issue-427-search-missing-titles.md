# T-368 – Issue #427: search misses titles that exist in the subscription

Status: **IMPLEMENTED, approved by the maintainer; not compiled with Gradle, not device tested.**

## Implemented (causes 1, 3 and 4; cause 2 not done)
- `SearchIndex.norm` (`SearchLogic.kt`): leaves out every character that is not a letter, digit or mark; "&" becomes "and"; ø æ œ ł đ ı folded. Key and typed text use the same function.
- `SearchKeysLogic.VERSION` 1 to 2: old key files are refused by `open`.
- `Catalog.rebuildKeys` (called from `Catalog.search` when no usable file opens): writes the file again from `SELECT rowid, kind, title FROM item WHERE kind IN (1, 2) ORDER BY rowid` with the same stamp, temp file then rename. Streams the rows. Fixes the risk named below: without it a version bump would have left the search empty.
- Cause 2 (words in any order) is left out: it changes the ranking and hit counts more and was only an optional step of the plan.
- Tests: `SearchLogicTest` +4 (English names), `SearchKeysLogicTest` line expectation, `ParseFastLogicTest.searchKeyOfPlainTextIsUnchanged` now compares with the old folding plus the new step.
- Register B-417, TESTING T228, CHANGELOG.

## Goal
Find out from the code why a movie or series that is in the playlist is not found by the search, while other players find it.

## Reporter data (issue #427)
Some movies and series are not found by the app's search; other players find them with the same playlist. Source type, example title and category are **not given**.

## How the search works (verified in the code)
- Movies and series (database mode, default): `SearchDb.find` (`BrowseDb.kt`) asks the packed key file `pl_<key>.keys` (`SearchKeysLogic`). Memory mode and live channels: `SearchIndex.find` (`SearchLogic.kt`). Both use the same key: `SearchIndex.norm(title)` and the same rule: the whole typed text must appear as one piece anywhere in the key (substring).
- `SearchIndex.norm`: lower case, accents taken apart (NFD) and removed, "ß" to "ss". Nothing else.
- Typo pass (`FUZZY_BELOW` 3, `maxErrors` 1 or 2): only when fewer than 3 hits and the text has 4 or more characters.
- After the hits: filters of the lists (`PlaylistStore.shownFilter`: adult filter, hidden "broken" links, ignored categories, hidden languages, private categories), one card per title and language (`firstPerKey` on `mk` = kind, lower-case title, year), merge of language versions (`LangVersions.merge`, this is issue #436, not touched here).
- Limits: `SearchDb.MAX_HITS` 2000 per kind; a result row shows 60 cards, "Show all" opens the full list; minimum text length 2.
- Loading drops only: entries without a numeric id or without a name (Xtream, `XtreamLogic.movieEntry/seriesOf`), separators (M3U), categories the user left out in the content choice, and Stalker titles the first load did not deliver (already handled by T-356, T-358, T-363, T-365).

## Causes that can be proven from the code
1. **Punctuation and spacing are not folded (strongest candidate).** The key keeps ":", "-", "'", "&", ".", "," and double spaces. Typed text must match them exactly. Examples that cannot match today: "mission impossible" for "Mission: Impossible", "spiderman" or "spider man" for "Spider-Man", "schindlers list" for "Schindler's List" (also the typographic apostrophe U+2019 against "'"), "tom and jerry" for "Tom & Jerry", "se7en" for "Se7en: ..." variants, "wall e" for "WALL·E". Other players ignore such characters.
2. **Words must be contiguous and in order.** "matrix reloaded" finds "The Matrix Reloaded", but "reloaded matrix" or "lord rings" does not. Many players match every typed word separately.
3. **Xtream names with a comma.** `XtreamLogic.name` replaces "," by the look-alike "‚" (U+201A) so that parsing keeps the whole name. A typed comma ("Twilight, chapitre 2") never matches it.
4. **Letters that NFD does not take apart** stay as they are: "ø", "æ", "œ", "ł", "đ", "ı". Typing "Amelie" finds "Amélie" (works), but "Lodz" does not find "Łódź" ("ł" stays), "Mobius" not "Møbius" and so on.
5. Typo pass is off with 3 or more hits, so a misspelled title next to unrelated hits is not forgiven (by design, listed for completeness).

Not proven (needs reporter data): a title that is classified as a channel instead of a movie (M3U entry without "/movie/", without a video file extension and in a category not recognised as video; it then shows under the Live TV hits, not Movies), titles removed by the user's own filters (adult filter hits the words "xxx", "sex", "18+", "adult" in a category name; ignored categories; hidden languages; content choice at load), a list that was only partly loaded.

## Information to ask the reporter for
1. Source type (Xtream login, M3U address, Stalker portal) and the app version.
2. One example title exactly as another player shows it, and what was typed.
3. Its category name and whether that category is visible under Movies or Series.
4. Settings: adult filter, "hide broken links", ignored categories, hidden languages, content choice at load.
5. Does the title appear under Live TV in the search results, or when browsing its category?

## Proposed fix (needs approval, nothing implemented)
Fold the key and the typed text the same way in `SearchIndex.norm`: replace every run of characters that are neither letter nor digit by one space, trim, and map "&" to a space-separated form; add the few letters NFD keeps (ø, æ, œ, ł, đ, ı). Optional second step: when the whole-text match finds fewer than 3 hits and the text has several words, also accept titles that hold every word (any order).
Affected files: `SearchLogic.kt` (norm and find), `SearchKeysLogic.kt` (VERSION 1 to 2), tests `SearchLogicTest.kt`, `SearchKeysLogicTest.kt`, register entry, CHANGELOG.

## Risks (why this stops at a plan)
- `norm` also writes the stored key file `pl_<key>.keys` (cache format, CLAUDE.md section 5). Old files hold old keys; a new query would not match them, so `SearchKeysLogic.VERSION` must be raised. A file of another version is ignored (`open` returns null); what happens next in the database mode (search without keys until the next full load, or a rebuild at start) is **unverified** and must be read in `Catalog.kt` and `PlaylistStore.kt` before the change.
- Visible effect on every user: more hits for short texts (for example "se" or "man" now also match across punctuation), so the "2000 per kind" cap and the 60-card rows are reached sooner. Hit order is playlist order, not relevance.
- `norm` is shared with `WordSuggest`-style features and `CreditsLogic` has its own `norm` (not touched).
- Only pure Kotlin JVM tests are possible here; Gradle and device tests are not run in this environment.

## Acceptance criteria (after approval)
- The examples under cause 1 and 4 are found; every title that was found before is still found (test over a list of sample titles).
- Key file of the old version does not break the search (fallback or rebuild, checked on device).
- Register entry added, CHANGELOG entry, `behaviour-check.sh` passes.

## Test results
Ran: the folding of `SearchLogic.kt` compiled with kotlinc 2.0.21 outside Gradle against a stub `Item`: 13 checks (examples of causes 1, 3, 4, old titles, Cyrillic, punctuation-only text) passed.
Not run: Gradle, the JVM tests of the repository, device tests. `Catalog.rebuildKeys` and the changed tests are not compiled.
