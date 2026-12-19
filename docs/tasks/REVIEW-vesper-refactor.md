# Review: branch `claude/vesper-refactor` (T-262 to T-274)

- **Follow-up 14 Dec 2026:** every finding below carries a status line (fixed or skipped with the reason). Fixes are one commit each on the branch, with a green CI build each (build.yml, unit tests + assembleDebug); nothing is device tested.
- Reviewed: `git diff dev...claude/vesper-refactor`, branch head `8999a09a` (14 Dec 2026), base `origin/dev`.
- Scope: T-262 to T-274 as listed in `docs/tasks/`. Review only, no code change.
- T-274 state: the code commit is on the branch (`a6ee0331`, the streamed Xtream load, plus `8999a09a` with its CI result). No sign of another session still working on it (no newer commit, task file marked done in code). Reviewed as it is.
- References read: Media3 1.11.1 sources (tag `1.11.1` of `androidx/media`: `LoadControl`, `DefaultLoadControl`, `MediaPeriodQueue`, `ProgressiveMediaPeriod`, `ExoPlayerImpl`, `ExoPlayerImplInternal`, `VideoFrameReleaseHelper`) and VesperTV at commit `f806589` (GPL-3.0-only, read as reference only).
- Checks that ran: none that build or test. Code was read; findings are from reading the code and the Media3 sources. No Gradle, no JVM test, no device.
- Certainty: **confirmed** = the code path was traced to the end; **likely** = the path is clear, the trigger depends on device or provider behaviour; **unsure** = needs a check in code or on a device first.

## Summary

| Severity | Count |
|---|---|
| bug | 3 |
| risk | 14 |
| improvement | 9 |

Most important: R-01 (movies, episodes and catch-up start later after another stream), R-02 (playlist switch and reload are ignored while the background migration runs), R-03 (a failing migration parses the whole list into memory next to the shown one), R-04 (provider resends play again after a live reconnect, now that T-268 smooths the jump), R-05 (the queued live copy opens at once; a "max connections" 403 ends the channel with an error and can mark it as dead).

## Findings

### R-01 – bug – On-demand reserve also applies to the first start of the next stream

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/OnDemandLoadControl.kt:38`, `:41-48`, `:86`; `app/src/main/java/com/ipvio/stream/PlayerStream.kt:10-11`; `app/src/main/java/com/ipvio/stream/PlayerScreen.kt:920`
- What is wrong: `started` is cleared only in `onPrepared`. Media3 calls `LoadControl.onPrepared` only from `prepareInternal`, and `ExoPlayerImpl.prepare()` returns at once unless the player is `STATE_IDLE` (Media3 1.11.1, `ExoPlayerImpl.java:588-592`). `openStream` does `setMediaItem` + `prepare()` on a player that is READY or ENDED, so `onPrepared` is not called and `started` stays `true` from the previous stream.
- Scenario: next episode, a movie after a movie, live channel then catch-up show, source switch of a movie (`switchSource`), quality change of a movie. The first start of the new stream waits for the 5 s seek reserve (`VodBufferLogic.AFTER_SEEK_US`) instead of the 1 to 1.5 s start threshold. The task file promises "the first start of a stream keeps the short start threshold".
- Fix (smallest): decide `started` per media period on the playback thread: remember `parameters.mediaPeriodId.periodUid` when `started` is set, and treat `started` as false when `shouldStartPlayback` sees another `periodUid`. Put the rule into `VodBufferLogic` (for example `startedFor(startedUid, currentUid, started)`). Alternative: clear `started` in `setOnDemand` (main thread, small race with the old stream).
- Test: JVM test in `VodBufferLogicTest`: a new period id gives `started = false`, the same id keeps it. Device: B-274 steps plus "next episode starts as fast as on `dev`" and "catch-up from a live channel starts as fast as on `dev`".
- Register: B-274.
- Certainty: confirmed.

### R-02 – bug – The background migration blocks playlist switch, reload and adding a playlist without any sign

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/PlaylistStore.kt:2803-2812` (lock held for the whole migration); callers that give up when the lock is held: `:2286` (`switchTo`), `:2337` (`refreshOtherNow`), `:2390` (add playlist), `:2876` (`load`), `:3139`.
- What is wrong: `migrateLater` takes `loadLock` and keeps it for the whole parse of the stored list and the database write (minutes on a weak box with a big list). `loading` stays false, so no loading screen is shown. Every user action that needs the lock returns at once: a playlist switch does nothing, "Refresh" returns without loading, adding a playlist answers that a playlist is being loaded.
- Scenario: start the app, wait a minute (migration starts after `MIGRATE_DELAY_MS` = 60 s and a calm moment), then switch to another playlist or press refresh in the playlist settings: nothing happens.
- Fix (smallest): keep the migration's `Job` in its own field; a user load (`switchTo`, `load`, add, `refreshOtherNow`, `reloadFromScratch`) cancels it and waits for it (`cancelAndJoin`) before it checks the lock. The migration is cancellable already (`job` is set, `dbGuard` and `cancelled()` check it), and its `CancellationException` keeps the stored list (try again at the next start).
- Test: JVM test for a pure rule "a user load stops a running migration" (for example in `CatalogModeLogic`). Device: big list on a memory-mode playlist, start, wait 70 s, switch playlist and press refresh: both work at once; Diagnostics shows the migration stopped.
- Register: B-282 (add the expectation), B-163.
- Certainty: confirmed.

