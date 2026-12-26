# Mock IPTV provider (emulator testing)

A local fake provider with a fixed, comprehensive catalogue, so the app can be tested on the Android TV emulator
without a real playlist or account. One server answers as **Xtream**, **plain M3U**, **XMLTV** and **Stalker** from
the same data. Needs `python3` and `ffmpeg` (no Python packages).

## Quick start

```sh
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
sh gradlew assembleDebug
DEVICE=emulator-5556 APK=app/build/outputs/apk/debug/app-debug.apk sh docs/testing/mock/setup.sh            # Xtream
DEVICE=emulator-5556 APK=app/build/outputs/apk/debug/app-debug.apk SOURCE=m3u sh docs/testing/mock/setup.sh # plain M3U
```

Stalker has no phone form, so it is typed on the TV: install fresh, open the app on the add-playlist screen, then
`DEVICE=emulator-5556 sh docs/testing/mock/add_stalker.sh` (portal `http://10.0.2.2:8098/c/`, any MAC).

The first start makes the test videos (about a minute) in `docs/testing/mock/.state/` (git-ignored).

## Catalogue (`mockdata.py`, fixed seed: every run is identical)

| Area | Data | Tests |
|---|---|---|
| Live | 225 channels in 24 groups, logos, guide for every channel with a tvg-id | genre rows, guide, catch-up |
| Qualities | SPORT ARENA 1/2, WORLD NEWS 24, NATURE WILD, CINEMA ONE in HD + FHD + 4K, streamed at real size | quality bundling, badges |
| Sports | one channel per NHL, NBA and NFL team, event channels naming both teams, replays, `AHL ABBOTSFORD CANUCKS` | Sports hub "Watch live", team-channel matching |
| Languages | EN / DE / FR / AR / HI / TR groups, Arabic, Devanagari and Turkish names | language filter, text rendering |
| Edge cases | very long name, emoji, quotes and commas, duplicate names, no logo/guide, empty group | parser, ellipsis |
| Dead links | `DEAD LINK 404`, `503`, `STALL` (never sends data) | player error handling |
| Adult | live, movie and series groups marked XXX | parental control |
| Movies | 306 in 22 groups with plot, cast, rating, length; same 12 films in 4K (cinema-wide 3828x1596) and in FR; five "Night Guardian" titles; "Fresh Release 01-12" added in the last days; "Four Rivers" in 5 languages named by the category ("URDU \| MOVIES", "PUNJABI \| ENG SUBTITLE") | detail page, version labels, search, Recently added order, quality badge on cropped films |
| Series | 46 series: 1 to 12 seasons, specials (season 0), an episode gap (`Episode Gap`), one-episode `Single Pilot` | season/episode lists, resume, next episode |
| Languages | movie `Seven Tongues` in 6 languages (English also in 4K), series `Border Radio` in English, German and French (4 episodes only) | Play button per language |
| Scale | `{"live_extra": 10000}` adds 10,000 filler channels | large lists, memory |
| Provider size | `{"profile": "large"}` adds 5,214 channels in 68 groups, 39,981 movies in 36 categories and 45,346 series in 54 categories on top. `ENGLISH \| TV SHOWS` alone has 15,844 shows (1,132 Stalker pages of 14); 698 shows sit in two categories; titles in Arabic, Devanagari, Hangul, Cyrillic, Greek and CJK. Episodes of these series are made on demand, so the plain M3U leaves them out | category paging and loading on scroll, search and memory with a real-sized list, Xtream `category_id` |

## Fault switches

Write `docs/testing/mock/.state/config.json` while the app runs (read on every request):
`{"down": true}` (503 everywhere), `{"auth": "fail"}`, `{"profile_status": 1}` (Stalker blocked),
`{"slow_ms": 3000}`, `{"live_extra": 10000}`, `{"vod": false}`, `{"epg": false}`. Remove the file to go back to normal.

Playback faults (T-236), for the player's recovery and its identifier:

