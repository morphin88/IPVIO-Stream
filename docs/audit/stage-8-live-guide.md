# Stage 8: Live TV, EPG, guide, catch-up

- Read at commit `035de2e0` (`audit/night-2026-12-24`), app 1.5.8.
- All 49 files of the stage were read completely. Not read: none. Of other files only the callers and the parts named below (`PlayerGuide.kt`, `PlayerArchive.kt`, `PlaylistStore.kt`, `HomeScreen.kt`, `MainActivity.kt`, `StalkerApi.kt`, `Mem.kt`, `FrameStatsLogic.kt`).
- Findings only, from reading the code: nothing was built, run or measured, no check script and no device. Numbers of runs and entries are counted from the code.
- Files are in `app/src/main/java/com/ipvio/stream/`.

Result: 0 critical, 3 high, 16 medium, 12 low.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S8-01 | `ArchivePage.kt:151`; `EpgFull.kt:50-53`; `CatchupLogic.kt:260`; `ArchiveLogic.kt:15-19` | Crash | high | The shows of the "Archive" page use the start time as row key. Two shows of one channel with the same start give the same key, and the list crashes. Nothing on the way removes such doubles. | Remove doubles in `ArchiveLogic.days` (one show per start), with a JVM test. `cleanEpg` (PlayerLogic.kt:130) does the same for the guide, but also shortens overlapping shows | Low: a doubled show disappears from the list. With `cleanEpg` the length sent to the provider could change, so prefer one show per start | no |
| S8-02 | `ArchivePage.kt:87`; `Models.kt:811`; `MultiLogic.kt:35` | Crash | high | The channels of the "Archive" page use the channel id as row key. With one playlist shown, a channel address listed twice gives the same id twice, and the list crashes. | Row keys from `FocusSwapLogic.uniqueKeys`, as in LiveTab.kt:246 | Low. The cursor mark (`c.id == ch.id`) and its focus target must go to one row only | no |
| S8-03 | `Epg.kt:304-327`, `335-343`; `EpgCacheLogic.kt:66-71` | Data, bug | high | A guide download that breaks off, or one of several guide files that fails, replaces the complete guide on screen and in the store. The part counts as fresh, so it is normally not loaded again before the 12 hours are over. | With `err != null`: keep the guide in memory when it is for the same addresses and has more channels; otherwise show the part but store it with an old time, so that the next start loads again. Rule in `EpgCacheLogic` with a test | Low to medium: an address that is dead for good must not keep an old guide for ever (limit by age) | EPG core: contained fix with a test |
| S8-04 | `StalkerApi.kt:543-563`; `PlaylistStore.kt:3408` | Speed, memory | medium (not measured) | After a portal list was loaded, the app downloads and parses the guide of the whole portal once per session, only to write 240 characters to the log. The parsed object is then turned into text again completely. | Read only the first KB of the answer, or remove the probe: #504 already shows the shape of the answer | Very low: diagnostics only. File of T-541/T-542 | no |
| S8-05 | `GuideSearch.kt:42-63`, `75-79`; `ChannelSearch.kt:10-19` | Speed | medium | Search in the TV guide: every pause of 250 ms while typing starts a pass over all shows of all channels. A pass cannot be cancelled, so several run side by side. All show titles go into the shared name cache, which is emptied completely above 200,000 entries. | Check for cancellation every few hundred channels; keep show titles out of the shared cache or in a cache of the dialog | Low | no |
| S8-06 | `Epg.kt:198`, `205`, `358-370` | Memory | medium (not measured) | `Xmltv.lastItems` holds the whole list of the last guide start, movies and series too, although only live channels are needed. `release()` leaves it. It keeps the old list alive exactly when `slimForReload` (PlaylistStore.kt:1262) shrinks the list to free memory. | Keep only the live channels; the running job should also capture only these | Low: `restart` and `noteMissingSports` use live channels only | no |
| S8-07 | `LiveGenre.kt:41`, `51`; `LiveBundle.kt:64`, `77`; `Mem.kt:92-102` | Memory | medium (not measured) | The caches for genres (3 lists) and quality versions (6 lists) keep whole channel lists of earlier playlists. They are not part of `ScreenCaches.clear()`, whose comment promises that no titles of a previous playlist stay. | Add `clear()` to both and call it there | Low: computed again in the background (HomeScreen.kt:626-627). Clear before that step, not after it | no |
| S8-08 | `Epg.kt:208`, `211` | Bug | medium | `start` returns before it stops the old job when there is no guide address or no live channel. The guide of the former playlist stays in memory, and a download still running is published for the new one. | Stop the job first; with no address also empty the guide | Low to medium: a list that is empty for a moment (switch, reload) must not empty the guide; only do it for "no address" | EPG core: contained fix with a test |
| S8-09 | `Epg.kt:215-216`, `287`, `314`, `512`, `515` | Bug, memory | medium | A new start cancels the old job but does not wait for it. The old parse looks only every 500 shows, never in the channel part, and a blocked read not at all: two guides can be in memory at once. Both write the shared `truncated`. | Wait for the old job in the new one (`cancelAndJoin`), check also in the channel part, keep `truncated` per run | Medium: a server that hangs would delay the new start until its read limit; cancel the call too | EPG core: contained fix with a test |
| S8-10 | `Epg.kt:304-311`, `505-508`, `319-320` | Bug | medium | Two guide files with the same channel id: the shows of both are added to one list. Shows appear twice and share the limit per channel. `Epg.now` takes the first eight, so only four different ones remain. | A later file fills only channels that the earlier files left empty; or remove doubles with the same start when sorting | Low: "own guide first/last" (T-153) then works as described | EPG core: contained fix with a test |
| S8-11 | `Catchup.kt:128`, `147-163` | Bug | medium | The daily archive request goes on after `cancel()` until its blocking calls return, then writes the file of the old playlist (also a deleted one) and publishes its archive marks and time zones over those of the new playlist. | Check `isActive` after each request, before `write` and `publish` | Very low. `Catchup.kt` is also in T-547 | no |
| S8-12 | `GuideSearch.kt:106-112` | Bug | medium | Hits have no row key, and the running show is loaded only when the value is still empty. After a new search a row can show the running show of the channel that stood there before. | `value = h.now` at the start of the block, or a row key | Very low | no |
| S8-13 | `EpgFull.kt:34`, `23-26`; `PlayerGuide.kt:176-179`, `651-657` | Speed | medium | Programmes from a loaded guide file are never put into the cache that `peek` reads. In the guide such rows always start empty and fill after 150 ms or more; the reading ahead of T-525 (80 channels) does nothing for them. | `peek` also asks `Xmltv` when its part is enough (a map look-up plus filter), or store the local result | Low: a stored result must be dropped when the guide changes (`Xmltv.logoVersion`) | no |
| S8-14 | `LiveTab.kt:862-870`; `LiveNow.kt:110` | Bug, UX | medium | Live TV loads the programme of a row and of the large panel once per channel. With the cursor resting, "now" and "next" go stale, and rows on screen stay empty when the guide arrives later. The player refreshes every 60 s (PlayerScreen.kt:1216). | Reload when the guide was published, and when the running show ends; only for rows on screen | Low: one timer for the screen, not one per row | no |
| S8-15 | `LiveTab.kt:216`, `246`, `1048`; `ArchivePage.kt:58` | Speed, main thread | medium | Four places still use whole lists as key. After a rebuild with equal content each recomposition compares all channels again, on the main thread. T-264 replaced the others with `IdentityKey`. | `IdentityKey` in these four places | Very low | no |
| S8-16 | `EpgOverrideLogic.kt:101-111`; `EpgPicker.kt:57-60` | Speed | medium | "Choose TV guide …": each letter filters and sorts all guide channels without a pause. The name is normalised with patterns in the filter and again in every comparison of the sort. | Compute the keys once per channel, wait 150 ms while typing | Very low; test that the order stays the same | no |
| S8-17 | `LiveTab.kt:264`, `394`; `PlayerGuide.kt:370` | Focus | medium (**unverified** on a device) | Jump from the last row to the first and back: `requestFocus()` that returns false counts as success, so there is no second try. The comment at LiveTab.kt:248 warns of exactly this. The cursor can get lost. | Use `focusOk` as in the rest of the file | Very low | no |
| S8-18 | `LiveNow.kt:56-82`, `89-101`, `108` | Speed, #504 | medium (effect **unverified**) | After every rest of the cursor the background of Live TV fades for 700 ms and the panel for 400 ms. Each frame of it draws a full-screen layer with up to 4 radial and 2 linear gradients. Only tier 0 leaves it out; the 1.9 GB device is tier 1. | Measure first (see below). Then the same picture from one small prepared bitmap per channel colour | Medium: must look the same | plan only: look of the screen |
| S8-19 | `LiveSettingsUi.kt:73` | Main thread | medium | The list of recordings reads the folder and its info files (also USB) while composing. Live TV does the same in the background. | `produceState` on `Dispatchers.IO` | Very low | no |
| S8-20 | `Epg.kt:561` | Bug | low | One entry of the wrong type in `epg_listings` ends the reading of the list, although the comment says that broken entries are skipped. | `optJSONObject(x) ?: continue`, with a test | Very low | no |
| S8-21 | `Epg.kt:396-397` | Race | low | `publish` empties the guide map and fills it again: a look-up in between finds nothing. A Live TV row then stays empty (S8-14). | Swap one immutable map | Low | no |
| S8-22 | `Epg.kt:384-390` | Speed | low | After each publish a pass with patterns over all entries of the playlist, for a line in the log. In the background. | Run it only for live channels, after a calm moment | Very low | no |
| S8-23 | `EpgCacheLogic.kt:59-64` | Speed, memory | low | Up to 60,000 strings built and sorted for the channel signature at each guide start. In the background. | Order-free sum of one hash per channel; one new match after the update | Low: the stored guide is matched again once | no |
| S8-24 | `LiveTab.kt:305`; `PlayerGuide.kt:200` | Main thread | low | Right or OK on a category builds a list of all its ids; "Now" in the guide builds the ids of all categories. | Search without the copies | Very low | no |
| S8-25 | `LiveTab.kt:177`, `511` | Main thread | low | The number behind an own channel list is resolved at each recomposition of its row; the first one builds the index of all channels when it is not ready. | Remember per list and channel list | Very low | no |
| S8-26 | `LiveTab.kt:274-283` | Focus | low | After the player the cursor is set back once, with the first list. When the genre list is not ready, or another quality version was played, the channel is not found and the cursor stays where it was. | Wait for the list; look the id up in `variantsOf` too | Low | no |
| S8-27 | `Live.kt:143-151`, `131` | Battery | low | A reminder that falls due while the app is in front is not marked done by `fire`, and the next alarm is set to now again: the alarm repeats until the card check (every 15 s) takes it. | In front: plan the next alarm after the due ones | Low; test in `ReminderLogic` | no |
| S8-28 | `LiveQuality.kt:12-16`; `LiveTab.kt:153` | Main thread | low | All learned qualities are read while composing on the first visit. The list grows without a limit. | Read in the background; limit to the last few thousand | Low | storage limit: yes |
| S8-29 | `ArchivePage.kt:131-132` | Bug | low | Day borders use today's offset. For days before a clock change they are wrong by one hour. | Offset per show | Very low | no |
| S8-30 | `EpgFull.kt:7` | Memory | low (size **unverified**) | The cache keeps 300 channels by number, not by size: full tables of up to the archive length with whole descriptions. The guide reads 80 ahead. | Limit by number of shows; shorten descriptions as `Xmltv` does | Low | no |
| S8-31 | `LiveSettingsUi.kt:96` | UX | low | "Delete" removes a recording at once, without a question. | Ask first, as Live TV does for lists | Low | yes: visible change |

