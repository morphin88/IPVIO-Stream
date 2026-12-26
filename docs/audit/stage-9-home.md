# Stage 9: Home and billboard

- Read at commit `82325ebb` (`audit/night-2026-12-24`), app 1.5.8. The code did not change between `a4de7bee` and this commit.
- All 36 files of the stage were read completely. **Not read: none.** Of other files only the callers and the parts named below (`HomeDb.kt`, `LivePreview.kt`, `Meta.kt`, `Components.kt`, `PlaylistStore.kt`, `MainActivity.kt`, `Epg.kt`, `Mem.kt`, `FrameStatsLogic.kt`).
- Findings only, from reading the code: nothing was built, run or measured, no check script and no device. Numbers of runs and entries are counted from the code.
- Files are in `app/src/main/java/com/ipvio/stream/`.

Result: 0 critical, 2 high, 7 medium, 8 low.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S9-01 | `HomeScreen.kt:607-608`, `550`; `RecentSortLogic.kt:38-64` | Speed, main thread | high | The Home rows "Recently added" are chosen while composing, over **all** movies and **all** series, each time a new list arrives. In database mode the result is not even used once `dbLists` is there (`:609-610`). | Compute both rows in `buildHome` (new `HomeData` fields, same function); the hub row next to `hubTop` in the background | Low: same function, same input. Skip it in database mode only if the row before `dbLists` arrives stays the same | no |
| S9-02 | `HomeScreen.kt:594-596`, `720`, `808`, `1013`, `511-512`, `607-608`; `buildHome` `:211` | Speed, main thread | high | `buildHome` always makes a new `byId` map. After a rebuild of the same list it is equal, but not the same object. `remember` then compares every entry, in 5 to 6 places, and repeats this at **every** later recomposition of Home. | Keep one `byId` per list object (as `LiveHomeCache` does for the live index); take over equal row lists as `keepLiveLists` does; `IdentityKey` for the remaining keys | Low. With `IdentityKey` alone the derived rows are new objects once per rebuild | no |
| S9-03 | `HomeScreen.kt:445-452`, `497-504` | Speed, memory | medium | A changed key starts a new `buildHome` while the old one runs on: `withContext` around blocking code is not stopped by a cancel. Two builds of the whole list run side by side, the older result is thrown away. The same holds for `HomeDb.lists`. | Check for cancellation between the steps of `buildHome`, or one build at a time (`Mutex`) | Low | no |
| S9-04 | `HomeScreen.kt:400-407`, `442-451`, `160-213` | Speed | medium | Genre progress rebuilds all of Home (at most every 45 s) although only the genre rows and Top lists read the metadata. The 45 s loop is not tied to what is on screen: it also rebuilds while Live TV, Settings or a detail page is shown. T-498 gated only the collections and `HomeDb`. | At once: take over progress only while `collsShown`. The split is T-521, see below | Low for the gate: coming back to Home may cause one rebuild, under the rows | no |
| S9-05 | `HomeScreen.kt:83-86`, `316-323`, `350`; `HomeDb.kt:131`, `179` | Memory | medium | Three caches keep the previous whole list during a reload: `HomeLookCache.because` (`byId`), `AreaCache.m` (list and filtered list per playlist selection, no limit, never cleared), `HomeDb.last` (the whole `HomeData`). `clearHomeCache()` exists to free exactly this (T-108, F36), but clears only two others. Same kind as S10-08. | Clear all three in `clearHomeCache()` | Low: the rows are read again after the reload. `HomeDb.latest` is empty until then | no |
| S9-06 | `HomeScreen.kt:1352`; `HomeParts.kt:953-966`, `845` | Speed | medium | Favorites builds the cards of **all** favorite channels at once, in one lazy item. Each card starts its own programme look-up and logo load. The comment at `HomeParts.kt:845` warns of this and names `cardGridItems` as the way for growing lists. | One lazy item per row | Medium: first focus, reorder menu and `followFav` must work as before (device test) | no |
| S9-07 | `HomeScreen.kt:1037`, `1194`, `1414`; `PlaylistStore.kt:864-870` | Bug | medium | "Try again" and the reload in Settings run `PlaylistStore.load` in the scope of the Home screen. Opening a screen that replaces Home (search, add playlist, category page, player) cancels the load. The user sees no message. `reloadActiveAsync` runs outside the screen. | Use `reloadActiveAsync` | Low. It does nothing while a load runs; "Try again" shows only after a failure | no |
| S9-08 | `BillboardBake.kt:199-207`; `BillboardBackdropBaked.kt:82-92` | Bug, drawing | medium | A new title during the cross-fade cancels `animateTo`. `prev` and a half-way `t` stay until the next picture is loaded and baked: a frozen mix of two pictures, and two full-window pictures per frame. The start of the effect does not finish the fade. | Let the fade run to its end in its own job, or call `finish()` before loading | Low. `finish()` is a small jump, the running fade is not | no |
| S9-09 | `HomeParts.kt:393-394`, `909-910`; `Billboard.kt:220-221` | Bug, UX | medium | Channel cards on Home and in Favorites and the live billboard read the programme once per channel. While Home rests, an ended show stays, and a card made before the guide arrived stays without a programme. Same cause as S8-14, other places (T-568 does not own these files). | The same solution as S8-14, one shared helper | Low: one timer for the screen, only cards on screen | no |
| S9-10 | `HomeScreen.kt:684-691`, `834-882` | Network, speed | low | The big-picture look-up also runs for tabs without a big picture (Live TV, Settings, Favorites), through the `else` branch: up to 48 candidates one after another until 6 have a picture, by TMDB or by the provider. It is skipped when the candidates are those stored for the tab. | Only on Home, Movies, Series and the hubs | Low: the home snapshot is written on every tab, but has its own candidates (`:692-695`) | no |
| S9-11 | `HomeScreen.kt:434`, `441` | Speed | low | `SmartCatFetch.version` and `ageVersion` are read as effect keys in the body. Each step recomposes the whole body of `HomeScreen`, also under Live TV and Settings. The steps are spaced (`SmartCatRefreshLogic.Steps`), so it is rare, but each one pays S9-02 again. | Read them in `snapshotFlow` inside one effect | Low | no |
| S9-12 | `WatchNext.kt:49-70`; `MainActivity.kt:296`, `1000-1006` | Speed, main thread | low | `publish` filters the whole list on the main thread (`all.filter { it.id in wanted }`) when the app goes to the background and 2 s after each change of the resume points. Only the write is in the background. | Take the snapshot of the entries on the main thread, do the rest on `io` | Low | no |
| S9-13 | `LivePreview.kt:78-81` | Speed | low | `Billboard.keyTick` is read before the check whether the measurement bit is set. Each key press recomposes the live preview for a value that is always 0 without the bit. | Read `keyTick` only when the bit is set | Very low | no |
| S9-14 | `Trending.kt:72`; `HomeDbLogic.kt:33-35`; `HomeLayout.kt:104` | Bug, UX | low (visible, needs a decision) | "Top 10 today" ("Today's most popular titles") is made from the list of the **week**, in playlist order with movies first, not in TMDB's order. Titles are asked with a fixed `language=de-DE`, so localised titles of other languages find no match. | Keep TMDB's rank and mix both kinds; ask in the app language too | Medium: row and big picture change for everyone | no |
| S9-15 | `HomeScreen.kt:441-442`, `164` | Speed, UX | low | With "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on, the hub rule is made after the first composition. The first full build runs without it, then all is built again. Hidden titles can appear for a moment (**unverified** on a device). | Wait for the first rule in the producer, with a short limit | Low | no |
| S9-16 | `BillboardBake.kt:110-120`, `135-158` | Crash | low (**unverified**) | Making the baked bitmap has no guard. An `OutOfMemoryError` there leaves a `LaunchedEffect` and ends the app. Only the hardware copy (`finish`) is guarded. | Catch it, clear the cache, show no picture | Low | no |
| S9-17 | `HomeFrameLogic.kt` (`heroCacheSize`), `HeroBaked.kt` | Speed | low | The Hero keeps 2 baked pictures (1 on small devices) for up to 6 slides, so every slide change decodes and bakes again. In the background and meant that way for memory; noted because it repeats every 9 s while Home rests. | Leave it on small devices; more only on the strongest tier | Memory | no |

