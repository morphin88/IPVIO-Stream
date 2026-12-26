# T-370 – Issue #437: subtitle language and the version of a movie

Status: **Option B approved by the maintainer and implemented; not compiled with Gradle, not device tested.** T-369 is already in `dev`.
Checks: code reading only. Not run: Gradle, JVM tests, device tests. Nothing was measured on a device.

## Goal

A user with the same movie in several languages wants the version whose subtitles match the chosen subtitle language
(Settings → Audio & subtitles → Subtitle language).

## Analysis (verified in code)

1. **Which version search shows.** `LangVersions.merge` → `LangMergeLogic.merge(…, pref(), idKey)` picks one entry per title:
   the first language of `pref()` that has a version, otherwise the first version. `pref()` = `LangMergeLogic.pref(audioLang, audioLang2, Lang.code())`
   (`LangVersions.kt`, `LangMergeLogic.kt`). The subtitle language (`AppSettings.subLang`, `subLangEffective()`, `subLangsExtra`) is not in the list.
   `SearchScreen.kt:273` calls `LangVersions.merge` for movies and series. The same `merge` is used for Home rows, genres, Top lists and the Movies/Series screens, so a change inside `pref()` would reach all of them, not only search.
2. **The "language" of a version is the audio language.** `Item.lang` comes from the provider's tags in category or name (`LangTagLogic`: "the real audio track can only be read when playing"). It says nothing about subtitles. A "FR" version may have English subtitles, a "DE" version may have none.
3. **Detail page.** `DetailScreen.kt:223` `movieAlts` = `Sources.withLanguages` (T-099, database branch T-108e, T-369 adds TMDB-id matches). The button **Playback Options** and the **Source** dropdown show when `movieAlts.size > 1` (lines 504, 726-728). Play without a chosen source starts `prefVar`: the first version in a language of `pref()` (line 245, T-356). The subtitle language is not used there either.
4. **Player.** `PlayerScreen.kt` (~409-412, 483-486) picks subtitle tracks inside the opened stream with `TrackLogic` by `AppSettings.subLangEffective()` and `subMode`. It cannot change the version; it only works after the stream is open.
5. **Probe.** `MediaProbe.probe` opens the stream with Media3 `MetadataRetriever`, reads the track groups from the container header, nothing is decoded (`MediaProbe.kt`). `MediaProbeLogic.describe` already returns `Info.subtitles` (language codes, "und" dropped). Details that matter:
   - It runs for **one URL** (the version shown), only after the page stayed open 1.5 s (`START_DELAY_MS`), timeout 20 s, connect 10 s, read 15 s, in memory cache of 200 URLs (failures cached too), cancelled when the page closes, can be switched off (`PlaybackPrefs.probe`).
   - It holds a **connection to the provider**. Many accounts allow one connection; the existing comment says the check stops on Play so it does not block the player.
   - Embedded text tracks of MKV/MP4 are read from the header. HLS: only what the master playlist declares. External subtitle files, PGS/closed captions inside the video (CEA-608/708 are not in the header) may be missed. Result: **a probe can say "no subtitles" when there are some**, so a negative answer is not safe.
6. **Without opening the stream (provider metadata).**
   - **Xtream:** the list calls the app uses (`get_vod_streams`) carry no subtitle fields. `get_vod_info` has an `info` object that some providers fill with audio or subtitle data, but the code comment in `MediaProbe.kt` says it is empty at many providers, and the app does not read it today. Subtitle languages there: **unverified, provider-dependent, do not rely on it.**
   - **Stalker:** no subtitle field is read anywhere in `StalkerApi.kt`, `StalkerModelLogic.kt`, `StalkerStreamLogic.kt`. Portals may send a `subtitles` list per `create_link`/movie; **unverified**, needs a real portal.
   - **M3U:** `#EXTINF` has no standard subtitle attribute; nothing is parsed (`Models.kt`).
   - Conclusion: **the app cannot know the subtitle languages of a stream without opening it**, for any of the three source types, except by an unverified, provider-specific field.
