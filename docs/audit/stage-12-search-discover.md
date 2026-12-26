# Stage 12: search, Discover, smart categories, hubs

- Read at commit `3df61e6` (`audit/night-2026-12-24`), app 1.5.8.
- All 37 files of the stage were read. In `SmartCatTexts.kt` the end of the list `all()` was cut off in the output (texts only). Of other files only the callers and the parts named below.
- Findings only, from reading the code: nothing was built, run or measured, and no device was used. Numbers of runs and entries are counted from the code.
- One outside fact carries S12-01, 03, 04 and 17: `FocusRequester.requestFocus()` returns false and does not throw when its target is not on screen. Checked in the source of Compose ui 1.13.1, the version of the BOM in use. So `runCatching { … }.isSuccess` is always true and `.isFailure` never.
- Files are in `app/src/main/java/com/ipvio/stream/`.
- Column "Limit?": "yes" = the fix changes something the user sees, so it is a **proposal** for the maintainer. "no" = nothing visible, except that a dead key or a missing hit works again.

Result: 0 critical, 2 high, 10 medium, 10 low.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S12-01 | `SearchScreen.kt:567`; `588-604`, `820` | Focus | high (not seen on a device) | Down on the category tiles is always taken, also when its target is not on screen. The key is then dead: with an empty text (the "recently watched" rows have no target), and when the first result row is shifted sideways or scrolled away. | Read the returned value (`focusOk`, as in `LiveTab.kt`). When it is false: scroll the list and the row to the start and try again. Give the first "recently watched" row the target | Low: one key handler | no |
| S12-02 | `SearchScreen.kt:365`, `377-383`, `633` | Focus, UX | high (**unverified** on a device) | The order of the result rows follows the focused card. With hits in movies and series, Down swaps these two rows again and again; Live TV, Sport and People are not reached with Down. | Take the order from the best match only (first hit of the current text), not from the focused card | Low in code; the rows no longer move | yes, order on screen |
| S12-03 | `SearchScreen.kt:806-810` | Focus | medium (not seen on a device) | Down on "Show all" of a result row that is shifted sideways does nothing. The branch that scrolls the row back asks for `.isFailure`, which never happens. Its comment says that this was fixed. | `if (!runCatching { … }.getOrDefault(false))` | Very low | no |
| S12-04 | `SearchScreen.kt:542` | Focus | medium (not seen on a device) | Up on the number row: the first suggestion always counts as reached, so the recent searches are never tried. Without suggestions the key is dead. B-013 promises the first recent search and is not device tested. | `getOrDefault(false)` for both | Very low | no |
| S12-05 | `SearchScreen.kt:119-129`; `Epg.kt:623-636`; `RemoteHub.kt:157-165` | Bug, requests | medium | Programme search loads the short guide of the first 40 channels without a cached guide. A channel that answers without shows, or with an error, never gets into that cache, so the same 40 are chosen for every text. With 40 such channels at the start of the list, later channels are never searched. Those with an error are asked again at every pause in typing. | Leave out channels in `EpgNet.nothing`, remember errors for a short time too, so that the next 40 get their turn | Low. More channels are asked over time, still 40 per text and 6 at once; mind accounts with a request limit | no |
| S12-06 | `StalkerFind.kt:121-124`, `56` | Bug | medium | A portal search that is cancelled while the stored title index is read, or while its hits are added, stays marked as done. The same text later finds nothing on the portal for the rest of the session, and no note is shown. | Remove the mark in `finally` unless the search was settled, as `serverSearch` does (265-267) | Low: the text may run again, within the request budget | no |
| S12-07 | `SearchLogic.kt:9-35`; `BrowseDb.kt:202-222`; `SearchScreen.kt:266-289` | Speed | medium (not measured) | A search pass does not notice that typing went on. Old passes run on beside the new one and all compete with drawing on a weak device. No old result is shown. | Check for cancellation every few thousand titles and between the blocks read from the database | Low: `CancellationException` must not end in the `catch (e: Exception)` of `SearchDb.find` | no |
| S12-08 | `StalkerFind.kt:420-460`, `471-479`; `SearchScreen.kt:181-218`, `258`, `332` | Speed | medium (not measured) | Portal search adds hits after every 20 categories. Each time the whole list is new: visible list, search index, word suggestions, recently watched, programme search and language index are made again. | Keep the kept live list when only movies and series were added (database mode); key the programme search on the live channels | Medium: several caches compare the list object | no |
| S12-09 | `SmartCatTitles.kt:26-31`, `62`, `153`, `183-184`, `216`, `39` | Memory | medium (not measured) | The results of the smart categories and of both hubs hold the complete Home data they were built from. After a change of playlist the old movie and series lists stay in memory until Home, or that hub, is built again. `trim()` leaves them. | Hold `data` in a `WeakReference` (it is only compared by identity) and clear all entries when the playlist changes | Low: after a clear the rows are built again in the background | no |
| S12-10 | `DiscoverLogic.kt:300-305`, `442-449` | Speed | medium (not measured) | Every candidate is compared with every liked title, and each comparison builds two new sets: up to 12,000 × 500 = 6 million per ranking. A ranking runs once per request, twice with a time choice. | Prepare the different genre lists of the liked titles once, and remember the result per genre list of the candidates | Very low: same numbers, a JVM test can compare both | no |
| S12-11 | `DiscoverPool.kt:37`, `67`, `80`, `98`, `127`, `133`; `MainActivity.kt:889` | Memory | medium (about 2 MB by its own comment) | `release()` frees nothing: the finished job in `running` still holds the pool. A build or a top-up that ends after leaving Discover also sets `mem` again. | Drop `running` when the job is done; store in `mem` only when no `release()` came in between | Low: the next visit reads the cache file, as intended | no |
| S12-12 | `SearchScreen.kt:240`, `365`, `582` | Bug, UX | medium | The focused title is not forgotten when the text changes. The large info, "Details" and the watchlist button keep the title of the old search until a new hit is focused. "Details" then opens a title that is not among the hits. | Reset `focusItem` when the text changes | Low | yes, large info |
| S12-13 | `StalkerFind.kt:160-168` | Requests | low | The search by name (portals that ignore a search text) stops only for a new text, not when Search is left: up to 60 requests go on, also beside a started stream. | Also check the job, as `serverSearch` does (257) | Very low | no |
| S12-14 | `SearchScreen.kt:209-217`, `588-604`; `HomeScreen.kt:612`; `LiveTab.kt:1048` | Parental control | low | "Recently watched" in Search shows adult titles; Home and Live TV leave them out of the same history (`Parental.filter`). Titles of private categories are left out here too. | Same filter in Search | Very low | yes, titles disappear |
| S12-15 | `SearchScreen.kt:209` | Bug | low | "Recently watched" is keyed on the number of history entries: with a full history a new entry or a new order is not taken over while Search is open. In database mode titles outside the window are missing. | Key on the ids; read missing ones by id, as Home does | Low | no |
| S12-16 | `DiscoverScreen.kt:650-653`, `396`, `411`; `DiscoverFlowLogic.kt:71-90` | Speed | low | Every "Next" makes the title key (two patterns) of the whole ranking again, up to 12,000 titles, and once more for the trailer that is looked up ahead. In the background. | Make the keys once per ranking | Very low | no |
| S12-17 | `DiscoverFlow.kt:73`, `178`; `DiscoverScreen.kt:178`, `361`, `384`, `429` | Focus | low (**unverified**) | `focusSoon` gets "success" at its first try, so it never tries again when the target comes a frame later. | `getOrDefault(false)` | Very low | no |
| S12-18 | `DiscoverScreen.kt:350` | Focus, UX | low | When no pool can be built, the page shows only a text without a button. After the last question the cursor has no target there. | A button that goes back to the questions | Low | yes, new button |
| S12-19 | `DiscoverStore.kt:28`; `DiscoverPrefsLogic.kt:23`, `53`; `DiscoverSettingsLogic.kt:46` | Dead setting | low | The switch "Update automatically" of Discover is stored and shown, but no code reads it to do anything. | Decide: build it or remove the switch | Low; keep the stored key and the backup check | yes, a setting |
| S12-20 | `DiscoverScreen.kt:670-676` | Private categories | low | "My profile" reads names from the pool without the private filter: a liked title still shows its name after its category was made private. | Filter the names with `PrivateCats.filter`. The row then shows its key, so better leave the name out in another way | Low | yes, names |
| S12-21 | `SearchScreen.kt:847`, `887` | Focus | low (partly **unverified**) | Result cards have no row key. When hits are added while the cursor is in a row, the card under the cursor becomes another title. | Unique row keys (`FocusSwapLogic.uniqueKeys`) | Medium: with keys the row can scroll with its card | no |
| S12-22 | `DiscoverStore.kt:10`, `DiscoverPrefsLogic.kt:5`, `DiscoverLogic.kt:8`, `SmartCatLogic.kt:8`; `DiscoverScreenLogic.kt:68`, `172` | Tech debt | low | Four comments say "Not called anywhere yet", which is no longer true. `backToPicker` and `focusAfterRemove` are used by tests only. | Correct the comments; remove both functions with their tests | None | no |

