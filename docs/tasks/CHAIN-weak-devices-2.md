# Task chain 2: weak devices after the weak1 autotest (T-308 to T-313)

Started by the maintainer on 16 Dec 2026 ("Neue Kette starten"). Source of the tasks: `docs/quality/weak1-autotest-2026-12-16.md`. The maintainer approved every row and asked the sessions to make the open decisions themselves (record each decision in the task file).

Hand-over: each session does one row and then **asks the orchestrator session to start the next one** (step 8 of the prompt). The first chain stopped at the session depth limit when every session started its child; starting all sessions from the orchestrator keeps the depth at one.

| # | Task | Subject | Status | Commit / note |
|---|---|---|---|---|
| 1 | T-311 | `Frames:` lines no longer fill the Diagnostics log | done | `5796bee`, CI run 49794606666 green |
| 2 | T-312 | Test build: profiler and read tests off during the autotest load | done | `42be968`, CI run 49796423954 green (first run 49796125234 failed on a nullable thread, fixed) |
| 3 | T-310 | Find and stop the endless animation (idle and during a load) | done | `95c0658`, CI run 49798110966 green |
| 4 | T-308 | Xtream API entries straight into items (no M3U text in between) | done (part 1 only: unused JSON fields skipped; items straight from the API not done, see `T-308-xtream-api-fields.md`) | `8994af1`, CI run 49799868141 green |
| 5 | T-309 (file T-314) | Fewer allocations per line in `M3uParser` | done (filed as T-314 because T-309 is already taken) | `9093dca`, CI run 49801692011 green |
| 6 | T-313 | Start on weak devices: screens first, background database reads later | done (background jobs wait for Home on weak devices; database check not made parallel, see `T-313-weak-start-background-reads.md`) | `5ae4ddc`, CI run 49802952728 green |
| 7 | PR #376 | Port: large TV guides prepared on the guide worker | done (filed as T-315; `job?.cancel()` move left out, see `T-315-port-pr-376.md`) | `80fef86`, CI run 49804228983 green |
| 8 | PR #374 | Port: secondary playlists follow their own refresh plan (#217) | done (filed as T-316; worker error check left out, see `T-316-port-pr-374.md`) | `08750e1`, CI run 49805681722 green |
| 9 | PR #378 | Port: one crash handler per process | done (filed as T-317; flag moved into `InstallOnce` for a JVM test, see `T-317-port-pr-378.md`) | `8d3a560`, CI run 49806925156 green |

## Plans

### T-311 – `Frames:` lines

- Problem: one line per 10 s window with jank; the log keeps 300 lines (`DiagLogic.MAX`), so a 47-minute load pushes its own start lines out (phase 1 FAIL "list slimmed once" in the weak1 run).
- Direction: at most one `Frames:` line per minute that sums the windows, none while a playlist load runs (`PlaylistStore.loading`), or a separate small ring for them; the load lines must survive a 60-minute load. Check `AutoTestLogic` reads still work; adjust its tests.

### T-312 – Honest numbers in the test build

- Problem: `LoadProfile` stack sampling took 651 s of a 2,432 s parse; `Database read test`, `Database live test` (75 s) and `Search keys test` run during the start.
- Direction: in the autotest run (`AutoTest` active) the profiler is off or samples far less often, and the read tests run after phase 2's checks, not during the load or the start. Normal debug and fasttest behaviour outside the autotest may stay. Test build only; release unchanged.

### T-310 – Endless animation

- Problem: about 13 drawn frames per second all the time, also idle after Home (`Frames:` lines in phase 2 from 11:03 to 11:05) and during the whole load.
- Direction: find what keeps requesting frames (candidates in `docs/quality/perf-trace-2026-12-16.md`, idle_live: `Spinner`, `shimmerColor` / `SkeletonBox`, `LoadingOverlay` bars, live preview). An infinite transition may only be composed while it is visible; with "Animations: off" or on a weak device no infinite transition at all. The loading bar during a long load may move at a low rate (for example a step per second) instead of every frame. Add a Diagnostics or JVM-testable rule where possible.

### T-308 – Xtream API entries straight into items

- Problem: `XtreamApi.write` reads each JSON entry into a `Map<String, String>`, writes an M3U line, and `M3uParser` parses it again with regular expressions; 3,987 MB allocated for 75 MB, 71 % blocking garbage collection.
- Direction: build `Item`s (and catch-up, language, group) directly from the API fields and hand them to the same sink (`CatalogWriter`, window) that `M3uParser.parseStream` feeds, so the database, window, counts and stored list stay identical. The stored `.m3u.gz` file and its format must stay readable and be written as before (it is the offline copy; if writing it needs the M3U text, write the text but do not parse it again). Prove equality with a JVM test: the same API sample through the old path (text, then `M3uParser`) and the new path gives equal items. Keep the old path as the fallback. Port idea: VesperTV builds its channel objects straight from the Xtream JSON.

### T-309 – Fewer allocations per line in `M3uParser`

- Problem: profile shows `CatchupLogic.mentions` (20 % of one parse), `M3uParser.clean`, `LangTagLogic.stripDashTag`, `String.charAt`, regular expressions (ICU) per line.
- Direction: hand-written ASCII fast paths with the regular expression as the fallback (as T-135 did), no substring copies where an index range works; byte-identical results proven by a JVM test over a generated list. Helps plain M3U lists too.

### T-313 – Start on weak devices

- Problem: restart read the stored list of 61,633 titles in 166.7 s (24.9 s in phase 1), database check 22.8 s, screen reads waited 2 to 10 s per 500 rows behind background reads (`Speed D1`), one frame took 5.4 s, guide not there within 300 s.
- Direction: on a weak device (tier 0 or heap up to 256 MB) category counts, genre work and other background database reads wait until the stored list and Home are shown; the database check does not block the list read; the guide starts as soon as the list is shown. Measure with the existing S1, U1 and D1 lines.

