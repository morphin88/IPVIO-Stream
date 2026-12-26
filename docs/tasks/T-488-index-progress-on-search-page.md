# T-488 – Show the progress of the title index on the search page

## Goal

A complete title index of a large Stalker portal takes hours (about 14,000 pages at one page per second). Only Settings > Playlists
said so. Someone who opens Search should see it there, and see that search works in the meantime.

## Changes

- `CatalogIndexLogic.kt`: `searchNote`, `SEARCH_NOTE`, `SEARCH_HINT`.
- `CatalogIndexUi.kt`: `CatalogIndexSearchNote`; the bar is shared with the line in Settings (`IndexBar`).
- `SearchScreen.kt`: one call in the fixed area below "Last searches", shown while the text field is empty.
- `DictT385.kt`: two texts in 16 languages (written by the assistant, not checked by native speakers).
- `CatalogIndexLogicTest.kt`: the note, its limits and the translations.

## Not changed

- The index itself, the portal search and its progress line, the line in Settings, stored files.

## Acceptance criteria

1. An incomplete index on a Stalker playlist: percentage, time left and bar on the empty search page.
2. No note once the index is complete, and none on Xtream and M3U playlists.
3. The keyboard does not move.

## Risks

- Low: display only. The percentage counts pages, not titles.

## Documentation

- `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-636).

## Test results

- Unit tests: 3,639 run, 0 failed. Debug build made.
- Emulator with the replica mock (2026-12-23): note, bar and suggestions as in B-636, steps 1 and 2.
- Not run: real TV, steps 3 to 5 of B-636.

## Status

Implemented. Visible change: needs maintainer approval (`CLAUDE.md` section 6).
