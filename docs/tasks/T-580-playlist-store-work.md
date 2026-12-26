# T-580 Playlist store: stores in the background, reloads outlive their screen, one identifier per playlist

Findings S2-15, S2-19, S2-24 (`docs/audit/stage-2-playlist-store.md`), S9-07 (`stage-9-home.md`), S10-13 (`stage-10-movies-series.md`),
S4-13, S4-21, S4-24 (`stage-4-sources.md`).

## Goal
A key press does not wait for the storage. A reload and a language choice are carried out, also when their screen is left or a load
runs. "Cancel" works at once with a portal. A provider sees the identifier (User-Agent) chosen for its playlist.

## Findings checked
| Finding | Right? | Cause in the code |
|---|---|---|
| S2-15 | yes | `persist` encrypted, decrypted the stored copy and called `commit()` on the main thread on rename, switch, "Shown additionally", delete and a new address; once per playlist in `showAsync` |
| S2-19 | yes | In the database mode the counts of the window were stored first and the real ones by `afterStore` later |
| S2-24 | yes, and more than written | With little memory the list is taken off the screen first; a cancel left it empty. In the database mode a new parse also reduces the list in memory to live channels and your titles, and neither a cancel nor a failure brought the rest back. A second language choice cancels the first one, so no key on "Cancel" is needed for this |
| S9-07 | yes | `load` ran in the scope of the screen. The same holds for "Reload playlist from scratch", which has already deleted the stored files at that point |
| S10-13 | yes | 60 tries, 0.5 s apart. The content mode (`modeChanged`) had the same limit |
| S4-13 | yes, with a correction | The category order was sent with a browser value, not the VLC value. A third place in `PlaylistStore` was not in the finding: the check of a list without a size (`missesCategories`) |
| S4-21 | yes | The portal client shares the app's dispatcher, the cancel only reached the playlist client |
| S4-24 | yes | Nothing removed `ipvio_vod*.part` and `ipvio_ser*.part` |

## Change
- `StoreWorkLogic.kt` (new): `LatestWrite` (one write at a time, always the latest state, several changes need one write), `outlive`
  (the caller stops waiting, the work goes on), `untilDone` (waits for the end of a load), `viewerReload`.
- `ProviderCallLogic.kt` (new): playlist of an API request, refused answers, running portal requests, old temporary files.
- S2-15: key presses store through `persistSoon`, right away on a background thread, still with `commit()`. Adding a playlist, a restore, the
  recovery of an unreadable list and the first start still return only when the list is stored.
- S2-19: the counts of the window are no longer stored.
- S2-24: `showOldAgain` at the end of a language choice without a new list: the titles still in memory, or the stored list with the
  choice it was written with. The new choice stays saved after a cancel, as before.
- S9-07: a reload of the viewer runs in the scope of the store, "from scratch" too. Start, hourly job and "Add playlist" as before.
- S10-13: waits as long as the load runs and the playlist exists; content mode too.
- S4-13: category order and the check of the list use the identifier of the playlist. When the provider refuses it (4xx except 429; for the
  check: no names), it is asked once more with the value sent before. Episodes and the subscription end use the
  identifier of the playlist with the same login, else on the same server, else of the active one.
- S4-21: "Cancel" and a stopped background refresh end the running API requests to that portal until the load has let go. Streams and
  requests for a play address are left out.
- S4-24: at the start of an Xtream load, files of these two names older than a day are deleted.

No stored name, key, format or text was changed. `LazySeries.kt` needed no change.

## Affected files
`PlaylistStore.kt`, `LangFilter.kt`, `XtreamApi.kt`, `StoreWorkLogic.kt` (new), `ProviderCallLogic.kt` (new); tests `PlaylistStoreWorkTest.kt`,
`StoreWorkLogicTest.kt`, `ProviderCallLogicTest.kt` (new).

## Risks
- A power cut within the moment after a rename, switch or delete loses that change (the older list stays complete). Before, the key press
  waited for it.
- A reload now goes on while a title is opened. With one connection per login the provider can refuse the stream until the download is
  done. The reload button in the home header already behaved like this (T-171).
- A provider that accepted only the browser value gets one request more per load; one that answers a wrong identifier with 200 and
  something else than a list loses the order of new categories (the stored order stays).
- The check of a list without a size now gets an answer from providers that refused the browser value, so a list that is really cut is
  found and loaded through the API.
- A language choice made during a load is applied after it, also when that load was cancelled.

## Not done
- S4-13 in other files: `ProviderInfo.kt`, `Catchup.kt`, `Epg.kt` (and `EpgFull.kt`) still send OkHttp's value. `ProviderCallLogic.playlistOf`
  gives the playlist for an address; a small task of its own.
- With little memory, `reapplyLanguages` only empties the screen: the titles stay in memory (`own`), so nothing is freed. It was like that
  before T-549. Freeing them for real needs its own look, a finding, not changed here.
- Adding a playlist still encrypts on the main thread in one case (its stored copy is shown without a download) and for the remembered
  load job.
- Other loads of the start that are cancelled with their screen were not looked at.

