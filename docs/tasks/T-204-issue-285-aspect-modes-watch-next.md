# T-204 – Two requests: aspect modes and "Continue watching" on the Android TV home screen (issue #285)

## Decisions (maintainer asked for decisions, 10 Dec 2026)

### Part 2, aspect modes "16:9" and "Original size": implemented now
Small, no new dependency, no stored format change: the names are one list (`General.ASPECT_NAMES`) and the saved value is the position, so the two new entries go at the end (as the reporter proposed) and keep saved choices valid.
- `General.kt`: two names at the end. `AspectLogic.kt`: `box169`, `original` (pure). `PlayerScreen.kt`: the two modes in the layout `when` next to 4:3, the pixel size of the video from `onVideoSizeChanged`, resize mode FILL for the two (like 4:3). The player file is protected: the change is additive, no retry, buffering or live code touched.
- Tests in `AspectLogicTest` (2), register B-197, CHANGELOG.

### Part 1, "Continue watching" in Watch Next: accept the offered pull request, not done here
Reasons for not building it in this pass: it adds the dependency `androidx.tvprovider`, manifest entries and a permission for the TV provider, and publishes titles to a device-wide row that everyone in the room sees (CLAUDE.md section 6: dependency and a visible effect on users). The reporter has offered a pull request and says the code reads the same data as the in-app row.
Conditions to give with the acceptance (draft reply, **not posted**):
1. Branch from `dev`, one topic per pull request, no version bump or release notes (as on #255).
2. Off by default; a switch in Settings; with profiles on, only the active profile publishes.
3. No new storage: same data as the in-app Continue watching row; entries removed when finished or removed from the row.
4. Device steps in the pull request (Android TV 9 to 14, and what the Fire TV launcher does: **unverified**, Fire TV does not use Watch Next).
5. A behaviour register entry and tests for the pure parts (progress and position rules).
The maintainer approves the new dependency when the pull request arrives.

## Not changed
`AspectLogic.box` for modes 0 to 2, the guide picture (always Fit), the live preview, saved settings.

## Texts not translated yet
"Originalgröße" ("16:9" needs no translation).

## Risks
- "16:9" on a 16:9 screen is the same as Stretch (the reporter says so); it differs on other panel shapes.
- Not compiled or device tested; layout only, no JVM test of Compose.

## Status
part 2 implemented, not compiled, not device tested; part 1: decision recorded, waits for the reporter's pull request.
