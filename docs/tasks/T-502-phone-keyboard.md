# T-502: Phone as keyboard for input fields on the TV (feedback round 3, H13)

Status: built, checked with tests and pictures, **not device tested**. The extension of the phone remote was ordered by the maintainer.

## Goal

While an input field is selected on the TV, the connected phone page offers a text field for it. Text appears on the TV at once; "Done" takes it over.

## Affected files

- `PhoneKeyboardLogic.kt` (new: registry of the fields, cleaning, answers), `PhoneKeyboardLogicTest.kt`
- `Ui.kt` (`Field` registers itself; hint), call sites of `Field` with search texts, names and numbers (`phone =`)
- `RemoteHub.kt` (`input`, `type`), `PhoneImport.kt` (new route `POST /api/type`), `RemoteLogic.kt` (card on the phone page)
- `KeyPad.kt` (no phone typing during PIN entry), `SearchScreen.kt` (hint under the search field)
- `DictT502.kt`, `Lang.kt`; SECURITY.md, PHONE.md, HOW-TO.md, FAQ.md, CHANGELOG, register B-760

## Acceptance criteria

See register B-760. Existing routes and parameters are unchanged.

## Risks

- `Field` now holds the cursor position itself (same rule as the text field did internally), so text from the phone leaves the cursor at the end.
- Plain HTTP in the home network: typed passwords and keys can be read there (SECURITY.md item 19).
- A field is private unless its call site marks it as shared: a new field never leaks its content by default.

## Known limits

- The keyboard of the TV system (Gboard and the like): not tried on a device; typing from the phone while it is open is unverified.
- Live TV search with the app's keyboard has no hint of its own (no room); the card on the phone appears there anyway.
- The hint inside a field needs a field at least 560 dp wide.
- PIN entry is blocked by design.

## Test results

- `testDebugUnitTest` passed (`PhoneKeyboardLogicTest`: 15 tests, among them the real local server: wrong code, lock, stale id, too long, broken input, umlauts and emoji).
- behaviour-check, ui-check, focus-check, untranslated-check without findings; protected-check against `origin/redesign` reports only the added route.
- Chromium against the real server code: card on the search and remote tab, typing, Done, private field starts empty and keeps its value on Done, card goes away with the field.
- Pictures (Roborazzi): hint in a wide field and under the search field.

## Device test steps (TV or Fire TV and a phone)

1. Open "Phone search" on the TV, scan the code. Open the search: the phone shows the card "Type with your phone". Type: the hits change while typing. Dictate with the phone keyboard.
2. Move on the TV keyboard keys: the card stays. Move the cursor to the sidebar on another page: it goes away.
3. Settings > Playlists > Edit: on "Name" the phone shows the name; on the server or password field it starts empty. Type and press Done; save and check the values. Done without typing changes nothing.
4. Series page, "Jump to episode": only digits arrive, Done jumps.
5. A parental PIN entry: no card.
6. With "device keyboard" switched on: open a field on the TV, type on the phone, then continue with the remote. The cursor is at the end and the remote still works.
7. Without a phone connected: the hint shows in the empty playlist fields and under the search field, not on a phone or tablet.
