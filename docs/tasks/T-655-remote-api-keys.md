# T-655: "API keys" on the phone remote

## Goal
1. Tapping "API keys" on the remote page opens Settings > API keys on the TV.
2. The phone, which already holds the remote's code, is not asked again.
3. Fix: the code shown by "Enter on phone" on the API keys page was refused as wrong.

4. Added by the maintainer (relayed): the first opening of the remote on a phone must be confirmed with the code on the TV; the QR
   code alone is not enough. After that no further code on that phone.

## How long a phone stays confirmed
The code is made when the remote server starts and lives in memory only; the phone keeps the accepted code in the browser's
`localStorage` for the TV's address and port.
- Closing the tab, scanning again, restarting the phone: stays confirmed.
- Restart of the app or of the TV (also when Android ends the app in the background): new code, the phone asks once again.
- There is no button for a new code; a new code only comes with a new app start.
- Also asked again: the TV has another IP address or the server another port, a private tab, or the browser data was cleared.
The first request with an old code counts as one failed attempt (as before).

## Cause of 3
The phone remote serves on port 8765 with its own code. Every settings page with a phone entry started another server (8766, ...)
with a new code. The phone still had the remote's `/keys` page open (opened by "API keys", asking for a code), so the code read from
the TV was checked by the remote's server and refused. Found by reading the code and reproduced between two servers in a JVM test;
not reproduced on a device.

## Change
- `PhoneGate` (`PhoneGateLogic.kt`): code and failed-attempt lock. While the remote runs, new servers take over its gate. This covers
  API keys, transfer, list import, VPN, playlist edit, add playlist and diagnostics. Not the content choice screen: its QR code
  contains its code, which would hand out the remote's code, so it keeps its own.
- The remote's QR code is `/r` without `?code=` (the route and the parameter stay).
- Remote page: "API keys" posts the held code to the existing `POST /keys/open`; a right code also opens the TV page.
  Other code fields are not filled in (T-326a: the code is typed), also not on "Stalker portal and more".
- TV page: keys that arrive through the remote's server update the fields.

## Security
The code check and the lock are unchanged. No new route or parameter. New: the accepted code is stored in the phone's browser (`localStorage`); nothing new is stored on the TV. No key is logged or sent to the phone.
Consequence of one code: while the remote runs, whoever holds its code can also use the other phone pages of the TV while they are
open (before, each needed its own code from the screen). If the remote is off, each page has its own code as before.

## Affected files
`PhoneGateLogic.kt` (new), `RemoteUi.kt`, `ContentChoiceScreen.kt`, `PhoneImport.kt`, `RemoteHub.kt`, `RemoteLogic.kt`, `MainActivity.kt`, `SettingsHub.kt`,
`PhoneGateLogicTest.kt` (new).

## Acceptance criteria
B-980.

## Manual test steps (Fire TV / Android TV and a phone in the same Wi-Fi)
1. Restart the app. TV menu > phone remote, scan the QR code: the phone asks for the code; enter it. Scan again: no question.
   On the phone: Setup > "API keys". The phone shows the keys form without asking for a
   code; the TV closes the QR card and shows Settings > API keys.
2. Type a test key in one field on the phone and send it. It appears in that field on the TV at once; the other fields are unchanged.
   Press "Save and check".
3. On the TV press "Enter on phone". The code is the same as the remote's. Scan the QR code, type the code: the form opens. Also type
   it into a `/keys` page that is still open from the remote: accepted.
4. Start a video, then tap "API keys" on the phone: the video closes and the API keys page opens.
5. Simple mode on: "API keys" opens the form on the phone, the TV stays where it is.
6. Home button on the TV (app in the background), tap "API keys" on the phone, open the app again: it does not jump to the page.
7. Open `/keys` in a private tab and enter a wrong code five times: locked for one minute.
8. Restart the app, leave the phone page open, open the remote again (new code), tap "API keys": the phone asks for the new code once,
   then shows the form.

## Test results
- `./gradlew testDebugUnitTest assembleDebug` (JDK 25, Android SDK 37.1): 4,834 tests, 0 failed, 3 skipped; debug APK built.
- Browser run (Chromium against the real `PhoneImport` on localhost, temporary harness): first opening without code asks for it (no
  request before), a wrong code is refused and not stored, a new tab after the right code does not ask; Setup > "API keys" shows the
  keys form without a code prompt, the TV callback fires, a sent key arrives; no script errors.
- behaviour-check, ui-check, focus-check, untranslated-check: no findings.
- **Not tested:** on a TV or a real phone; the TV navigation, focus and field update.

## Status
Implemented, not device tested.
