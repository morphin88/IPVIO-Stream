# T-160 – Phone remote: three tabs, D-pad and colour key shortcuts (issue #245)

Status: **IMPLEMENTED (8 Dec 2026), not compiled, not device tested.** Approved by the maintainer on 8 Dec 2026 ("all in one go").
CLAUDE.md sections 5 and 6 apply: phone-remote routes are protected, phone-to-TV control is security-relevant, and a new
stored setting (step c) changes the storage format.

Issue: #245 "Phone remote: three-tab page with D-pad and colour key shortcuts" (maintainer).
Branch: `claude/issue-245-phone-remote-tabs` (from `dev`).

## Task ID

The issue names T-151, T-152 and T-153 (drafts on `claude/festive-hamilton-ivuu3j`). Those IDs are taken by other work:
T-151 by PR #244 (guide) and PR #251 (score alerts), T-152 on `dev` (HLS keyframes), T-153 by PR #253 (series) and PR #247
(custom EPG). T-159 is claimed by PR #256. This plan therefore uses **T-160** with four subtasks:

| Subtask | Content | Draft it replaces |
|---|---|---|
| T-160a | Three-tab page: Remote, Search, Setup | T-152 draft |
| T-160b | `key` api name and key injection on the TV | T-151 draft |
| T-160c | Colour keys as configurable shortcuts (press and hold) | T-153 draft |
| T-160d | Browse movies and series with posters, rating and description | new (maintainer, 8 Dec 2026) |

Order: a, b, d, c (see below). Each subtask is its own commit with its own register entry and CHANGELOG line. The drafts on
`claude/festive-hamilton-ivuu3j` are superseded by this file.

## Analysis (verified in the code on `dev`, 8 Dec 2026)

### Where the phone remote lives

| File | Role |
|---|---|
| `PhoneImport.kt` | The HTTP server (plain `ServerSocket`, first free port 8765 to 8775, one thread per connection, 15 s socket timeout). Route table in `handle()`. `GET /r` serves `RemoteLogic.page(li)`; every `GET /api/<name>` is checked with `codeOk(query["code"])` and passed to `api`. |
| `RemoteHub.kt` | Starts the server (`start()`), answers the api names in `handle()` (`search`, `prog`, `resume`, `cats`, `channels`, `groups`, `hide`, `favs`, `fav`, `lists`, `list`, `eps`, `play`, `ctl`, `state`, plus the settings names forwarded to `RemoteMore`). `ctl` knows `stop`, `pause`, `skip`, `vol`. `onMain()` runs a block on the main thread and waits up to 2 s. |
| `RemoteLogic.kt` | Pure logic (no Android imports): JSON helpers and `page(li)`, the whole phone page as one HTML/CSS/JS string. German text is the key (`tr(li, de, en)`, other languages through `I18nCore.translate`). |
| `RemoteMore.kt` | Settings and Sports Hub api names (`pls`, `plmain`, `plren`, `pldel`, `vcats`, …, `swatch`). |
| `RemoteUi.kt` | TV card with QR code. The QR link is `http://<ip>:<port>/r?code=<code>`. Opened from the sidebar and from Search. |
| `MainActivity.kt` | `dispatchKeyEvent` override (Calm, sports-alert jump). `goTab(id)` switches area; `openEpg()` starts the last watched channel and opens the guide in the player. Collects `RemoteHub.playReq` and `closeTick`. |

### The page today (`/r`)

Header: search field and a gear button. Below it a row with five buttons (`#tabs`: Movies, Series, Live TV, Sport, TV guide).
A fixed player strip at the bottom (`#ctl`: -30 s, -10 s, Pause / Play, +10 s, +30 s, Stop, Vol -, Vol +) and a "now playing"
line polled every 3 s through `state`. The gear opens `settings()`: Playlists (make main, rename, delete, add M3U or Xtream),
Live TV / Movie / Series categories, Import list, Favorite teams, Parental control, App language. Light theme through
`@media (prefers-color-scheme: light)` (B-115).

### Routes and parameters (protected, CLAUDE.md section 5)

- `/r` exists (`"GET /r"` in `PhoneImport.handle`).
- **`/b/CODE` does not exist in the code.** Searched all Kotlin and docs on `dev`: it is named only in `CLAUDE.md`,
  `docs/FEATURES.md`, `docs/BEHAVIOUR-REGISTER.md` B-115, the protected-check command and older task files. T-037 already
  recorded this as unverified. Nothing in this plan adds or touches a `/b/` route. Recommendation: the maintainer decides
  whether `/b/CODE` should be removed from the protected list or refers to something outside this repository.
