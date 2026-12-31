# T-686 Preload the next episode (#584)

- Goal: the next episode of a series starts almost without a wait. Approved by the maintainer, with a switch to turn it off.
- Affected files: `NextPreload.kt`, `NextPreloadLogic.kt`, `PlayerScreen.kt`, `PlayerStream.kt`, `LiveCopy.kt`, `Store.kt`,
  `SettingsHub.kt`, `SettingsResetLogic.kt`, `BackupCheckLogic.kt`, `DictT686.kt`, `Lang.kt`, tests, docs.
- Acceptance criteria: B-1080. Loading of the next episode starts only after the current one is completely loaded; a failed preload
  falls back to the old start; portal (Stalker) sources are left out.
- Open choices (implemented as recommended, to be confirmed): default on; window of 3 minutes; preload also with automatic next
  episode off (for the button); no preload for addresses with own headers, a ClearKey (T-680) or another host.
- Risks: player core. Memory on weak devices stays inside the byte limit of the load control (not measured). A provider with one
  connection: the second request starts only after the first has delivered everything (not device tested).
- Documentation: `CHANGELOG.md`, `PLAYER.md`, `TESTING.md` T640, `WEBSITE.md`, B-1080.
- Test results: `NextPreloadLogicTest` run locally with a stub for the portal and User-Agent classes (4 tests passed). Build and all
  other tests: CI. **Not device tested.**
- Status: implemented, pull request into `dev`.
