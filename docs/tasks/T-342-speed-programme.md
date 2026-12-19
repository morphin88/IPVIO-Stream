# T-342 Speed programme: what IMD TV and VesperTV do differently

## Goal (maintainer, 18 Dec 2026)

The app must feel instant: a page is there when it opens, a screen change shows at once, a channel change shows the picture at
once, the first start does not wait, search results come without stutter or logic errors. Compare with two open-source apps the
maintainer finds smooth, IMD TV and VesperTV, and bring what makes them fast into IPVIO Stream. Test on a branch first.

## Sources

- **IMD TV** (`majorleeevil/imd-tv`, GPL-3.0, version 1.2.1, shallow clone of 18 Dec 2026): Kotlin, Compose for TV, Room,
  Media3, DataStore, Coil 2, about 31,500 lines. The closest match to IPVIO (same platform, same libraries). Its README: "Speed is
  the primary focus ... tested on budget streaming sticks".
- **VesperTV** (`NoXqc/VesperTV`, GPL-3.0, shallow clone of 18 Dec 2026): Flutter (Dart), ExoPlayer on Android, sqflite. Its
  rendering is not comparable with Compose; its `CLAUDE.md` section "Frame cost on weak boxes" (rules 1 to 20, measured on a
  Homatics box and a Fire TV stick) is.
- **IPVIO measurements already in the repository** (not re-measured here): `docs/quality/fire-tv-t318-compare-2026-12-17.md`,
  `docs/tasks/T-320-home-gpu-cost.md` (sweeps T-320a, T-320b), `docs/quality/fire-tv-gpu-sweep-2026-12-17-1410/SUMMARY-gpu.txt`
  (T-320c bake sweep). Device: Fire TV stick AFTKM, Android 11, 1080p, bench build.

No code was copied from either app. T-342a takes the idea and the four fade stops of IMD TV's `Backdrop` (`ui/vod/VodScreens.kt`);
both projects are GPL-3.0.

## Findings

### 1. Moving on Home: the full-window billboard background is the measured cost

What IPVIO measured on the stick (frame time p95 / GPU p95 in ms, key every 400 ms):

| Run | top (Hero and first row) | rows |
|---|---|---|
| default | 73-77 / 52-56 | 85 / 73 |
| whole billboard background off (mask 16384) | **19-20 / 11-12** | **12 / 18** |
| any single part off (picture, cross-fade, trailer, live preview, SurfaceView, own layer) | no gain | no gain |
| bake candidates (half size, 700 ms rest, live shade, bake waits for keys, all four) | 69-77 | 81-101 |

So the window-sized background as a whole costs about 55-70 ms per frame on the stick, and none of the nine single fixes tried in
T-320 removes it. The arrow-key targets of T-318 (p95 at most 33 ms settled, no frame of 200 ms) are missed only because of it.

What the two other apps do:

