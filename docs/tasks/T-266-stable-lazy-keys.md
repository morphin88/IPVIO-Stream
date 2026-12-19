# T-266: Stable keys and contentType in lazy lists (R5)

- **Status:** done (CI green, not device tested)
- **Depends on:** T-265.

## Goal
Lazy lists in Live TV, home rows, browse and categories get stable `key`s and `contentType` where missing. Focus restore and category memory stay intact.

## Acceptance criteria
- Keys unique per list (duplicate ids handled). Register entries for focus restore checked.

## Risks
Duplicate keys crash LazyColumn; focus restore by index changes.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## What was done
- `LazyKeysLogic.kt` (pure): `unique` / `uniqueBy` give a duplicate-safe key per element; the key of an element depends only on the earlier elements.
- Live TV: category column got a content type; start-page genre rows use unique keys (a genre label could equal "Favoriten") and content types.
- Home: unkeyed `item { }` blocks got keys and a content type; group row keys got a separator so a group name cannot collide with another key.
- Categories: category column content type; tile grid and title preview grid keyed with unique keys (the index, used for focus, is unchanged).
- `MainActivity.kt`: `states` list is remembered (TECH-DEBT 22 closed). The saved scroll states (`rememberLazyListState`) are kept, so they still survive a recreated activity.
- Not done on purpose (TECH-DEBT 26): Browse grid / poster row and Home card rows stay unkeyed: focus restore and database page skeletons work by index, and `FocusRemoveLogic` assumes unkeyed rows there.

## Device test steps
See B-281 (focus restore after Back, category memory in Movies / Series and Live, scrolling Home rows).

## Test results
- `LazyKeysLogicTest` 8/8 (bundled Kotlin 2.0.21 compiler, JUnit 4.13.2). behaviour-check 794 markers, 0 missing; protected-check no change; ui-check no new entries; english-check reports only the existing German UI keys (translation keys, text unchanged). Gradle, device: not run.
- CI: build.yml run 49226756546 on 7a99d48 (testDebugUnitTest + assembleDebug): success.

## Review fix R-11 (review of 14 Dec 2026)

- Fixed: `CategoriesScreen` notes the key of the first title per category and calls `previewState.requestScrollToItem(0)` when it changes (`PreviewGridLogic.scrollToTop`: not under the focus, not while a restore position is waiting). `PreviewGridLogicTest` 6/6. New register entry B-285, TESTING T104. Cause confirmed in the code path; the lazy grid key behaviour is not seen on a device.

## Review fix R-16 (review of 14 Dec 2026)

- Confirmed in code: `CatFavs.init` and `reload` read the stored text without removing duplicates and the row key is `"fc:$g"`; whether the live sync can store a duplicate was not traced, so the fix is defensive. Fixed: `LazyKeysLogic.favouriteCategoryRows` (known names only, each once, stored order). `LazyKeysLogicTest` 10/10.
