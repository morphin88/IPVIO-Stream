#!/usr/bin/env python3
"""Which Kotlin file belongs to which audit stage (skill app-audit). Read only, changes nothing.

Usage (from the repository root):
  python3 .claude/skills/app-audit/stage-files.py             overview: files and size per stage, problems
  python3 .claude/skills/app-audit/stage-files.py 4           the files of stage 4 with their size, largest first
  python3 .claude/skills/app-audit/stage-files.py 4 --since <commit>   only those changed since that commit
  python3 .claude/skills/app-audit/stage-files.py wording     every German key with its English text (wording stage)

A file goes to the first stage below with a matching pattern (fnmatch on the name without ".kt"), so the order of
STAGES matters. Exit 1 when a file has no stage, a pattern matches nothing, or a stage is larger than MAX_KB:
then correct STAGES before the audit goes on.
"""
import fnmatch
import importlib.util
import subprocess
import sys
sys.dont_write_bytecode = True  # wording() imports a script of the repository
from pathlib import Path

SRC = Path("app/src/main/java/com/ipvio/stream")
MAX_KB = 380  # about 125,000 tokens: leaves room for callers, docs and the findings in one chat

# Not read in a code stage. Dict* belongs to the wording stage; the others are drawing data without logic.
NOT_CODE = "Dict* AppIcons PlayerIcons FilterIcons"

# Order = first match wins. The order in which stages are worked on is in SKILL.md.
STAGES = {
    "1": ("Start, profiles, app shell", "MainActivity Profiles Start* LateInitLogic LoadingOverlay LoadingWaitLogic Mem "
          "MigrationLogic Calm CalmLogic BgWork* BackgroundReleaseLogic Crash* ExitInfo* Diag* DevicePerf* GcGateLogic "
          "FrameStatsLogic StallPerf* ScreenTiming ScreenAwake AwakeLogic KeepAwakeDefaultLogic AutoStart* AutoLogLogic "
          "AutoTest* TestBuildLogic SpeedLog* WhatsNew SystemBarsLogic DemoMode ProfileFilesLogic RootEffectLogic BackgroundRest AwakeReportLogic"),
    "2": ("Playlist store and refresh", "PlaylistStore PlaylistCacheIO PlaylistRefresh* PlaylistMode* PlaylistLogic "
          "PlaylistDiag PlaylistCountLogic PlaylistListLogic CacheStartLogic Refresh* ReloadStatusLogic LoadLogic "
          "LoadProfile* LoadReportLogic LoadLockLogic StoredFileLogic OneRunLogic LoadKeys* ListSignatureLogic ListWorkLogic LazyKeysLogic RootListLogic ShownListLogic OldListLogic PlaylistNumberLogic SectionChoiceLogic StoreWorkLogic"),
    "3": ("Stored data, backup, sync, accounts", "Store General Config Secrets* Backup* Drive* LiveSync* SyncLogic Trakt* "
          "Parental* ApiKeyLogic HiddenCats Private* RestoreRunLogic"),
    "4": ("Sources and network: Xtream, Stalker, TLS, DNS", "Xtream* Stalker* HostFailover Net PlayerNet NetSettings AppDns "
          "DnsLogic DnsQueryLogic Tls* Provider* PlaylistExpiry* PlaylistUaLogic DeviceUaLogic SeriesMod* LazySeries Sublist* "
          "SectionSourceLogic Stream* LiveUrlLogic HlsLogic CallLogic SeriesIndexLogic"),
    "5": ("Parser, database, search index", "Models LinePump ParseFastLogic Catalog* BrowseDb BrowseDbLogic HomeDb* "
          "EpisodeSpill* KeysRebuildLogic SlimIndexLogic M3u* GroupIndexLogic ChannelIndexLogic IdAlias* KeptTitles DamagedDbLogic ShowTitleKeysLogic"),
    "6": ("Player core and streams", "PlayerScreen PlayerScreenTypes PlayerBuild PlayerHandover* PlayerRecoveryLogic "
          "PlayerStream PlayerSync PlayerTech PlayerTuningLogic PlayerUa* PlayerViewSetup PlayerLogic PortalRetryLogic LiveTap LiveTimeshift "
          "LiveCopy* LiveRecoverLogic StallReconnectLogic SoftAudio Audio* SoundModeLogic BufferTuneLogic VodBufferLogic "
          "OnDemandLoadControl TsSplice* CuelessMkvExtractor MkvSeekLogic NonIdrHls* FrameRate* DisplayRate TunnelingLogic "
          "MediaProbe* ChannelOpenPerf* PlayedAddressLogic"),
    "7": ("Player screens, recording, subtitles", "Player* DualView SecondStreamLogic Multi* Recorder Playback* Tap* AspectLogic EpisodeNavLogic "
          "Sub* PlayLangLogic RecordLogic"),
    "8": ("Live TV, EPG, guide, catch-up", "Live* Channel* HeldKeyLogic Group* IgnoredGroups Preview* SectionPlaylistUi "
          "Fav* ViewLive Epg* Guide* Catchup* Archive* ProgSearchLogic ProgAskLogic"),
    "9": ("Home and billboard", "Home* Billboard* HeroBaked HeroSlideLogic LightBackdrop* Trending* TopRatedLogic "
          "BecauseLogic WatchNext* RecentSortLogic BlockOrderLogic HubHide TopTab"),
    "10": ("Movies, series, categories, language versions", "Browse* Categor* Cat[A-Z]* Vod[!D]* Filter* CollectionRules "
           "Variants CountryTagLogic Lang[A-Z]* SeasonMergeLogic GenreLogic ClassifierLogic Title* SeriesKeyLogic"),
    "11": ("Detail page, metadata, trailer", "Detail* Meta* Credits* CastUi PersonFilmoLogic Trailer* PageTrailer MatchLogic "
           "MdbList* AgeRatingLogic EpisodeLogic NewEpisode* MovieSourcesLogic SeriesLookupLogic TranslationPickLogic "
           "UpcomingLogic ManualWatchedLogic OmdbLogic"),
    "12": ("Search, Discover, smart categories, hubs", "Search* Voice* Discover* SmartCat* AnimeHubLogic KidsHubLogic HubMoviesLogic"),
    "13": ("Sidebar, header, focus, shared UI", "Sidebar* Header* MenuLogic Nav Key* PhoneKeyboardLogic ColourKeyLogic LongOkLogic "
           "Focus* Ui Components Visuals AppWindow AppToast* Dropdown FieldLogic PopupLogic SwitchLogic ScreenCacheLogic "
           "SizeClassLogic Touch* RestTouchLogic FirstStartTouchLogic LoopAnimLogic TextGrow* ClockLayoutLogic CardSizeLogic "
           "DesignK Brand FitCalibration AreaSource DoneListLogic Lang I18nCore LastValueLogic LazyCacheLogic MenuKeyLogic OptionMenuLogic"),
    "14": ("Settings and appearance studio", "Settings* SettingBox Appearance* Studio* ReadyDesignLogic Look* StyleLogic "
           "ThemeMath QuickPa* MobilePrefs Help* Donate StorageClearLogic"),
    "15": ("Phone remote, updater, VPN", "Remote* Phone* QrCode TransferUi Updat* AppUpdate Round17Logic AppVpn Vpn*"),
    "16": ("Add playlist, import, Simple Mode, downloads", "AddPlaylist* AddFlowLogic PlaylistEditDialog PlaylistManageLogic "
           "ListImport* Import* ContentChoice* Boomer* Download* VodDownloadService PlaylistFormLogic"),
    "17": ("Sports Hub: data and logic", "Sport*Logic SportData SportAlerts SportChannels SportWatch SportPerf SportHubPrefs "
           "SportMine SportSettings SportQuick"),
    "18": ("Sports Hub: screens", "Sport*"),
}


