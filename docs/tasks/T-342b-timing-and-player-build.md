# T-342b Steps b1 to b5: timing of a channel open, one player construction, handover, kept player

- **Status:** b1 to b4 done in code and built by CI, **not device tested properly**; b4 (kept player) is switched OFF by default since the second device run. b5: plan only (below). Part of `docs/tasks/T-342-speed-programme.md` (plan "T-342b"). The maintainer approved b1 and b2 first and b3, b4, b5 on 18 Dec 2026 ("b3, b4, b5 freigegeben", typed in this session).
- Branch `claude/t342b-player-timing`, based on `claude/zen-cerf-oymdgm` (pull request #413, T-342a). Register B-392 to B-395; TESTING T210, T211.

## Goal
- **b1:** measure where the time of a channel open goes (OK pressed, player built, address resolved, first load, first media, first picture) in test builds, so that b3 is decided by numbers.
- **b2:** move the construction of the main player out of `PlayerScreen` into `PlayerBuild.kt` (`buildMainPlayer`), unchanged, so that a later step can build the same player for another screen.

## Files
| File | Change |
|---|---|
| `ChannelOpenPerfLogic.kt` (new) | Pure rules: stage order, `Trace` (marks, summary line), source name from the tab number, numbers read back. No Android imports |
| `ChannelOpenPerf.kt` (new) | Android side, test builds only (`TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)`, the gate of `StartPerf`): `begin`, `mark`, `watch(player)` with an `AnalyticsListener.onLoadCompleted` and a `Player.Listener.onRenderedFirstFrame` |
| `MainActivity.kt` | one line in `start()`: `ChannelOpenPerf.begin(NavState.tab)` for live items, before the Home preview is stopped |
| `PlayerScreen.kt` (protected) | b1: `ChannelOpenPerf.watch/mark(BUILT)` in the `remember` that builds the player, `mark(RESOLVED)` after `resolvedUrl = playUrl`. b2: the old player block replaced by `val built = remember { buildMainPlayer(ctx)... }` and three `val`s. Nothing else |
| `PlayerBuild.kt` (new) | `BuiltPlayer(player, loadControl, tsSplice)` and `buildMainPlayer(ctx)`: the old code, same calls, same order, same comments |
| `ChannelOpenPerfLogicTest.kt` (new) | 7 JVM tests |
| `tools/device-test/t342b-channel-open.ps1/.cmd` (new) | about 10 opens from Home and 10 from Live TV by key events, `SUMMARY.txt` with medians per step |
| docs | three older register markers (HTTP wrapper, `NonIdrHlsMediaSourceFactory(`, `TsSpliceExtractor.Factory(...)`) now point to `PlayerBuild.kt`, the code is the same; register B-392, B-393; `TESTING.md` T210; `CHANGELOG.md`; `WORK_STATE.md` (67); status line in `T-342-speed-programme.md` |

## Decisions
- **One line per open, written at the first picture.** An open that never shows a picture writes nothing (a line with `total=-` would need a timer; not worth it for a measurement). The script counts those as "no line".
- **Stages:** `ok` (`MainActivity.start`, live items only), `built` (after `buildMainPlayer`), `resolved` (after the Stalker resolve or, for a direct address, at once), `load` (first `onLoadCompleted` of any kind: for HLS the playlist, so the provider's first answer), `media` (first completed media load: first segment), `frame` (`onRenderedFirstFrame`). Each value in the line is the time since the last stage seen, so the sum is `total`.
- **Only opens that start in `MainActivity.start` are timed.** A zap inside the player screen has no OK mark and writes no line (marks without an open are dropped).
- **Source:** `NavState.tab` at the OK press: `home` (0), `live` (3), else `tab<N>`. Opens from the Home preview or from a Home row both count as `home`.
- **Where the time shows up:** `ok` to `built` includes the stop of the Home preview and the compose of the player screen; `built` to `resolved` is the effect start (and the portal call for Stalker); `resolved` to `load` is the provider's first answer plus the player's own start; `load` to `media` the segment fetch; `media` to `frame` buffer and decoder start.
- **Gate:** same gate as `StartPerf`. In the release build `begin`, `mark` and `watch` return first thing; no listener is added, nothing is logged.
- **b2 is a pure move.** In the old code `loadControl` and `tsSplice` were two `remember`s before the player's `remember`; now one `remember` builds all three in the same order. The `OptIn(UnstableApi)` on `buildMainPlayer` is only the compile hint (`FrameRateProbe` does the same); the app's lint already disables `UnsafeOptInUsageError`.
- Imports in `PlayerScreen.kt` that the moved block used (`DefaultHttpDataSource`, `DefaultDataSource`, `DefaultMediaSourceFactory`) stay: they may still be used further down; removing unused imports is not part of this task.

## Risks
- `PlayerScreen.kt` is protected. The move is mechanical, but it was **not compiled with Gradle**; CI is the check. Look at the diff of `PlayerScreen.kt` first (one block out, five lines in).
- `AnalyticsListener` and `LoadEventInfo`/`MediaLoadData` are Media3 `@UnstableApi`; `watch` has the opt-in. If the Media3 version in use has other parameter types for `onLoadCompleted` the compile fails in `ChannelOpenPerf.kt` only (unverified: the project uses Media3 1.x, signature `(EventTime, LoadEventInfo, MediaLoadData)`).
- The timing listener is added to every main player in test builds; it only reads events.
- The script's key paths are guesses (see the header of the script); the first run may need `-HomeKeys` / `-LiveTvKeys` changed. Not run by the author.

## Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2): `ChannelOpenPerfLogicTest` 7/7.
- `behaviour-check.sh`, `ui-check.sh`, `english-check.sh origin/dev`, `protected-check.sh origin/dev`, `focus-check.py`: see `WORK_STATE.md` (67).
- **Not run:** Gradle (compile of `ChannelOpenPerf.kt`, `PlayerBuild.kt`, `PlayerScreen.kt`, `MainActivity.kt`), CI, device, the PowerShell script.

## Test steps (maintainer)
**Part A (b1, B-392):**
1. Install the **bench** APK of the CI run of this pull request (artifact `ipvio-stream-bench`) over the debug test app of the same run (playlist stays). Optional: Settings, Home live preview on, write it down.
2. Run `tools\device-test\t342b-channel-open.cmd` (optional `-StickIp <ip>`, `-Opens 10`, `-Note "preview off"`). Do not touch the remote. About 5 to 8 minutes.
3. Send `t342b-channel-open-<date>-<time>\SUMMARY.txt` (plus `phase-home.png` and `phase-live.png` if many opens say "no line").
4. By hand instead: `adb shell setprop log.tag.StartPerf D`, `adb logcat -c`, open a live channel, `adb logcat -d -s StartPerf:D` shows one `channel-open` line.
5. Release build (store APK or the CI release APK): `adb logcat -d -s StartPerf:D` shows nothing after a channel open.

**Part B (b2, B-393), device, by hand (any build):**
1. Open a live channel from Home and from Live TV: picture and sound as before; Back; open another.
2. Open a movie and an episode; resume position works; subtitles and audio language as before.
3. Live channel with live buffer on (rewind works), start a recording and watch it.
4. Settings > Player "automatic frame rate" on: a 50 fps channel switches the TV mode (as before); off: no switch.
5. A Stalker portal channel opens.


## b3 handover and b4 kept player (added 18 Dec 2026)

### What was built
| Part | Where |
|---|---|
| Rules, pure and tested | `PlayerHandoverLogic.kt`: `canTake`, `afterTake`, `previewStopsLoading`, `keepAllowed`, `signature`/`keptUsable`, switch mask |
| Switches | `PlayerHandoverSwitch.kt`: constants `HANDOVER` (b3) and `KEEP` (b4), default ON (pattern of `CatalogSwitch`). Test builds only (pattern of `BbSwitch`): `am start ... --ei ph_off <n>` (or `--es ph_off keep`), or `setprop debug.ipvio.ph_off <n>`; 1 = no handover, 2 = no kept player, 3 = both off. A switch off = today's code path: the Home preview is its own small player and OK stops it; the player is released on Back |
| Preview built like the main player | `LivePreview.kt` (switch on): `PlayerHandover.newPreview` = `buildMainPlayer` (or the kept player) + preview mode: volume 0, audio track disabled, 720p and 4 Mbit/s cap, frame rate OFF, and the preview cap in `OnDemandLoadControl.setPreview` (8 s or 4 / 6 MB, the numbers of `PreviewBufferLogic.homePreview`) |
| Offer on OK | `MainActivity.start`: `if (!PlayerHandover.offer(item, url)) LivePreviewHub.stopNow()` |
| Take | `PlayerScreen`: `remember { PlayerHandover.obtain(ctx, req) }`. Handover only when the preview shows that item and address, did not fail and is not idle; else the preview is stopped and the usual path runs. Preview mode is taken off (the fresh track selection of the player is restored, volume 1, frame rate by the setting) and `applyTrackPrefs()` runs in the screen's effect as for every open |
| State after a take | `PlayerScreen` open effect: `PlayerHandoverLogic.afterTake(playbackState, isPlaying, playWhenReady)` sets `pState`, `buffering`, `playing`, `readyOnce`, `readySince` once (the READY and first-frame events happened before the screen listened). This is the most likely bug of b3; a JVM test covers the rule, the device test must cover the effect |
| Keep | `PlayerScreen` dispose: `PlayerHandover.keep` (stop, clear items, clear surface, volume 1, speed 1x, repeat off, track selection back to the fresh one); else `player.release()` as before |
| Release | `MainActivity.onStop`/`onDestroy`, `Mem.trim`, `DualView` (second picture), the legacy preview, a changed setting signature (buffer mode, learned buffer, tier, frame rate switch, playlists' User-Agent rules), a switch turned off, 1 GB boxes never keep, an error is never kept, and not when the activity is finishing or not started |
| Timing | `channel-open from=<src> path=new\|handover\|kept total=...`. A handover marks `frame` at once (the picture never stopped) |
| Script | `t342b-channel-open.cmd -Compare` runs everything with the switches off (`ph_off 3`) and on (`0`), `-PhOff <n>` once; SUMMARY has medians per path. `-HomeRestSeconds` (default 6) lets the Home preview start before OK |

### Decisions and details
- **No take for:** Stalker (new address per request), catch-up, live buffer (`LiveTimeshift.wanted`), a recording of that channel, other channel or address, a preview without a picture, a failed one. A second picture cannot exist at the moment of OK on Home.
- **Kept player is stopped:** it holds no provider connection. A new Home preview takes the kept player instead of building one.
- **Application context:** players built while a switch is on get `applicationContext`, so a kept player does not hold the Activity. With both switches off the Activity context is used as before.
- **Settings read at build time** are the reason for the signature: the buffer plan (`Mem.loadControl`) and the User-Agent snapshot (`PlayerUaHttp.wrap`). A changed one releases the kept player on the next open.
- **`FrameRateProbe.install`** takes off the probe an earlier screen installed on the same player (weak map), so a kept player does not collect probes.
- **Order at a handover:** `PlayerScreen`'s `remember` runs in the composition; the Home preview's `onDispose` runs when it is applied, later. It skips `stop` and `release` when the player was taken. If the preview was disposed before (a frame earlier), the player is released and idle: `obtain` sees it and builds a new one.

### Risks (not measured, not device tested)
- Compose and Media3 code is compiled by CI only. The handover state rule in `PlayerScreen` is the first suspect if the spinner stays or the banner is missing.
- Re-enabling the audio track after the take: for a muxed TS stream the audio is already in the buffer; for HLS with separate audio renditions the audio may start only after those segments load (a second or more). Device check.
- The preview now uses the main player's source chain (open-GOP HLS, TS splice, retry policy). A preview that played before should still play; one that failed before may play.
- Memory on small devices: the Home preview keeps today's caps; a kept player costs its object memory only (no buffers, no codec). Not kept on 1 GB boxes. A 2 GB box (tier 1) keeps one stopped player: check that nothing else suffers.
- `PlayerScreen.kt` and the player core are protected; the diff is small (obtain, state sync, keep) but must be read first.

### b5 - plan only (not implemented)
The maintainer asked for b5 (guide preview in the player and back to the Home preview). The small safe part does not exist: both directions need new ownership rules for a player that is still running while two screens change.
1. **Guide preview to full screen (B-173).** The guide preview is the second picture (`DualView`, its own `ExoPlayer`, muted, 854x480, `PreviewBufferLogic.secondStream`), shown while the main player keeps playing. The second OK opens the channel full screen. A handover means: the second picture's player becomes the main player and the main player (the old channel) is stopped. That swaps `PlayerScreen`'s `player`, `built`, the `PlayerView`, every listener and every `remember(player)` in a running screen, which `PlayerScreen` is not written for (`player` is a `val`). Needed first: make the player a state of the screen (large change in the protected file) or open the channel in a new `PlayerScreen` with the second picture's player (`obtain` could take it as it takes the Home preview; the old screen must stop its player first: two connections for a moment, which the guide preview already needs).
2. **Back to the Home preview.** On Back the player would keep playing, muted, in preview mode, and the Home preview would pick it up when it shows the same channel (and stop it after a time if not). It needs an owner for a running player between two screens, a timer, and the rule "never two connections" when the viewer opens something else meanwhile. The kept player (b4) is stopped by design; this would be a second, running kind.
3. **Suggested order if wanted:** (a) measure b3 and b4 with `-Compare`; (b) a separate task for the guide preview via a new screen taking the second picture's player (reuses `obtain`, `canTake`, `afterTake`); (c) Back-to-preview only if (a) shows the Home open is the slow one. A switch `GUIDE` in `PlayerHandoverSwitch` and a mask bit are reserved for it; none exists yet.

### Test steps (maintainer), b3 and b4
1. Bench APK of the CI run of this pull request, installed over the debug app (playlist stays). Settings: Home live preview on (note it), on a device with at least 2 GB for b4.
2. `tools\device-test\t342b-channel-open.cmd -Compare -Note "preview on"`: SUMMARY has medians per path for the switches off and on. Send `SUMMARY.txt` and the `*-lines.txt` files.
3. By hand (B-394): rest on a Live TV card in Home until it plays in the big picture; OK: picture keeps running, sound within about a second, no spinner, banner shows. Then: OK before the preview starts; OK on another channel; a Stalker channel; live buffer on; recording running; tunneling on; Back and open again; audio language and subtitle choice; 50 fps channel changes the TV mode (Settings > Player "Adapt frame rate" on).
4. By hand (B-395): channel, Back, another channel (`path=kept` in the timing); movie then Back then movie; speed 2x then Back then a channel (1x); app to the background and back; low memory (`adb shell am send-trim-memory com.ipvio.stream.test RUNNING_LOW`); picture in picture after a kept player; change "Adapt frame rate" and open again.
5. Switch off check: `--ei ph_off 3` (or `setprop debug.ipvio.ph_off 3`): every line says `path=new`, Home preview and player behave as before T-342b.


## First device run (18 Dec 2026) and what changed after it
- Run `t342b-channel-open-20261218-1557`, both modes: only 2 of 20 opens wrote a line each (Live TV only, 0 from Home). Not usable for a comparison. Lines seen: `path=new` total 2.1 and 1.4 s (switches off), `path=kept` total 1.9 and 1.3 s (on); `built` about 20 ms, `resolved` 100 to 140 ms, `frame` 1.2 to 1.9 s, `load` and `media` missing. Two opens per mode say nothing about the effect of b4; they only show that player build (about 20 ms) is not where the time goes, the time to the first picture is.
- **Cause of the missing opens: the script's key paths** (found by the maintainer by hand): after `autotest_home` the focus is on "Watch now" of the big picture (a movie), not on the live row, so OK opens a movie; after Back the Live TV focus jumps to "Recently watched"; `21,20,23` can open the TV guide, where OK sets a reminder (a reminder "4K: ELEVEN SPORTS 1 UHD" 19:15 was set in the test app by the maintainer's retrace).
- **Cause of the missing `load` and `media`:** a live MPEG-TS stream is one load that never completes, so `onLoadCompleted` does not come. Fixed in `ChannelOpenPerf`: the first parsed data (`onDownstreamFormatChanged`) counts as `load`, the first video format as `media`. Not yet run on the device.
- **Done after the maintainer's go (18 Dec 2026):** test-build extra `autotest_open=<n>` (`AppNav.testOpenSignal`, `KeyTestLogic.openIndex`, effect in `MainActivity` after `start`): opens the n-th live channel through the same `start` as OK. The script's second part uses it (channels 20, 21, ...; no keys): `path=new`, then `path=kept` after the first Back. For the handover the Home preview must really play, so the script's Home part walks the Home focus with `-HomeWalkKeys` until the app logs `preview-frame item=<id>` (new, test builds only, from `LivePreview`), then presses OK; opens without a preview are reported as skipped. The Live TV key phase was removed. Run the script with `-Compare` again; no new APK install is needed beyond the one of this PR's new CI run.

## Second device run (18 Dec 2026, 16:44, bench APK of `98b0743`, AFTKM Android 11, 1.5.7, Home preview on)
Files: `t342b-channel-open-20261218-1644` (SUMMARY, `off3-*` = switches off, `off0-*` = switches on). Too few opens for a verdict: Home gave 1 of 10 per mode (9 skipped: no preview picture, the focus search found no live card with a playing preview after the first Back), direct opens 3 and 5 of 10 (the others wrote no line within 12 s).

| Mode | Part | path | opens | total (ms) | built | resolved | load | frame |
|---|---|---|---|---|---|---|---|---|
| off (`ph_off 3`) | Home | new | 1 | 2037 | 309 | 557 | 750 | 421 |
| off | direct | new | 3 | 1205, 1206, 3017 (median 1206) | 76, 19, 21 | 107, 100, 86 | 757, 917, 2658 | 265, 170, 252 |
| on (`ph_off 0`) | Home | handover | 1 | **101** | 101 | - | - | 0 |
| on | direct | new | 1 | 2162 | 26 | 177 | 900 | 1059 |
| on | direct | kept | 4 | 1746, 4679, 5638, 7070 (median 5158) | 13, 72, 13, 15 | 139, 532, 155, 122 | 1119, 2968, 4512, 5845 | 474, 1107, 958, 1088 |

What the numbers allow (and what they do not):
- **Handover (b3):** one open took 101 ms against 2037 ms for a new player from Home. One value per mode: promising, not proven. `built` (101 ms) of a handover is the time to take the preview, take preview mode off and compose the player screen.
- **Kept player (b4):** the player build is about 13 to 26 ms (outliers 76 and 309 ms) in `new` opens; a kept player can save at most that. The `kept` opens were slower in total (median 5.2 s against 1.2 to 2.2 s), but all of it is in `load`, the provider's first answer, and `load` grows with every open in a row in both modes (on: 1119, 900, 2968, 4512, 5845 ms; off: 757, 917, 2658 ms). That is not caused by the player (not by a kept state: the `new` opens show the same growth). Unverified guesses: the provider frees the connection of the previous channel late (the script goes Back after 3 s and opens the next at once), or channels 20 and up answer slowly. The opens without a line (5 of 10 per mode) probably took longer than the 12 s the script waits.
- One `new` open between `kept` ones in the "on" run: the kept player was not used there. Probably released on purpose (a changed buffer setting makes the signature differ, or an error); not verified.
- `frame` (decode to first picture) is 170 to 1100 ms, `resolved` 90 to 180 ms (557 ms once).

Open: more opens (about 30 per mode), spaced out (`-BackSeconds 8`), channels that answer quickly, and a Home part that finds a live card with a playing preview after Back (restart the app per open, or a test extra that starts the Home preview of channel n).


## After the second run (18 Dec 2026)
- **b4 switched off:** `KEEP = false` in `PlayerHandoverSwitch` (maintainer agreed). The player build is 13 to 26 ms, a kept player saves at most that, and the runs showed no gain. The code stays. With it off, `obtain` uses the Activity context and the player is released on Back as before. `ph_off` can only switch steps off, so `-Compare` now compares handover off and on only (path `kept` does not occur; set the constant to true to try it again).
- **Script:** the Home part stops and starts the app before every open (`-RestartSeconds`, default 20) so the focus walk always starts from the same place; defaults 20 opens per part, 20 s wait for a line, 8 s after Back; a skipped open saves a screenshot `skip-<n>.png`. Use `-Opens 30` for a firmer median. Not run.


## Third device run (18 Dec 2026, 19:19, bench APK of `fb63842`/`a5e77cf`, AFTKM Android 11, 1.5.7, Home preview on, 40.5 min)
The first usable run. `ph_off 3` = switches off (b3 handover off, b4 off by constant), `ph_off 0` = b3 on. The Home part restarted the app before every open.

| Part | Mode | opens | total median (range) | built | resolved | load | frame |
|---|---|---|---|---|---|---|---|
| Home with preview | off, path `new` | 11 of 12 | **2547 ms** (1755 to 3170) | 337 | 548 | 1118 | 420 |
| Home with preview | on, path `handover` | 12 of 12 | **234 ms** (144 to 390) | 234 | - | - | 0 |
| direct (`autotest_open`) | off, path `new` | 12 of 20 | 2724 ms | 22 | 87 | 2357 | 240 |
| direct | on, path `new` | 11 of 20 | 1456 ms | 21 | 86 | 1107 | 239 |

Reading:
- **b3 handover works and the ranges do not overlap** (144 to 390 ms against 1755 to 3170 ms): about 2.3 s saved from a playing Home preview, in every one of 12 opens. In the `new` Home opens the player build is 337 ms and the address 548 ms (Home is busy composing); a handover skips both, the provider's first answer (1.1 s) and the decode (0.4 s).
- **What the number does not say:** `frame=+0` is the picture that never stopped. The sound starts later (audio track enabled again), and the spinner, banner and audio language after the take were not measured; they need to be checked by eye (B-394 steps). The screenshots of this run show Home, not the playing preview.
- **Direct opens (no preview) are the same code in both modes** (path `new`); their medians 2724 and 1456 ms differ only by the provider's answer (`load` 2357 against 1107 ms, single opens 0.4 to 7.4 s). So direct opens cannot show an effect of b3 and say how noisy the provider is. Player build there is about 22 ms, resolve about 87 ms, decode about 240 ms: the time is the provider.
- 8 and 9 of 20 direct opens wrote no line within 20 s (provider too slow or the channel does not play): not an app measurement.
- b4 (kept player) was off; see the second run for why.

Open: visual check of sound start, spinner, banner, audio language and frame rate after a handover; a Home preview that is off by default on weak devices means the gain applies only where the viewer switched it on.
