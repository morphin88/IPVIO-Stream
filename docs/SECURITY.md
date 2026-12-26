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
| 2 | Access code has 4 digits | open | | P3 / S2 (6 digits) | `PhoneImport.kt:38` and the `maxlength="4"` lines |
| 3 | Failed-attempt counter and lock | partly fixed | Fixed: counter is `AtomicInteger`, random value from `SecureRandom`. Open: the "locked?" check and the increment are not atomic together; comparison is not constant-time | P3 / S2 | `PhoneImport.kt:170, 172, 254-263` |
| 4 | `/listimport` accepted uploads without a code while phone search was active; up to 16 MB reserved per request | fixed | T-002: code required, limit 16 MiB (`MAX_LIST_UPLOAD`), body read in 64 KiB chunks, answer 413 when too large. Test on a TV or Fire TV: pending | done (T-002) | was `PhoneImport.kt:307-312`; audit finding 4 |
| 5 | Backup via `GET /backup?code=...` (optionally with playlists and credentials) over HTTP | open | Follows from item 1 | with S2/S3 | `PhoneImport.kt:180, 337-346` |
| 6 | Phone page can change playlist addresses (main server, Xtream login, backup servers) with the same 4-digit code | open | T-082, maintainer decision (28 Nov 2026): code only, no confirmation on the TV. Playlist addresses can contain passwords, and the page shows them in the form. Use only on your own Wi-Fi | with items 1-3 | `PhoneEdit.kt`, `PhoneImport.kt` (`/edit`, `/edit/save`) |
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
| 17 | Phone remote keys and wider image sources (T-160) | accepted (maintainer, 8 Dec 2026) | The new api name `key` lets anyone with the 4-digit code navigate the whole app on the TV (D-pad, Back, Play/Pause, areas, colour-key actions) and change the colour key bindings (`ckset`), not only search and start. Limits: only a fixed list of key names, at most about 12 keys per second (`RemoteKeyLogic.Limiter`), keys go only into the app's own window and only while it is in front (`RemoteNav`). The `/r` page may load images from `http:` and `https:` (CSP `img-src`, posters from TMDB or the provider); scripts stay inline only, other pages keep `img-src data:`. The phone's address becomes visible to the poster hosts. Items 1 to 3 weigh more with this change | none planned | `RemoteHub.kt` (`key`), `RemoteNav.kt`, `PhoneImport.kt` (`IMG_REMOTE`) |
| 18 | API keys from the phone remote (T-219) | accepted (maintainer request, 10 Dec 2026) | The phone remote server (`RemoteHub`) now also serves the existing `/keys` page (Setup > "API keys"), so anyone with the 4-digit code on the same network can overwrite the TMDB, OMDb, OpenSubtitles and SubDL keys. Write only: the keys are never sent back to the phone; blank fields keep the stored key. They travel over plain HTTP like everything on the phone pages (item 1). The MDBList key is still not on the phone pages. Since T-326a the keys form is served only after the code was checked (`GET /keys` shows the code field only, `POST /keys/open` checks it); before, the form was served without a check | none planned | `RemoteHub.kt` (`onKeys`), `PhoneImport.kt` (`/keys`, `/keys/open`, `mergeKeys`), `Config.kt` (`savePhoneKeys`) |
| 19 | Phone as keyboard for input fields (T-502) | accepted (maintainer request, 23 Dec 2026) | With the 4-digit code, the phone page can write into the input field that has the cursor on the TV (or the search field on screen). Same code check and lock as every page; `POST /api/type` sends the text in the body, at most 8 KB, at most about 12 requests per second; the TV cuts it to 500 characters and removes control and direction characters; typed text is never logged or stored by the server. Each field has its own id, so late input is refused. The content of address, login, key and password fields is never sent to the phone (only search texts, names and numbers are); PIN entry is not a text field and blocks phone typing. **The page runs over plain HTTP in the home network (item 1):** someone on the same network can read what is typed, including passwords and keys, and the code | none planned | `PhoneKeyboardLogic.kt`, `Ui.kt` (`Field`), `RemoteHub.kt` (`input`, `type`), `PhoneImport.kt` (`/api/type`) |
| 20 | Stream addresses of resume points (with the Xtream login) in backups and the live sync (audit S3-05) | partly fixed (T-622) | Fixed for everything written from now on: file backup, Wi-Fi transfer, Drive backup (manual and daily) and the live-sync file carry resume points with an empty address; playback looks it up from the list by id. Remains: the addresses stay in the app's own storage on the device and in the two local safety copies (before restore, before an automatic merge); backup files made earlier (on the device, shared, or in Drive) still contain them until they are deleted; a device on an older version still writes them into its own live file. Favourites and history hold ids only (a hash of the address), no addresses. Not device tested | delete old backup files; update all synced devices | `PortableResumeLogic.kt`, `Backup.kt`, `LiveMergeLogic.kt` |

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

## VPN and DNS (T-049e, T-049f)
- VPN: the WireGuard configuration (it contains a private key) is stored encrypted with the Android key store in `ipvio_vpn` and is refused when no key store exists. It is not part of the backup and never shown or logged. No kill switch: if the tunnel drops, traffic continues unprotected (open item). The tunnel library is `com.wireguard.android:tunnel`.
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
