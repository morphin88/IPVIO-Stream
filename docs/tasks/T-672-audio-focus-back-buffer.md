# T-672 Audio focus for the main player and instant short rewind (#585)

Status: implemented on `claude/issue-585-audio-focus-rewind`; player change approved by the maintainer. **Not device tested.**

## Goal

A jump back of about 10 s in a movie, episode or catch-up show starts without loading again. The player and another app do not play over each other.

## Decisions (maintainer, 2026-12-28)

| Question | Decision |
|---|---|
| Live TV on a short focus loss | pause, resume by itself (as for movies) |
| Short notice that allows ducking | lower volume |
| Back buffer per memory tier | off / 15 s / 30 s |

## Affected files

`PlayerFocusBufferLogic.kt`, `BackBufferSource.kt` (new), `Mem.kt`, `OnDemandLoadControl.kt`, `PlayerBuild.kt`, `PlayerHandover.kt`, `PlayerScreen.kt`, `DualView.kt`.

## Acceptance criteria

See B-1010.

## Risks

- `BackBufferSourceFactory` wraps every media period of the main player on devices with 1.5 GB or more.
- On 1.5 to 3 GB the back buffer takes memory from the byte limit of the forward buffer.
- Behaviour of voice assistants differs per device; only a device test shows it.
- Not covered: the extra picture is not lowered during ducking; the multi view has no audio focus handling.
- A live reconnect during a short focus loss opens the stream again and may ask for the focus back (unverified).

## Documentation

CHANGELOG, B-1010, TESTING T570, PLAYER.md, WEBSITE.md.

## Test results

`PlayerFocusBufferLogicTest` and the build run in CI only. Device test open.