- The access code travels as the `code` query parameter on every `/api/` call. The page reads it from the URL or
  `sessionStorage` (`ipvio_code`).
- This plan adds **one new api name, `key`**, under the existing `/api/` prefix. No existing route, api name or parameter is
  renamed or changes meaning. `ctl` and `state` are reused unchanged.

### Access protection (4-digit code) and HTTP behaviour

- Code: `PhoneImportLogic.newCode(SecureRandom())`, 1000 to 9999, new each time the server object is created. The server
  of `RemoteHub` is created once and then runs until the app process ends (`RemoteHub.stop()` has no caller); closing the QR
  card does not stop it.
- Lock: `codeOk()` counts wrong codes in an `AtomicInteger`; at 5 it returns 429 for **all** callers for 60 s. The check
  and the increment are separate steps (`get()` then `incrementAndGet()`), so two parallel wrong requests can pass the
  limit by one or two; the counter itself is atomic now (the "not atomic" note in CLAUDE.md section 10 is partly outdated).
- Brute force: 5 tries per minute gives all 9000 codes in about 30 hours (half that on average). Today a found code allows
  search, play, stop, delete and rename playlists, hide categories, change the app language. With `key` it also allows
  **free navigation of the whole app** (including Settings), so the impact of a found code grows.
- Lock as denial of service: any device on the LAN can send 5 wrong codes per minute and keep the real phone locked out.
- Plain HTTP on the LAN (known open item, CLAUDE.md section 10): the code is visible in every request to anyone who can
  read the Wi-Fi traffic. It also ends up in the phone's browser history through the QR link.
- Cross-site requests: a web page open on the phone could send `GET` requests to `http://<tv-ip>:<port>/api/...` without
  reading the answer. It still needs the code, and each wrong try counts toward the lock. Today's api has the same exposure.
- Response headers: `Cache-Control: no-store`, `X-Content-Type-Options: nosniff`, a strict CSP (`default-src 'none'`,
  inline script and style only, `connect-src 'self'`, `frame-ancestors 'none'`). Unknown api names answer 404.
- No request rate limit exists apart from the code lock. One thread per connection, no thread limit.

### Key handling on the TV

- `MainActivity.dispatchKeyEvent` is the single entry for remote keys before Compose. The player
  (`PlayerScreen.kt`, protected) reacts to `ChannelUp` / `ChannelDown` (zap, live only), `MediaPlayPause`, digits
  (0 = last channel), arrows and Back.
- No code handles the colour keys (`KEYCODE_PROG_RED` and the other three, Compose `Key.ProgramRed` …): searched, nothing
  found. Step c replaces no behaviour.
- "Last channel" exists only inside the player (`lastChannel()`, private state `lastChId`). Outside the player the app has
  `History.ids` (last watched first), used by `openEpg()`.
- `targetSdk = 37`, no `enableOnBackInvokedCallback` in the manifest. On Android 16 and newer the system handles Back
  through the predictive back callbacks, so a Back key event injected into the activity may not reach Compose
  `BackHandler`s (**unverified**, see risks).

## Maintainer decisions (8 Dec 2026, answers to the first plan)

| # | Question | Decision |
|---|---|---|
| 1 | What is "Setup"? | Left to Claude. Chosen: today's gear view of `/r`. The gear button leaves the header; its content is the Setup tab. Setup also gets one link "Stalker portal and more" to the existing page `/` (that page already has the Stalker form). |
| 2 | Player strip | Moves into the Remote tab only. The Remote tab holds everything the real remote can do; Search is only search and browsing. |
| 3 | Look | The whole page gets a new look that matches the app (`docs/DESIGN.md` tokens: navy surfaces, white focus, green only for small signals, pill buttons, 22 dp panels), refined with the `impeccable` skill. The green tab fills go. |
| 4 | Translations | Every new text in all 15 UI languages in the same change. |
| 5 | Play/Pause | Injected as a key, like the real remote. |
| 6 | Security extras | Not important to the maintainer. Chosen: keep the key whitelist and the rate limit (they also protect against flooding), **drop** the `X-IPVIO-Remote` header (it would change the request parsing in `PhoneImport.kt`). |
| 7 | Last channel, colour keys in the player | Left to Claude. See T-160c. |
| 8 | Guide = last channel with the guide | Yes. |
| 9 | `/b/CODE` | Unknown. Nothing in this task touches it; CLAUDE.md stays as it is. |
| new | Colour keys | Each key gets its own function, on **press and on hold** (8 slots), with sensible defaults and a list of useful actions. |
| new | Browsing | Movies and series on the phone with posters, rating and description, "like a small app, basic, not Netflix". Added as T-160d. |

