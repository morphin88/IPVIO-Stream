# T-543 The player's retry path (audit findings S4-02, S4-03, S6-02, S6-03, S6-06, S6-07, S6-11, issue #504)

## Goal
- An automatic reconnect of a Stalker portal stream uses a new address instead of the one that has just failed.
- A live channel that never starts shows the existing message and buttons after a few rounds. The retries go on behind them.

## Cause
Every automatic reconnect loaded the same media item again: after an error, a stall, a stream end, the return from the background and a
new network. A portal address is valid only briefly, so all rounds went to an address that could not work any more (up to 357 requests,
#504). Nothing decided when the viewer gets the buttons: a channel that answers 5xx to everything reached them after about 21 minutes,
with "Rewind live TV" never.

## Change
1. **New address per round (S4-02, S6-02).** For a `stalker://` item each automatic round asks the portal once, then opens the stream.
   Same pauses, same number of retries. A movie goes on at its place, a paused title stays paused. The answer is dropped when the viewer
   has moved on (`cur.url`, `openTick`) or when the fault is gone. No address = the round has failed, the next one follows.
   Streams without a portal reconnect as before.
2. **Portal = own provider (S4-03).** A portal stream is judged by the address the portal gave and counts as the own provider: 401/403
   on a live channel gets the quiet retries of B-396, no useless browser retry, and the login text at the end.
3. **Buttons in time (S6-03).** A live channel that was never ready shows "Try again" and the other buttons from the third round on.
   No number of T-489 was lowered, no text is new.
4. **Stuck live connection (S6-06), changed from the proposal, see "Decisions".**
5. **Stream end (S6-07).** After 30 ends in a row: "The provider has stopped sending data." with the buttons, and a line in Diagnostics.
   Before, the player stood still without a word.
6. **A planned reconnect checks its reason (S6-11).** It runs only when it is the last one planned, the title and `openTick` are the same
   and the fault is still there. So a stream that plays again is not started a second time.
7. **"Rewind live TV".** The first round keeps the buffer, so a short break does not lose what can be rewound. From the second round on
   the portal is asked and a new buffer starts. A buffer that a recording uses too is never replaced.
8. **Focus.** Buttons that appear or go leave the cursor of an open menu, list, guide or bar where it is.

## Affected files
`PlayerScreen.kt` (retry, watchdog, stream end, network callback, return from background, focus of the message box), `LiveTimeshift.kt`
(reconnect only), `LiveRecoverLogic.kt`, `PlayerRecoveryLogic.kt`, `PortalRetryLogic.kt` (new); tests `LiveRecoverLogicTest`,
`PlayerRecoveryLogicTest`, `PortalRetryLogicTest` (new). No stored data, no texts, no layout.

## Decisions for the maintainer
- **S6-06 is not done as proposed.** Stopping the player in every 10-second round would end slow channels: the first data may take 15 s
  (read timeout) and the largest buffer setting fills for 16 s. A live connection without a picture is replaced only once it is 30 s old
  (`LiveRecoverLogic.OPEN_MS`).
- **Buttons for every live channel that never starts**, not only for portals. The first "Connection stalled" message came after 10 to 15 s
  before as well, so S6-03's "48 s without a message" holds only for the server error text.
- **A channel that had already played** keeps its quiet retries. It gets the buttons only when a stall outlasts "Automatic retries"
  (normal: 50 rounds).
- **Simple Mode:** a channel that never starts now shows the friendly message and goes back to the tiles after 6 s (existing mechanism of
  T-489) instead of staying black.

## Acceptance criteria
Tests below pass; device steps of B-823.

## Risks
- Player core. To take it back, revert the one commit; nothing is stored.
- A portal gets one more small request per failed round (two when it refuses, the existing repeat in `StalkerApi`).
- That a new address ends the 520 of #504 is **not proven**. If the server refuses every address, the viewer now gets the buttons.

## Not done
- 401, 403, 404 and 410 on a portal **movie** stay final without a new address (same number of retries as before). "Try again" fetches one.
- A portal that hangs at the **first** opening of a channel: T-542.
- While a portal channel is asked for after a zap, the stream before still plays. If exactly that stream buffers and recovers in this
  moment, the new channel counts as "was ready" and gets its buttons late. Rare, existed before, not changed.

## Test results
- `testDebugUnitTest assembleDebug`: 3,806 tests, 0 failed, 2 skipped (before: 3,781); debug APK built. New: 4 tests in
  `LiveRecoverLogicTest`, 6 in `PlayerRecoveryLogicTest`, 15 in `PortalRetryLogicTest`.
- The real `PlayerScreen` on Robolectric against a local portal and stream server (throwaway copy, not in the repository). The seconds
  come from a simulated clock. "Before" is the start commit; "-" = not run there.

| Scenario | Before | After |
|---|---|---|
| Portal channel, stream answers 520 | one address, no buttons in 75 s | 5 addresses in 75 s, buttons after 48 s, cursor on "Try again" |
| Same, TV guide open | cursor stays | cursor stays, keys work after closing |
| Channel without a portal, 520 | 32 requests in 75 s | 32 requests, times within 0.2 s; buttons after 47 s |
| Portal channel, 403 | one address, final error after 1 s with the text for a foreign server | 5 tries with 5 addresses, then the login text |
| Portal movie breaks at 20 s | old address, final error after 71 s | new address, goes on from the same byte |
| Server ends the live stream again and again | silent after 31 streams | message and buttons after 31 streams |
| Portal gives no address in two rounds | - | goes on with the next address |
| "Rewind live TV" on, 520 | - | new address from round 2, buttons after 51 s |
| Zap while the portal is asked | - | nothing opens for the channel left behind |
| Portal movie, Home for 20 s, back | - | new address, plays on, not from the start |

- Pictures of the player before and after (`shots.sh`: live, movie, menu, channel list, zap; 15 pictures): only clock times and the
  angle of the loading circle differ.
- behaviour-check: 1808 markers, 2 missing, both of B-220 and by design; the replacements are below and were checked against the code.
  protected-check no change; ui-check 0 over baseline; focus-check 0; untranslated-check 0; english-check 0 texts, 1 code line (an
  existing German text key used a second time).
- Not proven: any device or emulator, a real portal, a new network (`onAvailable`), a live channel after the return from the background,
  a buffer shared with a recording, a paused title during a reconnect, Simple Mode. These are read in the code only.

## Status
Done in code, waiting for device test.

## Texts for the shared files

### CHANGELOG.md
- Player (T-543, B-823, issue #504, protected area): when a channel or movie of a Stalker portal breaks off, the automatic retries now ask the portal for a new address each time. Before, they repeated the old one, which is valid only briefly. A movie goes on at its place. Whether this ends error 520 of the report is not proven.
- Live TV (T-543, B-823, protected area): a channel that does not start shows "Try again" and the other buttons after about 30 to 50 seconds instead of about 20 minutes, also with "Rewind live TV" on. The app keeps trying behind them. When a server ends a stream 30 times in a row, the player says so instead of standing still. Tried with a test server, not device tested.

### docs/BEHAVIOUR-REGISTER.md, new entry
### B-823 Automatic retries: new portal address, message and buttons in time (T-543)

- Expected (portal): after an error, a stall, a stream end, a new network or the return from the background, a channel, movie or episode of a Stalker portal asks the portal for a new address once per round and goes on there. Movies and episodes go on at the same place, a paused title stays paused. Number and pauses of the retries are those of B-032 and B-396. When the portal gives no address, the round counts as failed. After a zap, another source or "Try again" an answer that comes late opens nothing. A portal stream counts as the own provider (401/403 as in B-396). Streams without a portal reconnect to the same address as before.
- Expected (live, every provider): a channel that was never ready shows the message with "Try again", "Previous channel" (when there is one) and "Back" from the third round on; the retries go on and the message goes when the picture comes. A channel that had played keeps its quiet retries. The buttons never take the cursor from an open menu, list, guide or bar. After 30 stream ends in a row "The provider has stopped sending data." shows with the buttons. A live connection without a picture is replaced after 30 s at the earliest, so slow channels still start.
- Expected ("Rewind live TV"): the first round keeps the buffer, from the second round on a portal channel gets a new address and a new buffer. A buffer that a recording uses is not replaced.
- Marker: `renewal.ask(forUrl, restart, { cur.url == forUrl && openTick == forTick && stillBroken(fault, e) })` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `val providerHost = PortalRetryLogic.ownProvider(cur.url, PlayerUaHttp.sources(ctx))` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (PlayerRecoveryLogic.offerEarly(liveNow, readyOnce, retries, maxTries)) stuck = true` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (step == LiveRecoverLogic.StallStep.RESTART) player.stop()` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (PlayerRecoveryLogic.takesFocus(` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `fun reconnectAt(c: Context, player: ExoPlayer, url: String): Boolean` in `app/src/main/java/com/ipvio/stream/LiveTimeshift.kt`
- Test steps (Fire TV first, Stalker portal): 1. Play a channel, unplug the network for 20 s, plug it in: the picture comes back by itself. 2. Movie at minute 10, same: it goes on at minute 10. 3. A channel that does not work: after about 30 to 50 s the message with "Try again", cursor on it; Back leaves. 4. As 3, but open the channel list before the message comes: the cursor stays in the list; close it: the keys still work. 5. As 3, zap to a working channel: it plays without a restart a few seconds later. 6. Home, wait 5 minutes, return: channel at the live picture, movie at its place. 7. Steps 1 and 3 with "Rewind live TV" on. 8. Steps 1 to 3 with an M3U or Xtream playlist. 9. Simple Mode, a channel that does not work: friendly message, then the tiles.
- Status: JVM tests; the player screen was run on Robolectric against a local portal and stream server; **not device tested**.

### docs/BEHAVIOUR-REGISTER.md, B-220: replace both markers and the status (the old lines are gone by design)
- Marker: `reconnect(retries, LiveRecoverLogic.Fault.ERROR, e) { again() }` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `planReconnect(800L, LiveRecoverLogic.Fault.ENDED, null) {` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Marker: `if (n == plan[0] && cur.url == forUrl && openTick == forTick && stillBroken(fault, e)) run()` in `app/src/main/java/com/ipvio/stream/PlayerScreen.kt`
- Status: not device tested. The rule for the fault has JVM tests (`LiveRecoverLogicTest`).

### docs/BEHAVIOUR-REGISTER.md, additions to "Expected" (end of the line)
- B-032: Since T-543 a channel that was never ready also offers the buttons from the third round on (B-823).
- B-396: Since T-543 this also holds for a Stalker portal, with a new address for each try (B-823).
- B-637: Since T-543 a live channel that never starts shows the buttons while the reconnects go on (B-823).

### docs/TESTING.md
| T423 | Retry path of the player (T-543): `PortalRetryLogicTest` (when a new address is asked for, one request at a time, late answers), `LiveRecoverLogicTest` (reason still there, age of a connection), `PlayerRecoveryLogicTest` (buttons in time, cursor). Device steps: B-823 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
| T-543 | `channel-not-playing`, `buffering` | A channel that does not start offers "Try again" after about 30 to 50 seconds; the app keeps trying behind it. Stalker portals: each retry asks for a new address |

### docs/tasks/WORK_STATE.md
- T-543 retry path of the player (B-823, TESTING T423): done in code, branch `audit/night-2026-12-24-t543`. Open: device test, answer of the reporter of #504 whether a new address helps.
