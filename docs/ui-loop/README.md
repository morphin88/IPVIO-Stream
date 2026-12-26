# UI loop (redesign rounds 1 to 7)

> **Superseded (December 2026):** this loop belongs to the earlier redesign rounds. [DESIGN.md](../DESIGN.md) is the binding design system.

Runs the open items of the redesign queue one by one, with Claude making the decisions.

## Files
- `QUEUE.md`: all items, one per line: `ID | status | decision | item | acceptance check`.
- `PROMPT.md`: the instruction given to Claude for every item.
- `run-loop.ps1`: the driver (PowerShell on Windows). Start it from the repository root.

## Run
1. Start from the repository root in PowerShell: `powershell -ExecutionPolicy Bypass -File docs/ui-loop/run-loop.ps1`
2. The driver creates branch `ui/loop-redesign-r1-7` from `ui/redesign`. It never pushes and never opens a pull request.
3. Each item is one Claude run, then the repository checks, then one local commit (English message). A failed check reverts that item and marks it `stopped`.
4. At the end, `REPORT.md` in this folder lists done, stopped, deferred and open items.

## Gates (in this order, the loop stops if one fails)
1. `behaviour-check.sh` must count markers again (fix first, item E2).
2. `ui-check.sh` must show no new deviation from the baseline.
3. `english-check.sh` must not report new German keys.
4. `protected-check.sh` must not report changes in protected areas.

## Decision policy (Claude decides)
- Items with a pick in the source list: implement the pick.
- Items with no pick: take the option that matches `docs/DESIGN.md`.
- Player, font files, SharedPreferences keys, manifest, backup keys: deferred, never changed by the loop.
- Translations: English only.
- Every decision is written into the commit message and into `REPORT.md`.

## Limits (read before running)
- Nothing is built or run on a device. The loop cannot see the screen.
- Acceptance checks are static (greps, baseline, markers). Visual quality is judged by you on the TV.
- The driver flags for `claude` (`-p`, permission mode) must be checked against your installed version (`claude --help`) before the first run.
