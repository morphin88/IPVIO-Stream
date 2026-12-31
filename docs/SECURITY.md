# Security

Status of known security items and the current security state of IPVIO Stream.
Source: refactoring audit of 2026-11-11, section 8 (state at commit `b65e838`, tag `V1.3`), updated for T-002.
File references are to `app/src/main/java/com/ipvio/stream/` unless stated otherwise.

Status values: **open**, **partly fixed**, **fixed**.

## 1. Scope

IPVIO Stream is a free, open-source (GPL-3.0) IPTV player for Android TV, Google TV and Fire TV.
It has no accounts and no backend of its own. It does open network connections in these places:

- **Local Wi-Fi:** the phone-remote pages and the Wi-Fi transfer. The TV app runs a small HTTP server on ports 8765–8775 (`PhoneImport.kt:195`).
- **Playlist providers entered by the user:** Xtream Codes, M3U (URL or file) and Stalker/Ministra portals.
- **Optional metadata services with user-supplied keys:** TMDB and OMDb. TheIntroDB needs no key.
- **GitHub Releases:** in-app update check and download.

## 2. Reporting

The repository root has no `SECURITY.md` yet, so there is no documented reporting channel in this repository. This is open item 15 below.

## 3. Known items

| # | Item | Status | Detail | Planned task | Source |
|---|---|---|---|---|---|
| 1 | Phone pages over plain HTTP; server listens on all interfaces; no warning on phone or TV | open | Use only on your own, trusted Wi-Fi. No warning text found in the code | P3 / S3 (warning, new texts in 10 languages) | `PhoneImport.kt:195`, `RemoteUi.kt:64, 73` |
| 2 | Access code had 4 digits | fixed | T-667: 6 digits. Device test pending | done (T-667) | `PhoneImport.kt` (`newCode`) |
| 3 | Failed-attempt counter and lock | partly fixed | Fixed: counter is `AtomicInteger`, random value from `SecureRandom`, check and count are one step (T-667). POSTs of other web pages are refused before the code check (T-667). Open: comparison is not constant-time | P3 / S2 | `PhoneGateLogic.kt`, `PhoneImport.kt` (`foreignRequest`) |
| 4 | `/listimport` accepted uploads without a code while phone search was active; up to 16 MB reserved per request | fixed | T-002: code required, limit 16 MiB (`MAX_LIST_UPLOAD`), body read in 64 KiB chunks, answer 413 when too large. Test on a TV or Fire TV: pending | done (T-002) | was `PhoneImport.kt:307-312`; audit finding 4 |
| 5 | Backup via `GET /backup?code=...` (optionally with playlists and credentials) over HTTP | partly fixed (T-668) | The playlists with logins are encrypted (file and Wi-Fi) with a password typed on the TV. Open: the rest of the backup is readable on the network, and `/send` and `/edit` carry logins over HTTP | with S2/S3 | `PhoneImport.kt:180, 337-346` |
| 6 | Phone page can change playlist addresses (main server, Xtream login, backup servers) with the same 6-digit code | open | T-082, maintainer decision (28 Nov 2026): code only, no confirmation on the TV. Playlist addresses can contain passwords, and the page shows them in the form. Use only on your own Wi-Fi | with items 1-3 | `PhoneEdit.kt`, `PhoneImport.kt` (`/edit`, `/edit/save`) |
| 6 | `Secrets` falls back to plaintext without Android Keystore | partly fixed | A hint exists in the settings, but it shows only when encryption was attempted in the current session. The fallback itself remains | none planned (decision pending) | `Secrets.kt:14-15, 41`, `SettingsHub.kt:1126` |
| 7 | Silent HTTPS-to-HTTP downgrade after a certificate hostname mismatch; used for Stalker login | open | Credentials can be sent unencrypted. Reported only through `Diag.report`. Behaviour decision open (audit section 14, point 6) | P3 / S4 | `TlsFallback.kt:47-65`, `StalkerApi.kt:20` |
| 8 | API keys in `Config.kt` | fixed | No keys in code. Values come from `secrets.properties` or user input | – | `Config.kt:18-58` |
| 9 | Release APK contains no keys | fixed | Verified for the APK in the repository root at the audit date (version 1.3) | – | audit section 2 |
| 10 | Google client secret could enter the APK through `secrets.properties` | open | `BuildConfig.GOOGLE_CLIENT_SECRET` is defined but unused; kept for the planned LiveSync (1.4). Status of resetting the old secret: unknown | before 1.4 | `app/build.gradle.kts:46-47` |
| 11 | App update | partly fixed (T-015) | HTTPS required for GitHub assets; a custom update URL may use HTTP. Before the installer opens, the app checks SHA-256 (when `update.json` gives one), package name, versionCode and signer certificate against the installed app. The hash only detects damaged downloads (it comes from the same release); the signer check is the real protection. A custom address or the GitHub API fallback has no hash. Not device tested yet (signer check and API below 28 unverified) | device test (T-015) | `AppUpdate.kt`, `UpdateVerify.kt`, `Round17Logic.kt` (`UpdateLogic`) |
| 12 | Parental-controls PIN has 4 digits | open | Lock after 5 failed attempts exists. Decision on a change pending | none planned | `ParentalLogic.kt:20-26` |
| 13 | Cleartext traffic allowed globally | open | Required for IPTV providers. No `networkSecurityConfig` | none planned | `AndroidManifest.xml:36` |
| 14 | Licence terms of TMDB and IMDb data | open | Unverified; to be documented only | PENDING | audit section 8 |
| 15 | No documented vulnerability reporting channel | open | No `SECURITY.md` in the repository root (audit section 6) | maintainer decision | repository root |
| 16 | Xtream backup servers receive the playlist's username and password | open (by design) | Credentials go only to addresses the user entered for that playlist (`HostFailoverLogic.pickGroup`). A backup entered without a scheme becomes `http://`, so with an `https` main server the credentials go over plain HTTP | T-009 follow-up (UI hint, decision pending) | `HostFailover.kt`, `PlaylistStore.kt` |
| 17 | Phone remote keys and wider image sources (T-160) | accepted (maintainer, 8 Dec 2026) | The new api name `key` lets anyone with the 6-digit code navigate the whole app on the TV (D-pad, Back, Play/Pause, areas, colour-key actions) and change the colour key bindings (`ckset`), not only search and start. Limits: only a fixed list of key names, at most about 12 keys per second (`RemoteKeyLogic.Limiter`), keys go only into the app's own window and only while it is in front (`RemoteNav`). The `/r` page may load images from `http:` and `https:` (CSP `img-src`, posters from TMDB or the provider); scripts stay inline only, other pages keep `img-src data:`. The phone's address becomes visible to the poster hosts. Items 1 to 3 weigh more with this change | none planned | `RemoteHub.kt` (`key`), `RemoteNav.kt`, `PhoneImport.kt` (`IMG_REMOTE`) |
| 18 | API keys from the phone remote (T-219) | accepted (maintainer request, 10 Dec 2026) | The phone remote server (`RemoteHub`) now also serves the existing `/keys` page (Setup > "API keys"), so anyone with the 6-digit code on the same network can overwrite the TMDB, OMDb, OpenSubtitles and SubDL keys. Write only: the keys are never sent back to the phone; blank fields keep the stored key. They travel over plain HTTP like everything on the phone pages (item 1). The MDBList key is still not on the phone pages. Since T-326a the keys form is served only after the code was checked (`GET /keys` shows the code field only, `POST /keys/open` checks it); before, the form was served without a check | none planned | `RemoteHub.kt` (`onKeys`), `PhoneImport.kt` (`/keys`, `/keys/open`, `mergeKeys`), `Config.kt` (`savePhoneKeys`) |
| 19 | Phone as keyboard for input fields (T-502) | accepted (maintainer request, 23 Dec 2026) | With the 6-digit code, the phone page can write into the input field that has the cursor on the TV (or the search field on screen). Same code check and lock as every page; `POST /api/type` sends the text in the body, at most 8 KB, at most about 12 requests per second; the TV cuts it to 500 characters and removes control and direction characters; typed text is never logged or stored by the server. Each field has its own id, so late input is refused. The content of address, login, key and password fields is never sent to the phone (only search texts, names and numbers are); PIN entry is not a text field and blocks phone typing. **The page runs over plain HTTP in the home network (item 1):** someone on the same network can read what is typed, including passwords and keys, and the code | none planned | `PhoneKeyboardLogic.kt`, `Ui.kt` (`Field`), `RemoteHub.kt` (`input`, `type`), `PhoneImport.kt` (`/api/type`) |
| 20 | Stream addresses of resume points (with the Xtream login) in backups and the live sync (audit S3-05) | partly fixed (T-622) | Fixed for everything written from now on: file backup, Wi-Fi transfer, Drive backup (manual and daily) and the live-sync file carry resume points with an empty address; playback looks it up from the list by id. Remains: the addresses stay in the app's own storage on the device and in the two local safety copies (before restore, before an automatic merge); backup files made earlier (on the device, shared, or in Drive) still contain them until they are deleted; a device on an older version still writes them into its own live file. Favourites and history hold ids only (a hash of the address), no addresses. Not device tested | delete old backup files; update all synced devices | `PortableResumeLogic.kt`, `Backup.kt`, `LiveMergeLogic.kt` |

