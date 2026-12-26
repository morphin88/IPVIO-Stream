# T-487 Issue forms and issue helper

Maintainer decision, 23 December 2026, after a comparison with the VesperTV repository. A test channel was offered and declined.

- **Goal:** reports arrive with version, device and diagnostics report, and a reporter gets a first useful answer within minutes.
- **Affected files:** `.github/ISSUE_TEMPLATE/*` (new), `.github/workflows/issue-helper.yml` (new), `.github/scripts/*` (new), docs.
  No app code.

## How it works

| Part | What it does |
|---|---|
| Issue forms | Bug report and idea. Version, device and playlist type are required for a bug. Blank issues are off |
| Job `read` | `prepare_issue.py` removes logins from the text, then Claude reads the issue, the guides and the code. Tools: Read, Grep, Glob. Read-only token |
| Job `post` | `post_issue_reply.py` (no AI, no Claude secret) sets labels from a fixed list and posts the checked answer |

- It answers new issues of other people, at most 10 a day. Issues of the maintainers are ignored.
- If details are missing it sets `needs-info`, reads the reporter's next comment, answers once more and removes the label. Two answers at most.
- If the issue shows a playlist login or a portal MAC address, the answer starts with a warning, even when Claude gives no result.
- It never changes code, never closes an issue and never promises a date. VesperTV's automatic code fixes were left out on purpose:
  player changes need a device test.

## Set up (maintainer, once)

1. Run `claude setup-token` on your computer and sign in. The answers then count against your Claude plan.
2. GitHub > Settings > Secrets and variables > Actions > New repository secret: name `CLAUDE_CODE_OAUTH_TOKEN`, value from step 1.
3. After the next release: Actions > Issue helper > Run workflow, enter an issue number, leave "Dry run" on. The answer is in the run summary.

GitHub reads forms and this workflow only from `main`, so both are live after the next release. Without the secret the helper is off.
To stop it: Actions > Issue helper > Disable workflow.

## Acceptance

- New issue > the two forms and the two links are shown; a bug without version or device cannot be sent.
- A dry run on an existing issue shows a sensible answer and posts nothing.
- A new issue of another account gets one answer with labels.

## Risks

- An answer can be wrong. It says so, and it is told to name only settings found in the guides.
- Issue text can try to steer the helper. It has no commands, no web and no write token; the posting script drops foreign links, HTML and pings.
- Usage of the Claude plan: about 35 steps per answer in the trial.

## Test results

- `python3 .github/scripts/test_issue_helper.py`: 18 tests, all passed. Run it by hand after a change of the scripts; CI does not run it.
- `actionlint`: clean. Forms: YAML parsed only; GitHub shows form mistakes only after the merge into `main`.
- Trial with the prompt and the limits of the workflow on the text of two real issues (478, 479), nothing posted: both answers usable.
- Read locks tried: files outside the checkout, `.git` and `/proc` are refused.
- Not run: the workflow on GitHub.

## Status

Done in code. Open: secret, merge, dry run after the next release.
