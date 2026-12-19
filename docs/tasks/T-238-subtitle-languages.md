# T-238 – Subtitle languages chosen freely, apart from the app language

No dependency on other open tasks. First drafted as T-154/B-146 in a fork; renumbered to T-238 and B-256 because `dev` uses those IDs now (highest on `dev` when rebased: T-220, B-219).

## Goal

The subtitle language can be any language the subtitle services offer, without changing the app language.

1. "Subtitle language" lists every language with a two-letter code that OpenSubtitles and SubDL offer (66, e.g. Finnish, Swedish), named in the app language. Before: the 16 audio languages.
2. A second and third subtitle language in order of preference ("Second subtitle language", "Third subtitle language").
3. "Search only my subtitle languages": the subtitle search no longer adds the app language and English.
4. The language rows are shown also when subtitles are off, because the subtitle search in the player uses them.

## Changes

- `SubLangLogic.kt` (new, pure logic): language list and names, storage of the extra languages, search languages.
- `SubSearchLogic.kt`: `query` overload that takes the wanted languages; the old one is unchanged.
- `Store.kt` (`AppSettings`): `subLangsExtra`, `subOnlyChosen`, `subSearchLangs()`; new keys `sub_langs_extra`, `sub_only_chosen` in `ipvio_settings`.
- `PlayerScreen.kt`: the subtitle search panel uses `AppSettings.subSearchLangs()` (one line).
- `SettingsExtra.kt`: the language rows and the switch.
- `SettingsResetLogic.kt`: the new keys belong to the audio and subtitle reset group.
- `DictT238.kt`, `Lang.kt`: the four new texts in all 16 app languages (drafted by the assistant, native review open), registered with `loadT221Texts()`.

## Not changed

`sub_lang` keeps its meaning (first subtitle language, empty = app language). Player track choice (`setPreferredTextLanguages`) and "only with a foreign audio track" use the first language as before. App language untouched.

## Storage (needs the maintainer's approval, CLAUDE.md section 6)

- New keys `sub_langs_extra` (string, "sv,en") and `sub_only_chosen` (boolean) in `ipvio_settings`. No new preferences file, no renamed or removed key, no cache format change.
- Profiles: `ipvio_settings` is read through `Profiles.sp`, so the new keys are per profile like `sub_lang`, and travel in the backup with the existing file.
- Settings reset: both keys are in the audio and subtitle group of `SettingsResetLogic`, next to `sub_lang`.

## Acceptance criteria

1. Finnish can be chosen as subtitle language while the app stays in English or German.
2. With Finnish first and Swedish second, the subtitle search lists Finnish results before Swedish ones.
3. With "Search only my subtitle languages" on, no app-language or English results appear (unless chosen).

## Risks

- SubDL codes are sent upper case as before; languages SubDL names differently may find nothing there (OpenSubtitles still searches).
- Chinese variants: two-letter code only, as before. Portuguese: "pt" also finds Brazilian subtitles as on `dev` (T-182, T-197); unchanged by this task.

## Documentation

Register B-256, `docs/TESTING.md` T79, CHANGELOG.

## Test results

- `SubLangLogicTest` and `SubSearchLogicTest` run with the Kotlin 2.0.21 compiler + JUnit 4.13.2 (no Gradle): 20 passed.
- `behaviour-check.sh`: 516 markers, 0 missing. `protected-check.sh`: no protected identifier changed. `english-check.sh`: only German translation keys. `ui-check.sh`: nothing over the baseline. `pre-release-check.py`: no new translation finding.
- Gradle build and unit tests: by the pull request's CI. Not device tested.

## Status

Implemented, waiting for build and device test.
