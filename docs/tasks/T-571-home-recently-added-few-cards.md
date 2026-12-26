# T-571 Home: "Recently added" reads only the cards it needs

Finding S5-02 (`docs/audit/stage-5-parser-database.md`). Register entry B-851, TESTING row T451.

## Goal
Database mode, playlist without added dates (M3U, Stalker): the Home rows "Recently added" are chosen without reading and holding every
movie and series card, and are not chosen again when only genres were found. Same titles, same order.

## Cause (from the code, not measured on a device)
- Without dates the row takes one title of each provider category in turn. `HomeDb.newest` read every card in blocks of 500 and kept all of
  them for that (60,000 titles: 120 reads, 60,000 cards held).
- `HomeDb.lists` builds everything again when the number of titles with metadata or `Classifier.version` changes, on a first evening up to
  once every 45 s. The two rows do not depend on either.

## Change
- New `HomeNewestLogic`: first the category of each row number (index only, the existing read `Catalog.browseIds` once per category), then
  the cards that can be in the row: the next titles of the categories that come first, more only where a title is filtered out. At most
  500 cards are held at once. A category that is hidden by its name (adult, ignored, private) is not read at all.
- The step that finds out whether the list has dates starts with 80 cards instead of 500, so a list with dates reads fewer cards too.
- `HomeDb.lists` keeps the two rows as long as database and filters (`ViewFilters`: profile, playlist, adult titles, private and ignored
  categories, hub switches, languages, broken links, refreshed list) are the same. They are never kept while titles are hidden from Home
  because they belong to the Anime or Kids hub, or while broken titles are hidden: both decide per title from data that changes without a
  new version. Then they are chosen again exactly as often as before.

No change of the database, of a file format, of `HomeScreen.kt` or `Catalog.kt`.

## Affected files
`HomeDb.kt`, `HomeNewestLogic.kt` (new), test `HomeNewestLogicTest.kt` (new).

## Acceptance criteria
Steps of B-851 pass.

## Risks
- Low to medium: the order must stay equal. The test compares with a copy of the old loop.
- One small index read per category instead of 120 card reads. With very many categories this is many small reads; not measured on a device.
- A category in which the hub hides every title is still read to its end, because only the title tells. Never more cards than before, apart
  from at most one block that is read twice.

## Test results
- `HomeNewestLogicTest` (7 tests): old loop and new choice give the same titles in the same order in every generated case. In the lists of
  60,000 titles without dates (about 45,000 left after the language versions) fewer than 2,000 cards were read in at most 20 steps, plus
  the titles of a category that the hub hides title by title.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,001 tests (7 new), 0 failed, 2 skipped; debug build ok. After that only
  the test class was made faster and run again: 7 passed.
- behaviour-check (1,885 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: device. The database reads and the wiring in `HomeDb` have no JVM test (Android database). No speed was measured. No pictures: no
  file with composables changed.

## Texts for the shared files

### CHANGELOG.md
- Home with a large playlist without added dates (M3U, Stalker): the rows "Recently added" read only the titles they need instead of every movie and series, and are not chosen again while genres are being detected. Same titles and order; not measured on a device (T-571, B-851).

### docs/BEHAVIOUR-REGISTER.md
### B-851 Home "Recently added" from a few cards of the database (T-571)

- Expected: in database mode the rows "Recently added" hold the same titles in the same order as before (#219): with added dates the newest titles, without dates one title of each provider category in turn. Private, ignored, adult and hub titles and other language versions stay out as before. The rows stay the same while genres are detected and change at once with the playlist, the shown languages, adult titles, private or ignored categories, the hub switches and "hide broken titles". While hub titles or broken titles are hidden, the rows are chosen again with every rebuild of the database lists, as before.
- Marker: `return HomeNewestLogic.row(ids, NEW_ROW, lanes, read, keep) { it.added }` in `app/src/main/java/com/ipvio/stream/HomeDb.kt`
- Marker: `val keptNew = newFor?.let { f -> last?.takeIf { it.newFor == f }?.lists }` in `app/src/main/java/com/ipvio/stream/HomeDb.kt`
- Marker: `if (hubRule || brokenHidden) null else listOf(db, filters)` in `app/src/main/java/com/ipvio/stream/HomeNewestLogic.kt`
- Test steps (**not device tested**): 1. A large M3U or Stalker playlist without dates: "Recently added" on Home, Movies and Series shows the same titles as the version before. 2. Stay on Home for some minutes while genres are detected: the rows do not change, the remote reacts at once. 3. Make a category private whose title is in the row, go back to Home: the title is gone; make it public again: it is back. 4. The same with an ignored category, with adult titles off on the home pages and with another choice of languages. 5. Turn "Show anime only in the Anime hub" on: anime titles leave the row. 6. Refresh the playlist: new titles appear. 7. An Xtream playlist with dates: newest titles first, as before.

### docs/TESTING.md
| T451 | Home "Recently added" from a few cards (T-571): `HomeNewestLogicTest` compares with a copy of the old loop: 60,000 titles without dates and with few, half and all dates, 1 to 600 categories in blocks and mixed, several languages per title, every mix of adult, private, ignored and hub filters, unreadable rows, fewer titles left than the row holds; the number of cards read stays small; an adult category at the end of the playlist is not read; when a kept row is dropped. The database reads themselves and the wiring in `HomeDb`: device only, steps in B-851 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-571 (B-851, TESTING T451): the Home rows "Recently added" of a playlist without dates read only the cards they need and are kept while genres are detected. Open: every device step of B-851, the effect is not measured.

## Status
Done in code, not device tested.