- **IMD TV** never puts a picture under the whole window. The VOD screens draw the picture in a 700 x 410 dp box at the top right
  (`Backdrop`, `VodScreens.kt:363`) with one gradient from the left and one from the bottom inside that box; the rest of the page is
  a plain theme colour. No bake, no cross-fade (`AsyncImage` with Coil's defaults), no trailer under the page.
- **VesperTV** measured the same problem in Flutter (rule 19: "Full-screen gradients are expensive on the Homatics: bake them";
  rule 16: the backdrop cuts instead of cross-fading; rule 20: the box's GPU pays per blended full-screen layer). Their fix bakes the
  static decorations at **1/8 size** once, and blends no full-screen layer that moves.

Reading (from the code and the numbers, not proven): IPVIO blends at least one opaque window-sized picture plus shades under a list
that redraws on every key; on this GPU the cost is the full-window work per frame, not one step of it. IMD TV's layout avoids it by
design: the picture covers about half the window and the rest is a clear.

**Action: T-342a** (this branch) measures exactly that layout.

### 2. Opening a channel: IPVIO starts the stream again, IMD TV moves the running player

- **IPVIO:** the Home live preview has its own `ExoPlayer` per channel (`LivePreview.kt:96-120`), muted, at most 720p. OK on the
  channel opens `PlayerScreen`, which builds a second `ExoPlayer` (`PlayerScreen.kt:114-140`) and stops the preview
  (`LivePreviewHub`). The stream starts from zero: new connection, provider answer, buffer of 1.0-1.5 s (`Mem.bufferPlan`), decoder
  start. Every visit to the player builds a new player.
- **IMD TV:** one `PlayerManager` for the app's life (`AppContainer.kt`, `playerManager`). The guide preview and the full screen show
  the **same** player: `PlayerView.switchTargetView(player, oldView, newView)` (`PlayerManager.kt:702-709`). Going to full screen
  keeps the stream playing, so the picture is there at once. The preview draws into a `SurfaceView` ("video goes to a hardware
  overlay, so playing it doesn't redraw the UI", `GuidePreview.kt:88`).

Expected gain (not measured): OK on a channel whose preview already plays shows the picture without the 1.5-4 s start. Zapping
inside the player already reuses one player (no change needed there).

**Action: T-342b** (plan, needs approval: `PlayerScreen.kt` and the player core are protected, CLAUDE.md section 5 and 6).

### 3. Live preview in a TextureView

IPVIO draws the preview into a `TextureView` so the shades can lie over the video; every video frame redraws the window. IMD TV
uses a `SurfaceView`. IPVIO measured the switch (`LIVE_SURFACE`, T-320b): no p95 gain, only the GPU median at the top drops
(39 -> 12 ms with the preview off). Not worth doing alone; it comes with T-342b, which needs a `PlayerView` anyway.

### 4. One store against two

- **IMD TV:** Room is the only store. Screens read what they show through queries (indexes on provider, category, remote id); the
  search keeps folded names per (playlist, kind) and rebuilds them only when Room reports a write to that table
  (`SearchRepository.kt`). A refresh writes only new and changed rows in chunks of 2,000, without one long transaction
  (`CatalogueSync.kt`).
- **IPVIO:** the whole playlist is held in memory (`PlaylistStore`, 3,623 lines: `items`, `shown`, filters, `refilterLater`,
  budget, language question, slim and top-up for reloads) **and** in the playlist database (`CatalogWriter`, `Catalog`, `BrowsePaged`
  since T-108/T-272), plus `pl_<key>.bin`, `pl_<key>.m3u.gz` and the home snapshot. Many screens still filter the in-memory list.
  Two sources for the same titles are where "logic errors" come from (a screen reads the list, another the database), and every
  change re-filters tens of thousands of items.

Not a quick fix and not a rewrite (CLAUDE.md section 2): move one screen at a time to the database, the way Browse already pages
from it. **Action: T-342c** (plan and ADR first).

### 5. What is not a gap

- **Cold start:** 589-889 ms to the first frame, Home rows after 1.1-1.2 s with the snapshot (stick, bench). VesperTV opens after
  4-5 s even with its "Fast startup" (its notes: Fire Stick 4K 14 s -> 5 s). IPVIO's start is already faster; the slow part the
  maintainer feels is moving on Home (finding 1) and the first playlist add (below).
- **Search:** IPVIO has a packed key index of movie and series titles (`SearchKeysLogic`), a typing pause (250 ms) and runs off the
  main thread. IMD TV scans folded names in memory; VesperTV waits 350 ms after typing. Same approach.
- **Playlist database write:** already journal off, `synchronous=OFF`, prepared statements, batches of 5,000, indexes after the
  insert (`CatalogDb`, `CatalogWriter`). The 266 s playlist add in the T-318 runs were measured with the **debug** build (not
  optimised, debuggable ART is several times slower). **Action: T-342d** measures it with the bench build before anything changes.
- **Background work at start:** IPVIO already runs the start queue at background priority and pauses for keys (`BgWork`,
  `pauseForKeys`, T-340). VesperTV does the same (`StartupJobs`: one job at a time, none while the remote moves).

## Plan

| Step | What | Visible to users | Approval |
|---|---|---|---|
| T-342a | Light billboard background (IMD TV layout) as a test-build switch, sweep preset `Light` | no | not needed (test builds only) |
| T-342a2 | If the sweep is close to the 16384 floor: the light background becomes the default (design decision: smaller picture, no trailer under Home, no cross-fade) | yes | **maintainer** |
| T-342b | One player for the Home preview and the full screen, a kept player after Back, measurement first (plan below) | yes (faster) | **maintainer**, protected area |
| T-342c | Screens read the playlist database instead of the in-memory list, one screen per step; ADR | no (same lists) | **maintainer** (large refactoring) |
| T-342d | Playlist add timed with the bench build (`StartPerf` lines exist since T-339) | no | not needed |

Order: a, then a2 or b by the numbers; c runs in small steps behind them; d whenever the stick is set up. Pull request #413
carries T-342a and this plan.

## T-342a - light billboard background (test builds)

### Goal
Measure whether IMD TV's layout (picture in a box at the top right, plain background under the rows) brings Home near the
16384 floor on the stick, before any visible change.

### Files
- `LightBackdropLogic.kt` (new, pure): box size (72 % width, 16:9, the box the live channel already uses in `LiveBackdropBox`), the
  two fade stops, `on(mask2)`.
- `LightBackdrop.kt` (new): the composable. Picture with Coil at the w780 size (`backdropUrl(..., cinema = false)`), two gradients
  made once per size (`drawWithCache`), live channels keep `LiveBackdropBox` (still, logo, muted preview) with the same fades over the
  box. The billboard fade goes into each draw (`CompositingStrategy.ModulateAlpha`), no extra buffer. No bake, no cross-fade, no
  trailer, no cinema view.
- `BillboardPerfLogic.kt`: `BillboardBakeMask.LIGHT_BACKDROP = 16` (second mask `bb_mask2`; the first mask has no free bit worth
  using), `ALL_BITS` 31, name "light backdrop", `lightSweepPairs()`.
- `HomeScreen.kt` (`BillboardLayer`): with the bit, `LightBackdrop` instead of `BillboardBackdrop`. The billboard text
  (`BillboardInfo`) is unchanged.
- `tools/device-test/t320-gpu-sweep.ps1`: `-Preset Light` (0:0, 16384:0, 0:16), bit name.
- Tests: `BillboardPerfLogicTest` (+3 tests, 2 changed lines: `parse("255")` is 31 now, `parse("16")` is 16).

### Decisions
1. **Second mask, bit 16.** `bb_mask2` exists since T-320c and is read only in test builds (`BbSwitch.allowed`); the script already
   sends `--ei bb_mask2`. No new extra, property or parser.
2. **Not one of the bake candidates:** `ALL_CANDIDATES` stays 15, so `-Preset Bake` and its numbers stay comparable.
3. **No trailer under Home with the bit.** The trailer is a full-window video under the page; keeping it would measure the old
   layout again. If a2 is decided, the trailer's place is a separate decision.
4. **Box of the live channel.** Same place for a movie and a live channel, so the screen does not jump between them.

### Risks
- Compose code not compiled here (no Gradle, no Android SDK): `LightBackdrop.kt` and the `HomeScreen.kt` line are checked by CI only.
- The PowerShell script was not run or parsed here (no PowerShell): three lines added in the style of the `Bake` preset.
- Looks: the billboard text sits on the plain background at the left; with very bright pictures the text is still on the plain
  background (the picture starts at 28 % of the width). Readability is a device check (screenshots of the sweep).
- No change to release builds, stored keys, files, formats, dependencies, workflows; `PlayerScreen.kt` untouched.

### Test steps (maintainer)
1. Take the debug and bench APKs of the CI run of this branch.
2. `tools\device-test\t320-gpu-sweep.cmd -Run <CI run id> -Preset Light` (3 runs, about 10 minutes).
3. Compare in `SUMMARY-gpu.txt`: row `0-b16` against `0` and `16384`, parts top and rows. Target: p95 at most 33 ms in rows and at
   most 50 ms at the top, no frame of 200 ms.
4. Look at `shot-m0-b16-top.png` and `shot-m0-b16-rows.png`: title, meta line and description readable; picture in the top right
   box; live channel with its still and preview in the same box.
5. By hand (optional, debug build): `adb shell am start -n <test app>/com.ipvio.stream.MainActivity --ei bb_mask 0 --ei bb_mask2 16`,
   move on Home for a minute, compare with `--ei bb_mask2 0`.

### Test results
- JVM (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle): `BillboardPerfLogicTest` 24/24.
- `behaviour-check.sh`, `ui-check.sh`: see `WORK_STATE.md` (66).
- Not run: Gradle, CI, device, the PowerShell script.

### Status
T-342a done in code on branch `claude/zen-cerf-oymdgm` (from `dev` at `d529e49`, pull request #413), **not built, not device
tested**. T-342b planned (section below), waiting for approval. T-342a2, T-342c, T-342d not started.
T-342b steps b1 to b4 approved (b3 to b5 by the maintainer, 18 Dec 2026) and done in code on branch `claude/t342b-player-timing` (PR #414), **not device tested**: `docs/tasks/T-342b-timing-and-player-build.md`. b5 is a plan only (see the task file), not implemented.

## T-342b - plan: one player for preview and full screen (needs approval)

**Status: plan only, nothing implemented.** `PlayerScreen.kt` and the player core are protected (CLAUDE.md sections 5 and 6); the
maintainer decides each step below before it is built.

### Where the time goes today (from the code, not measured)

OK on a live channel (`MainActivity.start`) stops the Home preview (`LivePreviewHub.stopNow()`, "one connection per login with many
providers"), then `PlayerScreen` builds a new `ExoPlayer` (`PlayerScreen.kt:114-141`: renderers with FFmpeg audio and the sync
wrapper, `OnDemandLoadControl`, the HLS/TS media source chain) and opens the address (`LaunchedEffect(cur.url)`, `openStream`). The
picture comes after: player and decoder start, the provider's answer (often the slowest part, and a Stalker portal asks for a fresh
address first), and 1.0-1.5 s of buffer (`Mem.bufferPlan`). Back releases the player (`onDispose`, `player.release()`), so the next
channel pays all of it again.

The code already has the hook a handover needs: `PlayerScreen` opens a stream only when the player has not loaded that address yet
(`val loaded = player.currentMediaItem?...; else if (loaded != playUrl)`).

### Who gains (honest scope)

- **Handover (b3)** helps only where a preview already plays the channel: Home's big preview (B-042) and, later, the preview in the
  player's TV guide (B-173). The Live TV tab has no preview. On weak devices the Home preview is off by default (B-318), so there the
  handover helps only users who switch it on.
- **A kept player (b4)** helps every open from every list, but saves less (player and decoder start, not the provider's answer).
- **Measurement first (b1)** says which part of the 1.5-4 s is the provider and which is the app. The provider's part no app can remove.

### Steps

| Step | What | Files | Visible | Risk |
|---|---|---|---|---|
| b1 | Timing lines in test builds: OK, player built, address resolved, first byte, first frame (tag `StartPerf`, like T-339); a script runs 10 channel opens from Home and from Live TV | `PlayerScreen.kt` (log lines only), `StartPerfLogic.kt`, new script | no | low |
| b2 | Move the player construction out of `PlayerScreen` into one function `buildMainPlayer(ctx)` returning player, load control and TS switch (`BuiltPlayer`). The same code, moved | new `PlayerBuild.kt`, `PlayerScreen.kt` | no | low (pure move, CI compiles it) |
| b3 | Handover from the Home preview (details below) behind a release switch constant (like `CatalogSwitch`) and a test-build extra to turn it off for A/B runs | `LivePreview.kt`, `OnDemandLoadControl.kt`, `PlayerScreen.kt`, `MainActivity.kt`, new `PlayerHandover.kt` + `PlayerHandoverLogic.kt` | yes: the picture keeps running on OK | medium |
| b4 | Keep the main player after Back (released when the app goes to the background, on memory trim and before a second player starts), so the next open skips player and decoder start | `PlayerScreen.kt`, `PlayerHandover.kt`, `Mem.kt` | yes: faster opens | medium (memory on 1 GB boxes) |
| b5 | Same handover from the guide preview in the player (B-173) and back from full screen to the Home preview | `PlayerGuide.kt`, `LiveTimeshift.kt` | yes | medium |

Order: b1 and b2 together (no visible change), then b3 by the numbers, then b4, then b5.

### b3 in detail

1. **Preview built like the main player.** With the switch on, `LivePreview` takes `buildMainPlayer(ctx)` instead of its own
   `ExoPlayer`, then puts it in preview mode: volume 0, audio track disabled, at most 720p and 4 Mbit/s (`BillboardLogic`), frame rate
   switching off (`videoChangeFrameRateStrategy` OFF, so Home never changes the TV's refresh rate), and a new preview cap in
   `OnDemandLoadControl` (`setPreview(true)`: stops loading above 8 s or the `PreviewBufferLogic.homePreview` bytes, 4 MB / 6 MB), so
   Home uses no more memory than today (T-222).
2. **Offer on OK.** `MainActivity.start` asks `PlayerHandover.offer(item, url)` instead of `LivePreviewHub.stopNow()`. The preview is
   kept only when `PlayerHandoverLogic.canTake` says yes; otherwise it is stopped exactly as today.
3. **`canTake` (pure, JVM tested):** live channel, no catch-up, same item id and same address as the preview, preview not failed and
   not ended, no live buffer wanted and no recording of that channel (`LiveTimeshift.wanted`, `Recorder.isRecording`: they open
   `tap://` instead), no Stalker portal in the first version (the portal gives a new address per request), no second picture.
4. **Take in `PlayerScreen`.** `val built = remember { PlayerHandover.take(req) ?: buildMainPlayer(ctx) }`. After a take: preview mode
   off (volume 1, audio on, caps lifted, preview cap off, frame rate strategy from `AppSettings.autoFps`), then the usual
   `applyTrackPrefs()` (audio language, subtitles, tunneling). `LaunchedEffect(cur.url)` finds the address loaded and does not reopen.
5. **State after a take.** That effect sets `buffering = true` and waits for listener events that already happened (READY, first
   frame). After a take it must read `player.playbackState` and `isPlaying` once and set `buffering`, `readyOnce` and the banner from
   them, or the spinner would stay. This is the most likely bug of b3; a JVM test covers the state rule (`PlayerHandoverLogic`).
6. **The preview lets go.** `LivePreview`'s `onDispose` skips `stop()` and `release()` when `PlayerHandover.taken(player)`. The Home
   preview is disposed after the player screen's `remember` ran in the same composition, so the order is safe; to be checked on the
   device.
7. **Picture surface.** The player moves from the preview's `TextureView` to the player's `PlayerView` (`SurfaceView`); Media3 switches
   the output surface while playing. The preview keeps its `TextureView` (the shades lie over it; T-320b found no gain from a
   `SurfaceView`). Live stills (T-105) unchanged.

### Expected effect and known limits (not measured)

- Picture: keeps running at OK, no black screen. Sound: starts when the audio track is enabled; Media3 re-selects the tracks without a
  new connection, expected well under a second.
- With tunneling on (Settings > Player) enabling it restarts the decoders: a short black picture, still no new connection.
- The preview now uses the main player's media source chain (open-GOP HLS, TS time splice, retry policy): previews that failed before
  may play; a preview that played before should still play (device check).
- One connection to the provider at any time, as today (no second connect at all on a handover).

### Register entries touched

B-042 (Home live preview), B-043, B-225 (preview switch), B-318 (weak-device default), B-173 (guide preview, only with b5), B-257 and
B-275 (frame rate), and the player start entries. b3 gets its own entry with device steps: OK on a previewing channel, OK before the
preview started, Stalker channel, channel with live buffer on, recording running, tunneling on, Back and open again, weak device with
the preview switched on.

### Approval asked

1. b1 and b2 (no visible change; b1 adds log lines and b2 moves code inside the protected `PlayerScreen.kt`).
2. b3 after the b1 numbers (visible: faster start from the Home preview).
3. b4 and b5 later, each on its own.
