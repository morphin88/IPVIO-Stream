# T-640: genre rows of Live TV > Home show a channel once

## Goal

The rows by genre on the Home page of Live TV showed HD, FHD and 4K of one channel as separate cards, although the channel list and the
"Live TV" row of the start page (T-633) group them. The 40 cards of a row held far fewer different channels.

## Change

- `HomeLiveRowLogic.kt`: `genre()` groups the first 160 channels of a genre with `LiveBundleLogic`, then cuts to 40 cards.
- `LiveTab.kt` (`LiveHome`): genre rows, and "All channels" of a list without genres, use it. A row is grouped when it is composed.

## Not changed

"Recently watched" and "Favorites" (they show what was watched or chosen), the channel list, the setting "Bundle channel qualities".

## Acceptance criteria

- [x] Qualities of one channel are one card, the best version
- [x] Regions stay apart
- [x] With the setting off every version has its card (JVM test)
- [ ] Device check (B-965)

## Risks

- Channel up and down in the player now follow the cards of the row, so they no longer step through the qualities.
- Up to 160 names per visible row are compared on the main thread; the names are kept afterwards. Not measured on a device.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-965), `docs/TESTING.md` (T515).

## Test results

- 4,763 JVM tests, 0 failed. Debug build ok. Lint: the 17 existing errors.
- Emulator (Android TV, mock provider with 232 channels): rows, regions, cursor right and down.
- Not tested on a device, nor with a large portal list.

## Status

Implemented; waits for review (visible change).
