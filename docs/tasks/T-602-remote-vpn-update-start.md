# T-602 Phone remote, VPN, update, app start

Findings S15-06, 12, 13, 14, 18 and S1-13, 17 (`docs/audit/stage-15-*.md`, `stage-01-*.md`). Not device tested.

## Cause and change
| Finding | Change |
|---|---|
| S15-06 a "Play" sent while the app is in the background starts hours later | The request carries its time. It is dropped when the app takes it up more than 60 s later. Once taken up in time, the waiting for a list that still loads is as before |
| S15-12 the QR address can be the VPN tunnel's | Addresses of point-to-point interfaces are used only when there is no other |
| S15-13 phone searches go on when typing does | A search ends when a longer or shortened form of its text arrives. Unrelated texts (a second phone) do not end each other |
| S15-14 key store work on the main thread | VPN server name read once per stored file, in the background; reading when connecting, storing a file and storing the MDBList key from the phone off the main thread |
| S15-18 the downloaded update stays in the cache | At the start the app's own `updates/ipvio-update.apk` is deleted when its version is installed or older |
| S1-13 one frame thread per activity | Ended in `onDestroy` |
| S1-17 early crashes not recorded | `CrashLog.install` is the first step of `onCreate` |

Routes, parameters, page texts, stored names and the order of the start picture are unchanged. The server line on the VPN page can
appear a moment after the page.

## Affected files
`MainActivity.kt`, `RemoteHub.kt`, `PhoneImport.kt`, `AppVpn.kt`, `VpnSettings.kt`, `Config.kt`, `AppUpdate.kt`,
`RemoteStartLogic.kt` (new), `RemoteStartLogicTest.kt` (new).

## Test results (24 December 2026)
- `testDebugUnitTest` with `assembleDebug`: successful. 582 classes, 4,445 tests, 0 failures, 2 skipped.
- protected-check (against the audit branch), ui-check, focus-check, untranslated-check: clean. english-check: one existing German key on a moved line.
- behaviour-check: 1 marker changed (below).
- Only the rules are tested on the JVM. **Not run:** the phone pages against a TV, the background case of S15-06 (it rests on the
  screen not being recomposed while the app is in the background), VPN, the update clean-up, crash at start. No pictures: the VPN
  server line needs a stored file and a key store.

## Not done
- From T-585 (smart rows and hubs keep their titles until shown): needs a new function in `SmartCatTitles.kt` (not in this task);
  dropping them on every list change could empty the rows for a moment, for a gain that ends when Home is shown.
- S15-18, a broken download: a file that cannot be read has no version, so it stays until the next download replaces it.
- S21-08 (part): left out as ordered.

## Texts for the shared files

### CHANGELOG.md
- Phone remote: "Play" sent while the app is in the background no longer starts hours later; searches follow your typing; the QR code avoids the VPN address. An installed update is removed from the cache; VPN settings no longer wait for the key store (T-602, B-882). Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-882 Phone "Play" is not started late, downloaded update is cleaned up (T-602)

- Expected: a "Play" from the phone that the TV cannot take up within a minute is dropped. After an update the downloaded file is gone at the next start. The QR code shows the address of the home network, also with a VPN on a cabled box.
- Marker: `PlayRequestLogic.tooLate(android.os.SystemClock.elapsedRealtime() - r.at)` in `app/src/main/java/com/ipvio/stream/MainActivity.kt`
- Marker: `UpdateCacheLogic.done(code, currentCode(c))` in `app/src/main/java/com/ipvio/stream/AppUpdate.kt`
- Marker: `LanAddressLogic.pick(` in `app/src/main/java/com/ipvio/stream/PhoneImport.kt`
- Test steps (**not device tested**): 1. Press Home on the TV, send "Play" from the phone, open the app after two minutes: nothing starts. 2. Send "Play" with the app in front: it starts. 3. VPN on, open the QR code. 4. Install an update, start twice, check the storage use.
- Status: JVM tests for the rules; **not device tested**.

Changed marker of B-055 (replace the `SearchDb.find` line for `RemoteHub.kt`):
- Marker: `try { SearchDb.find(it, text, stop) } catch (e: CancellationException) { throw e }` in `app/src/main/java/com/ipvio/stream/RemoteHub.kt`

### docs/TESTING.md
| T482 | Phone remote, VPN, update, start (T-602): `RemoteStartLogicTest` (late "Play", overtaken searches, QR address, downloaded update). Device steps: B-882 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-602 (B-882, TESTING T482): S15-06, 12, 13, 14, 18, S1-13, 17 done; unit tests and debug build green, not device tested. T-585 point left out.

## Status
Done on the branch; device test by the maintainer open.
