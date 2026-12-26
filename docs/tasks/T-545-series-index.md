# T-545 Series information from the provider: no full scan per opened series

## Goal
Audit finding S4-16 (`docs/audit/stage-4-sources.md`). Without TMDB (or when TMDB does not know a title), the information of a
series comes from the provider's stored series list (`prov_series_<hash>.json` in the cache folder, up to about 60,000 entries,
loaded once a day per account). S4-20 is not part of this task (T-573 showed it is no fault).

## Cause (confirmed in the code)
- `ProviderInfo.findSeries` read the list from the start for every series without stored information: for each entry up to the
  match all fields into a map, and `ProviderLogic.sameName` normalised the title and the name (up to four normalisations).
- Two calls at once (detail page, Home rows, phone page) could both download and write the same `.tmp` file.

## Change
- New `SeriesIndexLogic` (no Android imports): for each entry two `String.hashCode()` numbers (normalised name, normalised name
  without language tag), 8 bytes, no names and no field maps: about 0.5 MB for 60,000 series. It is filled only as far as a
  lookup has read, and the next lookup reads on from there. A lookup that has to read does it in one pass and reads each
  entry as before; the information is built only for the entry that is wanted.
- A number is only a hint: the entry is read and checked with `sameName`. A wrong hint (another name with the same number)
  leads to the old comparison of every name.
- One `Mutex` per stored list around download and lookup. The index is dropped when a new list is stored, and by
  `ProviderInfo.trim()` from `Mem.trim` (low memory, and every press of Home). `trim()` only drops the references (no lock,
  no file access; the HTTP client of `ProviderInfo` is lazy, so the call creates nothing). The next opened series reads the
  list once, on the IO dispatcher, up to its match.
- File, name and format unchanged.

## Affected files
`ProviderInfo.kt`, `SeriesIndexLogic.kt` (new), `SeriesIndexLogicTest.kt` (new), `Mem.kt` (one line, allowed by the
coordinator).

## Behaviour that differs
- A second call for the same account waits for the first one instead of downloading at the same time. With a provider that does
  not answer and a list older than a day, the second call can therefore take as long as two attempts.
- A list that is cut off or not a list gives nothing, as before.

## Test results
- `SeriesIndexLogicTest` (5 tests): 4,200 lookups over generated lists with duplicate names, language tags, country endings,
  accents, other alphabets, empty and missing names, compared with a copy of the old comparison; 60,000 series with every name
  prepared once, one pass for the first lookup and after the index was dropped; two names with the same hash; a title without
  letters; a broken list.
- `testDebugUnitTest assembleDebug` in the cloud session: 4,119 tests, 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,947 markers, 0 missing), protected-check against `origin/dev`, ui-check, focus-check, untranslated-check,
  english-check clean.
- Not run: device. The `android.util.JsonReader` part of `ProviderInfo` and the lock have no JVM test (the reader is a stub
  there). The saved time is not measured.

## Texts for the shared files

### CHANGELOG.md
- Series information without TMDB: the provider's series list is no longer searched from the start for every opened series, and two requests at once no longer write the same temporary file. The information shown is the same. Not measured on a device (T-545, B-825).

### docs/BEHAVIOUR-REGISTER.md
### B-825 Series information from the provider stays the same with a small index over its series list (T-545)

- Expected: without TMDB (or for a title TMDB does not know) a series of an Xtream playlist shows the same description, cover, background, rating, genres, year and trailer as before: those of the first entry of the provider's list with the same name (language tag, accents and punctuation ignored). The list is loaded once a day per account, one request at a time.
- Marker: `val index = list.index ?: SeriesIndexLogic().also { list.index = it }` in `app/src/main/java/com/ipvio/stream/ProviderInfo.kt`
- Marker: `if (ok) { if (StoredFileLogic.replace(tmp, file)) list.index = null } else tmp.delete()` in `app/src/main/java/com/ipvio/stream/ProviderInfo.kt`
- Marker: `return if (ProviderLogic.sameName(title, e.name)) e.info() else compareAll(title, open)` in `app/src/main/java/com/ipvio/stream/SeriesIndexLogic.kt`
- Marker: `runCatching { ProviderInfo.trim() }` in `app/src/main/java/com/ipvio/stream/Mem.kt`
- Test steps (**not device tested**): Xtream playlist, no TMDB key (Fire TV first). 1. Open a series from the start and one from the end of the list: description and cover appear. 2. Open several more series one after the other: each shows its own information, the later ones sooner than before. 3. Open a series, go back at once, open another one while the first is still loading: both show their information when opened again after two minutes at most. 4. Press Home, return to the app and open another series: its information appears.

### docs/TESTING.md
| T425 | Series information from the provider's list (T-545): `SeriesIndexLogicTest` compares with a copy of the old comparison over generated lists with duplicate and odd names, 60,000 series (every name prepared once), two names with the same hash, a title without letters, a broken list. The `JsonReader` part and the lock: device only, steps in B-825 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-545 (B-825, TESTING T425): series information without TMDB comes from a small index over the provider's series list (two numbers per series), one download at a time per account. Open: device steps of B-825, effect not measured.

## Status
Done in code, not device tested.
