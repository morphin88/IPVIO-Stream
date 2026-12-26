# T-615 – Search: result rows no longer swap while the cursor moves (audit S12-02)

## Goal
With hits in several categories, Down reaches every result row. Source: `docs/audit/stage-12-search-discover.md`, S12-02.

## Cause
The row order was taken from the focused card (`preview`). Focusing a series moved the series row to the top, so the next
row below was movies again, and Down swapped the two rows for ever.

## Changes
- `SearchRowLogic.order`: the order comes from the hits of the current text only (first movie, else first series, else
  first live channel, else sport), never from the focused card. This is the order shown before anything was focused.
- `SearchRowLogic.firstRow`: Down on the category tiles goes to the top row with hits. Before, a first live hit that is
  also a sport hit put "Sport" on top while Down went to "Live TV" below it, so "Sport" was passed over.
- `SearchScreen.kt` uses both. The large info still follows the focused card.

## Decisions
- "Best hit" stays as before (kind priority, first hit). No new ranking of exact titles across categories: smallest
  change, as the audit proposes.
- Hits that arrive later (portal, programme search) can still put a new row above the cursor, as before. Rows have fixed
  keys, so the cursor stays on its card. The order is not frozen per text.

## Acceptance criteria
Down from the top row passes every row with hits once; no row changes its place because of the cursor.

## Risks
Low. The rows no longer move with the cursor (visible change, approved with the audit packages).

## Test results
- `./gradlew testDebugUnitTest assembleDebug`: successful, 4524 tests, 0 failures, 2 skipped.
- behaviour-check (0 missing), protected-check and english-check (against the start commit 947d3ee: no finding), ui-check,
  focus-check, untranslated-check: passed.
- No device or emulator test.

## Status
Implemented, **not device tested**.

## CHANGELOG
- Fixed: in Search, the result rows no longer swap places while you move down, so all categories can be reached.

## Behaviour register
### B-897 Search: the result rows keep their order while the cursor moves (T-615)
- Expected: the row of the best hit of the typed text is on top; moving through the results never reorders the rows, so
  Down reaches Movies, Series, Live TV, Sport and People (those that have hits).
- Marker: `val rowOrder = SearchRowLogic.order(` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `fun order(movies: Boolean, series: Boolean, live: Boolean, liveInSport: Boolean, sport: Boolean)` in `app/src/main/java/com/ipvio/stream/SearchRowLogic.kt`
- Device test: see "Manual test steps" 1 and 2.
- **not device tested**

### B-898 Search: Down on the category tiles goes to the top result row (T-615)
- Expected: Down on the tiles focuses the first card of the row shown at the top.
- Marker: `val firstKey = SearchRowLogic.firstRow(rowOrder, filledRows)` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Device test: see "Manual test steps" 3.
- **not device tested**

(B-899 is not used.)

## Website
No page affected (no new function, operation or message).

## Manual test steps
1. Fire TV: Search, category "All", a text with hits in movies, series and Live TV (for example "star"). Press Down row by
   row: every row is reached once, and the rows do not change places.
2. Go Up again and Down again, also after scrolling right in a row: the order stays the same.
3. From the category tiles press Down: the first card of the top row is focused.
4. The large info at the top still shows the focused title.
