# T-533 – A movie can start in its original language

## Goal
On a title page the first Play button is a preferred language. For a Malayalam movie that the provider also has in Hindi, Tamil and Telugu, and a viewer with English audio, no version matched and the first button was Hindi, only because that version came first. A viewer who wants the original gets a switch for it.

## Changes
- `PlayLangLogic.kt`: `original()`: the original language (TMDB) when the switch is on and a version has it.
- `DetailScreen.kt`: this language is the one Play starts and the first button; the preferred languages follow.
- `Store.kt`, `SettingsResetLogic.kt`: new key `original_first` in `ipvio_settings`, off by default, part of the tab reset.
- `SettingsExtra.kt`, `DictT533.kt` (new), `Lang.kt`: the switch and its texts in all app languages.

## Not changed
The order with the switch off, series, the version shown in lists, the Home banner, the audio track inside a file, the look-up of further versions on a Stalker portal (it asks for the preferred languages only), existing keys and files.

## Acceptance criteria
1. Switch off: everything as before.
2. Switch on: the original language is the first button and is what OK plays, also when a version in the audio language exists.
3. A started movie is resumed in the language watched last.
4. No version in the original language or no TMDB data: as with the switch off.

## Risks
- A wrong TMDB match gives a wrong original language. The button always names the language it plays.
- The TMDB data can arrive a moment after the page; the first button can then change its language.
- An original version without a language in its category name ("KIDS | MOVIES") is "Untagged" and is not recognized as the original.
- The translations are not checked by native speakers.

## Documentation
`CHANGELOG.md`, B-815 in `docs/BEHAVIOUR-REGISTER.md`, T492 in `docs/TESTING.md`, `docs/WEBSITE.md`.

## Test results
- Unit tests: 3,817 run, 0 failed (`OriginalLanguageFirstTest`: 8 new). Lint: 18 errors, all there before.
- Emulator (Android TV, mock provider, `tv_e2e.py`): L1 and L4 passed; L4 is new. The mock has no TMDB data, so L4 writes the original language into the stored details of the movie.
- Shield with a real portal, English audio, switch on: a Malayalam movie has Malayalam first and plays that version; a Polish movie with an English dub has Polish first; an English movie has English first. No crash.
- Not run: phone and tablet, Fire TV, the backup of the new key.

## Status
Needs maintainer approval (`CLAUDE.md` section 6: visible change, a new setting).
