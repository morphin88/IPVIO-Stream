# T-325: Smaller subtitle names in the search list (issue #223)

- **Goal:** the subtitle names in the search results are drawn smaller so more results fit; the download counts stay (done earlier on dev).
- **Affected files:** `app/src/main/java/com/ipvio/stream/PlayerControls.kt` (`PPanelRow` gets optional `nameSize`, default 17 sp = old value), `app/src/main/java/com/ipvio/stream/SubSearchUi.kt` (passes 15 sp), `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-380), `docs/TESTING.md` (T201), this file, `docs/tasks/WORK_STATE.md`.
- **Acceptance:** search results show smaller names; other `PPanelRow` users unchanged (default 17 sp); the download count, the order and the focus behaviour unchanged.
- **Risks:** 15 sp was chosen by me; the issue gives no size. A long name may cut off earlier at the row width. `PPanelRow` is shared by 32 call sites, which is why the size is a parameter with the old default.
- **Documentation:** CHANGELOG, B-380, T201.
- **Checks:** behaviour-check marker check (see report); no Gradle, no device.
- **Status:** implemented on branch `claude/fervent-johnson-v6g8sj`, not device tested, not merged.
