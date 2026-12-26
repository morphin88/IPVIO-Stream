# T-623 Release the live buffer in the background

Status: **built, unit tests and debug build run; not device tested.**
Plan P-9 of `T-564-plans-from-the-audit.md` (finding S6-04). Approved by the maintainer, including the change to what can be
rewound after Home.

## Goal
With "Rewind live TV" on, the live buffer must not go on downloading and writing for hours after Home.

## Change
- `BackgroundReleaseLogic.kt`: `BUFFER_DELAY_MS` (5 minutes), `shouldReleaseBuffer`, `mayReconnect`, a diagnostics line.
- `LiveTimeshift.kt`: `park` releases the player's hold and remembers the address; `reconnect` and `reconnectAt` start a
  buffer again instead of preparing the dead `tap://` address. `stop` and `start` forget the parked address.
- `LiveTap.kt`: `LiveTaps.holds`.
- `PlayerScreen.kt`: a second timer next to the one of T-157; `reconnect` does nothing while the buffer is parked and the
  app is in the background.
- `docs/PLAYER.md`.

## Decisions taken
- 5 minutes: the plan says "some minutes"; nothing in the code speaks against it.
- A buffer a recording reads from is released by the player too. The recording's hold keeps it running unchanged, and the
  player does not keep it alive after the recording has ended. On return the player joins it again at the live picture.
- While a recording holds the channel, a portal is not asked for a new address on return (a second login can end the
  recording's connection).
- A buffer that has failed is left alone: it does not download.
- If no new buffer can be made (storage), the channel plays directly from the server.
- The rule also covers a buffer that exists only because of a recording made earlier in the same visit of the channel.

## Acceptance criteria
- Home and back within 5 minutes: as before, what ran before can be rewound.
- After 5 minutes: no download, no writing for the buffer; on return the channel plays at the live picture and a new buffer
  fills.
- A running recording goes on without a gap.

## Risks
- What ran before Home cannot be rewound after 5 minutes, also for a viewer who had paused (approved).
- The timer is a main-thread `Handler`: it does not run while the device sleeps (the buffer does not load then either) and
  nothing releases the buffer if the system has frozen the app.

## Test results
- `./gradlew testDebugUnitTest assembleDebug`: 4540 tests, 0 failures, 0 errors, 2 skipped; `BackgroundReleaseLogicTest`
  11 of 11; debug APK built.
- The calls in `LiveTimeshift` and `PlayerScreen` need a player and a device; only the rules have JVM tests.
- No device test.

## CHANGELOG
- Live TV with "Rewind live TV": when the app stays in the background for 5 minutes, the live buffer is now released, so it
  no longer downloads and writes to storage. On return the channel starts at the live picture with a new buffer; what ran
  before cannot be rewound any more. A short switch away keeps everything, and a running recording is not affected.

## Behaviour register
### B-912 The live buffer is released after 5 minutes in the background (T-623)
- Expected: after 5 minutes in the background the live buffer no longer downloads or writes; on return the channel plays
  at the live picture and can be rewound from there on.
- Marker: `relH.postDelayed(bufferRun, BackgroundReleaseLogic.BUFFER_DELAY_MS)` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (c == null || !start(c, player, back))` in `app/src/main/java/com/ipvio/stream/LiveTimeshift.kt`
- Device test: manual test steps 2 and 5 of T-623. **Not device tested.**

### B-913 A short time away keeps what can be rewound (T-623)
- Expected: back within 5 minutes, the part from before can still be rewound.
- Marker: `const val BUFFER_DELAY_MS = 5 * 60_000L` in `app/src/main/java/com/ipvio/stream/BackgroundReleaseLogic.kt`
- Device test: manual test step 1 of T-623. **Not device tested.**

### B-914 A recording goes on when the buffer is released (T-623)
- Expected: a running recording is complete after more than 5 minutes in the background, and on return the player joins
  its buffer without a second connection.
- Marker: `if (t == null && parkedUrl?.let { LiveTaps.holds(it) } == true) return PortalRetryLogic.Buffer.SHARED` in `app/src/main/java/com/ipvio/stream/LiveTimeshift.kt`
- Device test: manual test steps 3 and 4 of T-623. **Not device tested.**

## Website
Row for `docs/WEBSITE.md`: page about live TV rewind: "After 5 minutes in the background the live buffer is released; what
ran before can then no longer be rewound. Recordings go on." (T-623, not released)

## Manual test steps
Set "Rewind live TV" on. Settings > Diagnostics shows the lines.
1. Play a live channel for 2 minutes, press Home, come back after 1 minute: rewinding reaches the part from before Home.
2. Press Home, wait 6 minutes, come back to the channel: it plays at the live picture, rewinding only reaches back to the
   return. Diagnostics shows "Player: live buffer released after 5 min in the background".
3. Start a recording, press Home, wait 7 minutes, come back: the channel plays, the recording is still running. Stop it and
   play it: no gap.
4. The same with a Stalker portal playlist (one connection).
5. Pause the channel, press Home, wait 6 minutes, come back: it stays paused; Play shows the live picture.
6. Repeat step 2 with Wi-Fi switched off and on again while the app is in the background: no download starts before return.
