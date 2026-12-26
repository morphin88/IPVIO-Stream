# T-591 Phone pages: the right playlist, one code check, a server that stays up; VPN button without a crash

Findings S15-01, S15-02, S15-04, S15-07, S15-09, S15-16 and S15-17 (`docs/audit/stage-15-remote-updater-vpn.md`).

## Goal
"Delete" on the phone removes the playlist the phone asked about, never another one. Routes, parameters, texts and the rules of the access code stay
as they are.

## Findings, checked in the code
| ID | Holds? | Result |
|---|---|---|
| S15-01 the phone deletes the wrong playlist | yes, shown with the real `RemoteMore` and `PlaylistStore` (see Test results) | fixed for delete, main list, rename, login and the page "Edit with phone" |
| S15-02 crash on "Connect VPN" | yes in the code; devices without the window are **unverified** | fixed |
| S15-09 a thread per connection, the loop ends | yes | fixed |
| S15-04 moving a category in database mode | yes | fixed |
| S15-07 one opening uses up several attempts | yes, shown in Chromium | fixed in the page |
| S15-16 the star can show the opposite | yes | fixed |
| S15-17 the QR card closes by itself | yes | fixed |

## Change
1. **Playlist numbers (S15-01).** `pls` and the edit page hand out a number per address instead of the place in the list. It stays while the app runs
   and is never given to another playlist. The parameter `i` and its type are the same. The audit proposed to remember the list sent last; that still
   mixes up playlists when a second phone or a load on its way gets a newer list than the page shows. The place is looked up on the main thread, when
   the change is made. A playlist that is gone gives the existing error answer. A playlist whose address the phone changes keeps its number.
2. **VPN (S15-02).** An exception while Android's permission window is opened shows the existing text for a refused permission.
3. **Server (S15-09).** At most 32 connections at a time, more are closed at once. A thread that cannot be started closes only its connection. After a
   failed `accept` the loop goes on; after 60 in a row (about 30 s) the server ends, and the next opening of the QR card starts a new one.
4. **Categories (S15-04).** In database mode a category is moved inside the list the phone was shown. If the database cannot be read, the phone gets
   the error answer and no order is stored.
5. **Code (S15-07).** One request checks a code, the others wait. A refused code is not sent again and leaves the address of the page. After the page
   was in the background the code is checked by one request again.
6. **Star (S15-16)** answers with the state after the change. **QR card (S15-17):** `quick` no longer closes it.

## Affected files
`RemoteMore.kt`, `RemoteHub.kt`, `RemoteLogic.kt`, `PhoneEdit.kt`, `PhoneImport.kt`, `VpnSettings.kt`. New: `PlaylistNumberLogic.kt`, `PhoneServerLogic.kt`,
`PlaylistNumberLogicTest.kt`, `PhoneServerLogicTest.kt`, `RemotePageCodeTest.kt`. `CatOrder.kt` and `CatOrderLogic.kt` did not need a change.

## Risks
- After the page is opened, the first request runs alone; the card for typing on the TV can come up to 2 s later than before.
- A device in the home network can hold all 32 places with idle connections (15 s each); the phone then gets no answer for that time. Before, the
  number of threads was open.

## Not done
- S15-08 (one counter for all devices) is a proposal: not changed.
- S15-05 (content types and address saved together) is in the same function of `PhoneEdit.kt`, not part of this task.
- The edit window on the TV is still opened by position (`SettingsHub.kt`), noted in stages 14 and 15.

## Pull request 381
It still applies in part, but not as it is: GitHub reports a conflict with `dev`, and it changes the same lines of `PhoneImport.start` as this task.
- Replaced by this task: its limit of 6 connections. A browser alone opens up to six, some of them idle. Its loop still ends after one failed `accept` and
  does not catch a failed thread start.
- Still open and not touched here: six digits, a new code per start, refusing requests from other sites, refusing incomplete small forms, locked `start`,
  `stop` and `codeOk`. S15-08 stays open with it too.

## Test results
- `testDebugUnitTest`: 4,334 tests, 0 failed, 2 skipped, 15 of them new. `assembleDebug`: successful.
- S15-01, temporary Robolectric test with the real `RemoteMore` and `PlaylistStore` (not kept, Robolectric is no dependency of the project): playlists A to E,
  `pls` once, then "Delete" on A and B. Before: A and C deleted, a rename meant for B hit D. After: A and B deleted, the rename of B is refused.
  The kept `PlaylistNumberLogicTest` covers the same case.
- S15-07, the page in Chromium against a stand-in server with the rules of `codeOk`, on all three tabs. Attempts used by opening an old tab: before 4, 4
  and 2, after 1 each. With a reload in addition: before 5, 5 and 4 (locked at 5), after 1 each. A typing error costs one attempt. No script error.
