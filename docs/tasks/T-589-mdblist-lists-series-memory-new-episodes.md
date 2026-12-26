# T-589 MDBList lists, memory of opened series, new episodes

Findings S11-10, S11-13, S11-23, S11-24 and the first part of S11-25 (`docs/audit/stage-11-detail-metadata.md`).

## Goal
A list that was added gets its category, a removed list leaves nothing behind, loaded episodes do not stay in memory without
use, and a series that is made a favorite again starts without a notice. Nothing looks different.

## Cause (from the code, not reproduced on a device)
| Finding | Holds? | Cause | Result |
|---|---|---|---|
| S11-10 list added during a refresh stays empty | yes | `refreshAsync(only)` returned when a refresh was running | fixed |
| S11-13 opened series stay in memory | yes | `LazySeries.done` was never emptied; the 30 minutes only stopped the use | fixed in part, see "Not done" |
| S11-23 removed list written back | yes | the titles were stored for every list read, without looking at the stored lists | fixed |
| S11-24 key decrypted on the main thread | yes | `add` and `autoRefresh` called `MdbListApi.currentKey` there | fixed in `MdbListLists.kt`; `SettingsHub.kt` not changed |
| S11-25 counts of former favorites stay | yes | `known.putAll` only adds; the comment in `NewEpisodeLogic` said otherwise | first part fixed, second part is a proposal |

## Change
- New `MdbListQueueLogic`: one refresh at a time; a list added meanwhile is read right after it. Several waiting lists are read
  in one pass. A waiting list that was removed is left out. "Refresh lists now" during a run is ignored as before. When an
  earlier run of such a chain failed, the status line keeps saying so.
- The state of the refresh (`running`, `status`, the queue) is now changed on the main thread only.
- Before the titles are stored, lists that are not stored any more are dropped.
- `add` decrypts the key on a background thread. `autoRefresh` only asks whether a key is stored; the run decrypts it.
- New `LazyCacheLogic`: each time episodes are stored, entries older than 30 minutes are removed. `full()` did not use them any
  more, so nothing behaves differently.
- `NewEpisodes.check` forgets the stored count of a series that is neither in the favorites of the profile nor among the checked
  series, also when no favorite series is left. A favorite of another playlist or a hidden language keeps its count: it is
  judged by the favorites of the profile, not by the shown list.

No stored name or format changed. No text, key or screen changed.

## Affected files
`MdbListLists.kt`, `LazySeries.kt`, `NewEpisodes.kt`, `NewEpisodeLogic.kt`, `MdbListQueueLogic.kt` (new),
`LazyCacheLogic.kt` (new); tests `MdbListQueueLogicTest.kt`, `LazyCacheLogicTest.kt`, `NewEpisodeForgetTest.kt` (all new).

## Acceptance criteria
Steps of B-869 pass.

## Risks
- A series that was unfavorited and made a favorite again shows no notice for the episodes of the time in between.
- With a stored key that cannot be decrypted, the daily refresh now starts a run that ends at once without a message.
- The status line now follows a queued list as well: after "Refresh lists now" plus an added list it shows the text of
  the added list, or the failure of the first run.

