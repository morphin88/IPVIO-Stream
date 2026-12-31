# T-674 Frozen picture and connection limit (issue #555, points 2 and 3)

- Goal: restart a video whose picture stands while the sound goes on (software decoder on repeat); treat HTTP 407, 429, 458 and 509 as a possible connection limit, wait longer and tell the viewer. Points 1, 4, 5 and 6 of the issue are not part of this task.
- Approval: player change approved by the maintainer on 2026-12-28.
- Affected files: `FrozenPictureLogic.kt`, `VideoDecoderSwitch.kt`, `DictT674.kt` (new); `PlayerScreen.kt`, `PlayerBuild.kt`, `PlayerHandover.kt`, `LiveRecoverLogic.kt`, `LiveTap.kt`, `LiveTapLogic.kt`, `LiveTimeshift.kt`, `PlayerLogic.kt`, `PlaybackLogic.kt`, `Lang.kt`; tests; docs.
- Acceptance criteria: B-1020.
- Choices made (open for the maintainer): pauses 5/10/15/20 s for the new codes, 401/403 unchanged; 8 s until a picture counts as frozen; at most 3 restarts per title; a picture that never moved is not treated; tunneled playback and the second picture are not watched.
- Risks: a false detection restarts a healthy stream (limited to 3); a software decoder may stutter with HD or 4K on weak boxes; with a portal or the live buffer a restart goes to the live picture.
- Test results: `FrozenPictureLogicTest`, `LiveRecoverLogicTest` (one test that needs Android classes left out), `LiveTapLogicTest`, `DictT674Test`: 33 passed, compiled locally with kotlinc. Gradle build and full tests: CI. **Not device tested.** Translations not checked by native speakers.
- Fixed after review (2026-12-28): after a software-decoder restart, the change to the next episode stopped the episode just opened and left the loading circle. The decoder is now released before the episode opens (`leaveSoftwareDecoder`, `VideoDecoderSwitchTest`).
- Status: implemented, pull request into `dev`.
