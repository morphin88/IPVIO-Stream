# T-264: Channel-per-group index for Live TV (R3)

- **Status:** done in code; CI result in the final report; not device tested
- **Depends on:** T-263.

## Goal
No full-list passes per group change or recomposition in `LiveTab.kt` and `HomeScreen.kt`. Index "channels per group" and cached group counts, rebuilt only when list, hidden set or order change (reference: `_liveChannelsOfGroup`, `liveGroupCountShown`). Extend the existing `LiveListCache`, do not replace it. Sort order must stay identical.

## Acceptance criteria
- JVM test comparing old and new results (order and counts) on sample data.

## Risks
Stale index after hide/reorder; wrong order.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## What was done

Analysis first (the code, not the reference): per group change `LiveTab` already did **no** pass over the whole channel list when no playlist filter is on: `groups` is the provider group map of the home data, `groups[sel]` is a map lookup, the count of a row is `List.size`. The passes that were left:

1. `HomeScreen.buildHome` split the list and grouped every live channel again (`providerGroups(live)`, then the pass of `keepLiveLists`) on every rebuild of the home data, also when only the genre progress (every 45 s), the trending titles, the adult filter or the start page switch changed.
2. `LiveTab` filtered every group by source on each change of the source selection; the cache kept one entry, so All > 1 > 2 > All filtered four times.
3. `LiveTab` built the category column (sort and de-duplicate all groups, hidden and favourite filters) on every recomposition, and it recomposes for every highlighted category (`hot`), so a held Down key did this work per step. This is work over the groups, not over the channels, but it is the per-group-change cost.
4. `remember(liveAll ...)`, `remember(groupsAll ...)`, `remember(live)` keys are compared by content (`Item` is a data class): when a rebuilt list is equal to the remembered one but another object, every recomposition would compare every channel.

Changes:
- `GroupIndexLogic.kt` (new, pure): `GroupIndex` (channels per group in the category order, `count`, `forSources` memoised for the last three source sets), `GroupIndexLogic.byGroup` / `filterGroups`, `IdentityKey`, `LiveCatLayoutLogic` (the rows of the category column). Ideas from `_liveChannelsOfGroup` and `liveGroupCountShown` (VesperTV); written for this code, nothing ported verbatim, so no licence line. Counts need no cache here: they are list sizes (the reference recounted channels).
- `HomeScreen.kt`: `providerGroups` calls `GroupIndexLogic.byGroup` (same result, one pass instead of `groupBy` + sort; also used for movies and series). New `LiveHomeCache` (last list + category order) gives `buildHome` the live channels and their index; `catReqFor` builds without the cache (it does not use live data and must not evict the entry of the home screen). `sameItems` and `keepLiveLists` return at once for identical objects. `clearHomeCache()` also empties `LiveHomeCache`.
- `LiveTab.kt`: `LiveListCache.groups` now holds the `GroupIndex` of the group map; the source filter comes from `forSources`; `LiveListCache.live` keeps three entries. The category column is `remember(IdentityKey(groups), IdentityKey(genres), IdentityKey(groupsAll), hidden, favourites, own list keys, playlist count, recordings, genre switch, CatOrder.version)` around `LiveCatLayoutLogic.build`. Identity keys for the big lists.
- Not changed: sort order of groups and channels, counts, hidden categories (they only leave the column, as before), favourites, own lists, focus handling, keys, `LiveGenre`, `LiveBundleLogic`, the player, storage, strings.

Risk to watch: a remembered category column that misses an input would show a stale column. Inputs read by the old inline code: the group maps, the genre map, `CatFavs.list`, `HiddenCats.list`, `ChannelLists.lists` (key = id), `PlaylistStore.lists.size`, the recordings row, `LiveSettings.genres`, and the mode and own order of `CatOrder` (both always change `CatOrder.version`). All are keys. `CatOrder.sorted` reads nothing else.

Not done (see TECH-DEBT 24): the pass over all channels when a new `live` list is made (source filter, six genre patterns, id map), the pass of the recently watched row in `LiveHome`.

## Test results
- `GroupIndexLogicTest` 18/18 run locally (bundled Kotlin 2.0.21 compiler + JUnit 4.13.2) with `GroupIndexLogic.kt`, `LiveLogic.kt`, `LiveGenreLogic.kt`. The test holds the old code as functions (HomeScreen `providerGroups`, the LiveTab source filter, the inline category column) and compares order, channels and counts on sample data: several groups, duplicates, empty and unknown groups, a channel without a group, five category orders, source sets of one and several sources, hidden and favourite categories, own lists. A deliberately broken copy of the logic (reversed order, favourites not filtered by hidden) fails 3 of the 18, so the test does detect those errors.
- Parse-level check of `LiveTab.kt`, `HomeScreen.kt`, `GroupIndexLogic.kt` with the same compiler: no syntax error (type errors only, because the Android classes are not on the classpath, so the Compose code is **not type-checked** here).
- behaviour-check: 779 markers; the one marker moved on purpose (B-015 `liveMoveKeys`) is updated in the register. english-check, protected-check, ui-check: clean.
- Gradle, CI and device: see the final report.

## Device test steps (Fire TV / Android TV)
See B-279 in `docs/BEHAVIOUR-REGISTER.md` (13 steps: counts, held Down in the category column, Right / Left / Back, focus restore after the player, hide / unhide, favourite, move and restart, playlist chooser stepping, own lists, genre switch, refresh while open, "Frames:" lines). Entries touched: B-001, B-003, B-015.

## Notes for the next tasks
- T-265 (held keys): the category column no longer sorts per highlighted row, so the held-key work in the category column is the row recomposition itself (`CatRow`), not list building. `LiveHold` and `holdJump` are unchanged.
- T-266 (stable keys): the category rows already have stable keys (`catKeys`); `names` is now one list object per layout, so `remember(names)` and `itemsIndexed(names)` see an identical list while the highlight moves. The `states = listOf(rememberLazyListState() ...)` note of T-263 (TECH-DEBT 22) is untouched.
