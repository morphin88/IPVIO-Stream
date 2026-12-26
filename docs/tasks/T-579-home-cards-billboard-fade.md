# T-579 Home cards and billboard: favorites per row, no frozen fade, programme up to date

Findings S9-06, S9-08, S9-09, S9-16 (`docs/audit/stage-9-home.md`).

## Goal
The same screens with less work and without three faults. Look, texts, keys and focus path stay.

## Checked first

| Finding | Result | Change |
|---|---|---|
| S9-06 Favorites builds all channel cards at once | Right, seen on the real screen: 40 favorites, 40 cards built | One list entry per row (`channelDetailItems`). With 40 favorites 15 to 21 cards are built. "Move to top" from a far row scrolls to the new row first, because its card is not built before |
| S9-08 frozen mix of two pictures | Right, reproduced in a test with the old code | The fade runs in a job of `BakedDeck`, which ends with the page. The next title no longer stops it. This also covers the big picture at the top of Home, which uses the same class |
| S9-09 programme read once per card | Right | The cards of Home and Favorites and the live billboard use `liveShows` and `LiveClock` of T-568, with one clock for the page. Under a detail page the clock stands still and catches up on the return |
| S9-16 no guard around the baked picture | Right that there is none. That it ends the app is **unverified** | Without memory: the baked pictures in the cache are given back and none is shown, as when a picture cannot be loaded. For the billboard and for the big picture |

## Affected files
- `app/src/main/java/com/ipvio/stream/HomeParts.kt`, `HomeScreen.kt`, `Billboard.kt`, `BillboardBake.kt`, `BillboardBakeLogic.kt`, `BillboardBackdropBaked.kt`
- new: `FavRowsLogic.kt`, tests `BakedDeckTest.kt`, `FavRowsLogicTest.kt`

## Acceptance criteria
- Favorites: the same pictures and the same cursor path as before; only the rows near the screen are built.
- A fade that has begun reaches its end, whatever is chosen meanwhile.
- The running show on a card changes within a minute after the old one ended; an empty card fills when the guide arrives.

## Risks
- When a show ends, the cards on screen may ask the provider together if their programme does not come from a guide file (at most 6 requests at once, as in Live TV).
- "Move to top" from a far row: the page jumps to the top instead of sliding there.
- While a new picture is ready before the running fade has ended, the fade starts again from the last picture, as before.

