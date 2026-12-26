# T-555 Root effects compare lists by identity, indexes return after Home, old requests end

Findings S1-02, S1-03, S1-05, S1-06, S1-07, S1-09, S1-12 (`docs/audit/stage-1-start.md`).

## Goal
Less work on the main thread at every list change and after every return to the app, and no playback that starts by itself.
Nothing looks different.

## Decision per finding

| Finding | Holds? | Done |
|---|---|---|
| S1-02 every effect compares the whole list | yes, and twice per effect (measured below) | yes |
| S1-05 indexes gone after Home or standby | yes | yes, with one exception in the database mode |
| S1-06 a reminder starts its channel again | yes | yes |
| S1-07 a request waits for ever | yes | yes |
| S1-09 no device lines with the profile picker | yes | yes |
| S1-12 `liveMemo` used from two threads | yes | the thread, not the filter on the main thread |
| S1-03 read the list behind the profile picker | yes | **left out**, see below |

## Cause and change (all in `MainActivity.kt`)
- **S1-02:** `snapshotFlow` compares the new value with the last one, `distinctUntilChanged` does it again. `Item` is a data class, so
  both go title by title until the first difference: 22 passes for 11 effects, up to the whole list. The flow now carries `ListRun`
  (new, `RootEffectLogic.kt`), which is equal only for the same list object. The one comparison by content stays where it was, at the
  write in the store (`rawChannels`), so an equal list still does not start the effects.
- **S1-05:** `Mem.trim` runs on every way out of the app (level `UI_HIDDEN`). `onStart` sees that it ran and counts `indexRun` up; the
  effect that builds the movie source index runs again for the same list, with the same delay, start queue and calm moment as for a
  new list. The channel index moved into this effect: as an effect of its own it could be dropped by the `ScreenCaches.clear()` next to
  it when a list came without a load.
- **S1-06:** same guard as for Watch Next (`honourOnCreate`), and the extra is taken off the intent.
- **S1-07:** a request ends after 5 minutes in which a list is shown and no load runs, in any case after 2 hours. Loading does not
  count, so a slow first load cannot end it. Standby does count. The limit also ends a request that waits, not only at the next list
  change.
- **S1-09:** the condition `!pick` is gone. `ExitInfo.kt` is unchanged. Nothing it reads belongs to a profile.
- **S1-12:** the live list is taken on the main thread and handed to the background.

## Left out
- **S1-03.** The gain is large only on weak devices, and there it is not clearly safe: the whole list would be in memory for as long as
  the picker is open, which has no end (TV left at the picker, Home pressed there). On a device with 1 GB such a process is the first
  one that the system ends. On stronger devices the read is short, and the change needs a new start path: the picker composes while the
  list thread fills Compose state, and a choice made before that is done could open "Add playlist" (the fault of T-285a).
- **S1-05, database mode:** the movie source index is not built again after a return. `Sources.use` also drops the sources that an open
  detail page has read from the database, and Play would then offer fewer of them. Play from "Continue watching" goes over the titles in
  memory once, as before. A change needs `Playback.kt`.
- **S1-12:** the filter for the live channels still runs once per list on the main thread; the screens need its result while they are
  composed.

## Affected files
`MainActivity.kt`, new `RootEffectLogic.kt`, new test `RootEffectLogicTest`.

## Risks
- With a filter on (parental control, broken titles, ignored categories) the store hands out a new list object after a filter pass. When
  the pass removed nothing, the effects run once more than before. Only after such a setting is changed.
- **T-549** changes how the store publishes the list. It has to publish a new object only for a changed content; otherwise every refresh
  without a visible change builds the search index, source index, genres and language versions again.
- After a return the indexes are built again, a short job in the background. The memory is the same as before leaving.

## Test results
- **Cause of S1-02:** the bytecode of the Compose library in use compares with `equals` before it emits, so `distinctUntilChanged` was the
  second pass. One effect, 60,000 channels, only the last one different, in a JVM test on the build machine (not a device): 6.6 to 7.0 ms
  before, 0.2 to 0.3 ms with `ListRun`. There are 11 effects. `RootEffectLogicTest` holds that no title is compared.
