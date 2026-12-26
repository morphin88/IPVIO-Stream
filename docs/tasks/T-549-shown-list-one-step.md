# T-549 The shown list is replaced in one step, and titles are added to it in the background

Findings S2-10, S2-11, S2-12, S2-13, S2-14, S2-21 (`docs/audit/stage-2-playlist-store.md`) and the rest of S10-11
(`docs/audit/stage-10-movies-series.md`).

## Goal
Titles of one playlist never land in another one. The main thread does not go through the whole list when a title joins it. The
screens never see an empty list because a filter is on. A failed request does not take the order of the categories away.

## Findings, checked in the code (not reproduced on a device)
| Finding | Holds | What happened |
|---|---|---|
| S2-10 | yes | `appendItems` had its own lock, `show`, `rebuild` and the emptying of the list had none. A title found on a portal or read from the database could write the old list over the new one, or the list of a deleted playlist back on screen; a `rebuild` that had started before could drop added titles |
| S2-11 | yes, and more often than written | Not only `syncRefs` and `restoreFound`: every new favorite, My list entry and start of playback of a title from the database went through the whole list on the main thread, built a set of all ids and copied the list three times |
| S2-12 | yes | Loaded and filtered list were two values. In between, and in a screen pass that had begun before, the list was empty while a filter was on. With an equal new list it stayed empty until the filters had run again |
| S2-13 | yes | Every failure of the three category requests counted as "no order" and was stored. A part of the answers lost the order of the rest |
| S2-14 | yes, unverified on a device | `switchScope` had no guard. Since T-548 loading and lock are given back in any case, but the app still ended |
| S2-21 | yes | One pass over the whole list on the main thread before each download of the start |
| S10-11 | yes | A map and the tag pattern per title in the passes over the database |

Found on the way, same cause, fixed here:
- The getter of `channels` runs while a screen is composed. After a filter change it waited for the lock `appendItems` held during its
  whole work.
- A filter that was switched while the list was put together was taken as already applied. With parental control switched on in
  that moment, adult titles would have stayed on screen until the next change.
- `rebuild` in one thread and a load in another used `extras`, a map that is not safe for that.
- After "Reload playlist from scratch" and after deleting the last playlist the old titles stayed in memory.

## Change
- New `ShownListLogic.kt`:
  - `ShownList`: loaded and filtered list as one value, published in one step. An equal list stays the same object, now also with a filter on.
  - `ActiveList`: titles and address of the active playlist. A change names the list it was made from and does nothing when that
    list is gone.
  - `fresh`, `missing`: one pass and a map of the few new titles. The set with the ids of the whole list is gone.
- `PlaylistStore`: two locks, always in this order.
  - `listWork`: held while the list is put together or titles are added. Only background threads take it.
  - the lock of `own` (`ActiveList`): assignments only, no file, no filter, no other lock of the app inside. The main thread takes it too.
- `adopt`, `syncRefs`, `restoreFound` add their titles in the background. `LibMatch.reset` no longer runs on the main thread: its lock is
  held while an index over the whole list is built.
- A number and the switch of the filters are read before the filters run, so a change meanwhile makes the result out of date, never wrong.
- New `CategoryOrderLogic.kt`: names a failed request did not deliver keep their stored place.
- `switchScope` has the guard of the other scopes. When a switch runs out of memory, the list on screen goes first and the stored one is
  read, as on a weak device; if that fails too, the known message is shown.
- `IgnoredGroups.tester`: one test for a whole pass, the tag once per category. `filter` uses it too.

No stored key, file, format or text was changed. Pull request #506 merges with the code without a conflict (tried with `git merge-tree`).

## Affected files
`PlaylistStore.kt`, `IgnoredGroups.kt`, `ShownListLogic.kt` (new), `CategoryOrderLogic.kt` (new); tests `ShownListLogicTest.kt`,
`CategoryOrderLogicTest.kt`, `IgnoredTesterTest.kt` (all new).

## Acceptance criteria
Steps of B-829 pass.

## Risks
- Every list goes through the new publishing step. The rules and the locks have JVM tests, their callers in `PlaylistStore` do not.
- A new favorite, or a title started from the database, joins the list a moment later instead of before the next frame. Its rows follow
  then. The heart and the player do not wait for it.
- After failed category requests a category the provider has removed can stay in the stored order. It has no titles, so it is not shown.
- A second append waits while the list is put together. Only background work does that.

## Not done
- The start load is not covered by S2-14: when the stored list cannot be put together for lack of memory there, the app still ends. The
  start is called from `MainActivity.kt` (T-555).
- `reapplyLanguages` empties the screen on a tight heap to free the old list, but `own` and `merged` still hold it, so nothing is
  freed. Not in a finding; changing it changes what a failed language choice falls back to.
- When a refresh brings the same titles, a changed category order is stored but shown only after the next new list. As before.
- `DeadLinks.filter` holds its lock for a whole pass, and the player asks for it on the main thread (`Playback.kt`).

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,007 tests (13 new), 0 failed, 2 skipped; debug build ok.
- Counter-check: with the old behaviour put back in four places of a copy (no check in `ActiveList.change`, a new object for an equal
  list, only the delivered order, no tag from the title) 8 of the 13 new tests failed, at least one per place. The race test showed
  titles without a playlist.
