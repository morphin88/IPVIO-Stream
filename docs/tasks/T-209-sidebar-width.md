# T-209 Sidebar width fits the longest entry (issue #283)

- Goal: the expanded sidebar on Android TV is no longer a fixed 250 design px but as wide as its longest label needs.
- Affected files: `app/src/main/java/com/ipvio/stream/SidebarWidthLogic.kt` (new, pure logic), `Sidebar.kt` (measures labels, sets `SidebarPrefs.openW`), `Ui.kt` (`DS.SidebarOpenW` reads it), `app/src/test/java/com/ipvio/stream/SidebarWidthLogicTest.kt` (new), `docs/BEHAVIOUR-REGISTER.md` (B-202), `CHANGELOG.md`.
- Acceptance: JVM test passes in CI; device steps in B-202 pass on Android TV and Fire TV.
- Risks: the width is measured with the German labels from `MENU_LABELS`; translated labels (e.g. Ukrainian, PR #294) may be longer and are not measured yet (**unverified**). The gain may be small, because the longest label in bold is close to the old fixed width. Changes the content margin in "always with text" mode (visible to users, needs maintainer check).
- Test results: JVM test not run here (no Gradle in this environment). Device test: not done.
- Status: implemented, awaiting CI and device test.