- **Real app under Robolectric** (throwaway test on `docs/redesign/tools/shots.sh`, not in the repository), the same steps on the old and
  the new state:

  | Step | Old | New |
  |---|---|---|
  | List shown without a load: channel index | missing | there |
  | App left, 9 s after the return: channel index, source index | missing, missing | there, there |
  | Reminder: activity created again, or opened from Recents | starts the channel again | nothing |
  | Reminder: first start, or tapped while the app runs | opens | opens |
  | Request of 4 min, then the list with its channel | starts | starts |
  | Request of 6 min, list without its entry | waits | forgotten |
  | Request of 60 min without a list | waits | waits |
  | Request of 125 min without a list | waits | forgotten |

- **Pictures** of Home and Movies (TV) and Home (phone), old and new: only the clock, the programme times and the moment of a cross-fade
  differ, as between two runs of the old state.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,002 tests (8 new), 0 failed, 2 skipped; debug build ok.
- protected-check, ui-check, focus-check, untranslated-check and english-check clean. behaviour-check: 1,885 markers, 1 missing, the
  marker of B-800 that this change replaces (new text below).
- **Not run:** a device, a real reminder notification, the database mode, a start with the profile selection, times on a Fire TV.

## Texts for the shared files

### CHANGELOG.md
- Speed: after a playlist change the app no longer compares the old and the new list title by title 22 times on the main thread. Not measured on a device (T-555, B-835).
- Speed: after Home or standby the look-up tables for channels and for the sources of a movie are built again in the background. Before, the app went through the whole list after every return (T-555, B-835). Not device tested.
- Fixed: a tapped reminder no longer starts its channel again when Android restores the app or it is opened from Recents. A reminder or a title sent from the phone that is not in the playlist is forgotten after 5 minutes, instead of starting by itself when another playlist is shown much later (T-555, B-835). Not device tested.
- Diagnostics: the lines about device memory and earlier process ends are now also written when the app starts with the profile selection (T-555, B-307). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-835 Root effects follow the list by identity, indexes return after Home, requests from outside end (T-555)

- Expected: search, genres, language versions, private categories, sport alerts and the source index follow a changed playlist as before (B-277). After Home, standby or the screensaver the channel index and, outside the database mode, the movie source index are built again in the background. A tapped reminder opens its channel once: not again after Android restored the app, nor when it is opened from Recents. A reminder's channel or a title from the phone that is not in the list is forgotten after 5 minutes with a list on screen and no load running, at the latest after 2 hours; a slow first load does not end it. The store publishes a new list object only when its content changed; the effects rely on it.
- Marker: `snapshotFlow { ListRun(PlaylistStore.channels, again()) }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `if (Mem.trimTick != trimSeen) { trimSeen = Mem.trimTick; indexRun++ }` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `if (back && PlaylistStore.dbKey != null) return@LaunchedOnList` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `intent?.removeExtra(Reminders.EXTRA_CH)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `if (ch == null) { awaitRequestExpired(openSince)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `other is ListRun<*> && other.list === list && other.run == run` in `app/src/main/java/com/ipvio/stream/RootEffectLogic.kt`
- Test steps (**not device tested**, large playlist): 1. Refresh the playlist: Home, Live TV, Movies, Series and Search show the new list. 2. Press Home, open the app again, wait 20 s, press Play on a movie and switch channels: starts at once, the same sources to choose from as before. 3. Set a reminder, leave the app, tap the notification: the channel opens. Then change the system language and return: the channel is not started again. 4. End the app from Recents after step 3 and open it from Recents: Home, not the channel. 5. Start a movie, an episode and a channel from the phone search. 6. Tap a reminder while the app is closed and the playlist is large: the channel opens when the list is there. 7. Two profiles with the selection at the start: Settings > Diagnostics shows "Device memory".

Change in B-800: its marker `ChannelIndexes.of(liveOf(all)).warm()` becomes `ChannelIndexes.of(live).warm()` (same file).

### docs/TESTING.md
| T435 | Root effects (T-555): `RootEffectLogicTest` (another list object is a change without a look at its titles, also with 60,000 titles in a real snapshot flow; the same list runs again only with another run number; a request survives an hour of loading and ends after 5 idle minutes or 2 hours). Return after Home, restored activity: device only, steps in B-835 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-555 (B-835, TESTING T435): root effects compare the list by identity, both indexes are built again after Home or standby, requests from reminders and the phone end, reminder intent used once, device lines also with the profile selection. Left out: reading the list behind the profile selection (S1-03). T-549 must keep "a new list object only for a changed content". Open: device test.

## Status
Done in code, not device tested.