### R-03 – bug – A failed migration falls back to a memory-mode parse of the whole list next to the shown list

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/PlaylistStore.kt:1768-1772` (`DbFailed` sets `dbAllowed = false` and parses again), `:2826-2830` (`migrateFromStored` throws the result away when `b.db == null`).
- What is wrong: `migrateFromStored` uses `build()`. When the database writer stops (`DbFailed`: writer not opened, storage full while writing, `database not written`), `build()` runs the same parse again on the old memory path. During a migration that means the whole stored list is read into memory a second time beside the list that is shown, only to be discarded by `migrateFromStored` afterwards.
- Scenario: storage runs out while the migration writes the database (the storage check is an estimate, `gz.length() * 12`), or the writer cannot be opened. Result: a long second parse, high heap use, on small boxes an `OutOfMemoryError` in the background (caught by `migrateLater`, but other allocations on the main thread can fail at the same time).
- Fix (smallest): give `build()` a parameter that turns `DbFailed` into an error for this caller (for example `memoryFallback = false`), used only by `migrateFromStored`.
- Test: JVM test of the new rule (for example `CatalogModeLogic.migrationFallsBack(...) == false`). Device: fill the storage until the migration's database write stops: Diagnostics shows "migration stopped", no second parse, no crash, the shown list stays.
- Register: B-282, B-053.
- Certainty: confirmed (code path); the trigger (writer stops) is rare.

### R-04 – risk – Seconds that a provider resends after a reconnect now play again (T-268 without the resend drop)

- **Status: skipped (14 Dec 2026). The only complete fix is the VesperTV `TsResend` plus a reopen-aware data source wrapper: that is the port named in R-21 (needs maintainer decision). The stop-gap of the review (do not smooth a backward jump right after a reopen) needs a reopen signal that does not exist in the extractor (Media3 retries in place on the same extractor without `seek`), and without the resend drop it would bring back the old symptom (picture still while sound plays). Dropping single samples in the extractor is not possible because the sample data is already written when the time arrives. Not changed: the repeat after a short drop stays a known gap (B-278, TECH-DEBT row 23).**

- File: `app/src/main/java/com/ipvio/stream/TsSpliceLogic.kt:232-257`, `app/src/main/java/com/ipvio/stream/TsSpliceExtractor.kt:52-64`
- What is wrong: after a dropped live connection, Media3 retries the load in place (`IptvLoadErrorPolicy`, same period, same extractor, no `seek`, so `Timeline.reset()` does not run). Many providers resend their buffer to a new connection, about 8 to 12 s back on the same clock. `TsSpliceLogic` sees a backward jump of more than 1 s and moves it forward, so the seconds already seen play again. VesperTV hit exactly this in the field (`TsResend.java` header: "the stream rewinds itself", "timestamps jumped -12.0 s on video, continued") and added the resend drop for it. The register entry B-278 and TECH-DEBT row 23 name the gap, but T-268 turns the old symptom into a repeat of content on every short drop.
- Scenario: a live `.ts` channel, the network drops for a second (Wi-Fi), the player reconnects in place: the last 8 to 12 s play a second time, Diagnostics shows `Live TS: timestamps jumped -1x.x s`.
- Fix (smallest): port VesperTV `TsResend` (after our own reopen, drop each PID's packets until its DTS/PTS passes the last one received before the drop) as a data source wrapper for live progressive streams, or at least do not smooth a backward jump of up to ~15 s that comes right after a reopen of the same connection (needs a reopen signal, for example a new `ExtractorInput` object without `seek`). The first is the proper fix (VesperTV `third_party/video_player_android/android/src/main/java/io/flutter/plugins/videoplayer/TsResend.java`, `LiveReconnectDataSource.java`).
- Test: JVM tests for the resend filter with a recorded sequence (times 0..20 s, reopen, times 8..30 s: output continues at 20 s with no repeat). Device: live `.ts` channel, switch Wi-Fi off for 2 s: no repeated seconds.
- Register: B-278, B-032.
- Certainty: likely.

### R-05 – risk – The queued live copy opens its connection at once; a "max connections" 403 ends the channel with an error

- **Status: fixed (confirmed in code: the error of the queued copy reaches onPlayerError as a playback error; the trigger depends on the panel)**

- File: `app/src/main/java/com/ipvio/stream/LiveCopy.kt:56-59`, `app/src/main/java/com/ipvio/stream/PlayerScreen.kt:741-758`, `app/src/main/java/com/ipvio/stream/PlayerLogic.kt:166`
- What is wrong: checked against Media3 1.11.1: the copy is loaded only when the loading period is fully buffered and its duration is known (`MediaPeriodQueue.shouldLoadNextMediaPeriod`, `ProgressiveMediaPeriod.onLoadCompleted`), so there are never two connections for one channel. But the copy connects in the same moment the old connection ends. Before T-267 the reconnect came only after the buffer had played out plus 800 ms. Panels that free a connection slot with a delay answer the copy with "max connections" (often HTTP 403). The copy's open error reaches `onPlayerError` when the old item has played out; 403 counts as permanent (`isPermanentHttp`), so there is no retry: `DeadLinks.fail` may record the channel, then `switchSource` or the error text. VesperTV retries the copy's open with pauses of 0, 0.5, 1, 2, 3 and 3 s (`LiveReconnectDataSource.java`, `ATTEMPT_DELAYS_MS`) because "the provider may be restarting".
- Scenario: account with `max_connections` 1, provider ends the stream (B-276): the picture stops with an error after the buffer instead of continuing; with "hide broken channels" the channel can disappear.
- Fix (smallest): treat an open error of a queued copy as a live end (the old path: `LiveTimeshift.reconnect` after 800 ms, counted in `liveEnds`), not as a playback error; or wrap the data source of live progressive items with a few delayed open attempts as in VesperTV.
- Test: JVM test for the decision "error of a copy = live end" in `LiveCopyLogic`. Device (mock provider of T-236 if possible): end the stream and answer the next open once with 403: the channel continues, no dead-link mark.
- Register: B-276, B-032, B-220.
- Certainty: unsure (depends on how panels count a closed connection).

### R-06 – risk – Migration repeats after every start when it keeps failing or the system ends the app

- **Status: skipped (14 Dec 2026). The fix needs a new stored key (attempt counter per playlist): storage format, needs maintainer decision (section 6). The part without a key (do not run while playing) is done in R-07.**

- File: `app/src/main/java/com/ipvio/stream/PlaylistStore.kt:2776`, `:2799-2804`
- What is wrong: `migrationTried` lives in memory only. A migration that fails every time (storage, a list that does not fit beside the shown one, the system ending the app during the parse) runs again 60 s after every start: a full parse and database write on each start, and with a process kill a restart loop for the viewer.
- Fix (smallest): count failed attempts per playlist in a stored value and stop after two or three (needs a new stored key, see "needs maintainer decision"). Without a new key: skip the migration while the device is low on memory (`Mem.heapTight`) or while playing (see R-07).
- Test: JVM test of the attempt rule in `CatalogModeLogic.migrate`. Device: force a failing migration, restart three times: Diagnostics shows the skip from the fourth start on.
- Register: B-282.
- Certainty: confirmed (repeat); likely (harm only when the attempt fails or the app is ended).

### R-07 – risk – The migration runs during playback and drops the screen caches

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/PlaylistStore.kt:2793-2794` (only `delay` and `Calm.await`), `:1882-1883` (`releaseCaches` when a list is shown)
- What is wrong: 60 s after the start the migration parses the whole stored list and writes the database while the viewer may be watching. Because the shown list is not empty, `buildOnce` calls `releaseCaches` (home data, search index, library match, facet and count caches) and, when the first window read fails, `releaseGuide` too. On weak boxes this costs CPU and memory during playback (stutter) and makes home rows and search rebuild afterwards.
- Fix (smallest): wait until `AppNav.playing` is false (and check again before the parse), and do not release the caches for a migration (it does not replace the shown list).
- Test: JVM test of the gate. Device: start a channel right after app start, keep watching for 3 minutes on a weak box: no stutter at the migration; Diagnostics shows the migration only after the player was closed.
- Register: B-282, B-035.
- Certainty: likely.

