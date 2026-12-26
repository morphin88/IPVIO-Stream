# T-548 The start load always gets its turn: one owner of the load lock, and it says what it does

Findings S2-01, S2-03, S2-04, S2-06, S2-07, S2-08, S2-09 and a part of S2-22 (`docs/audit/stage-2-playlist-store.md`).
Background: issue #367 (playlist gone after power off). The reporter gave no details, so these are candidates, not a proven cause.

## Goal
The start never ends on an empty Home while a list is stored on the device. An action of the viewer is not dropped because
background work holds the lock or only waits with it. "Delete" always deletes.

## Cause (from the code, not reproduced on a device)
`loadLock` was a plain mutex. A real load, the silent refresh that only waits for a calm moment, the database migration and the hourly
job looked the same, and whoever did not get the lock gave up without a word.
- S2-01: the hourly job refreshed the stored copy when the app was opened; the start load returned at once, Home stayed empty.
- S2-03: at a start with a refresh due the stored whole list is left out before the download. When the download failed it was not
  tried afterwards.
- S2-04: a keystore that is late after a power off gives an empty list first. The recovery set the active playlist to the first one
  and stored that, and nobody loaded the recovered playlist.
- S2-06: "Delete" on the TV did not use the lock: a running load wrote the files and the titles of the deleted playlist again. "Delete"
  on the phone page did nothing while a load ran.
- S2-07: reload, a playlist sent from the phone, content mode, "Shown additionally" and the language choice were dropped or came late while the
  silent refresh waited (up to 10 minutes). B-331 says that it gives way.
- S2-08: the hourly job ended the calm wait of the start. When another load held the lock it stored a refresh it had not done.
- S2-09: a playlist switch emptied the list before it had the lock; a background job could take it in between: endless loading.
- Found on the way: deleting a playlist that stands above the active one made the next playlist the active one.

## Change
- New `LoadLockLogic` (rules) and `LoadLock` (one owner at any time). The owner is a load, the silent wait, the migration, a background
  refresh or a short step. Work nobody waits for is asked to stop, short steps are waited for, a real load is not disturbed. The start
  with nothing on screen waits for a real load too. Background work only tries the lock and never takes it from under a waiting action.
- The job of a load belongs to the owner of the lock, so stopping one load never reaches the next one.
- S2-01: the start load uses the rules above. A stopped background refresh keeps its partial download; it is not stored as done.
- S2-03: `StartupLogic.readStoredAfterFailure`: after a failed download with nothing on screen the stored whole list is read once,
  without a question and without network. The refresh is not marked, so the next start tries again. A refused login, a cancel and a list
  that is too big for the memory show their error as before.
- S2-04: `PlaylistListLogic.activeAfterRecovery` keeps the stored active playlist. The start waits for the recovery and then loads.
  "Add playlist", which opened by itself because the list was empty, closes when nobody has pressed, touched or clicked anything yet;
  otherwise it stays. The long retry of the start (12 tries) is no longer lost when the app comes to the front at the same moment.
- S2-06: the TV uses `removeAsync` like the phone page. The load of the deleted playlist is stopped first. A load of another playlist goes
  on, the entry goes at once, and the next playlist is shown when the lock is free.
- S2-07: content mode, "Shown additionally" and the language choice take the lock by the same rules. A shown playlist that was refreshed is
  read again later when that is not possible at once.
- S2-08: the hourly job leaves while the lock is held and reports "not done".
- S2-09: `switchTo` holds the lock from before the list is emptied until the new one is there.
- S2-22 in part: a changed address finds its playlist again by the old address, because it can be deleted during the check.

Not touched: `apiOrList`, `apiInstead`, `downloadStalker`, stored keys, files and texts.

## Affected files
`LoadLockLogic.kt` (new), `PlaylistStore.kt`, `StartupLogic.kt`, `PlaylistListLogic.kt`, `Updater.kt`, `MainActivity.kt` (start effect,
`onUserInteraction`), `PlaylistEditDialog.kt` (delete button); tests `LoadLockLogicTest.kt` (new), `StartupLogicTest.kt`,
`PlaylistListLogicTest.kt`.

## Acceptance criteria
Steps of B-828 pass.

## Risks
- Every load, switch and refresh goes through the new lock. The rules and the lock have JVM tests, the callers in `PlaylistStore` do not.
- After "Delete" on the active playlist the TV now shows the stored copy of the next one, as the phone page and a switch do. Before, it
  also downloaded it. It is refreshed by its plan.
- "Delete" during the silent wait takes up to about a second, because the wait looks once per second. The window closes at once.
- A background refresh that is stopped while it writes finishes that step first. The start then waits for a few seconds, with the
  loading screen.
- A Stalker portal is only stopped between two requests.
- When a load of the active playlist is stopped by "Delete", the rest of the start effect is stopped with it, as with "Cancel" before:
  other playlists that are due are refreshed by the hourly job or at the next start.

## Not done
- A silent refresh that gave way is not started again in the same session; it follows at the next start or with the hourly job (B-331).
- A switch, a reload or a playlist from the phone during a real load is refused as before, partly without a message (S2-23).
- S2-04, case "window of the database without its stored list": only covered when the whole list is on the device.
- When another load reads the deleted playlist as an additionally shown one at that moment, its files can be written again. They are not shown.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,823 tests (31 new), 0 failed, 2 skipped; debug build ok.
- Counter-check: with the old behaviour put back in five places of the three logic files, 9 of the 62 tests in the three test classes
  failed, at least one per place. The change was then restored and everything ran again.
