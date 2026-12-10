# T-201 – Show the subscription end date of an Xtream playlist (issue #286)

## Goal
The reporter wants, in the Playlist section for Xtream logins: the end date, the days left and the status (active or expired). No comments; one screenshot (not readable here).

## Facts
- The provider's login answer (`player_api.php` without action) has `user_info` with `exp_date` (seconds since 1970; empty, null or 0 = no end), `status` ("Active", "Expired", "Disabled", "Banned"). The app already reads `auth` and `status` of this answer when it checks a login (`XtreamApi.verify`, `XtreamLogic.authOk`) and discards the rest. That `exp_date` has this meaning for every provider is **unverified**: it is the common Xtream Codes field.
- Nothing about the end date existed in the app.

## Change
- `XtreamExpiryLogic.kt` (new, pure): `parse`, `state` (UNKNOWN, UNLIMITED, ACTIVE, EXPIRED), `daysLeft`, an in-memory `Cache` (10 minutes).
- `XtreamApi.expiry(a)`: one small request, null on any error.
- `SettingsHub.kt` (`PlaylistPage`): the extra line under the playlist name (red when expired).
- Tests `XtreamExpiryLogicTest` (6), register B-195, CHANGELOG.

## Not changed
No stored data and no key. Not shown on the home screen or in the playlist edit window. The provider is asked once per 10 minutes at most per list while the page is open (the same kind of request the app already sends at every load).

## Texts not translated yet
"Abo bis {0} (noch {1} Tage)", "Abo abgelaufen", "Abo ohne Ablaufdatum". They show in German until translated (pre-release check, CLAUDE.md section 16).

## Risks
- A provider that hides or fakes `exp_date` gives no line or a wrong date; the app shows what the provider says.
- The date format follows the device settings.
- Compose in a loop (`produceState` per row): not compiled, device check needed.

## Tests
JVM `XtreamExpiryLogicTest`: not run (no Gradle). Device steps in B-195.

## Status
implemented, not compiled, not device tested.
