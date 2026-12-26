# T-593 Sports Hub data: one result for equal channel lists, games past midnight, less work on the main thread

Findings S17-01, 03, 05, 06, 07, 08, 11, 12, 13, 14, 15 (`docs/audit/stage-17-sports-data.md`). S17-09 and S17-10 stay proposals, S17-02 and S17-04
are in `RemoteMore.kt` (another session).

## Goal
The same channels, games and pages with less work, and the faults of the sports notifications repaired. Look, texts, keys, focus path and stored data stay.

## Checked first

| Finding | Result | Change |
|---|---|---|
| S17-01 alerts and hub filter all channels in turn | Right | `SameList`: one list stands for all lists with the same channel objects in the same order, so hub, Home, notifications and phone share one result. On the UI thread the names are never compared without the word index; the card asks again when the index is there (`matchTick`) |
| S17-03 buttons vanish when the guide version changes | Right in the code, not seen on a device | `hitsShown` returns the earlier channels (same list, same hand-picked channels) until the new ones are there. An empty earlier result is not kept, because its button would be replaced under the cursor |
| S17-05 hand-picked channels not loaded for alerts | Right | `SportFix.init` in `SportAlerts.init`, which runs at the start of the notification loop and in the phone's sport view |
| S17-06 running game lost after midnight | Right | `SportAlertDayLogic`: yesterday's list is asked while a game of that day runs, and once a day for a picked game that is not in today's list |
| S17-07 all shows filtered while composing | Right | `sportShowsOf` runs in the background; the last lists stay until the new ones are there |
| S17-08 memory after a visit of the hub | Right for a change of list | 5 s after a new list everything that holds channels of an earlier list is freed. The guide shows move to the new channel objects (same id), so an alert still finds its channel. **No call from `Mem.trim`**, see "Decisions" |
| S17-11 the same request twice | Right | `OneFlight`: one request per league and day at a time, also a failure is shared |
| S17-12 whole score store emptied | Right | Only the lists loaded longest ago leave |
| S17-13 kick-off alerts hold up the loop | Right | A queue shows them one after the other beside the loop |
| S17-14 new reminder dropped in a full list | Right | The new one stays, the earliest of the others leaves |
| S17-15 unused functions | Right | `hasData`, `normCached`, `keysCached`, `keys`, `has` and their stores removed, also `matches`, which had no caller after S17-01 |

## Decisions
- **S17-08, `Mem.trim` not used.** It runs at every way out of the app, not only when memory is short. Freed guide shows would cost a kick-off alert its
  "OK jumps to the game" when only the TV guide names the channel, until the hub is opened again, and freed sports channels would bring back the filter
  during playback (S17-01). `Mem.kt` is unchanged. Clearing on a real shortage only would need its own call in `MainActivity.onTrimMemory`.
- **S17-06, limits.** A picked game that ended two or more days ago while the app was closed stays picked, because the stored key holds no date. A
  favorite team's game that already ran before midnight is not found when the app is started after midnight: that would need one more request for each of 39 leagues.

## Affected files
- `SportAlerts.kt`, `SportWatch.kt`, `SportData.kt`, `SportChannels.kt`, `SportReminderLogic.kt`
- new: `SportSameListLogic.kt`, `SportLoadLogic.kt`, `SportAlertDayLogic.kt`; tests `SportSameListLogicTest.kt`, `SportLoadLogicTest.kt`,
  `SportAlertDayLogicTest.kt`, `SportShowsOfTest.kt`; one test more in `SportReminderLogicTest.kt`
- `SportChannelShows.kt` and `SportMatch.kt` needed no change: both read `hitsShown`

## Risks
- With other playlists chosen for the Sports area than for the whole app, hub and notifications have different lists and still filter in turn.
- Comparing two equal lists takes one pass over the objects, once per new list object, possibly on the UI thread (no text is read). Not measured on a device.
- "Watch" pressed in the moment between the end of the filter and the end of the index can open the channel page instead of the channel, as it already did
  while the filter was running.
- After a change of filter the Channels tab shows the earlier shows until the background job is done.
- Which day the results service means with `dates=` outside the US is unverified.

