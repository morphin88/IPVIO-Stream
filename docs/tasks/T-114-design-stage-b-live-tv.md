# T-114 Design stage B, package 1: Live TV

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-1-live-tv` (from `ui/redesign`). Depends on T-112 (`docs/DESIGN.md`) and T-113 (stage A). Approved by the maintainer ("Stage B as a whole approved", plan for this package confirmed).

## Goal
Move the Live TV screen files to the design tokens and shared look of `docs/DESIGN.md` (sections 2 to 4). Look only: no text, logic, focus order, focus requester or key handling changed.

## Affected files
| File | Change |
|---|---|
| `LiveTab.kt` | Category rows: white fill and dark ink on focus (text, icon and count follow), radius `RadiusField`. Channel rows: white fill and dark ink on focus, no shadow, radius `RadiusPanel`, colours animate with `focusTween()`, quality and "+N" marks as outline badges, guide progress as a 3 dp line without track, logo radius `RadiusCard`. Name dialog radius `RadiusPanel`, scrim `DS.Scrim`. Reminder card: glass panel with a hairline instead of the accent frame |
| `ViewLive.kt` | Choice chips: glass with line at rest, white on focus; card preview: `RadiusCard`, 4 dp white frame, token overlays; bar uses `Tok.GlassStrong` |
| `LiveNow.kt` | `LiveBadge` as an outline badge in `DS.LiveRed`; progress as a 3 dp line without track; "Next" cards `RadiusPanel` with a hairline |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-071, user line, status, handoff, lower baseline |

No new `DS` token was needed. None of the files is changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Interpretations (tell the maintainer)
- `ChannelLineContent` now receives the focus colours (class `RowInk`) so the text turns dark on the white row. Before, it did not read the focus at all (T-096 recomposition rule). Now only the row that gains or loses the focus recomposes it, for 160 ms.
- The category row in sort mode ("floating") keeps its accent fill: it is not a focus.
- Progress in the channel row has no track (DESIGN.md 4.2). The row height is fixed, so nothing moves.
- The `bar` field of `RowDims` is no longer used (left in place, not removed).

## Risks
- Visible change in Live TV (approved). Rows are rounder (22 dp).
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Live TV, category list: move Up/Down. The focused row is white with dark text, icon and count; the row of the open category keeps the soft accent fill when not focused. No jump, no shadow.
2. Channel list: the focused channel is a white row with dark title, guide times, progress line, quality mark, star and catch-up icon (all readable). Unfocused rows are a faint surface. Rows have large round corners.
3. Channel row: the quality mark ("HD") and "+N" are outlines, not grey boxes. The progress is a thin line without a bar behind it.
4. Hold Up/Down in the channel list: scrolling stays as smooth as before (B-001 and T-096 unchanged).
5. Channel menu key: add a list, open "New channel list": the name window has 22 dp corners and a thin line; the keyboard still stays closed until the field is chosen.
6. Reminder card (set a reminder for a show, wait for it): glass panel with a thin line, no green frame; "Switch" and "Close" work.
7. Home, Live TV preview panel (Big preview): "LIVE" is a red outline with a red dot; the show progress is a thin line; the two "Next" boxes have round corners and a thin line.
8. Settings > View, live preview: the chips (cards, sidebar, ...) are glass pills; the focused one is white; the chosen one is green with a check. The sample card has small corners and a white frame.

## Test results
- Syntax check of `LiveTab.kt`, `ViewLive.kt`, `LiveNow.kt` with kotlinc 2.0.21 (no Android classes): 25 errors before and 25 after, the same list (all from the missing Compose classpath), no new error.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 325 → 306, raw radii 82 → 74 (baseline lowered).
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing (new B-071 added below, markers checked after).
- `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no German word in added lines.
- Not built, not device tested. No JVM test (look only).
