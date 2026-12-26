# T-578 Home runs one build at a time and does nothing for pages nobody sees

Findings S9-03, S9-04, S9-05, S9-10, S9-11, S9-13, S9-15 (`docs/audit/stage-9-home.md`).

## Goal
The same Home, with less work in the background and no list of an earlier playlist in memory. Look, texts, keys and focus stay.

## Checked first

| Finding | Result | Change |
|---|---|---|
| S9-03 two builds side by side | Right. A cancel does not stop blocking code, so a changed input started a second pass over the whole list | One build at a time (`HomeWorkLogic.OneAtATime`). A build that is out of date ends between two parts. The database lists of Home the same way; they still end when only the page was left, because they keep their result |
| S9-04 genre progress rebuilds Home on every tab | Right | The progress is taken over only while Home, Movies, Series or a hub is on the screen, still at most every 45 s and after 8 s without a key |
| S9-05 caches keep the earlier list | Right for two of three. `HomeLookCache` holds no list any more since T-574 (one title and its row), so it stays | `AreaCache` keeps only selections of the shown list, four at most, and is cleared before a reload in database mode. `HomeDb` refers to the Home data weakly; its short rows stay, so coming back during a reload shows them at once |
| S9-10 big picture looked up without a big picture | Right | Only on Home, Movies, Series and the hubs |
| S9-11 loading steps recompose the whole screen | Right | The steps are read in effects. The Kids hub still reads the step of the age ratings while drawing, because its titles depend on it |
| S9-13 live preview recomposes per key press | Right | The key count is read only with the measurement bit |
| S9-15 first full build without the hub rule | The order in the code allows it; how often it happens is **unverified** | The first full build waits up to 0.5 s for the rule, only with one of the two switches on. Not for the rows of the home snapshot, which were filtered when they were written |

## Affected files
- `app/src/main/java/com/ipvio/stream/HomeScreen.kt`, `HomeDb.kt`, `LivePreview.kt`
- new: `HomeWorkLogic.kt`, test `HomeWorkLogicTest.kt`

## Acceptance criteria
- At no time two builds of the Home data, and at no time two runs of the database lists.
- The result of a build is the same as before (its parts were not changed, only `step()` stands between them).
- No look-up of titles for the big picture on Live TV, Favorites, My List, History, Archive, Sports Hub and Settings.

## Risks
- A new build waits until the old one reaches its next step. How long one part takes on a stick is **not measured**.
- Coming back to Home after genres were found elsewhere: the rows catch up once, after 8 s without a key.
- An app that starts on Live TV looks up the big picture only at the first visit of Home. Titles with a stored picture show at once as before; others need the look-up then.
- With "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub", a start without the home snapshot can show the rows up to 0.5 s later, once.
- A fifth playlist selection on Movies or Series is filtered again when it is chosen again.

## Not done here
- `SmartCatTitles.kt` also holds the Home data of the earlier list (S12-09): T-585. Until then the memory of S9-05 is only given back while the
  smart categories are off.
- `HomeDb.genres` (categories page above 60,000 titles) is a separate read and not part of the one-at-a-time rule.

## Test results
`testDebugUnitTest assembleDebug`: 4,183 tests, 0 failed, 2 skipped, debug APK built. `protected-check.sh origin/dev`, `ui-check.sh`, `focus-check.py`,
`untranslated-check.py`, `english-check.sh`: clean. `behaviour-check.sh`: 1,982 markers, 1 missing, the one of B-721 that is replaced below.
Pictures of Home (4) and Movies (3) before and after, in demo mode: the only differences are the clock and the programme times. Demo mode has no
database, no genre progress and no hub rule, so the pictures say nothing about those paths.

## Status
Done in code, not device tested.

## Texts for the shared files

### CHANGELOG.md
- Home (T-578, B-858): the rows are computed once at a time; before, a change during the computing started a second pass over the whole playlist next to the first. Found genres and pictures for the big preview are no longer worked on while Live TV, the settings or a detail page is open. Not measured on a device.
- Home (T-578, B-858): title lists of an earlier playlist selection or an earlier load are no longer kept in memory by the Home page. Not measured on a device.
- Home (T-578, B-858): with "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on, the first rows after the start wait up to half a second for this rule, so hidden titles do not appear for a moment. Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-858 Home computes once at a time and only what is seen (T-578)

- Expected (one at a time): when the playlist, the filters or the trending list change while Home is being computed, the old run ends and one new run follows. The rows on screen stay until the new ones are there. The same holds for the Top lists read from the database; leaving Home does not stop those.
- Expected (hidden): found genres change the rows only while Home, Movies, Series or a hub is on the screen, at most every 45 s and after 8 s without a key. Titles for the big picture are looked up only there.
- Expected (memory): filtered lists of a playlist selection belong to the shown list only, four at most.
- Expected (hub rule): with "Show anime only in the Anime hub" or "Show kids titles only in the Kids hub" on, the first full build waits up to 0.5 s for the rule.
- Marker: `homeBuilds.run { step -> keepLiveLists(buildHome(` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `HomeWorkLogic.seenAndCalm({ rowsSeen }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `LaunchedEffect(candidates, bigPicture) {` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `if (all !== snap && all.isNotEmpty()) HubRuleWait.once(ctx)` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `ByIdCache.clear(); AreaCache.clear() }` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`
- Marker: `return builds.runKept(` in `app/src/main/java/com/ipvio/stream/HomeDb.kt`
- Marker: `it.data.get() === key` in `app/src/main/java/com/ipvio/stream/HomeDb.kt`
- Marker: `LivePreviewLogic.keyEpoch(if (liveKeys) Billboard.keyTick else 0, liveKeys)` in `app/src/main/java/com/ipvio/stream/LivePreview.kt`
- Test steps (**not device tested**, Fire TV first): 1. Large playlist: start, move between Home, Movies and Live TV at once: the rows appear and stay in order. 2. While genres are detected, stay on Live TV for two minutes, go to Home: the rows are there at once; new genre rows come only after some seconds without a key, the cursor stays. 3. Start area Live TV, then go to Home: the big picture appears. Home, Settings, Home: the same picture without a gap. 4. Two playlists shown, choose one, then the other on Movies: the titles match each time. 5. "Show anime only in the Anime hub" on, restart: no anime title appears on Home, not even for a moment. 6. Reload a very large playlist, open and close a film meanwhile: the rows of Home stay.
- Status: JVM `HomeWorkLogicTest`; **not device tested**.

**Older entry B-721:** its first marker is replaced, because the steps are read in the effect now. New line:

- Marker: `if (!collsShown || collVer == fetched) return@collectLatest` in `app/src/main/java/com/ipvio/stream/HomeScreen.kt`

### docs/TESTING.md
| T458 | Work of the Home page (T-578): `HomeWorkLogicTest` (one build at a time, an outdated one ends at its next step, a failed one does not block the next; a kept build is used for the same inputs and stopped for others; progress waits for seen and calm together; areas with a big picture; filtered lists of the shown list only). Device steps: B-858 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-578 (B-858, TESTING T458): Home computes once at a time, no work for hidden pages, no lists of the earlier playlist. Open: every device step of B-858, the effect is not measured.
