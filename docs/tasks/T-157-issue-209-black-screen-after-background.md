# T-157 – Issue #209: black screen after returning to the app on a 2 GB TV (ION out of memory)

Status: **plan approved by the maintainer (player core). Implemented, not built, not device tested.**

## Report
App 1.5.4, TCL Smart TV Pro (Android 12, 2 GB RAM, Amlogic). After Home and a return a little later the whole window stays black; the process is alive, the activity is resumed and focused, nothing is drawn. Log at the return: `E/ion: ioctl c0184900 failed with code -1: Out of memory` (three times). While black: PSS about 220 MB (Java 62, native 51, GL 41), 630 MB available, about 120 MB CMA free. After a force stop CMA free was about 218 MB and the app drew again. Not reported: what the app was showing when Home was pressed.

## What the code does (verified)
- `MainActivity.onStop()` only stops live sync; `onTrimMemory` calls `Mem.trim` from `TRIM_MEMORY_RUNNING_LOW` (10) upwards, so also at UI_HIDDEN (20): it clears the Coil memory cache and the metadata, EPG and screen caches. These are Java-heap caches, not ION/CMA buffers. The system trims the app's own GL caches at UI_HIDDEN by itself.
- `PlayerScreen.kt:855-875`: on `ON_PAUSE` the player is only **paused** (`player.pause()`, progress saved). On `ON_STOP` only `foreground = false`. The ExoPlayer instance, its video decoder (MediaCodec) and its surface stay allocated for as long as the app is in the background. On `ON_RESUME` it plays again.
- `LivePreview.kt` and `TrailerPreview.kt` stop their player on pause (`resumed = false`), so the home-screen previews are not the holder (by reading; not measured).
- So the one component that keeps decoder buffers (ION/CMA on Amlogic) while the app is in the background is the full player, when it was open at Home. That it is the holder here is **unverified**: the report does not say whether a video was open, and no `dumpsys meminfo` category (Graphics, EGL, GL) is given for the black state.

## Cause (hypothesis)
A paused full player keeps its hardware decoder and buffers. On a 2 GB box with a small CMA pool, the window buffers needed when the activity comes back cannot be allocated from the rest, the draw fails silently, and the window stays black.

## Plan (needs approval: player core)
1. **Release the decoder in the background (small).** In the `LifecycleEventObserver` of `PlayerScreen.kt`: on `ON_STOP`, after a delay of a few seconds that `ON_START` cancels (so a quick app switch is not affected), release the decoder by stopping the player (`player.stop()`, keeping the media item and position). On `ON_START`/`ON_RESUME` the existing "resumeAfter" path prepares and plays again (live: seek to the live edge, as today after an error). Only when the player screen is open; the home, browse and settings screens are not touched.
2. **Diagnostics first or together.** One line in Settings > Diagnostics when the app returns from the background: foreground screen (player or not) and whether the decoder was released. No numbers about other apps.
3. Not planned: restarting the activity on a black frame (cannot be detected reliably from the app), a "close the app when leaving" setting (visible new setting; can follow if 1 is not enough).

Files: `PlayerScreen.kt` (observer only), a small pure `BackgroundReleaseLogic.kt` (delay and decision, JVM test), `docs/BEHAVIOUR-REGISTER.md`, CHANGELOG.

## Risks
- Player core. Returning after more than the delay re-prepares the stream: a short buffering instead of an instant picture; for live TV the position jumps to the live edge (the same as after a network error today).
- Video files: the position must survive `stop()` (saved by `saveProgress()` on pause; to be checked on a device).
- Needs a device test on a low-memory TV; not testable here.

## Questions to the reporter (can be asked before approval)
1. What was on screen when you pressed Home: live TV, a movie, or a menu?
2. While black: `adb shell dumpsys meminfo com.ipvio.stream` (the "Graphics", "EGL mtrack" and "GL mtrack" lines) and `adb shell dumpsys media.codec` (is a codec still held?).
3. Does it happen when you press Home from the home screen with no video open?

## Tests and checks
None run (no code changed). Gradle and device tests are not available here.

## Implemented
| File | Change |
|---|---|
| `BackgroundReleaseLogic.kt` | new, pure: delay (8 s), `shouldRelease`, `onResume` (NONE, PREPARE, RECONNECT_LIVE), diagnostics texts |
| `PlayerScreen.kt` | lifecycle observer only: `ON_STOP` posts the release after the delay, `ON_START` cancels it; the release saves progress and calls `player.stop()` (playlist and position stay); `ON_RESUME` prepares again (live without archive: `LiveTimeshift.reconnect`, as the stall watchdog does); the pending callback is removed on dispose |
| `BackgroundReleaseLogicTest.kt` | 7 tests |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md` | B-147, entry |

Not changed: data source chain, load error policy, the watchdog (it only acts on BUFFERING with playWhenReady, which a paused player does not have), the home previews.

## Checks
- JVM tests `BackgroundReleaseLogicTest`: 7 of 7 passed (Kotlin compiler from Gradle).
- Not run: Gradle build, Lint, device test. `PlayerScreen.kt` compile is therefore **unverified** (names checked by reading: `Handler`, `Looper`, `Diag.note`, `LiveTimeshift.reconnect`, `cur.archive`, `retries` all exist in the file or project).

## Open
- To be confirmed on a device: that `stop()` keeps the position for movies and that the black screen no longer appears on the 2 GB TV.
- Not confirmed that the player was the holder (reporter questions above).
