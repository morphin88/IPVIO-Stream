# Contributing to IPVIO Stream

Everything in the repository is in English: code, comments, commit messages, pull request and issue text. The full working rules are in [CLAUDE.md](CLAUDE.md); this page is the short version.

## Branches

- Start feature and fix branches from `dev`; open pull requests into `dev`.
- `main` is for releases only. It changes through a merge commit from `dev` ("Create a merge commit", not squash).
- No force pushes to `main` or `dev`.
- Only `main`, `dev` and `gh-pages` are permanent. Delete every other branch, on GitHub and locally, as soon as its work is finished (CLAUDE.md section 16).

## One task, one problem

Keep a change small. Ask first before you remove a feature, change storage formats, add or upgrade a dependency, or touch the player or playlist core (CLAUDE.md sections 5 and 6).

## Tests

A change in `app/src/main` comes with a test in `app/src/test/java/com/ipvio/stream/`. Put logic that can run without Android into `*Logic.kt` files. If something can only be tested on a device, say why and list the steps in the pull request. Run `./gradlew testDebugUnitTest`.

## Design standard

**[docs/DESIGN.md](docs/DESIGN.md) is binding for everything on screen.** Every new or changed element has to fit it:

- use the shared component listed in section 7 ("Which component for what"),
- go through the checklist in section 8 ("Adding a new element"),
- run `.claude/scripts/ui-check.sh`, `.claude/scripts/focus-check.py` and `.claude/scripts/untranslated-check.py`.

CI runs these three scripts on every pull request into `dev` or `main` and **blocks** the merge when one fails:

| Failing check | What to do |
|---|---|
| `ui-check.sh` (new hard-coded colour or corner radius) | use the shared component or a token; never raise the baseline |
| `focus-check.py` (focus rule that never runs, zoom before the focus node) | follow section 3 of the design document |
| `untranslated-check.py` (German text without an English column) | add the row to a `Dict*.kt` file |

They do not catch everything, so the checklist still applies.

If your idea does not fit the design, open an issue and ask before building it.