## High findings

### S8-01: two shows with the same start crash the "Archive" page

- **Input:** a channel with archive whose programme has two past shows with the same start. This happens when the provider's table lists a show twice, or when two guide files both contain the channel (S8-10).
- **Path:** `ChannelShows` asks `EpgFull.archive` (ArchivePage.kt:129). That calls `getFresh`: either the loaded guide file (`Xmltv.forItem`, only filtered) or the provider's table through `Epg.parseListings` (Epg.kt:554-574, sorted, doubles stay). `CatchupLogic.archived` (260) filters and sorts, `ArchiveLogic.days` (15-19) groups by day and sorts. Both shows end up in the same day next to each other and get the same key in `items(shows, key = { it.start })` (ArchivePage.kt:151). A lazy list throws "Key … was already used" as soon as both are laid out.
- **Why nothing else catches it:** the guide runs its rows through `cleanEpg`, this page does not. The archive list in the player has no keys (PlayerArchive.kt:225), so it only shows the show twice.
- **Open:** how many providers send such tables is not known. No crash report of this kind was looked for.

### S8-02: a channel listed twice crashes the "Archive" page

- **Input:** one playlist on its own (M3U with archive details) in which the same stream address stands in two categories.
- **Path:** the id of a live channel is a hash of its address (Models.kt:811, IdAliasLogic.kt:30). `emit` (Models.kt:714) adds every entry. With one playlist `MultiLogic.merge` returns the list as it is (MultiLogic.kt:35); only with two or more playlists does it drop repeated ids. `ArchivePage` keeps every channel with archive (58) and uses the id as key (87).
- **When:** as soon as both rows are laid out at the same time. Entries far apart in the list may never meet.
- **Why nothing else catches it:** LiveTab.kt:245-246 (T-230) and LiveTab.kt:1064 already expect repeated ids and make the keys unique; the "Archive" page was left out.

