# T-649: Filters of the channel search, lower input field

Status: implemented, **not device tested**. Asked for by the maintainer on 26 Dec 2026 with a photo of the TV screen.

## Goal

"Search channels" can search channel categories, and can keep only channels with catch-up. The filters stand above the input field.
The input field was too high.

## Decisions

- With "Categories only" the list shows the categories, not their channels (maintainer's answer).
- The filters belong to the "Search channels" entry of the category column, not to the search inside one category (T-636), where a
  category filter has no meaning.
- Not stored: both are off after a new start.

## Affected files

- New: `LiveSearchFilterLogic.kt`, `LiveSearchFilters.kt`, `DictT649.kt`, two tests. Changed: `LiveTab.kt`, `Lang.kt`.

## Manual test steps (Fire TV or Android TV, playlist with catch-up)

1. Live TV > "Search channels": two filters above a low input field with a magnifier. From the keyboard Up reaches the field, Up
   again the filters, Down goes back.
2. "Categories only", type "sport": the list shows categories with counts. OK on one: the column shows it and the cursor is on its
   channels. Back and Left lead to the column.
3. From a category row Left goes to the column, Right to the keyboard.
4. "Catch-up only" with an empty field: all channels with catch-up, each with the catch-up mark. Type "rtl": fewer.
5. Both filters: only categories with catch-up, counting those channels.
6. Both off: the search works as before.
7. Own list > "Add channels": only "Catch-up only" is offered.
8. Phone upright and tablet: filters above the field. Very large text and a right-to-left language: nothing cut off.

## Test results

- `testDebugUnitTest assembleDebug`: successful, 4,806 tests, 0 failed, 3 skipped, debug APK built.
- behaviour-check (0 missing), ui-check, focus-check, untranslated-check: clean.
- **Not device tested:** layout, focus order and the category rows are unverified on a screen.
