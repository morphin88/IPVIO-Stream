# T-334 Compact menu list: all entries on one screen

- **Status:** Planned. Not started.
- **Dependencies:** none. The menu order and hidden items are protected storage (check keys first).

## Goal
On a 75-inch TV only items 1 to 9 (Home to History) are visible, but the last item is Settings. The whole menu list must be visible at once, with Settings included.

## Affected files (to check)
- `app/src/main/java/com/ipvio/stream/MenuLogic.kt` (menu IDs, `DEFAULT_ORDER`)
- The menu composable in `HomeScreen.kt` or `Menu` file (find with grep for the menu list).
- Menu order storage (`AppSettings.menuOrder`, `menuHidden`): keys must not change.

## Acceptance criteria
- On a 1080p and a 4K TV layout, all visible menu entries fit without scrolling, including Settings.
- Spacing and item height become smaller, using the existing design tokens (`docs/DESIGN.md`).
- Menu order settings and hidden items keep working.
- Focus navigation still works with the D-pad.

## Risks
- Visible change to all users: approval needed (section 6).
- Design rules apply: skill `/ui-system`, check with `.claude/scripts/ui-check.sh`.

## Test steps (maintainer)
1. Open the menu on a 75-inch TV (or Fire TV). All entries up to Settings must be visible.
2. Move focus down to Settings with the D-pad. Focus must reach it.
3. Hide one entry in Settings > Menu. The list shows the others and still fits.

## Documentation needed
`docs/DESIGN.md` only if a new component rule is needed, `docs/BEHAVIOUR-REGISTER.md`, CHANGELOG.

## Test results
- Not run.
