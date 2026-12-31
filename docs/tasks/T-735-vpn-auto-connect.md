# T-735 – VPN: connect when the app starts

Part 1 of 3 (T-735, then T-736, then T-737). Suggested by a user, ordered by the maintainer on 2026-12-30.
IDs reserved for this task: B-1147, TESTING T735.

## Goal

A switch in the VPN section (Settings > General, the tab with DNS and VPN): when on, the app connects the stored WireGuard
configuration by itself at every app start. Off by default.

## Facts from the code (checked 2026-12-30)

- `AppVpn.kt` holds the tunnel (`GoBackend`, library `com.wireguard.android:tunnel`), `VpnSettings.kt` the page, `VpnLogic.kt` pure logic.
- There is no `Application` class. `MainActivity.onCreate` runs again when the activity is recreated while the process lives.
- `GoBackend.setState(UP)` with a newly parsed `Config` tears a running tunnel down and builds it again. It waits up to 2 s for the
  service and retries the server's name for up to 10 s.
- `VpnService.prepare()` returns an intent when the permission is missing or another VPN app holds it.
- When the tunnel comes up, connections that are already open break. The first playlist load at the start is in `MainActivity.kt`
  (`PlaylistStore.load(..., startup = true)`).

## Changes

- `VpnLogic.kt`: pure decision "connect at start?" from: switch on, configuration stored, permission there, state, already tried in
  this process, disconnected by hand in this process.
- `AppVpn.kt`:
  - switch stored in the existing file `ipvio_vpn` under a new key `auto` (device setting, not in the backup, existing key `cfg` untouched);
  - `autoConnect(ctx)`, started once per process from `MainActivity.onCreate`, never on the main thread for the key store or the tunnel;
  - `connect()` does nothing when already connected or connecting, also for two calls at the same time;
  - remember whether the user wants the VPN (`wanted`: true after connect, false after "Disconnect" and after removing the
    configuration). T-736 and T-737 build on this value.
- `MainActivity.kt`: the call, and the first network load of the start waits while the VPN is connecting, for at most 8 s. The stored
  list and Home must still appear at once. Without the switch the start is unchanged. Check the start of the last channel as well.
- `VpnSettings.kt`: `ToggleRow` below the connect button, only with a stored configuration. Switching it on asks for the system's VPN
  permission when it is missing; refused: the switch stays off and the existing message is shown.
- No permission at the start: no system window; a short `AppToast` says that the VPN could not connect and names the settings page.
  A failed connection also shows a toast.
- Removing the configuration also resets the switch.
- Say in the description of the switch that requests may go out without the VPN until it is connected (T-737 closes this).

## Not changed

Stored `cfg`, manifest, player, playlist formats, start with the device. No new dependency.

## Acceptance criteria

1. Switch on, start the app: the VPN is connected without a key press; the playlist and playback work.
2. Switch off: the start behaves as before.
3. Disconnect by hand: it stays disconnected until the next app start, also after rotation, Home and back.
4. Wrong or unreachable server: the app starts normally, with a message, after at most 8 s of waiting for the network load.
5. Another VPN app is active: it is not pushed aside, no system window at the start.

## Status

Implemented on branch `claude/t735-vpn-auto-connect`. **Not device tested.**

## Deviations from the plan

- `VpnService.prepare()` does not protect another VPN app: Android hands the VPN to an app that was allowed before without asking.
  At the start the app therefore also looks for an active VPN network and leaves it alone (criterion 5).
- A login file (T-169) is fetched before the stored list is read. Only with such a file and the switch on, the stored list appears
  after the VPN connect (at most 8 s).
- A key pressed while the start waits for the VPN cancels the start of the last or chosen channel.
- A load resumed after a broken start waits as well.
- `disconnect()` and `remove()` no longer suspend; connect and disconnect run in a scope of `AppVpn`, one at a time. This also
  fixes: "Disconnect" during "Connecting …" had no effect.

## Open points

- Criterion 4: a server name that does not resolve gives the message. A resolvable server that does not answer counts as connected
  (WireGuard has no such error); no message. T-736 covers it.
- "Every app start" means every new app process (as planned). If the process lives on after leaving, nothing connects again.
- Only the first playlist download and the channel start wait. Pictures, guide, update check, a Watch Next card and a tapped
  reminder do not (T-737).
- Switching the switch on, like "Connect VPN", can let Android take the VPN from another active app without a question.

## For T-736 and T-737

`AppVpn.wanted` (true after a connect, false after "Disconnect" and removing). `onStateChange` ignores reports while an own call
holds `backendLock`; an external end of the tunnel arrives outside it.

## Test results (2026-12-30, cloud session)

- `testDebugUnitTest`: 5,246 tests, 0 failed, 3 skipped. behaviour-check (0 missing), ui-check (0 over baseline), focus-check
  (0 findings), untranslated-check (0 findings), protected-check against the base branch: passed.
- Not run: Android Lint, APK build, any device test.
- Build setup, outside the repository: SDK `platforms;android-37.1`, JDK 25, and a Gradle init script that replaces Maven Central
  (HTTP 429) with its Google mirror.

## Device test steps (not done; a WireGuard file of a real provider)

1. Settings > General > DNS & VPN, import the file: the switch is there and off. Force stop, start: no VPN.
2. Switch on (allow the system window if asked). Force stop, start: after a few seconds the page shows "VPN connected"; the list and
   a channel play.
3. Same with "Play last channel at start" on: the channel starts after the VPN and keeps playing.
4. "Disconnect", press Home and return, rotate (phone): stays off. Force stop, start: connected again.
5. Import a file with a server name that does not exist, force stop, start: Home appears at once, a message after about 10 s.
6. Connect another VPN app, start IPVIO Stream: a message, no system window, the other VPN stays.
7. Switch on without permission (revoke it in the system settings), refuse the window: the switch stays off.
8. Press "Connect VPN" and at once "Disconnect": ends "VPN off".
9. Remove the configuration and import it again: the switch is off.
10. Switch off: the start is as before.
