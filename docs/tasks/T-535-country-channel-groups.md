# T-535 – Channels of different countries are no longer one channel

## Goal

"UK: ESPN HD" and "US: ESPN HD" were shown as one channel with several qualities, so one of them was missing from the list and the player offered the other country's programme as another quality. Grouping removed the country tag from the name and compared only the language ("en" for both).

## Changes

- `CountryTagLogic.kt`: `ofTitle` reads the country from a tag in a channel name; the existing tables are used.
- `LiveBundle.kt`: channels of one name and language are split by country (channel tag, otherwise the category); `qualities` applies the same rule for the player.
- `PlayerScreen.kt`: the source list of a channel uses `LiveBundleLogic.qualities` (protected area: only the filter for other qualities changed).

## Not changed

Stored data, favourites, the switch "bundle qualities", the order of the qualities, the language detection.

## Acceptance criteria

1. UK and US versions are two rows, each with its own qualities.
2. "DE: RTL FHD", "RTL HD" and "RTL" stay one row when only one country is named.
3. The player offers only qualities of the same country.

## Risks

- With two or more countries of one name, a channel without any country stands alone, because it is not clear where it belongs.
- A country read wrongly from a category name splits a group: more rows, but no channel is lost.

## Documentation

CHANGELOG, B-817, T494.

## Test results

See the pull request.

## Status

Done, waits for the maintainer (visible change).
