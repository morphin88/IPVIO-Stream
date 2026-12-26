# T-587 Metadata: answers read off the main thread, fewer requests, genre index safe

Findings S11-02, S11-03 (a), S11-04, S11-12, S11-14, S11-20 (`docs/audit/stage-11-detail-metadata.md`) and S2-18
(`docs/audit/stage-2-playlist-store.md`).

## Goal
Moving over titles and opening them does no JSON work on the thread of the screen, sends no request that brings nothing, and a power cut or
a read error does not cost the stored genres. Screens, texts, keys and stored formats stay as they are.

## Findings, checked in the code
| ID | Holds? | Result |
|---|---|---|
| S11-02 answers read and titles matched on the caller's thread | yes | fixed |
| S11-03 (a) OMDb asked on after the limit | yes | fixed; (b) and (c) stay proposals |
| S11-04 OMDb asked twice for a title browsed first, then opened | yes | fixed, narrower than proposed (see Change 3) |
| S11-12 a request goes on after the title is left | yes | fixed |
| S11-14 maps without a limit, `seasons` not thread-safe | yes | fixed, with one difference (see Change 5) |
| S11-20 English biography asks for the filmography again | yes | fixed |
| S2-18 index written without a sync, read error swallowed | yes | fixed |

Found on the way, same cause as S11-12: when a title was left while its details were loading (translation, English text, corrected match),
the cancellation was swallowed and the title was kept as complete without its details. Fixed.

## Change
1. **Thread (S11-02).** `MetaRepo.offMain`: search, details, seasons and OMDb by title run on `Dispatchers.Default`. What is in memory is
   still answered at once on the caller's thread. The genre detection stays on its own low-priority threads (`BgWork.io`).
2. **Pause (S11-03 a).** After 401 (wrong key or daily limit) or 429 OMDb is not asked for 10 minutes. A new key is asked at once. Not an
   hour as for MDBList: a title opened in the pause is stored without ratings for good, as every refused one is today (S11-03 c), so a long
   pause would cost ratings after the limit has ended.
3. **Second round (S11-04).** OMDb is left out when the title has an IMDb rating, the IMDb id is the same, OMDb answered for this title less
   than 24 hours ago in this app run, and TMDB has the age rating. The audit proposed "a rating is there"; that would have kept a rating
   from months ago when an old title is opened for the first time, which refreshes it today.
4. **Leaving (S11-12).** New `Call.readCancellable`: the connection is closed with the coroutine. It is used by all requests of `MetaRepo`
   and `CreditsRepo`. A cancelled request counts neither as "not found" nor as a failure of TMDB, and it sets no error text for the cast.
5. **Memory (S11-14).** Limits: provider info 400, seasons of a series 400, season texts 100, cast 100, persons 50, titles asked at OMDb
   4,000. `LruCache` of `Epg.kt` is used, which is locked. Provider info has two levels like the TMDB data: without a TMDB key, sorting by
   rating and the Top lists use it for every title, so only the texts leave the memory. The titles asked at OMDb and the times are not
   emptied on low memory: they are small, and emptying them would mean more requests.
6. **Biography (S11-20).** The English request comes without `combined_credits`.
7. **Index (S2-18).** Written through and replaced with `StoredFileLogic.replace` (T-547). After any read error the index is not written
   in this app run. Same names (`_slim.idx`, `_slim.tmp`) and format.

## Affected files
`Meta.kt`, `Credits.kt`, new `CallLogic.kt`, `OmdbLogic.kt`; tests `MetaRepoRequestsTest.kt`, `OmdbLogicTest.kt` and
`android/os/SystemClock.kt` (all new). The last one is a running clock for all JVM tests: the Android stub throws on every call.

## Risks
- Cast and person: a request that was cut off by leaving the page is sent again on the next visit. Before, it went on and was stored.
- A storage that can never read the index again: the index is not written any more, and each start reads the single files of the titles
  (no new TMDB requests for them). Before, the index was overwritten with what had been read.
- The sync waits for the storage, at most once a minute during the detection and when the app is left, on a background thread.
- A name look-up under way cannot be cancelled; its thread is free only when it ends.

## Not changed, for the coordinator
- `withOmdbTitle` (no TMDB key) notes a title as asked before the request. When the title is left at once, it is not asked again in this app
  run. As before; asking again would show ratings that are missing today, so it belongs to S11-03 (b, c).