### R-08 – risk – Migration may write a quarter window as the stored list

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/PlaylistStore.kt:1981-1987` (quarter budget), `:2832` (`writeCache` with the window), `:2833` (`afterStore`)
- What is wrong: during the migration the shown whole list is still in memory, so the window read may fall back to a quarter of the budget. `migrateFromStored` still writes that window to `pl_<key>.bin` and sets the marker. If the system ends the app between `writeCache` and the marker, the next start reads the quarter list in the memory mode (titles missing until the next refresh). With the rollback switch `EVERY_PLAYLIST = false` the same happens for every migrated playlist.
- Fix (smallest): in `migrateFromStored`, stop without writing when `b.quarter` is true (the next start tries again with more free memory).
- Test: JVM test (pure rule "a quarter window is not stored by a migration"). Device: hard to force; review only.
- Register: B-282, B-053.
- Certainty: likely.

### R-09 – risk – Frame rate set by the probe is lost when the video surface is created again

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/FrameRateProbe.kt:41-60`, `:70-77`
- What is wrong: the probe sets the rate once per stream (`state.done`). When the `SurfaceView` gets a new surface (back from the home screen within the 8 s before the decoder release, picture-in-picture, the player view built again), Media3's `VideoFrameReleaseHelper.onSurfaceChanged` writes its own value to the new surface with `forceUpdate` (0 for a stream without a declared rate). The probe never sets its rate again, so the TV falls back to its default mode for the rest of the stream. There is no conflict otherwise: for such streams Media3's own value is 0, it does not clear on pause, and for streams with a declared rate the probe stays out.
- Fix (smallest): remember the last rate for the current format and set it again on `onRenderedFirstFrame` (called after a new surface) when it differs from `applied`, or listen for the surface (`SurfaceHolder.Callback.surfaceCreated`).
- Test: JVM test of the "set again" decision. Device: 25 fps live `.ts` channel on a 50/60 Hz TV with "Adapt frame rate" on, press Home and come back within 5 s: the TV is in 25/50 Hz again.
- Register: B-275.
- Certainty: likely.

