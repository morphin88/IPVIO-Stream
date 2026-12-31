# T-737 – VPN: kill switch for the app

Part 3 of 3, builds on T-735 and T-736. Suggested by a user, ordered by the maintainer on 2026-12-30.
IDs reserved for this task: B-1149, TESTING T737.

## Goal

A switch in the VPN section: when on, **this app** does not use the internet unless the VPN is connected. Off by default.

## What is possible

- An app cannot block the whole device. Android's own "Block connections without VPN" can, but only the user can switch it on, and many
  TV devices do not show that page (**unverified** per device). So this kill switch covers IPVIO Stream only; the text on screen says so.
- While the tunnel is up and the server is silent, nothing leaks already (see T-736, case 2). The leaks to close are: before the tunnel is
  up, after it ended, and work started in the background without the app window.

## Design

- One pure decision in `VpnLogic.kt`: blocked = switch on, configuration stored, and tunnel not up. An unknown state counts as blocked.
  "Continue without VPN" lifts the block until the process ends or the VPN is connected again.
- One gate for all traffic. Two layers, because the app uses several HTTP stacks:
  1. a process-wide `ProxySelector.setDefault(...)` that sends every request to a closed loopback port (127.0.0.1:9) while blocked and
     otherwise asks the previous selector. It covers OkHttp and `HttpURLConnection` (`DefaultHttpDataSource`: player, previews,
     DualView, MediaProbe, downloads, DRM) without a DNS query. OkHttp reads the default selector when a client is **built**, so it must be installed
     before `Net` is used;
  2. an interceptor in `Net.base`, first in the chain, that ends with a clear `IOException`; it also protects against a reused connection.
- Not covered by these and to be closed separately: `AppDns` (UDP socket and its own DoH client), the trailer's WebView
  (`TrailerPreview.kt`: no trailer while blocked), every other direct `Socket`, `InetAddress` lookup or native stack, and external
  players (another app: the hint names this limit). Search the code for all of them and list the result here.
- The tunnel itself must get out: `GoBackend` looks up the server's name with the system resolver and must not be blocked.
- Private addresses given as numbers and loopback stay allowed (phone remote, network folder, home server). Names are blocked.
- On every change of the block: `Net.base.connectionPool.evictAll()` and end running calls that started without the VPN. A stream that
  plays when the tunnel ends must stop; check whether `DefaultHttpDataSource` can go on reading on an old connection and close that.
- Early start: the block must be in force before the first request, also when WorkManager, an alarm or a boot receiver starts the process
  without `MainActivity`. There is no `Application` class. Add a small one (manifest attribute `android:name` of `<application>`, no
  component renamed; watch the `:restart` process and keep the start fast: the switch is a plain value, no key store).
  Verify first that this is the smallest safe way.
- Background work while blocked: fails and retries as with no network. It must not delete data, count a playlist as refreshed, or mark
  streams as dead (`DeadRetry`, dead-stream store).
- Switch stored in `ipvio_vpn` under a new key `kill`, not in the backup.

## On screen

- `ToggleRow` "Kill switch" in `VpnSettings.kt`, only with a stored configuration. Turning it on without a connection connects right away.
  Recommend "Connect when the app starts" in the text; do not switch it on silently.
- Status line while blocked: internet of the app is blocked.
- The window of T-736 gets a second form while blocked: "Reconnect" and "Continue without VPN". It also appears when the start has no
  connection (failed, no permission, automatic connect off). "Disconnect" by hand with the kill switch on: blocked as well, with the same window.
- Removing the configuration switches the kill switch off, so nobody locks themselves out.
- The existing hint in the VPN section says that there is no kill switch. It is a translation key: replace it with a new key, in all
  languages, and remove the old rows.

## Not changed

Default behaviour (switch off = no gate effect), stored formats, player and playlist logic. No new dependency.

## Acceptance criteria

1. Switch off: the app behaves as before.
2. On, VPN connected: lists, pictures, guide, playback, downloads and trailers work.
3. On, another VPN app takes over during playback: the stream stops, the window appears, nothing is loaded until "Reconnect" or
   "Continue without VPN".
