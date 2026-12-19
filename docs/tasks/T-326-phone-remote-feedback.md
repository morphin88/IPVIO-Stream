# T-326 Phone remote feedback batch (plan, not approved yet)

Status: **T-326a implemented on the branch, not device tested, not compiled** (no Gradle here). T-326b to T-326h: planned, not started. CLAUDE.md section 6 (phone-to-TV transfer) still needs the maintainer's yes before merge into `dev`; the work was started on the automated instruction for this branch.

## T-326a result (this branch)

- Changed: `PhoneImport.kt`: `GET /keys` serves only a code field (`PhoneImportLogic.keysLoginPage`); the new `POST /keys/open` checks the code with `codeOk` and serves the keys form (`keysPage(li, code)`) only on 200. The verified code goes into the form as a hidden field (digits only). The `sessionStorage` pre-fill is removed. `POST /keys` is unchanged (still checks the code).
- Checked and unchanged: `GET /` has no pre-fill (no `sessionStorage` there); `/edit` already uses a login page and a hidden code; `/transfer` and `/restore` show no data before the code check (their forms check the code on POST). Not changed in T-326a.
- Tests: `PhoneImportTest` (replaced the pre-fill test with 4 page tests and 2 socket tests: the code is needed before the keys form, and five wrong codes lock `/keys/open`). **Not run** (no Gradle, no Kotlin compiler on this machine). CI or the maintainer must run them.
- Register: B-218 updated (expected, markers, test steps). SECURITY.md row 18 updated. CHANGELOG entry added.
- Checks run: `.claude/scripts/behaviour-check.sh`: 1157 markers, 2 missing in `SettingsTabs.kt` (`.focusGroup(),` and a `Row(...)` line). Both files were not touched by this change, so the two are **existing** findings, not caused here.
Branch for the work: `claude/admiring-noether-ej7dyo` (to be branched from `dev` before implementation).
Dependencies: T-326a is a security fix and goes first. T-326b depends on T-326a (same code path). T-326c to T-326f are independent of each other.

## Items from the maintainer and what the analysis found

| # | Feedback | Finding in the code | Kind |
|---|---|---|---|
| a | Phone search opens without typing the code | `PhoneImport.kt`: `"GET /keys"` returns `keysPage(li)` **without** `codeOk(...)`. The page is served before any code check. The comment on that line says "same code check as the other pages", which is not true for the GET. The code field is only checked on `POST /keys`. The key form also pre-fills the code from `sessionStorage`. Main page `GET /` serves the page with a code field, no secret in it. | Security bug (phone-to-TV transfer, section 6 and 10) |
| b | MDBList key missing in "API keys" | `keysPage` has TMDB, OMDb, OpenSubtitles, SubDL only. `PhoneImportLogic.toKeys`, `mergeKeys` (fixed key set `tmdb, omdb, os, sd`) and `Config.savePhoneKeys` would need a fifth key. The MDBList key lives in `MdbListLogic` / `ipvio_mdblist` (where exactly: **unverified**, to read first). | Feature, storage change (section 6) |
| c | On the TV, "API keys" should open a page with a QR code | Not built. `Setup > API keys` on the TV opens the phone page (`SettingsHub.kt` near `onKeys`). The QR screen exists for other phone pages (e.g. Playlists > Enter on phone). Exact TV screen: **unverified**. | Feature (TV UI) |
| d | Category screen: text "up / down / favourites" should be icons | `PhoneContentPage` category buttons are text. Icon set: **unverified** which icons exist in the web page (inline SVG is already used for the star). Needs the `ui-system` rules for any visible change. | UI change, visible (section 6) |
| e | Movies and series: favourite button missing on phone (exists on TV) | Phone page for movies/series has no favourite toggle. TV side and storage key for favourites of movies/series: **unverified**. | Feature |
| f | Grouping, filter and search for categories/titles on phone | No such function on the phone page today. Larger feature. | Feature (large) |
| g | Programmable buttons: more actions, e.g. "Technical details" for the player | `ColourKeyLogic.Action` has no technical-details action (checked: no match). A new action touches the player (`PlayerScreen.kt` is protected, section 5). | Feature, player-related (section 5 and 6) |
| h | Group logic for assigning buttons (Player, Sports Hub, Live stream, ...) | Feature design, needs a decision on the groups and on the storage of the mapping (new keys = storage change). | Feature (large) |

## Subtasks

