# Task chain 3: fast, smooth start (T-318a to T-318g)

Started by the maintainer on 16 Dec 2026 ("Alles freigeben", then: one chain, each row in a new session with Sonnet, effort
medium). Source: the plan `docs/tasks/T-318-fast-smooth-start.md` (analysis, options, targets). The maintainer approved
every row, including the visible slideshow change (row 2), the `bench` build type and its CI step (row 1, the only rows
allowed to touch `app/build.gradle.kts` signing and `.github/workflows`), and wants the sessions to make the open decisions
themselves (record each decision with its reason in the task file).

Hand-over: each session does one row and then **asks the orchestrator session to start the next one** (step 8 of the
prompt). The orchestrator starts every session, so the session depth stays at one.

| # | Task | Subject | Status | Commit / note |
|---|---|---|---|---|
| 1 | T-318a | Honest measurement: `bench` build, script for non-debuggable builds, frame-time split, start timing line | done | commit `253060f`, CI run 49888224342 green (debug and bench artifacts); baseline for later rows. Task file `T-318a-honest-measurement.md` |
| 2 | T-318b | Calm Home: slideshow without endless animation | done | commit `2ed93e3`, CI run 49890917192 green. Task file `T-318b-calm-home.md` |
| 3 | T-318c | One start queue for every device | done | commit `a7bbfb0`, CI run 49894085927 green. Task file `T-318c-one-start-queue.md` |
| 4 | T-318d | Daily playlist refresh in a calm moment, pauses on keys | done | commit `6e89123`, CI run 49896822145 green. Task file `T-318d-calm-refresh.md` |
| 5 | T-318e | Cheaper Home frame: Hero baked, hardware bitmaps, no fills under loaded posters | done | commit `0624b62`, CI run 49899927997 green (the first run 49899578323 failed on a wrong reference, fixed). Task file `T-318e-cheaper-home-frame.md` |
| 6 | T-318f | Lighter first frame: start work not needed for it moves after it | done | commit `a73a5c8`, CI run 49901992236 green. Task file `T-318f-lighter-first-frame.md` |
| 7 | T-318g | Database-first start: **design document only, no app code** | done | commit `4f4e22b`, CI run 49904538128 green; design file written, no app code; waits for the maintainer's numbers and a separate approval. Task file `T-318g-database-first-start.md` |

Measurements on the device are the maintainer's (sessions cannot run them). Every row's CI run builds the `bench` APK (from
row 1 on), so each step can be measured later with `-Run <CI run id>` (row 1 adds the parameter). The baseline is the CI
run of row 1.

## Plans

Every row: read its section in `docs/tasks/T-318-fast-smooth-start.md` first (analysis tables A to E name the code with line
numbers as of commit `97c4e06`; lines may have moved). Below are the additions and the decisions already taken.

### Row 1 – T-318a Honest measurement

- Build type `bench` exactly like the removed `fasttest` (`git show 0957ffdc -- app/build.gradle.kts .github/workflows/build.yml`):
  `initWith(release)`, `applicationIdSuffix = ".test"`, debug signing config, `matchingFallbacks += "release"`,
  `optimization { enable = true }`. `build.yml`: one step `assembleBench` plus an upload of `ipvio-stream-bench`, after the
  debug artifact, same pinned upload action. Nothing else in the workflow changes. Release build untouched.
