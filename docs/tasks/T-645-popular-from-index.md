# T-645: trending rows of a Stalker portal also use the title index

## Goal

A Stalker portal loads only a part of each category at the start; the slow title index (T-385) reads the rest, but only the search used it.
A trending film could be found with the search and still be missing in "Popular movies".

## Changes

- `CatalogIndexReadLogic.kt`: `findTitles` and `TitleNames` read the index file once and keep names that contain a trending title as whole words.
- `CatalogIndex.kt`, `StalkerFind.kt` (`trending`): the found entries are parsed, compared by their exact title and added to the list on the
  same path as search hits. Once per app start and list of names.
- `HomeScreen.kt`: starts it 8 seconds after the list is there, not while something plays, in a moment without key presses.
- `HomeDbLogic.kt` (`joinTrend`): with a playlist database the row is read from the database; the added titles are only in memory, so both are joined.
- Tests in `CatalogIndexReadLogicTest` and `HomeDbLogicTest`.

## Not changed

The index itself, the requests to the portal, other playlist types, the rule for the row (trending titles, otherwise top rated).

## Acceptance criteria

- [x] Trending titles that only the index knows are in the row and play
- [x] No request to the portal
- [x] The cursor stays on its card while the lists grow
- [ ] Device check with a large index (B-970)

## Risks

- The rows of Home and Movies are built once more some seconds after the start.
- The time to read a large index (more than 100,000 titles) is not measured on a device. It runs in the background.
- The added titles are also part of the other lists (their category, "All movies"), as search hits are.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-970), `docs/TESTING.md` (T520).

## Test results

- 4,783 JVM tests, 0 failed. Debug build ok. Lint: the 17 existing errors.
- Emulator (Android TV, mock Stalker portal, 109 titles in the index, 10 of them made trending): 14 titles before, 24 after; an added title plays.
- Not tested on a device.

## Status

Implemented; waits for review (visible change).
