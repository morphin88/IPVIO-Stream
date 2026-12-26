# T-531 – Read more languages from category names

## Goal

Titles in categories such as "MALAYALAM | LATEST", "URDU | MOVIES" or "HI | BOLLYWOOD" were "Untagged", and "PUNJABI | ENG SUBTITLE" counted as English. The language filter, the version choice and the Play buttons per language (T-530) depend on this.

## Changes

- `LangTagLogic.kt`: more language names, five short tags that count only as a tag at the start, subtitle words, six new languages with their own names, four scripts, `RULES`.
- `LangFilter.kt`: a profile that hid "?" gets the six new languages hidden once (as in T-109a, decision 4). New key `words_migrated` in `ipvio_lang`.
- `PlaylistRefresh.kt`, `ListSignatureLogic.kt`, `PlaylistStore.kt`: a list read with an older detection is read again once, also when its text is unchanged; a changed language counts as a changed list. New key `r_<playlist>` in `ipvio_plrefresh`.
- Tests, mock movie "Four Rivers", docs.

## Not changed

Existing keys and file formats, codes inside movie titles ("(HI)" can mean hearing impaired), categories that name a region ("AFRICAN", "CARIBBEAN").

## Acceptance criteria

1. The categories named above get their language.
2. An unchanged stored list picks the languages up at its next refresh, once.
3. Whoever hid "Untagged" does not suddenly see the six new languages.

## Risks

- Whoever hid "Untagged" can now see Urdu, Portuguese, Filipino and other languages the app already knew; whoever hid one of these no longer sees its categories.
- The first refresh after the update reads each list in full.
- "ML" is also the country code of Mali.

## Documentation

CHANGELOG, B-813, T418, WEBSITE row, mock README.

## Test results

See the pull request.

## Status

Done, waits for the maintainer (visible change).
