# T-678 TV guides compressed with XZ (issue #346)

- Goal: a TV guide address that delivers an XZ file loads like gzip and plain XML.
- Approval: the new dependency `org.tukaani:xz:1.13` (0BSD) is approved by the maintainer.
- Affected files: `EpgStreamLogic.kt` (new), `Epg.kt`, `app/build.gradle.kts`; `EpgStreamLogicTest.kt`; docs.
- Acceptance criteria: B-1040.
- Choice made (open to change): the decoder may take a third of the heap, at least 10 MiB and at most 68 MiB. A file that needs more is refused before the memory is taken and noted in Diagnostics.
- Risks: a guide packed with `xz -9` needs 64 MiB and is refused on weak devices. The release build (R8) with the new library has not been run.
- Documentation: `CHANGELOG.md`, `THIRD_PARTY_NOTICES.md`, `ARCHITECTURE.md`, `TESTING.md` T600, `WEBSITE.md`, B-1040.
- Test results: `EpgStreamLogicTest` (8 tests) in CI. **Not device tested.**
- Status: implemented, pull request into `dev`.
