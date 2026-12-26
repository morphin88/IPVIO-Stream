# T-541 A failed request during a portal update no longer shortens the stored list

Finding S4-04 (`docs/audit/stage-4-sources.md`). T-542 (the portal's play address) is the second part of this file.

## Goal
A request that fails during an update of a Stalker portal (no connection, time-out, HTTP 408, 429 after the wait, 5xx, session refused) never
replaces a complete stored list with a shorter one. A portal that always refuses a part loads as before.

## Cause (from the code)
`StalkerApi` treated "failed" like "empty". A failed `get_categories` gave a list without movies or without series, a failed page ended
the channel list there, and a category that failed twice was left out. The result counted as complete and was stored over the old list.
A failed `get_genres` moved every channel into the group "Other".

## Change
- `StalkerApi.write` knows for every request whether it failed or the portal answered. HTTP 401, 403, 404, an answer without a list and an
  empty list are answers, as before.
- What failed is taken over from the stored whole list (`pl_<key>.m3u.gz`), read line by line and only when something failed: all channels
  not yet written, all movies, all series, or single categories. Entries the update has already written are not added again. The note which
  categories have further pages is taken over in the same way.
- Channels whose groups failed keep the group they have in the stored list.
- When the stored list cannot be read although it has that part, the load ends with the existing message "The playlist arrived incomplete.
  Please try again later." and the stored list stays.
- One line in the diagnostics log: which parts had no answer and how many stored entries were kept.

Why take over instead of stopping with an error (the proposal of the finding): a portal with hundreds of categories in which one fails at
every update, or whose series area broke for good, would never be updated again. Now everything that was answered is new, and only the rest is old.

Not changed: file names and formats, requests, their order and pauses, the first load of a playlist, the texts.

## Affected files
`StalkerKeepLogic.kt` (new), `StalkerApi.kt`, `PlaylistStore.kt` (`downloadStalker`, new `stalkerStored`), `StalkerKeepTest.kt` (new).

## Acceptance criteria
Steps of B-821 pass.

## Risks
- A part that worked once and then fails for good with 5xx or a time-out keeps its old titles until the portal answers or refuses it.
  "Reload" does not remove them; deleting the playlist and adding it again does.
- An update with a failed part counts as done: the next try is the next planned update or a reload by hand. The screen does not say so.
- A portal that sends no total number of channels: a 5xx after the first page still counts as the end of the list, as before.
- HTTP 200 with a page of text instead of data (a maintenance page) counts as an answer, as before.
- A portal that gives a channel another command at every load: after a failed page such channels can appear twice until the next complete
  update (**unverified** whether such portals exist).

## Test results
- `StalkerKeepTest` runs `StalkerApi.write` against a small local portal: 10 tests. With the take-over switched off, 5 of them fail.
- Gradle in the cloud session: `testDebugUnitTest assembleDebug`: 3,850 tests (10 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,829 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: a device, a real portal. No test covers `downloadStalker` itself (it needs Android).

## Status
Done in code, not device tested.

# T-542 The play address of a portal item

Findings S4-05, S4-07 (429 only), S4-08, S4-15, S4-18, S4-19 and S8-04.

## Goal
A portal that is down ends in a message instead of minutes of loading circle, a session that expired does not make a title fail, and the
diagnostics log shows how a play address came about, without private data.

## Change
- **Time (S4-05):** 25 s after the start of a request for a play address, a request without a connection is the last one. Before, up to eight
  further requests waited for the same time-out (15 s to connect or 60 s to read). Longest wait now by calculation: about 25 s plus one request
  of up to 75 s; a host that does not accept connections: about 30 s. A portal that answers, however slowly, is asked as before, and so is one
  that fails fast. Loading the list is not changed. An API address that hung is tried last the next time, so a portal of which only
  another address works is still found.
- **429 (S4-07):** a channel is still asked a second time, but with the same session. The new login in between only added requests.
- **401 and 403 (S4-08):** for a movie or episode, one new login after all request forms failed and one of them, or the file list, was answered with 401 or
  403. Then it is the portal's answer.
- **Log (S4-15):** "Stalker link (channel): from the portal, other host, no play_token", "address of the channel list, …, the portal said:
  HTTP 429" or "none, the portal said: …". Only fixed words, codes and the portal's error word. Written when it differs from the last line of
  that kind, because every retry asks for an address (T-543).
- **Guide probe (S4-18, S8-04):** reads the first 2 KB instead of the whole guide of the portal and logs object or list, size and field names, no content.
- **Mask (S4-19):** `/name/password/123` is hidden without `/live/` in front of it, too.

## Not done, and why
- S4-07, "limit" (stream limit of the account): the new login after it stays. On some portals it could be what frees the old stream (**unverified**), and
  zapping would lose that second chance.
- S4-07, address of the channel list: still used after 429 or "limit". A portal may play only through it. The portal's reason is now in the log.
- S4-05, `callTimeout`: not needed for the cases above; a server that sends one byte at a time can still hold a request open.
- S4-06 (one login at a time, cancel old requests): not part of this task.

## Affected files
`StalkerApi.kt`, `StalkerLink.kt`, `StalkerLinkTest.kt`, `StalkerResolveTest.kt` (new). No signature that `PlayerScreen.kt` uses has changed.

## Acceptance criteria
Steps of B-822 pass.

## Risks
- A portal that needs more than 25 s for a request **and** then drops it was asked again before; now the message comes.
- A title that a portal refuses for good with 401 or 403 costs one login and one more round (at least 1.5 s) before the message.
- Whether #504 is helped is open: the log line only shows which address was used.

## Test results
- `StalkerResolveTest`: 9 tests of the address request against a small local portal. `StalkerLinkTest`: 3 new tests (mask, log words, shape of the guide answer).
- Gradle in the cloud session: `testDebugUnitTest assembleDebug`: 3,862 tests (12 new), 0 failed, 2 skipped; debug build ok.
- Check scripts clean.
- Not run: a device, a real portal, real time-outs (the tests set the time limit to 0). `probeEpg` itself has no test.

## Status
Done in code, not device tested.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- Stalker portals: when a request fails during an update (time-out, "too many requests", server error), the channels, movies, series or categories it belongs to stay as they were in the stored list. Before, they disappeared until the next complete update (T-541, B-821). Not tested with a real portal.

- Stalker portals: when the portal cannot be reached, a channel start ends with a message after about half a minute to a minute and a half. Before, the loading circle could stay for up to eight minutes (T-542, B-822). Times calculated from the code, not measured.
- Stalker portals: a movie or episode asks for a new login once when the portal answers with 401 or 403, instead of failing until the session ends (T-542, B-822). Not tested with a real portal.
- Diagnostics: the log shows how the play address of a portal item came about, without the address. The guide check of a portal reads only the start of the answer and logs no programme texts any more (T-542, B-822, #504).

### docs/BEHAVIOUR-REGISTER.md
### B-821 A failed request during a portal update does not shorten the list (T-541)

- Expected: when a Stalker portal does not answer a request during an update (no connection, time-out, 429, 5xx, session refused), the part it belongs to (channels, movies, series, a single category, the channel groups) stays as in the stored list, and everything else is new. When the stored list cannot be read, the load ends with "The playlist arrived incomplete. Please try again later." and the stored list stays. A part the portal refuses (401, 403, 404) or answers with nothing is left out. The first load of a portal takes what it gets.
- Marker: `if (o == null) { lost = r.lost && (page == 1 || sized || r.code < 500); break }` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `if (r.lost) lostCats.add(c) else lostCats.remove(c)` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `fun failed(code: Int): Boolean = code == 408 || code == 429 || code in 500..599` in `app/src/main/java/com/ipvio/stream/StalkerKeepLogic.kt`
- Marker: `stalkerStored(c, u)) { more = it }` in `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`
- Test steps (**not device tested**): 1. Portal playlist with movies and series: reload it and switch the network off for some seconds while "Loading categories" is shown, then on again: movies, series and all categories are still there. 2. Settings > Diagnostics > Log has the line "Stalker: no answer for …". 3. Open a category that was kept and scroll: further titles load. 4. Reload without a disturbance: the list is complete and new. 5. Add a portal without a series area: it loads as before.

### B-822 Play address of a portal: time limit, new login, log line (T-542, #504)

- Expected: when a Stalker portal cannot be reached, starting a channel or title ends with the message that the portal gave no address, after about 30 s (no connection) to about 100 s (connection without an answer). A portal that answers slowly still plays. After "too many requests" a channel is asked once more without a new login. A movie or episode logs in again once when the portal answers 401 or 403. The log has "Stalker link (channel): …" or "Stalker link (title): …" when the kind of address changes, without address, name, MAC or token. "Stalker EPG probe" (B-023) names object or list, size and field names only.
- Marker: `if (gone && now() >= until) break` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `val relogin = attempt > 0 && !limited` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `if (denied && attempt == 0 && now() < until) continue` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `StalkerLink.answerShape(r.peekBody(PROBE_BYTES).string()` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `t = LOGIN_PATH.replace(t, "/USER/PASS/$1")` in `app/src/main/java/com/ipvio/stream/StalkerLink.kt`
- Test steps (**not device tested**): 1. Portal playlist: channels, movies and episodes play, zapping is as fast as before. 2. Block the portal's address in the router, start the app, open a channel: the message comes after about half a minute, Back works at any time. 3. Allow it again and press "Try again": the channel plays. 4. Settings > Diagnostics > Log: a "Stalker link" line without address; after a load one "Stalker EPG probe" line without programme titles.

### docs/TESTING.md
| T421 | Portal update with a failed request (T-541): `StalkerKeepTest` against a small local portal (each part fails with 503, 520, 429, a closed connection and a refused session: same entries and same further categories as before; channels page by page; channel groups; a part that is always refused; titles that are gone; a stored list that cannot be read; entries of another login) | exists; run with Gradle in the cloud session; no real portal |
| T422 | Play address of a portal (T-542): `StalkerResolveTest` against a small local portal (429, 401, 403, "limit", refused session, closed connection, one refused request form, portal gone with and without time left, an API address that hangs), `StalkerLinkTest` (login in a path is hidden, words of the log line, shape of the guide answer) | exists; run with Gradle in the cloud session; no real portal, no real time-outs |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-541 (B-821, TESTING T421): parts of a Stalker portal that fail during an update are taken over from the stored list. Open: device test with a real portal.
- T-542 (B-822, TESTING T422): play address of a portal item with a time limit, one new login after 401/403, a log line for #504. Open: device test, S4-06 (one login at a time), "limit" on a channel.
