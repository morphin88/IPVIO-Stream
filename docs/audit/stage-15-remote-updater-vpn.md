# Audit stage 15: phone remote, updater, VPN

- Read at commit `39a20c1` (`origin/audit/night-2026-12-24`). Before writing, the branch had moved to `7ce85ca` (T-585). No file of this
  stage changed in between, nor `ListImportApply.kt`, `MainActivity.kt` and `PlaylistStore.kt`, which findings point to.
- Read completely: all 29 files of stage 15 (`stage-files.py 15`). Files not read: none.
- Callers outside the stage were read in the parts that matter for a finding, not completely.
- Everything comes from reading the code, except S15-01 and S15-07: the phone page `/r` was run in Chromium against a small stand-in for
  the TV server with the same code check (outside the repository). Nothing was built or run on a device. **unverified** marks what is not proven.
- Paths are in `app/src/main/java/com/ipvio/stream/`. "Limit?": "yes" = a proposal or a plan, not a fix.

Findings: critical 0, high 1, medium 9, low 8.

## Findings

| ID | File:line | Category | Severity | Finding | Proposal | Risk of the fix | Limit? |
|---|---|---|---|---|---|---|---|
| S15-01 | `RemoteMore.kt:33-58`; `RemoteLogic.kt:568-578`; `PhoneEdit.kt:46-60` | Bug, data | high | The phone names a playlist only by its place in the list. After a deletion the numbers on the phone page are old until it loads the list again: the next "Delete" removes a different playlist than the one the phone asked about | The TV remembers the addresses of the list it last sent (`pls`) and finds the playlist by that address; gone = the error answer that exists. Same for `plmain`, `plren`, `plcred` | Low: no route, parameter or text changes | no |
| S15-02 | `VpnSettings.kt:103-106` | Crash | medium (number of devices **unverified**) | "Connect VPN" starts Android's VPN permission window without a guard. On a device whose system lacks that window, `launch` throws `ActivityNotFoundException` and the app closes. The file picker beside it (`:87`, `:109`) got exactly this guard in T-050 | `try/catch` as for the picker; show the existing text for a refused permission | None | no |
| S15-03 | `ListImportApply.kt:90-112`; `RemoteHub.kt:86`; `PhoneImport.kt:577-588`; `RemoteLogic.kt:551` | Bug, data | medium | Importing a file without readable titles empties the lists imported before. A wrong file (a photo, any text) counts as "Letterboxd", a Trakt JSON as "Trakt"; both statuses are then stored empty. The same happens when the playlist is not loaded yet, or when the upload broke off in a way that leaves no title | Store nothing when no title was read, or when none was found while no playlist is in memory | Low. An export that is really empty no longer clears the lists | no |
| S15-04 | `RemoteMore.kt:71-88`, `145-151`; `CatOrder.kt:49-68`; `CatOrderLogic.kt:22-31` | Bug, data | medium (large lists in database mode) | The phone lists the movie and series categories from the database, but moves them inside the categories of the titles in memory. A category without a title there answers "Error". Moving another one stores an own order without the missing ones, so on the TV all of them jump behind the rest | In database mode take the names from `DbCats.shown`, as `vcats` does | Low | no |
| S15-05 | `PhoneEdit.kt:52-57`; `PlaylistEditDialog.kt:182-192`; `PlaylistStore.kt:2889`, `3023-3026`, `3830` | Bug | medium | Content types and a new address of the main list saved together: the change of the types takes the load lock first, so the address change is refused and the old address stays. The phone says "Saved"; the reason shows only in Settings > Playlists on the TV. The edit window on the TV does the same | Check the address first (it takes the new types along), then apply the types only if that failed | Low to medium: order of two background steps | no |
| S15-06 | `RemoteHub.kt:236-247`; `RemoteMore.kt:129-134`; `MainActivity.kt:928-933` | Bug | medium (not tried on a device) | "Play" from the phone while the app is in the background answers "Playing on the TV", but nothing starts. The request stays, and its age is counted only from the moment the app is opened again: the title then starts by itself, hours later | Put the time into the request (`Play`) when it arrives and use that for `OpenRequestLogic.expired`, with a short limit when the app was not in front | Low | no |
| S15-07 | `RemoteLogic.kt:417`, `432-436`, `506-523`, `800-810`; `PhoneImport.kt:421-430` | Bug | medium | The page sends three or four calls at once, and each one with a wrong code counts as an attempt. An old tab (code from before a restart of the app) uses up four of five attempts by opening; a reload locks all phones for a minute, and the right code is refused then. Without a code, the second typing error locks. B-156 promises five tries | In the page: check a code with one call and let the others wait for it; drop the code in the address once it was refused | Low: page script only, the server rules stay | no |
| S15-08 | `PhoneImport.kt:421-430`; `RemoteLogic.kt:782-785`, `806` | Security | medium | One counter for all devices, set to 0 by every right code. An open phone page asks every 2 to 3 s with the right code, so another device in the network can try four codes every 2 s without ever being locked: all 9,000 codes in about 75 minutes instead of 30 hours. The other way round, any device can lock out the real phone with five wrong codes a minute | Count per device address; let only a right code from the same address reset it. Together with PR #381 (six digits), which does not change this point | Medium | yes: authentication |
| S15-09 | `PhoneImport.kt:343-348`; `RemoteHub.kt:75-77` | Crash, security | medium (needs a device in the home network that does it on purpose) | Every connection gets its own thread, without a limit and before the code is checked; an idle one holds it for 15 s. If no further thread can be started, the error is not caught and the app ends. If `accept` fails once, the loop ends for good, while the TV goes on showing address and code of a dead server | Limit the connections, catch a failed thread start, go on after a failed `accept`, mark the server as stopped when it ends. PR #381 has a limit (6), but still ends the loop | Low. The limit must leave room for the parallel calls of the page | no |
| S15-10 | `RemoteHub.kt:86`; `ListImportApply.kt:90-104`; `ListImport.kt:16-43` | Main thread | medium (time **not measured**) | A list sent from the phone (up to 16 MB, a ZIP without a limit once unpacked) is unpacked and read on the main thread; outside the database mode it is also matched against all titles there. The two other callers (`AddPlaylistScreen.kt:119`, `ListImportUi.kt:58`) do the same | Read and match in `dbScope`, only `apply` on the main thread; limit the unpacked size (`docs/SECURITY.md` section 4) | Low | no |
| S15-11 | `RemoteMore.kt:160-175` | Bug | low | A movie or series category hidden on the phone is gone from the phone's list at once, because the list holds only shown categories. Its "Show" button can never appear; only the TV can bring it back | Add the hidden categories of the area to the list | Low | yes: the phone list changes |
| S15-12 | `PhoneImport.kt:754-760` | Bug | low (**unverified** on a device) | The address in the QR codes is the first private address of any interface. With a VPN on that is possibly the one of the tunnel, which the phone cannot reach. With the order of names a `HashMap` gives (as I remember Android's code), this hits devices on a cable, not on Wi-Fi | Prefer interfaces that are not point-to-point (`isPointToPoint`), keep the old choice as fallback | Low | no |
| S15-13 | `RemoteHub.kt:135-147` | Speed | low | Searches from the phone are not stopped when typing goes on: each pause of 0.3 s starts another full pass, next to the older ones. The TV's own search ends old passes since T-584 | Count the searches and give `SearchDb.find` its `stop` | Low | no |
| S15-14 | `VpnSettings.kt:67`, `76`, `90`; `AppVpn.kt:46-59`, `75`; `RemoteHub.kt:88`; `Config.kt:80-86` | Main thread | low (time **not measured**) | Key store work on the main thread: the server name on the VPN page is decrypted while composing, again on every change of state; the stored file when connecting; storing the file, and the MDBList key when it comes from the phone | Remember the server name per `configVersion`, read and store in the background | Low | no |
| S15-15 | `VpnSettings.kt:75`; `ListImportUi.kt:56`; `PhoneImport.kt:107-126`, `474` | UX | low | The phone pages of the VPN import and the list import also show the three playlist forms at the top. What is sent there is dropped, but the phone says "Sent. Now look at the TV." | Leave the forms out where nobody receives them | Low | yes: visible |
| S15-16 | `RemoteHub.kt:210-216` | Bug, race | low | The star of a channel: the change is posted to the main thread, then the answer is worked out from the current state. If the main thread was faster, the phone shows the opposite | Read the state before posting | None | no |
| S15-17 | `RemoteHub.kt:97`; `RemoteLogic.kt:726`, `731-732` | Bug | low | The QR card on the TV closes on every call except `state` and `input`. Since T-382 an open Remote tab also asks for `quick` by itself every 30 s, so the card for a second phone disappears while it is being scanned | Leave out `quick` too | None: opening the Remote tab also sends `ckeys` | no |
| S15-18 | `AppUpdate.kt:202-234` | Storage | low | The downloaded update (25 MB for 1.5.8) stays in the cache after the installation, also a part of it after a broken download. Only the next update deletes it | Delete the folder at the start when no download runs | Low: not while the installer is open | no |

## S15-01 in detail

**Input:** three or more playlists. On the phone, Setup > Playlists: "Delete" on A, confirm, then within 0.8 s "Delete" on B, confirm.

**Path:** the page builds each button with the number from its last `pls` answer (`RemoteLogic.kt:569-577`). After a deletion it loads the
list again only after 800 ms, and the confirmation window stops that timer. The second call therefore carries the old number.
On the TV `pldel` only checks that the number exists (`RemoteMore.kt:57`); `removeAsync` then turns it into an address
(`PlaylistStore.kt:2958`), after A is already gone. `remove` deletes files, settings, end date and login file (`PlaylistStore.kt:1104-1120`).

**Tried in the browser:** lists A, B, C, D; confirmed were A and B; the stand-in server, which removes by number as the TV does, deleted A and C.
With a pause of 2 s between them, A and B were deleted.

**Nothing else catches it:** the window on the phone names B, the TV asks nothing. The same happens without hurry when a playlist was deleted
on the TV or on another phone while the page was open. With `plcred` the new login is checked first, so a mix-up mostly fails there.
The edit window on the TV is also opened by position (`SettingsHub.kt:1606`, noted in stage 14): a deletion from the phone puts another playlist under it.

## S15-02 in detail (crash)

`AppVpn.consentIntent` returns the intent of Android's own window (`VpnService.prepare`), and `consent.launch(i)` runs directly in the button.
The launcher passes the exception of `startActivityForResult` on, and nothing above it catches it. It needs a stored WireGuard file. Whether
a Fire TV or a TV box in use lacks the window is **unverified**; T-049 lists it as an open question.

## Speed findings: how often, over how much

| ID | How often | Over how many entries |
|---|---|---|
| S15-10 | once per import | all rows of the file; outside the database mode also all titles in memory |
| S15-13 | every pause in typing on the phone | up to 2,000 hits each for movies and series, read from the database |
| S15-14 | every composition of the VPN section with a stored file | one decryption |

## One line each

- `RemoteMore.kt:219-220`: when more than 2,000 games are remembered, the ones just sent are forgotten too; "Watch" and "Keep" then fail once.
- `VpnSettings.kt:114-117`: leaving the page right after "Delete VPN configuration" can end the job after the disconnect; the file then stays.
- `UpdatePrompt.kt:36`, `45`: installed version read from the package manager again for every percent of the download.
- `PhoneImport.kt:356-365`: the request head is read byte by byte from the socket; an open phone page asks every 2 to 3 s.
- `RemoteLogic.kt:554-558`, `RemoteHub.kt:190-203`: `manage()` is never called, so the page does not use `groups` and `hide` (the routes are protected).
- `PhoneImport.kt:377-383`: a form over 8 KB is read as empty, says "Wrong code" and counts as an attempt.

## Unverified

- `HiddenCats`, `CatFavs`, `SportHubFavs` and `SportLeagues` are set up from the server thread when the phone comes first, without a lock. A change on
  the TV in that moment could store a list that was only partly read.
- `RemoteBrowse.kt:53`, `71` read the hidden categories again on the server thread; a change on the TV in the same moment could be taken back.

## Seen again, already known (not counted)

- S13-02: the update download is cancelled with the page, and a second one deletes the file of the first.
- S3-23: a backup over 4 MB can be downloaded, but not restored (`PhoneImport.kt:637`).
- S2-23: a playlist sent from the phone while another one loads is dropped (`PlaylistStore.kt:2947`); the phone says "Sent".
- `docs/SECURITY.md` items 1 to 6, 11, 12, 17 to 19: plain HTTP, four digits, passwords on the edit page, custom update address over HTTP.
- PR #381 (phone pairing, open): six digits, a new code per start, requests from other sites refused, a limit of connections (S15-09).

## Checked, no finding

- Update: hash, package, version and signer are checked before the installer opens; an unreadable signer is left to Android on purpose (T-180).
- Text from playlists and the TV on the phone pages is set as text or escaped; file names of uploads cannot leave their folder.
- Private titles are left out of search, "Continue watching", quick start and browsing on the phone.
- The login file (T-169): size, scheme, redirects and address rules hold; values are not logged.
- The WireGuard file is stored encrypted or not at all, and is not part of the backup.