| Switch | What the mock does | What it shows |
|---|---|---|
| `{"vod_stall_after_kb": 2048}` | the first request for a movie or episode URL goes silent after 2 MB and keeps the connection open; the next request for the same URL is served normally | a hard stall: the player's read timeout (15 s) must reconnect at the same position |
| `{"vod_stall_after_kb": 2048, "vod_trickle": true}` | after 2 MB the first request sends 1 KB every 5 s instead (a throttled link: no read timeout, endless buffering) | the stall watchdog ("Connection stalled – trying again (1/2)") must really reconnect |
| `{"vod_dead_after_kb": 3000}` | a movie or episode never sends more than a trickle beyond this place, on every request | a stall that no reconnect repairs (T-489) |
| `{"vod_long": true}` | movies and episodes are a 10 minute video (made at the first use) | "Continue watching": the normal 60 s videos count as watched to the end before a place is kept |
| `{"stalker_link_fail": "/ch/1005_"}` | `create_link` gives no address when the title's command contains the text | a portal that has no address for a channel (channels with an odd id have a `localhost` placeholder, as on real portals) |
| `{"refuse_ua": "VLC/"}` | the same requests answer 403 when the User-Agent contains the text (playlist and API still answer) | a provider that refuses the VLC identifier for streams (#478) |
| `{"require_ua": "VLC/"}` | live, movie, series and timeshift requests answer 403 unless the User-Agent contains the text | a provider that only accepts the identifier the playlist was loaded with |

Every video request is logged in `.state/server.log` with its User-Agent and Range, so a reconnect is visible as a
second request with `Range: bytes=<position>-`. The stall is armed once per URL; restart the mock to arm it again.

Provider and session faults:

| Switch | What the mock does | What it shows |
|---|---|---|
| `{"auth": "expired"}` | Xtream `user_info` status `Expired`, end date in the past | expiry message |
| `{"stalker_auth_failed": true}` | the handshake gives a token, every later request answers `Authorization failed.` | a MAC that is not active or a subscription that ended |
| `{"stalker_single_device": true}` | only the newest token of a MAC works; a second login on the same MAC makes the first one fail with `Authorization failed.` | another box or app logged in with the same MAC |
| `{"stalker_no_all_channels": true}` | `get_all_channels` is empty, channels come only page by page | the paged fallback for live channels |
| `{"stalker_page": 25}` | Stalker page size (`max_page_items`, default 14) | paging with other page sizes |
| `{"rate_limit_rps": 5}` | more than 5 API requests per second answer 429 with `Retry-After: 1` | a provider that limits requests |

## API checks (no TV, no emulator)

`api_check.py` calls every endpoint the way the app does and checks the answers: Xtream login, categories,
`category_id` filter, series and movie info, short EPG, XMLTV, M3U counts, Stalker login, channels, paging without
gaps or repeats, sort order, seasons and episodes, `create_link`, images, Range requests, dead links and every fault
switch above. It switches `config.json` itself and puts the old one back.

```sh
python3 docs/testing/mock/mock_iptv.py &                 # if it is not running yet
python3 docs/testing/mock/api_check.py                   # 28 checks, about 2 s
python3 docs/testing/mock/api_check.py --large --walk    # + 9 checks on the provider-sized catalogue, about 4 s
```

Exit code 0 means every check passed.

## Replica of a real Stalker portal (T-356)

Some bugs depend on the layout of one provider's portal: which titles are on page 1 of a category, how big the
categories are, how it sorts. `portal_snapshot.py` copies that layout once, and the `replica` profile serves it, so
the app can be tested again and again without loading the real portal (single-device accounts, rate limits).

```sh
# 1. once: copy the layout (reads the portal address and MAC from an app backup; stores names, counts and
#    categories only: no stream addresses, tokens, images or passwords). Output: .state/portal_snapshot.json
#    (git-ignored, mode 600). --find looks for titles that are not on page 1 and stores where they are.
python3 docs/testing/mock/portal_snapshot.py --backup <backup.json> --find Michael --find-cats 134,313
# 2. serve it
echo '{"profile": "replica"}' > docs/testing/mock/.state/config.json
python3 docs/testing/mock/mock_iptv.py &
python3 docs/testing/mock/api_check.py --replica        # 7 checks of the replica
# 3. device or emulator check of the language versions (T-357 set L); clears the app's data on the device
DEVICE=emulator-5556 APK=app/build/outputs/apk/debug/app-debug.apk PKG=com.ipvio.stream.test \
  sh tools/device-test/eval-language-versions.sh
```

The replica answers like the portal: page 1 of each movie category by date (the real titles), older generated
titles up to the real count, `sortby=name` in name order, `search=` ignored, series categories `false`, file
languages per title. Movie files are test videos with tagged audio (`lang_en.mp4` 440 Hz English, `lang_fr.mp4`
660 Hz French, `lang_hi.mp4` 880 Hz Hindi, `lang_und.mp4` untagged), made with ffmpeg at the first start. The log
`.state/server.log` shows each request with its category, sort and page, and `/replica/movie/<lang>/` shows which
language a player asked for.

## Endpoints (from the emulator the Mac is `10.0.2.2`)

`/get.php?username=demo&password=demo&type=m3u_plus`, `/player_api.php?…&action=…`, `/playlist.m3u`, `/xmltv.php`,
Stalker `/c/` (`portal.php` / `load.php`), `/live|movie|series|timeshift/…`, `/img/logo|poster/<id>.png`.
