# T-223 Translation gaps in existing texts

**Status:** done on `claude/youthful-ritchie-n8uewk`. Translations complete; the 161 remaining check hits are listed in `docs/tasks/T-223-kept-identical-texts.md` and are kept on purpose. Device test and native review open.

## Goal

Many texts of the app were still shown in German or in English in other languages (the German text, or the English copy, was in the language column). Fill these gaps in the 14 languages that have a column (tr, bs, hr, sr, es, fr, it, nl, ar, pl, zh, pt, he, uk).

## Scope

- 699 German keys that had at least one language column with the German text or an English copy. Only the gap languages of each key are filled; correct translations are not touched.
- No German key, no SharedPreferences key, no backup key and no row of an existing block is changed (CLAUDE.md section 5).
- Homographs and brand or language names are left as they are (e.g. "Film", "Serie", "Trailer", "Sport", "HD", "Kroatisch", the names of the languages). Their identical spelling is correct in that language.

## Affected files

| File | Change | Reason |
|---|---|---|
| `app/src/main/java/com/ipvio/stream/DictT223.kt` | new | 14 column blocks (`de¦translation`) and `loadT223Texts()` |
| `app/src/main/java/com/ipvio/stream/Lang.kt` | one call added | `loadT223Texts()` is called last, before `loadMs`, because later column blocks win for the same key (`applyColumns`) |
| `app/src/test/java/com/ipvio/stream/DictT223Test.kt` | new | pure JVM test: row format, placeholders, no template `$`, some known translations |
| `CHANGELOG.md` | entry | user-visible text change |
| `docs/tasks/WORK_STATE.md` | entry | handoff |

## Acceptance criteria

1. Every row of every T-223 block has a German key, one `¦` and a non-blank translation.
2. Placeholders (`{0}`, `{1}`, `{#0}`) are the same as in the German key.
3. No key is repeated within one language.
4. The Kotlin raw strings contain no template `$` (only the escape `${'$'}`).
5. The loader is called after all other column blocks.

## Risks

- Translations are drafts by the assistant. Arabic, Hebrew, Chinese and Ukrainian need a native review before the next release.
- Column blocks are applied to the German key only. A key that is changed in German later falls back to the old behaviour (German or English copy) until its row is updated.
- Not device tested: the text fits the layout on the TV only if it is not much longer than the German text. Long texts (for example the TV guide and the Trakt help) are the first to check.

## Documentation needed

- CHANGELOG under `## Unreleased`.
- No behaviour-register entry: no behaviour changes (text only).

## Test results

- `DictT223Test`: 5 of 5 passed. Run here with the Kotlin 2.0.21 compiler from the Gradle distribution (`kotlin-compiler-embeddable`), JUnit 4.13.2. `DictT223.kt` and the test were compiled against a compile-only stub of `I18nCore` (the real class needs Android); the stub is not in the repository.
- Not run: Gradle build and the full unit test suite; `Lang.kt` was not compiled (Android code). `behaviour-check.sh`: 514 markers, 0 missing. `protected-check.sh`: no change in protected identifiers.
- Not run: device test.

## Device test steps (maintainer)

1. Set the app language to Türkçe, Nederlands, Português and Українська in turn; open Settings, the TV guide help, the phone remote Setup page and the Sports Hub settings. No German or English copy should remain in the shown texts (except the homographs listed above).
2. Check that a long text (TV guide "Choose TV guide", Trakt help, Drive backup help) fits in its box on a TV screen.
3. Check that the German UI is unchanged.

## Open

- Native review of the drafts (ar, he, zh, uk in particular).
- The 161 kept entries (`docs/tasks/T-223-kept-identical-texts.md`) are kept on purpose. The translation check still reports them as WARN; the maintainer can decide whether the check should skip them.
- The language names (rows 444 to 475) are the names in their own language and are not changed.