### R-10 – risk – Root list collectors compare the whole channel list twice each, eight times

- **Status: skipped (14 Dec 2026). Risk unclear, no measurement. `PlaylistStore.rawChannels` is a `mutableStateOf` with structural equality, so a refresh with an equal list does not notify and no collector runs; only a changed list (or a changed filter) makes each collector compare twice. Whether `snapshotFlow` already drops equal values could not be confirmed here (no Compose sources offline), and without that guarantee removing `distinctUntilChanged()` could restart the heavy list jobs (genre detection, language index) on equal lists. Left as it is; measure with the `Frames:` line first (B-273).**

- File: `app/src/main/java/com/ipvio/stream/MainActivity.kt:322-326`, callers `:415`, `:481`, `:488`, `:490`, `:492`, `:495`, and the effects keyed on `AppNav.openChannel`, `RemoteHub.playReq`, `RemoteNav.request`
- What is wrong: each `LaunchedOnList` builds its own `snapshotFlow { PlaylistStore.channels }`, which already drops equal values with `==`, and then adds `distinctUntilChanged()` (a second `==`). A refresh that brings a new list with the same content (the common case) makes every collector walk the whole list twice on the main thread (data class `equals` per item): about 16 full passes instead of about 6 before T-263 (one per `LaunchedEffect(all)` key and `remember(all)`). On 200k items this can cost hundreds of milliseconds on a weak box.
- Fix (smallest): drop `distinctUntilChanged()`, and share one flow for all collectors (one `snapshotFlow` in the root, `shareIn` or a single collector that fans out), so the list is compared once per change.
- Test: JVM test not practical (Compose); a pure count test of a shared fan-out helper is possible. Device: big list, refresh without changes, watch the `Frames:` line (B-273): no janky window at the end of the refresh.
- Register: B-277, B-273.
- Certainty: likely (cost not measured).

### R-11 – risk – Title grid of the category page can open scrolled down after the titles change

- **Status: fixed (code path confirmed; device behaviour of the keyed grid not seen)**