## Goal

The phone page `/r` gets three tabs: **Remote**, **Search**, **Setup**, and a new look that matches the app.

- **Remote:** round D-pad with OK, Back, Play/Pause, four colour keys, VOL and CH columns with Mute, quick-nav pills Live,
  Guide, Movies, Series, the "now playing" line and today's player strip (-30 s, -10 s, +10 s, +30 s, Stop).
- **Search:** search field and today's five content buttons (Movies, Series, Live TV, Sport, TV guide). Movies and series
  are shown with posters and can be browsed by category, with a small detail sheet (T-160d).
- **Setup:** today's gear view.

The colour keys run a shortcut chosen in Settings, on press and on hold, the same on the phone and on a TV remote with
colour keys. Layout idea from `lennylxx/webos-iptv-player` (Apache-2.0); no code copied. No emoji; line icons as inline SVG.

## Plan per subtask

Order: **a → b → d → c**. Each subtask is one commit with its own register entry, CHANGELOG line and tests. Browsing (d)
comes before the colour keys (c) because it is independent of the TV key path and gives the most visible gain.

### T-160a – three tabs and new look (page only)

| File | Change | Reason |
|---|---|---|
| `RemoteLogic.kt` (`page()`) | New bottom tab bar (`#nav`, new id; the content row `#tabs` and its JS stay). Search tab = header with search field, `#tabs`, list. Setup tab = the existing `settings()` view (its Back goes to Search). Remote tab = new block; the existing `#ctl` strip and `#now` line move into it unchanged in function. Gear button removed from the header (its view is the Setup tab). Last tab kept in `sessionStorage` (try/catch, page works without it). Remote keys greyed until T-160b. | All page work happens in this generated string. |
| `RemoteLogic.kt` (CSS) | New stylesheet from the `docs/DESIGN.md` tokens as CSS custom properties on `:root`, light theme in the existing `prefers-color-scheme: light` block (B-115 marker stays). Pills, 22 px panels, white focus ring (`:focus-visible`), green only for small signals (live badge, active dot). Refined with `/impeccable`. Split into private functions (`css()`, `remoteTab()`, `script()`) inside `RemoteLogic.kt` to keep `page()` readable. | Decision 3. |
| Dictionaries | New source keys with English, plus all other 13 languages, in a new block registered like `DictUi.kt` (`I18nCore.load` main rows with 9 columns, `I18nCore.loadColumn` for nl, ar, pl, zh, pt, he). ar, he and zh rows flagged for a native speaker. | Decision 4; `pre-release-check.py` must stay without new ERRORs. |
| `RemoteLogicTest.kt` | Page contains the three tabs, still contains `#tabs`, `#ctl`, `settings()` and the `prefers-color-scheme` block, no gear button; tab helper defaults to Search. | Guard against losing today's parts. |

Not changed: `PhoneImport.kt`, `RemoteHub.kt`, every api name, the content of the gear view.

### T-160b – `key` api name and key injection

