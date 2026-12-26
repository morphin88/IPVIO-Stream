# T-619: delete a playlist on the "Edit with phone" page

Status: done, not device tested.

Goal: the maintainer saw that the phone page to edit playlists (`/edit`, TV: "Edit with phone") only offers changes, no delete. A playlist can now be deleted there, after a confirmation.

What existed before: delete was only on the phone remote page (Setup, Playlists, "Delete", route `pldel`, B-871) and in the edit window on the TV. The `/edit` page had no delete.

Files: `PhoneEditLogic.kt`, `PhoneEdit.kt`, `PhoneImport.kt`, `PhoneEditLogicTest.kt`.

Acceptance criteria:

- Every playlist on `/edit` has "Delete playlist"; nothing is deleted before "Delete" on the question page.
- Same delete path as the TV (`PlaylistStore.removeAsync`), so the same data cleanup.
- Same access code rules as the other steps of the page.
- Existing routes and parameters unchanged.

## Decisions

- New route `POST /edit/delete` (fields `code`, `i`, `confirm`). `protected-check.sh` lists it as added. It checks the code with the same `codeOk` as `/edit` and `/edit/save`, so wrong codes count towards the same lock.
- The question is a page of its own, not a script dialog: it works without JavaScript and is covered by JVM tests.
- The delete button is a form of its own, so Enter in a text field still saves.
- The question page shows name and host only, no user name or password.
- The playlist is found by its number (T-591), not by its place in the list.

## Risks

- Deleting the last playlist from this page behaves like "Delete" on the phone remote page: the TV does not open "Add playlist" by itself, as its own edit window does. Not device tested.

## Test results

`testDebugUnitTest` and `assembleDebug` successful: 598 classes, 4525 tests, 0 failures, 2 skipped (`PhoneEditLogicTest`: 18 tests, 0 failures). behaviour-check (2164 markers, 0 missing), ui-check, focus-check, untranslated-check: no finding. protected-check and english-check against `origin/claude/amazing-hamilton-vmsji1`: only the new route `POST /edit/delete` is listed, no German word. No device test; the pages were not tried in a phone browser.

## CHANGELOG

- "Edit with phone": a playlist can now be deleted on the phone page, after a confirmation.

## Behaviour register

### B-900 A playlist can be deleted on the "Edit with phone" page (T-619)

- Expected: every playlist on the page has "Delete playlist". It first shows a question with name and host; "Cancel" returns to the list, "Delete" removes exactly this playlist, the same way as "Delete" in the edit window of the TV. A playlist that is gone meanwhile gives an error and nothing changes.
- Marker: `"POST /edit/delete" ->` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `if (i >= 0) PlaylistStore.removeAsync(ctx, i)` in `app/src/main/java/com/ipvio/stream/PhoneEdit.kt`
- Test steps: see B-900 to B-902 under "Manual test steps" of this task (**not device tested**).
- Status: JVM `PhoneEditLogicTest`; **not device tested**.

### B-901 Deleting on the phone page needs the question to be answered (T-619)

- Expected: only a request with `confirm=1`, which the question page sends, deletes.
- Marker: `if (field(body, "confirm") == "1") DeleteStep.Delete(index)` in `app/src/main/java/com/ipvio/stream/PhoneEditLogic.kt`
- Status: JVM `PhoneEditLogicTest`; **not device tested**.

### B-902 Deleting on the phone page needs the code (T-619)

- Expected: a missing or wrong code deletes nothing and counts towards the lock, like the other steps of the page. The question page shows no login data.
- Marker: `T-619: delete a playlist on the same page: same code rules` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Status: the code check is the existing one and not covered by a new test; **not device tested**.

## Website

A guide that describes "Edit with phone" (changing playlists from the phone) should mention that a playlist can be deleted there too. Changed operation, new button "Delete playlist".

## Manual test steps

Use playlists you can add again.

1. Settings, Playlists, "Edit with phone". On the phone enter the code: every playlist has "Save" and "Delete playlist".
2. "Delete playlist" on one that is not the main list: the question shows its name and host. "Cancel": the list is unchanged.
3. Again, then "Delete": the TV no longer shows this playlist, the others are unchanged.
4. Delete the main list: the TV loads the next playlist and shows none of the deleted titles.
5. Leave the page open, delete a playlist on the TV, then press "Delete playlist" for it on the phone: error message, nothing else changes.
6. Restart the app: the deleted playlists do not come back.
