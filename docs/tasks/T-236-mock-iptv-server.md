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
- Provider-sized test data (12 Dec 2026, after a real Stalker portal showed only 14 of 15,844 shows in a category
  until it was opened): config `"profile": "large"` adds ~5,200 channels, ~40,000 movies and ~45,000 series in 54
  categories, with "ENGLISH | TV SHOWS" at 15,844 shows (`mockdata.build_large`). Episodes of these series are made on
  demand. Category index and answer cache in the server, so the big lists answer in well under a second.
- Xtream: `category_id` filter, `"auth": "expired"`.
- Stalker: a new token per handshake, `stalker_auth_failed`, `stalker_single_device` (a second login on the same MAC
  makes the first fail with "Authorization failed."), `stalker_no_all_channels`, `stalker_page`; `rate_limit_rps` (429).
- `api_check.py`: checks every endpoint and switch from the Mac, without TV or emulator.

## Not changed

No app code. Nothing under `app/`. No protected area from `CLAUDE.md` section 5.

## Acceptance criteria

1. `setup.sh` on a clean emulator adds the Xtream playlist and the home screen shows channels, movies and series.
2. Each fault switch gives the behaviour in the README table, visible in `.state/server.log`.
3. `api_check.py` passes all checks; with `--large --walk` it pages through all 15,844 shows of "ENGLISH | TV SHOWS"
   without gaps or repeats.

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

12 Dec 2026, `api_check.py` on the Mac (Python 3.13):
- `python3 api_check.py`: 28 checks, 28 passed (2.0 s).
- `python3 api_check.py --large --walk`: 37 checks, 37 passed (3.9 s); large catalogue built in 0.2 s; 1,132 Stalker
  pages walked, 15,844 unique shows; plain M3U 47,149 entries (8.2 MB); XMLTV 1,959 channels, 118,216 programmes.
- Not run: the large profile in the app on the emulator.

## Status

Implemented (docs and test tooling only).