7. **Cost of the probe on a 1 GB Fire TV (estimate, not measured).** One probe is already acceptable today: one header read, no decoding, a small `MetadataRetriever` object, cache entries are small `Info` objects (about 200 max). Probing **every version** of a title multiplies this by the number of versions (2 to 6 typical), each a separate connection and up to 20 s. Problems: connection limit of the account (a second connection can kick the player or be refused), network load while the detail page loads images, and the probe of a version nobody will play. In search it would be one probe per result card: not acceptable (dozens of connections). Memory is not the main problem; **connections and time are**. Measure before any claim.

## Open questions answered

| Question | Answer from the code |
|---|---|
| Should the subtitle language change which version search shows, or only the order of the versions? | Search cannot know subtitles (6), and the version language is the audio language (2). Changing the search pick would show a version chosen on a guess, in all lists (1). Only the order on the detail page is safe. |
| Can the app know the subtitle languages of a stream without opening it? | No (6). Only unverified provider fields (Xtream `get_vod_info`, Stalker). M3U never. |
| Is the probe cost on the detail page acceptable on Fire TV? | For the one shown version: yes, as today. For every version at once: not without limits (7). One at a time, on request, with the existing delay, cancel and cache: acceptable, **to be measured**. |

## Options

| | A. Search preference only | B. Order of versions in Playback Options only | C. Per-version subtitle hint via probe |
|---|---|---|---|
| What | Add the subtitle language to `pref()` or as a second key in `merge`, so search picks the version by it | On the detail page, list and start versions in a chosen order: audio language, then subtitle language | Detail page probes each version and shows "Subtitles: French" per version, then orders/picks by it |
| Maintainability | Small code, but `pref()` is shared by every list: wide effect | Small, one place (`Sources.asVariants` order and `prefVar`), logic in a pure `*Logic.kt` | New async state per version, cache keys, cancel rules, an extra UI element |
| Stability | Low risk to crash, high risk of wrong picks | Low | Medium: connections, timeouts, cancel on Play |
| Complexity | Low | Low | High |
| Performance | None | None | Many connections, see 7 |
| User-visible risk | **High.** Cards change for every user who has a subtitle language set, with no knowledge that the version has those subtitles. The title language shown no longer matches the audio language the user chose. | **Low.** Only the order of the dropdown and which version Play starts, when no source was chosen by hand | Medium: a "no subtitles" result may be wrong (5); a probe can block the one allowed connection |
| Solves the issue | Not really (guesses) | Partly: the user finds the version, but without proof it has subtitles | Yes, but only where the stream header tells |

## Recommendation

**Do B first, and make C a separate, optional step later. Do not do A.**

Reason: the subtitle language cannot be known without opening a stream (6), so A would change what every list shows on a guess, which is the largest visible risk and conflicts with the audio-language rule of T-356. B is a small, local, reversible change on the page where versions are already reachable (after T-369). C adds the real answer but costs connections and has false negatives (5, 7); it should wait for a measurement on a 1 GB Fire TV and for B to prove useful.

What B means concretely (to be confirmed by the maintainer):
- Playback Options: the **Source** dropdown lists the versions in this order: audio language(s) of `pref()`, then the subtitle language(s), then the rest. Labels are unchanged.
- Play without a chosen source keeps today's rule (`prefVar`, audio language first). Only when **no** version is in an audio language, a version in a subtitle language is preferred over the first one.
- Search, lists and `LangMergeLogic.merge`: unchanged.
- Nothing is stored; no new setting.

Honest limit for the release note: the app does not know which version has which subtitles; it orders by the language tag of the version. The dedicated subtitle search (T-238) still works in the player.

## Plan (after approval; B only)

