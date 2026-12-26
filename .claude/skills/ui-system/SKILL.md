---
name: ui-system
description: Keep the IPVIO Stream UI consistent with docs/DESIGN.md (colours, type, corner radius, spacing, focus, motion, components, logo). Use for any change that adds or changes something on screen (a Composable, a screen, a button, a card, a dialog, an icon), when the maintainer says "design", "UI", "look", "make over", or asks how something should look, and before reporting a UI change as done.
---

# UI system

The redesign is the standard of the app (CLAUDE.md section 19). `docs/DESIGN.md` is the single source for how IPVIO Stream looks and behaves. The maintainer chose every rule there. Do not invent new looks, and do not "improve" a rule on your own.

## Before writing UI code

1. Read `docs/DESIGN.md`: section 3 (focus, button colours), the rows of section 4 for what you touch, section 7 (which component for what) and section 8 (adding a new element).
2. Take the component from section 7. Do not copy its look into a screen. Only if none fits, follow section 8.
3. Do not copy the places listed in section 9: there the code still differs from the rules.

## Rules that are easy to break

- Focus has three looks ("White", "Accent colour", "Outline only"): `focusFill`, `focusOutline`, `FocusInkScope`; logos on `LogoPlate`, faint surfaces `focusTint`. No own focus colour.
- Buttons that stand together are one `KeyGroup`: only the one with the cursor looks filled and has the ring; the main button steps back (DESIGN.md 3). Look at every group with the cursor on each button.
- Button colour by meaning (`KeyRole`): accent = main action, black = about the title, `Surf2` = everything else.
- Keys with `DS.Radius*` tokens, not pills. No glass, no glow.
- Colours from `DS` / `Look`, sizes through `dpx()` / `spx()`, icons from `AppIcons.kt`.
- Windows and menus only through `AppDialog` / `AppPopup`; waiting with `LoadingCircle` / `LoadingLine`.
- Texts: German key in a `Dict*.kt` file, all 16 languages (CLAUDE.md section 5). Never change an existing key.
- Protected areas stay protected: the player (`PlayerScreen.kt`), the IPTV core and the logo files need an approved plan, even for a pure look change.
- A visible change needs the maintainer's approval before implementation (CLAUDE.md section 6), a CHANGELOG line, a behaviour register entry and device test steps.

## Check

1. Run `.claude/scripts/ui-check.sh`. It counts raw colours and raw radii per file and fails when a file has more than in `.claude/scripts/ui-check-baseline.txt`.
   - A `NEW` line means the change added a hard-coded value. Replace it with a token. If a token is missing, add it to `DS` in `Ui.kt` (with a KDoc line) and use it.
   - Never raise the baseline to make the check pass.
   - When a clean-up lowered the counts, run `.claude/scripts/ui-check.sh --update` and commit the lower baseline with the change.
2. Run `.claude/scripts/focus-check.py`, `.claude/scripts/untranslated-check.py` and `.claude/scripts/behaviour-check.sh`.
3. Report: which component was used or added, the check results, what was seen in screenshots, and the device test steps (what to look at, which element to focus). Passing scripts are not a device test.

## Changing the rules

Only the maintainer changes a rule. When a request conflicts with one, say so and ask before you write code. When the maintainer decides a new rule, update `DESIGN.md` in the same change and add a CHANGELOG line.

## Workflow with Impeccable

For a whole screen (audit, plan, approval, implement, polish, gate) follow the steps in `docs/UI-WORKFLOW.md`; where its look values differ, `DESIGN.md` wins. Impeccable does not read `docs/DESIGN.md` (it looks in the repository root), so name the path in every step. `normalize` does not exist in the installed version; `ui-check.sh` plus `extract` replace it. Never run `document` (it would write a root `DESIGN.md`).