## Not done
- S11-13: `LazySeries.clear()` still has no caller and `Mem.trim` does not know the map. Both would take episodes away that
  `full()` still hands out, also of the series that is playing (`WatchStore.target` in `Store.kt` uses them for "Continue
  watching"), and both need files outside this task. Entries older than 30 minutes leave only when the next series is loaded.
- S11-24: the settings page "API keys" (`SettingsHub.kt`) still decrypts the MDBList key while composing, to show it in the
  field. Loading it later would show an empty field for a moment (visible, and the file is not part of this task).
- S11-25, second part (**proposal**): the notice at the bell stays when the series is played from Home or opened as a similar
  title. Clearing it there changes what the user sees; the calls would be in `MainActivity.kt`.

## Found on the way, not fixed
`MdbListLists.add` reads the stored lists before it asks MDBList for the name and writes `current + added` afterwards. A list
removed (or all lists, with the key) while "Please wait …" is shown comes back. Proposal: read `refs(app)` again before saving.

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,273 tests (14 new), 0 failed, 2 skipped; debug build ok.
- The new tests belong to new logic, so there was no run against the old code.
- behaviour-check (2,022 markers, 0 missing), protected-check against `origin/dev`, ui-check, focus-check, untranslated-check clean.
  english-check lists three lines of `MdbListLists.kt`: existing text keys whose lines moved.
- Register entries touched (new episodes, database mode of `LazySeries`, MDBList lists): markers checked, device steps **not** run.
- Not run: device, MDBList itself. No JVM test covers `MdbListLists`, `LazySeries` or `NewEpisodes`, which need Android.

## Texts for the shared files

### CHANGELOG.md
- MDBList lists: a list added while another refresh is running now gets its titles right after it, instead of staying empty until the next day. A list removed during a refresh no longer leaves stored titles behind (T-589, B-869). Not device tested.
- Series: episodes loaded more than half an hour ago no longer stay in memory. A series that is made a favorite again no longer reports the episodes of the time in between as new (T-589, B-869). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-869 MDBList lists are read one after the other; counts of former favorites are forgotten (T-589)

- Expected (MDBList): every added list gets its category, also when it is added while another one is read or while all lists are refreshed. A list that is removed during a refresh is not stored again.
- Expected (new episodes): a series that is no longer a favorite of the profile is forgotten at the next check; made a favorite again, it starts without a notice. A favorite of another playlist keeps its count.
- Expected (memory): loaded episodes are used for 30 minutes as before; older ones leave the memory when the next series is loaded.
- Marker: `if (!queue.start(only)) return` in `app/src/main/java/com/ipvio/stream/MdbListLists.kt`
- Marker: `val next = queue.next(refs(app))` in `app/src/main/java/com/ipvio/stream/MdbListLists.kt`
- Marker: `val write = MdbListQueueLogic.stillStored(found, refs(c))` in `app/src/main/java/com/ipvio/stream/MdbListLists.kt`
- Marker: `LazyCacheLogic.dropOld(done, now) { it.at }` in `app/src/main/java/com/ipvio/stream/LazySeries.kt`
- Marker: `val forgot = NewEpisodeLogic.forget(known, Library.favs, favIds)` in `app/src/main/java/com/ipvio/stream/NewEpisodes.kt`
- Test steps (**not device tested**): 1. Settings > API keys with an MDBList key: add a large list, and at once a second one. Both categories appear under Movies or Series without another refresh. 2. Press "Refresh lists now" and remove a list while "Please wait …" is shown: its category does not come back, also after an app start. 3. Open a series, play an episode for more than half an hour, go back and use "Continue watching": the next episode is right. 4. Make a series a favorite, remove it again, add it again later: no "New episode" notice at once.
- Status: JVM tests for the decisions; **not device tested**.

### docs/TESTING.md
| T469 | MDBList lists, memory of opened series, new episodes (T-589): `MdbListQueueLogicTest` (a list added during a run is read after it, several waiting ones together and once, removed ones are left out and not written), `LazyCacheLogicTest` (30 minutes, only unused entries are removed, 10,000 entries), `NewEpisodeForgetTest` (former favorites are forgotten, favorites outside the shown list keep their count). The callers in `MdbListLists`, `LazySeries` and `NewEpisodes`: device only, steps in B-869 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-589 (B-869, TESTING T469): a list added during an MDBList refresh is read after it, a removed one is not written back, the key is decrypted off the main thread, old loaded episodes leave the memory, counts of former favorites are forgotten. Open: proposal for the bell notice (S11-25), `LazySeries.clear()` and `Mem.trim` not wired, device test.

## Status
Done in code, not device tested.
