# Task chain: weak devices (T-298 and T-307)

One cloud session per task, one after the other. Each session takes the first row with status `open`, does it completely, sets the row to `done` (or `skipped` with a reason), commits, pushes and starts the next session with the prompt below. The maintainer approved all rows on 16 Dec 2026 and asked the sessions to make the open decisions themselves (record each decision in the task file).

Order changed by the maintainer on 16 Dec 2026: start with T-300; T-307a (measurement) moved before the other T-307 rows.

Plans: `docs/tasks/T-298-weak-device-playlist-import.md`, `docs/tasks/T-307-home-start-memory.md`.

| # | Task | Subject | Status | Commit / note |
|---|---|---|---|---|
| 1 | T-300 | Xtream logins load through the API first (episodes on opening) | done | `f6087dfe`, CI run 49745627164 green |
| 2 | T-301 | One parse per load, no repeat after a memory stop | done | `4e1af1b`, CI run 49747247407 green |
| 3 | T-305 | No endless reload loop after a low-memory end | done | `6bcf61b`, CI run 49748501313 green |
| 4 | T-302 + T-307e | Lean window on weak devices and at a first load | done | `ef5d88c`, CI run 49749778294 green |
| 5 | T-303 | Skip an unchanged refresh (list signature) | done | `459215d`, CI run 49750970744 green |
| 6 | T-307a | Diagnostics line "Memory after Home" | done | `62476b2`, CI run 49752124896 green |
| 7 | T-307b | TMDB slim index read lean | done | `34bb6c5`, CI run 49753070102 green |
| 8 | T-307c | Small images and no kept Home in "Automatic" on 1 GB devices | done | `873a7ae`, CI run 49753902240 green |
| 9 | T-307d | Smaller billboard bake on weak devices | done | `ed3b3f1`, CI run 49756308593 green |
| 10 | T-307f | Start work one after the other on weak devices | done | `24b4829`, CI run 49757277072 green |
| 11 | T-307g | Live preview on Home off by default on weak devices | done | `85a2bc7`, CI run 49758299448 green |
| 12 | T-304 | Multi-row INSERT in the database writer | skipped | `8da444d`, CI run 49759179712 green; no measurement, gain small, risk on the write path: `docs/tasks/T-304-multi-row-insert.md` |
| 13 | T-306 | Xtream categories in the background: ADR and plan only, no code | done | `50cee96`, CI run 49760112329 green; ADR 0010 (documentation only): `docs/tasks/T-306-xtream-background-categories.md` |

## Prompt (each session passes this text on unchanged)

```
Repository Emrodev/IPVIO-Stream, branch claude/pensive-feynman-4k6z11. Read CLAUDE.md and docs/tasks/WORK_STATE.md first, then docs/tasks/CHAIN-weak-devices.md.

Your job: do exactly ONE task of the chain, completely, then hand over.

1. git fetch origin claude/pensive-feynman-4k6z11 and work on that branch at its newest commit. Take the first row of the table in docs/tasks/CHAIN-weak-devices.md whose status is "open". If there is none, report "chain finished" and stop without starting a session.
2. Read the task's plan section in docs/tasks/T-298-weak-device-playlist-import.md or docs/tasks/T-307-home-start-memory.md. The maintainer approved every row of the chain (16 Dec 2026) and wants you to make the open decisions yourself: choose the option with the best balance of stability, user data safety and effect on weak devices (CLAUDE.md section 14), and write each decision with its reason into the task file.
3. Create or update the task's own file in docs/tasks/ (goal, files, acceptance, risks, decisions, test results, status). Implement it (ANALYZE, IMPLEMENT, VALIDATE, DOCUMENT as in CLAUDE.md section 7). Port VesperTV code where the plan names it (https://github.com/NoXqc/VesperTV, GPL-3.0-only, read only, attach with add_repo if needed) with a KDoc origin line.
4. Hard limits, even with the approval: never rename or delete an existing SharedPreferences name or key, stored file name or backup JSON key (new keys and new values are allowed and must be documented); never delete user files; no new or updated dependency; no change to .github/workflows, signing or version numbers; no push to dev or main; never force-push; no pull request. If a task cannot be done inside these limits, set it to "skipped" with the reason and go on.
5. Validate: JVM tests for every new rule in a *Logic.kt file (kotlinc 2.0.21 and JUnit 4.13.2 from /opt/gradle-8.14.3/lib work without Gradle), .claude/scripts/behaviour-check.sh, english-check.sh, protected-check.sh, ui-check.sh. Add a register entry (docs/BEHAVIOUR-REGISTER.md), a docs/TESTING.md row and a CHANGELOG line under "Unreleased"; use the next free IDs from WORK_STATE.md. Never report a test as passed that did not run.
6. Commit (English message, attribution lines), push to claude/pensive-feynman-4k6z11 (on a rejected push: fetch and merge, never force). Then start CI on the branch: gh api -X POST repos/Emrodev/IPVIO-Stream/actions/workflows/build.yml/dispatches -f ref=claude/pensive-feynman-4k6z11, wait for that run and read its result. If it fails because of your change, fix it and push again (at most three tries); if it still fails, set the row to "blocked" with the reason, update WORK_STATE.md, push, and stop the chain without starting a session.
7. Set the row's status to "done" (or "skipped") with the commit id, add an UPDATE section at the top of docs/tasks/WORK_STATE.md (done, files, checks that ran, device test steps for the maintainer, next free IDs), commit and push.
8. Start the next session with mcp__claude-code-remote__create_session: model "sonnet", effort "medium", source_url https://github.com/Emrodev/IPVIO-Stream, source_revision claude/pensive-feynman-4k6z11, outcome_branch claude/pensive-feynman-4k6z11, title "Weak devices chain: <next task id>", prompt = the text inside the code block under "Prompt" in docs/tasks/CHAIN-weak-devices.md, unchanged. Check with get_session that it started. If create_session is not available or fails, write that into WORK_STATE.md and stop.
9. End with a short report in German for the maintainer: task, what changed, decisions taken, checks that ran, CI result, device test steps, next session id.

Usage limit: if you notice (or are told) that you have used 90 % of the 5-hour usage limit, finish the task you are working on now (steps 1 to 7, including CI, the row status and WORK_STATE.md), then stop: do not start the next session (skip step 8), write into WORK_STATE.md that the chain paused because of the limit and which row is next, push, and say so in the report. Do not start any new work after the 90 % mark. You may not be able to see the usage figure; if it is not visible to you, carry on as normal.
```