### S8-03: half a guide replaces the whole one

- **Input:** the stored guide is older than 12 hours and shown. The download then breaks off in the middle (weak Wi-Fi, server ends the connection), or one of several guide addresses does not answer.
- **Path:** the exception is caught per file and only noted in `err` (Epg.kt:306); what was read before stays in `map`. The only protection is `map.isEmpty()` (316). Everything else is published (327) and written over the stored copy with the current time and `truncated = false` (335-343). At the next start `EpgCacheLogic.decide` finds the same addresses and channels and an age under 12 hours, so it answers `ONLY_CACHE` (EpgCacheLogic.kt:66-71): no download.
- **Effect:** most channels have no programme until the 12 hours are over, the channels change or the user reloads the guide. The Sports Hub reads the same guide.
- **Why nothing else catches it:** T-093 covers only "nothing came". `truncated` is set for memory only.

## Medium findings, short proof

- **S8-04:** runs after a load of a portal playlist, once per portal and session (`probed`). In the log of #504 it ran at 22:17:00, 3 s after Home opened, on the 1.9 GB device with 7,178 channels. The size of the answer is not in the log. The catch block takes `Exception` only, not `OutOfMemoryError`.
- **S8-05:** with 60,000 channels and up to 80 shows each, one pass makes up to 4.8 million look-ups. It stops early only above 600 hits, so rare words cost most. Titles seen for the first time also go through the normaliser. T-518 solved this for the search page only.
- **S8-06:** after `slimForReload` the live channels are the same, so the signature at PlaylistStore.kt:2910 does not change and `Xmltv.start` is not called: `lastItems` keeps the list from before. `switchTo` (PlaylistStore.kt:2628) empties the list, too, and `lastItems` keeps it until the next guide start.
- **S8-07:** the list objects are held directly. Home puts the full channel list in both caches at every new list, so up to 3 (genres) and 6 (versions) generations stay. The entries themselves are shared only as far as the lists share them. Same kind of problem as S10-08.
- **S8-09:** after the check in line 314 nothing checks again before `publish` in 327. A `release()` in between is undone, exactly when memory is short.
- **S8-13:** `getFresh` returns at line 34 without a write to the cache; only the provider's table is stored.
- **S8-15:** `remember` and `produceState` keep the old key object when the new one is equal, so the full comparison repeats at every recomposition, for example at each category step.