- File: `app/src/main/java/com/ipvio/stream/CategoriesScreen.kt:523`, `:532` (new id keys), `:375` (`prev = fromDb ?: prev0`), `:382` (portal prefetch)
- What is wrong: with keys, a lazy grid keeps the first visible item in place when items are inserted before it. Before T-266 the grid used index keys and stayed at the top. The grid of a category changes while it is on screen: the portal prefetch after 600 ms puts the newest titles in front (`takeLast(40).reversed()`), and in the database mode the database preview replaces the memory preview. The grid then shows the old first title at the top and the new ones above the visible area.
- Fix (smallest): when `prev` changes while the grid has no focus, scroll it back to the top (`previewState.requestScrollToItem(0)`); keep the keys for the focused case.
- Test: device: Stalker portal, Movies > Categories, list view, stay on a category for one second: the grid shows the first title at the top. Database-mode playlist: the same.
- Register: B-001, B-002, B-281.
- Certainty: unsure (depends on whether the old first title is in the new list, which is the normal case for the portal prefetch).

### R-12 – risk – A quick double press can be swallowed

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/HeldKeyLogic.kt:43-50`
- What is wrong: a key-down within 90 ms of the key-up of the same key counts as a repeat, and a repeat within 110 ms of the last let-through press is swallowed. A fast double tap (down, up after 40 ms, down again after 60 ms) is 100 ms after the first press, so the second press is lost. The KDoc says a single press is never swallowed.
- Fix (smallest): let the first quick re-press after a let-through press always pass, and throttle only from the second quick re-press in a row (remotes that fake a hold send a long series), or lower `REPEAT_GAP_MS` to about 40 ms.
- Test: `HeldKeyLogicTest`: down 0, up 40, down 100 passes; a series of down/up pairs with 0 ms gaps is throttled to one step per 110 ms.
- Register: B-280.
- Certainty: confirmed (logic); how often viewers press that fast is unknown.

### R-13 – risk – Edge wrap still fires on remotes that send a held arrow as new presses

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/LiveTab.kt:371-372` (category column), `:627-629` (channel list)
- What is wrong: the wrap at the first and last row is guarded by `repeatCount == 0`. On the remotes T-265 targets (a held key arrives as new presses with `repeatCount` 0), holding Down runs to the last row and wraps to the first row and keeps going. The tracker already knows these are repeats, but the wrap is decided before it is asked.
- Fix (smallest): add a read-only `isRepeat(keyCode, repeatCount, nowMs)` to `HeldKeyLogic.Tracker` and use `!isRepeat(...)` instead of `repeatCount == 0` in the two wrap conditions. Left back to the category stays on `repeatCount == 0` (an action key must not be lost).
- Test: `HeldKeyLogicTest` for `isRepeat`. Device: Fire TV remote and an Android TV remote, hold Down in the Live channel list: it stops at the last row; a single press on the last row wraps.
- Register: B-003, B-280.
- Certainty: confirmed (code); existed before T-265 for such remotes.

