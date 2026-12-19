# T-324: Choose groups and languages on the phone

Status: implemented, not device tested (steps 1 to 5; step 4 limited, see below)
Plan agreed with the maintainer (see also the plan in this chat): the TV waits on the content choice while the phone
chooses; when the phone page opens it receives what the TV has chosen so far; "Done" on the phone sends the choice back.

## Goal

After a playlist is added, the content choice (languages and category folders) can be done on the phone with the
remote browser page: fast sorting, search by title, group, country or language, and one-tap helpers (e.g. filter "DE",
then "Select all" keeps all shown German groups).

## Steps

1. **Logic (done in this branch)**: `PhoneContentLogic.kt` (pure): keep set from the phone form ("0,3,7", numbers
   only, range checked), excluded set <-> keep set, whole-word code filter ("DE" matches "DE | Kinder" but not
   "DEUTSCH"), search plus code filter, select / clear all for what is shown. Tests: `PhoneContentLogicTest.kt`.
2. **Phone page and server route**: `/choose` in `PhoneImport.kt` (new route; existing routes unchanged). GET shows the
   categories with the current choice, POST takes `keep=` and the 4-digit code. Texts in English (as on the other
   phone pages, B-022).
3. **TV waits**: `ContentPicker` shows "Choose on the phone" with address and code while the phone is open; the TV
   applies the answer from the phone. The TV keeps its own screen as fallback.
4. **Phone design**: search at the top, quick filters (code, All, None), large touch targets, one "Done" button.
   Applied to the remote browser page (`RemoteBrowse` / `RemoteUi`) with the design rules of `docs/DESIGN.md`.
5. **Docs**: behaviour register entry (markers, device test steps), CHANGELOG, TESTING.md row.

## Affected files

- `app/src/main/java/com/ipvio/stream/PhoneContentLogic.kt` (new, step 1)
- `app/src/test/java/com/ipvio/stream/PhoneContentLogicTest.kt` (new, step 1)
- Steps 2 to 5: `PhoneImport.kt`, `ContentChoiceScreen.kt`, `PlaylistStore.kt` (ContentAsk), `RemoteBrowse.kt`,
  `RemoteUi.kt`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`, `CHANGELOG.md`

## Risks

- Phone pages use plain HTTP on the local network with a 4-digit code (CLAUDE.md section 10, known open item).
- Choices must not be lost when the phone closes without "Done": the TV keeps its own state.
- Category numbers are only valid for the list the TV sent: the phone page must be built from the same list.

## Tests

- Step 1: JVM test `PhoneContentLogicTest` written. Not run here: the compile closure of `ContentChoiceLogic`
  (Kind, LoadLogic, ParseFastLogic, Models) does not compile on the JVM alone. Syntax check of the two new files
  passed. CI (`build.yml`) runs the unit tests.
- Device: not yet (phone page and TV waiting screen come in steps 2 to 4).

## Documentation needed

Behaviour register entry, CHANGELOG line, TESTING.md row (after steps 2 to 4).

## Result (13 Dec 2026)

- Step 2: `/choose` (GET page, POST answer) in `PhoneImport.kt`, `PhoneChoiceBridge`, page generator `PhoneContentPage.kt`.
- Step 3: `ContentChoiceScreen.kt`: server and bridge per question, card `PhoneChoiceCard` (QR, address, code, waiting text), buttons "Choose on the phone" on both screens. Only on a TV (touch size class does not start the server).
- Step 4: the new page follows the remote page's look (dark navy, green accent, 44 px targets, light theme). For the existing `/r` page only the touch targets were raised to 44 px (CSS only). No restyle: it already has search, tabs and category chips, and a rewrite would break the "refactor, do not rewrite" rule. **Open:** a bigger redesign of `/r` needs its own plan.
- Search covers group names and language codes; titles and channels are not known at this point.
- Checks: node run of the page script; behaviour-check 764 markers, 0 missing, ui-check no new values. Not run: Gradle, JVM tests, device.
