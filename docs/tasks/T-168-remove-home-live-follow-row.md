# T-168 – Remove the Customize home live preview; picked-up row stays in view

Status: **IMPLEMENTED (9 Dec 2026), not compiled, not device tested.** Requested by the maintainer.

## Change
- Removes the feature of T-164 (approved by the maintainer): `HomeLive.kt`, the button and hint in `HomeLayoutPage`, the hook in `MainActivity.kt`, register entry B-162. `AppNav.homeScrollKey` stays (the View live bar uses it). The text "Live-Vorschau starten" stays in the dictionaries (used elsewhere).
- `BlockRow` (shared by Customize home, Boomer mode and the Menu editor): while a row is picked up, a `BringIntoViewRequester` scrolls the page after each move, so the row cannot leave the screen.

## Risks (unverified)
- The scroll runs one frame after the move; on a slow device the row may jump once. Needs a device check.

## Tests
No pure logic; manual steps in B-160.
