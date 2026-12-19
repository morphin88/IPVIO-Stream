# T-259: Stalker live channels do not play (issue #309)

- **Status:** code done, not device tested, JVM test not run in this session.
- **Branch:** claude/issue-309-stalker-live-headers (from dev)

## Goal

Live channels of a Stalker portal answer HTTP 401 to the player, while movies and series play (issue #309).

## Analysis

- Portal requests (`StalkerApi.req`) send User-Agent, X-User-Agent, `Cookie: mac=…` and the token.
- Player requests (via `PlayerUaHttp.wrap`) send only the User-Agent. No cookie, no token.
- Movies carry `mac=` and `play_token=` in their own play address (`StalkerLink`). Live addresses come as returned by `create_link`.
- Cause **not confirmed**: the stream server may require the MAC cookie. This fix is a hypothesis.

## Change

- New `StalkerStreamLogic.cookieFor(streamUrl, shownUrls)`: returns `StalkerLogic.cookie(mac)` only when the stream host equals the host of a stored Stalker login. Other hosts never get the MAC.
- `PlayerUaHttp.wrap` adds the `Cookie` header when the request has none yet. The User-Agent logic is unchanged.
- `PlayerScreen.kt` is not touched.

## Files

- `app/src/main/java/com/ipvio/stream/StalkerStreamLogic.kt` (new)
- `app/src/main/java/com/ipvio/stream/PlayerUaHttp.kt`
- `app/src/test/java/com/ipvio/stream/StalkerStreamLogicTest.kt` (new)
- `docs/BEHAVIOUR-REGISTER.md` (B-267), `docs/TESTING.md` (T89), `CHANGELOG.md`

## Acceptance criteria

- Same-host stream gets the cookie; other host and non-Stalker playlists get none (JVM test).
- Device: a live channel of the reporter's login plays (B-267 steps).
- Movies, series, Xtream unchanged (B-267 steps).

## Risks

- If the hypothesis is wrong, the change is harmless but the 401 remains. The reporter's Diagnostics log is needed to decide the next step.
- The MAC is sent to the portal host only. That host already receives it in the portal requests.

## Test results

- Not run: Gradle and Android SDK are not available here. A Kotlin 2.0.21 compile of the dependency closure did not finish, so `StalkerStreamLogicTest` was **not run**.
- `.claude/scripts/behaviour-check.sh`: 752 markers, 0 missing.

## Next step

Maintainer runs the device steps of B-267 and the JVM test in Android Studio. If the 401 remains, read the Diagnostics log of the reporter.
