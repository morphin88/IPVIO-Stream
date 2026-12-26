# Audit stage 17: Sports Hub, data and logic

Read on 24 December 2026 at commit `7ce85cab` (`origin/audit/night-2026-12-24`). Reading only, no code change, no build,
no test run, no device.

**Files:** all 28 files of `stage-files.py 17` were read completely. **Not read: none.** Callers in other stages were opened
only as far as a finding needs them (`MainActivity.kt`, `HomeScreen.kt`, `RemoteMore.kt`, `LiveSync.kt`, `LiveMergeLogic.kt`,
`Mem.kt`, `SportHub.kt`, `SportLeague.kt`, `SportMatch.kt`, `SportToday.kt`, `SportSchedule.kt`, `SportChannelShows.kt`,
`SportAllChannels.kt`, `SportUi.kt`).

No crash and no loss of stored user data was found. Live sync writes no sport file (`LiveMergeLogic.CHANNELS`), and a profile
change restarts the process, so the "loaded once" stores of this stage do not mix profiles.

Paths are relative to `app/src/main/java/com/ipvio/stream/`.

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S17-01 | `SportAlerts.kt:49-53`, `255`; `SportWatch.kt:157-166`, `132-139`; `SportData.kt:624-629` | Main thread, work twice | **high** (duration not measured) | A kick-off or score alert matches its game against another list instance than the hub and Home use. All live channels are filtered and indexed again while the user watches, and the main thread can compare the game with every sports channel name | Never run the full scan on the UI thread from the alert path; let both sides use one result for equal lists | low to medium | no |
| S17-02 | `RemoteMore.kt:131`, `142`, `218-224`; `SportWatch.kt:117`, `SportData.kt:594` | Work twice | medium (times not measured today) | The phone remote builds a new live list on every request, so every `sport` or `swatch` request with a game filters all channels and builds the word index again, and throws away the TV's result | One remembered live list (`IdentityMemo`, as `MainActivity.kt:466`) | low | no |
| S17-03 | `SportWatch.kt:60-73`, `221-222`, `235-250`; `SportChannelShows.kt:157-168`; `SportMatch.kt:283` | UI, lost cursor | medium (**unverified** on a device) | Almost every minute the stored hits of all games become invalid and `hitsShown` answers "not known" for a moment: buttons and cells that depend on the hits are removed and built again, with the cursor on them | Return the earlier hits (same list, same hand-picked choice) until the new ones are there | low | no (repair) |
| S17-04 | `RemoteMore.kt:213` (and `210`); `SportData.kt:455-457` | Bug | medium | The phone's "Today" list uses `fetchCurrent`, which returns nothing for team leagues: no football, basketball, NFL, NHL or MLB game ever appears there. "Mine" shows a picked team game only if the hub or an earlier phone list has loaded it | Use `fetch(l, ymd(0))` for team leagues, as the `fav` branch does | low; a few more requests when the tab is opened | no (repair) |
| S17-05 | `SportAlerts.kt:52`; `SportWatch.kt:254`; `RemoteMore.kt:131` | Bug | medium | The hand-picked channels of a game (`ipvio_sportfix`) are loaded only when the Sports Hub or the channel page is opened. An alert or the phone's "Watch" before that ignores them: another channel, or no jump hint | `SportFix.init` in `SportAlerts.init` and in the phone routes | low | no (repair) |
| S17-06 | `SportAlerts.kt:197`, `212-214` | Bug | medium | The alerts ask only for today's scoreboard. After local midnight a running game of yesterday is not asked any more: the score window closes and goal alerts stop. A picked game that ends then, or while the app is closed, stays picked for ever and is asked for again every 30 minutes | Keep asking the day under which a running or picked game was found; drop a pick that yesterday's board shows as finished | low to medium | no (repair) |
| S17-07 | `SportChannels.kt:70-78` | Main thread | medium (not measured) | With the hub's Channels tab, "All sports channels" or Today without games open, all sports shows of 48 hours (the scan was measured at about 34,000) are filtered, mapped and put into two maps with new key strings on the UI thread, every 30 s | Do this inside the background job, keep the last value while it runs | low | no |
| S17-08 | `SportWatch.kt:53-62`, `112`, `117`, `192-196`; `SportData.kt:545-553`, `591-594` | Memory | medium (size not measured) | After one visit of the hub the guide scan, the shows with their folded texts, the word index, the hits and the name caches stay until the process ends. `Mem.trim` does not clear them, and after a playlist change they keep the earlier channels | A `trim()` for both objects, called from `Mem.trim` and on a list change | low | no |
| S17-09 | `SportAlerts.kt:196` | Network, settings | medium, proposal | With "Live results" switched off the hub and the phone ask ESPN for nothing, but the alert loop goes on asking and showing goals | Let the switch stop the loop too, or say on the settings page that alerts have their own switch | low | **yes**, visible: users with the switch off still get alerts today. Maintainer |
| S17-10 | `SportAlerts.kt:200`; `SportData.kt:693` | Network | low, proposal | With one favorite team, a full round asks all 39 team leagues, switched-off ones too, although the settings page says they are not asked. A league that never answers is asked every 30 to 60 s (this second part is known, T-513 "Risks") | Ask only switched-on leagues, plus the league of a team or a picked game | cups are off by default: users would lose alerts they get today | **yes**, visible. Maintainer |
| S17-11 | `SportData.kt:468-492` | Network twice | low | No "request already running": the alert loop, the hub feed and the favorites page can ask the same league and day at the same moment | One shared job per cache key | low | no |
| S17-12 | `SportData.kt:478` | Network, memory | low | Above 300 entries the whole cache is emptied. Browsing many days of the schedule passes that, and today's games are loaded again | Drop the oldest entries only | low | no |
| S17-13 | `SportAlerts.kt:224`, `228` | Bug | low | Kick-off alerts are shown inside the loop (9 s each, one after the other), so several kick-offs delay the next round and the reminders | `launch` as for score alerts, one after the other in a queue | low | no |
| S17-14 | `SportReminderLogic.kt:38-42`; `SportAlerts.kt:129-135` | Bug | low | With 40 reminders, a new one that starts before all others is dropped at once, and the message says "Reminder removed" | Keep the new one, drop the next earliest | low | no |
| S17-15 | `SportData.kt:495` (`hasData`), `508-536` (`normCache`, `normCached`, `keysCached`, `keys`, `has`) | Maintainability | low | Dead code: no caller in `app/src/main` | Remove after a search in the tests | none | no |

