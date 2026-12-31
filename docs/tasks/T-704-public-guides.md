# T-704 Fill gaps in the TV guide from free public guides (issue #618)

## Goal

Channels without programme data get it without the user looking for a guide address.

## Decisions

- One source: epgshare01.online. Its folder lists `epg_ripper_<CC><n>.xml.gz`, so the country list is read from there and no address is guessed. epg.pw and iptv-epg.org are not used: no file pattern could be verified.
- Off until a country is chosen; at most 3 countries (memory).
- Public files are read last and add only to guide IDs that neither the provider's nor the own guide filled. The provider's short guide goes before a public one.
- Requests without the provider's identification and backup servers.

## Terms (checked 2026-12-29)

**Not verified.** Web search found no terms of use or licence for epgshare01 (nor for epg.pw and iptv-epg.org). The guide data may come from third parties. The maintainer should decide whether to keep the source; removing it means deleting `PublicGuides*` and its setting.

## Affected files

`PublicGuideLogic.kt`, `PublicGuides.kt`, `DictT704.kt` (new); `Epg.kt`, `EpgFull.kt`, `LiveSettingsUi.kt`, `SettingsHub.kt`, `SettingsReset.kt`, `Lang.kt`.
New keys in `ipvio_epg`: `public_countries`, `public_urls`. New cache file `xmltv_public.txt`.

## Acceptance criteria

B-1114.

## Risks

Large files on weak devices; the source may disappear or change its listing; wrong matches by name.

## Documentation

CHANGELOG, PRIVACY.md, SETTINGS.md, BEHAVIOUR-REGISTER B-1114, TESTING T704, WEBSITE.md.

## Test results

`PublicGuideLogicTest` locally. Rest in CI. The source was never contacted. Not device tested.

## Status

Implemented; see the pull request.