## #504: 402 slow frames in Live TV

- **The line does not belong to Live TV.** Stage 1 assigned "n=799 >50ms=402 windows=2" (22:18:16) to it because "Opened Tab 3" has the same second. A window is reported only after it has closed (FrameStatsLogic.kt:36-42), it lasts at least 10 s, and the line covers everything since the last line at 22:17:03. The two windows lie between 22:17:03 and 22:18:16. In that time the log shows Home for about 3 s, then the player from 22:17:06 with HTTP 520 errors. At most the first moments of Live TV can be in them.
- **The next line covers the first visit to Live TV** (22:18:16 to 22:18:21) and the tab after it: 62 of 616 frames over 50 ms, longest 604 ms. Later lines (661 of 2,167; 263 of 1,350) mix Live TV, other tabs and the player.
- **So:** look at the player with a failing stream first (stage 6/7: loading circle, error state, background behind it). Which part draws slowly is **unverified**.
- **What the code of Live TV shows:** a cursor step inside the channel list does not recompose `LiveTab` (cursor state is read in `snapshotFlow` and in small parts only, as T-472 measured). Genres and versions are computed in the background since T-277. The guide's tick (every 30 s) reaches only rows on screen. No list pass over all channels per cursor step was found. What remains is drawing (S8-18) and the comparisons of S8-15.
- **Before any fix of S8-18:** let the `Frames:` line name the screen of its window. Then one visit to Live TV of a minute, with and without effects, decides it.

## Known points, checked

- **T-277 / PR #257:** genres and versions in the background are in the code and right. Not taken over: the guide download that waits until Home shows the list (`StartupGate`). Today it waits 6 s after the start and for a calm moment, the latter only with a stored guide.
- **T-289, T-515, T-516, T-519:** as described, no finding.
- **T-518:** covers the search page only, see S8-05. **T-525:** see S8-13.
- **T-083:** the portal guide is not used. The log of #504 now shows a real answer: an object `data` with channel numbers as keys and lists of shows. The open question of T-083 can be answered with it.
- **TECH-DEBT 24a, 24b, 25, 26:** still open (24a: LiveTab.kt:134-141 filters while composing).
- **S2-25** (`Catchup.kt:104`, delete before rename), **S4-13**, **S4-18**, **S10-08:** still there, not counted again. The guide files and still pictures are written to a temporary file first and are fine.
- **60,000 channels, guide parse:** shows are limited per channel and time, texts are pooled, memory is checked every 5,000 shows. Time and memory were not measured.

## For other stages

- Stage 1: correct the #504 paragraph (see above).
- Stage 6/7: slow frames in the player while a stream fails.
- T-547 also touches `Catchup.kt` (S8-11); T-541/T-542 also touch `StalkerApi.kt` (S8-04); T-553 and T-555 also touch `Mem.kt` (S8-07).
