# Handoff: T-318 measurements on the maintainer's PC (Fire TV stick)

For the Claude Code session that runs on the maintainer's Windows PC (CMD, `claude` in the repository folder). The cloud
session cannot reach the PC or the stick, so this session runs the device steps. Read `CLAUDE.md` and
`docs/tasks/WORK_STATE.md` first. Work on branch `claude/pensive-feynman-4k6z11` (`git fetch` and `git pull` first; never
force-push, no push to `dev` or `main`, no pull request).

## Rules

- The playlist address lives only in `%USERPROFILE%\.ipvio-autotest-url`. Never read it into the chat, never put it on a
  command line, in a log, a report or a commit.
- Public repository: before a commit, replace the Windows user path in copied logs with `<repo>\` and remove LAN IP
  addresses ("stick on the local network, port 5555").
- Everything committed is in English (CLAUDE.md section 4).
- No change to app code, `.github/workflows`, signing or version numbers in this handoff. Script fixes in
  `tools/device-test/` are allowed when a run fails on the script itself; say so in the report.
- Before each run: TV on and showing the stick, screensaver off (Fire TV settings: Display and sounds, Screen saver,
  Start time: Never), stick connected (`adb connect <stick-ip>:5555`, `adb devices` shows it).

## CI runs

| Name | CI run (`build.yml`) | Contains |
|---|---|---|
| Baseline | 49888224342 | T-318a only (bench build type, measurement) |
| New | 49930126124 | T-318b to f and the T-319 measurement fix (commit `faf0014`) |

Debug and bench APK of one CI run share one debug key. A run with another key uninstalls the test app (its stored
playlist is gone), so each comparison starts with adding the playlist with the debug APK of the same run.

## T-319 script parts checked in the cloud

The T-319 script was not run on Windows. Checked in the cloud session: the whole script parses without error (PowerShell
7.4 parser), and the logcat reassembly (`LcUnescape`, `LcAdd`, `LcRead`, `LcFile`) gives the same files as the app's
`AutoLogLogic.reassemble` on a generated logcat capture (multi-chunk file, non-ASCII text, `|`, appended progress lines,
a replaced live file, a write with a lost chunk, a read that stops in the middle of a line). Not checked: Windows
PowerShell 5.1, adb, the intent extras on the stick.

## Steps

**One script runs steps 1 to 6 and the copy of the result files:** `tools\device-test\t318-compare.cmd` (optional
`-StickIp <ip>`, `-Steps 3,4,5` to go on after a stop, `-NoPush`). It renames each report folder to
`t318-<step>-<label>-<time>`, repeats a step once on an error or timeout, copies `SUMMARY.txt`, `run.log`, `autotest-*.txt`,
`files-ls.txt`, `memory-samples.csv` and `key-*.png` (no APK, no logcat) to `docs/quality/fire-tv-runs-<date>/` with Windows
user paths, LAN addresses and web addresses replaced, and commits and pushes that folder. The steps it runs:

Run in the repository folder. Each step writes one folder `weak1-report-<date-time>` with `SUMMARY.txt` and `run.log`.

1. **Baseline, add the playlist (debug APK):**
   `tools\device-test\weak1-quick.cmd -NoEmulatorStart -KeepAvdConfig -Run 49888224342 -Restarts 1`
   Expect phase a PASS (about 5 minutes on the stick, 16 Dec: 259 s for the add).
2. **Baseline, bench start test:**
   `tools\device-test\start-test.cmd -Bench -Run 49888224342 -Restarts 3`
   The baseline APK has no T-319 hooks: U1, window time and the idle check may stay empty, and the key test may leave
   Home. Note it, do not fix it.
3. **New, add the playlist (debug APK):**
   `tools\device-test\weak1-quick.cmd -NoEmulatorStart -KeepAvdConfig -Run 49930126124 -Restarts 1`
4. **New, bench start test:**
   `tools\device-test\start-test.cmd -Bench -Run 49930126124 -Restarts 3`
5. **New, refresh in a calm moment (T-318d):**
   `tools\device-test\start-test.cmd -Bench -Run 49930126124 -Restarts 1 -RefreshDue`
6. If a run fails (timeout, app gone, stick offline): repeat it once. If it fails again, keep its folder and go on.

## What to write

1. Copy the report folders (without APKs) to `docs/quality/fire-tv-runs-<date>/`, named `<baseline|new>-<step>-<time>`.
2. Write `docs/quality/fire-tv-t318-compare-<date>.md`: one table baseline against new against the stick targets in
   `docs/tasks/T-318-fast-smooth-start.md` (cold start, U1, window shown, key p95 early and settled, frames of 200 ms or
   more, idle frames after the start and after 2 minutes, p95 during the refresh, peak PSS), the GPU / render thread /
   main thread split, and a verdict per target (met, missed, not measured). Numbers only from the files.
3. Add an UPDATE section at the top of `docs/tasks/WORK_STATE.md` and one line in `CHANGELOG.md` under Unreleased
   (docs only).
4. Run `.claude/scripts/english-check.sh`, commit, push to `claude/pensive-feynman-4k6z11`.

## When done

Tell the maintainer the result in German: which targets are met, which missed, and the commit. Missed targets are the
input for further T-318 fix rows; they are planned in the cloud orchestrator session, not here.
