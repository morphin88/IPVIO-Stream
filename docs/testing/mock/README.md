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
| Movies | 294 in 16 groups with plot, cast, rating, length; same 12 films in 4K (cinema-wide 3828x1596) and in FR; five "Night Guardian" titles; "Fresh Release 01-12" added in the last days | detail page, version labels, search, Recently added order, quality badge on cropped films |
| Series | 43 series: 1 to 12 seasons, specials (season 0), an episode gap (`Episode Gap`), one-episode `Single Pilot` | season/episode lists, resume, next episode |
| Scale | `{"live_extra": 10000}` adds 10,000 filler channels | large lists, memory |

## Fault switches

Write `docs/testing/mock/.state/config.json` while the app runs (read on every request):
`{"down": true}` (503 everywhere), `{"auth": "fail"}`, `{"profile_status": 1}` (Stalker blocked),
`{"slow_ms": 3000}`, `{"live_extra": 10000}`, `{"vod": false}`, `{"epg": false}`. Remove the file to go back to normal.

Playback faults (T-236), for the player's recovery and its identifier:

| Switch | What the mock does | What it shows |
|---|---|---|
| `{"vod_stall_after_kb": 2048}` | the first request for a movie or episode URL goes silent after 2 MB and keeps the connection open; the next request for the same URL is served normally | a hard stall: the player's read timeout (15 s) must reconnect at the same position |
| `{"vod_stall_after_kb": 2048, "vod_trickle": true}` | after 2 MB the first request sends 1 KB every 5 s instead (a throttled link: no read timeout, endless buffering) | the stall watchdog ("Connection stalled – trying again (1/2)") must really reconnect |
| `{"require_ua": "VLC/"}` | live, movie, series and timeshift requests answer 403 unless the User-Agent contains the text | a provider that only accepts the identifier the playlist was loaded with |

Every video request is logged in `.state/server.log` with its User-Agent and Range, so a reconnect is visible as a
second request with `Range: bytes=<position>-`. The stall is armed once per URL; restart the mock to arm it again.

## Endpoints (from the emulator the Mac is `10.0.2.2`)

`/get.php?username=demo&password=demo&type=m3u_plus`, `/player_api.php?…&action=…`, `/playlist.m3u`, `/xmltv.php`,
Stalker `/c/` (`portal.php` / `load.php`), `/live|movie|series|timeshift/…`, `/img/logo|poster/<id>.png`.
