# T-193 – "Summarise series and their episodes together" still not working for the reporter (issue #151)

## Goal
Read all comments, check the code, and make the next report decisive. One diagnostics line; the joining is unchanged.

## The comments (11, 24 Nov to 7 Dec 2026)
- 24 Nov: "should not look like that, fixed in the next patch". 25 Nov: option "Combine seasons" (T-065) announced, with two questions (playlist type, how a season is named).
- Reporter: Xtream login (URL and user), **screenshots only, no example names**; the images cannot be read here (GitHub answers 403 for the attachment links). Four times "no improvement": after the update, after reset, with the switch confirmed on (2 Dec). No answer to "how is a season named".
- 30 Nov: closed ("on for new installs, confirmed on a device"), reopened by the reporter's answer. 7 Dec: "Do you have any ideas?"; the maintainer answered he is busy with a bigger problem.

## What the code does (checked on `dev`)
- Only provider series that are API placeholders (`.xtser`) are joined, and only when the **cleaned name ends with a season marker** (`SeasonMergeLogic.split`: S02, Season 2, Staffel 2, Saison 2, Temporada 2, Stagione 2, Sezon 2, Seizoen 2, Sæson 2; after a separator, optionally in brackets). `clean()` first removes `(…)`/`[…]` groups, quality and language tags, so "Show S02 (2022)" and "Show S02 [DE]" still match.
- Not joined: names without such a marker ("Show 2", "Show II", "Show - Part 2", "Show Season Two"), names where text follows the marker after the cleaning ("Show S02 Complete"), series that arrive as real episodes from a get.php (M3U) list instead of placeholders (they combine by name already, or not at all). The first list belongs to the "unverified" cases: the reporter's names are unknown.
- The switch is read at parse time (`~merge` in the hidden set, which is also printed in the "parsed … hidden=[…]" log line) and a change re-reads the stored list. Default on for new installs (`Store.kt`), off for existing users. Database mode uses the same parser (`parseStream`).
- So the likeliest reasons for "no improvement" are (1) the provider's names do not follow the supported pattern, or (2) the list is not an API list with placeholders. Both **unverified**.

## Change
- `M3uParser.lastSeasonJoins` (counted in the parser), `SeasonMergeLogic.note`, and one `Diag.note` after the parse in `PlaylistStore.kt` when the option is on: "Combine seasons: N provider series with a season marker joined". N = 0 means the pattern is the problem. The joining and all stored data are untouched.
- Test: `SeasonMergeLogicTest.diagnosticsLine_namesTheCountOnly`. Register B-190, CHANGELOG.

## Next step (needs the maintainer)
Ask the reporter (draft, not posted), in plain words: "After updating, reload the playlist, open Settings > Diagnostics and paste the report here (it has a line 'Combine seasons: …'). Please also type two or three series names exactly as they show in the list for one show with several seasons, for example the name of season 1 and season 2 (no address, no login). The screenshots cannot be opened on our side." With real names, the pattern in `SeasonMergeLogic` can be extended (add the missing word or form) and covered by a test.

## Not changed
`SeasonMergeLogic.MARK`, series ids, the option and its defaults.

## Test results
JVM test: not run (no Gradle). Device test: not run.

## Status
diagnostics added, not compiled, not device tested. #151 stays open until the reporter's names are known.
