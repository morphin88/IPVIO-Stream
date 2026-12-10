# T-165 – Live card size on home, colour key popup on tap

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Part 3 (critique/layout of the phone Remote tab) is a separate task and needs approval first.

## Goal
1. Live TV cards in the home rows are as large as the Recently watched card (time not cut off).
2. On the phone page a plain tap on an unassigned colour key opens the "assign now" popup.

## Affected files
- `HomeParts.kt` (`CardRow`): live cards use `g.chan * 1.15f` width and `dpx(128)` height like `LiveRecentRow`. Grid usages unchanged.
- `RemoteLogic.kt` (page script): `fireCol` loads the bindings first if they are not loaded yet; `openSheet` records the time and the backdrop click is ignored for 400 ms, so the click after the tap cannot close the popup (unverified cause: a tap, unlike a hold, is followed by a click that can reach the backdrop).
- No route, api name or storage change.

## Tests
`RemoteLogicTest.page_opens_the_assign_popup_on_a_plain_press_and_ignores_the_tap_that_opened_it`; manual steps in B-177. Not run (no Gradle).
