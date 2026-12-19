# T-224m – Player on phone and tablet: long press in the channel list (V8), guide header (V11)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 10). Follows T-224h
(`docs/tasks/T-224h-player.md`); the maintainer approved the player part in the scope of the audit V1 to V11, so V8 and V11 are covered.
Depends on T-224a (`isTouch`, `touchMin`, `tapOrHold`) and T-224h (`PlayerTouchLogic`, guide close button). Branch
`claude/t-224m-player-v8-v11` from `origin/dev` (all T-224 PRs #318 to #328 and #330 merged).

**Protected area** (`CLAUDE.md` section 5): player. Every change is guarded by `isTouch()` or returns the TV value on TV. `PlayerScreen.kt`
is not changed. No preference key, file name, route, manifest component or German UI key changes. Maintainer review is required.

## Goal

- V8: the long OK / Menu actions of the player channel list are reachable by touch.
- V11: on a phone in landscape the TV guide shows at least five channel rows; title, date, "Now", view and close stay reachable.
- TV and Fire TV unchanged.

## Affected files

| File | Change | Reason |
|---|---|---|
| `PlayerLive.kt` | `PCatRow`, `ChannelRow`, `RecentChannelChip`: `clickable` replaced by `tapOrHold` with the same action as `favKeys` / `menuKeys`; the channel's long action moved into a local `onLong` used by both | V8; `tapOrHold` is a plain `clickable` on TV |
| `PlayerGuide.kt` | touch: no preview (`previewOn` false), dark layer without the picture hole, header height from `guideHeaderDp`, title row at least `touchMin()`, show details only with room, no 400 dp spacer | V11 |
| `PlayerTouchLogic.kt` | `GUIDE_HEADER_TV_DP`, `guideHeaderDp`, `guideShowsDetail` | pure decisions, JVM test |
| `PlayerTouchLogicTest.kt` | four tests | T63 |

## Acceptance criteria

- Touch: long press on a provider group, a channel, a recent chip = the long OK action; tap unchanged (the T-224h V7 `onFocus` on a category tap is kept).
- Touch: guide without picture; at least five rows of the chosen row height where the screen allows; header never below the title row.
- TV: `guideHeaderDp` returns 238, `guideShowsDetail` true, the drawBehind path and the preview are the old code; `tapOrHold` is `clickable`.

## Risks

- The 110 dp of paddings, time row and key hints is an estimate (**unverified**): if it is too small, one row less fits.
- On touch the playing picture is still shrunk to 400 x 225 by `PlayerScreen.kt`, now hidden behind the dark layer (sound continues, as on TV).
- On touch a tap on a guide channel switches at once (no preview step), because there is no preview window.

## Documentation

`docs/BEHAVIOUR-REGISTER.md` B-239, `docs/TESTING.md` T63, `docs/PLAYER.md` (touch section), `CHANGELOG.md`, audit V8 and V11 marked,
`docs/tasks/T-224h-player.md` and `docs/tasks/T-224l-rest.md` updated.

## Test results

- Ran: `PlayerTouchLogicTest` 13/13 (kotlinc 2.0.21, JUnit 4.13.2 from the Gradle lib folder); kotlinc parse of `PlayerGuide.kt` and `PlayerLive.kt`: no syntax error, only unresolved Android / other-file symbols (same kinds as before the change); `behaviour-check.sh`; `ui-check.sh`.
- Not run: Gradle build, unit tests in Gradle, device. Device steps: B-239.

## Status

Done, **not device tested**.