- behaviour-check (1,813 markers before the entry B-828, 0 missing), protected-check, ui-check, focus-check, untranslated-check clean.
  english-check lists existing text keys only: two messages that were there before, and the fragments by which `StartupLogic` recognises
  a refused login, with their tests.
- Not run: device, a real power cut, a late keystore, screenshots (no look, layout or text was changed). No JVM test covers the callers
  in `PlaylistStore`, the start effect in `MainActivity` or the delete button.

## Texts for the shared files

### CHANGELOG.md
- Playlists: when the app is opened while its hourly update is running, Home should no longer stay empty. The start takes over and shows the stored list. If the update at the start fails and nothing is on screen, the app reads the complete list stored on the device instead of showing only an error; a refused login still shows its error (T-548, B-828, possibly related to #367). Not device tested.
- Playlists: when the saved playlists can only be read some seconds after a box start, the playlist you used last stays the active one and is loaded by itself. "Add playlist" closes again if you have not pressed anything yet (T-548, B-828, possibly related to #367). Not device tested.
- Playlists: "Delete" also works while a playlist is loading, on the TV and on the phone page, and a running load no longer brings the deleted titles back. Deleting a playlist above the active one no longer changes the active playlist (T-548, B-828). Not device tested.
- Playlists: reload, a playlist sent from the phone, the content choice, additionally shown playlists and the language choice no longer wait for, or get lost behind, an update that is only waiting for a quiet moment (T-548, B-828). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-828 The start always shows a stored playlist; actions are not lost behind background work (T-548, #367)

- Expected: one owner of the load lock at any time. A load the viewer asked for, a switch, a reload, a delete and the start with nothing on screen make background work give way (waiting silent refresh, database migration, hourly job, refresh of other playlists). A real load is not disturbed; the start with nothing on screen waits for it. The hourly job leaves when the lock is held and does not count that as a refresh. When the download at the start fails with nothing on screen, the whole list stored on the device is shown and the day is not marked; a refused login shows its error. After a late keystore the playlist used last is the active one and is loaded once; "Add playlist" that opened by itself closes only when there was no key, touch or click yet. "Delete" always deletes: a load of this playlist is stopped, a load of another one goes on, and the next playlist is shown from its stored copy. The active playlist stays the same when another one is deleted. A switch never ends in endless loading.
- Marker: `fun step(owner: Owner?, caller: Caller): Step = when (owner) {` in `app/src/main/java/com/ipvio/stream/LoadLockLogic.kt`
- Marker: `if (startup && rawChannels.isEmpty()) LoadLockLogic.Caller.START else LoadLockLogic.Caller.VIEWER` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (scheduled && loadLock.isLocked) return false` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (StartupLogic.readStoredAfterFailure(save, usedCache || rawChannels.isNotEmpty(), wholeRead, msg) && storedAfterFailure(c, u)) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `active = PlaylistListLogic.activeAfterRecovery(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `active = PlaylistListLogic.activeAfterRemoval(active, i, lists.size)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private suspend fun switchHeld(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `PlaylistStore.removeAsync(ctx, index) {` in `app/src/main/java/com/ipvio/stream/PlaylistEditDialog.kt`
- Marker: `if (!StartupLogic.startAfterRecovery(adding, StartGate.used, PlaylistStore.loading, PlaylistStore.channels.isNotEmpty())) return@LaunchedEffect` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `PlaylistStore.refreshCacheOnly(c, url, background = true)` in `app/src/main/java/com/ipvio/stream/Updater.kt`
- Test steps (**not device tested**): 1. Playlist due for refresh, app closed, let the hourly job run (or `adb shell cmd jobscheduler run -f com.ipvio.stream <id>`) and open the app while it downloads: Home shows the list, never "No channels yet"; Diagnostics has "background update stopped for a playlist action". 2. Refresh due and the stored list `pl_<key>.bin` removed (debug build, `run-as`), no network: the list appears, Diagnostics has "reading the whole list stored on the device"; the next start tries the refresh again. 3. The same with a wrong password at the provider: the login error is shown. 4. Three playlists, the second active, restart the box and open the app at once, several times: the second one is loaded; if "Add playlist" opened first it closes by itself. The same, but type into "Add playlist": it stays open. 5. In the first minute after a start with a refresh due (nothing shows as loading): "Reload", a playlist from the phone page, content mode, "Shown additionally", languages and "Delete" each work at once. 6. Reload a large playlist and delete it on the TV during the download, then again from the phone page: it is gone, its titles do not come back, the next playlist appears. 7. Delete the first of three playlists while the third is active: the third stays active. Delete the last playlist: "Add playlist" opens. 8. Switch between two playlists several times, also right after the start: never endless loading. 9. B-331 steps 1 to 4 and B-166 steps 1 to 5.

### docs/TESTING.md
| T428 | Start load and load lock (T-548, #367): `LoadLockLogicTest` (who gives way, who waits, who is refused; one owner at any time with 8 viewers and 4 background jobs on several threads; background work does not start while somebody waits; a stop reaches only the owner that was seen), `StartupLogicTest` (stored list after a failed download, refused login, start after a late keystore), `PlaylistListLogicTest` (active playlist after a recovery and after a delete, retries). The callers in `PlaylistStore` and the start effect: device only, steps in B-828 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-548 (B-828, TESTING T428): the load lock knows its owner, the start load always gets its turn, stored list after a failed download, start after a late keystore, safe delete on the TV. Open: every device step of B-828; #367 stays without a proven cause.

## Status
Done in code, not device tested.
