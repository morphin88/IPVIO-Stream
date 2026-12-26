# T-636 Search inside the shown Live TV category

## Goal
A search button that belongs to the Live TV channel list, so that a viewer can type something like "4K UK" and need not scroll. Asked for by
the maintainer on 25 Dec 2026, for release 1.6.

## Decisions
- One search engine: `ChannelSearch.filter`, as in the "Search channels" entry of the category column (every word in name or category, any
  order, at most 300 hits, background thread, 120 ms pause while typing). A new letter now also stops the running pass.
- The same keyboard and panel as that entry. The category column stays on the shown category.
- Button above the channels. Up on the first channel reaches it; a second Up wraps to the last channel, so the wrap of #107 takes one press
  more. From any row: the last entry of the channel menu (hold OK).
- No new texts: "Search channels", "Close" and the empty-page texts exist in all languages, so there is no `DictT636.kt`.
- Hits keep the order of `ChannelSearch` (best name match first), not the order of the list.
- Hidden categories: their channels are no hits under "All channels" and in the genre rows. Favorites, own lists and recordings are
  searched as shown.
- After Back from the player the search is over and the full category shows, with the cursor on the watched channel.

## Affected files
- New: `LiveListSearch.kt`, `LiveListSearchLogic.kt`, `LiveListSearchLogicTest.kt`.
- Changed: `LiveTab.kt` (hook-up only).

## Acceptance criteria
The steps of B-961 pass.

## Risks and limits
- The older "Search channels" entry of the category column is unchanged: it still also finds channels of hidden categories.
- A query with more than 300 hits shows the 300 best ones, without a note.
- The bar takes about one button height from the channel list.
- Lag per letter on a weak Fire TV with 56,000 channels: not measured.

## Documentation
CHANGELOG, BEHAVIOUR-REGISTER B-961, TESTING T511, WEBSITE.

## Test results
- behaviour-check (2302 markers, 0 missing), ui-check, focus-check, untranslated-check, protected-check: clean (25 Dec 2026).
- `testDebugUnitTest assembleDebug` (JDK 25; a session-local Gradle init script used the Google mirror of Maven Central, not committed):
  successful, 4,743 tests, 0 failed, 3 skipped, debug APK built.
- **Not device tested.**

## Status
Implemented, waiting for the device test.