4. On, app start with an unreachable server: no request leaves the app except the name lookup and packets of the tunnel; stored lists are visible.
5. On, a download or guide refresh in the background without the VPN: no traffic, no lost data, goes on later.
6. Phone remote still works while blocked.

## Risks

- A missed connection path is a leak. The list of paths belongs into this file and into `docs/SECURITY.md`.
- `ProxySelector` changes every request of the app; with the switch off it must return exactly the previous result.

## Status

Implemented on branch `claude/t737-vpn-kill-switch`. **Not device tested.**

## Where the plan's facts were wrong

- **The proxy selector does not close `HttpURLConnection`.** Android builds it on OkHttp 2.7, which tries a direct connection after
  every configured proxy (`RouteSelector.resetNextProxy` adds `NO_PROXY`; read in the 2.7.5 sources, the Android fork could not be
  read here). The player, previews and downloads would have gone out. Instead every Media3 data source is wrapped in
  `GatedDataSource`. OkHttp 4.12 has no such fallback.
- The image loader (Coil) had its own `OkHttpClient`, so `Net.base` alone did not cover it: it has a gated client now.
- Android can replace the default proxy selector when the system proxy changes (**unverified**), so the clients get the selector set
  explicitly and it is installed again whenever the block starts.
- The `Application` class is needed. It installs in `attachBaseContext`, which is before the content providers (WorkManager starts
  from one). Manifest change: only `android:name=".IpvioApp"` on `<application>`.

## Network paths of the app

| Path | Used by | Closed by |
|---|---|---|
| `Net.base` and derived clients (`withTimeouts`, `newBuilder`) | playlists (M3U, Xtream), Stalker, TV guide, metadata, sports, updates, APK download, Google Drive, Trakt, WebDAV, live buffer (`LiveTap`), dead-link retry, backup servers | interceptor (application and network), proxy selector; running calls cancelled, pool emptied |
| Coil image loader | posters, logos, backdrops | own client with the same gate; while blocked, stored pictures are read without asking the server |
| `AppDns` DoH client | own DNS server over HTTPS | gated client; `lookup` refuses names while blocked |
| `AppDns` `DatagramSocket` and `InetAddress` | own DNS server, system DNS | refused in `lookup` / `ask` |
| Media3 `DefaultDataSource` (HTTP through `HttpURLConnection`, UDP through `DatagramSocket`/`MulticastSocket`) | player, live preview, DualView, `MediaProbe`, downloads, side-loaded subtitles | `GatedDataSource`, at open and at every read; http/https refused also for private addresses |
| `DefaultHttpDataSource` for DRM | ClearKey and other licence requests | `GatedDataSource` |
| Media3 `SntpClient` (UDP) | time server of some DASH streams | not closed by itself; only after a manifest that was loaded |
| WebView | trailer (`TrailerPreview`, `TrailerWarm`) | not created while blocked, a running one is removed. Background traffic of the WebView package: **unverified**, not closable |
| `ProcessBuilder("getprop")`, `ContentResolver`, `NetworkInterface`, `ConnectivityManager` | local only | no traffic |
| `ServerSocket` (`PhoneImport`) | phone remote and import | incoming on the own network, stays on |
| WireGuard library (native, system name lookup) | the tunnel | must get out |
| Other apps (intents, system services) | external player, YouTube or browser, speech recognition, launcher rows (`WatchNext`, `PreviewRow` posters), package installer | **not closed**: another app's traffic |
| WorkManager: `UpdateWorker`, `DriveBackupWorker`, `DriveRecUploadWorker`, `WebDavWorker` | background | leave early (retry later); `PlaylistExpiryWorker` is local only |
| Receivers: `BootReceiver`, `ReminderReceiver`, `PlannedRecordingReceiver`; services `RecordService`, `VodDownloadService` | alarms, recordings, downloads | covered by the gate (installed by `IpvioApp`) |

No other `OkHttpClient`, `openConnection`, `URL(...)`, `Socket(...)` or native network code was found in `app/src/main`; Google
libraries are not part of the app.

## Deviations from the plan