## The high findings

### S12-01 Down on the category tiles does nothing

- **Input 1:** open Search with watched titles in the history and leave the text empty. Move right to the tiles, press Down.
- **Path:** `SearchScreen.kt:567` asks `firstRes` for the focus. With a text shorter than two characters the list shows the "recently watched" rows (588-604). They are made without `firstReq`, so `firstRes` is attached to nothing. The request returns false, `.isSuccess` is true, and the key is used up.
- **Input 2:** search "star", go far to the right in the first row, press Back (cursor in the input), type another text with many hits, go to the tiles, press Down.
- **Path:** the row takes its position from `RowStates` under "4|" plus its title, so it is still shifted for the new text. Card 0 carries `firstRes` and is not composed. Same dead key. The same happens when the result list is scrolled down.
- **Why nothing else catches it:** the handler is `onPreviewKeyEvent` and returns true, so the normal focus search never runs. Right from the app keyboard always leads to the tiles (540), so this is the normal way to the results.
- **Same pattern elsewhere,** seen on the result branch at `b0e1e29`: `HomeParts.kt:283`, `HomeScreen.kt:912`, `955` (T-578, T-579) and `PlayerGuide.kt:230`, `232`, `407`, `695` (T-577). Their effect was not followed here.

### S12-02 Result rows swap under the cursor

