# T-627: speed comparison on the maintainer's stick

## Goal

Answer one question from a Windows PC with a Fire TV stick: is the app with all audit changes faster or slower than the
app users have, and how does it feel. Speed only. Started by pasting one text into a local Claude Code session.

## Affected files

- `tools/device-test/speed_compare.py` (new): builds, installs, measures, reports, pushes
- `tools/device-test/test_speed_compare.py` (new): tests against a simulated TV
- `docs/testing/speed/PASTE.md` (new): the text to paste
- `docs/TESTING.md`, `CHANGELOG.md`

No app code, no workflow, no dependency changed. The website is not affected.

## Decisions (made without the maintainer, the safer option each time)

- **Builds:** `release` build type of `origin/main` and of `origin/claude/amazing-hamilton-vmsji1`, head at run time.
  Ids `com.ipvio.stream.speeda` and `.speedb`, injected into a temporary git worktree, never committed. Both are signed
  with the PC's `keystore.properties` and get the same `secrets.properties`. Without a keystore the script stops; it does
  not fall back to another key.
- **The installed app:** first rule was never to uninstall it. Changed the same day: the coordinator session passed on the
  maintainer's decision that `com.ipvio.stream` holds nothing important and is to be uninstalled before the test. Because
  that cannot be undone and reached this task second-hand, it needs `--remove-installed-app`, which stands only in the
  paste text together with a plain statement of what is lost, so the maintainer's own paste is the consent. It runs once,
  after both builds exist. Without the flag the app is only force-stopped. Every other uninstall, clear or install outside
  the two test ids is refused; a leftover `com.ipvio.stream.test` is not touched.
- **Measured from outside only** (`am start -W`, `gfxinfo`, `uiautomator`, `/proc`, `dumpsys audio`). The app's own
  `StartPerf` log lines and test hooks are off in release builds, so they are not used.
- **Storage:** the free space after the first install and playlist import decides between both installs side by side
  (5 rounds, order alternating) and one at a time (A, B, A, B with 3 rounds each, the playlist added again each time).
- **Same compilation:** `cmd package compile -m speed-profile` on both after the import, because otherwise Android may
  have optimised one of them in the background and not the other.
- **Noise:** a difference counts when the medians differ by more than the largest of: a fixed floor per measurement,
  10 %, and the sum of the two typical scatters (median absolute deviation).
- **Login:** environment variable `IPVIO_PLAYLIST` (no argument, no file), or `--manual-playlist` with phone import. The
  report is built from fixed texts and numbers, and the push is refused when it contains an address or a part of the login.
- **Language:** `PASTE.md` is in English. CLAUDE.md section 4 allows no German file; the text asks Claude to talk German.

## Acceptance criteria

- [x] One script does the run without judgement calls; a paste text exists
- [x] Tests against a simulated TV pass
- [x] Both builds compile with the injected application id
- [ ] One full run on the stick, report readable on the phone

## Risks and limits

- Never run against a real stick. Screen texts, focus order and timings on Fire OS are unverified, above all: the Live TV
  channel list (where the focus lands), the Sports Hub, the search keyboard, `input keyevent` with many keys, `gfxinfo`
  histogram and `cmd package compile` on that Fire OS version. A step that does not work is reported as "not measured",
  not guessed.
- Times read from the screen are coarse (about 1 to 3 seconds).
- Channel start, movie start and the Sports Hub depend on the provider and the network.
- Disk estimate thresholds (700 MB for one install, 400 MB spare) are estimates.

## Documentation needed

`PASTE.md`, `TESTING.md`, `CHANGELOG.md`.

## Test results

Run in the cloud container on 25 Dec 2026:

- `test_speed_compare.py`: 13 of 13 pass (simulated TV: side by side, one at a time, full stick, safety of the installed
  app, no login in stored files or commands, report refusal, push to a local test repository).
- The existing tests in `tools/device-test/full/` still pass.
- `speed_compare.py --build-only` with a throwaway key: both builds compile and are signed with that one key, ids
  `com.ipvio.stream.speeda` (main `f657c78cf0`) and `.speedb` (audit `ad399616f6`). Built with JDK 25 and a mirror of
  Maven Central (the original rate-limited the container). Not built on Windows.

Not run: anything on a stick or emulator, Windows, the phone page of a release build, the push to GitHub.

First run on the stick (25 Dec 2026, Fire TV AFTKM, Android 11, 3 rounds per build, stopped early on request): no
reliable difference. Not measured: switching screens, search, movie start. From `details.log`:

- Search: the entry is hidden in the side menu by default. Fixed: the script uses the search field at the top of Home.
- Switching screens: "no menu entry 'Movies'" after Live TV was open. Cause unverified. Changed: every screen is opened
  from a fresh Home, and one failure no longer drops the other screens.
- Movie start: something already plays on the movie page (likely a trailer), so "OK until sound" cannot be taken. Open.
- A Discover setup window can lie over the menu after the first import. The script now answers "Skip for now".
- `--rounds` added, so the number of rounds needs no change of the file.
- With 3 values per build the verdict rule is too generous (marked differences had overlapping ranges). Unchanged.

The fixes are tested against the simulated TV only (14 of 14), not on the stick.

## Status

Ready for the run on the stick.
