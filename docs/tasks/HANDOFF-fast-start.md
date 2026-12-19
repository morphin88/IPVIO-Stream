# Handoff: fast, smooth app start (next task T-318, plan first)

Written 16 Dec 2026 at the end of the weak-device session. Branch: `claude/pensive-feynman-4k6z11` (keep working on it).

## Goal (maintainer)

The app starts **without stutter** and **very fast**, also with a very large playlist (about 297,000 entries) and on small
devices (1 GB boxes, Fire TV sticks). The maintainer allows a larger rework of the start logic ("rebuild the whole logic"),
but CLAUDE.md still applies: plan first, approval before code, user data and protected areas untouched.

**Maintainer decision (16 Dec 2026):** the Home billboard and its slideshow (big picture, backdrop layers, scrims, slide change,
crossfade, slideshow bar, dots, trailer or live preview in it) **may be changed for performance**, also visibly: simpler layers,
no or fewer animations, a static picture, fewer slides, a later start of the slideshow. Performance wins over the current look.
The plan still names each visible change and keeps the design tokens of `docs/DESIGN.md` (skill `/ui-system`).

## Rules that stay in force

- CLAUDE.md fully (sections 5, 6, 7, 7a, 17). Repository text in English; talk to the maintainer in German.
- Never rename or delete a SharedPreferences name or key, stored file name or backup JSON key (new keys or values are allowed
  and must be documented); never change a stored file format so that older versions cannot read it; never delete user files.
- No new or upgraded dependency; no change to `.github/workflows`, signing or version numbers.
- No push to `dev` or `main`, never force-push, no pull request unless the maintainer asks.
- Playlist address only in `%USERPROFILE%\.ipvio-autotest-url`, never in a command line, log, report or commit.
- Do not touch the original pull requests #374, #376, #378.

## What exists now (all on the branch, none device tested except where measured below)

Chains 1 and 2 (T-300 to T-317): API load instead of get.php, one parse per load, no reload loop, small start window on weak
devices, unchanged refresh skipped, JSON field whitelist, parser fast paths, stepped loading animations (T-310), log flood
limit (T-311), test-build profiler off in the autotest (T-312), background jobs after Home on weak devices (T-313), guide
prepared on its worker (T-315). Details: `docs/tasks/CHAIN-weak-devices.md`, `CHAIN-weak-devices-2.md`, `WORK_STATE.md`.

After the chains (this session):
- Autotest (test build only, `AutoTest.kt`): phases `a`/`b` (quick: add + guide, restart), live file `autotest-live.txt`
  every minute, answers the content and language questions with "Load all".
- Guide start lines in Diagnostics: "Guide: reading the stored copy (N MB, …)", "Guide: no usable stored copy, loading from
  the network".
- **Slideshow bar** under the big picture on Home moves in one-second steps on every device below memory tier 2
  (`LoopAnimLogic.barStepped`, `barFill`, `HomeScreen.kt` `Hero`). It was the main redraw source: weak1 about 12 frames per
  second without end (the guide and the database work starved for minutes), Fire TV stick about 30 per second. Commit
  `24fa899`, CI run 49884069094 (check it is green). **Not yet measured on the stick.**
