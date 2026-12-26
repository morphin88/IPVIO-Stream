# T-480: document the design system as the binding standard

## Goal

The maintainer (December 2026): the design system is fixed; every new element has to fit it, and this has to be written down.

## Affected files

`docs/DESIGN.md`, `docs/design/implementation-status-2026-12.md` (moved history), `CLAUDE.md` (section 13, new section 19), `.claude/skills/ui-system/SKILL.md`, `.github/pull_request_template.md`, `CONTRIBUTING.md` (new), `README.md`, `PRODUCT.md`, `docs/FEATURES.md` (style list), superseded notes in older design documents, `CHANGELOG.md`.

`.github/workflows/pr-checks.yml`: `ui-check.sh`, `focus-check.py` and `untranslated-check.py` as blocking steps (approved by the maintainer after the first report).

No app code.

## Acceptance criteria

- DESIGN.md states that it is binding, matches the code or lists the gap (its section 9), has the component table and the new-element checklist.
- Every named component exists; links resolve.

## Risks

The parallel merge of `dev` into `redesign` can move or rename components; the table then needs an update.

## Test results

Documentation only. `behaviour-check` 1606 markers, 0 missing; `ui-check`, `focus-check`, `untranslated-check` without findings. No build, no device test.

## Status

Done. The CI steps run only on pull requests into `dev` and `main`; no run has happened yet. Open: the T24 row in `docs/TESTING.md` still says "not in CI" (left alone because of the parallel merge of `dev`).
