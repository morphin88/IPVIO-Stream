# T-566 TV guide: half a download, two loads at once, doubled programmes

Findings S8-03, 06, 08, 09, 10, 11, 20, 21 and 23 (`docs/audit/stage-8-live-guide.md`).

## Goal
A guide download that breaks off, or one of several guide files that fails, does not take programmes away. Only the latest guide load
counts, and only one runs at a time. No programme is in the guide twice.

## Cause
- S8-03: an error was only noted. What had been read replaced the guide on screen and the stored copy, with the current time, so it was
  not loaded again for 12 hours.
- S8-09: a new start cancelled the old load but did not wait for it. A blocked download went on until its read limit (180 s). Between the
  last check and the guide on screen a freed guide could come back.
- S8-08: without a guide address `start` returned before it stopped the old load, and the guide of the former playlist stayed.
- S8-10: the shows of all guide files went into one list per channel and shared its limit.
- S8-21: the guide map was emptied and filled again while the screens read it. The value that makes them look again changed before that.
- S8-06: the last list was kept with its movies and series. S8-11: the archive request stored and showed its answer after it was ended.
- S8-20: one entry of the wrong type ended the reading of a programme table. S8-23: one text per channel, all of them sorted, per start.

## Change
- `EpgMergeLogic` (new): a later file only adds shows at times for which the earlier files have none; one show per start (the longer one,
  as the guide draws it already). After a failure the same rule fills the gaps from the guide before (memory, else the stored copy),
  only for channels wanted now and only inside the normal time window. An address that is dead for good leaves the guide that way.
- `EpgCacheLogic.isPart` / `savedAt`: an incomplete guide is stored with a save time that makes it fresh for 1 hour instead of 12. A download
  that broke off always counts as incomplete. Another failure only while something is filled in, or when there was no current guide to
  compare with, so a dead second address goes back to 12 hours. File name and format are the same.
- `OneRun` (new): ends the load before it, also its blocked request, starts the new one when the old one has ended, and lets a load
  that was ended change nothing. `Xmltv` uses it for start, free and "no address".
- `GuideData` (new): the guide on screen is one object, replaced as a whole, before the values the screens watch.
- `Xmltv` keeps only the live channels of the last list, also in the running load.
- `Catchup`: checks after each request and before it stores or shows something.
- `parseListings` skips a broken entry. `channelSig` adds up one hash per channel.

## Decisions
- One hour instead of "at the next start": a file that is damaged for good would otherwise be downloaded at every start.
- When memory was short (guide cut), nothing is filled in and the 12 hours stay, as before.
- Without a live channel the guide in memory stays (a list can be empty for a moment); only the running load is ended.

## Affected files
`Epg.kt`, `EpgCacheLogic.kt`, `Catchup.kt`, `EpgMergeLogic.kt` (new), `OneRunLogic.kt` (new); tests `EpgMergeLogicTest.kt`, `OneRunTest.kt`,
`EpgListingsTest.kt` (new), `EpgCacheLogicTest.kt`.

## Acceptance criteria
Steps of B-846 pass.

## Risks
- After the update the stored guide is matched and downloaded once more (the channel key is computed differently).
- An earlier guide file with placeholder shows ("No information") now keeps the real shows of a later file out at these times. Before, both
  were in the list. "Use my own TV guide first" puts the own file first.
- Two guides with slightly different times: at the border between them one show can be missing.
- A name look-up (DNS) cannot be cancelled; a new load waits for it.
- The live channels are now picked out on the caller's thread, one pass over the list. Four callers are on the main thread, each after a
  press by the user (settings, picker, phone page). Not measured.
- "min old" in the log line of the stored copy is 11 hours too high for an incomplete guide.

## Test results
- `EpgListingsTest` was run against the old code first: the broken entry failed. The other new tests are for new classes.
- Throw-away end-to-end test in a copy of the project (not committed: it needs an XML parser as a test dependency and a changed test
  option, both a decision of the maintainer). It ran the real `Xmltv.start` against a local server with 200 channels. All 6 cases failed with
  the old `Epg.kt` and passed with the new one:

  | Case | Old | New |
  |---|---|---|
  | Download ends in the middle | 99 of 200 channels | 200, each with 20 shows; next start from the store |
  | Reload with nothing in memory, server gone | empty | stored copy shown |
  | Two files with the same channels | every show twice | once, the second file only fills the later hours |
  | Server hangs, new load for other channels | old connection stays open for more than 15 s | closed, new guide in under 5 s |
  | Guide freed while loading; no address any more | connection stays open | stays empty; guide emptied |
  | Second address answers 404 | stored as complete at once | 1 hour, then 12 hours again |

- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 3,823 tests, 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,815 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check clean. english-check lists only
  existing status texts on changed lines.
- No automatic test: S8-06 (what is kept in memory) and S8-11 (`Catchup` needs Android); both from reading the code. Nothing was tested on a
  device, no time or memory was measured.

## Open
- `docs/ARCHITECTURE.md` (start, step 3) and B-031 still say "only when the stored copy is older than 12 h". Add: "or after an hour when it is
  incomplete (T-566)". Not my files.
- The guide is loaded only at a start or when the list changes, so a TV that is never restarted keeps an incomplete guide (as before).
- To keep the end-to-end test: add `net.sf.kxml:kxml2` for tests and `unitTests.isReturnDefaultValues = true` (dependency and Gradle, needs
  approval).

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- TV guide: when the download breaks off or one of several guide addresses fails, the missing programmes stay from the guide before, and the guide is loaded again at a start after an hour instead of 12. Before, half a guide replaced the whole one (T-566, B-846). Not device tested.
- TV guide: with several guide addresses a programme no longer appears twice; a later guide only fills the times the earlier ones leave open (T-566, B-846). Not device tested.
- TV guide: a new load ends the old one, also a hanging download, and a playlist without a guide address no longer shows the guide of the playlist before. After this update the guide is downloaded once again (T-566, B-846). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-846 TV guide: half a download takes nothing away, one load at a time, no doubled programmes (T-566)

- Expected: when a guide download breaks off or one of several guide addresses fails, the channels and hours that did not come stay from the guide before (same addresses) until their shows are over. Such a guide is loaded again at the first start after an hour (B-031: a complete one after 12 hours). An address that never answers goes back to the 12 hours once nothing is filled in any more. With several guide files the first one in the order wins, the later ones only fill times without a show; no show is there twice. A new load ends the one before, also a download that hangs. A guide freed for memory stays away until the next load. A playlist without a guide address shows no guide of the playlist before. An archive request of a former playlist changes nothing any more.
- Marker: `val done = before?.let { EpgMergeLogic.complete(` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `EpgCacheLogic.savedAt(now, incomplete)` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `!EpgMergeLogic.covered(have[ch], s, e)` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `load.blocking(run, { call.cancel() }) {` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `val ok = load.commit(run) {` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `synchronized(this@Catchup) { if (isActive) publish() }` in `app/src/main/java/com/ipvio/stream/Catchup.kt`
- Test steps (**not device tested**): 1. Guide loaded; Settings > Live TV & guide > "Reload" and switch the Wi-Fi off after a few seconds: the guide still shows all channels; Diagnostics shows "a guide file failed … filled from the guide before". 2. Restart the app after more than an hour: the guide is loaded again. 3. Enter an own guide address with the same channels as the provider's: no programme appears twice in the guide and in "Now". 4. Add a second address that does not exist: the guide is complete, the log names the failure. 5. Switch from a playlist with a guide to one without a guide address: no programmes of the first one. 6. Switch between two playlists while the guide loads: the guide of the shown one appears. 7. Database mode: B-062 as written (guide freed and back).

### docs/TESTING.md
| T446 | TV guide after half a download, one load at a time, no doubles (T-566): `EpgMergeLogicTest` (one show per start, gaps in time, rest from the guide before, old shows run out, only wanted channels, compared with a simple look at every show), `OneRunTest` (blocked request ended, never two at once, an ended run changes nothing), `EpgCacheLogicTest` (one hour for an incomplete guide, dead address, channel key of 20,000 channels), `EpgListingsTest` (broken entry). The whole load: throw-away test only, see the task file. Device: steps in B-846 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-566 (B-846, TESTING T446): a guide download that breaks off keeps the rest from the guide before and is tried again after an hour; one guide load at a time; no doubled programmes with several guide files. Open: device test, and the note in B-031 and ARCHITECTURE (12 h, or 1 h when incomplete).

## Status
Done in code, not device tested.
