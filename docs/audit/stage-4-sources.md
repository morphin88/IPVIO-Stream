# Stage 4: Sources and network (Xtream, Stalker, TLS, DNS)

- Read at commit `498b127fa66e5e7b9797e39b33f3bcb089fb7281`.
- Files: all 41 files of `stage-files.py 4`, read completely. Files not read: none. Also read, in parts, as callers: `PlayerScreen.kt`, `PlayerUaHttp.kt`,
  `PlayerStream.kt`, `PlaylistStore.kt`, `LiveTap.kt`, `LiveTimeshift.kt`, `LivePreview.kt`, `DualView.kt`, `CatalogIndex.kt`, `Meta.kt`, `Diag.kt`, `Recorder.kt`.
- Checks run: one small JVM program outside the repository with OkHttp 4.12.0 (S4-01). Everything else comes from reading. No Gradle, no unit
  tests, no device, no portal and no provider were available, so statements about how a real portal answers are marked **unverified**.
- Paths are below `app/src/main/java/com/ipvio/stream/`.
- Count: 0 critical, 5 high, 11 medium, 8 low.

"Core" in the last column = allowed as a contained fix in its own commit with a test (skill, "Limits").

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S4-01 | `HostFailover.kt:171-187` | Bug, crash | high | A playlist with a backup server: when the main server answers 401, 403, 404 or 5xx **with a body** (an error page), the next request throws `IllegalStateException` instead of asking the backup server. The live rewind buffer and recordings do not catch it: the app closes. | Do not hold an open response. Read the refusal into memory (`peekBody` with a small limit), close it, and rebuild it only when no server works. Also closes the leak on cancel (`:184`). Test with two local servers. | Low. The error body kept for the caller must stay the same (list error text). | Core |
| S4-02 | `PlayerScreen.kt:894`, `:1097`; `LiveTimeshift.kt:248-256` | Bug (#504) | high | Portal stream fails: every automatic retry asks the **same** address again. The portal's short-lived link is fetched only once. | For `StalkerLogic.isItem(cur.url)`: after the first failed round, resolve again before the retry, with the existing pauses and the retry count kept. Fewer inner Media3 repeats for a portal link. | Medium. More `create_link` calls; keep the pause and do it once per round. Position of a movie must be kept. | Core |
| S4-03 | `PlayerScreen.kt:870-872`, `:1281` | Bug | high | The player judges a portal stream by its placeholder `stalker://KEY/…`, not by the real address. A live 401/403 never gets the quiet retries of 3, 5, 8, 12 s, but one useless "browser identifier" retry after 250 ms and then the final error with the text for a foreign host. | Use `resolvedUrl` for the host, and count every portal item as "own provider". | Low. | Core |
| S4-04 | `StalkerApi.kt:129-131`, `:159`, `:204`, `:213-214`, `:240-251`; `PlaylistStore.kt:1775-1799` | Data loss (stored list) | high | One failed request during a portal update gives a shortened list that counts as complete and replaces the stored one (no movies, no series, or only some channels). | Tell "failed" from "empty" in `categories()` and `paged()`. On a failure throw an "incomplete" error when a stored list exists, so it stays shown. | Medium. Portals that never answer one of these requests must still load: only refuse when the stored list had that type. | Core |
| S4-05 | `StalkerApi.kt:22`, `:97-127`, `:645-652` | Speed, UX | high | Portal not reachable: a channel start can show only the loading circle for 2 minutes (connect timeouts) up to 8 minutes (read timeouts) before a message comes. | Stop the endpoint loop at "no connection" when the endpoint is already known; a `callTimeout` for login and `create_link`; an upper limit for the whole resolve. | Low to medium. Slow portals need enough time (30 s or more). | Core |
| S4-06 | `StalkerApi.kt:97-127`, `:604` | Bug, network | medium | Login is not single-flight and a cancelled resolve goes on. After 10 minutes two callers (player, preview, second picture, title index) can log in at the same time. The code itself says that a second login can end the first one's token (`:458-460`). Zapping leaves old `create_link` requests running to the end. | One lock per portal around the login; cancel the OkHttp call with the coroutine. | Medium. A lock must not hang behind a dead portal (needs S4-05). | Core |
| S4-07 | `StalkerApi.kt:654`, `:669`; `StalkerLink.kt:78-85` | Bug | medium | Live channel, portal answers "429" or "limit": the answer is ignored (`if (live) continue` comes before the check of `stopped`), so a forced login and more `create_link` requests follow at once. Then the address from the channel list is played, and the user sees an HTTP error of the stream server instead of the portal's reason. | Check `stopped` first for live too; use the list address only when the portal gave no reason. | Medium. Some portals may play only through the list address: keep it for "no answer". | Core |
| S4-08 | `StalkerApi.kt:594-601`, `:655-666` | Bug | medium | Movie or episode, session expired, portal answers with status 401 or 403 instead of the text "Authorization failed": no new login. The title fails until the 10 minutes of `SESSION_MS` are over. | Treat 401/403 of `create_link` like "Authorization failed" once. | Low. | Core |
| S4-09 | `LiveTap.kt:126-161` | Bug | medium | With live rewind on, or while recording, a portal stream is requested without the portal cookie (`StalkerStreamLogic.cookieFor` is used only in `PlayerUaHttp.kt:49`). A portal that needs it (#309) refuses. The buffer also reconnects without end to the same portal link and never says which status came. | Add the cookie in `LiveTap.run`; end with a message after some refusals. | Low. | Core |
| S4-10 | `LiveTap.kt:244` | Bug | medium | The buffer is shared by equal address. Every portal resolve gives a new address, so going back to a portal channel that is being recorded opens a second connection. Accounts with one connection then lose one of the two. | Share by channel id for portal items. | Low. | Core |
| S4-11 | `StalkerApi.kt:67-75`, `:57-61`, `:195-201` | Memory | medium | `get_all_channels` is read into one String and then into a full JSON tree. Estimate for 60,000 channels: about 90 MB of text plus several hundred MB of objects. No size limit. The out-of-memory error is caught later (`PlaylistStore.kt:3446`), so the load fails; the page-by-page way that would work is never tried. Runs once per update. | Read entry by entry with `JsonReader`, as `XtreamApi` does. | Medium. Portals put text before the JSON (`jsonOf`). | Core |
| S4-12 | `AppDns.kt:60-66` | Bug, speed | medium | Own DNS server set, and it answers the A question but not the AAAA question (time-out): the good answer is thrown away, the next server or the system DNS is asked. Up to 3 s per server for every new lookup, no memory of the failure, and the setting has no effect without a hint. | Keep the A answer when AAAA fails; remember a failed AAAA for some minutes. | Low. | none |
| S4-13 | `PlaylistStore.kt:1021`, `:1715`; `LazySeries.kt:185`; `SettingsHub.kt:1565`; `ProviderInfo.kt:21`; `Catchup.kt:186`, `:197`; `Epg.kt:81`, `:427`, `:620` | Bug | medium | The identifier (User-Agent) chosen for a playlist is not used everywhere. The category order always sends the VLC value; series and account end of another shown playlist send the active playlist's value; provider info, archive and guide send OkHttp's own. A provider that refuses that value answers 403: no category order, plot, archive or guide, without a message. | One helper "identifier for this address" (as `PlayerUaLogic` does for streams) in these places. | Medium. A provider that accepts today's value could refuse the other one; repeat once with the old one. | Core |
| S4-14 | `StalkerStreamLogic.kt:15-22` | Bug | medium | Two logins (two MACs) on the same portal: streams of the second login carry the cookie of the first. | Give the key of the item to the lookup, not only the host. | Low. | Core |
| S4-15 | `StalkerApi.kt:604-671` | Diagnostics | medium | Nothing about the portal link reaches the diagnostics log: link given or list address used, own host or other host, attempts, with a `play_token` or not. #504 cannot be decided from a log. | One masked `Diag.note` per failed start (no address, no MAC, no token). | Low. | none |
| S4-16 | `ProviderInfo.kt:61-107` | Speed | medium | Without TMDB, every opened series without stored info scans the whole series file (all fields into a map and a normalised name for each of up to 60,000 entries). The file is loaded once a day per account. Two calls at once write the same `.tmp` file. | Build a small index (name to position) once per download; one lock per account. | Low. | none |
| S4-17 | `StalkerApi.kt:169` | Bug | low | A list read page by page ends at 800 pages (about 11,200 channels with 14 per page) without a note. | Count by `MAX_CHANNELS` only and note the cut. | Low. | Core |
| S4-18 | `StalkerApi.kt:559-564` | Privacy | low | Up to 240 raw characters of the portal's guide answer go into the diagnostics log unmasked. They are visible in the public log of #504. Usually programme texts. | Pass them through `StalkerLink.mask` and shorten them to the field names. | Low. | none |
| S4-19 | `StalkerLink.kt:111-123`, `StalkerApi.kt:670` | Privacy | low | `mask` does not hide `/USER/PASS/123` when `/live/`, `/movie/` or the like is missing before it. The text is shown on screen under the error. | Mask the last two path parts before a number too. | Low. | none |
| S4-20 | `XtreamLogic.kt:214-217` | Privacy | low | The diagnostics line for the episodes of a series takes up to 5 characters after the last dot of the address as "file type". An address without a file extension puts a piece of its host or path there. PR #375 fixes this with a list of known extensions; open in `dev`. | Take over PR #375. | Low. | none |
| S4-21 | `PlaylistStore.kt:647-654`, `StalkerApi.kt:67-75` | UX | low | Cancel during a portal load waits for the running request (up to 60 s read time): the portal client has another dispatcher than the one that is cancelled, and `call` is set only for list downloads. | Keep the running portal call and cancel it. | Low. | Core |
| S4-22 | `PlaylistExpiry.kt:97-99`, `:109` | Bug | low | The reminder "subscription ends" is marked as sent even when the notification permission is missing. After the permission is given it does not come again. | Mark only after a real notification. | Low. | none |
| S4-23 | `CategoriesScreen.kt:556`, `:732`; `StalkerMore.refsOf` | Speed | low | The first `total()` of a portal playlist reads its small file on the UI thread, behind a lock. | Read it in the background when the list is shown. | Low. | none |
| S4-24 | `XtreamApi.kt` (temporary files `ipvio_vod*.part`, `ipvio_ser*.part`) | Storage | low | Stay in the cache folder when the app is ended during a load. No clean-up found. | Delete files older than a day at the start of a load. | Low. | none |

## The high findings

### S4-01 Backup server never asked, app closes while recording

- **Input:** an Xtream playlist with at least one backup server. The main server answers 401, 403, 404 or 5xx with any text in the answer.
- **Path:** `HostFailover.Interceptor.intercept` keeps the refused response open in `refusal` (`HostFailover.kt:175`) and calls `chain.proceed` for the
  next server (`:171`). OkHttp allows no second request while the first body is open and throws `IllegalStateException`. The `catch` at `:183` takes only `IOException`.
- **Run:** a JVM program with the same pattern and OkHttp 4.12.0, two local servers. It copies the pattern; it is not the app's own class:
  - 403 and 503 with a body of 12 characters: `IllegalStateException: cannot make a new request because the previous response is still open`.
  - 403 and 503 with an empty body: the backup server's answer arrives. This is why the feature can look fine in a test.
- **Who is hit:** every client made from `Net.base` (`Net.kt:17`): list, API, guide, archive, provider info. Most of them catch `Exception` and show the first server's
  error. `LiveTap.run` (`LiveTap.kt:153`) catches only `IOException` and runs on its own thread, so the exception reaches the app's handler (`Mem.kt:119-128`) and the app closes
  (from reading, not run on a device). It needs live rewind switched on, or a running recording.
- **Why nothing else catches it:** `HostFailoverLogicTest` covers only the choice of addresses, not the interceptor. The player itself uses `DataSourceWrapper` and is not hit.

### S4-02 A portal link is asked again and again (#504)

- **Input:** a Stalker channel whose stream server answers 520 (or any 5xx, or breaks off).
- **Path:** `LaunchedEffect(cur.url, openTick)` calls `StalkerApi.resolve` once (`PlayerScreen.kt:1083`, `:1097`). `onPlayerError` then calls `LiveTimeshift.reconnect(player)` or
  `player.prepare()` (`:894`): same media item, same address, same `play_token`. The same holds for the stall check (`:804`), the end of the stream (`:944`),
  the return from the background (`:1041`, `:1044`) and a new network (`:1069`). Only "Try again" raises `openTick` (`:394`) and gets a new link (T-489).
- **How often:** 520 is not final (`IptvRetryRules`), so Media3 asks 7 times per round with pauses of 0 to 5 s (about 15 s), and the app makes 50 more rounds for live and
  3 for a movie (`PlayerTuningLogic.kt:54-58`). That is up to 357 requests for live and 28 for a movie, all to one address.
- **Why nothing else catches it:** T-489 left the automatic retries as they were on purpose. Nothing in the player knows that the address has an end.

### S4-03 A portal's 401/403 is taken for a foreign host

- **Input:** a Stalker live channel that answers 401 or 403 for some seconds, for example because the portal still counts the connection of the preview or of the channel before.
- **Path:** `StreamHeaderLogic.split(cur.url)` (`PlayerScreen.kt:870`) gets `stalker://KEY/live/HEX.ts`. `PlayerUaLogic.hostOf` returns `KEY` as the host, so `isProviderHost` is always false.
  `shouldBrowserRetry` is true for a 403: the browser identifier is stored for the "host" `KEY`, which no request has, and the same request goes out after 250 ms.
  Then `LiveRecoverLogic.limitRetry` needs `providerHost` and gives false; 401/403 is permanent; the final error comes, with the text for a foreign host.
- **Why nothing else catches it:** the once-only repeat with Android's identifier (T-508) leaves out portals (`DeviceUaLogic.providerHost`). The diagnostics line also says "playlist host: no" for
  every portal, which leads a reader of the log in the wrong direction.

### S4-04 A failed portal request shortens the stored list

- **Input:** a portal update (by hand or planned) during which one request fails: time-out, 429 after the wait, 5xx.
- **Path:** `StalkerApi.categories` returns an empty map for every failure (`StalkerApi.kt:131`). When this is `vod` or `series` `get_categories` (`:213-214`), the list has no movies or no series.
  When `get_all_channels` fails, `paged` ends quietly at the first failed page (`:159`) and its result is ignored (`:204`). Categories that fail twice are left out (`:240-248`).
  `write` only refuses a list with no entry at all (`:251`). `downloadStalker` (`PlaylistStore.kt:1775-1799`) and `loadInner` (`:3391`, `:3397-3400`) then store it over the old one.
- **Effect:** movies or series are gone until the next complete update. Whether favourites are also dropped was not checked (**unverified**).
- **Why nothing else catches it:** Xtream has "incomplete" checks (`XtreamApi.kt:368-403`); Stalker has none, and `loadInner` checks only for an empty list.

### S4-05 Minutes of loading circle when the portal is down

- **Input:** the portal host does not answer; the user opens a channel after the 10 minutes of `SESSION_MS`.
- **Path:** `login` tries 4 to 5 addresses with two handshake forms each (`StalkerApi.kt:105-109`, `StalkerLogic.kt:81-93`). `call` returns null for "no connection", but the loop only stops for 429.
  8 requests with 15 s connect time are 120 s; with a server that accepts and stays silent, 60 s read time each, 480 s. There is no `callTimeout` (`:22`).
  With a session still valid, `create_link` fails first and the forced login follows, so the time is added.
- **Why nothing else catches it:** the player has no media yet, so it is idle and the stall check (`PlayerScreen.kt:790`, only while buffering) does nothing. Back works.

## Answers to the questions of this stage

**#504 (portal, HTTP 520 again and again)**

| Question | Answer |
|---|---|
| Does the app ask for a new link? | No, not in the automatic retries (S4-02). Only "Try again" does. |
| Does it use an expired token again? | It uses the same link and token for all retries. Whether that token had expired is **unverified**. |
| Too many connections? | Possible, not proven: parallel logins and requests that go on after zapping (S4-06), a second connection while recording (S4-10). |
| Retries without a pause? | No. Media3 waits up to 5 s, the app up to 10 s. Only the first repeat of each round comes at once. |

The times in the log fit the retry rounds (about 16 s between open and error). But the **first** request with a fresh link also got 520. So S4-02 explains why it repeats, not why it
begins. Three possible first causes, all **unverified**: the list address was played after a refused `create_link` (S4-07); the stream server refuses the identifier, which 1.5.8 changed for portals;
a connection limit. S4-15 would tell them apart in the next log. Fixing S4-02 may not solve the report.

**#478 (HTTP 403 on streams, T-508 / B-790)**

The repeat with Android's own identifier is sound: one time, remembered per host, used by the player, preview, second picture and the live buffer. It covers only status 403 and never a portal.
A provider that refuses an identifier with 401, 404 or 5xx is not helped. Whether it solves the reporter's case is **unverified**.

**Other points asked for**

- Unclosed responses: only S4-01. All others are closed with `use`.
- Missing timeouts: every client has connect and read timeouts; the missing upper limit matters for portals (S4-05).
- Large answers: S4-11. Xtream lists are read entry by entry.
- Secrets in logs: no login, MAC or token found in the diagnostics lines of this stage; see S4-18 and S4-19 for the two weak spots.

**Open pull requests**

- PR #506 (#479 and the fallback after 401/403): read and consistent, its points are not listed again. One gap it does not change: when the API is already marked as the good way for a login
  and then answers 401/403, `apiOrList` (`PlaylistStore.kt:1687-1693`) throws without trying the list address.
- PR #375: only the file type in the episode line belongs to this stage (S4-20).

## Known, not listed again

- T-185 (fixed MAG250 values and time zone), T-259 (cause not confirmed), TECH-DEBT 21 (no queued copy for portals), 29 and 30, `docs/SECURITY.md` item 7 (fallback to HTTP).

## Smaller points, one line each

- `AppDns.kt`: answers over UDP are not bound to the address of the server that was asked.
- `smod_` files of removed playlists seem to stay (**unverified**).
