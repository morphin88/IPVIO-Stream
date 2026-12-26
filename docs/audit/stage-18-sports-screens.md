# Audit stage 18: Sports Hub, screens

Read on 24 December 2026 at commit `359f8a6` (`origin/audit/night-2026-12-24`). Reading only, no code change, no build,
no test run, no device.

**Files:** all 12 files of `stage-files.py 18` were read completely. **Not read: none.** Helpers and callers of other stages
(`SportWatch.kt`, `SportChannels.kt`, `SportData.kt`, the `*Logic.kt` files, `EpgFull.kt`, `Epg.kt`, `HomeScreen.kt`, `Nav.kt`)
were opened as far as a finding needs them. Findings of stage 17 are not counted again.

Critical: 0. High: 1. Medium: 6. Low: 9 (four in the table, five in one line each).

Paths are relative to `app/src/main/java/com/ipvio/stream/`.

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S18-01 | `SportChannelPicker.kt:61-72` | Crash | **high** (rare trigger) | "Assign channel": the search texts are built once and are not built again when the channel list changes. After a playlist refresh with more channels the next search reads past their end | Keep the texts together with the pool they were built for and rebuild them for a new pool | low | no (repair) |
| S18-02 | `SportSchedule.kt:96-97`, `117`; `EpgFull.kt:39-55` | Bug, empty state | medium | The archive search marks a day as done although no channel delivered a guide (offline, provider error, XMLTV not loaded yet). "No games in the archive" then stays until the app is restarted or another game ends | Mark the day done only when at least one guide read had shows; add the guide version to the search key | low | no (repair) |
| S18-03 | `SportUi.kt:424-433`, `SportListLogic.kt:15`; used at `SportSchedule.kt:253`, `SportToday.kt:208`, `316` | UI, lost cursor | medium (**unverified** on a device) | A row of two games has the key of its first game. A game that is added or leaves above moves the games by one place, every row below gets a new key and the focused cell is removed. Happens in the Archive tab while its search adds games, and on "Live" and "Live now" when a game starts or ends | Keep the focused game and ask for the focus again after the list changed (or key rows by position and follow the game) | medium: focus code | no (repair) |
| S18-04 | `SportSchedule.kt:190-191` | UI, lost cursor | medium (**unverified** on a device) | Schedule, past day: `GameCell` and `HubGameCell` are two call sites. When the archive search finds the show of the game under the cursor, the cell is replaced and the cursor is lost | One call site: `HubGameCell` with `line` and `archive` chosen by values | low, keep the touch keys of `GameCell` | no (repair) |
| S18-05 | `SportMatch.kt:253-261` | Bug | medium | A game page opened before the start loads the details once and stops (`state != 1`). The score in the head follows the feed, but statistics, line-up, events and commentary never appear while the page stays open | Restart the loop when `g.state` changes, or wait while `state == 0` | low, one request per 30 s as for a running game | no (repair) |
| S18-06 | `SportChannelShows.kt:164-183`; `SportAllChannels.kt:69`, `92` | Main thread | medium (not measured) | Apart from S17-07, the screen code passes over the whole lists while composing: every 30 s the entries of all sports shows of 48 h are rebuilt, counted, filtered and sorted twice (the title lower-cased in the comparator); the count also runs at every typed letter. "All sports channels" filters and maps all sports channels at every recomposition | Do it in the background job that builds the entries; `remember` the filtered channel list | low | no |
| S18-07 | `SportChannelShows.kt:59-90`, `98-101`; `SportAllChannels.kt:58-68` | CPU, work twice | medium (not measured) | With the Channels tab open, all sports shows are read and grouped again about once a minute (the sport patterns, six kind patterns and a text folding per show). With "All sports channels" open, every sports channel also gets its sport again, up to 28 patterns per channel | Cache per show title and per channel list: sport, kind and folded text do not change between two readings | low to medium, test with a large list: same entries | no |
| S18-08 | `SportHub.kt:381`, `394-405` | UI, focus | low | The game menu rebuilds its rows while open: "Watch live" is missing while the channel hits are computed and then appears at the top. The focused first row changes its meaning under the cursor (reminder becomes "Switch to channel") | Keep the channels known when the menu opened, or key the rows and keep the focus on the same action | low | no (repair) |
| S18-09 | `SportLeague.kt:414-420`, `440` | Bug, stale | low | The league page loads its games once per tab and does not use the newer scores of the feed: a running score stands still while the page is open | Show `current(today)` and load again while a game runs, as `rememberDayGames` does | low | no (repair) |
| S18-10 | `SportLeague.kt:455-462` | Crash, data from outside | low (**unverified** that the service does it) | Row keys are unique only inside one `hubCells` call; `gameList` calls it once per day. Tennis, fights and cricket are not made distinct: the same game key as first game of two days makes the lazy list throw | `games.distinctBy { it.key }` in `gameList` | none | no (repair) |
| S18-11 | `SportLeague.kt:488-490`, `546-549` | UI, feedback and focus | low | Team page without data: "Try again" shows no loading (`done` stays true); when the data arrives the button under the cursor is removed and the cursor is not set again | Reset `done` on retry, focus the tab row after it | low | no (repair) |

