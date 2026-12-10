# T-211 – MDBList integration (ratings and lists)

Status: **phase A implemented on branch `feature/T-153-mdblist-phase-a`, not compiled with Gradle, not device tested.** Phase A was approved by the maintainer; phase B (lists) is implemented on branch `feature/T-211-mdblist-phase-b`, not compiled with Gradle, not device tested.
Task ID T-211 (renamed from T-153, then from T-210, because `dev` uses both IDs for other tasks; the branch names still say T-153 and T-210). Behaviour IDs B-206 and B-207.

## Goal

Use the MDBList API (https://api.mdblist.com) to:

1. **Ratings:** show additional ratings (IMDb, Rotten Tomatoes, Metacritic, Trakt, Letterboxd, and others that MDBList returns) on the detail screen of a movie or series.
2. **Lists:** let the user open MDBList lists (their own list by user name and list name, or an external list by its numeric list ID) as a browse source.

Out of scope for this task: MDBList sync endpoints (watchlist, history, collection, check-ins, scrobble). They overlap with the existing Trakt sync and would be a separate task.

## Facts checked (source: the API's own OpenAPI schema, served at `https://api.mdblist.com/schema/?format=json`)

- **Auth:** API key as query parameter `apikey` (`?apikey=...`). OAuth bearer tokens also exist; not needed for phase 1 and 2 (no sign-in with MDBList in the app).
- **Ratings:** `GET /{media_provider}/{media_type}/{media_id}/`. `media_provider` one of `imdb, mal, mdblist, tmdb, trakt, tvdb`; `media_type` one of `any, movie, show`. The response has `ratings` (array of objects) and `score`. Field names inside `ratings` are **unverified**: the schema does not describe them. A test call with a real key is needed before coding the parser.
- **Lists:** `GET /lists/{username}/{listname}/items` and `GET /external/lists/{listid}/items`. Paging: `cursor` and `limit` (up to 1,000 per page, per the API page); `offset` and `page` are deprecated. Options: `append_to_response=ratings` (imdb, tmdb, mdblist) or `ratings_all`, `extended=ids_only` (lightweight TMDb IDs), `mediatype=movie|show`.
- **Limits (from the MDBList API page, user-supplied text):** free tier 1,000 requests per day; short-term limit 1,000 reads and 300 writes per 5 minutes; the quota is per account and shared by all keys and apps.
- **Not verified:** the exact JSON field names of list items beyond the top level (`movies`, `shows`), and the behaviour of errors (HTTP codes, body). Verify with a real call.

## Affected files (planned)

| File | Change | Reason |
|---|---|---|
| `MdbListApi.kt` (new) | OkHttp calls for ratings and list items; key from `Secrets` | Pattern as `TraktAuth` / `TraktSync` |
| `MdbListLogic.kt` (new, no Android imports) | URL building, JSON parsing, cache keys and expiry, paging | Testable on the JVM (CLAUDE.md section 17) |
| `MdbListLogicTest.kt` (new, `app/src/test/java/com/ipvio/stream/`) | Parser, URL building, cache expiry tests | Section 17 |
| `DetailScreen.kt` | Show the extra ratings line | Visible feature |
| `SettingsHub.kt` | Key entry and an on/off switch | Visible feature |
| `Secrets.kt` (use only, no change to its code) | Store the key encrypted | Section 10 |
| `Dict*.kt` | New UI texts in all languages (English column is the key source; German per section 4) | Section 4 and existing translation rules |
| `docs/BEHAVIOUR-REGISTER.md` | New entries B-206 and up | Section 7a |
| `CHANGELOG.md` | Line under Unreleased | Section 7 |
| `docs/FEATURES.md`, `docs/IPTV.md` | Short description | Section 13 |

**Protected areas touched:** none of the listed ones. The key storage uses `Secrets`, which is in the security area (section 6). Its open item (plaintext fallback without a keystore, section 10) applies to the key. The plan is therefore subject to approval.

Not touched: `PlayerScreen.kt`, playlist sources, EPG, the backup format (`Backup.kt`), stored file names, SharedPreferences names. The MDBList cache gets a new file name with its own prefix, so no existing data is changed.

## Design decisions (proposal)

1. **Key:** entered by the user in Settings (own key from mdblist.com/preferences, section API). Not in the source code or in `BuildConfig`, because a key in the APK can be read by anyone. Stored with `Secrets`. Empty key = feature off.
2. **Caching:** ratings are cached per title (e.g. 7 days) and list pages for a short time (e.g. 1 hour). This keeps the free 1,000 requests per day usable. Cache is a local file, cleared by the user from Settings.
3. **Failure handling:** no key, no network, HTTP error, or daily limit reached → the detail screen shows no extra ratings and the rest of the screen works as before. No crash, no blocking spinner.
4. **Phase split** (each phase is one approval step):
   - Phase A: key entry, ratings on the detail screen, cache, tests.
   - Phase B: MDBList lists as a browse source (only after phase A is tested on device).
5. **Phone and TV:** the detail screen is shared; the settings entry follows the existing settings pattern.

## Risks

- **Terms of use:** MDBList terms for apps that show data from their API have not been checked here. The MDBList page for supporters and the terms must be read before release. **Unverified.**
- **Quota:** a user with many detail screen visits could hit the free daily limit. Caching limits this; the user sees no extra ratings when the limit is reached.
- **Data use:** the key and title IDs (TMDb or IMDb IDs) go to api.mdblist.com. No personal data is sent. The user's name, playlist URLs and passwords are never sent.
- **Test coverage:** the assistant cannot run Gradle here. JVM tests can be run only with kotlinc on the pure files (as done for T-108). Device test is required for the screen.

## Acceptance criteria (phase A)

- With a valid key, the detail screen of a title with an IMDb or TMDb ID shows the extra ratings within a few seconds, and a second visit uses the cache (no new request).
- Without a key, the detail screen is unchanged from today.
- With a wrong key or no network, the screen shows no extra ratings and nothing else changes.
- The key is never written to logs, to backups (`Backup.kt`) or to the phone remote pages.
- JVM tests for `MdbListLogic` pass when run by the maintainer or CI.

## Test steps for the maintainer (phase A, after the build)

1. Settings → MDBList → enter a valid key → the "saved" state shows; the key is not visible as plain text.
2. Open a well-known movie (with IMDb ID) → extra ratings line is shown. Open it again → it appears faster (cache).
3. Remove the key → open the same movie → no extra ratings, no error text, no crash.
4. Enter an invalid key → open a movie → no extra ratings, no crash.
5. Turn the network off → open a movie not yet cached → screen works, no extra ratings.
6. Make a backup (Settings → Backup) → the backup file does not contain the key (open the JSON and search for the key).
7. Repeat steps 1 to 4 on a Fire TV Stick and on a phone (phone pages are not affected).

## Open questions for the maintainer

- Confirm: key entered by the user (decided by the maintainer, 2026-12-10 "selber").
- Old key in commit `719be17` (mentioned in WORK_STATE): **decision open**. Proposal: do not reuse it; create a new key and do not commit any key.
- Which ratings should be shown (all sources returned, or a fixed list such as IMDb, Rotten Tomatoes, Metacritic)?
- Phase B (lists as a browse source): confirm after phase A is tested.

## Next step

After approval: phase A, one step per commit, with the JVM test and the register entry. No commit or push before the maintainer agrees.

## Phase A – implementation (2026-12-10)

### Decisions applied

1. **Key storage:** `MdbListApi` stores the key encrypted with `Secrets` in its own SharedPreferences file `ipvio_mdblist` (key `key`), never in `ipvio_keys`. No `BuildConfig` fallback; empty key = feature off. Without a keystore nothing is stored and the settings row says so. The file is not in `Backup.NAMES` (so not in backups, Drive sync or Wi-Fi transfer) and is not read by `PhoneImport` (the phone key page sends TMDB, OMDb and subtitle keys only). `Profiles.kt` is deliberately unchanged: the file is device-wide like `ipvio_keys` and `ipvio_trakt`, so it is not per profile and not deleted with a profile, and it is not in the start-up prewarm list because it is not read at start. No key from commit `719be17` was used.
2. **Overlap with OMDb:** `MdbListLogic.SHOWN` lists Metacritic, Letterboxd, Trakt, Roger Ebert and MyAnimeList (English labels, brand names); `HIDDEN` drops `imdb`, `tomatoes`, `popcorn` (Rotten Tomatoes audience) and `tmdb` (the app shows TMDB itself). Unknown sources are ignored.
3. **Entry:** section "MDBList (more ratings)" on Settings > API keys with a masked field and its own buttons "Save MDBList key" and "Remove MDBList key". They do not call `Config.save` or `Config.saveSubs`. The existing "Remove keys" button also removes the MDBList key. The main "Save and check" button does not touch the MDBList key.
4. **Cache:** one file per title in `cacheDir/mdblist/`, name prefix `mdbl_` (e.g. `mdbl_imdb_movie_tt0111161.txt`), text format `v1`. Success is used for 7 days; an HTTP failure or unreadable answer is stored as a negative entry for 1 hour; a network exception stores nothing. Saving or removing the key empties the cache.
5. **Failures:** every failure returns an empty list; the detail line is simply not drawn (no spinner, no error text). A 401/403 or 429 answer pauses all MDBList calls for 1 hour (in memory), so a wrong key or the daily limit does not use up more requests. The key never goes into logs; the `Diag` line has the HTTP status only.
6. **Texts:** 7 new rows in `DictMdbList.kt` (translation key, English, Turkish, Bosnian, Croatian, Serbian, Spanish, French, Italian; columns for Dutch, Arabic, Polish, Chinese, Portuguese, Hebrew, Ukrainian), registered in `Lang.kt`. Drafted by the assistant, **not reviewed by native speakers** (all languages except English). Reused existing texts (English labels): "Please wait …", "Key valid", "Key invalid", "Error {#0}", "No connection to the server.", "Remove keys".

### Request

`GET https://api.mdblist.com/{imdb|tmdb}/{movie|show}/{id}/?apikey=KEY`; the IMDb ID is used first, the TMDB ID otherwise. The key is cleaned to letters and digits (max. 64). The settings check makes one call for `tt0111161` (counts against the daily quota).

### Unverified (no MDBList key was available, no real call was made)

- The fields of one object in `ratings`: the parser reads `source` (string) and `value` (number, 0 < value <= 100). The schema at `https://api.mdblist.com/schema/?format=json` (read 2026-12-10) types `ratings` as an array of plain objects without fields. If the real field names differ, the line stays empty (safe failure); the parser then needs a fix.
- The scale of `value` per source (assumed: Metacritic 0-100, Letterboxd 0-5, Trakt 0-100 shown with "%", Roger Ebert 0-4, MyAnimeList 0-10).
- The source names `rogerebert` and `myanimelist` (the schema lists only imdb, tmdb, mdblist, tomatoes, popcorn, metacritic, trakt, letterboxd).
- Verified from the schema: provider and type values, `apikey` query parameter, 401 for a missing or wrong key, 404 when not found, 429 with `error` "Daily API limit exceeded!" or "API rate limit exceeded!" and a `Retry-After` header.
- MDBList terms of use for apps: not checked.

### Files

| File | Change |
|---|---|
| `MdbListLogic.kt` (new) | Pure logic: request, URL, key cleaning, outcome, parser, overlap filter, line text, cache format and expiry |
| `MdbListApi.kt` (new) | Key storage with `Secrets`, cache files, OkHttp call (`Net.base`), settings check |
| `DetailScreen.kt` | `MdbListLine` below the meta line (only with buttons shown, not for Live TV) |
| `SettingsHub.kt` | MDBList section on the API keys page; "Remove keys" also removes the MDBList key |
| `DictMdbList.kt` (new), `Lang.kt` | New texts in all languages |
| `MdbListLogicTest.kt` (new) | 25 JVM tests |
| `docs/BEHAVIOUR-REGISTER.md` | B-206, B-207 (B-146, B-147, B-204 and B-205 were taken on `dev`) |
| `CHANGELOG.md`, `docs/FEATURES.md`, `docs/TESTING.md` (T40) | Documentation |

### Test results

- `MdbListLogicTest`: 25/25 passed with kotlinc 2.0.21, JUnit 4.13.2 and org.json 20250517 on the JVM (not Gradle).
- Syntax check with kotlinc 2.0.21 of `DetailScreen.kt`, `SettingsHub.kt`, `Lang.kt` (before and after) plus the new files: all new messages are unresolved Android/Compose references or follow-ups of them; no syntax error.
- `behaviour-check.sh`: 320 markers, 0 missing. `ui-check.sh`: 0 entries over baseline (same result as before the change). `protected-check.sh feature/T-153-mdblist-plan`: only the new pref name `ipvio_mdblist` added (reason: decision 1). `english-check.sh`: no German in comments or docs; the UI, MSG and CODE findings are German translation keys that are in the dictionaries.
- Not run: Gradle build, `testDebugUnitTest`, Android Lint, device test.

### Additional test step (phase A)

8. Settings > API keys: enter TMDB and OMDb keys, then save and remove the MDBList key → the TMDB and OMDb fields and their stored keys are unchanged. Press "Remove keys" → all keys, MDBList included, are gone.

## Phase B – plan: MDBList lists as a browse source (2026-12-10, approved)

Status: **approved by the maintainer on 2026-12-10 with the proposals below (start now, list references device-wide and not backed up, any list by address or ID, refresh every 24 hours); implemented, see "Phase B – implementation".** Branch `feature/T-211-mdblist-phase-b` (from the phase A branch, PR #299 not merged yet).

Precondition from the phase split above: phase B starts "only after phase A is tested on device". Phase A is green in CI (unit tests and debug build) but **not device tested**. The maintainer decides whether to wait.

### Goal

The user adds MDBList lists in Settings. Each list becomes a category "MDBList · <list name>" in Movies and in Series (like the Letterboxd, Trakt and MyAnimeList categories today), with the titles of the list that are in the playlist. Titles not in the playlist are not shown.

### Facts checked (OpenAPI schema, read 2026-12-10)

- `GET /lists/{username}/{listname}/items` and `GET /external/lists/{listid}/items`, both with `apikey`.
- Response: object with `movies` and `shows` arrays. Item fields typed in the schema: `id`, `rank`, `title`, `imdb_id`, `ids` (`mdblist`, `imdb`, `tmdb`, `tvdb`), `mediatype`, `release_year`, `language`, `country`, `adult`. (Better than phase A: these names are in the schema. Still checked once with a real call.)
- Paging: `cursor` / `next_cursor` (preferred), header `X-Has-More`; `limit` per page (schema says max 1,000 on items; to confirm). `extended=ids_only` gives light TMDB-ID-only items, but the playlist has no TMDB IDs (see matching), so titles are needed.
- `GET /lists/{username}/{listname}` / `/lists/{listid}` give the list name (to confirm with a real call).

### Design (proposal)

1. **Adding a list:** Settings > API keys > MDBList section (only with a key): a field "List address" that accepts `https://mdblist.com/lists/<user>/<list>` or `<user>/<list>`, or a numeric list ID; "Add list"; each added list in a row with "Remove". At most 10 lists (quota). Pure parser `MdbListLogic.parseListRef()` with tests (rejects anything else; no free text goes into the URL).
2. **Matching:** the playlist items have no IMDb or TMDB IDs, so list items are matched by title and year with the existing `ListImportLogic.hitsChunks` (or `DbMatch.hits` in database mode), exactly as the Trakt sync does. `mediatype` decides movie or series. Same limits as the list import today (renamed titles are missed).
3. **Storage (needs approval, section 5 and 6):**
   - List references (user/list or ID, shown name) in `ipvio_mdblist` under a new key `lists` (JSON). That file is device-wide and **not** backed up. Alternative: profile-scoped and backed up (then a new file in `Backup.NAMES`). Proposal: device-wide, like the key, so nothing new travels in backups.
   - Matched title IDs in the existing profile-scoped file `ipvio_importedlists` under new keys `MDBList|<ref>`. Existing keys (`Letterboxd|WATCHED` and so on) are not touched; older app versions ignore the new keys. This file is in `Backup.NAMES`, so the matched IDs travel in backups (as the Trakt ones do). Removing a list deletes its key.
   - `ImportedLists.groups()` and `allIds()` gain the MDBList entries after the existing sources (order of existing categories unchanged). The category title uses the list name as is (raw text, not translated), prefixed with "MDBList · ".
4. **Refresh:** at app start (after the Trakt sync, same calm wait), at most every 24 hours, and with "Refresh lists now". Each list costs one request per page (1,000 items). With 10 lists that is about 10 to 20 requests a day of the free 1,000. A 401 or 429 stops the refresh until the next day, using the phase A pause. Failures keep the last matched IDs (no empty categories after a network error).
5. **Failures:** no key, a removed key or no network: the stored categories stay until the key is removed; removing the MDBList key removes the MDBList categories too.

### Affected files (planned)

| File | Change |
|---|---|
| `MdbListLogic.kt` | List reference parser, list item parser (movies/shows to `ListImportLogic.Row`), paging cursor, refresh due rule |
| `MdbListLists.kt` (new) | Fetch with paging, match, store; refresh scheduling |
| `ListImportApply.kt` (`ImportedLists`) | MDBList keys in `groups()`, `allIds()`, removal |
| `SettingsHub.kt` | List rows in the MDBList section |
| `MainActivity.kt` | One call to the automatic refresh after the start-up wait (as for Trakt) |
| `MdbListApi.kt` | `clearKey()` also removes the lists and their categories |
| `Dict*.kt`, `Lang.kt` | New texts in all 16 languages |
| `MdbListLogicTest.kt` | Parser, paging, ref parser, matching to rows, refresh rule |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/FEATURES.md`, `docs/TESTING.md` | Entries |

Not touched: `PlayerScreen.kt`, playlist sources, EPG, `Backup.kt` (if the list references stay device-wide), existing SharedPreferences keys.

### Risks

- Title matching misses or mismatches titles (same as the list import today).
- Large lists (thousands of items) cost several requests and some matching time; capped at 10 lists and done in the background.
- The new keys in `ipvio_importedlists` travel in backups; restoring on a device without the MDBList key shows the categories until the next refresh fails, then they stay (the IDs are not secret).
- MDBList terms of use still unchecked.

### Open decisions for the maintainer

1. Start now, or after the phase A device test (the original plan says after)?
2. List references device-wide and not backed up (proposal), or per profile and in backups?
3. Which lists: any list by address or ID (proposal), or also "my lists" from the key owner's account (`/lists/user`, one more request)?
4. Refresh every 24 hours (proposal) or only by hand?

### Test steps (after implementation)

1. With a key, add a public list by its address → "MDBList · <name>" appears in Movies and/or Series with the playlist titles of that list.
2. Add a list by numeric ID → same.
3. Enter a wrong address → error text, nothing stored.
4. "Refresh lists now" with the network off → categories stay as they were.
5. Remove the list → its category disappears. Remove the MDBList key → all MDBList categories disappear.
6. Backup → the file contains no MDBList key; the list references are not in it (if device-wide).
7. Database mode playlist → same results as in-memory mode.

## Phase B – implementation (2026-12-10)

### Decisions (maintainer, 2026-12-10)

1. Start now, before the phase A device test.
2. List references device-wide in `ipvio_mdblist` (key `lists`), not per profile, not in backups. `Backup.kt` and `Profiles.kt` unchanged.
3. Any public list by address (`mdblist.com/lists/<user>/<list>` or `<user>/<list>`) or numeric MDBList list ID (`/lists/{id}`). External lists (`/external/lists/…`) and "my lists" are not supported.
4. Automatic refresh at most every 24 hours, plus "Refresh lists now".

### What was built

- `MdbListListsLogic.kt` (new, pure; a separate file instead of growing `MdbListLogic.kt`): address parser (letters, digits, `.`, `_`, `-` only; nothing else reaches the URL), info and items URLs (`limit=1000`, cursor percent-encoded), list name parser, items to `ListImportLogic.Row` (movies, then shows; `mediatype` decides; year 1870 to 2100), paging (`next_cursor` at the top level or in `pagination`; `has_more = false` ends it; at most 5 pages = 5,000 titles per list), hit IDs in list order, stored references (JSON, invalid entries dropped, max. 10), add checks, category title, daily refresh rule.
- `MdbListLists.kt` (new): add (one list info call, then the items of that list), remove, clear all, automatic and manual refresh in the background. Matching with `DbMatch.hits` in the database mode, otherwise `ListImportLogic.hitsChunks`, as the Trakt sync does. A list whose call fails keeps its last titles; a wrong key (401/403) or the limit (429) pauses all MDBList calls for 1 hour (shared with phase A). The time of the last complete refresh is stored per profile (`MDBList|@sync` in `ipvio_importedlists`). The `Diag` lines carry counts and HTTP status only, never the key or list addresses.
- `ListImportApply.kt` (`ImportedLists`): `allIds()` and `groups()` add the MDBList lists after the existing sources; new `setList`, `removeList`, `listSyncMs`, `setListSyncMs`. Existing keys and categories unchanged.
- `MdbListApi.kt`: `clearKey()` also removes the lists (`MdbListLists.clearAll`); new internal helpers `currentKey`, `paused`, `pauseFor`, `get` shared with the lists.
- `SettingsHub.kt`: `MdbListListsSection` below the MDBList key buttons, only with a key.
- `MainActivity.kt`: `MdbListLists.autoRefresh` right after the Trakt auto sync (same wait and calm moment).
- `DictMdbList.kt`: 13 new texts in all 16 languages (drafted by the assistant, not reviewed by native speakers). Reused: "Please wait …", "Key invalid", "Error {#0}", "No connection to the server.", "Load a playlist first, then sync." (English labels).

### Unverified

- The place of `next_cursor` (top level or in `pagination`) and `has_more`; both are read. Without a cursor only the first 1,000 titles are read.
- The list info answer for a numeric ID of a non-MDBList (external) list; such IDs are expected to give 404 ("The list was not found.").
- No real call was made (no key here).

### Known limits

- Removing a list or the key removes the stored titles only in the active profile; other profiles stop showing the category at once (the list reference is gone), their stored IDs stay unused in their file.
- The category name is the list name as MDBList sends it (not translated).
- A list added while a refresh runs gets its titles with the next refresh.

### Test results

- `MdbListListsLogicTest` 14/14 and `MdbListLogicTest` 25/25 with kotlinc 2.0.21, JUnit 4.13.2, org.json 20250517 on the JVM (with a scratch stub of `Item` and `Kind` for this run only, not committed). Not Gradle.
- Syntax check of `SettingsHub.kt`, `MainActivity.kt`, `ListImportApply.kt`, `MdbListApi.kt` (before and after) plus the new files with kotlinc: all new messages come from the missing Android, Compose and OkHttp classes; no syntax error.
- Not run: Gradle build, `testDebugUnitTest`, Lint, device test, a real API call.

