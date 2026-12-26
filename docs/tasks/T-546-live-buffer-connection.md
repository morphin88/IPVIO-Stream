# T-546 Live buffer: one connection that comes back (audit findings S4-09, S4-10, S4-14, S6-09, S6-14)

## Goal
"Rewind live TV" and recordings get their connection as reliably as the player does when it plays directly, and never use a second one
for the same channel.

## Findings, checked in the code
| ID | Holds? | Result |
|---|---|---|
| S4-09 buffer asks the portal without its cookie, repeats the old link without end | yes | fixed |
| S4-10 back to a recorded portal channel opens a second connection | yes | fixed |
| S4-14 two logins on one portal share the cookie of the first | yes | fixed |
| S6-09 the first 401 or 403 ends the buffer (and with it a recording) | yes | fixed, with a shorter wait than proposed when nothing is recorded |
| S6-14 a server that answers 200 and closes is asked every second | yes | fixed |
| new: an address OkHttp cannot read (for example port 99999) ended the app with "Rewind live TV" on | yes, `IllegalArgumentException` in the thread of the buffer | fixed, same loop |

## Change
1. **Which channel an address was made for.** `StalkerApi.resolve` notes it in memory (the last 64, thread-safe, never logged). An unknown
   address behaves as before.
2. **Cookie (S4-09, S4-14).** The buffer sends the cookie of the portal login as the player does, asked per hop: after a redirect to
   another host none is sent. With several logins on one portal the login of the channel counts, also for the parts of an HLS stream.
3. **One buffer per portal channel (S4-10).** A buffer that runs for the channel is taken although the address is a new one. It uses the
   new address for its next connection; when no data comes at that moment, at once. A failed or closed buffer is never taken again, so a
   new address still replaces it (T-543).
4. **Refusals (S6-09).** 401 or 403 from the provider's own server: a recording waits 3, 5, 8 and 12 s like the player (B-396). Without a
   recording 3 and 5 s, then the player goes on without the buffer as before. Before each further try the buffer of a portal
   channel asks the portal for a new address.
5. **Portal recordings (S4-09).** After every third failed round in a row the buffer of a recording asks the portal for a new address.
   Nobody else does it: the player leaves a recorded buffer alone (T-543), and often there is no player.
6. **Pauses (S6-14).** 1, 2, 4, 8 s. They start again at 1 s only after a connection that lasted 2 s with data or brought 512 KB.
7. A line in Diagnostics when the status of a refusal changes ("Live buffer: the server answers HTTP 520"), without an address.

## Affected files
`LiveTap.kt`, `LiveTapLogic.kt` (new), `StalkerStreamLogic.kt`, `PlayerUaHttp.kt`, `LiveTimeshift.kt` (one function, one comment); after asking
the coordinator `StalkerApi.kt` (one line) and `PortalRetryLogic.kt` (comment). Tests `LiveTapConnectionTest` (new), `LiveTapLogicTest` (new),
`StalkerStreamLogicTest`. No stored data, no texts, no UI. `PlayerScreen.kt` and `Recorder.kt` are unchanged.

## Decisions
- **S6-09 not with 28 s for everybody.** Without a recording the buffer gives up after 8 s. With 28 s a wrong login would show its message
  after about 53 s instead of 25 s, and the watchdog of T-543 would replace the buffer of a portal channel again and again, so that the
  message would never come. Now the message comes at most about 8 s later than before.
- **One connection.** The buffer asks the portal only while it has no connection itself. A buffer closed just before its request opens none.

## Acceptance criteria
Tests below pass; device steps of B-826.

## Risks
- Player core. To take it back, revert the merge; nothing is stored.
- "Rewind live TV" on and a login that is really refused: the message comes about 8 s later.
- A recorded channel that is refused shows the loading circle for up to 28 s before the player goes on without the buffer. Before, the
  player went on at once and the recording was over.
- A portal gets a few more small requests: one per refused try, one per three failed rounds of a recording. Never while the buffer plays.

## Not done
- **404 and 410 stay final**, also for a portal channel, as in the player (T-543).
- **A recording started while the channel plays directly** still sends its first request a moment before the old connection is closed (order of
  `LiveTimeshift.start`, as before). A provider with one connection refuses it; the recording now waits and goes on. Closing first would
  stop the player and release its decoder, which is a visible change.
- **Return to a recorded channel** still asks the portal for an address (a small request, no stream). Leaving it out needs `PlayerScreen.kt`.
- **Another quality of the recorded channel** is another stream and needs a second connection, as before.
- The direct player seems to pass the portal cookie on when the portal redirects to another host (known from Media3, not tried). Not
  changed: a portal may need it.

## Test results
- Written first and run on the old code: cookie, first refusal, server that closes at once, unreadable address. All 4 failed for the
  expected reason (no cookie; buffer over after one 403; 6 requests in 5.5 s; `IllegalArgumentException`). All pass now.
- `testDebugUnitTest assembleDebug`: 4,016 tests, 0 failed, 2 skipped (before: 3,994); debug APK built. New: 12 tests in
  `LiveTapConnectionTest`, 6 in `LiveTapLogicTest`, 4 in `StalkerStreamLogicTest`.
- The real `StalkerApi`, `LiveTimeshift`, `Recorder` and Media3 on Robolectric against a local portal and stream server (throwaway copy, not in
  the repository; the calls of `PlayerScreen` were made by the test, not by the screen):