| File | Change | Reason |
|---|---|---|
| New `RemoteKeyLogic.kt` (pure) | Whitelist of key names (`up`, `down`, `left`, `right`, `ok`, `back`, `playpause`, `chup`, `chdown`, `mute`, `red`, `green`, `yellow`, `blue`, `live`, `guide`, `movies`, `series`) to an enum; anything else rejected. Optional `r` (repeat count, 0 to 50) and `hold` (0/1, colour keys). Token-bucket rate limit (about 12 keys per second, burst 20) with an injected clock. | Input validation and rate limit testable on the JVM. |
| `RemoteHub.kt` | New branch `"key"`: parse, rate-limit, then on the main thread build `KeyEvent` down and up with the mapped `KEYCODE_*` and pass it to the foreground activity's `dispatchKeyEvent`. `back`: if not consumed, `onBackPressedDispatcher.onBackPressed()` (predictive-back fallback). `mute`: `AudioManager.ADJUST_TOGGLE_MUTE`. `live`, `movies`, `series`, `guide`: new `AppNav` signal that `MainActivity` turns into `goTab(3)`, `goTab(1)`, `goTab(2)`, `openEpg()`. Replies `{"ok":true}`, `{"idle":true}` (app not in front), `{"ok":false,"rate":true}`. VOL keeps `ctl` `vol`. | The TV decides what a key does; only the app's own window is reached. |
| `MainActivity.kt` | Weak reference to itself for `RemoteHub` (set in `onResume`, cleared in `onPause`); collect the new `AppNav` signal next to `RemoteHub.playReq`. | `RemoteHub` has only the application context today. |
| `RemoteLogic.kt` | Remote keys active: one request per press; arrows and CH repeat while held (450 ms, then every 160 ms); short vibration where supported. | Phone side. |
| `RemoteKeyLogicTest.kt` | Whitelist, unknown names, clamps, rate limiter. | Section 17. |

Not changed: `PlayerScreen.kt` and the other player files (they receive the same key events as from the real remote),
`PhoneImport.kt`, the code check and lock, existing api names.

Fallback if screens react differently on a device: `Instrumentation.sendKeyDownUpSync()` from the server thread (full
input pipeline, own window only). **Unverified** on Fire OS; used only if the device test of the first way fails.

### T-160d – browse movies and series with posters

What the TV already has (verified): `Item.logo` (poster address from the provider), `Item.tmdb`, and `MetaRepo.cached(i)`
(stored poster, rating, genres, year; no network). `MetaRepo.basic()` and `MetaRepo.providerMeta()` load the description,
backdrop and runtime (network: TMDB with the user's key, or the provider's info call for Xtream). Categories and pages in the
database mode come from `Catalog.categories()` / `Catalog.page()` and `CatCounts.preview()`.

