# T-477 Settings search in every language (feedback 2, G8)

## Goal
The search of the settings finds, in every language of the app, what is on the screen (B-605 to B-607).

## Cause
`SettingsHub.kt` compared the typed text with the German names, subtitles and keywords only. Shown by `SettingsSearchIndexTest`, which failed against the old matching (`englishUiFindsCardSize`, `everyEntryIsFoundByItsShownName`).

## Affected files
`SettingsSearchLogic.kt` (index and comparison), `SettingsHub.kt` (hit block only; the lists are `internal` for the test), `Lang.kt` (`registerDictionaries()` without Android, `loadT477Texts()`), `DictT477.kt` (new), `SettingsSearchIndexTest.kt` (new).

## How
- Per language one index, built at the first input: names and keywords in the shown language, German and English.
- Comparison reuses `ContentChoiceLogic.searchKey` (accents) and `SportShowGroupLogic.fold` (ae/oe/ue); added: ß, dotless i, punctuation.
- Unchanged: page numbers, direct jumps, X, Back, look. No stored key changed.

## Keywords
No keyword list had a translation before. 68 lists now have one row in every language. Left as they are (product names and technical terms): "watch next android google tv", "fps framerate", "imdb rotten api", "drive cloud google sync", "import trakt letterboxd". "serie intro" reads the same in Dutch. The page subtitles and all names were already translated.

## Risks
- A new or changed word list without a row in `DictT477.kt` fails `everyWordListIsTranslated`.
- The first input parses the English dictionary once (not measured on a weak device).

## Test results
`testDebugUnitTest` and `assembleDebug` passed. Pictures: English "card size", Turkish "kart", Arabic, English without a hit.
**Not checked:** device (Fire TV, phone), on-screen keyboard, translations by native speakers.

## Status
Done, not device tested.