- `getNow` still does not use the limit of 6 requests, so an opened title does not wait behind the cards. The threads are now freed on leaving.
- A TMDB answer that is no JSON (login page of a public Wi-Fi) is still stored as complete details. Not in a finding; belongs to S11-03 (c).
- `ProviderInfo.fetch` (another file) was not looked at for the thread it reads on.

## Test results
- `MetaRepoRequestsTest` runs the real `MetaRepo` and `CreditsRepo` against a local server. Against the old code 9 of 10 tests failed, each
  for the reason in the finding; the tenth (OMDb is still asked when TMDB has no age rating) passed before and after.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,190 tests (13 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,982 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check and english-check clean.
- Not run: device, real TMDB or OMDb, a power cut. **Not measured:** the time saved on the main thread. No file with composables changed.

## Texts for the shared files

### CHANGELOG.md
- Movies and series: descriptions, seasons and ratings are now read in the background, so moving over new titles has less to do on the screen's thread. A request ends when you leave the title. Not measured on a device (T-587, B-867).
- Ratings: OMDb is asked less often: once instead of twice for a title that is browsed and then opened, and not for 10 minutes after its daily limit is reached or the key is refused (T-587, B-867). Not device tested.
- Automatic genres: the stored list is written completely before it replaces the old one, and it is no longer overwritten after a read error (T-587, B-867, possibly related to #367). Not tested with a real power cut.

### docs/BEHAVIOUR-REGISTER.md
### B-867 Metadata is read in the background, asked for once and kept (T-587)

- Expected: posters, descriptions, ratings, seasons, cast and person pages show the same as before. Answers of TMDB and OMDb are read off the main thread; what is in memory shows at once. Leaving a title ends its requests; it is then not "not found", not complete without its details, and the cast shows no error because of it. A title browsed and then opened asks OMDb once, twice only when TMDB has no age rating. After 401 or 429 OMDb rests for 10 minutes, a new key is asked at once. Without a TMDB key, sorting by rating keeps every title looked at, also after a memory shortage. The genre index is replaced in one step and never after a read error.
- Marker: `private suspend fun <T> offMain(block: suspend () -> T): T =` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Marker: `if (!StoredFileLogic.replace(tmp, File(dir(c), "_slim.idx"))) dirty = true` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Marker: `throw e   // T-587: left half-way: not stored as complete` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Marker: `provMem["P|$k"] ?: provSlim["P|$k"]` in `app/src/main/java/com/ipvio/stream/Meta.kt`
- Marker: `cont.invokeOnCancellation { cancel() }` in `app/src/main/java/com/ipvio/stream/CallLogic.kt`
- Marker: `fun refused(code: Int): Boolean = code == 401 || code == 429` in `app/src/main/java/com/ipvio/stream/OmdbLogic.kt`
- Test steps (**not device tested**, Fire TV first, TMDB and OMDb key): 1. New playlist: move quickly through rows with titles without posters, then rest on one: poster, description and ratings appear, the cursor does not stick. 2. Open a movie and a series with many episodes, change the season: texts, pictures, IMDb ratings and age rating as before. 3. Open a title, press Back at once, open it again: description and cast appear, no "Cast unavailable". 4. Person page of an actor without a biography in the app's language: English text and filmography. 5. Without a TMDB key (Xtream): look at some movies, sort by rating: they are in order. 6. Let "Detecting genres" run, pull the plug, start again: genres and posters are there.
- Status: JVM `MetaRepoRequestsTest` (against a local server), `OmdbLogicTest`; **not device tested**.

### docs/TESTING.md
| T467 | Requests for metadata (T-587): `MetaRepoRequestsTest` (real `MetaRepo` and `CreditsRepo` against a local server: number of requests, limit reached, title left while loading, English biography, index with a read error, provider ratings after a memory shortage, steps on the caller's thread), `OmdbLogicTest` (pause, second round). Time on the main thread and a power cut: device only, steps in B-867 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-587 (B-867, TESTING T467): metadata answers read off the main thread, requests end with the title, OMDb asked less, maps with limits, genre index written through. Open: device test, time on the main thread not measured; S11-03 (b, c) stay proposals.

## Status
Done in code, not device tested.
