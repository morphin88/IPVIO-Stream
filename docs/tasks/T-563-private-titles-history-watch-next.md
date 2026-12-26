# T-563 Private titles stay out of the history and of every "last watched" list

Findings S3-19 and S3-20 (`docs/audit/stage-3-stored-data.md`).

## Goal
What T-028 promises holds in every case: a title of a private category is not recorded, and it is not shown outside its category. No
stored entry is deleted for it.

## Findings, checked in the code (not reproduced on a device)
| Finding | Holds | What happened |
|---|---|---|
| S3-19 | yes | The writers (`History`, `WatchStore`, `EpProgress`) know only the id and look it up in a set made from the titles in memory. A private title opened from the database is not in that set. It was recorded, and joined the titles in memory because of it |
| S3-19, same cause | yes | The set is made in the background after each new list. A private start channel, or a private channel opened before the list was there, could be recorded before the set was ready |
| S3-20 | yes, in more places than written | A title that is private here and was watched on another device arrives through the live sync. The report says that Home filters by category. That is true for the history rows, not for "Continue watching" |

Places that could show or start such a title before this change:
- the "Continue watching" row on Home, Movies, Series and the hubs
- the History page
- the Watch Next row of the Android TV home screen, and a card selected there
- the recent channels in the player
- "Continue watching" on the phone remote
- the start of the app, with "continue the last channel" or "continue the last movie" on: the title started by itself
- the colour keys for the last channel and for continuing, and the TV guide opened from the menu, which starts the last watched channel

Already filtered before: history rows on Home, Search, Live TV, multi view, Boomer mode, quick start bar of the phone remote, Discover.

## Change
- `MainActivity.start`, through which every playback started from a screen goes, hands the title to `History.add`, not only its id.
  New `StartedTitlesLogic.kt` keeps kind, category and name of the last 32 started titles (no episodes, no addresses).
  `PrivateCats.isPrivateId` asks it when the id is not in the set. So the history, resume point, resume log and episode progress follow
  the category of the title.
- The places above leave private titles out when they show or choose. The filter runs over the few entries of the list (at most 30
  or 80), never over the playlist. Nothing is removed from the stored lists, or the live sync would delete it on the other device.
- The rows on Home follow at once when a category is made private or is no longer private.
- `WatchNext.publish` writes cards only when the private categories of the profile have been read.

No stored key, name, format or text was changed.

## Affected files
`Store.kt` (one new function, no code moved), `PrivateCats.kt`, `WatchNext.kt`, `WatchNextLogic.kt`, `StartedTitlesLogic.kt` (new), and
with the approval of the coordinator a few lines in `MainActivity.kt`, `HomeScreen.kt`, `RemoteHub.kt`, `PlayerLive.kt`. Tests:
`StartedTitlesLogicTest.kt` (new), `WatchNextLogicTest.kt`.

## Acceptance criteria
Steps of B-843 pass.

## Risks
- In the database mode a private title now gets no resume point and no progress, like every other private title (T-028, decision 3).
  Before, it got one by mistake. Entries already stored stay: opened inside its category, such a title still offers to resume there, but
  the position no longer moves on.
- A private series that is not in memory: the player reads its episodes from the database (T-153), so the next episode is still offered.
- With "treat flagged categories as private" on, downloads and recordings with a flagged title are no longer recorded either. No screen
  shows these entries.
- The last watched title is private and came from another device: the app starts on Home instead of continuing it.

## Not done
- Trakt sync and list import: watched marks and list entries of private titles outside the in-memory list are still stored
  (`EpProgress.addWatched`, `ImportedLists`). Not in a finding.
- Marking a category as private still removes its entries from the stored history, and the live sync passes that on. As before.
- Zapping inside the player still uses the id only. Live channels are in memory once the list is there.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,083 tests (6 new), 0 failed, 2 skipped; debug build ok.
- protected-check, ui-check, focus-check, untranslated-check clean. behaviour-check: 1 missing, the marker of B-410 whose line changed, see
  below.