### R-14 – risk – Provider errors of a streamed Xtream load run the whole load a second time

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/PlaylistStore.kt:1723-1741` (`orNull` turns every failure into the file path), `app/src/main/java/com/ipvio/stream/XtreamPipeLogic.kt:47-58`
- What is wrong: when the producer fails with a `PlaylistError` (login refused, the provider did not deliver the channel list, no entries), the consumer gets `PipeBroken`, `orNull` reports it and returns null, and the file path loads the same list again through the API. The second attempt fails the same way: two full loads, two failed logins (some panels block an address after repeated failed logins), twice the wait.
- Fix (smallest): in `buildStreamed`, rethrow when the failure (or the `PipeBroken` cause) is a `PlaylistError`; keep the fallback for I/O, parse and storage errors.
- Test: `XtreamPipeTest`: a producer failing with `PlaylistError` gives that error, not null. Device: Xtream login with a wrong password after a first good load: one error, Diagnostics shows one login attempt.
- Register: B-284.
- Certainty: confirmed (code path).

### R-15 – risk – Category list requests are not limited by the connection gate

- **Status: fixed (confirmed in code; whether panels count API calls as connections is unknown)**

- File: `app/src/main/java/com/ipvio/stream/XtreamApi.kt:57-63` (`text`), `:109-111` (`categories`), `:150-158` (`stream` with the gate)
- What is wrong: only `stream()` takes a permit. `categories()` (through `text()`) runs without one, and the movie and series jobs ask their category lists while the channel part holds permits. With `max_connections` 2 three requests can run at once, with 3 up to five. No deadlock: no thread waits for a future while it holds a permit, and permits are released in `finally` (also on interrupt and cancel).
- Fix (smallest): take the same permit around the call in `text()` (it is never called while a permit is held).
- Test: JVM test with a fake gate counting the most permits in use. Device: account with `max_connections` 1 or 2, refresh: Diagnostics `Xtream: ... refused or repeated` stays at 0.
- Register: B-283.
- Certainty: unsure (most panels count streams, not API calls).

### R-16 – risk – Duplicate favourite categories crash the Favourites page

- **Status: fixed (defensive: the crash path is confirmed, a stored duplicate was not traced)**

- File: `app/src/main/java/com/ipvio/stream/HomeScreen.kt:1054-1055`, `app/src/main/java/com/ipvio/stream/CatFavs.kt:14`, `:20`
- What is wrong: the rows use `key = "fc:$g"` for each name in `CatFavs.list`. `CatFavs.reload` (after the live sync) reads the stored text as it is, without removing duplicates. A duplicate name gives a duplicate key and the lazy list throws. T-266 changed this key but did not make it unique. The same risk existed before (`"fc$g"`).
- Fix (smallest): `CatFavs.list.filter { it in liveP }.distinct()` before the rows.
- Test: JVM test not needed beyond `LazyKeysLogicTest`; device: not reproducible without a synced duplicate.
- Register: B-281.
- Certainty: unsure (whether the sync can store a duplicate was not traced).

### R-17 – risk – T-273 retries answers that will not change

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/XtreamApi.kt:321-341`, `app/src/main/java/com/ipvio/stream/XtreamWorkersLogic.kt:33`
- What is wrong: `ask` retries every `PlaylistError` twice, also a refused login (401, 403) and a missing address (404). Each category then needs three answers before the load fails, with 0.4 and 1.2 s pauses, and the provider sees three refused requests per category.
- Fix (smallest): retry only I/O errors, 5xx and 429; pass a permanent HTTP answer on at once (`isPermanentHttp`).
- Test: `XtreamWorkersLogicTest`: `retry` is false for 401, 403, 404.
- Register: B-283.
- Certainty: confirmed.

