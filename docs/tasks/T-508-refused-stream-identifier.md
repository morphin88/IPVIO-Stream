# T-508 – Streams refused with 403 since 1.5.8

## Goal
Issue #478: the playlist loads, but every channel and movie ends with HTTP 403 since 1.5.8; 1.5.7 plays them.

## Cause
Up to 1.5.7 streams carried Android's own identifier. T-235 (1.5.8) gave them the identifier of the playlist, "VLC/3.0.21 LibVLC/3.0.21", because some providers accept only that one (#104, #108). A provider that refuses VLC for streams then answers 403. That this is the reporter's case is likely (their log shows 403 on playback with both ways of loading) but not proven: their provider was not available for a test.

## Changes
- `app/src/main/java/com/ipvio/stream/DeviceUaLogic.kt` (new): when a refused request is repeated, and what is remembered.
- `app/src/main/java/com/ipvio/stream/PlayerUaHttp.kt`: the repeat for every Media3 request.
- `app/src/main/java/com/ipvio/stream/LiveTap.kt`: the same for the live rewind buffer, which has its own connection.
- `app/src/main/java/com/ipvio/stream/StreamAccessLogic.kt`: the report names the identifier "device default".
- `docs/testing/mock/`: new fault `refuse_ua`.

## Not changed
`PlayerScreen.kt`, the quiet retries after 401/403 (B-396), third-party servers (B-434), Stalker portals, stored data.

## Acceptance criteria
1. A provider that refuses VLC for streams plays live and movies.
2. A provider that accepts only VLC plays, and is never sent another identifier.
3. A server that refuses both gets at most one extra request in 30 s.

## Risks
Player core, needs maintainer approval. Android's identifier names the device model and Android version, as every version up to 1.5.7 sent it; it goes only to the provider's server after a 403. With a used-up connection limit there is one extra request in 30 s.

## Documentation
`CHANGELOG.md`, B-790 in `docs/BEHAVIOUR-REGISTER.md`, `docs/testing/mock/README.md`.

## Test results
- Unit tests: 3,646 run, 0 failed (`DeviceUaLogicTest`: 8 new).
- Emulator (Android TV, mock provider that refuses `VLC/` for streams): 1.5.7 plays, `dev` ends with "Access denied (403)", with this change a channel and a movie play. With a provider that accepts only `VLC/` a channel plays and no other identifier is sent.
- Not run: live rewind, a download and picture in picture with such a provider, a used-up connection limit, a real provider, a real TV.

## Status
Done in code. Needs maintainer approval (player core).