| Scenario | Before | After |
|---|---|---|
| Record a portal channel, zap, come back | 2 connections to the recorded channel, two buffers | 1 connection, one buffer, the recording goes on |
| Same, but the link of the recording answers 520 | new buffer for the player, the recording stays at the dead link | the recording's buffer takes the new link, both go on |
| One connection per login: press "Record" while the channel plays directly | recording over at once (403) | goes on after 3 s |
| One connection per login: zap with "Rewind live TV" on | buffer over after the first 403 | goes on after 3 s, rewind works |
| Recording without a player, the link runs out | recording over | new link after 3 s, goes on |
| Second login on the same portal, stream and HLS part | cookie of the first login | cookie of the second login |

- behaviour-check 1885 markers, 0 missing; protected-check no change; ui-check 0 over baseline; focus-check 0; untranslated-check 0;
  english-check 0.
- Not proven: any device or emulator, a real portal, a real provider with one connection, the player screen itself in these scenarios, a
  full storage. That providers free a connection within 3 to 28 s is the assumption of B-396.

## Status
Done in code, waiting for device test.

## Texts for the shared files

### CHANGELOG.md
- Live TV, "Rewind live TV" and recordings (T-546, B-826, protected area): going back to a Stalker channel that is being recorded no longer opens a second connection. When the provider refuses a connection (401 or 403) because it still counts the old one, the recording waits up to 28 seconds and the rewind buffer up to 8 seconds instead of ending at once. The recording of a Stalker channel gets a new address from the portal when the old one has run out. A server that closes the connection at once is asked every 8 seconds at most instead of every second. Tried with a test portal, not device tested.
- Stalker portals (T-546, B-826, B-267): rewind and recordings send the cookie of the portal login like the player. With two logins on one portal each channel uses its own login. Not device tested.
- Live TV (T-546): with "Rewind live TV" on, a channel whose address cannot be read (for example a wrong port) closed the app. Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-826 Live buffer: one connection per channel, refusals, pauses (T-546)

- Expected (portal): "Rewind live TV" and recordings send the cookie of the portal login to the portal's host, never to another host. With several logins on one portal the login of the channel counts (B-267); an address nobody knows gets the first login as before. Going back to a portal channel that is being recorded joins the running buffer: one connection, the recording goes on, the time since its start can be rewound. If its connection is dead at that moment, the buffer connects again with the new address.
- Expected (refusal): 401 or 403 from the provider's own server does not end the buffer at once. A recording tries again after 3, 5, 8 and 12 s, a buffer without a recording after 3 and 5 s; then the recording ends, or the player goes on without the buffer (B-396). For a portal channel each of these tries has a new address. The recording of a portal channel also gets one after every third failed round. Another server's 401 or 403, and 404 or 410, end the buffer at once as before.
- Expected (pauses): after a broken connection 1, 2, 4, then 8 s; again 1 s after a connection that lasted 2 s or brought 512 KB. The buffer never has two connections and asks the portal only while it has none. An address that cannot be read ends the buffer, not the app.
- Marker: `StalkerStreamLogic.cookieFor(r.url.toString(), sources().map { it.url }, item)` in `app/src/main/java/com/ipvio/stream/LiveTap.kt`
- Marker: `taps.values.firstOrNull { serves(it, url, item) }?.let { it.renew(url); return it.acquire() }` in `app/src/main/java/com/ipvio/stream/LiveTap.kt`
- Marker: `refused = LiveTapLogic.refusedPauseMs(r.code, refusals,` in `app/src/main/java/com/ipvio/stream/LiveTap.kt`
- Marker: `if (LiveTapLogic.good(nowMs() - since, written - from)) failures = 0` in `app/src/main/java/com/ipvio/stream/LiveTap.kt`
- Marker: `?.also { StalkerStreamLogic.remember(it, url) }` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `StalkerStreamLogic.itemOf(spec.uri.toString())?.also { holder?.item = it } ?: holder?.item` in `app/src/main/java/com/ipvio/stream/PlayerUaHttp.kt`
- Test steps (Fire TV first): 1. Stalker portal, press "Record" on a channel, zap to another one, come back after a minute: picture at once, rewind reaches back to before the zap, the recording is complete afterwards. 2. Account with one connection, "Rewind live TV" off: press "Record" while a channel plays: after a few seconds the picture goes on and the recording has content. 3. Same account, "Rewind live TV" on: zap five times: each channel comes and can be rewound. 4. Recording of a portal channel, unplug the network for 2 minutes: the recording goes on afterwards. 5. Wrong password with "Rewind live TV" on: the login message comes (about 30 to 40 s). 6. Xtream and M3U playlist: steps 1 and 3.
- Status: JVM tests against a local server (`LiveTapConnectionTest`); portal, recorder and Media3 were run on Robolectric against a local portal; **not device tested**.

### docs/BEHAVIOUR-REGISTER.md, additions to "Expected" (end of the line)
- B-267: Since T-546 this also holds for "Rewind live TV" and recordings, and with several logins on one portal the login of the channel counts (B-826).
- B-396: Since T-546 the live buffer waits as well (B-826).
- B-823: Since T-546 a buffer that a recording uses asks the portal by itself (B-826).

### docs/TESTING.md
| T426 | Connection of the live buffer (T-546): `LiveTapConnectionTest` (cookie and redirect, refusals, new address, sharing, closing) against a local server, `LiveTapLogicTest` (pauses, tries), `StalkerStreamLogicTest` (two logins, unknown address). Device steps: B-826 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-546 connection of the live buffer (B-826, TESTING T426): done in code. Open: device test with an account that allows one connection and with a Stalker portal.