## S18-01: channel window, old search texts with a new channel list

**Input.** A game page or channel page, "Assign channel", at least one letter typed (the texts of all channels are built),
then the playlist is published again with more live channels while the window is open (a refresh that runs after the start,
or of another playlist in the selection).

**Path.**

1. `HomeScreen.kt:1284` hands the hub `data.live`; a refresh that changed the channels gives a new list
   (`keepLiveLists`, `HomeScreen.kt:350-354`). `SportHub` builds a new `HubCtx` (`SportHub.kt:214`) and `WatchPage` hands
   `hub.live` on to `ChannelPicker` (`SportWatch.kt:375`).
2. `pool` is keyed by the list (`SportChannelPicker.kt:51`) and is built again.
3. `hay` is keyed by `pool` too, but `produceState` keeps its last value and line 63 builds only while `value == null`.
4. `found` (lines 65-72) is keyed by `pool`: it calls `SportChannelPickLogic.search(p.ordered, h, q)` with the new list and
   the old texts. `search` reads `haystacks[i]` for every index of `ordered`, so a longer list throws
   `IndexOutOfBoundsException` in the coroutine of the composition, which ends the app.

**Why nothing else catches it.** `search` has no size check, and nothing closes the window on a new list. With an equal or
shorter list there is no crash, but each row is matched with the text of another channel.

**Test.** JVM: the pairing of pool and texts as a pure function; `search` with a longer list must not be reachable.

## Notes on the medium findings

- **S18-02:** `EpgFull.get` returns an empty list instead of failing, so `runCatching` changes nothing. `SportArchiveMemory.use`
  (line 96) drops `done` only for another channel list, catch-up version or number of archive channels; leaving and opening
  the tab does not. "Try again" shows only when the results service is down, and it loads the same games, so the day string is
  the same. For M3U playlists `Epg.xtreamApi` is null: an archive tab opened before the XMLTV guide is loaded stays empty.
  Related, small: on today's archive every game that finishes changes `day` and starts the reading of up to 120 guides again.
- **S18-03:** `hubCells` takes `SportListLogic.rowKeys`, "cells-" plus the key of the first cell. The Archive orders by latest
  start, and channels are read one after the other, so games are often added above the cursor. With one column (phone held
  upright, size "Large") the key is per game and the problem does not exist.
- **S18-04:** the search runs for every past day that is opened (`searchesArchive`) and reads up to 120 guides, so hits arrive
  for a long time while the user moves in the list.
- **S18-05:** the loop fetches, then leaves because `SportFeed.latest[g.key].state` is 0; `g.key` does not change at kick-off,
  so `produceState` is not started again. Closing and opening the page helps.
- **S18-06:** how large: the sports scan was measured at about 34,000 shows and the playlist of the register has about 23,000
  sports channels. The number of entries after grouping was not measured. Runs while the Channels tab or the page is open;
  the hub below "All sports channels" stays composed, so both run then.
- **S18-07:** `shows.all` is a new list whenever `SportWatch.version` rises (`SportHub.kt:260-267`, at most once a minute,
  with a large guide nearly every minute); `rememberShowEntries` is keyed by it, although its comment says "once per guide
  reading". All of this is off the UI thread, but it competes with drawing on a stick with four small cores.

## Low, one line each

- `SportMatch.kt:301`, `SportWatch.kt` (page of a game): the main button is removed when a game ends without an archive show, with the cursor on it.
- `SportChannelPicker.kt:74`: the unique keys are built on the UI thread over all shown channels, at every changed search result (up to the whole playlist).
- `SportData.kt:648-650` with `SportToday.kt:292-296`: `isFavGame` normalizes both team names at every call, also inside sort comparators while composing (`normCached` gives the same result).
- `SportSchedule.kt:82-84`: at a cold start the archive pool filters all channels with the slower per-channel pattern while the shared sports filter does the same.
- `SportHub.kt:338-349`: pages opened from pages (team, table, team …) all stay composed with their refresh loops; nothing limits the depth.

## Checked and not a finding

- Keys of the other lazy lists (channel lists, search, news, roster, channel choice): made unique or unique by construction.
- The studio preview cannot be operated (the studio window takes all input), so its invented games cannot set a reminder.
- "Hide results" leaving the score on the game page is documented behaviour (register B-357).
