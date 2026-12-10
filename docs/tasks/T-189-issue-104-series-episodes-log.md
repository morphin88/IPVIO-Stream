# T-189 – Xtream series with one episode that is refused (issue #104): diagnostics line and guard

## Goal
The newest reports on #104 (3 Dec 2026, Strong8K-type provider, 1.5.4, database mode) show: every series has one season with one episode, and playing it ends with HTTP 405 (551 on one more title). The log has no line about the episode request, so the cause cannot be told from the report. Make the next report decisive. No behaviour change.

## What the code says (checked on `dev`)
- A series from an Xtream API playlist is a placeholder `…/series/<user>/<pass>/<seriesId>.xtser` (`XtreamLogic.lazyParts`); `LazySeries.load` replaces it with the real episodes from `get_series_info` when it is opened (`XtreamApi.episodeList` / `walkEpisodes`). A failed request shows "episodes could not be loaded" (`DetailScreen.kt`), an empty one as well.
- So "one season, one episode" with HTTP 405 means one of: (a) the placeholder itself was played (its address is the series ID, which a provider refuses), or (b) `get_series_info` returned exactly one parseable episode and its address is refused. Which one is **unverified**. `episodeEntry`/`episodeParts` accept an episode only with a numeric `id` and an `episode_num`; the default file type is mp4 when `container_extension` is missing (`episodeUrl`).
- The log of the report has no "Opened Detail" error and no line about the episode request.

## What the comments add (all 8 read, 21 Nov to 3 Dec 2026)
- Provider type: Strong8K, playlist host of the "Business-cdn-8k" family, loaded "through the provider's API": 90,750 entries, 15,132 series, device memory "low" (heap 256 MB). A list this size very likely runs in the database mode (`PlaylistStore.dbKey`). Unverified: the report does not say it.
- Same on every series, not one episode (so not an episode-specific container or codec; the original "one episode" wording of the issue body is outdated).
- 405 first (26 Nov, 1.5.x), 551 on one more title (3 Dec). 405 = "method not allowed" of the provider for that address.
- Timing in the log: "Opened Detail" takes 215 to 724 ms, then "Opened Player" within seconds, and no "episodes could not be loaded" page. So the episode list did not fail; the page showed one episode and playing it was refused. This fits case (a) of the hypotheses above: the stored placeholder address (`.../series/<user>/<pass>/<seriesId>.xtser`, a file ending no provider knows) was played, or the database mode returned the placeholder as a real episode (`LazySeries.load`, branch `fromDb`: it returns the database row without checking whether its only episode is still a placeholder). **Unverified**: nothing in the report shows the played address.
- The reporter also sees "many series have no description, poster or episodes" (screenshot not readable here): consistent with series whose episodes were never loaded.
- #84 (closed, same symptom, "series can't play") never got an answer to the three questions; likely the same cause.
- The reporter asked for a log button: it exists (Settings > Diagnostics > copy report). That is how the report above arrived.

## Fix (approved by the maintainer on 10 Dec 2026; the cause is still a hypothesis)
Never hand a placeholder address (`.xtser`) to the player: where an episode is played (`Store.kt` around line 636 uses `LazySeries.full`, `MainActivity.kt` 676/682, `RemoteHub.kt` 195), a still-lazy item would load its episodes first or show "episodes could not be loaded" instead of an HTTP 405. And in `LazySeries.load` the `fromDb` branch could test the row with `XtreamLogic.isLazy` on the first episode URL only after it was resolved. This turns a confusing 405 into either working episodes or a clear message. Done: see below. The root cause in the reporter's setup stays unverified; the guard makes the failure visible instead of a 405.

### Done
- `XtreamLogic.kt`: `isPlaceholderUrl`, `hasPlaceholder` (first episode only, cheap).
- `LazySeries.kt`: `isStub` also covers a placeholder the login cannot be read from; `load` returns null (page "episodes could not be loaded", with retry) instead of the placeholder, for the database branch and the plain branch; a diagnostics line says so.
- `MainActivity.kt` `start`: a placeholder address is never started (toast with the existing text "Die Folgen konnten nicht geladen werden. Verbindung oder Zugang prüfen.", already translated; log line). `PlayerScreen.kt` is not touched.
- Test: `Round21Test.placeholderIsNeverTreatedAsAnEpisode`. Register B-189.
- Still unknown: why the placeholder was reached in the reporter's case. The log lines of this task will say.

## Changes
- `XtreamLogic.kt`: `episodeNote` (count, seasons, file types) and `episodeFailNote`.
- `XtreamApi.kt`: `walkEpisodes` keeps a short reason (`HTTP <code>`, "connection error", "not an object", "empty answer", "unreadable answer"); `episodeList` writes the diagnostics line with `Diag.note`.
- `XtreamLogicTest`: two tests. `docs/BEHAVIOUR-REGISTER.md` B-188, `CHANGELOG.md`.

## Not changed
Playback core (`PlayerScreen.kt`), retry rules, headers, how episodes are read and built.

## Next step
Ask the reporter (draft, not posted): "Please update to the next version, open one series, then copy the report from Settings > Diagnostics. A line 'Series episodes: …' or 'Series episodes failed (…)' shows what the provider sent. Please also tell us whether the same series play in the provider's own app, and which file type (mkv, mp4) it shows." Then decide: (a) placeholder played → find the path in the database mode (`LazySeries.fromDb`); (b) one episode → compare the raw `get_series_info` answer; (c) HTTP 405 on a real episode address → compare headers with the provider's app (needs the player core, approval).

## Acceptance criteria
1. Opening an API series writes exactly one episodes line; a failing request writes the failure line.
2. No address, ID or name in these lines.
3. Episodes and playback behave as before.

## Risks
Two extra log lines per opened series; the log keeps only the latest lines (`DiagLogic.MAX`).

## Test results
JVM tests (`XtreamLogicTest`): not run (no Gradle). Device test: not run. `behaviour-check.sh`: see report.

## Status
implemented (diagnostics and guard), not compiled, not device tested. #104 stays open until the reporter confirms.
