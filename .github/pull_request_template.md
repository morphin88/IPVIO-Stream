## What and why

<!-- One task, one problem (CLAUDE.md section 2). Link the task file in docs/tasks/ if there is one. -->

## Tests (CLAUDE.md section 17)

- [ ] A unit test was added or changed under `app/src/test/`, **or**
- [ ] The change can only be tested on a device. Manual test steps are listed below.

## Manual test steps (device or Fire TV)

<!-- Required when the box above is not checked. Otherwise write "none". -->

## UI changes

<!-- Only if anything on screen changes. Otherwise write "none". -->

- [ ] Follows [docs/DESIGN.md](../blob/HEAD/docs/DESIGN.md) (checklist in section 8)
- [ ] Shared components used (section 7); a new one is listed there
- [ ] `.claude/scripts/ui-check.sh` and `focus-check.py` are clean
- [ ] Screenshots or device test steps are attached

## Docs

- [ ] `CHANGELOG.md` updated, if the change is visible to users
- [ ] Docs under `docs/` match the code (ADR added if a decision was made)
- [ ] Website: a row in `docs/WEBSITE.md` for new functions, changed operation, error messages and solutions, **or** no page is affected

## Checks

- [ ] CI is green
- [ ] Target branch is `dev`. Only the release merge `dev` → `main` targets `main`, with a merge commit (not squash).
