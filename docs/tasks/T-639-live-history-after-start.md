# T-639: a live channel enters the history only when it plays

## Goal

A channel was written to the history when it was opened. Channels that never started were listed under "Recently watched", and "Last
channel" and "Play last channel" could lead to them. Only channels that play are recorded now.

## Change

- `LiveHistoryLogic.kt` (new, no Android imports): when a channel is recorded, and which channel Back returns to.
- `PlayerScreen.kt`: `noteHistory()` when the player is ready, and when it takes over the running Home preview. `switchTo` no longer writes.
- `MainActivity.kt`: `start` writes only movies and series; a live channel is only noted for the private categories (T-563). Back from the
  player goes to the channel opened last, then to the history, so the cursor still returns to a channel that did not play.
- `Nav.kt`: `LastFocus.channel`, in memory only.

## Not changed

Stored names and formats, movies and series, the retries, the messages, `DeadLinks`.

## Acceptance criteria

- [x] A plays, B fails, C plays: only A and C are in the history
- [x] Portal: a channel change that fails records nothing, also while the channel before still plays
- [x] Back from B: the cursor is on B in the channel list
- [ ] Device check (B-964)

## Risks

"Ready" means the player has enough data to start. A stream that gets ready and then shows no picture still counts as played.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-964), `docs/TESTING.md` (T514).

## Test results

- 4,767 JVM tests, 0 failed. Debug build ok. Lint: the 17 existing errors.
- Emulator (Android TV, mock provider and mock portal): the first three criteria, compared with a build without the change.
- Not tested on a device. Not tested: a channel with sound only, the multi view, the simple mode.

## Found on the way, not changed

Live TV > Home has no cursor after Back from a channel that was opened from the search. The next arrow key brings it back. This is the same
without this change and with a channel that plays.

## Status

Implemented; waits for review (player code).
