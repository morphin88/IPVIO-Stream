# T-329 Movies and Series: remember the last selected subgroup

- **Status:** Planned. Not started.
- **Dependencies:** none. Related to the category search (T-330), which must keep this memory working.

## Goal
In Movies and Series > Categories, when the user opens a title from a subgroup (for example EN > Comedy) and goes back, the same subgroup opens again. Today the parent group (EN) opens.

## Current behaviour (user report)
- Open Movies, Categories, then group DE or EN. The subgroups appear (EN Horror, EN Kids, ...).
- Open a subgroup item, open the title, press Back. The parent group EN is shown, not the subgroup.

## Affected files (to check)
- `CatMemory` (used in `MainActivity.kt`, line 580, `CatMemory.reset()`) and the category screens for Movies and Series.
- The Back handling for the detail screen (`top`, `trail`, `browse`, `cats` in `MainActivity.kt`).

## Acceptance criteria
- Back from a title returns to the same subgroup that was open before the title was opened.
- Works for Movies and Series.
- Works after a Back from the subgroup to the group, and then into another group (the memory follows the last opened subgroup).
- Existing keys of `CatMemory` are not renamed (protected, section 5).

## Risks
- The Back logic is shared by many screens (see T-013, T-225, T-228 in the history). Keep the change to the category path.

## Test steps (maintainer)
1. Movies > Categories > DE > a subgroup. Open a title. Press Back. The subgroup must be shown.
2. Same with EN > Comedy in Series.
3. Back to Categories, then open another group, open a title, Back. The last subgroup of that group must be shown.

## Documentation needed
`docs/BEHAVIOUR-REGISTER.md` entry (new or updated), CHANGELOG.

## Test results
- Not run.
