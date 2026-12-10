# T-203 – Return to the movie or series page after playback ends (issue #224)

## Goal
When a movie or episode ends, the player stayed on its last frame and the user had to press Back. Wish: return to the movie or series page. No comments.

## Decision (maintainer asked for a decision, 10 Dec 2026)
Always, no new switch. Reason: staying on a frozen last frame has no use; the next-episode card and "next episode automatically" already cover the case where something follows, and a switch would add a setting for a behaviour nobody asked to keep. Nothing is lost: the progress is saved by the same path as Back.

## Change
- `PlayerScreen.kt` (`onEnded`): after the archive and next-episode branches, a movie or episode (`!cur.live`) that ended with nothing to play next calls `onBack()` (the same exit the Back key uses). `endGuard` still prevents a second call. Protected player file: one added branch, no change to retry, buffering or live code.
- Register B-196, CHANGELOG.

## Not changed
Live channels (they reconnect), archive playback (next show or back to live), the next-episode card and its timing, auto-skip of the outro.

## Risks
- A stream that reports "ended" too early (a broken file, a cut-off VOD) now closes the player instead of showing the frozen frame. Before, the user would press Back anyway; the new behaviour is the same destination, one key press earlier. An error does not go through this path (errors show their own message).
- The credits are no longer visible after the end of the video: only the part that played is shown, as before.
- Not compiled or device tested; no JVM test (player wiring, CLAUDE.md section 17).

## Status
implemented, not compiled, not device tested.