Kids profile (T-688, #581): an app-level lock. It does not lock the TV (Home button, other apps) and clearing the app data removes
it together with all data. The lock uses the main profile's 4-digit PIN (item 12); its five-attempt lock is held in memory, so an
app restart resets the one-minute wait. Without a main PIN there is no lock, and the app says so.

## 4. Follow-ups found in T-002 (not in the audit)

Source: project note `t002_stand.md`.

| Item | Status | Detail |
|---|---|---|
| `/restore` reserves 4 MB up front (after the code check) | open | |
| ZIP parsing in `ListImport.kt` has no size limit | open | |
| Error message „Input incomplete or invalid“ (incomplete or invalid input) is shown for several different cases | open | Better messages need new texts in 10 languages (maintainer decision) |

## 5. Android configuration (facts, not status items)

- `allowBackup=false`, `usesCleartextTraffic=true`, `largeHeap=true` (`AndroidManifest.xml:35-37`).
- `BootReceiver` is exported (`AndroidManifest.xml:39-71`).
- Permissions include `SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES`, `SCHEDULE_EXACT_ALARM`, `FOREGROUND_SERVICE_DATA_SYNC` (`AndroidManifest.xml:11-18`).

## 6. Verified baseline

- The release APK for version 1.3 was built without API keys (audit section 2).
- `keystore.properties` and `local.properties` are ignored by Git (`.gitignore:15-19`).

## 7. Not checked

- Known vulnerabilities in dependencies (OSV-Scanner not run).
- mobsfscan not run.
- Android Lint, ktlint and detekt not run.
- No device test of the security items.

## 8. Planned work

Task status is tracked in `docs/REFACTORING-PROGRESS.md` and `docs/tasks/WORK_STATE.md`.

## Live sync of playlists and settings (T-690, #576)

- Each new area is off until the user switches it on, per device.
- Playlists (with logins and backup servers), own API keys and the address of an own TV guide travel only in the `secure`
  block of the live file: the crypto of the backups (`BackupPasswordLogic.block`: AES-256-GCM, key from PBKDF2-HMAC-SHA256,
  100,000 rounds) with the sync password. The ids of these entries (addresses) are inside the block too. No password, no
  keystore or an unreadable playlist list: nothing secret is sent or read.
- On the device, merge bases of the secret areas and the cached secret data of other devices are encrypted with the Android
  keystore (`ipvio_livesync_ext`, `files/livesync_ext.json`). Switching live sync off or disconnecting removes them.
- Readable in Drive (file of the app's own folder): names of hidden categories, list names, channel ids, settings values and
  profile names, as the unencrypted part of the backups already holds them.
- A wrong password is never read as "removed". The parental control PIN never travels; private categories of a profile with a
  PIN are not made public by another device.
- Limits: the eight-character minimum of the sync password is the only protection of the block against guessing by someone who
  can read the Drive account. Data from Drive is written into app settings only for a fixed list of files and keys.
- Not device tested.

## VPN and DNS (T-049e, T-049f)
- VPN: the WireGuard configuration (it contains a private key) is stored encrypted with the Android key store in `ipvio_vpn` and is refused when no key store exists. It is not part of the backup and never shown or logged. Without the kill switch (off by default, see below) traffic continues unprotected when the tunnel drops. The tunnel library is `com.wireguard.android:tunnel`.
- "Connect when the app starts" (T-735, off by default, key `auto` in `ipvio_vpn`): until the tunnel is up, requests can leave the device without the VPN (pictures, guide, update check, and after 8 s also the playlist download). Only the first playlist download and the start of the last channel wait. A resolvable server that does not answer looks "connected" (T-736). At the start no system window is opened and an active VPN app is left alone (`ConnectivityManager`, `TRANSPORT_VPN`), because `VpnService.prepare()` can hand the VPN to an app that was allowed before without asking.
- VPN warning (T-736): a tunnel that ends without the user leaves the traffic outside the VPN; the app only says so (window or notification), it does not block or reconnect. A silent server leaks nothing (the traffic goes into the dead tunnel). The check reads byte counters and the time of the last handshake of the tunnel every 5 to 15 s while the app is visible; nothing is stored or logged. In the background a silent server is not noticed. If Android ends the tunnel without ending the library's service, the app cannot see it (**unverified** per device).
- VPN kill switch (T-737, off by default, key `kill` in `ipvio_vpn`, not in the backup). Covers this app only. While the state is not "connected" (or "Continue without VPN"), `NetGate` refuses: OkHttp (`Net.base` and every derived client, image loader, DNS over HTTPS) by interceptors and by a proxy selector that points at a closed loopback port; Media3 (player, previews, DualView, track probe, downloads, licence requests) by `GatedDataSource`; own DNS lookups in `AppDns`; the trailer's WebView is not created. Loopback and private addresses written as numbers stay reachable, **except for Media3 over http or https**: its HTTP source follows redirects itself (no check per hop), so a local playlist proxy could send it to the provider outside the VPN. These requests are refused while blocked. **The proxy selector alone does not protect `HttpURLConnection`**: the OkHttp 2.7 code Android builds it on tries a direct connection after a failed proxy (read in the 2.7.5 sources, the Android fork itself not read). The app has no such connection outside `GatedDataSource`; a new one must pass the gate. **Not closed:** (1) the WireGuard library looks up its server's name and sends its packets (needed); (2) other apps: external player, YouTube or browser opened by a button, speech recognition, the launcher loading posters of "Continue watching" and recommendation rows, the package installer; (3) the WebView package's own background traffic, if it has any after the app used it earlier in the process (**unverified**); (4) Media3 asks a time server (NTP, UDP) for DASH streams that demand it; this follows only a manifest that was loaded while open; (5) buffered video that was already loaded can still be shown; (6) a tunnel that Android ends without ending the library's service is not seen (**unverified** per device). (7) **A configuration that does not route everything** (`AllowedIPs` without the whole IPv4 and IPv6 range where Android would not block the rest, or an `IncludedApplications`/`ExcludedApplications` list that leaves this app out): the state is "connected", the gate is open and traffic goes beside the tunnel. The file is accepted; the VPN page says so when the kill switch is on (`VpnLogic.coversApp`). Android's own "Block connections without VPN" is the only protection for the whole device.
- Own DNS: plain DNS over UDP sends the names of the visited hosts unencrypted to the chosen server; the https form (DNS over HTTPS) encrypts them. If the server does not answer, the device DNS is used (so the setting cannot lock the app out, but it also does not guarantee the DNS is used). The setting covers the app's OkHttp traffic, not the video stream.

## Login file for an Xtream playlist (T-169, issue #226)
- A playlist can have an optional address of a JSON file with `xtream_server`, `xtream_user` and `xtream_pass` (Settings > Playlists > Edit). The file is read at the start and at every refresh; a changed login goes through the normal address change (checked first, the stored list stays when it fails).
- Address rules (`RemoteConfigLogic`): `https://` always; `http://` only for home-network addresses (private IPv4 ranges, loopback, `localhost`, `.local`, single-label names) and only after the user switched "Allow unencrypted in the home network" on; every other address and scheme is refused. A redirect from https to http is not followed. The file is limited to 4096 bytes; only the four fields are read.
- Open: plain HTTP in the home network can be read or changed by someone on the same network; the file holds the login. This is why it needs the permission. The address is stored encrypted like the playlist list (key `rc_enc_<key>` in the `ipvio` preferences; plain text only on a device without a key store, as for the list). The values of the file are never written to logs or messages.
- The setting is not part of the backup.

## Issue helper on GitHub (T-487)
- Anyone can open an issue, so its text is not trusted. Claude gets it in a job with a read-only token and three tools (Read, Grep, Glob): no commands, no web, no files outside the checkout, not `.git`.
- Logins in playlist addresses and portal MAC addresses are removed before Claude sees the text (`prepare_issue.py`), and the reporter is warned.
- A second job without Claude and without its secret posts the answer. `post_issue_reply.py` allows only labels from a fixed list and links to this project, removes HTML, pings nobody, and refuses an answer that looks like it holds a token.
- Left over: a wrong or odd answer is possible. It is marked as automatic.

## ClearKey keys from playlists (T-680)

ClearKey keys come from the playlist and are stored in plain text on the device, like the playlist itself (`IPTV.md`). They are not
logged, not shown, and not part of backups or sync. A ClearKey license server named by a playlist gets a request with the key IDs and
the headers the playlist gives for it; playlist input is untrusted, only `http` and `https` addresses are accepted.