### S9-01 "Recently added" is computed on the main thread

- **Input:** any new list: start, reload, language or content filter, switch between Home and Movies with a playlist selection.
- **Path:** `HomeScreen.kt:607-608` calls `homeRowN` inside `remember`, so during composition. With dates: `items.any`, then `newestN` over all entries. Without any date (M3U): `any` over all entries, then `roundRobin` puts every title into a queue of its category to take 40 of them. 120,000 titles are 120,000 queue inserts plus the look for a date, in one frame.
- **Nothing else catches it:** the table in T-340 calls the `remember` blocks of these lines "not a large-list cost" (tens of items). That is right for the history and favorites rows, not for these two. PR #257 moves exactly these rows into `buildHome`; its author reported the system's "app is not responding" dialog with about 290,000 entries. That part was not taken over.
- **Not the cause of #504:** about 4,100 movies and series there.
- S5-02 is the same row in database mode (`HomeDb.newest`, background). Both can be fixed one after the other; the files differ.

### S9-02 Equal maps are compared entry by entry, again and again

- **Input:** a rebuild of the same list: genre progress (at most every 45 s while genres are detected), the stored metadata index read after the start, the trending list, the hub rule.
- **Path:** `buildHome` ends with `all.associateBy { it.id }`, also when `all` is the same object. `remember(byId)` compares with `equals`. The map has another identity, so every entry is looked up by its hash: `hist`, `watchList`, `favLive`, `favVod`, `resumeAll`, on Movies and Series also `importedTabs`. With 120,000 entries that is 600,000 look-ups on the main thread.
- **Why it repeats:** when the keys are equal, `remember` keeps the **old** key object. The next recomposition compares the old map with the new one again. This stays so until the content changes. S8-15 describes the same for Live TV. Recompositions of the body: tab change, entering or leaving the header or the sidebar, each step of S9-11.
- **Memory:** the remembered lambdas keep the old map too, a second index of the whole list.
- **Also:** `HomeLookCache` asks for `byId === byId`. After a rebuild of the same list, "Because you watched" is looked up again on the next visit.
- **Nothing else catches it:** `HomeCache` compares by identity, but it only decides whether to build. `keepLiveLists` keeps the live lists only. The repo's `IdentityKey` is not used here.
- **Not measured.** How long one pass takes on a stick is **unverified**.

