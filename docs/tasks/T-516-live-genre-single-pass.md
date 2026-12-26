# T-516 – Live TV genres: one pass over the channels

## Goal
The automatic genres of Live TV are found with less work. Same result.

## Cause (performance audit, checked on `dev`)
`LiveGenre.compute` went over all channels once per genre and matched every category name again for every channel (already in the
background since T-277).

## Changes
One pass; each category name is matched once per genre; the title only where the category gives no hit.

## Not changed
Genres, patterns, order, caching, when it runs.

## Documentation
`CHANGELOG.md` (internal, no register entry: nothing visible changes).

## Test results
`LiveGenreBackgroundTest` compares with the former way (genres, channels, order), with one new mixed case. Gradle unit tests and debug
build: see the commit. No time was measured. Not run: device.

## Status
Done.
