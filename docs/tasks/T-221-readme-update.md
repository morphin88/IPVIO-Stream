# T-221 – README brought up to date (MDBList, languages, keys)

## Goal
The maintainer asked for the README to be updated: MDBList is missing, the languages are missing or wrong, and some data is out of date. Documentation only, no change in the app.

## Changes
- `README.md`:
  - MDBList: row in the API keys table, section "Get a free MDBList key" (steps, *MDBList (more ratings)*, *MDBList lists*, daily request limit and cache), a Key features bullet, a line in the API keys cool feature, and a privacy bullet (title IDs and list addresses go to api.mdblist.com only with a key).
  - Languages: "10 languages" replaced by 16; new section "Languages" with the 16 names from `I18nCore.NATIVE` and the setting path `Settings > Language & region`.
  - Phone remote: the key row names the four keys it covers (TMDB, OMDb, OpenSubtitles, SubDL), as in the 1.5.7 CHANGELOG.
  - Project layout: the Dict line names the language columns as in `I18nCore.kt`.
  - Known limitations: Ukrainian is almost complete; newer texts are not yet reviewed by native speakers; MDBList not device tested.
- `CHANGELOG.md`: entry under Unreleased.

## Facts checked (code on `dev`, version 1.5.7)
- `I18nCore.NATIVE` lists 16 languages; `I18nCore.CODES` has the same codes.
- `SettingsHub.kt`: API keys page has the MDBList key field, "Save MDBList key", "MDBList lists", and the hint text (English column in `DictMdbList.kt`: "Preferences > API").
- `MdbListApi.kt` / `MdbListLogic.kt`: calls go to api.mdblist.com, key from `Secrets`, cache.
- `Lang.kt`/`SettingsHub.kt`: language is under "Language & region", label "Automatic (device)".
- `docs/RELEASE.md`: the release certificate digest in the README is the Android debug certificate (decision of 1 Dec 2026). Not changed here.

## Acceptance criteria
1. The README lists MDBList with the key steps and the privacy note.
2. The README states 16 languages and names them.
3. Every new English text and every link resolves (anchors `#languages`, `#known-limitations`).
4. No German terms in added lines (`english-check.sh`).
5. No change in the app, no protected identifier changed (`protected-check.sh`).

## Not changed (open for the maintainer)
- The APK verification section. It calls the digest the "project certificate". `docs/RELEASE.md` says it is the Android debug certificate that the maintainer decided to keep. Whether the README should say so is a maintainer decision (CLAUDE.md section 6, signing).
- `docs/PRIVACY.md` does not mention MDBList yet; the README links to it for Trakt.
- MDBList attribution / disclaimer line (like the TMDB and Trakt lines): the MDBList terms were not checked here.
- "Sports competitions added in 1.4.8 start switched off" (Known limitations): not verified against the current defaults.
- `docs/GOOGLE_DRIVE.md` was not checked against the API key sync.

## Risks
None for the app. Documentation only.

## Documentation
README, CHANGELOG, this task file.

## Test results
- Links and anchors: checked by reading (`#languages`, `#known-limitations`, `docs/*.md` files exist).
- `behaviour-check.sh`: 514 markers, 0 missing.
- `english-check.sh` (against HEAD 2670a05f, working tree included): no German word in added lines.
- `protected-check.sh`: no change in protected identifiers.
- Not run: Gradle, Android build, device. No code changed.

## Status
Done on branch `dev`. Not reviewed by a native speaker (no translations changed).
