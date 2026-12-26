# T-648: The phone moves to the content choice by itself

Status: implemented, **not device tested**. Branch `claude/t639-phone-forward`.
## Goal

After a playlist is sent from the phone (`/send`), the phone page stays, says the playlist is loading and opens the content choice
(`/choose`, T-324) by itself. No second scan, no code typed again. When nothing is asked, the page says to look at the TV.

## How it works

- `PhoneHandoverLogic.kt` (no Android): one handover at a time, with a random ticket, the address of the sent playlist, a limit of
  15 minutes and one delivery. It also builds the waiting page.
- `PhoneImport.kt`: `/send` and `/upload` answer with the waiting page when `follow` returns a ticket. New route
  `GET /send/status?code=&t=`. Existing routes and parameters are unchanged.
- `AddPlaylistScreen.kt`: sets `follow` (TV only, switch on, no stored choice) and ends the handover when the load returns.
- `PlaylistStore.kt`: `ContentAsk.url` names the playlist of a first choice.
- `ContentChoiceScreen.kt`: offers port and code of its server to the waiting phone, withdraws them when the question closes and
  closes the QR card when the phone arrives.

The first server keeps running during the load, so the choice server usually gets the next port. The phone is told that port and
keeps the host name it already uses.

## Security

- The code of the choice server is given only to the request that carries the first server's code **and** the ticket of the page
  that sent the playlist, once, within 15 minutes.
- A wrong code counts as a failed attempt as on every page; the lock is kept. A right status request does not reset the counter,
  so the asking every two seconds cannot lift the lock.
- Unchanged: plain HTTP in the local network (known open item, CLAUDE.md section 10).

## Where no waiting page is shown

- "Choose content before loading" off, or the playlist has a stored choice: "Sent. Now look at the TV." at once.
- Phone or tablet as the main device: no choice server is started, so the same page at once.
- Remote page (`RemoteHub.kt`, `/r` and its `/` form): unchanged. The playlist is added in the background while the app is in use.
  According to the code the content question is only drawn on the "Add playlist" and loading screens (no list shown), so there is
  usually no choice server to send the phone to. **Unverified, possibly an older problem:** such a background add may wait for an
  answer that no screen shows. Not changed here; needs its own task.

## Acceptance criteria and manual test steps

Fire TV or Android TV and a phone in the same Wi-Fi, "Choose content before loading" on. Repeat step 1 with an M3U link, an Xtream
login and a playlist with many categories.

1. TV: Add playlist. Phone: scan, send the playlist. The phone shows "Loading playlist" and stays.
2. When the TV shows the content choice, the phone opens it by itself (no scan, no code). The QR card on the TV closes, and the TV
   screen behind it is usable with the D-pad (check where the focus is).
3. Phone: choose and "Done". The TV loads exactly that choice.
4. Again with another list: choose on the TV while the phone page is still waiting or already there. The TV works as before.
5. Settings > Playlists > turn "Choose content before loading" off, send a playlist: "Sent. Now look at the TV." at once.
6. Send a wrong address: after the load fails the phone says to look at the TV (no endless waiting).
7. Lock the phone right after sending, unlock it when the TV asks: the page moves on, or says to look at the TV.
8. Upload a playlist file from the phone: same as steps 1 to 3.
9. Scan the QR code on the TV card with a second phone: works as before.
10. Phone or tablet as the main device, send from a second phone: "Sent. Now look at the TV."
11. Phone language German and one other (for example Turkish): the waiting page is in that language.

## Test results

- `testDebugUnitTest assembleDebug` (JDK 25; a session-local Gradle init script used the Google mirror of Maven Central, not
  committed): successful, 4,800 tests, 0 failed, 3 skipped, debug APK built.
- The waiting page script was run in Chromium against a stub server: it moves to `/choose` on the other port, shows "Sent. Now
  look at the TV." on `tv`, and does the same when the server stops answering.
- behaviour-check (2336 markers, 0 missing), ui-check, focus-check, untranslated-check: clean.
- **Not device tested.** TV card, focus and real phone browsers are unverified.