| File | Change | Reason |
|---|---|---|
| `RemoteLogic.kt` (pure) | `item()` gets two **additional** JSON fields: `p` (poster address) and `r` (rating, one decimal). Existing fields unchanged. New builders `info(...)` (detail) and `catPage(...)`. | Additive; old pages ignore unknown fields. |
| `RemoteHub.kt` | `itemJson` fills `p` from `MetaRepo.cached(i)?.poster` or `Item.logo`, `r` from the cached score; no network per list item. New api name `browse` (`k` = m or s; without `g`: category list with counts; with `g`: one page of 40 titles, `o` = offset), using the same filters as search (`PrivateCats.visible`, hidden categories, adult filter) and the database mode where active. New api name `info` (`id`): detail from `MetaRepo.cached` and, if missing, one `MetaRepo.basic()` / `providerMeta()` call with an 8 s timeout on the server thread; answer includes whether the title was started (progress from `WatchStore`). | Browsing needs category pages and a detail call. |
| `PhoneImport.kt` | The CSP of the `/r` page only allows images from `http:` and `https:` (today `img-src data:`). All other pages keep today's CSP. Implemented as a per-reply CSP value, default unchanged. | The phone loads posters directly from TMDB or the provider. Alternative (more code, more TV load): an image proxy api name on the TV. |
| `RemoteLogic.kt` (page) | Movies and Series without a query: category chips (horizontal) and a poster grid (2 or 3 columns, `loading="lazy"`, placeholder with the title when an image fails), "Load more" at the end. Search results show the same cards. Tap = detail sheet: backdrop or poster, title, year, rating, genres, runtime, description, buttons "Play on TV" (continues where stopped) and, for series, "Episodes" (today's episode list). Continue watching row with posters on top when nothing is searched. | The maintainer's wish: basic, but visual. |
| Tests | `RemoteLogicTest`: `item()` with and without poster and rating, `info()` and `catPage()` JSON, escaping. New `RemoteBrowseLogic` helpers (paging, filter) if logic moves out of `RemoteHub`. | Section 17. |

Known limits (to state in the release notes): without a TMDB key and without provider info (M3U lists) only the
playlist's poster and no description are shown; the description needs network on the TV and can take a few seconds.

### T-160c – colour keys as shortcuts (press and hold)

**Decisions taken (question 7):**

- **Last channel:** in the player on a live channel it zaps back to the previous channel by injecting the digit 0
  (the player already does "0 = last channel"; `PlayerScreen.kt` is not changed). Outside the player it starts the last
  watched live channel from `History`.
- **In the player:** colour keys work everywhere, including the player, because `MainActivity.dispatchKeyEvent` runs
  first. Nothing handled colour keys before (verified), so nothing is taken away. A key whose press and hold are both
  "None" is passed on unchanged. (The plan's exception for open player panels was dropped: the activity cannot see the
  player's panel state without a change to `PlayerScreen.kt`.)
- **Hold:** a press of at least 600 ms (TV: `repeatCount > 0` or `isLongPress`; phone: touch held 600 ms, sends `hold=1`).
  A short press fires on key up only when no hold fired, so the two never both run.

**Actions to choose from (all reach existing code; none changes the player):**

| Action | Runs |
|---|---|
| Last channel | as above |
| Continue watching | starts the newest entry of Continue watching at its position (same path as the phone's "play") |
| Search | `goTab(4)`, also when Search is hidden in the menu (to verify on device) |
| TV guide | `openEpg()` |
| Favorites / My list / History | `goTab(7)` / `goTab(8)` / `goTab(9)` |
| Live TV / Movies / Series / Home | `goTab(3)` / `goTab(1)` / `goTab(2)` / `goTab(0)` |
| Sports | `goTab(10)` |
| Mute | `AudioManager.ADJUST_TOGGLE_MUTE` |
| Phone remote | opens the QR card (`RemoteUi.show = true`) |
| Surprise me | opens the detail page of a random movie from the loaded list (respects hidden categories and the adult filter) |
| None | nothing |

**Defaults:**

| Key | Press | Hold |
|---|---|---|
| Red | Last channel | Continue watching |
| Green | Favorites | My list |
| Yellow | Search | Sports |
| Blue | TV guide | Mute |

| File | Change |
|---|---|
| New `ColourKeyLogic.kt` (pure) | Action ids, defaults, parse and write of the stored string (8 slots), damaged or unknown value falls back to the default per slot, press/hold decision from key timing. |
| `MainActivity.kt` (`dispatchKeyEvent`) | `KEYCODE_PROG_RED/GREEN/YELLOW/BLUE`: press and hold detection, run the action through the `AppNav` signal of T-160b. Phone colour keys go through `key` and the same code. |
| Settings (`SettingsHub.kt`, section to confirm when reading the file) | "Colour keys": four rows (Red, Green, Yellow, Blue), each with "Press" and "Hold" choice lists. |
| New preference key `colour_keys` in `ipvio_general` | New key only, nothing renamed. `ipvio_general` is already in `Backup.kt` `NAMES`, so the backup carries it without a change to `NAMES`; profiles use their `_p<ID>` copy as usual. Restore of an older backup keeps the defaults. |
| `RemoteHub.kt` / `RemoteLogic.kt` | The page shows the press label on each colour key and the hold label small underneath; read through a new api name `ckeys` (the `state` answer stays unchanged). |
| `ColourKeyLogicTest.kt` | Defaults, unknown id, damaged string, round trip, press versus hold. |

## Acceptance criteria

T-160a
1. `/r` shows the tabs Remote, Search, Setup in the new look. Search opens on the first visit; the last tab stays chosen while the page is open.
2. Search works as today: search, the five content buttons, Continue watching, categories, favorites, Sport, TV guide.
3. Setup shows today's gear view and works as today; the link to `/` opens the import page with the Stalker form.
4. The Remote tab holds the player strip and the "now playing" line; they work as today.
5. Dark by default, light with the phone's light theme; no emoji; touch targets at least 44 px; every new text translated in all 15 languages.

T-160b
6. With the right code the D-pad moves the focus on Home, in lists, in Settings and in the player; OK selects; Back goes back one step; holding an arrow repeats.
7. Play/Pause, CH+, CH- act like the real remote; Mute toggles the sound; VOL works.
8. Live, Guide, Movies, Series open the matching area (Guide = last channel with the guide).
9. Wrong or missing code: nothing happens (403 / 429 as for every api name). Unknown key names and presses above the rate limit do nothing.
10. App in the background: nothing happens on the TV; the phone shows a short "The app is not open on the TV." note.

T-160d
11. Movies and Series without a search show categories and a poster grid; scrolling loads more; hidden categories and adult titles (with the filter on) do not appear.
12. Tapping a title shows poster, title, year, rating, genres and description where known; "Play on TV" starts it (continues a started title); series show their episodes.
13. Without a TMDB key the cards still show the playlist poster or the title; nothing breaks.
14. Works in the memory mode and in the database mode.

T-160c
15. Settings > Colour keys sets press and hold for each colour; the choice survives a restart and a backup and restore.
16. A colour key on the phone or on a remote with colour keys runs the chosen action; press and hold never both fire; "None" does nothing.
17. Last channel zaps back in the player and starts the last watched channel outside it.

All
18. Routes `/r`, all existing api names and parameters, stored keys and backup names are unchanged. `behaviour-check.sh` passes; `pre-release-check.py` shows no new ERROR.

## Risks

- **Security:** a found or sniffed code allows full navigation of the app (maintainer accepts). Whitelist, rate limit and
  injection into the own window only stay. The wider image CSP on `/r` lets the phone load images from any host (no
  scripts); the phone's address becomes visible to the poster hosts.
- **Unverified:** whether every screen reacts to injected key events like to the real remote; Back on Android 16+ with
  `targetSdk 37` (fallback planned); `goTab(4)` while Search is hidden in the menu; digit 0 injection for "last channel"
  while the player shows a panel.
- **Unverified:** which remotes have colour keys (most Fire TV remotes have none). Without them T-160c works only from the phone.
- **Visible change** (section 6): new look, tabs, gear gone from the header, player strip only in the Remote tab.
- **Load on the TV:** the detail call can use the network (TMDB or provider) from the server thread; one call per tap,
  8 s timeout. Poster images do not go through the TV.
- **Translations:** about 60 to 80 new texts in 15 languages, machine-made for most languages; ar, he, zh flagged for review.
- `page()` grows a lot; split into private functions inside `RemoteLogic.kt`.
- Nothing can be built or run here (no Gradle, no SDK, no device).

## Documentation (with the implementation)

`docs/BEHAVIOUR-REGISTER.md` (one entry per subtask, next free ID at that time; B-149 is taken by PR #256), `CHANGELOG.md`,
`docs/FEATURES.md` (phone remote row, colour keys), `docs/SECURITY.md` (key route, rate limit, image CSP of `/r`), a credit
line for the layout idea from `lennylxx/webos-iptv-player`, `docs/tasks/WORK_STATE.md`.

## Test steps for the maintainer (after implementation)

1. Fire TV: sidebar > phone remote, scan the QR code. The page opens on Search in the new look.
2. Movies without a search: categories and posters appear; scroll down, more load. Tap a poster: the detail sheet shows the description; "Play on TV" starts it.
3. Series: open one, "Episodes", start an episode.
4. Search "matrix": the results show posters.
5. Setup: Playlists, categories, language work as before; the Stalker link opens the import page.
6. Remote: on Home press Right, Down, OK: the focus moves and the item opens; Back closes it. Hold Down in a long list: it scrolls.
7. Start a live channel: CH+, CH-, Play/Pause, Mute, VOL+, -10 s on a film, Stop: same result as the real remote.
8. Live, Guide, Movies, Series pills open the matching area.
9. Home key on the TV, then press keys on the phone: nothing happens; the phone shows the note.
10. Phone in light mode: all three tabs readable.
11. Settings > Colour keys: set red hold = Surprise me. On the phone: red press zaps back, red hold opens a random movie.
12. With a remote that has colour keys (Android TV / Google TV): same as step 11.
13. Repeat steps 6 to 8 on a Google TV device with Android 14 or newer (Back check).
14. Make a backup, change a colour key, restore the backup: the stored choice comes back.

## Change after review (8 Dec 2026, maintainer)

The maintainer asked for variable colour keys instead of fixed defaults:

- All eight slots start empty ("None"); "Search" is no longer an action (the phone has its own search).
- New bindings with an argument: one channel (quick channel key, `ch:<id>`), the categories page of movies or series
  (`cats:m`, `cats:s`), one category of Live TV, movies or series (`cat:l|name`, `cat:m|name`, `cat:s|name`).
  Stored one slot per line in `colour_keys`.
- The phone sets the keys: Setup > Color keys, per colour "Press" and "Hold". An empty key pressed on the phone opens a
  sheet with "Assign now". New api name `ckset` (slot and binding, checked on the TV; a channel must be in the list).
- TV Settings keep the simple actions; a channel or category set on the phone stays as the first choice there.
- Live TV category: `AppNav.liveSel`, consumed by one new `LaunchedEffect` in `LiveTab.kt` (additive; the category
  memory of Live TV is not changed). Movie and series category: opened like a pick on the categories page
  (`BrowseState(BrowseReq(..., category = name, db = BrowseDbReq(kind, name)))`).

## Implementation (8 Dec 2026)

| File | Change |
|---|---|
| `RemoteLogic.kt` | New page: tabs, design tokens as CSS custom properties, line icons (`ICONS`), Remote tab, browsing, detail sheet; new JSON builders `cat`, `page`, `info`, `colourKeys`; `item` and `resume` with optional poster and rating |
| `RemoteKeyLogic.kt` (new) | Key whitelist, repeat clamp, area actions, token-bucket limiter |
| `ColourKeyLogic.kt` (new) | Actions and bindings (with channel or category argument), empty defaults, stored string, menu area per action, press/hold tracker |
| `RemoteNav.kt` (new) | Front activity, key injection with Back fallback, action runner, mute |
| `RemoteBrowse.kt` (new) | Filters, poster and rating, categories, pages (memory and database mode), detail with an 8 s timeout, "Surprise me" |
| `RemoteHub.kt` | Api names `key`, `ckeys`, `browse`, `info`; poster and rating in the item JSON |
| `PhoneImport.kt` | Per-reply CSP image source; `/r` allows `http:` and `https:` images |
| `MainActivity.kt` | Colour keys in `dispatchKeyEvent`; `RemoteNav.attach/detach` in `onResume/onPause`; runs `RemoteNav.request` in the App composable |
| `General.kt` | `colourKeys` and `setColourKey` (key `colour_keys` in `ipvio_general`) |
| `SettingsHub.kt` | Section "Farbtasten" ("Color keys") in General with 8 choice rows |
| `Nav.kt`, `LiveTab.kt` | `AppNav.liveSel`: a colour key opens one Live TV category |
| `DictT160.kt` (new), `Lang.kt` | 25 new texts in all 15 languages |
| Tests | `RemoteLogicTest` (updated: no gear button; new page, JSON tests), `RemoteKeyLogicTest`, `ColourKeyLogicTest` (new) |
| Docs | `BEHAVIOUR-REGISTER.md` B-150 to B-153, `CHANGELOG.md`, `FEATURES.md`, `SECURITY.md` item 17 |

Design: the visual world is the one in `docs/DESIGN.md` (Impeccable does not find that file by itself, a known setup gap,
so it was used as the brief). Fonts: the page cannot load web fonts (CSP `default-src 'none'`, local network only), so it
names Inter and Manrope and falls back to the phone's system font.

## Test results

Run here (8 Dec 2026):

- `node --check` on the page script (Kotlin templates replaced): passes.
- Page rendered in Chromium (Playwright, 390 x 844, dark and light) against a mock server with test data: Search with
  Continue watching, category chips and poster grid; Remote tab; Setup; detail sheet. No script errors.
- Colour key setup in that render: an empty red key opens the sheet; "Assign now" opens "Red · Press"; "A channel …" lists the favourite channels; picking one stores `ch:<id>` through `ckset` and the red key shows the channel name. No script errors.
- Key behaviour in that render: a tap sends one `key` call; holding Down sends the first repeat after 450 ms and then
  every 160 ms (`r=1..4` in one second); a short red tap sends `k=red`; a red hold sends only `k=red&hold=1`.
- `behaviour-check.sh`: 327 markers, 0 missing. `protected-check.sh origin/dev`: no change in protected identifiers.
  `ui-check.sh`: no entry over the baseline. `english-check.sh origin/dev`: only German translation keys in code
  (`ColourKeyLogic.Action.de`, `RemoteLogic.TABS`), which are the dictionary keys. `pre-release-check.py` section 2:
  all 35 new texts have a translation in every language.

Not run: Gradle build, JVM tests (`RemoteLogicTest`, `RemoteKeyLogicTest`, `ColourKeyLogicTest`), device tests. A Kotlin
compiler could not be run in this environment.

## Status

IMPLEMENTED on `claude/issue-245-phone-remote-tabs`. Waits for the CI build, the JVM tests and the device tests in
B-150 to B-153.
