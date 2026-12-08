# T-112 Design rules and UI consistency skill

Status: done as documentation and tooling (3 Dec 2026). No app code changed.
Branch: `claude/youthful-volta-v2p1ef`.

## Goal
Give IPVIO Stream its own look instead of a generic app look, and keep it consistent. The maintainer picked every rule (buttons, radius, spacing, focus, motion, type, colours, cards, overlays, states, screens, player parts, logo) from visual drafts in eight rounds, four or five options per element. The result is written down as `docs/DESIGN.md`. A skill and a check script keep new code in line.

## Affected files
| File | Reason |
|---|---|
| `docs/DESIGN.md` (new) | All decisions, each with the value in today's code |
| `docs/brand/ipvio-mark.svg`, `docs/brand/ipvio-mark-mono.svg` (new) | Master of the chosen logo (remote with a round hole and a white play sign) |
| `.claude/skills/ui-system/SKILL.md` (new) | Skill `/ui-system`: how to apply `DESIGN.md` to UI changes |
| `.claude/scripts/ui-check.sh`, `.claude/scripts/ui-check-baseline.txt` (new) | Counts raw `Color(0x…)` and `RoundedCornerShape(<number>.dp)` per file; fails when a file has more than its baseline |
| `docs/TESTING.md` | Check T24 |
| `CHANGELOG.md`, `docs/tasks/WORK_STATE.md`, `CLAUDE.md` (section 13 list) | Internal line, handoff, documentation list |

## Acceptance criteria
- `DESIGN.md` lists every decision and marks the status as "decided, not yet implemented".
- `ui-check.sh` passes on the current code (baseline 333 raw colours, 89 raw radii) and fails when a raw colour or radius is added.

## Risks
None for users (no app change). The baseline is a ratchet: it must only be lowered.

## Dependencies and follow-up tasks (each needs approval, CLAUDE.md section 6)
Implementation order in `DESIGN.md` section 7: tokens, focus and motion, controls, cards, overlays and states, Manrope font (new font files), default background for new installs and status colours, logo and app icons (adaptive icon, monochrome icon, TV banner, `BrandMark`), player parts (protected area).

## Test results
- `.claude/scripts/ui-check.sh`: run, exit 0 on the current code. Negative test: one added `Color(0x…)` and one `RoundedCornerShape(7.dp)` in a file gave exit 1 with two `NEW` lines; the file was restored.
- `.claude/scripts/behaviour-check.sh`: see WORK_STATE (no entry touched, no app code changed).
- No Gradle build needed (no app code). Nothing device tested.
