# T-567 Guide search and guide channel picker do the work once and can be ended

Findings S8-05, S8-12, S8-13, S8-16 (`docs/audit/stage-8-live-guide.md`).

## Goal
A search in the TV guide ends with the next letter, a row never shows the programme of another channel, programmes of a loaded guide
file are there at once, and the picker "Choose TV guide …" works its names out once. Same hits, same order, same look.

## Findings, checked in the code
| Finding | Result |
|---|---|
| S8-05 | Right. The pass has no point where it can stop, so the next letter started a second one beside it. The show titles filled the cache of the channel names, which is emptied completely above 200,000 entries |
| S8-12 | Right, seen in a picture drawn from the real code: after "1" and then "12" the row of the second channel showed the programme of the first. Also the other way round: a row that changed from a show to its channel (same channel) never looked its programme up |
| S8-13 | Right. `EpgFull.get` returns the programme of a guide file without storing it, and `peek` only read the store |
| S8-16 | Right. Every letter normalised every name in the filter and again in each comparison of the sort |

## Change
- `GuideSearchLogic.search` and `ChannelSearch.filter` call `check` every 256 channels; the search window passes `ensureActive`.
- `ShowTitleKeys` (new): the comparison forms of the show titles belong to the open search window and go away with it. Full means no
  further ones are kept; nothing is emptied.
- The running show of a row starts again when channel, kind of hit or known show change. No row key, because that would change
  how the list scrolls.
- `EpgFull.peek` answers with the programme of the loaded guide when `get` would return it without a request. The rule is one function
  for both (`EpgFullLogic`). Nothing is stored, so a new guide or another manual choice counts at once.
- `GuideChannelSearch` (new): names normalised once per guide channel, list sorted once, both when the picker opens. A letter only goes
  through the finished list, stops at the 300th hit, and is ended by the next letter.

Not taken over from the report: the pause of 150 ms in the picker. A letter no longer normalises or sorts, so a pause would only show the hits later.

## Affected files
`GuideSearch.kt`, `ChannelSearch.kt`, `EpgFull.kt`, `EpgPicker.kt`, `EpgOverrideLogic.kt`; new `ShowTitleKeysLogic.kt`, `EpgFullLogic.kt`,
`GuideChannelSearchLogic.kt`, test `GuideSearchLogicTest.kt`. Stored choices, file names and formats are not touched.

## Acceptance criteria
Steps of B-847 pass.

## Risks
- Every opening of the guide search works the show titles out again at the first search. Before, they stayed in memory until the cache was full.
- Guide rows with a guide file are filled in the first frame instead of after 150 ms or more, as rows with a provider programme already
  were. While Up or Down is held they stay empty as before. `peek` now goes through the shows of one channel (80, more with an archive) each
  time it is asked. **Not measured on a device.**

## Test results
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,121 tests (7 new), 0 failed, 2 skipped; debug build ok.
- The 7 new tests compare with a copy of the search code from before the change. The new classes did not exist before, so there is no
  failing run of these tests on the old code.
- Pictures of the real code (throw-away test, 960 x 540 dp, TV) before and after: guide search with "1" and the picker are the same pixel for
  pixel. Guide search with "12" differs in one line only: before, the row of "12 long name" said "Show of 1a", now "Show of 12".
- behaviour-check (1,947 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check and english-check clean.
- Not run: device, times on a device, the guide rows with a guide file (S8-13) as a picture, touch layout.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- TV guide search: the next letter now ends the search before it instead of letting both run, and show titles no longer push the channel names out of memory. The results are the same (T-567, B-847). Not device tested.
- TV guide search: a row no longer shows the running programme of the channel that stood there before (T-567, B-847). Not device tested.
- TV guide: the programmes of a loaded guide file appear in the rows at once instead of after a short "loading" (T-567, B-847). Not device tested.
- "Choose TV guide …": typing no longer sorts all guide channels again at every letter; list and order are the same (T-567, B-847). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-847 Guide search and "Choose TV guide …": same hits, quick typing, right programme in each row (T-567)

- Expected: the search in the TV guide lists up to 150 channels and then up to 60 shows by start time, as before. Typing on ends the search before it. A channel row shows what runs on this channel, never the programme of the channel that stood there before. In the guide the rows of channels with a guide file are filled at once; while Up or Down is held they stay empty. "Choose TV guide …" lists the guide channel with the same name first, then the others by name, at most 300; typing filters by name and ID.
- Marker: `titles = titles, check = { ensureActive() })` in `app/src/main/java/com/ipvio/stream/GuideSearch.kt`
- Marker: `val nowShow by key(h.channel.id, e == null, h.now) {` in `app/src/main/java/com/ipvio/stream/GuideSearch.kt`
- Marker: `takeIf { EpgFullLogic.enough(it, days, nowMs / 1000) }` in `app/src/main/java/com/ipvio/stream/EpgFull.kt`
- Marker: `s.search(query, check = { ensureActive() })` in `app/src/main/java/com/ipvio/stream/EpgPicker.kt`
- Test steps (**not device tested**, Fire TV with a large playlist and a loaded guide): 1. Player > TV guide > search: type a rare word quickly, letter by letter: the keys react, the hits belong to the whole word. 2. Type a channel name with one letter more each time: the programme in each row belongs to its channel. 3. Close and open the search again: same hits. 4. TV guide with a guide file: the rows are filled at once, also after changing the category; hold Down: rows stay empty and fill when the key is let go. 5. Hold OK on a channel > "Choose TV guide …": type a name quickly, delete it again: the list follows, the channel with the same name is first; choose one: its programme appears after the reload.
- Status: **not device tested**. JVM `GuideSearchLogicTest`.

### docs/TESTING.md
| T447 | Guide search and guide channel picker (T-567): `GuideSearchLogicTest` (same hits in the same order as the code before, with 20,000 channels, accents and other scripts; an ended search looks at no more than 512 further channels; a full title cache keeps what it has; picker compared for 20 queries, 6 channels and 3 limits with equal names and IDs in the list; rule when a guide file is enough). Device: steps in B-847 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-567 (B-847, TESTING T447): guide search ends with the next letter, right programme per row, guide file programmes at once, picker sorts once. Open: device test.

## Status
Done in code, not device tested.
