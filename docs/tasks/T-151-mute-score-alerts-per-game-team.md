# T-151 Mute score alerts per game and per team

- **Issue:** #130 "Turn off score notification"
- **Status:** implemented, not compiled, not device tested
- **Related:** T-057 (longer delay options, already in the code)

## Goal

The reporter wants to stop score alerts for a specific team or game, so the other favourites still alert. The global switch and the delay already existed (T-057).

## Change

- `SportAlertMuteLogic.kt` (new, pure Kotlin): `isMuted` decides from the game key and the two team keys; `encode` and `decode` store key-label lines.
- `SportAlerts.kt`: two maps `mutedGames` and `mutedTeams`, loaded in `init`, saved with `setGameMute` and `setTeamMute`. The alert loop skips a muted game. The snapshot is still updated, so an alert is not sent late when a game is unmuted.
- `SportMatch.kt`: game page gets one alert pill for the game and one per favourite team in it (German keys, see the code).
- `SportSettings.kt`: a section (German key "Stummgeschaltet") lists muted teams and games; switching an entry on removes the mute.

## Storage

Two new keys in the existing preference file `ipvio_sportalerts`: `mutedGames`, `mutedTeams`. No existing key is renamed or changed. The file is already in the backup list (`Backup.kt`), so the new keys travel with it. Approved by the maintainer on 2026-12-08.

## Risks

- A muted team also mutes the alerts of its pinned games.
- Keys are the normalised team name (`SportFavs.key`). A renamed team in the feed gets a new key and is not muted.
- Translations: `app/src/main/java/com/ipvio/stream/DictT151.kt` (4 texts, 15 languages), registered in `Lang.kt`. Written by the assistant; native speaker review open (queue D3). Test: `DictT151Test` (not run here).

## Tests

- Unit tests: `SportAlertMuteLogicTest.kt` (9 cases) and `DictT151Test.kt` (translation completeness). Both not run here. Not run here: no Kotlin compiler or Gradle in this environment.
- Behaviour register: B-144.

### Manual test steps (maintainer)

See B-144 in `docs/BEHAVIOUR-REGISTER.md`.
