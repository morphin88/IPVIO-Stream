# T-192 – Google Play Protect blocks the APK on Xiaomi boxes (issue #129)

## Goal
Check what in the repository can be a reason, what can be done, and record it. Docs only. Not an app bug as far as known.

## The report (1 comment from the reporter, our reply of 25 Nov; no answer since)
Official 1.4.4 APK (versionCode 10) via ADB on a Xiaomi Mi Box 3 (Android TV 9) and a Mi Box S: "Google Play Protect: harmful app blocked"; dismissing it gives `INSTALL_FAILED_VERIFICATION_FAILURE`. No reason is shown. The file hash matched the release.

## Facts from the repository (checked)
- **Signing certificate is the public Android debug certificate** ("CN=Android Debug", SHA-256 `e447a64b…b560`): `docs/RELEASE.md`, "Signature check before every release". The maintainer decided on 1 Dec 2026 to keep this key, because a new key would stop updates for every installed app. A public, well-known certificate shared by every debug build is a typical weak signal for a reputation system. That it is the trigger here is **unverified**.
- Manifest permissions that reputation systems treat with care: `REQUEST_INSTALL_PACKAGES` (the in-app updater), `SYSTEM_ALERT_WINDOW`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`, `FOREGROUND_SERVICE_DATA_SYNC`. Each has a purpose in the app; which one counts is **unknown**.
- A new, rarely installed package outside the Play Store has no reputation; ADB installs on Android TV 9 run the verification again.
- The release workflow builds and signs unchanged (README "Verify the APK", provenance since T-184); the file is not modified after signing.

## What can be done
1. **Appeal** (maintainer only, needs the project's Google account): Google's Play Protect appeal for a developer, with the package name and the certificate digest. Result and time are not in our hands.
2. **A real release key** would fix a debug-key signal, but breaks updates for all installed users (no signature match). Only with a migration plan; **not proposed** (CLAUDE.md section 6).
3. **User help**: FAQ entry added (below). No claim that the app is flagged wrongly, no advice to switch protection off in general.
4. Permissions: `SYSTEM_ALERT_WINDOW` and `SCHEDULE_EXACT_ALARM` are the ones a reviewer asks about first; whether the app still needs them is **not checked** here and would be a separate task (removing a feature or permission needs approval).

## Changes
- `docs/FAQ.md`: entry "Google Play Protect says \"harmful app blocked\"" under Installing and updating. Points to the "Verify the APK" digest of the README.
- `CHANGELOG.md`: one internal line.

## Next step (needs the maintainer)
Answer to post (draft, not posted): "Thank you again. We found no cause in the app. One fact we can name: the release is signed with a long-standing key that is the standard Android debug certificate, which we cannot change without breaking updates for everyone. Please verify the file with the digest in the README section 'Verify the APK' before installing. We are looking at an appeal with Google. If you can, tell us whether 'Install anyway' is offered under 'More details', and whether the same happens with the newest version." Then decide on the appeal.

## Test results
None: documentation only.

## Status
analysed, FAQ added, no code change. #129 stays open (appeal and reporter answer pending).

## Decision (10 Dec 2026)
No appeal to Google for now: the maintainer decided there is nothing to do at the moment. The FAQ entry stays as the help for users. The key stays unchanged (a new key would stop updates for everyone). Revisit when a Play Protect report comes in again with more detail (for example a newer version, or whether "Install anyway" is offered), or when a key change is planned for another reason.