### T-326a Code check on every phone page (security, first)
- Goal: no page with data or a form for data is served before the code is checked. `GET /keys` shows the code form first, the keys form only after `codeOk` returns 200 (same pattern as `/edit`, which uses a login page first). Remove the `sessionStorage` pre-fill so the code is typed on each visit (per maintainer: "the code must be typed").
- Files: `PhoneImport.kt` (route `GET /keys`, `keysPage`), test in `app/src/test/java/com/ipvio/stream/` for the pure part (a `PhoneImportLogic` helper for the login page).
- Acceptance: opening `/keys` without a code shows only the code field. Wrong code: 403. Five wrong codes: lock for one minute. A right code: the form.
- Risk: phone-to-TV transfer (section 6). Needs approval. Also check `/edit` and `/` for the same pre-fill.
- Behaviour register: phone remote entries (`/r`, `/b/CODE` must not change).
- Device test: open `/keys` on the phone without a code (must not show the form); type the wrong code 5 times; type the right code.

### T-326b MDBList key on the phone
- Goal: a fifth field "MDBList" on `/keys`, stored like the other keys. Existing keys stay as they are if the field is empty.
- Files: `PhoneImport.kt` (`keysPage`, `toKeys`, `mergeKeys`), `Config.kt` (`savePhoneKeys`), `MdbListLogic` / `MdbListListsLogic` (storage read, to verify first).
- Storage: a new key name `mdblist`. No rename of existing keys (section 5). Needs approval (storage).
- Tests: `PhoneImportLogic` merge tests (empty field keeps stored key, new key accepted).

### T-326c API keys page on the TV with QR code
- Goal: `Setup > API keys` on the TV opens a screen with the QR code and address for `/keys`, like the other phone pages.
- Files: `SettingsHub.kt`, the existing QR helper (to find), strings in `DictT*.kt` (English column for new labels).
- Open point: show the code on the TV screen too (the phone needs it). **Unverified** whether the server is running at that point.

### T-326d Icons for the category actions on the phone
- Goal: up, down, to top, to end, hide, show, favourite as icons with a text label for screen readers (`aria-label`).
- Files: `PhoneContentPage.kt` (CSS and markup only). No new dependency.
- Rules: `docs/DESIGN.md` via `/ui-system`. Labels stay in English from the dictionaries.
- Behaviour register: category memory of Movies and Series (see the Left-key regression in CLAUDE.md 7a).

### T-326e Favourite button for movies and series on the phone
- Goal: the same favourite toggle as on the TV.
- Files: phone page for movies and series, storage key for favourites **to verify first** (must reuse the TV key, no new key).
- Needs the TV read (`/fav` route already used for live channels).

### T-326f Programmable buttons: more actions (Technical details first)
- Goal: add the action "Technical details" (the player info panel) to the list of button actions. Later: more actions from a list the maintainer picks.
- Files: `ColourKeyLogic.kt` (new enum value), `RemoteNav.kt` (run), the screen that calls the player info (**to find**; player code is protected, section 5).
- Open point: the player info is inside `PlayerScreen.kt`. Only a call to the existing function, no change to the player itself, if it exists.

### T-326g Groups for button assignment (design first)
- Goal: groups in the assignment list: Player, Sports Hub, Live stream, and more. Design needed before code: group list, storage of the mapping (new keys or a new file = storage change), default assignment for old users (no loss).
- Plan only. Needs a written plan and approval (section 6). Not implemented in this batch.

### T-326h Search, filter and grouping on the phone (design first)
- Goal: group and filter categories and titles on the phone page. Plan only, see the design question below.

## Open questions for the maintainer

1. Approve T-326a first (security fix, changes the code entry on the phone)? It needs your yes before I touch `PhoneImport.kt`.
2. Should the code also be typed on every visit to `/` and `/edit`, or only on `/keys`? (I recommend every page.)
3. T-326b: is the MDBList key stored in the same place as the others, or should it be a separate field? (Need the storage read first.)
4. T-326g and T-326h: what groups and filters do you want? I can propose a list if you want.

## Test steps for the maintainer (after implementation)

- Phone: open the address from the TV, go to `/keys` without a code: only the code field is shown.
- Phone: enter a wrong code five times: the page is locked for one minute.
- TV: Settings > API keys: the QR screen opens (after T-326c).
- Phone: enter an MDBList key, send, check on the TV that it is stored and that the other keys are unchanged (after T-326b).
- Phone: category page shows icons, the labels are readable by screen reader (after T-326d).
- Phone: movies and series show the favourite button, and the TV list shows the same favourite (after T-326e).
- TV: a button set to "Technical details" opens the player info (after T-326f).

Checks not run: Gradle, device, lint. Nothing changed in code yet.
