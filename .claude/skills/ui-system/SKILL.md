---
name: ui-system
description: Keep the IPVIO Stream UI consistent with docs/DESIGN.md (colours, type, corner radius, spacing, focus, motion, components, logo). Use for any change that adds or changes something on screen (a Composable, a screen, a button, a card, a dialog, an icon), when the maintainer says "design", "UI", "look", "make over", or asks how something should look, and before reporting a UI change as done.
---

# UI system

`docs/DESIGN.md` is the single source for how IPVIO Stream looks. The maintainer chose every rule there. Do not invent new looks, and do not "improve" a rule on your own.

## Before writing UI code

1. Read `docs/DESIGN.md`, at least section 2 (tokens), section 3 (focus and motion) and the rows of section 4 for the component you touch.
2. Find the shared component first: `FocusButton`, `Field`, `Spinner`, `StatusLine` in `Ui.kt`; `PillButton`, `SmallPill`, `Badge`, `PosterCard`, `LiveCard`, `SectionHeader` in `Components.kt`; `ToggleRow`, `SelectRow` in `SettingsHub.kt`; `OptionPopup` in `Dropdown.kt`; `EmptyState` in `Visuals.kt`. Reuse it. Do not copy its look into a screen.
3. Check the status line at the top of `DESIGN.md`. While a rule is "decided, not yet implemented", new code follows the **existing** tokens and components, so that one screen does not look different from the rest. Moving the app to a new rule is its own task with an approved plan (CLAUDE.md section 6).

## Rules for every UI change

- Colours from `DS` / `Look` only. No new `Color(0x…)` outside `Ui.kt`, `Look.kt`, `Brand.kt`.
- Corner radius from `DS` only. No new `RoundedCornerShape(<number>.dp)`.
- Sizes in design units through `dpx()` / `spx()` or `DS` tokens.
- Focus: white, scale and timing from the shared focus code. No coloured glow, no new shadow.
- Icons: line icons in the style of `AppIcons.kt`. No emoji as icons.
- Texts: German key plus English column in a `Dict*.kt` file (CLAUDE.md section 5). Never change an existing key.
- Protected areas stay protected: the player (`PlayerScreen.kt`), the IPTV core and the logo files need an approved plan, even for a pure look change.
- Anything users can see is a visible change: it needs the maintainer's approval before implementation (CLAUDE.md section 6), a CHANGELOG line, and device test steps.

## Check

1. Run `.claude/scripts/ui-check.sh`. It counts raw colours and raw radii per file and fails when a file has more than in `.claude/scripts/ui-check-baseline.txt`.
   - A `NEW` line means the change added a hard-coded value. Replace it with a token. If a token is missing, add it to `DS` in `Ui.kt` (with a KDoc line) and use it.
   - Never raise the baseline to make the check pass.
   - When a clean-up lowered the counts, run `.claude/scripts/ui-check.sh --update` and commit the lower baseline with the change.
2. Run `.claude/scripts/behaviour-check.sh` (CLAUDE.md section 7a).
3. Report: which `DESIGN.md` rules the change follows, the ui-check result, and the device test steps (what to look at on the TV, which element to focus). A passing ui-check is not a device test.

## Changing the rules

Only the maintainer changes `DESIGN.md`. When a request conflicts with a rule, say so and ask before you write code. When the maintainer decides a new rule, update `DESIGN.md` in the same change (section and "Today in code" column) and add a CHANGELOG line.

## Workflow with Impeccable

For a whole screen (audit, plan, approval, implement, polish, gate) follow `docs/UI-WORKFLOW.md`. Impeccable does not read `docs/DESIGN.md` (it looks in the repository root), so name the path in every step. `normalize` does not exist in the installed version; `ui-check.sh` plus `extract` replace it. Never run `document` (it would write a root `DESIGN.md`).
