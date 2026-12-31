# T-667 Harden phone pairing

- Goal: port the hardening of pull request #381 (by @kodiii, commits by Codzign) to the current `dev`: a longer code and no actions triggered by other web pages.
- Affected files: `PhoneImport.kt`, `PhoneGateLogic.kt`, `PhoneContentPage.kt`, `PhoneEditLogic.kt`, `RemoteLogic.kt`, `PhoneImportTest.kt`, docs.
- Changed against #381: the connection limit exists already (T-591) and was left out; the code is made by `PhoneGate` (T-655), so no renewal at server start is needed; "same-site" requests stay allowed, because the waiting page moves to `/choose` on another port (T-648).
- Acceptance criteria: B-994. All routes stay as they are.
- Risks: a browser or proxy that sends an unexpected "Origin" would be refused. The pages still use plain HTTP, so the code can be read on the network. DNS rebinding is not covered.
- Documentation: `CHANGELOG.md`, `README.md`, `PHONE.md`, `SECURITY.md`, `TESTING.md` T545, `WEBSITE.md`, B-994.
- Test results: see the pull request (CI). **Not device tested.**
- Status: done, approved by the maintainer on 2026-12-28.