## Test results
- `PlaylistStoreWorkTest` runs the real `PlaylistStore`. Against the old code all 6 tests failed, each for the reason in its finding (the test of the
  refused identifier because only one value was ever sent).
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,210 tests (20 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,988 markers before the entry B-860, 0 missing; its 8 markers found once each), protected-check, ui-check,
  focus-check, untranslated-check and english-check clean.
- The change of pull request 506 to `PlaylistStore.kt` still applies to this version.
- No JVM test covers S2-19, S2-24 (`showOldAgain`), the check of a list without a size, and that `load` and `reloadFromScratch` use `outlive` (they
  need the main thread, the database or a full heap). Read in the code only.
- Not run: device, a real provider or portal, a power cut. **Not measured:** the time saved on the main thread. No file with composables changed.

## Texts for the shared files

### CHANGELOG.md
- Playlists: renaming, switching, showing and deleting a playlist no longer waits for the storage. Not measured on a device (T-580, B-860).
- "Try again" and "Reload" of a playlist go on when you open another page meanwhile; before, the reload ended without a message (T-580, B-860). Not device tested.
- A language or content choice made while a playlist loads is applied after the load, however long it takes. When applying it is cancelled or fails, the previous list comes back instead of an empty or shortened one (T-580, B-860). Not device tested.
- Stalker portals: "Cancel" while loading works at once, also when the portal does not answer (T-580, B-860). Not device tested.
- Xtream: category order, episodes and the subscription end are requested with the identifier chosen for that playlist (T-580, B-860). Not tested with a real provider.
- Internal: the title counts are stored once per load, leftover temporary files of an interrupted load are removed (T-580).

### docs/BEHAVIOUR-REGISTER.md
### B-860 Playlist actions are stored in the background, a reload and a language choice are carried out (T-580)

- Expected: rename, switch, "Shown additionally" and delete react at once and are stored right after; adding a playlist and a restore are stored before they go on. "Try again", "Reload" and "Reload playlist from scratch" go on when the screen is left. A language or content choice made during a load is applied after it. When applying it is cancelled or fails, the previous list is on screen again. "Cancel" while a portal loads ends the load at once; a running stream goes on. Category order, episodes and subscription end are asked for with the identifier of the playlist they belong to; a provider that refuses it for the order is asked once more with the browser value.
- Marker: `private fun persistSoon(c: Context)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `return switchScope.outlive { loadNow(` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `switchScope.outlive { reloadFromScratchNow(c) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `runCatching { showOldAgain(c, u) }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `ProviderCallLogic.endPortalCalls(Net.base.dispatcher, urls)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `if (ProviderCallLogic.refused(got.first) && ua != UA)` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Marker: `StoreWorkLogic.untilDone(wanted =` in `app/src/main/java/com/ipvio/stream/LangFilter.kt`
- Marker: `ProviderCallLogic.dropOldParts(vodFile.parentFile)` in `app/src/main/java/com/ipvio/stream/XtreamApi.kt`
- Test steps (**not device tested**, Fire TV first): 1. Settings > Playlists: rename a playlist, show another one additionally, switch, delete one; each reacts at once. Force-stop the app a second later and start it: everything is as chosen. 2. Reload a large playlist and open the search at once, then a movie: the reload goes on, the new list arrives. The same with "Reload playlist from scratch". 3. No network, "Try again" on Home, network on, "Try again", open "Add playlist" at once and go back: the list is there. 4. Reload a large playlist (over a minute) and hide a language right after the start of the reload: after the load the language is gone from the lists. The same with the content mode. 5. Large playlist, weak device: change the languages and press Back twice on the loading screen: the previous list is on screen, Movies and Series are not empty. Change the languages three times quickly: the last choice counts. 6. Stalker portal: reload, press "Cancel" while it says that categories are loading, best with the portal's network cut: the loading screen goes within about 3 seconds. 7. Xtream playlist with the app's own identifier switched on: categories in the provider's order, episodes load, the subscription end is shown, also when the playlist is only shown additionally. 8. B-828 steps 4 to 8 and B-331 steps 1 to 4.
- Status: JVM `PlaylistStoreWorkTest`, `StoreWorkLogicTest`, `ProviderCallLogicTest`; **not device tested**.

### docs/TESTING.md
| T460 | Work of the playlist store (T-580): `PlaylistStoreWorkTest` (the real `PlaylistStore` with stored values in memory and a local provider: storing off the thread of the key press, identifier of category order and subscription end, refused identifier, "Cancel" with a silent portal, old temporary files), `StoreWorkLogicTest` (reload outlives its screen, long load, latest state stored), `ProviderCallLogicTest` (playlist of a request, only the load's portal requests end). Old list after a cancelled language choice, title counts and the reload on a real screen: device only, steps in B-860 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-580 (B-860, TESTING T460): playlist list stored in the background, reload and language choice carried out, "Cancel" ends portal requests, identifier per playlist, leftover files removed. Open: device test; S4-13 in `ProviderInfo.kt`, `Catchup.kt`, `Epg.kt`; the language choice frees no memory before it reads (finding).

## Status
Done in code, not device tested.