### PR #376, #374, #378 – ports of open pull requests (rows 7 to 9)

Added by the maintainer on 16 Dec 2026. The pull requests target `dev` and conflict with this branch, so they are ported, not merged. For each row: give it the next free task ID from WORK_STATE.md (name the task file `T-<id>-port-pr-<number>.md`), read the pull request (`gh api repos/Emrodev/IPVIO-Stream/pulls/<number>` and `.../pulls/<number>/files`), apply its change by hand to the current code of this branch, keep only what still applies (write down what was left out and why), and keep or port its tests. Do not comment on, close, merge or push to the original pull request or its branch; it stays open for the maintainer. Name the pull request in the commit message and the CHANGELOG line.

- **PR #376:** live channel preparation on the guide worker, normalised id and name indexes built only when a channel needs them, programme text that cannot be stored is skipped. Check against the weak1 result "guide 0 channels" and the 56,632 live channels; the guide cache content must stay the same (the PR's own check: identical cache data apart from the save time).
- **PR #374:** each additional playlist follows its own refresh plan at the start and in WorkManager; "Manual only" is never downloaded automatically; explicit Reload and missing-cache recovery stay. Keep the T-241 diagnostics.
- **PR #378:** `CrashLog.install` idempotent and synchronised; the original handler still gets the exception; crash record storage unchanged.

## Prompt (each session passes this text on unchanged)

```
Repository Emrodev/IPVIO-Stream, branch claude/pensive-feynman-4k6z11. Read CLAUDE.md and docs/tasks/WORK_STATE.md first, then docs/tasks/CHAIN-weak-devices-2.md and docs/quality/weak1-autotest-2026-12-16.md.

Your job: do exactly ONE task of the chain, completely, then hand over.

1. git fetch origin claude/pensive-feynman-4k6z11 and work on that branch at its newest commit. Take the first row of the table in docs/tasks/CHAIN-weak-devices-2.md whose status is "open". If there is none, report "chain finished" and stop.
2. Read the task's plan in docs/tasks/CHAIN-weak-devices-2.md (section "Plans"). The maintainer approved every row (16 Dec 2026) and wants you to make the open decisions yourself: choose the option with the best balance of stability, user data safety and effect on weak devices (CLAUDE.md section 14), and write each decision with its reason into the task file.
3. Create the task's own file in docs/tasks/ (goal, files, acceptance, risks, decisions, test results, status). Implement it (ANALYZE, IMPLEMENT, VALIDATE, DOCUMENT as in CLAUDE.md section 7). Port VesperTV code where useful (https://github.com/NoXqc/VesperTV, GPL-3.0-only, read only, attach with add_repo if needed) with a KDoc origin line.
4. Hard limits, even with the approval: never rename or delete an existing SharedPreferences name or key, stored file name or backup JSON key (new keys and new values are allowed and must be documented); never change the format of a stored file in a way older versions cannot read; never delete user files; no new or updated dependency; no change to .github/workflows, signing or version numbers; no push to dev or main; never force-push; no pull request. If a task cannot be done inside these limits, set it to "skipped" with the reason and go on.
5. Validate: JVM tests for every new rule in a *Logic.kt file (kotlinc 2.0.21 and JUnit 4.13.2 from /opt/gradle-8.14.3/lib work without Gradle), .claude/scripts/behaviour-check.sh, english-check.sh, protected-check.sh, ui-check.sh. Add a register entry (docs/BEHAVIOUR-REGISTER.md), a docs/TESTING.md row and a CHANGELOG line under "Unreleased"; use the next free IDs from WORK_STATE.md. Never report a test as passed that did not run.
6. Commit (English message, attribution lines), push to claude/pensive-feynman-4k6z11 (on a rejected push: fetch and merge, never force). Then start CI on the branch: gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/pensive-feynman-4k6z11, wait for that run and read its result. If it fails because of your change, fix it and push again (at most three tries); if it still fails, set the row to "blocked" with the reason, update WORK_STATE.md, push, and stop the chain (skip step 8, report it).
7. Set the row's status to "done" (or "skipped") with the commit id and CI run, add an UPDATE section at the top of docs/tasks/WORK_STATE.md (done, files, checks that ran, device test steps for the maintainer, next free IDs), commit and push.
8. Hand over: send one message with mcp__claude-code-remote__send_message to the orchestrator session session_01Tqbddjo7Raeg1PvReumdwt: "CHAIN2 row <n> <task id> <done|skipped>, commit <id>, CI <run id> <result>. Next: row <n+1>." Do NOT start the next session yourself. If send_message fails, write that into WORK_STATE.md (the maintainer starts the next session by hand with this prompt).
9. End with a short report in German for the maintainer: task, what changed, decisions taken, checks that ran, CI result, device test steps.

Usage limit: if you notice (or are told) that you have used 90 % of the 5-hour usage limit, finish the task you are working on now (steps 1 to 7), then send the step 8 message with "PAUSED (usage limit)" instead of "Next", write into WORK_STATE.md that the chain paused and which row is next, push, and say so in the report. If the usage figure is not visible to you, carry on as normal.
```

## Orchestrator

The orchestrator session (`session_01Tqbddjo7Raeg1PvReumdwt`) starts every row's session with `create_session` (model sonnet, effort medium, source and outcome branch `claude/pensive-feynman-4k6z11`, title "Weak devices chain 2: <task id>", prompt above). On a "CHAIN2 … Next" message it starts the next row; on "PAUSED" or "blocked" it stops and tells the maintainer.