- Numbers from the JVM of the build container, not from a device, best of 12 runs: 3 titles added to 120,000: 9.4 ms before (on the
  main thread), 2.5 ms now (in the background). Check for ignored categories on 60,000 titles: 36 ms
  with a new test for every title, as before, 3.7 ms with one test for the pass.
- protected-check, ui-check, focus-check, untranslated-check, english-check clean. behaviour-check (1,885 markers): 1 missing, the
  marker of B-286 whose line changed, see below.
- Not run: device, screenshots (no composable, look or text was changed).

## Texts for the shared files

### CHANGELOG.md
- Speed: adding a favorite or starting a title from a large playlist no longer goes through the whole list on the main thread, and the app no longer keeps a second index of all titles for it. Lists with ignored categories do less work per title (T-549, B-829). Not measured on a device.
- Playlists: titles that are added while another playlist is loading, or after a playlist was deleted, no longer end up in the wrong list (T-549, B-829). Not device tested.
- Playlists: with parental control, hidden broken titles or ignored categories on, the lists are no longer empty for a moment after a refresh. Parental control that is switched on while a list is loading applies at once (T-549, B-829). Not device tested.
- Playlists: when the provider does not answer the request for the category order, the last known order stays (T-549, B-829). Not device tested.
- Playlists: running out of memory while switching the playlist shows a message instead of closing the app (T-549, B-829). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
Changed marker of B-286 (the line in `PlaylistStore.kt` with `raw === filteredFor`), new text:

- Marker: `return when (ListWorkLogic.interim(sameList = true, upToDate = ver == now.ver, Parental.hideAdult, now.adult)) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`

### B-829 The shown list is replaced in one step; titles join it in the background (T-549)

- Expected: titles of one playlist never appear in another one, also when a portal or the database delivers them while the playlist is switched, refreshed or deleted. Titles added while the list is put together are not lost. With a filter on (parental control, hidden broken titles, ignored categories) no list is empty for a moment after a refresh or an additional playlist. Parental control switched on during a load never shows an adult title. A new list that equals the one before stays the same object, with and without a filter. A title made a favorite, put on My list or started from the database joins its rows a moment later, without a pause of the screen. When the provider does not answer a category request, the categories keep their order. A switch without enough memory shows a message, the app stays open.
- Marker: `class ShownList<T>(val raw: List<T>, val items: List<T>, val ver: Int, val adult: Boolean)` in `app/src/main/java/com/ipvio/stream/ShownListLogic.kt`
- Marker: `if (this.url != url || items !== from) return false` in `app/src/main/java/com/ipvio/stream/ShownListLogic.kt`
- Marker: `private fun rebuild(c: Context) = synchronized(listWork) { rebuildNow(c) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val there = own.change(u, base, base) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val there = own.change(u, base, next) {` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (primaryItems.any { it.id == id }) return@launch` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (answered == acts.size) return out` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `private val switchScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + BgWork.guard)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `val ignored = if (IgnoredGroups.isEmpty) null else IgnoredGroups.tester()` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**, Fire TV first): 1. Large playlist (database mode), "All movies", scroll far down, open a title that is not on Home, make it a favorite and start it: no pause, it is in the favorites row and in "Continue watching" right after going back. 2. From the phone page search a title that is not on Home and start it: it plays. 3. Stalker portal: scroll in a large category so that more titles load and switch to another playlist at once, several times: no title of the portal in the other list; switch back: the portal's titles are there. 4. Ignore a category, then reload the playlist: Live TV, Movies and Series are not empty for a moment when the new list arrives, the ignored category stays away, also in "All movies". 5. Start a reload and switch parental control on while the playlist is being saved: no adult title appears. 6. Refresh a playlist while the provider's `player_api.php` does not answer but the list does: the categories keep their order. 7. Show a second playlist additionally, hide it again, delete it: the lists follow each time. 8. Delete the last playlist: "Add playlist" opens. 9. Settings > Playlists > "Reload playlist from scratch": loading screen, then the list. 10. B-286 step 4 and B-828 steps 6 to 8.

### docs/TESTING.md
| T429 | Shown list in one step (T-549): `ShownListLogicTest` (equal lists stay the same object with and without a filter, a filter switched meanwhile, added titles give the same list as filtering 60,000 entries again, new and missing titles as with the former id set, a change works only on its own list, a small copy of the store with 3 adding threads, 3,000 switches and an emptying thread), `CategoryOrderLogicTest` (failed category requests), `IgnoredTesterTest` (ignored categories and bundles as the rule per title). The callers in `PlaylistStore`: device only, steps in B-829 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-549 (B-829, TESTING T429): loaded and filtered list are one value, titles join in the background and only the list they belong to, category order survives a failed request, a switch without memory shows a message. Open: every device step of B-829; the points under "Not done" in the task file.

## Status
Done in code, not device tested.
