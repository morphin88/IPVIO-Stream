# T-584 Search: passes end when typing goes on, the programme search gets past channels without programme

Findings S12-05 and S12-07 (`docs/audit/stage-12-search-discover.md`). Register entry B-864, TESTING row T464.

## Goal
The programme search on the TV and on the phone reaches every channel of an Xtream list without a loaded guide, not only the first 40 that have none.
A search whose text is no longer the typed one stops instead of running on beside the new one. Look, texts, order and hits stay as they are.

## Cause and change

| Finding | Cause (from the code) | Change |
|---|---|---|
| S12-05 | The search asks the first 40 channels without a kept guide. An answer without shows and an error never get into that store, so the same channels were chosen for every text | `ProgAskLogic.next` also leaves out channels whose short guide was empty (2 minutes, `EpgNet.nothing`, as before) or failed (1 minute, new) a moment ago. TV and phone use it |
| S12-07 | The passes over the titles, over the hits and over the blocks of the database never looked whether the search was cancelled | `SearchIndex.find` and `exactFirst` ask every 1,024 titles, `SearchDb.find` before every block of 500 rows. The search screen passes `ensureActive` in |

- Errors are remembered for the programme search only. Guide, player and lists ask a failed channel again as before (B-797).
- `SearchDb.find` passes a cancellation on instead of noting it as a database fault.
- The limits stay: 40 channels per text, 6 requests at once, 9 seconds. Phone routes, parameters and answers are unchanged.

## Affected files
`SearchLogic.kt`, `BrowseDb.kt` (`SearchDb`), `SearchScreen.kt`, `RemoteHub.kt`, `Epg.kt` (`EpgNet`), `ProgAskLogic.kt` (new);
tests `ProgAskLogicTest.kt`, `SearchStopTest.kt` (new).

## Risks
- More channels are asked over time, because each text now gets 40 new ones. Per text it is not more than before.
- After a network failure the programme search leaves out the channels that failed for up to a minute. Before, they were asked again at the next text.

## Left as it is
- A provider that needs longer than 9 seconds, or longer than the pause until the next letter: the answer is thrown away and the channel is asked again.
- The search in the packed key file (`SearchKeysLogic`), the look-up of titles added by the portal (`StalkerFindLogic.laterHits`) and the joining of language
  versions run to their end once started; the search ends right after them. These files were not part of this task.
- The search on the phone runs to its end: a request that the phone gave up is not noticed.

## Test results
- Real `SearchScreen` on Robolectric (not a device) against a small local server with 100 channels: 1 to 30 answer without shows, 31 to 60 with HTTP 500, the
  others with a running show. Four texts, one letter longer each time. Before: 1 to 40 asked, then 31 to 40 again for every text, 0 hits. After: 1 to 40,
  41 to 80, 81 to 100, then none, 40 hits. The test file is not in the repository.
- The remote keys and pictures of `docs/redesign/tools/SearchFocusTest.kt.txt` before and after: every step reaches the same element, all pictures identical.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,217 tests (8 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (2,003 markers, 0 missing, without the new ones), protected-check, ui-check, focus-check, untranslated-check clean; english-check 0.
- Not run: device, a real provider, the phone remote in a browser, the database mode (`SearchDb.find` is covered by reading only). No time was measured.

## Texts for the shared files

### CHANGELOG.md
- Search and phone remote: the programme search also reaches channels further down the list when the first ones have no programme or answer with an error (T-584, B-864).
- Search: a search ends when you type on, instead of running on beside the new one; not measured on a device (T-584, B-864).

### docs/BEHAVIOUR-REGISTER.md
### B-864 Search: the programme search gets past channels without programme, a search ends when typing goes on (T-584)

- Expected: with an Xtream playlist without a loaded guide, every text typed in Search (and every programme search on the phone) asks up to 40 further channels. A channel that answered without shows is left out for two minutes, one that failed for one minute; the guide, the player and the lists ask a failed channel again as before (B-797). Typing on ends the search of the old text; the hits of the last text are the same as without typing in between.
- Marker: `ProgAskLogic.next(all, { ensureActive() },` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `val need = ProgAskLogic.next(xt, open = { Epg.peek(it) == null }, resting = EpgNet::resting)` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `return nothing.skip(url, now) || failed.skip("$url&limit=8", now)` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `EpgNet.fetch("$url&limit=8")` in `app/src/main/java/com/ipvio/stream/Epg.kt` (the same address as in the line above)
- Marker: `val db = SearchDb.find(ctx, q) { ensureActive() }` in `app/src/main/java/com/ipvio/stream/SearchScreen.kt`
- Marker: `throw e   // T-584` in `app/src/main/java/com/ipvio/stream/BrowseDb.kt`
- Test steps (**not device tested**): 1. Xtream playlist without a guide address, the first channels without programme: search for a show that runs now on a channel further down, letter by letter; its channel appears under the live channels after some letters. 2. The same on the phone remote, programme search, several times. 3. Large playlist, weak device: type a long title quickly: the keyboard follows, and the hits are those of the whole text. 4. The same with a playlist in the database mode; the diagnostics show no line "Search database: not read (". 5. Search "ma", wait for the hits: the same titles as before.

### docs/TESTING.md
| T464 | Search passes and programme search (T-584): `ProgAskLogicTest` (200 channels, 90 of them empty or failing: every channel gets its turn, 40 at a time, none twice; a failed one again after a minute; the pass can be ended), `SearchStopTest` (60,000 titles: the same hits with and without the check, every pass ends at the next look, a cancelled coroutine stops) | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-584 (B-864, TESTING T464): the programme search leaves out channels that were empty or failed a moment ago, so later channels are asked too; a search ends when typing goes on. Open: every device step of B-864; the search in the key file of the database mode still runs to its end.

## Status
Done in code, not device tested.
