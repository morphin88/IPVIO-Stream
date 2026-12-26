# T-530 – One Play button per language

## Goal
A viewer sees on the page of a movie or series which languages the provider has, and starts the wanted one with one press. Until now there was one "Play" button; another language was only in the playback options.

## Changes
- `PlayLangLogic.kt` (new, no Android imports): which buttons, their order, what each one plays, the request for another version of a series.
- `DetailScreen.kt`: the buttons in a line of their own, the menu "More languages", what a press does for the three layouts of providers (movie entries per language, one series entry per language, languages as sources of each episode in M3U lists).
- `HomeParts.kt`, `KeyLook.kt`: a button can show a text that is not translated (a language in its own name).
- `Store.kt`, `Playback.kt`, `MainActivity.kt`: a movie is resumed from Home in the language watched last. In the database mode its sources are read off the main thread first.
- `Playback.kt`, `PlayerScreen.kt`: the pressed language is the preferred audio track until another track is picked. Kept in memory only.
- `DictT530.kt` (new), `Lang.kt`: the text "More languages" in all app languages.
- `docs/testing/mock/mockdata.py`, `tools/device-test/`: titles in several languages and the scenarios L1 to L3.

## Not changed
Stored files and preference keys, the backup, titles in one language, simple mode, the phone remote, the Home banner, the language choice in the playback options.

## Acceptance criteria
1. Two or more languages: one button each, the preferred one first with the cursor; at most four, the rest in "More languages".
2. Each button plays its language and continues at the kept place.
3. A movie is resumed in the language watched last.
4. A title in one language looks as before.

## Risks
- Visible change on every page of a title in several languages.
- Small change in the protected player: only which audio language is preferred.
- An entry without a language tag is shown as "Untagged". A wrong category name of the provider gives a wrong button.
- The translations of "More languages" are not checked by native speakers.

## Documentation
`CHANGELOG.md`, B-812 in `docs/BEHAVIOUR-REGISTER.md`, T417 in `docs/TESTING.md`, `docs/testing/mock/README.md`.

## Test results
- Unit tests: 3,795 run, 0 failed (`PlayLangLogicTest`: 14 new). Lint: 18 errors, all there before.
- Emulator (Android TV, mock provider, `tv_e2e.py`): 12 of 12 scenarios passed, L1 to L3 are new. L1 and L2 fail on an earlier `dev` build without this change, as they should.
- Not run: a file with several audio tracks, "From start", a kept place carried to another version of a series, a real portal, phone and tablet, very large text, mirrored languages, a real TV.

## Status
Needs maintainer approval (`CLAUDE.md` sections 5 and 6: visible change, player). Not tested on a real TV.