## #504: slow frames

- **Home was on screen for about 9 s** in the whole log after the load (Home opened 22:16:57, player 22:17:06).
- **The line with 402 of 799 slow frames** covers the time from 22:17:03. At most about 3 s of it are Home, so at most about 180 frames at 60 Hz. **At least about 220 of the slow frames were drawn with the player open**, while the stream failed and was tried again. Home alone cannot explain the line.
- **No list pass per frame or per cursor step was found on Home.** `Billboard.focused` is read in `snapshotFlow` and in small parts, fades and scrolling are read in draw and layer steps.
- **State read too high in the tree:** S9-11 and the header and sidebar flags (`:776`, `:942`, one recomposition per crossing). None of them runs per frame.
- **Drawing not covered by T-292 to T-297, T-320 and T-524:** only S9-08 (two full-window pictures while titles are changed quickly).
- **Repeated `buildHome` is not the cause:** no TMDB key in that session, so no genre progress, and 11,300 titles.
- **S9-02 can add to it** when Home was rebuilt after the start: about 57,000 look-ups per recomposition with 11,300 titles. Whether it was rebuilt is **unverified**.
- **Unverified:** whether the muted live preview ran in these 3 s. It draws the window again for each video frame (known, T-320, T-524).
- **Proposal:** the `Frames:` line should name the screen, and start a new window when the screen changes. Without that the next log leaves the same question open. Look next at the player while it retries.

## `buildHome`: how often, and T-521

It runs again when one of these changes (compared by identity, `HomeCache`, one entry): the shown list; the category order; auto genres on or off; genre progress, private categories or the hub rule (`verP`); the trending list; "never on the home pages".

- **Normal start:** snapshot, then full list; up to three more when the metadata index, the trending list or the hub rule arrive later.
- **While genres are detected:** at most every 45 s, after 8 s without a key, on every tab (S9-04).
- **With a playlist selection per area:** at every switch between Home, Movies and Series, because only one result is kept.
- **Each run:** several passes over all titles (split, title keys, duplicates, groups, merges, Top lists, map). Only `ipvioGroups` and `topRated` read the metadata.

**Verdict on T-521:**

| Step | Safe? | Condition |
|---|---|---|
| 1, measure | **Yes** | One Diagnostics line with the time of `buildHome` and `HomeDb.lists` and the number of titles. No behaviour changes |
| 2, split into pure parts with a comparison test | **Yes, with conditions** | Only move code; same order, same dispatcher. Values read from global objects (`PlaylistStore.catOrder`, `MetaRepo`, `PrivateCats`, `HubHide`, language order) become parameters, else the test cannot run on the JVM. Keep the three markers of B-266 in `HomeScreen.kt`. After T-552 (S10-02), which changes the same lines |
| 3, own keys per part | **Not yet** | Only with the numbers of step 1. The merges do not read the metadata (`LangVersions.idKey` reads the item only), so the split into "base" and "genres and Top lists" looks possible |

S9-02 and the gate of S9-04 do not need T-521 and give part of the gain at once.

## PR #257 compared (work on the main thread)

- **Already in the app in another form:** Live genres and versions in the background (T-277), the loading skeleton until the first build (T-285b), start jobs that wait (T-313, T-318).
- **Missing:** the "Recently added" rows (S9-01) and one build at a time (S9-03).
- **Not checked:** its parts for the simple mode and the Sports hub (other stages).

## Known points, not counted again

- **S10-02** (hubs lose their hidden movies, `HomeScreen.kt:170`, `204-205`): still there, T-552.
- **S5-02** (`HomeDb.newest` reads every card): still there, T-571.
- **S1-19** (the `>16 ms` count says little): applies to #504 too.

## Notes for the fixes

- S9-01, S9-02, S9-03, S9-04, S9-05, S9-07, S9-10, S9-11 and S9-15 are in `HomeScreen.kt`: one owner, after T-552.
- S9-05 also needs `HomeDb.kt` (T-571). S9-09 should use the helper of T-568. S9-12 touches `WatchNext.kt` only.
- S9-14 needs the maintainer's decision.
