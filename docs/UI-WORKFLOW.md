# UI workflow (Impeccable plus project rules)

> **Partly superseded (December 2026):** the look values, component names and screen order below are from before the redesign. [DESIGN.md](DESIGN.md) is binding; only the working steps here still apply.

Status: **proposal for the maintainer, not yet used on a screen.** Written 2026-12-07. It sets no new design rule; `docs/DESIGN.md` stays the visual authority and only the maintainer edits it. It does not replace `CLAUDE.md`; where the two differ, `CLAUDE.md` wins.

Companion files: `docs/DESIGN-REVIEW-2026-12-07.md` (setup findings, Android rule table, corrections to the first critique), `docs/DESIGN-CRITIQUE-2026-12-07.md`, `docs/DESIGN-PROPOSAL-2026-12-07.md`.

## 1. What Claude cannot check here

State this in every report of a UI task.

- No Gradle and no Android SDK: **nothing is compiled**, no Compose preview, no lint, no JVM test run. A test counts as passed only when CI or the maintainer shows it (CLAUDE.md section 17).
- No device: **nothing is seen on a Fire TV, tablet or phone.** Focus order, D-pad movement, readability from 3 m, Back behaviour, animation and layout at real sizes are only reading of code.
- Contrast is **calculated** from token values, not measured on a screen.
- The Impeccable detector does not judge Kotlin (regex only, an undercount). "Detector clean" says nothing about quality here.
- What does run: `.claude/scripts/ui-check.sh`, `behaviour-check.sh`, `protected-check.sh <base-ref>`, `english-check.sh`, and JVM tests of `*Logic.kt` only if the maintainer or CI runs them.

## 2. Context every step reads

Every step starts the same way, so nothing drifts:

1. `CLAUDE.md` and `docs/tasks/WORK_STATE.md`.
2. `PRODUCT.md` (Impeccable loads it with `impeccable context`).
3. **`docs/DESIGN.md` by explicit path.** Impeccable does not find it (`designPath: null`, because it looks in the repository root). So every step names the path itself and, when it calls an Impeccable command, tells it: "visual authority is docs/DESIGN.md, PRODUCT.md is the product record". Section 1 of the review file lists the options to change this.
4. The task file in `docs/tasks/` and the entries of `docs/BEHAVIOUR-REGISTER.md` the screen touches.

Precedence: `docs/DESIGN.md` wins on look; `PRODUCT.md` wins on product and users; the task plan wins on scope; Impeccable's references (including `android.md`) give way to all of these (rule table: review file section 2).

## 3. Command map

`normalize` does **not** exist in the installed Impeccable version. The installed commands (SKILL.md Commands table) are: `craft` (deprecated alias), `shape`, `init`, `document`, `extract`, `critique`, `audit`, `polish`, `bolder`, `quieter`, `distill`, `harden`, `onboard`, `animate`, `colorize`, `typeset`, `layout`, `delight`, `overdrive`, `clarify`, `adapt`, `optimize`, `live`, `generate`. Others: `hooks`, `doctor`, `foundations`, `pin`.

| Maintainer's model | Command here | Notes for this project |
|---|---|---|
| diagnose: `audit` | `audit [screen]` (native variant, Compose from source) | Score and findings only, it fixes nothing. Needs the android platform rules read through the filter in review section 2. |
| diagnose, design side | `critique [screen]` with PRODUCT.md as context | UX review with a score. Without a device it is a code-and-picks review; say so. |
| `normalize` (match existing code to the tokens) | **No equivalent command.** Use: `.claude/scripts/ui-check.sh` (finds raw colours and radii per file) plus `extract` (find repeated one-offs and hard-coded values, plan replacing them with `DS` tokens or the shared components) | `extract` must not create a new design-system folder: the system is `DS` in `Ui.kt`, `Look.kt` and the shared components named in the `ui-system` skill. Use it for the discovery and plan steps only; new tokens go into `DS` with a KDoc line. Only extract what is used three times or more. |
| layout and spacing | `layout [screen]` | Within DESIGN.md 2.4 (density compact, `DS.PageX/PageY`). |
| type | `typeset [screen]` | Only Outfit + Inter, 15 sp small text, 18 sp body (DESIGN.md 2.2 and the proposal). No new font file. |
| sizes and devices | `adapt [screen]` (native variant) | The TV, tablet and phone size classes of T-140; 48 dp touch on tablet and phone. |
| robustness | `harden [screen]` | Errors, empty states, long names, large fonts. Strings only through the dictionaries. |
| copy | `clarify [screen]` | Changes UI strings: German key plus English column. **A changed key is a protected change**; propose new keys, never edit old ones. |
| plan before code | `shape [screen]` | Feeds the written plan in section 4. |
| final pass | `polish [screen]` | Last step before the commit. Refinement only, never a hidden redesign. |
| design file | `document` | **Do not run.** It would write a `DESIGN.md` at the repository root and re-derive the design from code. Only the maintainer changes DESIGN.md. Use only to show a gap report if he asks. |
| tone changes | `bolder`, `quieter`, `distill`, `colorize`, `delight`, `overdrive`, `animate` | **Not used by default.** They change the look; DESIGN.md is decided. Only with an explicit maintainer request. |
| setup | `init`, `doctor`, `hooks` | `init` is done (PRODUCT.md). `doctor` and `hooks` only on request, never as a side effect. |
| `optimize` | `optimize` | Compose recomposition and weak devices (Fire TV stick). Only for a measured problem; not part of the standard path. |
| `live`, `generate` | not applicable | Web browser tools. |