## Test results
**Verified:** `testDebugUnitTest assembleDebug` on the code of this branch: 4,351 tests, 0 failed, 2 skipped, debug APK built.
`protected-check.sh origin/dev`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`, `english-check.sh`: clean. `behaviour-check.sh`: 2,063 markers,
2 missing, the ones of B-252 and B-384 that are replaced below. The markers of B-873 were looked up in the code.

**Not verified** (testing was stopped by order of the maintainer, a contributor takes over):
- **No comparison of pictures before and after.** The Channels tab and Today without games now compute their lists in the background; that they look the
  same is known from the code and `SportShowsOfTest` only. Seven sport tests of the picture tool ran with the new code and drew their pictures, but
  without a TV guide, and the pictures were not looked at; the old code was not drawn.
- Nothing ran on a device. The notification loop (midnight, kick-off queue), `listChanged`, the earlier channels in `hitsShown` and the shared request in
  `SportData.load` have tests only for their pure logic, not for the wiring.

**To go on with the pictures:** `docs/redesign/tools` is out of date in two places, both need a corrected copy in `$SHOT_DIR/extra`:
`AppShotTest.kt.txt:54` casts `MetaRepo.provMem` to `MutableMap`, it is an `LruCache` since T-587. `SportShotTest.kt.txt:83` calls `Xmltv.publish` with six
values; it takes `(Job?, EpgCacheLogic.Data, String?)` since T-566, and the job must be the active one of `Xmltv.load`, with null nothing is published.
Then compare `cha empty fail all all1 match over phall` with the commit before this branch (`d3377428`).

## Status
Done in code; pictures not compared, not device tested. Handed over to a contributor.

## Texts for the shared files

### CHANGELOG.md
- Sports Hub (T-593, B-873): a kick-off or score alert during playback no longer filters all channels again after a visit of the Sports Hub, and never compares the game with every sports channel name on the main thread. Not measured on a device.
- Sports Hub (T-593, B-873): the buttons for other channels of a game no longer disappear for a moment when the TV guide moves on.
- Sports notifications (T-593, B-873): a game that runs past midnight keeps its score window and score alerts, and a picked game that ended after midnight is removed from the picked games.
- Sports notifications (T-593, B-873): channels you assigned to a game by hand count for alerts and the phone page also before the Sports Hub was opened. Several kick-offs at once no longer delay reminders and scores. With 40 reminders, a new one is kept even if it starts first.
- Sports Hub (T-593, B-873): the shows of the Channels tab are sorted in the background, the same scores are requested once at a time, and channels of an earlier playlist are freed from memory. Not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
### B-873 Sports Hub data and notifications: one channel search, games past midnight (T-593)

- Expected (same results): every game shows the same channels in the same order as before. Hub, Home and notifications use one search over the channels when their lists are equal. On the UI thread the channel names are never searched without the word index; the alert card shows "OK jumps to the game" as soon as the index is ready.
- Expected (cursor): when the TV guide moves on, the channel button of a game page, a game with several channels in "All sports channels" and its open channel window stay as they are until the new channels are found.
- Expected (notifications): a running game of a favorite team or a picked game keeps its score window and alerts after midnight until it ends; a picked game that ended yesterday is removed. Channels assigned by hand come first for an alert, also when the hub was not opened since the start. Several kick-offs show one after the other and hold up nothing. A new reminder is kept, also in a full list of 40.
- Expected (memory): a few seconds after a new channel list, no channel of the earlier list is kept; a game still finds its channel from the TV guide without opening the hub again.
- Marker: `private fun sigOf(live: List<Item>): Int = SigOnce.sigOf(System.identityHashCode(lists.of(live)), live.size)` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `if (named == null) { matchTick; return out.distinctBy { it.ch.id } }` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`
- Marker: `set(v) { field = v; SportWatch.listChanged(v) }` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `if (days.asksYesterday(l, ymd, yesterday, picked, mine.map { it.key }, allOk))` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `launch { for (a in kickOffs) post(a, 0) }` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `SportFix.init(c)   // T-593` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `value = withContext(Dispatchers.Default) { sportShowsOf(all, nowSec, filter.sports, filter.favOnly) }` in `app/src/main/java/com/ipvio/stream/SportChannels.kt`
- Marker: `stored(key, maxAgeMs) ?: flight.get(key) { stored(key, maxAgeMs) ?: request(l, key, ymd) }` in `app/src/main/java/com/ipvio/stream/SportData.kt`
- Test steps (**not device tested**, Fire TV first, large playlist): 1. Open the Sports Hub, wait for the play icons, leave it and play a channel. When a favorite team kicks off or scores, the picture and the remote stay smooth, the card shows the hint and OK opens the channel. 2. Open a running game with several channels, put the cursor on the button with the channel names and wait 3 minutes: it stays there. 3. "All sports channels", a game with several channels, open its channel window and wait 2 minutes: it stays open. 4. Assign a channel to a game by hand, close the app completely, start it and wait for the alert without opening the hub: OK opens the assigned channel. 5. Pick a game that runs past midnight for the score window: the window stays after midnight, score alerts come, and after the end the game is gone. 6. Channels tab: choose a sport and "Favorites" there and back: the same shows as before. 7. Reload the playlist, wait for an alert without opening the hub: OK still opens the channel. 8. A reminder for a show in a full list of 40: "Reminder set".
- Status: JVM `SportSameListLogicTest`, `SportLoadLogicTest`, `SportAlertDayLogicTest`, `SportShowsOfTest`, `SportReminderLogicTest`; **not device tested**.

**Older entries, markers replaced:**

B-252 (T-232), the card asks again on one more signal. New line:

- Marker: `remember(a, SportWatch.version, SportWatch.sportReady, SportWatch.matchTick) { SportAlerts.jumpTarget(a) }` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`

B-384 (T-337), the earlier channels are returned instead of nothing. New line:

- Marker: `if (matchPending(live)) { startFilter(live); return earlier }` in `app/src/main/java/com/ipvio/stream/SportWatch.kt`

B-376 (T-322), text only: "until it exists, the old full check runs there as before" becomes "until it exists, matches by channel name are left out there and added when it is ready (T-593)".

### docs/TESTING.md
| T473 | Sports Hub data and notifications (T-593): `SportSameListLogicTest` (60,000 channels: equal lists filtered once, another load is another list, shows move to the new channels), `SportLoadLogicTest` (one request at a time, a failure is no lasting answer, only the oldest lists leave), `SportAlertDayLogicTest` (running game past midnight, picked game looked for once a day, no answer changes nothing), `SportShowsOfTest` (same shows and order as the old code over 4,000 shows), `SportReminderLogicTest` (new reminder kept in a full list). Device steps: B-873 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-593 (B-873, TESTING T473): hub, Home and notifications share one channel search, games past midnight, no channel of an earlier list in memory. Open: every device step of B-873; nothing measured on a device; S17-02 and S17-04 (`RemoteMore.kt`); S17-09 and S17-10 are proposals for the maintainer; the limits in the task file.
