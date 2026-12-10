# T-186 – Stalker box model on the phone pages and the reason of a failed login in the log (issue #75)

## Goal
Two points from the comments on issue #75 (reporter, 3 Dec 2026): the model choice is missing on the phone ("remote web UI") pages, and the log only says `load failed: PlaylistError`, so a refused login cannot be diagnosed. Approved by the maintainer after the analysis in T-185.

## Changes
- `PhoneEditLogic.kt`: new `modelOptions(selected)`; the edit page shows a "STB model" list instead of a hidden field.
- `PhoneImport.kt`: the add form "or Stalker portal" has the model list (default MAG250); the style also covers `select`.
- `StalkerModelLogic.kt`: new `failNote(model, why, what)`.
- `StalkerApi.kt`: `Diag.note(...)` before the two Stalker errors "login refused" and "no channels", with the portal's short reason and the model. No behaviour of the requests changes.
- Tests: `StalkerModelLogicTest` (diagnostics line, option list, phone form to stored address).
- `docs/BEHAVIOUR-REGISTER.md` B-186, `CHANGELOG.md`.

## Not changed
- Headers and profile values (`UA`, `ver`, `image_version`, `hw_version`, `api_signature`), timezone: still open, see T-185. Needs real values per model.
- Protected areas (CLAUDE.md section 5): no key, file name or route renamed. The add form gets one optional field `model`, which the server already read (`PhoneEditLogic.stalkerUrl`).

## Acceptance criteria
1. A model sent from the phone form is stored as `#stb=<model>`; MAG250 or an unknown value is not written.
2. The edit page selects the saved model; saving unchanged keeps it.
3. A failed Stalker login adds one log line with reason and model, and no address or MAC.

## Risks
- The log reason is the existing short `note` ("HTTP n", "Authorization failed", and the existing German "keine Verbindung" / "keine gültige Antwort"); those two stay German until the staged translation.
- Phone page texts: the add page uses its German/English helper `t(...)`; the new aria label has both.

## Documentation
`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` B-186.

## Test results
- JVM tests: not run (no Gradle here). CI or the maintainer must run `StalkerModelLogicTest`.
- `.claude/scripts/behaviour-check.sh`: see report.
- Device test: not run.

## Status
implemented, not compiled, not device tested
