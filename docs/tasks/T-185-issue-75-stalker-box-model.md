# T-185 – Stalker box model (issue #75): state check, no code change

## Goal
Record what of issue #75 ("let users choose the STB model, e.g. MAG424, for Stalker portals") is already in the code, and what is still open. Docs only: nothing in the Stalker core (CLAUDE.md section 5) changes. Scope chosen by the maintainer.

## Already in the code (checked on `dev`)
- `StalkerModelLogic.kt`: models MAG250, MAG254, MAG256, MAG322, MAG324, MAG349, MAG351, MAG420, MAG424, MAG520, MAG524. Default MAG250.
- `AddPlaylistScreen.kt`: a button "STB <model>" on the Stalker add screen (TV and the compact layout); each press selects the next model.
- `StalkerLogic.kt`: the model is stored as `#stb=<model>` in the source string. The default MAG250 is not written, so existing logins keep their key.
- `StalkerApi.kt`: the `X-User-Agent` header is `Model: <model>; Link: WiFi`. `profileExtra()` sends `stb_type=<model>`.
- `PlaylistEditDialog.kt` and `PhoneEditLogic.kt` keep the model when a login is edited.
- Test: `StalkerModelLogicTest`.

## Still fixed to MAG250 (open)
- `StalkerLogic.UA`: `... MAG200 stbapp ver: 2 rev: 250 ...`
- `StalkerLogic.VER` (`ver`), `image_version=218`, `hw_version=1.7-BD-00` in `profileExtra()`.
- `api_signature=262`.
- The cookie timezone `Europe/Berlin` (`StalkerLogic.cookie`, default parameter).

## Why nothing was changed
- The right values per model (user agent, firmware, `image_version`, `hw_version`) are **unverified**: neither the code nor `docs/` holds a reference, and they cannot be checked here.
- The nice-to-have options (timezone, custom signature) change the Stalker core and the add screen. They need approval (CLAUDE.md section 6) and a device test with a portal that needs them.

## Next step (needs the maintainer)
Ask the reporter of #75 which model and portal fail, and for the values their working client (STBEmu Pro) sends for that model. Then decide whether to add per-model values or the timezone and signature fields. Do not guess firmware strings.

## Acceptance criteria for a later code task
1. MAG250 and existing logins send exactly the values of today.
2. A chosen model changes only the values it needs to, each backed by a reference.
3. New options are stored additively in the source string (like `#stb=`), no key renamed.

## Documentation
`CHANGELOG.md` (one line, internal), this file.

## Test results
None: no code changed.

## Status
analysed, no code change; open items above. The issue stays open.