def wording():
    # The rows as the app loads them: the parser of untranslated-check.py, so the block rules live in one place.
    spec = importlib.util.spec_from_file_location("untranslated_check", ".claude/scripts/untranslated-check.py")
    check = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(check)
    for key, english in sorted(check.EXACT.items()):
        print(f"{key!r} -> {english!r}")
    print("Texts with placeholders (English only):")
    for _, _, english, _ in check.PATS:
        print(repr(english))
    return 0


def main():
    args = sys.argv[1:]
    if not SRC.is_dir():
        sys.exit(f"{SRC} not found: run this from the repository root")
    if args == ["wording"]:
        return wording()
    files = {p.stem: p.stat().st_size for p in SRC.rglob("*.kt")}
    skip = NOT_CODE.split()
    code = {n: s for n, s in files.items() if not any(fnmatch.fnmatchcase(n, p) for p in skip)}
    stage_of, used = {}, set()
    for name in code:
        for stage, (_, patterns) in STAGES.items():
            hit = next((p for p in patterns.split() if fnmatch.fnmatchcase(name, p)), None)
            if hit:
                stage_of[name] = stage
                used.add((stage, hit))
                break

    if args and args[0] != "--since":
        stage = args[0]
        if stage not in STAGES:
            sys.exit(f"no code stage {stage}; code stages: {', '.join(STAGES)}")
        names = [n for n in code if stage_of.get(n) == stage]
        if "--since" in args[:-1]:
            base = args[args.index("--since") + 1]
            out = subprocess.run(["git", "diff", "--name-only", base, "--", str(SRC)], capture_output=True, text=True)
            if out.returncode:
                sys.exit(out.stderr.strip())
            changed = {Path(line).stem for line in out.stdout.splitlines()}
            names = [n for n in names if n in changed]
        for n in sorted(names, key=lambda n: -code[n]):
            print(f"{code[n] / 1000:6.1f} KB  {n}.kt")
        print(f"stage {stage} {STAGES[stage][0]}: {len(names)} files, {sum(code[n] for n in names) / 1000:.0f} KB")
        return 0

    bad = 0
    for stage, (title, patterns) in STAGES.items():
        names = [n for n in code if stage_of.get(n) == stage]
        kb = sum(code[n] for n in names) / 1000
        over = kb > MAX_KB
        bad += over
        print(f"{stage:>3}  {len(names):4} files {kb:5.0f} KB  {title}{'  TOO LARGE: split it' if over else ''}")
        for p in patterns.split():
            if (stage, p) not in used:
                bad += 1
                print(f"       pattern without a file: {p} (renamed, deleted, or taken by an earlier stage)")
    rest = sorted(n for n in code if n not in stage_of)
    bad += len(rest)
    for n in rest:
        print(f"     no stage: {n}.kt ({code[n] / 1000:.1f} KB)")
    print(f"{len(files)} Kotlin files, {len(code)} in code stages, {len(files) - len(code)} not code, {bad} problem(s)")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
