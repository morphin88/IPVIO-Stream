# T-378 – Guide matching: loose name forms, country of the tag, more sports channels

## Goal
Every channel, above all every sports channel of the Sports Hub, gets its TV guide programme when the guide has it, also when the provider writes the name differently from the guide. The Sports Hub reads only the guide (`SportLogic.collect` → `Xmltv.forItem`), so a channel without a guide match shows no shows and finds no games.

## Cause (from the code, measured)
`EpgMatchLogic.match` (T-067, T-237) compares an exact tvg-id, then `normId`, then `normName`. Gaps found:
- Tags with other separators or none: "DE • DAZN 1", "DE ➾ DAZN 1", "DE DAZN 1", "DAZN 1 DE" (no brackets).
- Words not removed: "50FPS" next to "ᶠᵖˢ" (modifier letters U+02B0 to U+02E4 were not folded), "BACKUP" in brackets, "HEVC" etc.; leading zeros ("Sky Sport 01"); "+" against "Plus" in guide IDs ("Sport1+" = "Sport1Plus.de").
- tvg-ids with quality endings ("SkySport1HD.de") or a channel name as tvg-id ("Sky Sport 1 HD").
- Several guide channels of one name: the country of the tag was dropped ("UK:" → language "en", so ".uk" and ".ie" were equal), Germany and Austria both "fit" a German channel (no programme), and "@HD"/"@SD" variants of one guide channel blocked each other.
- A single guide channel of a foreign country was taken ("UK: Sky Sports" → "skySports.kr").
- `SportLogic.CHANNEL` did not see "SPORT1", "Sport1+", "Sportdigital1+", "MagentaSport", "SportTV1", "Sportitalia", "Sportsnet", "Motorvision" as sports channels.

## Change
- `EpgMatchLogic.kt`: second, loose stage (`looseName`, `looseId`, one compact index `LooseIndex` of display names and guide IDs). It runs only when the strict stage finds nothing of the channel's own country. Country of the channel from the tvg-id ending or a tag at the start or end (`countryHint`). Choice among several guide channels (`choose`): variants collapsed, foreign-language countries dropped (`conflicts`), then tag country, main country of the language (`MAIN_COUNTRY`), fitting countries; a tie inside one country goes to the guide ID that has the same form. Language and country words are kept first ("Real Madrid TV English") and dropped second ("Eurosport 1 Deutschland"). A channel with no language at all uses the playlist's main language (at least 10 channels with a language, 60 %). `RULES` 2 → 3 (a stored guide is matched again once). `countryFits`: language "uk" (Ukrainian) fits ".ua", not ".uk". `missingNotes`: Diagnostics lines.
- Single strict candidate of a foreign country: still taken (international channels carry the broadcaster's country, "Euronews German" = "euronewsgerman.fr"), unless the channel has a country tag and its name has no language word.
- `Result.weak`, `merge`, `settled`: with several guide files a loose match of an earlier file gives way to a strict match of a later one.
- `Epg.kt` (protected area, EPG; asked for by the maintainer): `parse` uses `settled`/`merge`; `publish` writes "Guide: N of M sports channels have no program (Sports Hub)" and the names (at most 4 lines) to Settings > Diagnostics. No change to the stored guide format.
- `LangTagLogic.kt`: `isLangWord`.
- `SportLogic.kt`: `CHANNEL` accepts a number right after the word and the brands above. The Live TV genre "Sport" uses the same rule (`LiveGenre`), so it lists these channels too.

## Measured (outside Gradle, kotlinc 2.0.21, JVM)
Guide: iptv-org channel database (32,303 channels, IDs like "SkySport1.de", up to 4 display names). Channels: the iptv-org country playlists de, at, ch, uk, us, fr, it, es, tr, pl, nl, pt (2,703 names with a known tvg-id), tvg-id removed, matched by name only, in four provider styles:

| Style | before | after |
|---|---|---|
| plain name, no tag | 1,955 right, 11 wrong | 1,972 right, 18 wrong |
| "DE: NAME HD" | 2,170 right (80 %) | 2,380 right (88 %), 8 wrong |
| "DE • Name ᴴᴰ" | 0 | 2,380 right (88 %), 6 wrong |
| "Name HD DE" | 1 | 2,379 right (88 %), 6 wrong |

Most remaining "wrong" ones are errors of the reference data (for example "Eurosport 1 Germany" → "eurosport1.de" where the reference says ".fr", "DAZN 1 Spain" → "dazn1.es" where it says ".uk"). A hand-made list of 66 sports channel names (Sky Sport DE/AT/UK, DAZN, Eurosport, Sport1, beIN, ESPN, TNT, Canal+, …): 49 right, 14 missing, 3 wrong before; 66 right after. Match time on 32,303 guide channels (warm JVM): 117 ms before, about 290 ms after.

## Acceptance criteria
See B-431.

## Risks
- A loose match can be wrong where the strict stage found nothing; it is taken only when its country fits the channel. Wrong cases seen in the measurement: a handful per 2,700.
- The first start after the update matches the stored guide again (RULES 3), like after T-237.
- More channels count as sports channels (Live TV genre "Sport", Sports Hub channel list).

## Test results
- `EpgMatchLogicTest` 26/26, `EpgCacheLogicTest`, `EpgOverrideLogicTest` (54 together) passed with kotlinc 2.0.21 outside Gradle.
- `SportLogicTest` (in `Round20Test.kt`) 2/2 passed with kotlinc 2.0.21 outside Gradle, with a stand-in `Item`/`Kind` (the real `Models.kt` was not compiled).
- Not run: Gradle, CI, `Epg.kt` compile, device tests.

## Status
Implemented, not compiled by Gradle, not device tested.
