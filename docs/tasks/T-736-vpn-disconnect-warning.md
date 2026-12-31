# T-736 – VPN: warning when the connection drops

Part 2 of 3, builds on T-735. Suggested by a user, ordered by the maintainer on 2026-12-30.
IDs reserved for this task: B-1148, TESTING T736.

## Goal

When the VPN ends without the user having disconnected it, or its server stops answering, the app says so at once.

## Two different cases

1. **Tunnel gone** (another VPN app took over, permission withdrawn, Android ended the service): `GoBackend` calls
   `Tunnel.onStateChange(DOWN)`. Traffic goes on **without** VPN.
2. **Server silent**: WireGuard has no "disconnected" event. The tunnel stays up and all traffic goes into it and is lost; nothing leaks,
   but the app has no internet. Only the statistics show it (`GoBackend.getStatistics`: `latestHandshakeEpochMillis`, rx, tx).
   This also covers a connection that never worked: the page says "connected" today although there was never a handshake.

## Changes

- `VpnLogic.kt` (pure, with tests):
  - "unexpected end" = state goes to down while `wanted` (T-735) is true; not for disconnect, removing, replacing or a running (re)connect;
  - "server silent" from two samples: no handshake within 20 s after connecting although data was sent; or the last handshake is older
    than 200 s while tx grew and rx did not. An idle tunnel without traffic is **not** silent (WireGuard only renews when it sends).
    Use a monotonic clock where possible, and do not warn right after standby.
- `AppVpn.kt`: detection of case 1 in `onStateChange` (runs on another thread; mind the state order), a check every 15 s for case 2 only
  while connected and while the app is in front. One warning per drop; armed again after a successful connection or handshake.
- Window (`AskDialog` or `AppDialog` from `AppWindow.kt`, DESIGN.md), over every screen including the player and Boomer mode:
  - case 1: "VPN disconnected", traffic runs without VPN; buttons "Reconnect" and "Close";
  - case 2: "The VPN server does not answer", the app has no internet at the moment; buttons "Reconnect" and "Close".
  - Playback is not stopped by the window. After closing, the focus is back where it was.
  - "Reconnect" shows the result: connected (toast) or failed (toast with the reason).
- App not in front or in the small picture window: system notification with its own channel, as in `PlaylistExpiry.kt`, only when the
  notification permission is there (no new question for it). The window follows when the user comes back and the VPN is still down.
- `VpnSettings.kt`: the status line shows the silent server instead of "connected".
- No switch for the warning: it only appears for people who use the VPN.

## Not changed

Stored data, manifest, player code (the window sits above the app). No automatic reconnect: decision of the maintainer, later.

## Acceptance criteria

1. VPN on, start another VPN app: coming back, the window is there; "Reconnect" connects again.
2. VPN on, switch the server off or block it: a message within about 4 minutes while something plays; a wrong server after about 20 s.
3. "Disconnect" and "Delete VPN configuration" show no warning.
4. An hour idle on Home, and standby overnight: no false alarm.

## Status

Implemented on branch `claude/t736-vpn-disconnect-warning`. **Not device tested.**

## Facts checked in the code and the library (2026-12-30)

- `GoBackend` 1.0.20260102: DOWN calls `stopSelf()`; the service is destroyed later. A direct UP can get the ending service, and its
  `onDestroy` then ends the new tunnel. `onDestroy` with a running tunnel is the only report of an outside end.
- `latestHandshakeEpochMillis` is wall clock time. The code only compares it for a change and measures its age with
  `SystemClock.elapsedRealtime()`.
- `VpnService.prepare()` is not used to detect another VPN app during the check, because it can take the VPN away from that app.

## How it works

- `VpnLogic`: `droppedByItself`, `health` (two readings), `nextCheckMs`. Silent: never a handshake, 20 s after connecting and data
  waiting for 10 s; or a handshake older than 200 s, data waiting for 30 s and still going out.
- `AppVpn`: own calls set `ownCall` (before: the lock). An outside end that falls into an own call is found by comparing with
  `GoBackend.getState` after the call and in the check. After a "down" the next "up" waits 1 s, is looked at again after 1 s and is
  repeated once if the tunnel is gone. Readings every 5 s until the first handshake (at most 20 s), then every 15 s, only while the
  activity is started.
- `VpnWarning.kt`: the window (`AskDialog`) and the notification. `DictT736.kt`: the texts.

## Deviations from the plan

- The window of a dropped tunnel says "Traffic no longer goes through this VPN." instead of "without VPN": after another VPN app took
  over, the traffic goes through that one.
- The reason of a failed "Reconnect" is new for a server name that is not found. A failed "Reconnect" toast also says that the traffic
  no longer goes through this VPN (the tunnel is down then, also when the window before was about a silent server).
- The window of a silent server closes by itself when the server answers again.
- No silent server warning while the device has no network of its own.
- The first readings come every 5 s instead of 15 s, so that a wrong server is named after about 20 s.

## Open points

- With no traffic at all after connecting, a wrong server is not noticed until something is sent.
- With the app not visible a silent server is not noticed; the window can come up to about 4 minutes after returning.
- A tunnel that Android ends without ending the library's service is not seen (**unverified** per device).
- A split tunnel (`AllowedIPs` not everything): "The app has no internet at the moment." is then too strong.
- No automatic reconnect (maintainer decides later). Translations not checked by native speakers.
- T-737: add a value to `VpnLogic.Warning` (or a flag) and its texts in `VpnNotice`; the window is in `VpnWarningHost`.

## Test results (2026-12-30, cloud session)

- `testDebugUnitTest`: 5,259 tests, 0 failed, 3 skipped. behaviour-check (0 missing), ui-check (0 over baseline), focus-check
  (0 findings), untranslated-check (0 findings), protected-check against `claude/t735-vpn-auto-connect`: passed.
- Not run: Android Lint, APK build, any device test.

## Device test steps (not done; a WireGuard file of a real provider)

1. Connect, then start another VPN app and connect it. Come back: "VPN disconnected", cursor on "Close". "Reconnect": the system
   window (if asked), then "VPN connected" as toast and on the VPN page; the other VPN is off.
2. Same while a channel plays: playback goes on behind the window. "Close": the focus is back in the player and the keys work.
3. Connect, then block or switch off the server while a channel plays: "The VPN server does not answer" within about 4 minutes; the
   VPN page shows the same line. Server on again: the window closes by itself.
4. With the server still off, "Reconnect": a toast, and the window again after about 20 s while something loads. Server on,
   "Reconnect": playback works.
5. A file with a wrong key or port: connect, open a channel: the message after about 20 s.
6. A file whose server name is deleted meanwhile (or the device's DNS blocked), "Reconnect": a toast with the reason.
7. "Disconnect", "Delete VPN configuration", "Connect" and at once "Disconnect": no warning.
8. An hour idle on Home, and standby overnight with the VPN on: no warning.
9. Press "Reconnect" several times on different devices (also an old Fire TV): the VPN is still connected 10 s later.
10. Phone: connect, press Home (or use the small picture window), start another VPN: a notification (with the permission); tapping
    it opens the app with the window. Without the permission: the window on return, no system question.
11. Switch Wi-Fi off with the VPN on: no "server does not answer".
12. Simple mode and the Kids profile: the window appears there too.
