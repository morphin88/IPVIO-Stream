# T-219 – API keys on the phone remote (Setup)

## Goal
The maintainer (10 Dec 2026): add the API keys to the phone remote page under Setup, so they can be entered from the phone. A phone page for the keys (`/keys`) already existed, but only on the temporary server of Settings > API keys > "Enter on phone".

## Changes
- `app/src/main/java/com/ipvio/stream/RemoteHub.kt`: the phone remote server gets the `onKeys` handler, so `/keys` works there too (and the start page lists it).
- `app/src/main/java/com/ipvio/stream/Config.kt`: `savePhoneKeys` stores the keys from the phone; keys it did not send keep their value.
- `app/src/main/java/com/ipvio/stream/PhoneImport.kt` (`PhoneImportLogic`): pure `mergeKeys`; the keys page fills the code from the remote page (`sessionStorage` `ipvio_code`, same origin, stays on the phone).
- `app/src/main/java/com/ipvio/stream/RemoteLogic.kt`: Setup row "API keys" (existing dictionary key "API-Schlüssel") that opens `/keys`.
- Tests: `PhoneImportTest` (3 cases), `RemoteLogicTest` (1 case).

## Not changed
Routes `/r`, `/b/CODE` and their parameters; the `/keys` route and form fields; the code check and lockout; SharedPreferences names and keys (`ipvio_keys`: `tmdb`, `omdb`, `opensubtitles`, `subdl`); backup; the MDBList key (stays off the phone pages, own encrypted file).

## Acceptance criteria
1. Setup on the phone remote shows "API keys"; it opens the keys page with the code filled in.
2. Keys sent from the phone are stored on the TV; keys not sent stay unchanged.
3. A wrong code changes nothing; the lockout after 5 tries applies.
4. Settings > API keys > "Enter on phone" works as before.

## Risks
Security (CLAUDE.md section 6, secrets and phone-to-TV transfer; requested by the maintainer): anyone with the code on the same network can overwrite the keys while the phone remote runs. Write only, plain HTTP as all phone pages. Recorded as item 18 in `docs/SECURITY.md`.

## Documentation
Register B-218, `docs/PHONE.md`, `docs/SECURITY.md` item 18, TESTING T47, CHANGELOG.

## Test results
- `RemoteLogicTest` 20/20 passed with kotlinc 2.0.21 (no Gradle).
- `PhoneImportTest`: needs Android classes in its compile path; runs in CI only.
- behaviour-check: no new missing marker. protected-check: no change.
- Device test: not run.

## Status
Implemented on request (maintainer, 10 Dec 2026). Not device tested.
