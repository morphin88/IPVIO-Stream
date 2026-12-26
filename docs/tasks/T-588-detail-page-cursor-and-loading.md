# T-588 Detail page and person page: no lost cursor, no endless "loading info", ratings asked once

Findings S11-06, S11-07, S11-08, S11-09, S11-16, S11-17, S11-18, S11-22 (`docs/audit/stage-11-detail-metadata.md`).

## Goal
The cursor stays on the page, the loading text ends, and nothing is asked or read twice. Look, texts and keys stay as they are.

## Findings, checked in the code
"Reproduced" = seen with the old code in the picture tool (real page, remote keys, local server instead of TMDB and MDBList).

| ID | Holds? | Result |
|---|---|---|
| S11-06 "loading info" stays after a quick change of season and back | yes, reproduced | fixed |
| S11-07 "Jump to episode" with a number that does not exist loses the cursor | yes, reproduced: it fell into the sidebar | fixed, with one more fault (Change 2) |
| S11-08 person page without the cursor | yes, reproduced: it was in the sidebar | fixed |
| S11-09 MDBList asked twice for one title | yes, reproduced: first with the TMDB ID, then with the IMDb ID | fixed |
| S11-16 loop every 250 ms without a trailer | yes, from the code | fixed |
| S11-17 way out after Back from a person or similar title | yes. Reproduced: after 5 s the cursor went to "Play" although the user had moved it. The failed request: from the code only | fixed |
| S11-18 cursor lost when the TMDB seasons arrive | yes, reproduced; the key proposed by the audit is not enough | fixed in another way (Change 6) |
| S11-22 downloads read with every drawing of the page | yes, from the code | fixed, still on the main thread (Change 7) |

## Change
1. **Season info (S11-06).** Every new run sets the loading state for the season it shows, also when nothing has to be loaded. No `finally`:
   a run that was left ends later than the new one starts and would switch off its text.
2. **Jump to episode (S11-07).** The button gets the cursor back. The first request into the episodes area is led to the season button, so
   an empty "Done" and Back also ended there, although B-474 says "returns to the button". All three ways now end on the button.
3. **Person page (S11-08).** The open tab gets the cursor when loading takes longer than 0.4 s, when there is no title of the playlist and
   when TMDB does not answer. When the first title arrives it takes the cursor as before, unless a key was pressed since.
   A stored person opens on the first title without the tab lighting up.
4. **Ratings (S11-09).** MDBList is asked when the IMDb ID is known, otherwise after the details have ended.
5. **Trailer loop (S11-16).** Runs only while a trailer can start by itself.
6. **Back and sections (S11-17, S11-18).** Only a card that really took the cursor ends the search; after 5 s "Play" gets it only when the
   cursor is not on the page. When new sections arrive, the section with the focused episode opens and the episode keeps the cursor.
   The audit's proposal (episode number as key) would keep the row only if the section that opens contains it, and the list then scrolls to its top.
7. **Downloads (S11-22).** Read once per title and after each change of the downloads. Not in the background: until the answer is there, "Play"
   would start the stream instead of the file, and without a connection it would fail.

## Affected files
`DetailScreen.kt`, `CastUi.kt`, new `DetailLoadLogic.kt`, new `DetailLoadLogicTest.kt`; new tool file `docs/redesign/tools/DetailFocusTest.kt.txt`.

## Risks
- Ratings of MDBList appear after the details instead of before them. If TMDB cannot be reached, they wait for its timeout.
- Person page: a cursor that the user moved into the sidebar in the first 0.4 s comes back to the page. Before, it came back when the titles arrived.
- After 5 s "Play" can still take the cursor from the sidebar, as before: the page cannot tell if the user put it there.

## Open pull requests
- #508 changes `DetailScreen.kt` in other places: its part for this file still applies without a conflict (`git apply --check`). It reads the
  downloaded file when a language button is pressed; that stays right.
- #506 does not touch these files.

## Seen on the way, not changed
- `docs/redesign/tools/DetailShotTest.kt.txt` fails since T-587: it reads `provMem`, `seasons` and the cast as the old map types. With `LruCache`
  in these three places it works (done in the throwaway copy only).

## Test results
- `DetailFocusTest` (14 cases, real pages with remote keys): old code S11-06 to S11-09, S11-17 (jump to "Play") and S11-18 reproduced; new code
  all as described in B-868. Run by hand in a throwaway copy, it needs Robolectric.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session, on 575b52a: 4,306 tests (4 new), 0 failed, 2 skipped; debug build ok.
- Pictures before and after, compared pixel by pixel: movie page and series page at rest, along the buttons, menu, episodes, jump field, cast and
  similar titles (22): identical. The person page with the cursor on the tab was only looked at. The cinema view was not drawn.
