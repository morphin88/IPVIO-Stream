# T-318b - Calm Home: slideshow without endless animation

**Status:** done in code (16 Dec 2026), **not device tested**; commit `2ed93e3`, CI `build.yml` run 49890917192 green. Chain 3 row 2; plan: `docs/tasks/T-318-fast-smooth-start.md` (section T-318b) and `docs/tasks/CHAIN-fast-start.md`. Visible change, approved by the maintainer (16 Dec 2026).

## Goal
Home stops redrawing without end: no filling bar, no 1.1 s cross-fade every 9 s, and the slideshow only runs when someone can see it change (right after the start and while keys are used). Idle frames of Home drop, so start jobs and key presses are not slowed.

## Files
- `HeroSlideLogic.kt` (new): `running` (start 20 s after U1, stop 2 min after last key or start), `due`, `fadeMs`.
- `HomeScreen.kt`: `Hero` uses the rules; the bar is replaced by plain dots; picture fade `fadeMs`, text without own fade; U1 effect stores `StartGate.homeShownAtMs`.
- `StartupLogic.kt`: `StartGate.homeShownAtMs` (memory only).
- `Calm.kt`: `Calm.lastKeyUptime()`.
- `HeroSlideLogicTest.kt` (new, 7 tests). Register B-329, B-321 updated (bar text and two markers removed), TESTING T156, CHANGELOG.

## Decisions (with reasons)
1. **Dots without fill on every device** (as planned): the current picture is a longer solid pill (`AccentMark`), the others small dots. No animation at all, so nothing asks for frames.
2. **Cut below memory tier 2 and with "Motion: off"; 300 ms fade on tier 2** (`FADE_MS`, the plan's upper limit). The text changes with the picture (`tween(0)`), no own fade.
3. **Timer by polling a clock once per second** (`TICK_MS`, a coroutine delay, draws no frame) instead of one long delay. Reason: stop and restart depend on key presses, which can happen at any time; one cheap wake-up per second is simpler and safer than cancelling a long delay. It recomposes nothing unless the picture changes.
4. **Stop base = later of last key and the slideshow's own start** (U1 + 20 s). A key pressed before the start does not shorten the first 2 minutes. After a stop, a key runs it again and the slide timer starts fresh (no change right at the key press).
5. **`hero_sec` unchanged** (key, stored value, 0 = off, options). `Billboard.active` still blocks a change as before.
6. **`LoopAnimLogic.barStepped` / `barFill` stay** (pure, tested, unused for the bar now) to keep the change small; they can go in a cleanup. Not removed here (one task, one problem).
7. U1 time is memory only (`StartGate.homeShownAtMs`); no stored key, no format change.

## Acceptance
- No bar, no endless animation on Home; behaviour as in B-329.
- JVM test `HeroSlideLogicTest` 7/7. behaviour-check 0 missing.

## Risks
- Visible: no fill bar, cut instead of fade on weak devices, slideshow idle after 2 minutes. Approved.
- The slideshow does not run in the first 20 s after U1 (the first picture stays).

## Test results
- JVM (kotlinc 2.0.21 via the compiler jar of Gradle's lib folder + JUnit 4.13.2, not Gradle): `HeroSlideLogicTest` 7/7.
- behaviour-check 961 markers 0 missing; english-check and protected-check against HEAD clean; ui-check 0 over baseline.
- Not run: Gradle build (CI), device. Device steps: B-329 and the idle check of the bench script (60 s after the start, and 3 minutes later; target at most 20 frames per minute in the first 2 minutes, at most 2 afterwards).