### R-18 – improvement – One log line per timestamp jump can flood the log

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/TsSpliceExtractor.kt:44`
- What is wrong: a stream with broken timestamps can produce a jump on many samples; each one posts a `Diag.note` to the main thread, and each note copies the log list.
- Fix (smallest): at most a few notes per connection, then one summary line with the count.
- Test: JVM test for the limit in `TsSpliceLogic`.
- Register: B-278.
- Certainty: confirmed (path); such streams are rare.

### R-19 – improvement – Fake-repeat remotes do not get the instant hold jump

- **Status: fixed (14 Dec 2026, after the maintainer said the scroll animation is not important). `LiveHold.lastRepeat` is set when `HeldKeyLogic.Tracker.isRepeat` says so. No new test: `isRepeat` is covered by `HeldKeyLogicTest` (R-13).**

- File: `app/src/main/java/com/ipvio/stream/LiveTab.kt:633`
- What is wrong: `LiveHold.lastRepeat` is set only for `repeatCount > 0`, so on remotes that send a held key as new presses the list still animates each step (the reason `holdJump` exists).
- Fix (smallest): set `LiveHold.lastRepeat` when the tracker classifies the press as a repeat (needs `isRepeat` from R-13).
- Test: covered by the `isRepeat` test of R-13. Device: hold Down on such a remote: the list jumps row by row without a running scroll animation.
- Register: B-280, B-279.
- Certainty: confirmed.

### R-20 – improvement – The frame rate probe ignores the playback speed

- **Status: fixed**

- File: `app/src/main/java/com/ipvio/stream/FrameRateProbe.kt:47`, `:70-77`
- What is wrong: the probe also runs for movies and episodes whose format declares no rate. Media3 asks for `frameRate * playbackSpeed`; the probe asks for the content rate at any speed (1.25x to 2x in the speed menu).
- Fix (smallest): skip the probe when `player.playbackParameters.speed != 1f`, or multiply as Media3 does.
- Test: JVM test of the rule. Device: not needed.
- Register: B-275.
- Certainty: confirmed.

### R-21 – improvement – Read errors of a live progressive stream could end the item and use the queued copy (VesperTV)

- **Status: skipped (14 Dec 2026). Large change in the player core (port of `LiveReconnectDataSource` and `TsResend`), listed under "needs maintainer decision". Not done.**

- File: `app/src/main/java/com/ipvio/stream/PlayerScreen.kt:114-137` (data source chain)
- What is wrong: with T-267 a server-side end continues on the copy, but a dropped connection (read error) still restarts in place (in-place retry, resend, R-04). VesperTV wraps live progressive sources in `LiveReconnectDataSource`: a lost read ends the item cleanly, the copy takes over with a playlist boundary (it absorbs the timestamp jump), and the copy's open is retried with short pauses (R-05).
- Fix: port `LiveReconnectDataSource.java` (and `TsResend.java`) from `third_party/video_player_android/android/src/main/java/io/flutter/plugins/videoplayer/`, only for the main player's live progressive items.
- Test: JVM tests ported with them (`TsSpliceTest`, the resend cases). Device: Wi-Fi drop during a live `.ts` channel: no loading circle, no repeated seconds.
- Register: B-276, B-278, B-032.
- Certainty: likely (larger change in the player core).

### R-22 – improvement – Database writer: several rows per INSERT

- **Status: skipped (14 Dec 2026). Listed under "needs maintainer decision": the gain on Android is not measured (VesperTV measured sqflite on Linux) and it changes the database write path of every playlist. Measure first with the "database written" line of `SpeedLog`.**

- File: `app/src/main/java/com/ipvio/stream/CatalogWriter.kt:29-32`
- What is wrong: one compiled INSERT per title inside a transaction. VesperTV measured about 40 % less database time with 100 rows per INSERT (`dev-notes/catalog-save-speed.md`, table "many rows per INSERT"). Their numbers are from sqflite on Linux; Android's native SQLite may gain less. Now that every playlist goes through the database (T-272), the write time counts for every refresh.
- Fix: measure first (S7 "database written" line of `SpeedLog`); if the write is a large share, batch rows (for example 50 per statement, within SQLite's variable limit).
- Test: JVM test for the statement builder; device timing in Diagnostics before and after.
- Register: B-282.
- Certainty: unsure (gain not measured on Android).

### R-23 – improvement – Live buffer reserve (VesperTV)

- **Status: skipped (14 Dec 2026). Visible change (later picture after a zap) and possibly a new setting; listed under "needs maintainer decision".**

- File: `app/src/main/java/com/ipvio/stream/OnDemandLoadControl.kt:70-88`
- What is wrong: live channels start and restart after a stall as soon as the delegate's threshold is met. VesperTV's `OnDemandLoadControl` has a live reserve (setting "Live buffer"): live playback starts and restarts only with that much buffered, so short server dropouts play out of the cushion.
- Fix: a live reserve in `VodBufferLogic.reserveUs`; it needs a setting or a fixed value, which is a visible change (see "needs maintainer decision").
- Test: `VodBufferLogicTest`.
- Register: B-274, B-032.
- Certainty: likely (benefit), cost: later picture after a zap.

### R-24 – improvement – Frozen last picture on zap (VesperTV)

- **Status: skipped (14 Dec 2026). Visible design change; listed under "needs maintainer decision".**

- File: player screen zap path (`PlayerScreen.kt`, `LaunchedEffect(cur.url)`)
- What is wrong: VesperTV keeps the last picture of the old channel with a small spinner until the new channel's first frame (`ZapFrameCache.java`, `dev-notes/frozen-zap-spinner.md`). IPVIO already takes stills (`LiveStills`, PixelCopy) and could show the last one during a zap.
- Fix: visible design change, see "needs maintainer decision".
- Test: device only.
- Register: none yet.
- Certainty: unsure (device-dependent, VesperTV notes green frames on some decoders).

### R-25 – improvement – Read-ahead for big movie files (VesperTV)

- **Status: skipped (14 Dec 2026). Large player-core change with memory and connection-count effects; listed under "needs maintainer decision".**

- File: data source chain of the player (`PlayerScreen.kt:114-137`)
- What is wrong: VesperTV downloads big movie files ahead with several connections into a memory ring outside the Java heap (`ReadAhead.java`, `ReadAheadMemory.java`, `dev-notes/read-ahead.md`) because remuxes froze when the source slowed down. IPVIO's buffer is the Java heap only (byte limit up to 64 MB).
- Fix: large change in the player core with memory and connection-count effects (several connections conflict with single-connection accounts); see "needs maintainer decision".
- Test: device only.
- Register: B-274.
- Certainty: unsure.

### R-26 – improvement – Group counts recounted only after a quiet moment (VesperTV)

- **Status: skipped (14 Dec 2026). Unsure, and the review itself says: only if the `Frames:` line (B-273) still shows janky windows in Live TV during a refresh. There is no device data yet, so there is nothing to confirm in code.**

- File: `app/src/main/java/com/ipvio/stream/LiveTab.kt` (category column counts)
- What is wrong: T-264 indexes groups once per list. VesperTV also delays the recount of group counts until 1.5 s without list changes (`dev-notes/tv-guide-speed.md`, `liveGroupCountShown`), which helps while a refresh delivers several lists in a row.
- Fix: only if the `Frames:` line (B-273) still shows janky windows in Live TV during a refresh.
- Test: device timing.
- Register: B-279.
- Certainty: unsure.

## Checked without a finding

- T-267: the copy never opens a second connection in parallel (Media3 1.11.1 `MediaPeriodQueue.shouldLoadNextMediaPeriod` needs a fully buffered loading period with a known duration; a live progressive period gets its duration only in `onLoadCompleted`). Zap, quality switch, rewind, recording and catch-up use `setMediaItem`, which drops the copy. The `STATE_ENDED` path stays the fallback. The T-222 URL checks are unaffected (the copy has the same URI). Background release (B-147): `stop()` keeps both items, resume reconnects the current one. `isCurrentMediaItemLive` is true for TS without a length (`ProgressiveMediaPeriod`: `isLive = !isLengthKnown && seekMap duration unset`).
- T-268: the switch is set in `LaunchedEffect(cur.url)` before `openStream`; other `prepare()` calls reuse the same item and switch value. Media3's `TimestampAdjuster` unwraps the 33-bit PTS; a wrap that still arrives is smoothed like a jump. HLS uses its own extractors (no wrapper); movies, episodes and catch-up have the switch off; files with a length are left alone. A stable offset between audio and video (bad muxing) does not count as a jump (only the newest sample of all tracks counts forward).
- T-269: every `LoadControl` method that Media3 1.11.1 calls is passed on (`onPrepared`, `onTracksSelected`, `onStopped`, `onReleased`, `getAllocator`, `getBackBufferDurationUs`, `retainBackBufferFromKeyframe`, `shouldContinueLoading`, `shouldContinuePreloading`, `shouldStartPlayback`; the deprecated defaults are never called). Live gets no reserve. No hang: the reserve is at most 10 s playout, speed at most 2x, the smallest maximum buffer is 25 s, and the byte cap equals the delegate's target bytes.
- T-270: threading is right (probe state on the playback thread, surface call posted to the main thread). With a `TextureView` the cast gives null and nothing happens; the main player uses a `SurfaceView`. No fight with Media3 for streams with a declared rate.
- T-263 to T-266: every screen that took the list as a parameter reads it in its own scope (`WithChannels`); effects follow list changes. Profile switch, adult filter, ignore and hide produce a new list object, so identity keys and the group index are rebuilt. Category memory by name (B-002) and Left back to the category (B-001, B-003) are unchanged; Left runs before the throttle.
- T-272: no file is deleted or renamed (`CLEANUP_OLD_FILES = false`); `.tmp` of an aborted write is removed; the marker is written only after a successful write; `DbFailed` keeps the memory path for normal loads; the low-storage fallback for a list of unknown size behaves as before T-272.
- T-273: no deadlock (no thread holds a permit while it waits for a future); permits are released in `finally`; an interrupted `acquire` holds nothing.
- T-274: the pipe ends only after the producer's checks (`finish` after `n > 0`); a producer error is seen by the next read even with chunks queued; cancel passes on; the producer is interrupted and joined; the text is the same as on the file path (lone surrogates become `?` as with `OutputStreamWriter`), so the `.m3u.gz` copy is the same.

## Needs maintainer decision (CLAUDE.md section 6)

- R-06: a stored attempt counter for the migration is a new stored key (storage format).
- R-21: porting `LiveReconnectDataSource` and `TsResend` is a large change in the player core.
- R-23: live buffer reserve: visible (later picture after a zap) and possibly a new setting.
- R-24: frozen last picture with a spinner on zap: visible design change.
- R-25: read-ahead with several connections: large player-core change, memory and connection count.
- R-22: only after a measurement; a change of the database write path of every playlist.
- R-04, R-05: the smallest fixes are approved by the rules of the follow-up session (risk in the player core); if the chosen fix is the full VesperTV port, it falls under R-21.