- **Input:** category "All", a text with hits in movies, series and Live TV. Go down through the rows.
- **Path:** each focused card reports itself (582), `preview` becomes this card (365), and `bestKey` is taken from `preview` (377-382). With the cursor on a movie the order is Movies, Series, Live TV. Down goes to Series; now `bestKey` is Series and the order becomes Series, Movies, Live TV. The next row below is Movies again. Down goes there, and the order changes back.
- **Effect:** from Movies and Series, Down never gets to Live TV, Sport or People. They can still be reached through their tiles.
- **Why nothing else catches it:** the rows have fixed keys (`rm`, `rs`, …), so the focus moves along with its row. The comment at 376 and the handoff of T-051 speak of the category of the best match, not of the focused card.
- **Open:** followed in the code only. Please try it on a device first: it takes one search.

## Speed findings: how often and over how much

| ID | Runs | Entries |
|---|---|---|
| S12-05 | once per pause of 250 ms while typing | up to 40 requests, 6 at once; waits at most 9 s. Typing on cancels the ones that have not started |
| S12-07 | once per pause of 250 ms while typing | memory mode: all titles, and with fewer than 3 hits a second pass with a distance table per movie and series; database mode: live channels, plus up to 2,000 movies and 2,000 series read |
| S12-08 | once per 20 categories that bring new titles, for example up to 6 times with 120 categories | memory mode: all titles; database mode: the window and all live channels |
| S12-10 | 1 or 2 rankings per request, again at "Start over" and for the preview row of the TV home screen | up to 12,000 × 500 |
| S12-16 | each "Next", plus one look ahead | up to 12,000 |

## Checked and in order

- **Main thread:** no pass over the whole list runs there. Visible list, index, history, programme search, ranking and hub matching run in the background. Only the small look-up of word suggestions runs per key on the main thread.
- **Late results:** a cancelled search does not store its result, and each result carries its text. An older one never replaces a newer one.
- **Private categories:** left out of the search index, the database hits, the programme hits, the results of Discover, the smart categories and the hubs. Exception: S12-20.
- **Requests to TMDB:** smart categories load one page at a time with pauses, stop at a refused key and store page by page. The runtime top-up of Discover starts up to 30 look-ups, but at most 6 requests run at once (`Meta.kt:201`).
- **Known before:** `Mem.trim` leaves `SearchCache` (S1-18).
