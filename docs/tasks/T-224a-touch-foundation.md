# T-224a – Touch foundation: 48 real dp targets and long press (audit G1, G3)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 13).
Depends on: nothing. Needed by: T-224c to T-224l (they use the helpers below).

## Goal

1. **G1:** every shared control is at least 48 *real* dp on tablet and phone. `App()` scales the density by `ThemeMath.uiFactor`
   (phone in landscape 0.72), so the old 48 dp minimum was about 35 real dp.
2. **G3:** a long press by touch does what the long OK / Menu key does on TV, at every `favKeys` / `menuKeys` place in
   `Components.kt`, `HomeParts.kt`, `HomeScreen.kt`.
3. TV and Fire TV unchanged.

## API (also in `docs/DESIGN.md` 4.8)

| Helper | File | What |
|---|---|---|
| `SizeClassLogic.touchMinAppDp(c, uiFactor): Int` | `SizeClassLogic.kt` | pure: `ceil(48 / uiFactor)` on touch, 0 on TV |
| `LocalUiFactor` | `Ui.kt`, provided in `App()` | the density factor |
| `isTouch()`, `touchMin()`, `touchHeight(h)`, `Modifier.touchTarget()` | `Ui.kt` | Compose access; TV value on TV |
| `Modifier.tapOrHold(onLong, onClick)` | `Keys.kt` | `combinedClickable` on touch, `clickable` on TV or with `onLong = null` |
| `LocalViewConfiguration.minimumTouchTargetSize` | `MainActivity.kt` (`App()`) | 48 real dp on touch (**unverified**) |

## Changed files

- `SizeClassLogic.kt`: `touchMinAppDp`. Test: `SizeClassLogicTest` (4 new cases).
- `Ui.kt`: `LocalUiFactor`, `isTouch`, `touchMin`, `touchHeight`, `touchTarget`; `FocusButton`, `ListButton` use them; KDoc of `DS.TouchMin`.
- `MainActivity.kt`: `App()` provides `LocalUiFactor` and, on touch, a `ViewConfiguration` with the touch target size.
- `Keys.kt`: `tapOrHold`.
- `Components.kt`: `PillButton` (`touchTarget`), `SmallPill` (touch minimum also when `compact`), `LiveCard` (`tapOrHold`).
- `HomeParts.kt`: `HeroButton`, `DetailPill` (`touchHeight`); `ChannelCard`, `PosterTile`, `LandscapeCard`, `ChannelDetailCard` (`tapOrHold`).
- `HomeScreen.kt`: "Continue watching" `WideCard` gets `onLong` (remove), same action as the long OK.
- `Dropdown.kt`: `FilterPill`, `FilterTile`, `ActiveChip`, `OptionRow`, `StepButton`.
- `TopTab.kt`: `TopTab`.
- `Header.kt`: header row height on touch, `SearchPill`, `NavTab`, `RoundHeaderButton`, `TextHeaderButton`, `ChoiceChip`.
- `Sidebar.kt`: `SideItem`, `PhoneSearchItem`.
- Docs: `DESIGN.md` 4.8, `BEHAVIOUR-REGISTER.md` B-227, `TESTING.md` T51, `CHANGELOG.md`, audit section 13 (B number).

Not changed (their subtasks): `LiveTab` (e), `CategoriesScreen` (f), `DetailScreen` (g), `PlayerControls` / `PlayerLive` (h),
`SearchScreen` (i). They should use `tapOrHold` and `touchHeight` / `touchTarget` instead of their own variants.

## Acceptance criteria

- On a phone in landscape every control listed above is at least 48 real dp high (about 67 app dp).
- Long press on Home channel cards, Live cards and channel detail cards toggles the favourite; in a favourites row it opens the
  move menu; on "Continue watching" it removes the title. A short tap opens as before.
- On TV: same sizes, long OK and Menu as before (`touchMin()` is 0, `tapOrHold` is `clickable`).

## Risks

- Taller controls on a phone: header row and sidebar grow. The sidebar has no scroll yet (audit H2), so on a phone it overflows
  sooner until T-224d adds the scroll. Header tabs may need the scroll from T-224d too.
- Fixed-height parents can clip a control that now asks for more height; device check of Movies filters, header, settings.
- `minimumTouchTargetSize` widens the hit area of every pointer-input element on touch; neighbouring small targets resolve to the
  nearest one. Unverified.
- `combinedClickable` on touch has a long-press delay of the system default (about 400 ms); a short tap is unchanged.

## Test results

- `SizeClassLogicTest` 9/9 run here with kotlinc 2.0.21 (Gradle-bundled compiler) and JUnit 4.13.2.
- `behaviour-check.sh`: see report; `ui-check.sh`: 0 over baseline; `english-check.sh`: no German in added lines;
  `protected-check.sh`: no change.
- Not run: Gradle build, Android compile of the Compose files, device tests (B-227, and B-131, B-120, B-123 on a phone).

## Device test steps (maintainer)

See B-227 in `docs/BEHAVIOUR-REGISTER.md`. Also: B-131 (small pills in Settings are taller on a phone, unchanged on TV; player
guide pills unchanged on TV), B-120 (Settings chips easy to hit on a phone), B-123 (Browse filter pills do not overlap the next row).

## Status

Implemented, not compiled with Gradle, not device tested.