- `behaviour-check` 2,051 markers, 0 missing; `protected-check` no change; `ui-check` 0 over baseline; `focus-check` 0; `untranslated-check` 0; `english-check`
  one line, the existing translation key in `VpnSettings.kt`.
- No pictures: only the action of a button changed in the two files with composables, not what is drawn.
- Not proven: anything on a device or with a real phone; whether a TV without the VPN window exists; S15-04 with a real database (only the order logic is
  tested); S15-16 and the end of the server in `RemoteHub` (read in the code, no test).

## Status
Done in code, device test open.

## Texts for the shared files

### CHANGELOG.md
- Phone page (T-591, B-871): "Delete", "Make main list", "Rename" and "Change login" always act on the playlist shown on the phone. Before, a second deletion right after the first one, or a page opened before a deletion on the TV, could delete another playlist. The page "Edit with phone" had the same fault. Not device tested.
- VPN (T-591, B-871): "Connect VPN" no longer closes the app on a device without Android's VPN permission window. Not device tested.
- Phone page (T-591, B-871): an old tab or a typing error costs one of the five attempts for the code, not up to four, and a reload no longer locks the page. Not device tested.
- Phone page (T-591, B-871): with a large playlist, moving a movie or series category works for every category and no longer sends the others to the end. Not device tested.
- Phone server (T-591, B-871): too many connections or a failed one no longer end the server or the app; the QR card stays open while a second phone scans it; the star of a channel always shows the real state. Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-871 Phone pages: the right playlist, one attempt per code, server stays up; "Connect VPN" without a crash (T-591)

- Expected (playlists): every button of a playlist on the phone page and "Edit with phone" act on the playlist shown there, also when others were deleted or added since the page was loaded. When that playlist is gone, the phone shows an error and nothing changes.
- Expected (code): one opening of the page with a wrong code costs one attempt; the code is taken out of the address, so a reload asks for it without a further attempt. The rules of the TV are unchanged (five attempts, one minute).
- Expected (server): at most 32 connections at a time. A failed connection ends neither the server nor the app.
- Expected (categories): with a large playlist (database mode) moving a movie or series category on the phone changes only its own place.
- Expected (QR card): it closes when a phone opens the page or uses it, not by the requests an open page sends by itself. The star of a channel shows the state on the TV.
- Expected (VPN): "Connect VPN" on a device without Android's permission window shows that the permission was not granted.
- Marker: `PlaylistNumberLogic.shared.find(q["i"]?.toIntOrNull()` in `app/src/main/java/com/ipvio/stream/RemoteMore.kt`
- Marker: `if (inDatabase(a)) dbCats(a, c)?.map { it.first.name } ?: return null else providerNames(a)` in `app/src/main/java/com/ipvio/stream/RemoteMore.kt`
- Marker: `PlaylistNumberLogic.shared.find(s.index` in `app/src/main/java/com/ipvio/stream/PhoneEdit.kt`
- Marker: `PhoneServerLogic(accept = { ss.accept() }` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Marker: `if(chk)return chk.then(go);` in `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`
- Marker: `if (RemoteLogic.closesCard(name))` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`
- Marker: `a device without Android's VPN window must not close the app` in `app/src/main/java/com/ipvio/stream/VpnSettings.kt`
- Test steps (**not device tested**, Fire TV first; use playlists you can add again): 1. Four playlists. Phone page, Setup, Playlists: "Delete" on the first, confirm, at once "Delete" on the second, confirm. Exactly these two are gone. 2. Leave the page open, delete a playlist on the TV, then rename another one on the phone: the right one has the new name. 3. Change the login of a playlist on the phone, then rename it without leaving the page. 4. Close the app and open it again, reload the old tab on the phone: the code is asked for once, the new code works. 5. Open the QR card with the Remote tab open on a first phone and wait a minute: the card stays. 6. Large playlist: move a movie category up on the phone, compare with the TV. 7. Tap the star of a channel several times: it matches the TV. 8. "Connect VPN" with a stored file: Android's window comes as before.
- Status: JVM tests, the phone page tried in Chromium against a stand-in server; **not device tested**.

### docs/TESTING.md
| T471 | Phone pages and server (T-591): `PlaylistNumberLogicTest` (two deletions from one page, page older than a deletion elsewhere, unknown and old numbers, changed address), `PhoneServerLogicTest` (failed accept, failed thread start, limit of connections, giving up, the real server after 40 idle connections), `RemotePageCodeTest` (one request checks the code, calls that close the QR card, moving inside a part of the categories). Device steps: B-871 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-591 phone pages, phone server, "Connect VPN" (B-871, TESTING T471): done in code. Open: device test, first two deletions in a row on the phone. Pull request 381 needs a new version: its connection limit is replaced, the six digits and the refusal of other sites are still open. S15-08 waits for a decision.