- The calls in `MainActivity.kt`, `HomeScreen.kt`, `RemoteHub.kt`, `PlayerLive.kt` and `WatchNext.kt` have no JVM test, only the rules they use.
- Not run: device; screenshots (no layout or text was changed, and without a private category every list is the same as before).

## Texts for the shared files

### CHANGELOG.md
- Private categories: in large playlists a title of a private category could be added to the history and to "Continue watching". It is no longer recorded (T-563, B-843). Not device tested.
- Private categories: a title that is private on this device but was watched on another one (live sync) no longer shows in "Continue watching", on the History page, in the player's recent channels, on the phone remote or on the Android TV home screen, and the app no longer continues it at the start or with a colour key. Nothing is deleted: the entries show again when the category is no longer private (T-563, B-843). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
Changed marker of B-410 (the line in `HomeScreen.kt` with `resumeList`), new text:

- Marker: `WatchNextLogic.visible(resumeAll, noAdult, PrivateCats::isPrivate)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`

### B-843 Titles of private categories are not recorded and not shown outside their category (T-563)

- Expected: a title of a private category leaves no trace in the history, "Continue watching", the resume point, the resume log or the episode progress, also in a large playlist (database mode) and right after the start. A title that is private here but arrives from another device through the live sync is left out of "Continue watching" (Home, Movies, Series, hubs), the History page, the recent channels in the player, "Continue watching" on the phone remote and the Android TV home screen; the app does not continue it at the start, with a colour key or when the TV guide is opened from the menu. The stored entry stays, on this device and on the others, and shows again when the category is no longer private. Inside its own category such a title still offers to resume.
- Marker: `History.add(ctx, item)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `fun isPrivateId(id: String): Boolean = id in ids || started.isPrivate(id, keys, parental)` in `app/src/main/java/com/ipvio/stream/PrivateCats.kt`
- Marker: `all.firstOrNull { it.id == lastId }?.takeUnless(PrivateCats::isPrivate)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `val histShown = remember(hist, PrivateCats.version) { PrivateCats.filter(hist) }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `WatchNextLogic.row(entries, byId, Parental.adultOffHome, PrivateCats::isPrivate)` in `app/src/main/java/com/ipvio/stream/WatchNext.kt`
- Marker: `if (it.kind == Kind.LIVE || PrivateCats.isPrivate(it)) return@mapNotNull null` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `PrivateCats.filter(out.filterNotNull()).take(10)` in `app/src/main/java/com/ipvio/stream/PlayerLive.kt`
- Test steps (**not device tested**, Fire TV first, step 6 on Android TV): 1. Large playlist (database mode): make a movie category private, open it, play an old title from its end for two minutes, go back: it is not in "Continue watching", not on the History page, and its page offers no resume. 2. The same with a series: the next episode is offered in the player, nothing is recorded. 3. Choose a channel of a private category as start channel, restart the app: it plays, and it is not in the recent channels. 4. Two devices with live sync: watch a movie and a channel on device B whose categories are private on device A only. On A after the sync: not in "Continue watching", not on the History page, not in the player's recent channels, not on the phone remote. 5. On A with "continue the last channel" and "continue the last movie" on: restart; the app opens Home. The colour keys for the last channel and for continuing take another title. 6. On A (Android TV) with "Continue watching on the TV home screen" on: no card of the title. 7. On B the entries are still there. 8. On A choose "No longer private" for the categories: the movie and the channel appear. 9. Without a private category everything is as before.

### docs/TESTING.md
| T443 | Private titles in the history and in Watch Next (T-563): `StartedTitlesLogicTest` (5: a title outside the in-memory list is private by its category, other kind, other category and unknown titles are not, the categories of the moment count, flagged titles only with the option, only the last titles are kept), `WatchNextLogicTest` (private titles left out of the row and of the cards, the stored entries stay), `PrivateLogicTest` unchanged. The callers on the screens: device only, steps in B-843 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-563 (B-843, TESTING T443): titles of private categories are not recorded in the database mode either, and entries merged from another device are not shown outside their category. Open: every device step of B-843.

## Status
Done in code, not device tested.