- Test-build-only code accepts `bench`: `AutoTest.maybeStart` (today `BuildConfig.DEBUG` only), `LoadProfile.on` (replace the
  dead `"fasttest"`), one shared pure rule (e.g. `TestBuildLogic.allowed(debug, buildType)`, the same as
  `BillboardPerfLogic.allowed`) with a JVM test. Check every other `BuildConfig.DEBUG` use (`CatalogDb.write`, `forced`,
  `Catalog.kt` main-thread throw, `MediaProbe` logs) and write down whether bench should follow debug or release (default:
  release behaviour, because the bench build must measure the user's app).
- **Found while planning:** `run-as` works only for debuggable apps. The script uses it for `AppCat` (autotest results), the
  `-StartOnly` playlist check and the address copy. Direction: in debug and bench builds `AutoTest` also writes its result
  and live files to `getExternalFilesDir(null)`; the script reads `/sdcard/Android/data/<pkg>/files/` with `adb shell cat`
  and falls back to `run-as`. The address: either keep `-StartOnly` for bench only (no address needed), or push it to the
  external app folder and let the app read and **delete it at once** (it contains login data; CLAUDE.md section 10: never
  log it). Decide and document.
- **Found while planning:** the CI debug key may differ between runs (fresh runner, no stored debug keystore); the script
  then uninstalls the test app and its stored playlist is gone. Do not add a keystore to the repository. The script must
  detect a lost playlist and say clearly what to do (run the add phase once); document it in the task file.
- Script (`tools/device-test/weak1-autotest.ps1` and the `.cmd` files): `-Bench` (artifact `ipvio-stream-bench`), `-Run <id>`
  (a given CI run instead of the newest green), `cmd package compile -m speed-profile -f <pkg>` before the restarts (plus one
  start before it, reported separately), `dumpsys gfxinfo <pkg> framestats` split per frame into main thread / render
  thread / GPU (median and p95 each) and the count of frames over 200 ms, `top -H -n 1` thread CPU at 5, 15 and 30 s after a
  start, and the app's lines U1, `home snapshot read`, `Start: database checked`, the new start timing line and the
  dictionary prewarm time copied into `SUMMARY.txt`. The script cannot be run here: keep PowerShell 5.1 syntax, no new
  modules, and say "not run" in the report.
- App: one Diagnostics line per process "Start: onCreate N ms, first frame N ms after process start" (process start from
  `android.os.Process.getStartUptimeMillis()`, first frame from the existing first-draw listener in `MainActivity`), and the
  dictionary prewarm time (`Lang.prewarmMs`) if it is not logged yet. Format in a `*Logic.kt` with a JVM test.

### Row 2 – T-318b Calm Home

As in the plan (section T-318b). Decisions already taken: dots without fill on every device (the bar goes); slide change is a
cut below memory tier 2 and a fade of at most 300 ms on tier 2, the text changes with the picture; the slideshow starts 20 s
after U1 and stops after 2 minutes without a key, any key restarts the timer; `hero_sec` keeps its meaning (0 = off) and its
stored value; "Motion: off" stays a cut. Update B-321 (bar text) and add a new register entry. Apply the `/ui-system` rules
(`docs/DESIGN.md`) for the dots.

### Row 3 – T-318c One start queue

As in the plan (section T-318c). One queue at `BgWork` priority, one job at a time, each waits for `Calm` (3 s without keys)
and has a time limit so a stuck job does not block the rest. Order in the plan. Keep: private categories not delayed (privacy
rule of T-313), the guide's stored copy early (right after U1), the start-up load itself unchanged. Weak-device rules of T-307f
and T-313 become the rule for every device; keep their markers working or update the register entries B-317, B-324 in the
same change. Put the order and the waiting rules into a `*Logic.kt` with JVM tests.

### Row 4 – T-318d Daily refresh in a calm moment

As in the plan (section T-318d): the silent start refresh waits for U1 + 60 s and 20 s without keys (at most 10 minutes),
not while a film or channel plays; download, parse and database write pause while keys are pressed (at the existing guard
every 2,000 entries, and between download chunks); reload by hand and adding a playlist stay at full speed. B-163 (failed
refresh does not count) and T-303 (unchanged list skipped) must hold. A test-build intent extra (debug and bench) that marks
the refresh as due, so the script can measure frames during a refresh; Diagnostics lines for start and pause time.

### Row 5 – T-318e Cheaper Home frame

Approved without waiting for the row 1 numbers: the perf traces already show 33–38 ms per `DrawFrame` on the render thread
(`docs/quality/perf-trace-2026-12-16.md`), which a release build does not remove. Hero at the top of Home: one opaque baked
picture with its gradients (reuse `BillboardBake` / `BillboardBakeLogic`, small size on weak devices), no radial vignette, no
`background(Bg)` under the opaque picture. Baked bitmaps copied to `Bitmap.Config.HARDWARE` on the bake thread (API 26+;
older: as now). Cards: gradient and placeholder only until the poster has loaded. Keep the `bb_mask` switches working (a bit
for the new Hero bake so the maintainer can compare). Register: B-302 to B-304, B-316, new Hero entry.

### Row 6 – T-318f Lighter first frame

Low-risk part only: the inits of `AppContent`'s `remember { … }` and of `onCreate` that the first frame does not read move after
the first frame (list each one with the reason; state objects are still created on the main thread, only the reading moves).
`Reminders.schedule`, `LiveSync.start`, wish-box texts, `DeadLinks`, `PlayerSync`, `AudioLevel` are the candidates; check every
caller before moving one. The row 1 timing line shows the gain later. Register: B-287, B-289, B-293 steps must hold.

### Row 7 – T-318g Database-first start (design only)

Write `docs/tasks/T-318g-database-first-start.md`: how Home, Live TV and Search start from the snapshot and the playlist
database (T-285c, T-287, T-289, T-290 exist) and the in-memory window is read after U1 in chunks; which code in the IPTV core
(protected, CLAUDE.md section 5) it touches; risks; storage impact (must be none); subtasks; device test steps. **No app code.**
Status "done" means the design file is written; it waits for the maintainer's numbers from rows 1 to 6 and a separate
approval.

## Prompt (each session passes this text on unchanged)

```
Repository Emrodev/IPVIO-Stream, branch claude/pensive-feynman-4k6z11. Read CLAUDE.md and docs/tasks/WORK_STATE.md first, then docs/tasks/CHAIN-fast-start.md and docs/tasks/T-318-fast-smooth-start.md.

Your job: do exactly ONE row of the chain, completely, then hand over.

1. git fetch origin claude/pensive-feynman-4k6z11 and work on that branch at its newest commit. Take the first row of the table in docs/tasks/CHAIN-fast-start.md whose status is "open". If there is none, report "chain finished" and stop.
2. Read the row's plan in docs/tasks/CHAIN-fast-start.md (section "Plans") and its section in docs/tasks/T-318-fast-smooth-start.md. The maintainer approved every row (16 Dec 2026) and wants you to make the open decisions yourself: choose the option with the best balance of stability, user data safety and effect on weak devices (1 GB boxes, Fire TV stick) (CLAUDE.md section 14), and write each decision with its reason into the task file.
3. Create the row's own file in docs/tasks/ (T-318<letter>-<subject>.md: goal, files, acceptance, risks, decisions, test results, status). Implement it (ANALYZE, IMPLEMENT, VALIDATE, DOCUMENT as in CLAUDE.md section 7). Row 7 writes the design file only, no app code.
4. Hard limits, even with the approval: never rename or delete an existing SharedPreferences name or key, stored file name or backup JSON key (new keys and new values are allowed and must be documented); never change the format of a stored file in a way older versions cannot read; never delete user files; no new or updated dependency; no change to .github/workflows, signing or version numbers (exception: row 1 adds the bench build type and its one CI build and upload step, as written in the chain file); no push to dev or main; never force-push; no pull request; the playlist address never in a command line, log, report or commit. If a row cannot be done inside these limits, set it to "skipped" with the reason and go on.
5. Validate: JVM tests for every new rule in a *Logic.kt file (kotlinc 2.0.21 and JUnit 4.13.2 from /opt/gradle-8.14.3/lib work without Gradle), .claude/scripts/behaviour-check.sh, english-check.sh, protected-check.sh, ui-check.sh. Add a register entry (docs/BEHAVIOUR-REGISTER.md), a docs/TESTING.md row and a CHANGELOG line under "Unreleased"; use the next free IDs from WORK_STATE.md. Device test steps use tools\device-test\start-test.cmd (Fire TV stick) and tools\device-test\weak1-autotest.cmd -StartOnly -KeepAvdConfig (weak1), with -Bench from row 1 on. Never report a test as passed that did not run.
6. Commit (English message, attribution lines), push to claude/pensive-feynman-4k6z11 (on a rejected push: fetch and merge, never force). Then start CI on the branch: gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/pensive-feynman-4k6z11, wait for that run and read its result. If it fails because of your change, fix it and push again (at most three tries); if it still fails, set the row to "blocked" with the reason, update WORK_STATE.md, push, and stop the chain (step 8 with "blocked", report it).
7. Set the row's status to "done" (or "skipped") with the commit id and CI run, add an UPDATE section at the top of docs/tasks/WORK_STATE.md (done, files, checks that ran, device test steps for the maintainer, next free IDs), commit and push.
8. Hand over: send one message with mcp__claude-code-remote__send_message to the orchestrator session session_01TqbddjBa1S7j1tE9E4UCiY: "CHAIN3 row <n> <task id> <done|skipped|blocked>, commit <id>, CI <run id> <result>. Next: row <n+1>." Do NOT start the next session yourself. If send_message fails, write that into WORK_STATE.md (the maintainer starts the next session by hand with this prompt).
9. End with a short report in German for the maintainer: task, what changed, decisions taken, checks that ran, CI result, device test steps.

Usage limit: if you notice (or are told) that you have used 90 % of the 5-hour usage limit, finish the row you are working on now (steps 1 to 7), then send the step 8 message with "PAUSED (usage limit)" instead of "Next", write into WORK_STATE.md that the chain paused and which row is next, push, and say so in the report. If the usage figure is not visible to you, carry on as normal.
```

## Orchestrator

The orchestrator session (`session_01TqbddjBa1S7j1tE9E4UCiY`) starts every row's session with `create_session` (model
sonnet, effort medium, source and outcome branch `claude/pensive-feynman-4k6z11`, title "Fast start chain: <task id>", prompt
above). On a "CHAIN3 … Next" message it starts the next row; on "PAUSED" or "blocked" it stops and tells the maintainer. After
row 7 it tells the maintainer which device runs to do (baseline = CI run of row 1, then the newest run).
