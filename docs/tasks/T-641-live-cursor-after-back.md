# T-641: Live TV has a cursor after Back from the player

## Goal

Back from a live channel opens Live TV on the category used last and puts the cursor on the channel. When the shown page had no row for the
channel, nothing had the cursor; the next arrow key then started at the top of the category column. Reproduced on `dev` (3bde3dcb) with a
channel opened from the start page while Live TV remembered "Home", "Search channels" or the category News.

## Cause

`LiveTab` looks for the channel in the list of the shown category. "Home" and "Search channels" have no list at that moment, other
categories may not contain the channel. The step ended there without asking for the focus anywhere.

## Changes

- `LiveListLogic.kt` (`LiveRestore.fallback`): decides where the cursor goes when there is no row: first card, shown category, or nowhere.
- `LiveTab.kt`: one step after the existing one, 0.3 seconds later, so that a list from the background can still come first.
- `LiveListLogicTest.kt`: three tests.

## Not changed

Which category is shown after Back, the way back to a channel that has a row (T-568), stored keys, touch.

## Acceptance criteria

- [x] Live TV > Home: the cursor is on the first card
- [x] "Search channels" and a category without the channel: the cursor is on that entry, Down goes to the next one
- [x] A category with the channel: the cursor is on the channel, as before
- [x] After a key press nothing moves the cursor
- [ ] Device check (B-966)

## Risks

- A key pressed within the first 0.3 seconds still starts at the top of the column, as before.
- A remembered category that no longer exists still has no cursor until a key is pressed. Not part of this task.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-966), `docs/TESTING.md` (T516).

## Test results

- JVM tests: 4,772, 0 failed. Debug build ok. Lint: the 17 existing errors, 448 warnings.
- Emulator (Android TV, mock provider, 232 channels): the three cases before and after, a channel in its category, a key right after Back.
- Not tested on a device.

## Status

Implemented; waits for review.
