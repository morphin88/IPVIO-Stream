# T-190 – "Connection lost … retrying" since the latest update (issue #108): regression check, no code change

## Goal
The report (18 Nov 2026) says movies and episodes show "Connection lost … retrying" since the latest update, and that the same titles play in the provider's own app. `T-082` left the diff check open. Done here.

## Facts
- The report came on 18 Nov; the latest release then was **1.4.3** (tag date 16 Nov). 1.4.4 followed on 20 Nov.
- The issue has one comment (ours, 25 Nov, three questions). **The reporter never answered**: no playlist type, no device, no log.

## Diff 1.4.2 → 1.4.3 (`git diff V1.4.2 v1.4.3`, 59 files)
- `app/build.gradle.kts`: only `versionCode` and `versionName`. No R8, dependency or network setting changed. (The open guess "R8 build of 1.4.3" in `T-027` is **not supported**: R8 settings are not in this diff.)
- No change in `TlsFallback`, `XtreamApi`, the OkHttp client, `IptvLoadErrorPolicy` or the retry rules.
- `PlayerScreen.kt`: 27 lines, all about the picture format (aspect ratio, crop, stretch). No network or retry code.
- New in 1.4.3: `LiveSync` (Google Drive sync, own requests to Google, not to the provider), remote and search changes, update verification, favourites reorder. None of them opens a stream connection.
- Conclusion: **no code change between 1.4.2 and 1.4.3 explains a playback regression.** The "regression" is not confirmed by the code. A provider-side change or a connection limit (two devices on one login) is as likely.

## Diff 1.4.3 → 1.4.4 (after the report, so not its cause)
`TlsFallback` (consent before an http fallback, #69) and `XtreamApi` changed, plus new `TlsConsentDialog`. Relevant for later reports from 1.4.4 on, not for this one.

## Link to #104
The newest #104 report shows the player's message "Connection lost – retrying (3/3)" followed by "The provider refuses playback (405)". So that message is the player's generic wrapper for any HTTP error, including permanent ones (405, 403, 404) that a retry cannot fix. #108 may be the same wrapper around a real drop, or around an HTTP status; without the report line (`Playback: … (HTTP n)` in Settings > Diagnostics) it cannot be told. Follow-up in T-189 (the placeholder guard) already removes one source of the 405.

## Possible improvement (not done, player core, needs approval)
Do not retry permanent HTTP errors (403, 404, 405, 410): show the message at once instead of waiting for "3/3". Needs a look at `PlayerScreen.onPlayerError` and `IptvLoadErrorPolicy` first; **unverified** how they treat these codes today.

## Next step (needs the maintainer)
Post the questions again to the reporter (draft, not posted): "Which version are you on now? Please update to the latest version, play a movie that fails and paste the report from Settings > Diagnostics (it shows the error code, for example HTTP 5xx or a timeout). Does it happen at the start or after some minutes, and on every movie?" If nothing comes back, close the issue as "cannot reproduce, no data" (maintainer's decision).

## Documentation
`CHANGELOG.md` (one internal line), this file.

## Test results
None: no code changed.

## Status
analysed, no code change. #108 stays open until the reporter answers or the maintainer closes it.
