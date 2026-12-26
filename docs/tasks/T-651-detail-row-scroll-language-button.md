# T-651: Title page: faster sideways scrolling, "Language" as an icon

Status: implemented, **not device tested**.

- Goal (maintainer, 26 Dec 2026): no word on the "Language" button; no slow scrolling when moving right on the page of a title.
- Cause (from the code, not measured): these rows used the app's soft scrolling.
- Affected files: `DetailScreen.kt`, `KeyLook.kt` (`KeyRow`, used only by this page).
- Acceptance and test steps: B-977, B-812.
- Website: no page change (wording of no button or menu path changes).