- `GatedDataSource` as a third layer (see above).
- Private addresses over http or https are **not** reachable for Media3 while blocked (plan: they stay allowed).
  `DefaultHttpDataSource` 1.11.1 follows redirects itself (its own loop with cross-protocol redirects, the platform without),
  and offers no check per hop; a redirect from a local proxy would leave without the VPN. DRM requests use the same source.
  OkHttp (lists, pictures, live buffer, uploads) checks every hop, so private addresses stay allowed there. UDP stays.
- The kill switch cannot see a configuration that routes only a part: `VpnLogic.coversApp` and one warning line on the page.
- A playing stream: loading stops at once and the player is paused. Video that was already buffered can be shown when the viewer
  presses play. Previews and DualView only stop loading.
- No trailer while blocked; "Trailer" then shows a short message and does not open another app.
- Downloads: the engine waits while blocked; one that fails anyway is started again when the gate opens (only in the same process).
- Window: "Reconnect" has the cursor, Back closes it and keeps the block (`AskDialog.onDismiss`, new).
- The last channel at the start waits until the gate opens; a key pressed outside the window cancels it, as before.
- The description of "Connect when the app starts" (T-735) has a new text key: it named no kill switch.
- `DeviceCaps.online` answers "no" while blocked, so no other source is tried and no link is marked as broken.

## Limits and open points

- While the app is closed there is no VPN, so with the kill switch playlist updates, Drive backup, uploads and planned recordings
  do not reach the internet. Jobs retry later; a **planned recording is lost** (its alarm does not connect the VPN).
- An upload job that waited many times gives up sooner on a later real error (the attempts are counted). The file stays.
- "Continue without VPN" holds also while a later connect attempt runs, and is offered in the Kids profile and simple mode too.
- Multicast addresses (`udp://239.x`) are not private addresses and are blocked.
- A file played from this device is also paused at the moment the block starts.
- Translations not checked by native speakers.

## Test results (2026-12-30, cloud session)

- `testDebugUnitTest`: 5,276 tests, 0 failed, 3 skipped (after the review fixes and the merge of `dev`). `assembleDebug`: built.
- behaviour-check (0 missing), ui-check (0 over baseline), focus-check (0 findings), untranslated-check (0 findings),
  protected-check against `claude/t736-vpn-disconnect-warning`: passed.
- Not run: Android Lint, release build (R8), any device or emulator test.

## Device test steps (not done; a WireGuard file of a real provider)

1. Switch off (default): playlist, pictures, guide, playback, trailer, download behave as before.
2. Settings > General > DNS & VPN, "Kill switch" on: the permission window if needed, then "VPN connected"; everything works.
3. Start another VPN app while a channel plays: playback stops, the window "VPN disconnected" appears, the cursor on "Reconnect".
   Back: the window closes, no channel, picture or list loads; the VPN page says the internet is blocked. "Reconnect": all works.
4. Again, choose "Continue without VPN": everything loads without the VPN; connect the VPN again, drop it: blocked again.
5. "Connect when the app starts" off, force stop, start: the window at once; stored lists are visible behind it.
6. Server unreachable (wrong file), start: nothing loads (check in the router's log that only the name lookup and the tunnel's
   packets leave); "Reconnect" shows the reason and the window returns.
7. With a slow server (more than 8 s) or connect after the start: the playlist refresh and the last channel follow by themselves.
8. Start a movie download, drop the VPN: it waits, nothing is deleted; reconnect: it goes on, also with the screen off.
9. While blocked: phone remote works; a network folder and the list and pictures of a home server given by a private IP address
   work; a video from that server over http does not play (also not through a local playlist proxy).
10. While blocked: no trailer on Home or the detail page; the "Trailer" button shows the message.
11. A file with `AllowedIPs = 10.0.0.0/8`, kill switch on: the warning line shows; a normal full-tunnel file: no line.
12. "Disconnect" by hand: blocked with the window. "Delete VPN configuration": open again, the switch is gone.
13. Old Fire TV: start time unchanged; restart after a profile change or restore shows no wrong window when the VPN connects.
