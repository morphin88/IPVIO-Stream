# T-224f – Movies and series lists on phone and tablet (audit M1, M2, M3, M5, M6, M8)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 9).
Depends on: T-224a (PR #319: `tapOrHold`, `touchTarget`, `touchHeight`, `isTouch`). Branch `claude/t-224f-lists` is based on `claude/t-224e-live-tv` (PR #322).

## Goal

A large list scrolls to the end by touch and every card loads; the list screens have no key-only function left. Every change is guarded by `isTouch()`; TV and Fire TV keep their code path.

## Changes

| Finding | Change | File |
|---|---|---|
| M1 | Database pages and Stalker "load more" follow the visible range on touch (`BrowseDbLogic.readRange`, `nearEnd`, `pagesFor` with `lastFocus`; `BrowsePaged.want(focus, lastVisible)`); TV: the focused card, as before | `BrowseScreen.kt`, `BrowseDbLogic.kt`, `BrowseDb.kt` |
| M2 | Cinema hint pill is a button on touch and opens the detail of the shown title; touch wording (`DictT224f`) | `BrowseScreen.kt`, `BrowseTouchLogic.kt`, `DictT224f.kt`, `Lang.kt` |
| M3 | Year popup: newest-years grid high enough for two rows, popup capped and scrolling, chips 48 real dp (`BrowseTouchLogic.yearGridHeightDp`) | `BrowseScreen.kt`, `BrowseTouchLogic.kt` |
| M5 | Back leaves at once on touch in the title list and in the category list (`BrowseTouchLogic.backFocusesFilter`) | `BrowseScreen.kt`, `CategoriesScreen.kt` |
| M6 | `CatListRow`: `tapOrHold` runs the Menu-key action; the menu drops "Move with Up/Down" on touch (`LiveTouchLogic.menuIndices`); rows at least 48 real dp; touch wording of the header hint | `CategoriesScreen.kt`, `DictT224f.kt` |
| M8 | Pill row scrolls sideways on touch | `CategoriesScreen.kt` |

Not in this task: M4 and M13 (control sizes, done by T-224a), M7 (accepted), M9 and later (detail, search). No protected name changed (no preference key, file name, route, manifest or German key).

## Checks

- Ran: `BrowseTouchLogicTest` (9) + `DictT224fTest` (7) + `LiveTouchLogicTest` (5), 21/21 with kotlinc 2.0.21 and JUnit from the Gradle lib folder. The paging functions were compiled from the real text of `BrowseDbLogic.kt` in a scratch file (the full file needs Android classes); `BrowseDbLogicTest` itself was not run here. Syntax read of `BrowseScreen.kt`, `CategoriesScreen.kt`, `BrowseDb.kt` with kotlinc: no syntax error (unresolved Android symbols only).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-232.
- Status: done, not device tested (maintainer tests together after T-224i, D3).