- Device test script `tools/device-test/weak1-autotest.ps1` with `weak1-autotest.cmd`, `weak1-quick.cmd`, `start-test.cmd`:
  emulator or real device (`-NoEmulatorStart -KeepAvdConfig`), `-StartOnly` (keeps the stored playlist, only restarts),
  `-Restarts` (default 2), cold start time (`am start -W`), arrow-key test `early` and `settled` with gfxinfo frame times,
  idle frame count, screenshot and threads after the restart (`after-phase-b\`), time limits on adb calls, screen wake.
  Results go to `SUMMARY.txt` ("Start and responsiveness").

## Measurements (details: `docs/quality/weak1-autotest-2026-12-16.md`)

weak1 emulator (967 MB RAM, but app heap 603 MB: the Google Play image ignores the heap setting), restart after the bar fix:
Home rows 23 s after the process start, whole list 23 s, guide stored copy read in 4 s, category counts 5.5 s. About 10 s from
the process start before the first stored covers appear.

Fire TV stick (1,669 MB RAM, heap 402 MB, tier 1, so **not** a weak device: holds all 295,830 titles in memory), TV on,
**before** the bar fix:
- cold start to the first frame (`am start -W`): 6,677 ms; app start to first titles: 26.8 s (earlier run, TV off);
  stored list of 295,830 items read in 9.5 s; afterwards T-288 rewrote the start window to 61,632 titles;
- arrow keys right after the start: 1,651 frames, 99.94 % janky, frame time p50 57 ms, p95 85 ms;
- arrow keys once loaded: 1,777 frames, 100 % janky, p50 61 ms, p95 73 ms;
- idle on Home: 1,840 frames in 60 s; `RenderThread` 26 % CPU; no video playing.
- Add of the playlist: 373 s (download 100 s, parse 92 s, database 146 s: insert 93 s, ranks 37 s, indexes 14 s).

## Open questions the plan has to answer (analysis, not decided)

1. **Cost per frame on Home**: about 60 ms per frame on the stick even while keys are pressed. Candidates (unverified): the
   full-screen hero picture with its scrims and baked backdrop layers (`Billboard*.kt`, `HomeScreen.kt` `Hero`), overdraw of
   rows over the background picture, focus scale animations on large cards, image decoding on the main thread, recomposition
   of whole rows on focus change. Measure before changing (the next `start-test.cmd` run after the bar fix gives the baseline).
2. **Time to the first picture**: 6.7 s cold start on the stick; what runs in `Application`/`MainActivity.onCreate` before the
   first frame (`MainActivity.kt` start order, `StartGate`, `StartupLogic`, Diagnostics/ExitInfo, settings loads, dictionary
   init `I18nCore`/`Dict*`, database open and check "database checked in ~1 s" before the list read).
3. **Time to usable Home**: list read of the whole stored window (9.5 s for 296k on the stick) before Home is complete; Home
   snapshot (`HomeSnapshotLogic`, "home snapshot written … 153 titles") already exists: can Home be shown fully from the
   snapshot plus the database and the list loaded later? The T-288 window rule (60,000 movies + series) and the weak rule
   decide how much is read.
4. **Work right after the start** that competes with the screen: category counts, guide read, genre detection, language
   versions, source index, catch-up, trending, image prefetch. Which can wait until the user is idle (`Calm`, `awaitHomeOnWeak`,
   `BgWork` nice 5) on every device, not only weak ones?
5. **Remaining endless redraws** after the bar fix: idle frame count must reach about 0 (script check T-310).
6. Database write on add (insert 93 s on the stick) is outside the start goal; note it, do not mix it in.

## Process for the new session

`ANALYZE → PLAN → APPROVAL → IMPLEMENT`. The new session (Opus, high effort) only analyses and writes the plan:
`docs/tasks/T-318-fast-smooth-start.md` (goal, measured baseline, causes with code references, options compared, recommended
order of subtasks T-318a…, risks, storage impact, test steps with the device script, what "done" means in numbers, e.g. cold
start, time to Home rows, p95 frame time while pressing keys, idle frames). Then it stops and asks the maintainer for approval.
No app code change in that session.

Next free IDs: **T-318, B-328, TESTING T155** (check `WORK_STATE.md` first).

## Useful commands

- CI build of the branch: `gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/pensive-feynman-4k6z11`
  (artifact `ipvio-stream-debug`; the scripts take the newest green run).
- Pure JVM tests without Gradle: `java -cp "$(ls /opt/gradle-8.14.3/lib/*.jar | tr '\n' ':')" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -cp <stdlib>:<junit> -d <out> <Logic.kt> <Test.kt>`,
  then `org.junit.runner.JUnitCore`.
- Checks: `.claude/scripts/behaviour-check.sh`, skills `english-check`, `protected-check`, `.claude/scripts/ui-check.sh`.
- Maintainer device runs (Windows): `tools\device-test\start-test.cmd` (Fire TV, TV on, screensaver off),
  `tools\device-test\weak1-quick.cmd` (emulator).
