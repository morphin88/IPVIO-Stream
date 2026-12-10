# T-182 – Subtitle search never finds Brazilian Portuguese (SubDL BR_PT, issue #208)

## Goal
When Portuguese is wanted, the SubDL request also asks for Brazilian Portuguese, so Brazilian subtitles are found.

## Changes
- `app/src/main/java/com/ipvio/stream/SubSearchLogic.kt`: new `sdLanguages`; `sdSearchUrl` uses it. `pt` becomes `PT,BR_PT` (SubDL lists Portugal as `PT` and Brazil as `BR_PT`). Other codes are only uppercased, as before.
- `app/src/test/java/com/ipvio/stream/SubSearchLogicTest.kt`: tests for the request codes and for ranking of a Brazilian hit.
- `docs/BEHAVIOUR-REGISTER.md` (B-183), `CHANGELOG.md`.

## Not changed
- `sdLang` (already maps a returned `BR_PT` to `pt`) and `rank` (compares the first two letters, so Brazilian hits rank as `pt`).
- `osSearchUrl` (OpenSubtitles). Whether it needs `pt-br` for Brazilian Portuguese is **unverified**: neither the code nor `docs/` names the OpenSubtitles language codes. Needs the API documentation or a live check with the maintainer's key.
- Protected areas of CLAUDE.md section 5: no preference keys, file names or routes touched.

## Acceptance criteria
1. `sdSearchUrl` with languages `pt,en` contains `languages=PT%2CBR_PT%2CEN`.
2. Without `pt` the address is unchanged (`DE%2CEN`).
3. A SubDL hit with language `BR_PT` has language `pt` and ranks among the wanted `pt` hits.

## Risks
- SubDL could reject `BR_PT` for an unknown reason: unverified, the code comes from the issue report and the existing `sdLang` handling. Portugal subtitles are still requested with `PT`.
- Results of both variants are mixed in one `pt` group (ordered by title fit, downloads); there is no preference for Brazil or Portugal.

## Documentation
`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` B-183.

## Test results
- JVM tests (`SubSearchLogicTest`): not run (no Gradle here). CI or the maintainer must run them.
- `.claude/scripts/behaviour-check.sh`: see report.
- Device test: not run.

## Status
implemented, not compiled, not device tested