## 4. The per-screen path

One task per screen (`docs/tasks/`, created with the `new-task` skill). Order of screens (from WORK_STATE): `ListButton` correction (F1 to F3), Add playlist on tablet and phone, Home, Detail, Live TV, Settings. **Player only with its own plan** (protected area, CLAUDE.md section 5).

1. **Task and analysis.** Task file with goal, files, acceptance criteria, risks. Read the screen's code and callers. Mark unverified facts as **unverified**.
2. **Diagnose.** `audit` and `critique` on that screen. Run `ui-check.sh` for the files in scope. Output: a findings list with a code reference each. Nothing is edited.
3. **Plan and approval.** `shape` plus the maintainer's rules: files touched and why, tokens added, strings added, register entries, tests, what a user sees differently. **Wait for the maintainer's approval** (CLAUDE.md sections 6 and 7). A visible change without approval is not started.
4. **Implement** in small steps, using the `ui-system` skill rules. Order inside a screen: tokens and shared components first (`extract` plan), then `layout`, `typeset`, `adapt`, `harden`, `clarify` as the findings need. Do not touch unrelated code.
5. **Polish.** `polish` once, last, as a reading pass (section 1 limits apply).
6. **Gate (run every time, report the numbers):**
   - `.claude/scripts/ui-check.sh` (never raise the baseline; run `--update` only after a real clean-up)
   - `.claude/scripts/behaviour-check.sh`
   - `.claude/scripts/protected-check.sh <base-ref>`
   - `.claude/scripts/english-check.sh <base-ref>` before every commit
7. **Register, tests, changelog.** A `docs/BEHAVIOUR-REGISTER.md` entry per new or changed behaviour (expected behaviour, code markers, device test steps; mark **not device tested**). A test in `app/src/test/java/com/ipvio/stream/` for logic (put logic in `*Logic.kt`); if it cannot be tested, the report says why. A line under "Unreleased" in `CHANGELOG.md`. Update `docs/TESTING.md` for new tests.
8. **Report and handoff.** What changed, files, why, which checks ran and their result, what did not run, risks, concrete device test steps for the maintainer (which element to focus, which theme, which device class, font scale 1.3, Back key). Update `docs/tasks/WORK_STATE.md`.
9. **Commit.** English message; branch from the active feature branch rules; no pull request unless the maintainer asks; nothing to `main`.

Docs-only steps (this file, reviews, proposals) skip steps 4 to 7 but still run `english-check.sh` and update WORK_STATE.

## 5. Per-screen checklist (copy into the task file)

- [ ] Context read: PRODUCT.md, docs/DESIGN.md, task file, register entries
- [ ] Audit and critique findings listed, each with a code reference
- [ ] Plan approved by the maintainer (date)
- [ ] No new `Color(0x...)`, no raw `RoundedCornerShape(n.dp)`; tokens in `DS`
- [ ] Focus: white fill, dark ink, 1.04, 160 ms, no shadow; one main action per screen (accent at rest, white on focus, `OnAccent` text)
- [ ] Small text at least 15 sp; 48 dp touch targets on tablet and phone; contrast on all four themes calculated
- [ ] Strings via dictionaries; no German key changed
- [ ] Register entry, test or reason, CHANGELOG line
- [ ] `ui-check`, `behaviour-check`, `protected-check`, `english-check` results written down
- [ ] Device test steps for Fire TV (maintainer). Tablet and phone: best-effort check by reading the code, marked **not device tested**; the maintainer does not test them (decision 7 Dec 2026)

## 6. Maintenance

- When the maintainer changes `docs/DESIGN.md`, nothing else here changes; the rules are read from that file each time.
- When Impeccable is updated, re-check the command table (section 3) against SKILL.md.
- Open decisions about this workflow are listed in `docs/DESIGN-REVIEW-2026-12-07.md` section 4.
