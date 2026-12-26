# T-583 Search: dead keys, portal search after a cancel, less work while the portal adds hits

Findings S12-01, 03, 04, 06, 08, 13, 15, 21 (`docs/audit/stage-12-search-discover.md`). Register entry B-863, TESTING row T463.

## Goal
Down and Up in Search always do something when there is something to reach, a cancelled portal search can run again, and hits added by the portal
neither move the cursor to another title nor start work that has nothing to do with them. Look, texts, order and keys stay as they are.

## Cause and change

| Finding | Cause (from the code) | Change |
|---|---|---|
| S12-01 | `requestFocus()` returns false when its target is not on screen; the code only looked for an exception. The "recently watched" rows had no target at all | The returned value counts. When it is false, the list and the row go to their start and the focus is asked for again. The first "recently watched" row is the target when nothing is typed; with "Sport" and nothing watched it is the button "Open Sports Hub" |
| S12-03 | The same for Down on "Show all" of a shifted row | Same; one try at a time while the key is held |
| S12-04 | The same for Up on the number row: the first suggestion always counted as reached | First suggestion, else first recent search. With neither the key stays taken as before: tried without that, and the cursor jumped to the category tiles, which B-013 rules out |
| S12-06 | The text was marked as searched before the title index was read; a cancel there left the mark | `SearchMarkLogic.marked` takes the mark back when the search does not come to its end |
| S12-13 | The search by name stopped only for a new text | It also stops at its next request when Search is left |
| S12-08 | Every 20 categories the list is a new object, and everything keyed on it was made again | Database mode: the same live channels stay the same object, so their search index is kept. Both modes: the programme search runs again only for other live channels. The language index is made once at the end of a portal search (also when it is cancelled) |
| S12-15 | "Recently watched" was keyed on the number of entries | Keyed on the ids |
| S12-21 | Result cards had no key | Unique keys. With the cursor in the row its card stays; a title replaced by another language version keeps the cursor in its place. Without the cursor the row keeps its position, as before |

Not right in S12-15: "in database mode titles outside the window are missing". Titles of the history are kept in memory there (`userRefs`, `adopt`), and
Home does not read them from the database either. Nothing changed for it.

## Left as it is (S12-08)
- Memory mode: the search index holds all titles, so it is still made again after every 20 categories that bring new titles.
- Word suggestions and "Recently watched" are still made again: new titles belong to them.

## Affected files
`SearchScreen.kt`, `StalkerFind.kt`, `SearchRowLogic.kt` (new), `SearchMarkLogic.kt` (new); tests `SearchRowLogicTest.kt`, `SearchMarkLogicTest.kt` (new);
`docs/redesign/tools/SearchFocusTest.kt.txt` (new, remote keys on the real search screen).

## Risks
- Low for the keys. S12-21 is the largest part: a row of result cards now follows its keys. A row reaches beyond 60 cards while the cursor stands on a card
  that added hits moved further back.
- Language index: until the end of a running portal search a title found by it is known through the list of found versions only.

## Test results
- Remote keys on the real `SearchScreen` (Robolectric, not a device), before and after. Before: Down on the tiles with nothing typed, with a shifted row
  and on "Show all" stayed where it was; Up with recent searches too; ten hits added in front changed the title under the cursor. After: each reaches
  its target, and the cursor stays on its title with 10 and with 80 hits added in front. Seven of eight compared pictures are identical; the
  eighth shows the title the cursor now stays on.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,190 tests (13 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,982 markers, 0 missing, without the new ones), protected-check, ui-check, focus-check, untranslated-check clean; english-check TEXT, COMMENT and UI 0.
- Not run: device, a real portal, database mode. S12-06, 08 and 13 are covered by logic tests and by reading only. No time was measured.

## Proposals (visible, not done)
- Up on the number row without suggestions and recent searches: to the search field instead of nothing.

## Texts for the shared files

### CHANGELOG.md
- Search: Down on the category tiles and on "Show all" reaches the first card again, also when the row is shifted or nothing is typed; Up on the number row reaches the recent searches (T-583, B-863).
- Search: when the portal adds hits, the cursor stays on its title (T-583, B-863).
- Search on a portal: a search that was cancelled can run again with the same text, and leaving Search also stops the search by name (T-583, B-863).
- Search on a portal: hits added in steps no longer start the programme search again, and the language index is made once instead of after every step; not measured on a device (T-583, B-863).

### docs/BEHAVIOUR-REGISTER.md
### B-863 Search: no dead keys, the cursor stays on its title, a cancelled portal search runs again (T-583)

- Expected: Down on a category tile goes to the first card of the results (nothing typed: of "Recently watched"), also when the row is shifted sideways or the list is scrolled down. Down on "Show all" goes to the first card of its row. Up on the number row goes to the first suggestion, else to the first recent search, never to the category tiles. Hits that are added while the cursor is in a row do not change the title under the cursor; a row without the cursor keeps its position. A portal search that was cancelled (Search left, text changed) runs again when the same text is typed again.
- Marker: `val target = if (!typed && histKey.isEmpty()) hubBtn else (if (selectedEmpty && q.length >= 2) noHitsBtn else firstRes)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `if (!focusOk(firstCard) && downJob[0]?.isActive != true) downJob[0] = sc.launch {` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `onUp = { focusOk(firstSugg) || focusOk(firstHistory); true }` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `itemsIndexed(cards.items, key = { i, _ -> cards.keys[i] })` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `value = q to progHits(liveList, q)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `return SearchMarkLogic.marked(` in `app/src/main/java/com/ipvio/stream/StalkerFind.kt`
- Marker: `{ latest == lower && job.isActive }` in `app/src/main/java/com/ipvio/stream/StalkerFind.kt`
- Test steps (**not device tested**): 1. Search with watched titles, nothing typed: Right to the tiles, Down: the first "Recently watched" card. 2. Type a text with many hits, go far to the right in the first row, Up to "Show all", Down: the first card. 3. Go far to the right again, Back, type another text, Right to the tiles, Down: the first card. 4. Empty field with recent searches, Up on "1": the first recent search. 5. Portal playlist: search a common word and stand on a hit while the portal search runs: the cursor stays on that title, further hits appear. 6. Leave Search while the portal search runs, come back, type the same text again: the portal is searched again. 7. Watch a channel, open Search: it stands first in "Recently watched".

### docs/TESTING.md
| T463 | Search keys, cards and portal search (T-583): `SearchRowLogicTest` (where the list is looked through, card keys with hits added in front, more than 60, replaced title, repeated channel, kept list of live channels with 60,000 channels), `SearchMarkLogicTest` (cancelled, failed, finished search). `docs/redesign/tools/SearchFocusTest.kt.txt` presses the remote keys on the real search screen (run with `shots.sh '*SearchFocus*Test'`, not in CI). Real portal and database mode: device only, steps in B-863 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-583 (B-863, TESTING T463): dead keys in Search repaired, the cursor stays on its title when the portal adds hits, a cancelled portal search can run again, less repeated work per step of a portal search. Open: every device step of B-863; in the memory mode the search index is still made again after every step; proposal for Up on the number row without suggestions.

## Status
Done in code, not device tested.
