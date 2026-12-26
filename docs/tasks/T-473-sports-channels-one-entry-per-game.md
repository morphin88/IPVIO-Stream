# T-473 – Sports Hub, Channels: every game once, and a search

## Goal
Task G4 of `docs/redesign/FEEDBACK-2.md`: the same game stood seven times under the upcoming shows, once per channel. Every game once, with its channels to choose from, and a search on the Channels tab.

## What it does
- Shows of the guide (now and next 48 h) are put together in the background (`SportShowGroupLogic`, pure): first by the games of the results service that are already loaded (the hub's own match rule, both teams), else by the two teams read from the title. Same kind of show and starts within 75 minutes only. Shows without two teams join only with the same specific title at the same time.
- One entry: time, title, channel name or "N channels". Several channels: OK opens the choice, Menu asks for which channel to remind.
- Search field with X: team, game, competition, channel; works with the sport keys; Back empties it first.
- Calendar of "All sports channels": several channels are offered in the same choice.

## Affected files
- New: `SportShowGroupLogic.kt`, `SportChannelShows.kt`, `DictT473.kt`; tests `SportShowGroupLogicTest`, `DictT473Test`.
- Changed: `SportChannels.kt`, `SportAllChannels.kt`, `SportMatchLogic.kt` (name lists split into cities and clubs, same content), `SportUi.kt` (row without bell for running shows), `SportHub.kt` (search text kept), `Lang.kt`.
- No stored data, no new request to the results service.

## Decisions (maintainer away, recommended solution taken)
- In doubt two entries stay two.
- The number on the sport keys of this tab counts entries, not shows.
- A reminder on an entry with several channels asks for the channel; if one is set, Menu removes it.
- The calendar uses the channel match of the game page; more than 48 hours ahead there is no channel as before.
- "Today" (fallback list "Sport in the TV guide") is unchanged.

## Risks and limits
- Titles that name teams unusually (abbreviations not in the lists) stay separate entries.
- Without loaded results a title with a dash that is no game is read as two names; it then joins only the same two names at the same time.

## Test results
- `testDebugUnitTest` and `assembleDebug` without failures; grouping 5000 shows took 135 ms on the build machine (not measured on a device).
- Pictures with invented data: seven channels, one channel, choice open, reminder, search with and without hits, X, Back, calendar, weak device, phone landscape.
- Not run: any device, a real guide.

## Status
Done in code and pictures, not device tested. Test steps: B-585 to B-589.
