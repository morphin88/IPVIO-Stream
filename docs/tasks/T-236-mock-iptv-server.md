# T-236 – Mock IPTV server for emulator tests

## Goal

A local fake provider (`docs/testing/mock/`) so the app can be tested on the Android TV emulator without a real
playlist or account, including playback faults that real providers show (stalls, throttling, User-Agent checks).

## Changes

- `docs/testing/mock/mock_iptv.py`, `mockdata.py`: one server answering as Xtream, plain M3U, XMLTV and Stalker from a
  fixed catalogue (225 channels, 294 movies, 43 series), with fault switches read from `.state/config.json`.
- New playback switches: `vod_stall_after_kb`, `vod_trickle`, `require_ua`; every video request logs its User-Agent
  and Range.
- `setup.sh`, `add_stalker.sh`: install the debug APK and add a mock playlist through the phone page.
- `README.md`: quick start, catalogue, switches.

## Not changed

No app code. Nothing under `app/`. No protected area from `CLAUDE.md` section 5.

## Acceptance criteria

1. `setup.sh` on a clean emulator adds the Xtream playlist and the home screen shows channels, movies and series.
2. Each fault switch gives the behaviour in the README table, visible in `.state/server.log`.

## Risks

Test tooling only. Needs `python3` and `ffmpeg` on the developer's machine; generated videos stay in the git-ignored
`.state/` folder.

## Documentation

`docs/testing/mock/README.md`. No CHANGELOG entry (nothing visible to users).

## Test results

12 Dec 2026, Android TV emulator (API 34, 2 GB RAM), debug build of `dev` `a1b4b37`:
- Xtream playlist added through `setup.sh`; language and category screens, home screen with live, movies: OK.
- `require_ua: "VLC/"`: movie fails with "Access denied (403)"; the player sends `Dalvik/2.1.0 …` (see T-235).
- `vod_stall_after_kb: 2048`: stall after 2 MB, the player reconnected after 15 s with `Range: bytes=2097152-` and
  played to the end.
- `vod_stall_after_kb` + `vod_trickle`: "Connection stalled – trying again (1/2)", then "(2/2)", no new request,
  playback stays frozen (see T-235).

## Status

Implemented (docs and test tooling only).
