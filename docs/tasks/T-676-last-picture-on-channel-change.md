# T-676 Keep the last picture while changing channels

- Goal: GitHub issue #583. The old channel's last picture stays with a small loading circle until the new channel shows its first frame.
- Decisions of the maintainer (2026-12-28): a switch, on by default; at most 8 seconds; on 1 GB devices on with a smaller picture (640x360); with tunneled playback or an unreadable surface the screen is black as before. The player change is approved.
- Affected files: `ZapFrame.kt`, `ZapFrameLogic.kt`, `PlayerScreen.kt`, `Playback.kt`, `SettingsExtra.kt`, `SettingsReset.kt`, `DictT676.kt`, `Lang.kt`, `ZapFrameLogicTest.kt`, docs.
- Acceptance criteria: B-1030.
- Risks: copying the surface and the order of the first-frame event depend on the device. The old channel plays up to 150 ms longer while the picture is copied. One bitmap of about 1 or 2 MB while the player is open; memory not measured. The switch of ten translations was not checked by native speakers.
- Storage: one new key `keep_frame` in `ipvio_playback`; no picture is written to disk.
- Documentation: `CHANGELOG.md`, `PLAYER.md`, `TECH-DEBT.md` row 18, `TESTING.md` T590, `WEBSITE.md`, B-1030.
- Test results: see the pull request. **Not device tested.**
- Status: implemented.
