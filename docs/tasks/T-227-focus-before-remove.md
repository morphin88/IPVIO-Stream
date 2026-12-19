# T-227 – Move the cursor before a row removes itself (focus audit A5, B4)

Step 2 of the follow-up of T-225, from `docs/quality/focus-audit-2026-12.md`. Branch `claude/t-227-focus-before-remove`, based on
the T-226 branch (`claude/wonderful-tesla-y5i03c`). Maintainer go-ahead: 11 Dec 2026 ("do everything, bigger tasks in their own
session"). Depends on: T-226 (merge that first). Parallel: T-228, T-229, T-230 (other branches, doc conflicts expected).

## Goal

When a button or card removes its own row, Compose drops the focus with the element and Android puts the cursor into the
sidebar (audit, "How the cursor moves", fact 2). Move the cursor to a sensible neighbour **before** the element disappears.

## Shared helper

- `FocusRemoveLogic.kt` (pure, no Android imports): `targets(index, count, slotKeeps)` and `targetKeys(keys, removed, slotKeeps)`.
  Lists with keys: next row, else previous row, else the caller's fallback. Lists without keys (`items(list)`, plain `forEach`):
  the next item moves into the focused slot, so only the last row needs the previous one. Unknown row: no change.
- `FocusRemove.kt` (Compose): `rememberFocusRemove(slotKeeps)`, `target(key)` (focus requester of a row), `before(keys, removed,
  fallback)`; `FocusRequester?.takeFocus()`; `FocusManager.moveAway(vararg directions)` for single elements and fallbacks.
- `ConfirmPill` gets an optional `modifier` (default `Modifier`, all old calls unchanged).

## Changes per place (each checked in the code first)

| Place | Before (code) | Change | File |
|---|---|---|---|
| Downloads "Delete" (Downloads tab and Settings > Downloads) | Rows without keys: deleting a middle row kept the slot, but the last row, and any row whose neighbour was of another kind (series button vs. movie row), lost the focus | Rows get `key(id)`; "Delete" first focuses "Delete" of the next row, else the previous one, else moves Up (settings: "Download only on Wi-Fi") | `DownloadUi.kt` |
| Downloads, last episode of an open series | The series disappeared with its last episode; the cursor fell into the sidebar | The episode list closes (`openKey = null`) and the row after the series in the overview (else before it) is focused with `focusSoon` once the overview is built (after the change, see limits). T-226 code (B-244: Back button, Back key, series button memory) unchanged | `DownloadUi.kt` |
| Settings > Profiles "Delete" | Rows without keys, and the delete button exists only on some rows, so the slot did not keep the focus | Rows get `key(p.id)`; "Delete" first focuses "Rename" of the next profile, else the previous one (there is always the active profile) | `SettingsHub.kt` |
| MDBList "Remove list" | Rows already keyed (`key(r.key)`): the focused button always left with its row | "Remove list" first focuses "Remove list" of the next list, else the previous one, else "Add list" (always shown) | `SettingsHub.kt` |
| VPN "Delete VPN configuration" | The whole configuration block (connect, choose file, delete) disappears after an async disconnect | Before the delete starts, the cursor moves Down to "Start import over Wi-Fi" (or the button of a running import), which stays | `VpnSettings.kt` |
| Favourites "Remove from favorites" (menu of a card) | Grid and channel rows without keys: only the last card of a section lost its slot | Last card: the card before it is focused at once (new `FavFocus.request`, cards register in `followFav`) and once more after the menu closes (`FavFocus.follow`, the same path as moving a favourite). Other cards unchanged | `FavReorder.kt` |
| Home "Continue watching", long OK | `LazyRow` without keys: only the last card lost its slot | Last card: the card before it is focused first; the only card: the row below, else above (`moveAway`) | `HomeScreen.kt` |

None of the places already kept the focus in all cases, so none was skipped.

No protected name changed (no preference, file or backup key, no UI text, no manifest component). No new text, no new
dependency.

## Acceptance criteria

- In every place above the cursor is on a neighbour after the removal, never in the sidebar (except the limits below).
- B-244 (T-226) still works: Downloads episodes open with the first episode focused, "Back" and the Back key return to the series.
- JVM test `FocusRemoveLogicTest` passes.

## Risks

- Download and profile rows now have keys: remembered row state (the 4 s "Really? OK to confirm" state, the sideways scroll of a
  profile's buttons) now stays with its own row instead of passing to the next row after a delete. Intended.
- `FavFocus.request` asks for the focus while the menu popup still has the window focus. If Android refuses this, the existing
  delayed `FavFocus.follow` path still moves the cursor 200 ms later (unverified on a device).
- On touch, `requestFocus` normally does nothing (touch mode); no focus frame is expected (device step 8 of B-245).

## Known limits

- Last episode of a series: the overview is built new, so its row is focused right after the change; one frame in the sidebar may
  remain until the shared "park the focus" helper of T-230 (audit B1).
- When the last favourite of a section or the only download of the Downloads tab goes, nothing in that section can take the
  cursor (the Downloads tab then has only the sidebar left).

## Checks

- Ran: `FocusRemoveLogicTest` 6/6 and `FocusReturnLogicTest` 5/5 (kotlinc 2.0.21, JUnit 4.13.2); kotlinc syntax check of the
  seven changed Kotlin files (0 syntax errors; the other errors are missing Android classes); behaviour-check, focus-check,
  ui-check, english-check, protected-check (results in the commit message and `WORK_STATE.md`).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-245 (and B-244 for the Downloads tab).

## Documentation

Register B-245 (markers of B-227 / Continue watching and B-244 / series button moved with the code), `docs/TESTING.md` T70,
`CHANGELOG.md`, audit A5 and B4 marked done, `docs/tasks/WORK_STATE.md`.

## Status

Done, not device tested.
