# T-197 – Brazilian Portuguese in the subtitle search (issue #208): OpenSubtitles part checked, not changed

## State
- **SubDL part: done and merged into `dev`** (PR #288, merge `88947fe`; T-182): `pt` asks for `PT,BR_PT`. The maintainer account has commented on the issue (10 Dec 2026) and asked the reporter to test; not device tested, not in a release.
- **OpenSubtitles part: open, unverified.** `osSearchUrl` sends `languages=pt`; answers with `pt-br` already rank as `pt` (`rank` compares the first two letters; the hit language is read as `lowercase().take(5)`).

## What a web search found (10 Dec 2026; third-party sources, no official page named the codes)
- A user thread on the Emby forum reports that `languages=pt-br` returns Brazilian results from the OpenSubtitles API, and that Portugal Portuguese needed `pt-PT` rather than plain `pt`.
- A Cloudstream fork maps `pt` to `pt-PT` for OpenSubtitles, with a remark that some languages do not use the usual country codes.
- Some guides describe the parameter as comma-separated codes of ISO 639-2B (three letters); others show two-letter values. The format is **not confirmed**.

So plain `pt` probably means Portugal Portuguese only, and `pt-br` is probably needed for Brazil. That is consistent with the issue, but not verified against the API.

## Decision (10 Dec 2026): done with a safe fallback
The maintainer asked for a decision. The test request cannot be made here (no key), so the change is built so that a wrong guess costs nothing: `pt` now asks OpenSubtitles for `pt-br,pt-pt`; if the answer is not 200 **or** has no hits, the app asks again with the plain codes (the old request) and uses that answer. Portuguese search is therefore never worse than before; the cost is one extra request when the regional codes find nothing. `SubSearchLogic.osLanguages` (pure) and tests in `SubSearchLogicTest`; register B-200. SubDL is untouched. The codes stay **unconfirmed** until someone runs one request with a key (the earlier next step); the fallback makes that check non-urgent.

## Why no code change (earlier reasoning, before the fallback)
If the API rejects a code it does not know, the whole search could fail for Portuguese users, a worse result than today. The change (`pt` → `pt-pt,pt-br`) is a one-line mapping like `sdLanguages`, but it needs one live request with the maintainer's key to confirm that both codes are accepted (`languages=pt-pt,pt-br`, then the hit `language` values).

## Next step (needs the maintainer)
Run one OpenSubtitles search with `languages=pt-pt,pt-br` (any film with Brazilian subtitles) and look at the status and the `language` fields. If both are accepted, the mapping goes into `SubSearchLogic` with a JVM test next to `sdLanguages`. If not, keep `pt` and say so on the issue.

## Documentation
`CHANGELOG.md` (one internal line), this file.

## Status
implemented with fallback (OpenSubtitles), not compiled, not device tested. #208 stays open until the reporter confirms.