1. **Pure logic** (`LangMergeLogic.kt` or a new `*Logic.kt` without Android imports): `orderVersions(versions, audioPref, subPref)` and `preferredForPlay(shownLang, versionLangs, audioPref, subPref)`. Input: `AppSettings.subLangEffective()` plus `subLangsExtra` (via the existing `SubLangLogic`), audio list from `LangVersions.pref()`.
2. `Playback.kt` / `Sources.asVariants` (or `DetailScreen.kt` `movieVars`): apply the order. `DetailScreen.kt` line 245 `prefVar`: use `preferredForPlay`.
3. Do not touch `SearchScreen.kt`, `LangVersions.merge`, `MediaProbe*`, `PlayerScreen.kt` (protected player core), storage, preferences.

If the maintainer wants C later (separate task, own approval): a new button "Check subtitles" in Playback Options, probe one version at a time with the existing cache, timeout, cancel and delay; never in search; limit to the versions of one title; show "not checked / none found / languages". Needs the probe setting on. Device test on a 1 GB Fire TV and an account with one connection first.

## Affected files (B)

- `LangMergeLogic.kt` (or new `SubtitleVersionLogic.kt`): ordering functions.
- `Playback.kt` or `DetailScreen.kt`: use them for `movieVars` and `prefVar`.
- Tests: `LangMergeLogicTest.kt` (or new `SubtitleVersionLogicTest.kt`): audio first, then subtitle, then rest; no subtitle language set = current order; version not found keeps the current rule; same-language sources keep playlist order.
- Docs: `docs/BEHAVIOUR-REGISTER.md` new entry (next free B-419 at the time of writing; check again), `docs/TESTING.md` new row (next free T230), `CHANGELOG.md`, `docs/FEATURES.md` if the language rules are listed there. Register entries to check: B-418 (versions by TMDB id), the T-356 audio-language Play rule and the series language choice entry (line 55 of the register), B-038 (merge by id), the subtitle language entry B-256.

## New strings

None for B (the dropdown labels and pills exist). If C is done later: a button label, three status texts ("Not checked", "No subtitles found", "Subtitles: …") in every dictionary file. The German text is the translation key (`I18nCore`); the dictionary files in `app/src/main/java/com/ipvio/stream/` (`Dict*.kt`, one column per language) all need the new line, and `untranslated-check.py` must show 0 findings.

## Dependency on #436 (T-369)

- Must be merged first: `fix/436-movie-language-versions` (commit `ed01b26b`, `Catalog.sameTmdb`, `MovieSourcesLogic.withTmdbRows`, the database branch of `Sources.withLanguages`). Without it, in the database mode a movie with another title in another language has no Playback Options at all, so there is nothing to order.
- Both touch `Playback.kt` (`withLanguages`) and `DetailScreen.kt`; start T-370 from `dev` after the merge of #436 to avoid conflicts in CHANGELOG, the register and TESTING.
- Memory mode already matches by id, so B could be tested there before the merge.

## Acceptance criteria (B)

1. With a subtitle language set that differs from the audio language, and a movie in two languages where only the subtitle language matches one of them: that version is first in the Source dropdown.
2. With no subtitle language set (or the same as audio): order and Play as before.
3. Lists, search and cards unchanged. Play without a chosen source still starts the audio-language version when there is one.
4. A source chosen by hand is never changed.

## Risks

- Ordering by the language tag may put a version first that has no subtitles. Mitigation: wording of the release note; C later.
- `Item.lang` is `"?"` for untagged entries: they stay last, as today.
- Playback choice changes for users who set a subtitle language and have no version in the audio language: visible, small; needs the maintainer's approval (CLAUDE.md section 6, visible effect).

## Documentation needed

Register entry, TESTING row, CHANGELOG (after implementation).

## Device test steps (for later)

1. Account with a movie in two languages (e.g. DE and FR tag), app language German, subtitle language French, no second audio language.
2. Open the movie, Playback Options → Source: the French version is listed in the order described; Play without a choice starts the German one.
3. Remove the subtitle language: order as before.

## Test results

None. Plan only.

## Status

IMPLEMENTED (option B). `SubtitleVersionLogic.kt`, `DetailScreen.kt` (dropdown order and Play), `SubtitleVersionLogicTest`, register B-419, TESTING T230, CHANGELOG. Option C stays a separate task.
