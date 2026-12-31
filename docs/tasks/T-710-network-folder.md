# T-710 Network shares for own media and recordings (issue #623)

## Goal

Play own files from a PC or NAS, and keep recordings there.

## Plan and decisions

- Step 1 (this task): copy finished recordings to a WebDAV folder. Local first, copy afterwards, so a dropped connection loses nothing.
- WebDAV only: it works with OkHttp alone. SMB would need a new library and is left out.
- Basic login; password encrypted (`Secrets`), file `ipvio_webdav` in no backup.
- WorkManager job per file on unmetered networks, like the Google Drive copy; up to 4 retries for server and connection errors.

## Affected files

`WebDavLogic.kt`, `WebDav.kt`, `DictT710.kt` (new); `Recorder.kt`, `LiveSettingsUi.kt`, `SettingsReset.kt`, `Lang.kt`.

## Acceptance criteria

B-1120.

## Risks

Servers that only offer digest login do not work. A broken PUT can leave a partial file on the server until the retry.

## Documentation

CHANGELOG, SETTINGS.md, PRIVACY.md, BEHAVIOUR-REGISTER B-1120, TESTING T710, WEBSITE.md.

## Test results

`WebDavLogicTest` locally. Rest in CI. No server, not device tested.

## Left open

SMB shares, choosing the share as recording target, browsing and playing files, posters and details.

## Status

Step 1 implemented; see the pull request.
