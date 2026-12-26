# T-357 – Comprehensive IPTV evaluation suite

## Goal

One repeatable evaluation that says, per build and per device, whether the app finds, shows and plays the right
content: provider APIs, media (codecs, audio and subtitle tracks, language versions), player recovery, scale,
endurance and navigation. It extends the mock provider (T-236) and the device autotest (T-110). It must catch
problems like T-356 (wrong language version), which every current check missed.

## Current coverage (2026-12-16)

| Layer | Exists | Gap |
|---|---|---|
| Provider APIs | `docs/testing/mock/api_check.py`: 28 + 9 checks, fault switches | language-per-title portals, PHP-serialized `languages`, `sortby=name`, ignored `search` |
| App logic (JVM) | 358 unit tests | player logic depends on Media3 |
| Behaviour register | 245 entries, marker script | markers only; most "not device tested" |
| Device flows | `tools/device-test/t108-autotest.sh` (one sequence) | playback, zapping, tracks, versions |
| Media | every mock video is H.264 + one untagged AAC track | codecs, track languages, subtitles, containers |
| Performance, endurance | none | no numbers |
| Real provider | manual | no opt-in check |

## Changes

1. `docs/testing/mock/mockdata.py`, `mock_iptv.py`: new media and catalogue fixtures (sets M, L below).
2. `docs/testing/mock/api_check.py`: checks for the new fixtures and endpoints.
3. `tools/device-test/eval-*.sh` (new): scripted device scenarios (sets P, Z, R, N) writing one report per run.
4. `tools/device-test/eval-report.py` (new): merges results into `eval-report-<date>-<device>.md` with pass/fail and measured values.
5. `tools/device-test/real-provider-check.py` (new, local only, never in CI): opt-in check against the user's own account.
6. `docs/TESTING.md`: the evaluation, its gates and budgets.

## Scenario sets

**L – language versions (T-356).** Mock Stalker category "ENGLISH MOVIES | 4K" with 1,200 titles, the English
original deep in it; "FRENCH | 4K" with the French version on page 1; "HINDI DUB | ENG MOVIES" with Hindi dubs on page 1.
Files with `languages` (PHP-serialized), names "English / …", "(French)" suffixes; `search` ignored, `sortby=name` honoured;
switch `stalker_name_unsorted` for portals that ignore it.
- L1 audio English → English version plays. L2 audio French → French. L3 app German + audio English → English.
- L4 only French exists → card and detail say "French". L5 detail lists both versions after the lookup.
- L6 request count of the lookup ≤ 40; 0 when the shown version is preferred. L7 unsorted portal → ≤ 3 requests, no crash.
- L9 search "Michael" shows English and French versions with labels.
- L8 Xtream/M3U "EN - Title" / "FR - Title" still merge as in T-099.

**M – media.** Generated with ffmpeg, served by the mock:
- Audio: 2 to 4 tracks tagged eng/fra/hin/ara; untagged tracks; wrong tag (`und`); English first and last.
- Codecs: H.264, HEVC 8 and 10 bit, HDR10; AAC, AC3, E-AC3, DTS (software decoder), MP2 in TS.
- Containers: MPEG-TS live, HLS with audio renditions (`EXT-X-MEDIA LANGUAGE`), DASH, MP4 with index at the end, MKV.
- Subtitles: SRT, WebVTT, PGS, DVB in TS; tagged and untagged.
- Expected per file: track chosen by the audio language setting; menu lists every track with its language; an
  unsupported codec falls back to software audio or shows a clear message.

**P – playback.** Time to first frame (live, VOD, catch-up); resume position; track choice kept or reset as designed
when changing channel; timeshift seek and end of buffer; recording; second stream and multi view.

**Z – zapping.** 50 channel changes in a row: switch time median and 95th percentile; no frozen frame; audio belongs to the channel.

**R – recovery.** Every fault switch of T-236 on a device with the expected screen: stall, trickle, 403 User-Agent,
503, expired, Stalker authorization failed, single device, rate limit 429.

**S – scale and endurance.** Large profile (~90,000 titles): load time, memory peak, scroll without dropped
frames. 4-hour soak: live playback + 500 channel changes; memory growth, ANRs, crashes and stalls per hour. Same on a 1 GB device or emulator.

**N – navigation and text.** The 30 most used register entries as `uiautomator` checks: focus never lost, Back always
works, empty/loading/error states shown, no German text in English mode.

**D – device matrix.** Sets L, M, P, Z on NVIDIA Shield (reference), Fire TV Stick, a Google TV device and the emulator.
A result is valid only for the device it ran on.

**X – real provider (opt-in).** Sign in, load categories, play 3 channels for 10 s, list the tracks and versions of
3 movies. Credentials are read from the app's own backup file on the machine and never printed or logged; requests
are paused; never runs in CI.

## Gates and budgets

- Gates (all must pass before a release): API checks, unit tests, sets L and M on the Shield, no crash in the soak.
- Budgets (measured and tracked per release, reported, not blocking at first): time to first frame live < 2 s,
  VOD < 3 s; switch time 95th percentile < 1.5 s; memory peak on the large profile; stalls per hour.

## Not changed

App code (this task adds fixtures, scripts and docs only). CI workflows (a CI job for the evaluation needs approval, CLAUDE.md section 6).

## Acceptance criteria

1. `api_check.py` covers set L's portal shape and passes against the mock.
2. The mock serves every file of set M; `ffprobe` of each shows the intended tracks and tags.
3. One command runs sets L, M, P, Z, R on a connected device and writes `eval-report-<date>-<device>.md`.
4. Run on the current build, the report shows L1 failing (reproduces T-356); after T-356 it passes.
5. The soak script runs 4 hours unattended and reports memory, ANRs, crashes and stalls.
6. The real-provider check prints no credential, token or stream address (checked by grepping its output).

## Risks

- ffmpeg encoders for HEVC 10-bit, E-AC3 and DTS may be missing on the Mac; the setup checks and reports them.
- Device timing varies; budgets are compared per device, never across devices.
- Real-provider runs use the user's account: single-device portals log out the TV app during the run.

## Documentation

`docs/TESTING.md`, `docs/testing/mock/README.md`, `CHANGELOG.md`.

## Test results

- Gap analysis against the code and a real portal: done 2026-12-16 (Current coverage table; T-356 analysis).
- Set L, partly built 2026-12-16: replica mock (`portal_snapshot.py`, `replica.py`, `api_check.py --replica`, 35/35
  API checks) and `tools/device-test/eval-language-versions.sh` with L1, L5, L6 and L9. Emulator: release 1.5.7 fails
  L1 and L5; the T-356 build passes L1, L5, L6, L9. L2, L3, L4, L7, L8 not automated yet.
- Sets M, P, Z, R, S, N, D, X: not built.

## Status

in progress: set L partly built (see Test results). Next: the rest of set L, then M (order: set L with T-356, then M, then P/Z/R, then S, then D and X).
