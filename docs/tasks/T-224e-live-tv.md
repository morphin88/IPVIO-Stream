# T-224e – Live TV on phone and tablet (audit L1, L2, L4, L6-L9, L11, G3 for `LiveTab`)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 4).
Depends on: T-224a (PR #319: `tapOrHold`, `touchTarget`, `isTouch`). Branch `claude/t-224e-live-tv` is based on `claude/t-224a-touch-foundation`.

## Goal

Live TV is fully usable by touch in landscape. Every change is guarded by `isTouch()`; TV and Fire TV keep their code path. D7: one tap still starts a channel.

## Changes

| Finding | Change | File |
|---|---|---|
| L1, G3 | `ChannelLine`: `tapOrHold` opens the channel menu on a long press; touch wording of the empty Favorites / own-list hints and of the "add channels" bar (`DictT224e`) | `LiveTab.kt`, `DictT224e.kt`, `Lang.kt` |
| L2 | `CatRow`: `tapOrHold` runs the same action as the Menu key; the category menus drop "Move with Up/Down" on touch (`LiveTouchLogic.menuIndices`); rows at least 48 real dp (`touchTarget`) | `LiveTab.kt`, `LiveTouchLogic.kt` |
| L4 | Own-list header: name on its own line, the three buttons in a sideways scrolling row (touch) | `LiveTab.kt` |
| L6 | Live search: device keyboard on touch (`LiveTouchLogic.deviceKeyboard`), no TV keyboard | `LiveTab.kt` |
| L7 | `touchScrim` / `touchCard`: scrim tap closes the name dialog and the guide picker; "Close" button in the picker; picker rows at least 48 real dp | `LiveTab.kt`, `EpgPicker.kt` |
| L8 | Back handler of the channel list off on touch (`LiveTouchLogic.backToCategory`) | `LiveTab.kt` |
| L9 | already covered: `LiveCard` long press (T-224a, B-227) | - |
| L11 | `FavReorder.kt` unchanged: its move actions sit in the channel menu, now reachable by long press | - |

Not in this task: L3 (decided D7, one tap starts), L5 and L10 (minor, left open). No protected name changed (no preference key, file name, route, manifest or German key).

## Checks

- Ran: `LiveTouchLogicTest` + `DictT224eTest` 12/12 (kotlinc 2.0.21, JUnit from the Gradle lib folder); syntax read of `LiveTab.kt` and `EpgPicker.kt` with kotlinc (no syntax error; unresolved Android symbols only).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-231.
- Status: done, not device tested (maintainer tests together after T-224i, D3).
