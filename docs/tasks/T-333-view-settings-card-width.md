# T-333 View settings: remove the Card width setting

- **Status:** Planned. Not started. Maintainer agreed (2026-12-17): "die kann weg".
- **Dependencies:** The live preview redesign is a separate plan (not this task). Do not start it here.

## Goal
Remove the Card width setting from Settings > View, because it has no effect today.

## Affected files (to check)
- `app/src/main/java/com/ipvio/stream/SettingsHub.kt` (View page)
- The preference key for card width (check the name, do not rename other keys)
- Any code that reads the value (check it has no callers before removing)

## Acceptance criteria
- The Card width row is gone from Settings > View.
- Stored preference values are not deleted from other profiles (keep the key in storage or migrate safely).
- No other View setting changes.

## Risks
- Removing a visible setting needs approval (section 6). Maintainer agreed.
- Stored key: keep it in storage, just unused, unless a removal is safe.

## Test steps (maintainer)
1. Settings > View. The Card width row is not shown.
2. Other View rows (Design and colour, Customize Home, Menu) still open and work.

## Documentation needed
`docs/BEHAVIOUR-REGISTER.md` (remove entry if one exists), CHANGELOG.

## Test results
- Not run.

## Not in this task
- Live preview as a sidebar, no trailer playback, Customize Home preview in a sidebar. This is a separate plan (to be written later, maintainer request 2026-12-17).
