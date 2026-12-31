# T-680 ClearKey DRM from M3U playlists (#347)

- Goal: play ClearKey protected entries given by `#KODIPROP:inputstream.adaptive.drm` and `drm_legacy`, with Media3 and without a new dependency.
- Affected files: `ClearKeyLogic.kt` (new), `ClearKeyDrm.kt` (new), `StreamHeaderLogic.kt`, `PlayerStream.kt`, `PlayerBuild.kt`, `LivePreview.kt`, `DualView.kt`, `DownloadLogic.kt`, `DownloadStore.kt`, `LangTagLogic.kt`, `ClearKeyLogicTest.kt`.
- Decisions of the maintainer (2026-12-28): keys travel in the address suffix; ClearKey only; inline keys and license server; every playlist is read again once (`LangTagLogic.RULES` 3).
- Acceptance criteria: B-1050. Scope table: `docs/IPTV.md`.
- Stored data: no new key, file or column; the stored address can carry `x-ipvio-clearkey*` parameters. Backups strip resume addresses (T-622).
- Risks: ClearKey in the platform differs between devices and Android versions; the two example entries of the issue share one address and therefore one id (favourites, history), as before.
- Test results: `ClearKeyLogicTest`, `StreamHeaderLogicTest`, `DownloadLogicTest` run locally with kotlinc (49 tests passed); `ClearKeyDrm.kt` type-checked against Media3 1.11.1. No Gradle build. **Not device tested.**
- Status: implemented.
