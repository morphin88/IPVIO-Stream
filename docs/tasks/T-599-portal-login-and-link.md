# T-599 - Portal login and link

## Goal
A Stalker portal gets fewer requests where more cannot help, and two logins do not end each other (S4-06, S4-07, S4-11, S4-17).

## Affected files
`StalkerApi.kt`, `StalkerLogic.kt`, `StalkerResolveTest.kt`, `StalkerLinkTest.kt`. No change to sign-in data or stored values.

## What changed
- S4-06: one login per portal at a time. A caller that waited takes the session the other one got. The wait ends after at most
  25 s (or the caller's own time), then it asks on its own, as before. A channel or title start that was left sends no further
  request; the request already sent is not aborted.
- S4-07: the stream limit ("limit") of a channel ends the requests: no new login, no second `create_link`. The address of the
  channel list is still tried, as before.
- S4-17: a list cut at 800 pages is written to the diagnostics log. The limit itself is unchanged (more pages = more requests).

## Proposals (not done)
- S4-07, rest: after "429" a channel is still asked once more at once. B-822 (T-542) says so; dropping it removes a registered
  behaviour and needs the maintainer's approval. The same for showing the portal's reason instead of playing the address of the
  channel list: some portals may play only through that address.
- S4-11: reading `get_all_channels` entry by entry. Today the whole answer goes through Android's lenient `org.json`, and an
  answer that is cut or malformed gives no channel at all and leads to the page-by-page way. A streamed reader has to copy both.
  The JVM tests run another `org.json` than the device, and `android.util.JsonReader` does not run in them, so "the same
  channels" cannot be proven here. Way to do it: compare both readings in an instrumented test on a device with real portal
  answers, or collect the entries and use them only after the whole structure closed properly.
- S21-08: left out as ordered.

## Risks
A portal that freed a stream slot through the new login after "limit" now gets no second try from the same start. The player's
own retries ask again.

## Test results
Full suite 4445 tests, 0 failures, 2 skipped; `assembleDebug` built. Behaviour, protected, UI, focus and translation checks
pass. Local test portal for S4-06 and S4-07; S4-17 only the decision. Not device tested.

## Test steps for the maintainer
1. Portal playlist: channels, movies and episodes play; zap quickly through ten channels.
2. Open a channel while the home preview or the second picture loads after more than ten minutes of pause: both play.
3. With the account in use on another device, open a channel: the message or picture comes as before.

## Status
Done in code (S4-07 partly, S4-11 proposal).

## Texts for the shared files

### CHANGELOG.md
- Portal playlists: player, preview and second picture no longer log in at the same time and throw each other out.
- A channel start on a portal stops asking when the account's stream limit is reached.

### docs/BEHAVIOUR-REGISTER.md
### B-879 Portal: one login at a time, no requests after a start was left
- Expected: callers that need a session at the same time share one login. A start that was left asks nothing more. At the
  stream limit of the account a channel start asks no second time.
- Marker: `return logIn(src, until)` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Marker: `if (live && stopped && !gone && !limited) break` in `app/src/main/java/com/ipvio/stream/StalkerApi.kt`
- Test steps (**not device tested**): see `docs/tasks/T-599-portal-login-and-link.md`.

### docs/TESTING.md
| T479 | Portal: one login for callers at once, no requests after leaving a start, stream limit, page limit (`StalkerResolveTest`, `StalkerLinkTest`) | JVM, local test portal | Device steps in T-599 |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-599 (B-879, T479): S4-06, S4-07 (stream limit) and S4-17 (note) done in code, not device tested. Open proposals: S4-07 after "429" (B-822), S4-11 streamed channel reading.