## S17-01: alerts and hub use two live lists for one single-slot cache

**Input.** A large playlist (the register and T-336 speak of about 56,600 live channels, about 23,000 of them sports
channels), a favorite team or a picked game, "OK jumps to the game" on (default), then a kick-off or goal alert.

**Path.**

1. The hub and Home work on `data.live`, an `ArrayList` built in `HomeScreen.kt:145` (passed to the hub at `HomeScreen.kt:1284`;
   Home filters it in the background with `SportWatch.prewarm`). The alerts get `liveOf(all)`, another list with the same
   channels (`MainActivity.kt:466-467`, `730`).
2. `SportWatch` and `SportData` keep one result, keyed by the identity of the list (`SportWatch.kt:117`, `158`;
   `SportData.kt:594`, `602`).
3. The alert card calls `jumpTarget` while composing (`SportAlerts.kt:255`), and every OK press calls it again
   (`MainActivity.kt:192`). `resolve` finds no sports channels for this list and starts the filter in the background.
4. `filterSport` publishes the list, **posts `sportReady++` first and builds the index afterwards** (`SportWatch.kt:136-139`).
5. The card is composed again (`sportReady` is a `remember` key). `resolve` now gets the sports channels, and
   `SportData.channelsFor` is on the main thread with no index: `live.filter { matches(g, it.title) }`
   (`SportData.kt:624-629`), which folds every sports channel name (`SportMatchLogic.norm`).

**Why nothing else catches it.** T-279 and T-337 guard the screens with `hitsShown` and `matchPending`; `jumpTarget` and the
key path call `channels` directly. T-322 leaves the old full check on the UI thread until the index exists. With two lists
this is not only the first seconds after the start: it happens again after every hub visit and at the first alert.

**How large.** The index build over 23,377 names, which folds the same names, took 5.7 s on the maintainer's stick
(`T-322` log, `chan-index`). The main-thread scan was not measured; it happens only when the filter ends within the 9 s of
the card. If the filter takes longer, there is no scan, but the jump hint for a channel-name match never shows.
Afterwards the hub finds another list in the slot, shows "searching" and filters once more.

**Proposal.** In `channelsFor`, on the main thread without an index, leave the channel-name hits out and do not cache (as
T-232 does while the channels are not filtered), and let `jumpTarget` ask again on `matchTick`. Hand the alerts the list the
hub gets, or keep the result for equal content. The marker of the T-322 register entry ("the old full check runs there")
changes with it. Test: pure logic for "same content, same result".

## Notes on the medium findings

- **S17-02:** the phone page asks for `sport` when a sub tab is opened and keeps the answer for 30 s
  (`RemoteLogic.kt`, `sportView`). The filter and the index ran 7.4 s and 5.7 s on the stick in the T-336 log (before the
  per-group test of T-336, so the filter is faster now). The work runs on a server thread, not on the UI thread.
- **S17-03:** `setSlots` raises `version` whenever a show has ended or started (`SportWatch.kt:66-72`), which with a large
  guide is nearly every minute; `version` is part of the hit signature (`221-222`). `hitsShown` then returns null
  (`242-250`). Effects from the code: the "other channel" button of the game page disappears (`SportMatch.kt`, `chans`);
  a cell of "All sports channels" with several channels changes from `HubGameCell` to `GameCell` (two call sites,
  `SportChannelShows.kt:158-159`); its open channel window returns early and closes for a moment (`168`). The channel page
  (`WatchPage`) already keeps the last rows and is not affected. Runs only while the hub is open.
- **S17-06:** that a game stays on the board of the day it started is what the schedule assumes too
  (`SportStateLogic.reloads`, T-390). Which day ESPN means with `dates=` for a user outside the US is **unverified**.
- **S17-07:** `current` and `display` (`SportLogic.kt:88-100`) also run the sports-event pattern on every running show.
  Related, lower: the background job before it runs up to 28 patterns per show again on every new `version`
  (`SportChannels.kt:60-68`).

## Known, not repeated

Sports, genre and adult flags computed again per list (`docs/TECH-DEBT.md` 32); ESPN paths of the extra leagues unverified
(T-049c); failed leagues asked every round after a full round (T-513).
