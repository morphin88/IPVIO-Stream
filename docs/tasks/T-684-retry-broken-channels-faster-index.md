# T-684 Weekly retry of broken Live TV channels, two title-index requests at once (issue #558)

- Goal: the decisions C1 (first) and A of #558, confirmed by the maintainer. Not B (night run), not C2 (favorites and recent channels).
- Approval: maintainer's comment "Proposed decisions" on #558.
- Affected files: `DeadRetryLogic.kt`, `DeadRetryProbe.kt`, `DeadRetry.kt` (new), `Playback.kt` (`DeadLinks`), `MainActivity.kt`, `LivePreview.kt`, `DualView.kt`, `Nav.kt`, `DownloadStore.kt`, `CatalogIndex.kt`, `CatalogIndexPaceLogic.kt` (new), `StalkerApi.kt`, `SettingsExtra.kt`, `SettingsReset.kt`, `DictT684.kt` (new), `Lang.kt`.
- Storage: `ipvio_dead` gets the keys `_retry_on` (the switch), `_try_<hash>` (last retry) and `_retry_at` (last run). No existing key changes; older versions skip keys that start with "_".
- Acceptance criteria: B-1070.
- Choices made here (open to change): 20 channels per run, 5 s apart, one finished run a day; 401/403 end the run only three times in a row, 429/458/509 at once; a failed try (also 5xx) waits a week like any other, so dead channels do not fill every run; the first 40 index pages of a run are read one at a time as the time to compare with.
- Switch "Retry broken channels", off by default (maintainer, 2026-12-28): the app only knows what plays on its own device, so on a login with one connection a try can disturb another device.
- Risks: a provider that counts the closed test connection for a few seconds may refuse the channel the viewer opens right then. A provider that answers a dead channel with a placeholder video counts as answering. Some portals may count parallel index requests more strictly; the index then goes back to one.
- Documentation: `CHANGELOG.md`, `docs/PLAYER.md`, `TESTING.md` T630, `WEBSITE.md`, B-1070.
- Test results: the JVM tests of the pure files ran locally; `StalkerIndexPagesTest` and the build run in CI. **Not device tested**; time per page not measured.
- Status: implemented, pull request into `dev`.
