# T-145 – ListButton correction: white focus, OnAccent ink, RadiusPanel

## Goal

Findings F1 to F3 of `docs/DESIGN-CRITIQUE-2026-12-07.md`. The focused main action turns white with dark ink like every other button (it keeps the accent fill at rest); its text uses `OnAccent` for contrast on dark accents; the button uses `RadiusPanel` (22 dp) and `DS.RadiusButton` is removed. The rule "one accent-filled main action per screen" is a maintainer decision of 7 Dec 2026 (it is not a stored pick, see `docs/DESIGN-REVIEW-2026-12-07.md` C2).

## Changes

- `app/src/main/java/com/ipvio/stream/Ui.kt`: `ListButton` focus fill, ink and shape; delete `DS.RadiusButton` (definition at line 136, uses at lines 272 and 277 on `dev`).
- `app/src/main/java/com/ipvio/stream/AddPlaylistScreen.kt` (line 594 uses `DS.RadiusButton`): use the new radius.
- `docs/BEHAVIOUR-REGISTER.md`: entry for the list button focus; `CHANGELOG.md` line.

## Not changed

`docs/DESIGN.md` (maintainer only), `FocusButton`, `PillButton`, `SmallPill`, the player, stored names, UI strings.

## Acceptance criteria

1. Focused main action: white fill, dark ink, 1.04, 160 ms, no ring, no shadow.
2. Text on the accent fill at rest uses `OnAccent`; contrast checked by calculation on all four themes (IPVIO Navy, Vampire, Sunburn, Ice blue), focused and at rest.
3. No `DS.RadiusButton` left; no new raw radius or colour (`ui-check.sh` at baseline).
4. `behaviour-check.sh` reports 0 missing markers.

## Risks

- Visible change for users: needs the maintainer's approval of the plan (CLAUDE.md section 6).
- Contrast was only calculated, never seen on a device.
- Open question 1 of the review: does the Detail 'Play' pill follow the same rule?

## Documentation

`docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/TESTING.md` if a test is added.

## Test results

- Static checks run here: `ui-check.sh` (69 raw colours, 3 raw radii, 0 over baseline); `grep -F` for all new markers (B-102) found in their files.
- `behaviour-check.sh` did not count markers in this environment (its marker regex matched no line in the loop), so its result is **not** shown. The markers were checked with `grep -F` instead.
- Not compiled (no Gradle here). Device tests: not run (see B-102 test steps).

## Status

Approved by the maintainer on 7 Dec 2026 (step 1 of the decided picks). Implemented in the working tree on `claude/redesign`, not committed. Changes: `ListButton` and the mode tabs use the pill radius, `DS.RadiusButton` removed; `PillButton` and `ConfirmPill` get a `danger` outline (the destructive actions keep their confirmation); load-error icon on the home screen. Before this task, `ListButton` already had white focus, `OnAccent` ink and the panel radius.

in-progress