## Not done here
- Favorite movies and series are lists of rows already (`cardGridItems`). "Move to top" from a far row there probably leaves the cursor on the old place, for the reason solved here for channels. From the code, **not reproduced**.
- `docs/redesign/tools/AppShotTest.kt.txt` no longer runs: it takes `MetaRepo.provMem` for a map, and it is an `LruCache` now. Corrected in a throwaway copy only.
## Test results
- `testDebugUnitTest assembleDebug` in the cloud session: 4,219 tests (10 new), 0 failed, 2 skipped; debug APK built.
- `BakedDeckTest` with the old `show()`: 2 of 6 failed (the frozen mix, the jump to the end). With the new code all pass.
- `behaviour-check.sh` 2003 markers, 0 missing; `protected-check.sh origin/dev`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`, `english-check.sh` clean.
- **Real app under Robolectric** (throwaway test on `docs/redesign/tools/shots.sh`, demo mode, 40 favorite channels and an invented programme), the same steps on the old and the new code:

  | Step | Old | New |
  |---|---|---|
  | Favorites: cursor through the page, into the menu bar and back | works | the same card at every step |
  | Channel cards built | 40 | 10 to 21 |
  | "Move to top" from the fifth row | cursor on the moved card | the same |
  | "Move down" on the first card; "Remove from favorites" on the last | cursor on the moved card; on the card before | the same |
  | A show ends while the cursor rests (Home, Favorites) | cards keep the old show | next show, new times |
  | The guide arrives while the cursor rests (Home) | card and billboard stay empty | filled |

- **Pictures** old and new of Home and Favorites (TV): at rest only the progress lines, the programme times and the repairs above differ. Three pictures of Home were taken in the middle of a fade or of scrolling and differ in its progress.
- **Not proven:** a device; phone and tablet; the clock under a detail page; the out-of-memory case with a real bitmap (only the rule is tested); a provider that answers over the network; any time or memory gain.

## Status
Done in code, not device tested.

## Texts for the shared files

### CHANGELOG.md
- Fixed: the channel cards on Home and in Favorites and the big preview of a channel move on to the next show when one ends, and fill as soon as the TV guide is loaded (T-579, B-859). Not device tested.
- Fixed: moving on quickly while the big preview fades from one picture to the next no longer leaves a mix of two pictures on the screen (T-579, B-859). Not device tested.
- Speed: Favorites builds only the channel cards near the screen instead of all of them at once (T-579, B-859). Not measured on a device.
- Home: when there is no memory for the picture of the big preview, none is shown instead of the app ending (T-579, B-859). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-859 Home cards and billboard: programme up to date, fades end, Favorites per row (T-579)

- Expected (programme): with the cursor resting on Home or Favorites, the channel cards on screen and the live billboard change to the next show within a minute after a show has ended, and the progress line moves on. Cards without a programme fill when the TV guide is loaded later. Under a detail page and in the background nothing is asked for; on the return the cards catch up.
- Expected (fade): the fade between two billboard pictures, and between two slides at the top of Home, reaches its end also when the title changes meanwhile. The old picture stays until the next one is ready.
- Expected (Favorites): only the rows of channel cards near the screen are built. The cursor moves as before. After "Move up", "Move down" and "Move to top" it is on the moved card, also when that card's new row was far away; after "Remove from favorites" on a neighbouring card.
- Expected (memory): without memory for a baked picture none is shown and the app goes on.
- Marker: `val shows by cardShows(item)` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `if (!hidden) time.ticks.collect { page.ticks.value = it }` in `app/src/main/java/com/ipvio/stream/HomeParts.kt`
- Marker: `val shows by cardShows(c)` in `app/src/main/java/com/ipvio/stream/Billboard.kt`
- Marker: `val showClock = rememberPageClock(hidden)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `channelDetailItems("favg", favLive, ContentFocus.req, snapOpen, reorder = favLive)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (tab == MenuLogic.FAVS) FollowMovedChannel(favLive, states[tab])` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `class BakedDeck : RememberObserver` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Marker: `BillboardBakeLogic.orNone(::clear) { bbTrace("bb.bake")` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Marker: `BillboardBakeLogic.orNone(::clear) { bbTrace("bb.bakeHero")` in `app/src/main/java/com/ipvio/stream/BillboardBake.kt`
- Test steps (**not device tested**, Fire TV first): 1. Home, cursor on a card in the "Live TV" row whose show ends in a few minutes, press nothing: card and big preview change to the next show. The same in Favorites. 2. Clear the app cache, start, go to the "Live TV" row at once: the cards fill when the guide is loaded. 3. Home, a movie row: rest until the big picture starts to fade, press Right at once, several times: never a standing mix of two pictures. 4. Favorites with more than 20 channels: down to the end and up again, no jump and no lost cursor. 5. Hold OK on a card far down, "Move to top": the page is at the top, the cursor on that card. "Move up" and "Move down" across a row; "Remove from favorites" on the last card. 6. Open a channel from Favorites, press Back: as before. 7. Open a movie from Home, wait until a show has ended, press Back: the channel cards show the right show.
- Status: JVM `BakedDeckTest`, `FavRowsLogicTest`; **not device tested**.

### docs/TESTING.md
| T459 | Home cards and billboard (T-579): `BakedDeckTest` (a fade goes on when the title changes, the next one starts from the last picture, the same picture again does not make it jump, no fade, fade to none; no memory for a picture gives none and frees the cache), `FavRowsLogicTest` (every favorite in one row in order, which row a moved card is scrolled to, no scrolling for a card on screen). Device steps: B-859 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-579 (B-859, TESTING T459): channel cards and live billboard follow the time and the guide, billboard fades reach their end, Favorites builds its channel cards per row, no memory for a baked picture no longer ends the app. Open: every device step of B-859, the effect is not measured; "Move to top" for favorite movies and series from a far row is not checked.
