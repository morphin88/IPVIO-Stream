# Final review of the audit, half A (storage, providers, network, phone, updates)

Date: 2026-12-24. Reviewed: `origin/dev...origin/audit/night-2026-12-24` (head `63a19da`), only `app/src/main`, without screens and
player. The reviewer did not write the code.

## Result

No confirmed finding. No code was changed, nothing was reverted.

## Files read (diff of each, more where needed)

- Storage: PlaylistStore, LoadLockLogic, StoredFileLogic, ShownListLogic, StoreWorkLogic, StorageClearLogic, ImportFiles,
  PlaylistFormLogic, PlaylistListLogic, PlaylistNumberLogic, PlaylistEditDialog, ContentChoiceStore, ContentChoiceLogic, Store,
  SublistStore, Profiles, ProfileFilesLogic, PrivateCats, StartedTitlesLogic, IgnoredGroups, Parental, AreaSource, SectionChoiceLogic.
- Providers: StalkerApi, StalkerKeepLogic, PortalRetryLogic, StalkerLink, StalkerFind, StalkerMore, StalkerLogic, StalkerStreamLogic,
  HostFailover, XtreamApi, XtreamLogic, XtreamFirstLogic, ProviderCallLogic, ProviderInfo, SeriesIndexLogic, ProviderUaLogic,
  PlayerUaHttp, LazySeries, LazyCacheLogic, SeriesMod, SeriesModLogic, Models (M3U parser).
- Guide, downloads, recorder, live buffer: Epg, EpgFull, EpgFullLogic, EpgMergeLogic, EpgCacheLogic, EpgOverrideLogic, OneRunLogic,
  ProgAskLogic, Catchup, ArchiveLogic, ArchivePage, DownloadStore, DownloadKeepLogic, DoneListMemo, Recorder, RecordLogic, LiveTap,
  LiveTapLogic, TapLogic, LiveTimeshift, LiveSeekLogic.
- Backup and sync: Backup, BackupUi, BackupCheckLogic, RestoreRunLogic, LiveSync, LiveSyncLogic, LiveMergeLogic, DriveSync, DriveUi,
  DriveUploadLogic.
- Catalog and metadata: Catalog, CatalogIndex, CatalogIndexFileLogic, CatalogIndexReadLogic, CatalogWriter, DamagedDbLogic,
  KeysRebuildLogic, EpisodeSpillDb, Meta, OmdbLogic, Credits, CategoryOrderLogic, ListImport, ListImportApply, MdbListLists,
  MdbListQueueLogic.
- Trakt, home, phone: TraktAuth, TraktSync, TraktSignIn, TraktSignInLogic, HomeDb, PhoneEdit, PhoneImport, PhoneServerLogic,
  RemoteHub, RemoteLogic, RemoteMore, RemoteStartLogic.
- Network, updates, rest: AppDns, DnsQueryLogic, TlsFallback, CallLogic, AppVpn, VpnSettings, AppUpdate, Updater, Config, General,
  LangFilter, LangVersions, LangSwitchLogic, LangMergeLogic, I18nCore, Mem, MemoryKeepLogic, OldListLogic, BackgroundRest,
  WatchNext, WatchNextLogic, NewEpisodes, NewEpisodeLogic, PlaylistExpiry, ExpiryMarkLogic, ReminderAlarmLogic, StartupLogic,
  Keys, MenuKeyLogic, PlaybackSummary and the remaining small `*Logic` files.

## Checked in particular, holds

- Stored names, keys and formats: unchanged in what was read. The backup type check covers every key that is not text.
- Deletes: profile data, live sync logs, series date files, the storage page and the update file delete only what belongs to them.
- Damaged cover index (`_slim.idx`): a bad line is skipped; only a real read error stops the rewrite, so a damaged file does not
  block saving for good.
- New waits (language change, MDBList queue, restore and restart) end or can be cancelled.

## Minor notes (no change made)

- Portal: when the channel request fails, the stored channels are kept and there are no movies or series, the load still reports that
  the portal delivered no channels. The stored list stays; the outcome is as before the change.
- Portal: a category that is lost on a later page can be listed twice among the categories to read later. No visible effect.

## Checks

- `./gradlew testDebugUnitTest` on `63a19da`: 4489 tests, 0 failures, 0 errors, 2 skipped.
- `assembleDebug` and the check scripts were not run here, because no code changed.

## What cannot be judged without a device

- Replacing files during a power cut or a killed process (playlist, guide, backup restore, downloads, recordings).
- Behaviour with real providers: Stalker portals (number of requests, blocked logins), Xtream fallback to `get.php`, DNS without IPv6.
- Low-memory behaviour and the memory savings.
- Profile switch and restore restart, Android TV home row, notifications, update install, VPN, phone pages in a real browser.
- Lock and timing problems that show only under load. They were judged by reading the code.