- behaviour-check: 2,045 markers, 1 missing: the changed marker of B-207 (below). protected-check, ui-check, focus-check, untranslated-check and
  english-check clean.
- Not run: device, phone and tablet, cinema view, a request for the cursor that fails after Back (S11-17), the trailer that starts by itself, a real download.
  The effect of S11-16 and S11-22 is not measured.

## Texts for the shared files

### CHANGELOG.md
- Series page: "loading info" no longer stays when you change the season and go straight back. After "Jump to episode" the cursor returns to the button, also after a number that does not exist. When the sections of a long season change while an episode has the cursor, it stays on that episode (T-588, B-868). Not device tested.
- Person page: the cursor is on the open tab while the page loads and when none of the titles is in your playlist; before, it was in the menu. It no longer jumps to the first title after you moved on (T-588, B-868). Not device tested.
- Detail page: after Back from a person or a similar title the cursor no longer jumps to "Play" when you have moved it. Extra ratings from MDBList are asked once per title instead of twice. Less work while the page is open without a trailer; the effect is not measured (T-588, B-868). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-868 Detail page and person page keep the cursor and end their loading (T-588)

- Expected: 1. Season info: "loading info" shows only while the shown season loads. 2. "Jump to episode": after "Done" with an empty field or a number that does not exist, and after Back, the cursor is on the button. 3. Person page: a stored person opens on the first title; when loading takes longer than 0.4 s, and without a title of the playlist or an answer, the open tab has the cursor; the first title takes it only if no key was pressed since. 4. Back from a person or similar title: the cursor is on that card; if the card is gone, on "Play" after 5 s, but not when the cursor is already on the page. 5. Long season: when the TMDB seasons arrive while an episode has the cursor, its section opens and the cursor stays on it. 6. MDBList is asked once per title. 7. A downloaded movie plays from the device, also right after the download has ended.
- Marker: `epLoading = load` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `jumpButton.requestFocus() && jumpButton.requestFocus()` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (keepEp >= 0) { anchor = keepEp; targetIdx[0] = keepEp; refocusEp = true; focusTick++ }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (openNow && !pageCursor[0]) runCatching { playFocus.requestFocus() }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `remember(item, DownloadStore.version) { DownloadStore.localUrlFor(ctx, item) }` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `if (!DetailLoadLogic.askRatings(imdb, tmdb, detailsDone)) return emptyList()` in `app/src/main/java/com/ipvio/stream/DetailScreen.kt`
- Marker: `DetailLoadLogic.firstTitleTakesCursor(tabPlaced[0], Calm.keyCount)` in `app/src/main/java/com/ipvio/stream/CastUi.kt`
- Test steps (**not device tested**, Fire TV first, TMDB key): 1. Series with two seasons, first opening: on an episode press Right and at once Left: the episode count shows, not "loading info". 2. "Jump to episode": 999, Done; then an empty Done; then Back: each time the cursor is on the button. 3. Search for a person without a title in the playlist: cursor on "Filmography", Down goes on. 4. Cast member of a movie: cursor on the first title; Back: on that person. 5. Back from a person, move the cursor at once and wait 6 seconds: it stays. 6. One Piece or another season with more than 60 episodes, new to the app, back from the player: the cursor stays on the episode. 7. With an MDBList key: ratings on a title opened for the first time. 8. Download a movie, wait on its page until it has ended, switch off the connection, Play. 9. A trailer still starts by itself after about 3 to 5 seconds without a key and stops on a key press before it shows.
- Status: JVM `DetailLoadLogicTest`; 1 to 6 checked with the real pages in the picture tool (`DetailFocusTest`); **not device tested**.

Older entry, changed marker, in B-207: the marker `val mdbChips = MdbListLogic.chips(rememberMdbRatings(meta, enabled = showActions && item.kind != Kind.LIVE))` becomes `val mdbChips = MdbListLogic.chips(rememberMdbRatings(meta, metaDone, enabled = showActions && item.kind != Kind.LIVE))`, same file.

### docs/TESTING.md
| T468 | Cursor and loading of the detail page and the person page (T-588): `DetailLoadLogicTest` (season to load, one request for ratings, first title of a person, new sections). `docs/redesign/tools/DetailFocusTest.kt.txt` runs the real pages with remote keys and a local server and prints where the cursor is (run by hand with `shots.sh`). Device steps: B-868 | JVM test in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-588 (B-868, TESTING T468): cursor on the person page, after "Jump to episode", after Back and with new sections; "loading info" ends; MDBList asked once; less repeated work on the open page. Open: every device step of B-868, the effect is not measured.

## Status
Done in code, not device tested.
