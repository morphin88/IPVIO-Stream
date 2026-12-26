# Inventar Teil D: Grundlagen und gemeinsame Bausteine

Stand: Branch `redesign`, nur im Code gelesen. Nichts gebaut oder auf einem Gerät gesehen; Gradle-Tests nicht ausgeführt.
Pfade ohne Ordner meinen `app/src/main/java/com/ipvio/stream/`. Zählungen sind `grep`-Näherungen (Zeilen bzw. Fundstellen).

## Technik

| Thema | Befund | Beleg |
|---|---|---|
| UI | Jetpack Compose, nur `ui` und `foundation`. Kein material3, kein Compose for TV, keine XML-Layouts | `app/build.gradle.kts` (dependencies) |
| Versionen | AGP 9.4.1, Kotlin 2.5.0, Gradle 9.9.4, Compose BOM 2026.12.00, activity-compose 1.13.0, Media3 1.11.1, Coil 2.7.0, OkHttp 4.12.0, WorkManager 2.10.0 | `gradle/libs.versions.toml`, `app/build.gradle.kts` |
| SDK | minSdk 24, targetSdk 37, compileSdk 37.1, Java 11 | `app/build.gradle.kts` (android) |
| Build-Typen | `debug` (Suffix `.test`), `release` (R8), `bench` | `app/build.gradle.kts` |
| Android-Views | Nur für Video und Trailer: `PlayerView`, `SurfaceView`, `TextureView`, `WebView` über `AndroidView` | `PlayerScreen.kt:1348`, `LivePreview.kt:161-169`, `DualView.kt:120`, `BillboardSurface.kt:39`, `TrailerDialog.kt:101` |
| Architektur | **Keine ViewModels** (kein Treffer für `ViewModel`). Zustand liegt in Singletons mit Compose-State (`PlaylistStore.kt:59`, `Look`, `General`, `WatchStore`, `AppNav`); Logik in `*Logic.kt` ohne Android-Importe | `Look.kt`, `Nav.kt:118` |
| Navigation | Keine Navigations-Bibliothek. Eigene Zustände in `MainActivity.kt`: Stapel `top` (Detail/Person), `browse`, `cats`, `playing`, `tab`, `adding` | `MainActivity.kt:536-548`, Auswahl `MainActivity.kt:1016-1096` |
| Zurück/Fokus | `BackHandler` in vielen Screens; Fokuswege von Hand (`ContentFocus`, `ContentMemory`, `SidebarReturn`, `FocusPark`, `FocusRemove`) | `Nav.kt:15-95`, `FocusPark.kt`, `FocusRemove.kt` |

Folge für den Auftrag („ViewModels teilen"): Es gibt keine. Geteilt werden können die Singletons und `*Logic.kt`. Viel Zustand und Navigationslogik steckt in den großen UI-Dateien (`MainActivity.kt` 1152 Zeilen), Layout und Verhalten sind dort verwoben.

### Manifest (`app/src/main/AndroidManifest.xml`)
- `touchscreen`, `microphone`, `leanback`: alle `required="false"`. Eine Activity mit `LAUNCHER` **und** `LEANBACK_LAUNCHER`.
- Keine `screenOrientation`-Sperre im Manifest. `configChanges` deckt Orientation, Größe, `uiMode`, `density` ab; **ohne** `fontScale`, `locale`, `layoutDirection` (dann wird die Activity neu erzeugt).
- Kein `windowSoftInputMode`, kein `supportsRtl`. `banner=@drawable/banner`, `largeHeap`, Theme `Theme.Material.NoActionBar`.
- Weiteres: `RestartActivity`, FileProvider, 2 Receiver, 2 Services (Namen geschützt).

### Ausrichtung, Systemleisten, Splash
- Zur Laufzeit: Telefon/Tablet standardmäßig `SENSOR_LANDSCAPE`, abschaltbar (dann `UNSPECIFIED`) (`MobilePrefs.kt:35-39`, Schlüssel `ipvio_mobile`).
- Touch-Geräte: Systemleisten ausgeblendet, Zeichnen in den Cutout ab API 28 (`MobilePrefs.kt:45-60`, `SystemBarsLogic.kt`), Padding **nur** um den Cutout (`MainActivity.kt:146-155`). Kein `imePadding` oder sonstige Inset-Behandlung gefunden (Tastatur: unbestätigt am Gerät).
- Kein Splash-Screen im Code (keine Bibliothek, kein eigenes Theme). Ab Android 12 vermutlich der Systemsplash mit Launcher-Icon (unbestätigt). Danach `SkeletonHome` (`HomeScreen.kt:1066`, `:1573`) bzw. `PlaylistLoadingOverlay` mit drehender `BrandMark` (`LoadingOverlay.kt:57-119`).

### Formfaktor und Größenklassen
- `SizeClassLogic.of(isMobile, smallestWidthDp)`: TV, TABLET (ab sw600), PHONE (`SizeClassLogic.kt:19-25`).
- `isMobile` = kein Leanback/Fire-TV-Merkmal **und** Touchscreen (`MobilePrefs.kt:25-30`). Fenstergröße (Multi-Window, Faltgerät) wird nicht berücksichtigt, nur Gerätetyp und kleinste Breite.
- Zugriff: `currentSizeClass()`, `isTouch()`, `touchMin()`, `touchHeight()`, `Modifier.touchTarget()` (`Ui.kt:250-295`). `isTouch()` kommt in 31 Dateien vor; Unterschiede sind überwiegend Verzweigungen im selben Layout, keine eigenen Layouts.
- T-140/T-224: Touch-Anpassungen (48 echte dp, `*TouchLogic.kt`-Dateien, Add-Playlist-Screen mit `compact` bei Breite < 900 oder Hochformat, `AddPlaylistScreen.kt:209`).

### Zwei Skalierungssysteme nebeneinander
1. Dichtefaktor `ThemeMath.uiFactor` (Einstellung Automatisch/85/100/115/130 %, Standard 85 %; Automatisch auf Designbreite 960 dp, Untergrenze 0,72) (`ThemeMath.kt`, `MainActivity.kt:373-378`, `Look.kt` `DEFAULT_SCALE`).
2. `Design.k` = verfügbare Breite / 1658 Designpixel; `dpx()`/`spx()` rechnen damit (`DesignK.kt`, `MainActivity.kt:964-965`). `typeSize` setzt eine Untergrenze (höchstens 13 sp) (`DesignK.kt:32`).

Rechnerisch (nicht gesehen): Telefon hochkant 360 dp mit Faktor 0,72 ergibt 500 App-dp, `k` ≈ 0,30. `dpx(42)` wären 12,7 dp, fast alle `spx`-Texte fallen auf die Untergrenze. Das TV-Layout wird dort nur geschrumpft.

## Gestaltungsgrundlagen (wird ersetzt)

Nur dokumentiert, keine Vorlage.

### Farb-Tokens
| Gruppe | Inhalt | Beleg |
|---|---|---|
| Theme-abhängig | `Bg, Surf, Surf2, Accent1, Accent2, AccentMark, OnAccent` | `Ui.kt:60-78`, `Look.kt` |
| Text | `Muted`, `Tok.TextHi/Mid/Low`, `DS.TextSoft` | `Ui.kt:80-95` |
| Flächen/Glas | `Tok.Card/CardFocus/Glass/GlassStrong/Line/Lift`, `DS.Overlay1-4, Hairline, Scrim, GlassLine, RowFocus` | `Ui.kt` |
| Signale | `Danger, Error, Warning, Gold, GoldSoft, Success, SuccessSoft, LiveRed, TomatoRed` | `Ui.kt` (DS) |
| Sonderpaletten | 5 Kachel-Töne (`DS.TileLive` …), 6 Platzhalterfarben (`Components.kt` `palette`), 7 Boomer-Farben (`Boomer.kt:86`), Player `PT` | `PlayerTheme.kt` |

Fehlerfarben doppelt (`Danger` #FF6B6B und `Error` #FF4D4F), dazu `LiveRed` und `PT.Live` (= `Error`).

### Themes (nutzerwählbar, gespeichert)
| Art | Anzahl | Beleg |
|---|---|---|
| Farbschemata | 12 + eigene Farbe (20 Felder, Hex, 2 Farben) | `Look.ACCENTS`, `SWATCHES` |
| Hintergründe | 10 (alle dunkel, kein helles Theme) | `Look.BGS` |
| Fertige Designs | 7 | `Look.DESIGNS` |
| Stile | mehrere (`look_style`, z. B. neutrale Kacheln) | `StyleLogic.kt:13` |
| Schriften | 7 (Outfit Standard, Inter, 5 Systemschriften) | `General.kt:99-130` |
| Textgröße / Animation / Anzeigegröße | 4 / 3 / 5 Stufen | `General.kt:112-117`, `Look.MOTION`, `Look.SCALES` |

Diese Wahlmöglichkeiten sind bestehende Funktionen mit gespeicherten Werten. Was das neue Design davon behält, ist eine Entscheidung für den Maintainer.

### Maße: Tokens gegenüber Festwerten
Befehle (im Quellordner): `grep -o "<Muster>" *.kt | wc -l` bzw. `grep -ho ... | sort -u | wc -l`.

| Bereich | Tokens | Nutzung Tokens | Festwerte außerhalb |
|---|---|---|---|
| Farbe | s. o. | | 104 `Color(0x…)` gesamt, 58 außerhalb `Ui/Look/PlayerTheme.kt` (v. a. Player-Dateien); 87 verschiedene Werte; 577 `Color.White/Black/Transparent/…` |
| Schrift | `DS.TextCaption…TextSection` (6 Stufen 12–26 sp) | 82 | 784 `N.sp` (41 verschiedene, `15.sp` 322-mal) + 305 `spx(N)` (36 verschiedene) |
| Abstand | `DS.SpaceXs, PageX, PageY` | 64 | 1863 `N.dp` (147 verschiedene) + 738 `dpx(N)` (96 verschiedene; beides inkl. Größen, nicht nur Abstände) |
| Ecken | `DS.Radius*` (Xs 8, S 12, M 16, L 20, Xl 24, Card 6, Hub 4,5, Field 12, Panel 22, Badge 6, Pill 50 %) | ca. 350 von 374 `RoundedCornerShape` | Rest: `sk()`, `10.dp`, `24.dp`, `PT.PanelRadius`; 63 `CircleShape`; 25 verschiedene Ausdrücke |
| Bewegung | `ThemeMath.FOCUS_MS 160`, `SCROLL_MS 200` (schwach 120), `screenEnterMs` 0/110/160, `FOCUS_SCALE_MAX 1.04` | `focusTween()` | 39 `tween(N)` mit 0–700 ms, 1 `spring` (Pulse), Endlosschleifen über `rememberLoopPhase` |

`bash .claude/scripts/ui-check.sh` (ausgeführt): 68 rohe Farben, 3 rohe Radien, nichts über der Baseline.

### Fokusbehandlungen (mindestens 7 verschiedene)
| Nr. | Behandlung | Wo |
|---|---|---|
| 1 | Weiße Fläche, dunkle Schrift, leichte Vergrößerung | `buttonColors` `Ui.kt:233-240`, Pills, `OptionRow`, Boomer-`PickRow` (`Boomer.kt:614-620`) |
| 2 | Weißer Rahmen 4 dp um Bilder | `drawnBorder`, `PosterCard`, `LiveCard` (`Components.kt`) |
| 3 | Weißer Ring mit Abstand (außen) | Textfelder `focusRing` (`Ui.kt`) |
| 4 | Nur hellere Zeilenfläche | `RowFocus` (14 Stellen), Listen/Einstellungen |
| 5 | Weißer Fokus mit eigenen Maßen im Player | `PlayerControls.kt:66` (`PRoundButton`) u. a. |
| 6 | Eigene Rahmen/Flächen Sports Hub | `SportUi.kt:499-560` |
| 7 | Rahmenlose Filter-Pills mit zweitem „aktiv"-Zustand (weiß 30 %) | `Dropdown.kt:43-100` |

`focusScale(x)`: 48 Aufrufe mit 10 verschiedenen Zielwerten (1,02 bis 1,18), alle auf 1,04 gedeckelt (`ThemeMath.focusScale`): die Werte im Code täuschen. `FilterPill`, `FilterTile`, `StepButton` animieren ohne `focusTween()`. 199 `onFocusChanged`. `focusGlow` ist leer (`Ui.kt`).

## Gemeinsame Komponenten

„Verwendet in": Aufrufzeilen / Dateien.

| Komponente | Zweck | verwendet in | Quelle | Abhängigkeiten | Varianten / Doppelungen |
|---|---|---|---|---|---|
| `FocusButton` | Pill-Knopf | 36 / 3 (ContentChoice, AddPlaylist, LoadingOverlay) | `Ui.kt:300` | DS, focusZoom | `primary` wird ignoriert |
| `ListButton` | Zeilenknopf mit Chevron | 19 / 4 (AddPlaylist) | `Ui.kt:327` | DS, AppIcon | |
| `PillButton` | Standardknopf | 135 / 29 (Settings 42) | `Components.kt:91` | Pulse | `light` ohne Wirkung, `danger` |
| `SmallPill` | kleiner Knopf (eckig) | 40 / 11 | `Components.kt:116` | | Name „Pill", Form eckig; `compact` |
| `HeroButton` | Hauptaktion mit Icon | 36 / 9 | `HomeParts.kt:209` | spx/dpx | zweite private Fassung `SearchScreen.kt:750` |
| `DetailPill` | Detailseiten-Knopf | 8 / 1 | `HomeParts.kt:239` | | |
| `FilterPill` / `DropdownPill` | Filter, Auswahl | 42 / 11; 13 / 5 | `Dropdown.kt:43,145` | FIcon, OptionPopup | |
| `FilterTile` / `DropdownTile` / `ActiveChip` | Filter in Browse | Browse | `Dropdown.kt:77,103,116` | | parallel zu FilterPill |
| Weitere Knöpfe | | | `PRoundButton` (27, Player), `HubButton`, `FavoriteButton`, `WatchLiveButton` (`SportUi.kt:1143`), `TeamFollowButton`, `VodDownloadButton`, `RoundHeaderButton`/`TextHeaderButton` (`Header.kt:210,228`), `TextLinkButton`, `CalmButton` (`HomeScreen.kt:1333`) | | ca. 15 Knopfbauarten |
| `StepButton`/`StepRow` | Plus/Minus | ViewSettings | `Dropdown.kt:206,229` | | |
| `Field` | Textfeld (OK = bearbeiten) | 56 / 13 | `Ui.kt` (`fun Field`) | BasicTextField | einzige Implementierung; `EyeToggle` `AddPlaylistScreen.kt:561` |
| `OptionPopup`/`OptionRow` | Auswahlmenü | 24 / 12 | `Dropdown.kt:158,183` | Popup, feste 300 dp | Player-Panels eigene (`PPanelRow`) |
| Dialoge | | ca. 22 `Dialog(` + 5 `Popup(` | jede Datei selbst | | **keine gemeinsame Dialog-Komponente**; u. a. `PlaylistEditDialog`, `ResetAllDialog`, `TlsConsentDialog`, `TrailerDialog`, `SportTableDialog`, `GuideSearchDialog` |
| Poster-/Medienkarten | | | `PosterCard` `Components.kt:190` (6), `LiveCard` `:268` (3), `PosterTile`/`LandscapeCard`/`RowPosterCard`/`ChannelNowCard`/`ChannelDetailCard` (`HomeParts.kt:560-1031`), `WideCard` (`HomeScreen.kt:1437`), `MissingCard`, `PersonCard` 2-mal (`CastUi.kt:41`, `SearchScreen.kt:1159`), `GameCard`, `SportCard` 2-mal (`SportTab.kt:481`, `SearchScreen.kt:885`), Hub-Karten (`SportUi.kt:561-800`), `BoomerTile`, `SettingsCard`, `ThemeCard` | ArtImage/AsyncImage, Meta | mindestens 15 Kartenarten |
| Zeilen | | | `ChannelRow` 2-mal (`PlayerLive.kt:371`, `ArchivePage.kt:108`), `CatRow` (`LiveTab.kt:776`), `PCatRow`, `GuideCatRow`, `CatListRow`, `EpisodeRow`, `DownloadRow`, `ArchiveRow`, `GuideRow`, `HitRow`, `MatchRow`/`LiveRow`/`ScheduleRow`/`ResultRow`, `PickRow`/`EpgPickRow` | | je Screen neu gebaut |
| `ToggleRow` / `SelectRow` | Einstellungszeilen | 85 / 13; 60 / 9 | `SettingsHub.kt:483,530` | | zweites Paar `QuickSwitchRow`/`QuickSelectRow` (`SportQuick.kt:153,169`), `HubToggle` (`SportBar.kt:288`) |
| `ConfirmPill` | Bestätigen in zwei Schritten | 26 / 11 | `SettingsHub.kt:516` | | |
| Chips | | | `ChoiceChip` 3-mal (`SettingsHub.kt:427`, `Header.kt:298`, `DiscoverFlow.kt:299`), `HubChip`, `LChip` (`ViewLive.kt:64`), `MiniChip`, `SeasonChip`, `YearChip`, `PChip`, `BoomerChips`, `MetaChip` | | mindestens 10 |
| Tabs | | | `TopTab`, `HubTab`, `HubTabs`, `TeamTabs`, `ModeTab`, `SettingsTabBar`, `NavTab` (`Header.kt:177`) | | 7 Bauarten |
| Badges | LIVE, 4K, Wertung | `Badge` 15 / 5 | `Components.kt` | | `LiveBadge` (`LiveNow.kt:155`), `PLiveChip`, `PreviewQualityBadge`, `FormBadge` |
| Laden | | `Spinner` 7, `SkeletonBox` 6 (2 Dateien), `HubLoading` 15 | `Ui.kt`, `SportUi.kt:1121` | LoopAnimLogic | zusätzlich `PlaylistLoadingOverlay`, `SkeletonHome`, `HomeReloadBar`, `MetaBadge`, `ProgressRing` |
| Leer | | `EmptyState` 13, `HubEmpty` 20 | `Visuals.kt`, `SportUi.kt:1132` | | `EmptyHint` (`HomeScreen.kt:1352`) |
| Fehler | | `ErrorState` 1 | `Visuals.kt` | | viele Fehler als eigener Text/`StatusLine` (13); Ladefehler Home selbst gebaut (`HomeScreen.kt:1069-1095`) |
| `AppToast` | Meldung unten | 33 / 16 | `AppToast.kt` | Fallback System-Toast | Sport-Alarm eigene Pille |
| Navigation | Sidebar, Kopfzeile | | `Sidebar.kt`, `Header.kt:64` | | |
| Platzhalter | | `ArtPlaceholder` 6 | `Visuals.kt` | AIcon | |
| Icons | gezeichnet auf Canvas | | `AppIcons.kt` (49), `PlayerIcons.kt` (19), `FilterIcons.kt` (9) | | 3 Sätze, Stern dreimal definiert |
| Marke | Bildmarke, Schriftzug | Sidebar, Laden, AddPlaylist | `Brand.kt` | PNG in `res/drawable` | |
| `Text` | ersetzt material3.Text, übersetzt | 1131 Aufrufzeilen | `Lang.kt:186` | I18nCore | Standardfarbe Schwarz |

Ohne Aufrufer (nur Definition gefunden): `BrandLockup` (`Brand.kt:28`), `SectionHeader` (`Components.kt:170`), `UpdateCardHost` (`UpdateCard.kt:31`).

## Texte

### Mechanismus
- Schlüssel ist der deutsche Text. `Text()` ruft `Lang.tr()`; `raw = true` für Inhalte (521 Fundstellen) (`Lang.kt:160-215`).
- Zeilenformat `de¦en¦tr¦bs¦hr¦sr¦es¦fr¦it¦nl`; weitere Sprachen als Spaltenblöcke `Deutsch¦Übersetzung` (`I18nCore.kt:5-9`, `Lang.kt` `register()`). 135 `Dict*.kt`-Dateien, zusammen ca. 27.600 Zeilen.
- Suche (`I18nCore.lookup`): exakt, ohne Rand-Zeichen (‹ ›), Muster mit `{0}`/`{#0}` per Regex (rekursiv bis Tiefe 4), Zusammensetzungen „A · B" und „Name: Wert". Ergebnis je Sprache zwischengespeichert (ab 6000 Einträgen geleert). Sprache wird erst bei Bedarf geparst.
- Fallback: hr/sr → bs → en; übrige → en; fehlt die Zeile, erscheint Deutsch.
- 16 Sprachen: de, en, tr, bs, hr, sr, es, fr, it, nl, ar, pl, zh, pt, he, uk (`I18nCore.kt:11`). Wahl in der App oder Gerätesprache, unbekannt → Englisch.
- Schlüssel: **2793** eindeutige in 82 Hauptblöcken, davon 218 Muster (102 mit Zahl-Platzhalter, 51 mit mehreren); längster 434 Zeichen. (Eigene Zählung per Skript; `untranslated-check.py` meldet 2797 geladene Zeilen.) Vollständigkeit je Sprache nicht gemessen.
- Plural: kein Mechanismus. Von Hand, z. B. `seriesInfo` („1 Staffel"/„$n Staffeln", `Components.kt`), 9 solche Stellen nach einem engen Muster.
- Formate: `String.format` 42, `SimpleDateFormat` 22, teils fest `Locale.GERMANY` (Größenangaben `SettingsLogic.kt:62-64`, Zahlen `CategoriesScreen.kt:746`) unabhängig von der UI-Sprache; `Lang.locale()` vorhanden.
- RTL: ar/he über `LocalLayoutDirection` (`MainActivity.kt:393-395`), Sidebar-Seite gesondert (`SidebarWidthLogic.kt:39-46`). Kein `AutoMirrored`: Pfeil-Icons werden nach Code nicht gespiegelt (unbestätigt am Gerät).

### Texte außerhalb des Wörterbuchs
- `python3 -I .claude/scripts/untranslated-check.py` (ausgeführt): 0 Funde, 9 auf der Ausnahmeliste. Das Skript erkennt Deutsch nur per Wortliste.
- Handy-Webseiten: 236 Inline-Paare `t("de","en")`; andere Sprachen über Wörterbuch, sonst Englisch (`PhoneImport.kt:67-70`, `RemoteLogic.kt:113-116`, `PhoneContentPage.kt`).
- Englische bzw. sprachneutrale Festtexte (Markennamen, „LIVE", Demo-Daten) nicht einzeln gezählt.
- Interpolation: ca. 40 `Text("…$x")` und 25 `Text("…" + …)`; sie laufen nur über die Muster- und Trennzeichen-Logik.

### Was Punkt 5 (String-Ressourcen) bedeuten würde
1. **Namen:** 2793 Ressourcennamen müssten aus deutschen Schlüsseln erzeugt werden (Nummer, Hash oder Slug mit Kollisionsregel). Kein automatischer Bezug mehr zwischen Code und Text.
2. **Formate:** `{0}`/`{#0}` → `%1$s`/`%1$d`; Apostrophe, `%`, `\n` maskieren; echte `plurals` wären neu.
3. **Dynamische Texte:** Viele Texte entstehen in `*Logic.kt` und Stores als fertige deutsche Sätze und werden erst bei der Anzeige per Regex übersetzt. Ressourcen brauchen dafür ID + Argumente, also **Änderungen außerhalb der UI-Schicht** (Freigabe nötig).
4. **Sprachwahl in der App:** unabhängig von der Systemsprache. Braucht eigenen Ressourcen-Context (`createConfigurationContext`) für Compose, Toasts, Benachrichtigungen, Services, Widget „Watch Next"; `LocaleManager` erst ab API 33, AppCompat wäre neue Abhängigkeit. Ordner u. a. `values-b+sr+Latn`, `values-zh-rCN`, `values-pt-rBR`, `values-iw`.
5. **RTL:** `supportsRtl` und gespiegelte Icons ergänzen.
6. **Handy-Seiten und Tests:** Webserver und reine JVM-Tests nutzen `I18nCore` direkt (42 Testdateien nennen `I18nCore`; `Dict*Test.kt`). Ohne Android-Ressourcen dort nicht lauffähig: Tests neu schreiben oder Robolectric.
7. **Werkzeuge:** `untranslated-check.py`, `i18n-lookup.py`, `pre-release-check.py`, `english-check.sh` setzen das Wörterbuch voraus.

Risiko: hoch (stille Übersetzungsverluste in 15 Sprachen, `CLAUDE.md` Abschnitt 5 schützt die deutschen Schlüssel, großer Diff, Konflikte mit `dev`). Vorschlag für STOP 1: entweder bewusst beim Wörterbuch bleiben (nur neue Texte sauber anlegen) oder als eigenes, maschinell geprüftes Paket mit Vergleich alt/neu je Sprache.

## Bilder und Listen

### Coil
- Ein `ImageLoader` (`DevicePerf.kt:52-58`): Speicher-Cache 8/13/18 % je Geräteklasse (`Mem.kt:40`), RGB565 erlaubt, 2 oder 4 Decoder, `crossfade(false)`. Gesetzt beim Start (`MainActivity.kt:133`), neu bei Änderung „Geräteleistung".
- Disk-Cache nicht konfiguriert (Coil-Standard; Größe nicht geprüft).
- 51 `AsyncImage(`-Fundstellen in 22 Dateien. `ArtImage` (`DemoMode.kt:59`) nur 5-mal genutzt: Die anderen umgehen den Demo-Modus-Schutz (ob dort je URLs ankommen: unbestätigt).
- Angeforderte Größen: Coil passt an die Layoutgröße an; TMDB-URLs werden umgeschrieben: Poster w342 bzw. w185, Querbild w780 bzw. w300 (`DevicePerfLogic.kt:92-98`, `HomeParts.kt:120-124`); gespeichert w500/w1280 (`Meta.kt:404-405`). Anbieter-Logos in beliebiger Originalgröße.
- Vorgerenderte Billboard-/Hero-Bilder mit eigener `LruCache` und fester `size` (`BillboardBake.kt:77-135`).
- Live-Standbilder aus Dateien, Cache-Schlüssel mit Zeitstempel (`LiveStills.kt:50-57`).

### Platzhalter und Fallback
- Kein `placeholder`/`error`/`fallback` an Coil. Platzhalter wird **unter** das Bild gelegt: `ArtPlaceholder` (Initialen, Verlauf, Titel) bei `PosterCard`; wird nach dem Laden entfernt (`Components.kt` `HomeFrameLogic.underlayVisible`).
- `LiveCard`: Initialen nur wenn `logo == null`; lädt ein vorhandenes Logo nicht, bleibt nur der Verlauf. An vielen direkten `AsyncImage`-Stellen (Listenlogos) gibt es bei Fehler nichts.

### Listen
- 52 `LazyColumn`, 30 `LazyRow`, 9 `LazyVerticalGrid`, 0 Horizontal-Grid; 23 `verticalScroll`, 17 `horizontalScroll`.
- `key =` 329 Fundstellen (auch Nicht-Listen), `contentType` nur 22. Stabile eindeutige Schlüssel über `LazyKeysLogic.unique` (`LazyKeysLogic.kt:10`).
- Kein Vorab-Aufbau-/Cache-Fenster konfiguriert. `LocalOverscrollFactory = null`.

### Vorhandene Leistungsmaßnahmen (beim Neubau erhalten)
- Einstellung „Geräteleistung" Auto/Schwach/Stark (`DevicePerfLogic.kt`).
- Fokusfarbe wird erst in der Zeichenphase gelesen (`drawnBorder`, T-096), `focusZoom` ohne Layout-Verschiebung (`FocusZoom.kt:40`).
- Ein gemeinsamer Shimmer, Stufen statt Animation auf schwachen Geräten (`Ui.kt` `rememberLoopPhase`, T-310).
- Meta-Suche erst nach 250 ms Verweildauer (`Components.kt` `rememberMetaState`).
- `FocusCenterLogic` als `BringIntoViewSpec` (`MainActivity.kt:355-366`), `StartQueue`, `Calm` (Hintergrundarbeit pausiert bei Tastendruck), Home bleibt unter Detail komponiert (`KeepAliveBox`).
- Messwerkzeuge: `StartPerf`, `BillboardPerf`, `StallPerf`, `SportPerf`, `ChannelOpenPerf`, `tools/device-test/`, Build-Typ `bench`, Keep-Regeln in `app/src/main/keepRules/`.

## Barrierefreiheit

| Punkt | Befund |
|---|---|
| contentDescription | Icons sind Canvas ohne Beschreibung; 6-mal wörtlich `null`, viele `AsyncImage(x, null, …)`; einige Bilder mit Titel |
| Semantics | 1 gesetzte `contentDescription` in `semantics` (eingeklappte Sidebar, `Sidebar.kt:413`); `Role` nur `CatQuick.kt`, `SportBar.kt`, `SportQuick.kt`; kein `onClickLabel`, kein `stateDescription` |
| Folge | Reine Icon-Knöpfe (`RoundHeaderButton`, `StepButton`, Player-Knöpfe, Auge) haben für Screenreader vermutlich kein Label (unbestätigt mit TalkBack); Schalter melden Zustand nur, wo `toggleable`/`selectable` genutzt wird (5 Fundstellen) |
| Textskalierung | Systemschrift `fontScale` × App-Faktor 0,9/1/1,15/1,3 auf die Dichte (`MainActivity.kt:376-377`) |
| Risiken | Viele feste Höhen (Feld 62 dp, `dpx(42)`-Pills, `LiveCard` Bild 110 dp) und `maxLines = 1`: Abschneiden bei großer Schrift wahrscheinlich (nicht getestet). Kleine Schriften: 18 Fundstellen 9–12 sp, `spx(11f)` |
| Kontrast | WCAG-Berechnung für Akzentfarben (`ThemeMath.kt` `accentFromRgb`, `markRgb`, `onAccent`), Warnung bei eigener Farbe unter 3:1 (`SettingsHub.kt:1057`), Test `AccentMarkTest.kt`. Text auf Bildern nur durch Verläufe/Scrim |
| Touch-Ziele | 48 echte dp über `touchMin()`; nur wo die gemeinsamen Modifier benutzt werden |
| Bewegung | „Aus/Dezent/Normal"; Android-Systemeinstellung für Animationen wird nicht ausdrücklich gelesen (unbestätigt) |
| Fokusreihenfolge | Viel Handarbeit (`FocusPark`, `FocusRemove`, `returnLevel`, `enterRemembered`); beim Neubau je Screen nachbauen |

## Tests und Prüfwerkzeuge

- `app/src/test`: 362 `.kt`-Dateien, 3114 `@Test`. Nur JVM (JUnit 4, `org.json`): Logik, Wörterbücher, Größenklassen, Fokusregeln. **Keine** Compose-UI-Tests, kein `androidTest`, kein Screenshot-Test. Nicht ausgeführt.
- CI (`.github/workflows/build.yml`): `testDebugUnitTest`, `assembleDebug`, `assembleBench`.

| Skript (`.claude/scripts/`) | prüft | Lauf hier |
|---|---|---|
| `ui-check.sh` | keine neuen rohen Farben/Radien gegen Baseline, nach **alten** `docs/DESIGN.md`-Regeln | ok |
| `focus-check.py` | `enter/exit`-Fokusregeln ohne `focusGroup()`; `graphicsLayer`-Zoom vor Fokusknoten | **1 Fund** `SettingsTabs.kt:70` |
| `untranslated-check.py` | deutsche Texte ohne Übersetzung | 0 Funde |
| `behaviour-check.sh` | Code-Marker aus `docs/BEHAVIOUR-REGISTER.md` vorhanden (bricht bei UI-Umbau, wenn Code verschoben wird) | nicht ausgeführt |
| `protected-check.sh` | Prefs-Namen, Backup-Namen, Manifest, Handy-Routen | nicht ausgeführt |
| `english-check.sh`, `check-release-notes.sh`, `pre-release-check.py`, `i18n-lookup.py`, `t108a-db-measure.py` | Sprache/Release/Messung | nicht ausgeführt |

### Screenshot-Test-Bibliothek
Keine vorhanden. Alle Angaben zur Verträglichkeit mit AGP 9.4.1, Kotlin 2.5.0, compileSdk 37.1 sind **unbestätigt** (nichts aufgelöst oder gebaut).

| Option | bräuchte | Einschätzung |
|---|---|---|
| Roborazzi | Plugin, `robolectric`, `compose ui-test-junit4`, `isIncludeAndroidResources`; Robolectric muss das Test-SDK unterstützen (ggf. `@Config(sdk=…)`) | Vorschlag: läuft auf der JVM ohne Emulator, Geräte für TV/Telefon/Tablet per Qualifier, auch Interaktion und Fokus |
| Paparazzi | Plugin; layoutlib passend zur compileSdk; historisch Probleme mit neuen SDKs und App-Modulen | weniger geeignet (ein App-Modul) |
| Compose Preview Screenshot Testing | Plugin `com.android.compose.screenshot` (Vorstufe), Experimentalschalter, eigener Quellordner, Previews | wenig Aufwand, aber nur Previews |

Jede Option ist eine neue Abhängigkeit (Freigabe laut `CLAUDE.md` Abschnitt 6). Hürde: Screens lesen globale Singletons und `Context`; für Bilder braucht es zustandslose Composables mit erfundenen Daten.

## Auffälligkeiten

1. Keine ViewModels und keine Navigationsbibliothek; der Auftrag setzt ViewModels voraus. „Nur Darstellung ändern" heißt hier, Zustandslogik in großen Composables mitzuziehen.
2. Zwei Skalierungssysteme (Dichtefaktor und `Design.k`) plus Sonderdichte im Add-Playlist-Screen. Für ein eigenes Telefon-Layout muss `dpx/spx` dort wegfallen.
3. Hochformat auf dem Telefon ist nur möglich, wenn der Nutzer die Querformat-Vorgabe abschaltet; dann rechnerisch stark geschrumpftes TV-Layout.
4. Formfaktor richtet sich nach Gerät und kleinster Breite, nicht nach Fenstergröße; der Auftrag verlangt beides.
5. Viele nutzerwählbare Design-Optionen (Farben, Hintergründe, Stile, Schriften, Größen) mit gespeicherten Werten und Backup-Bezug: früh klären, was bleibt.
6. Komponenten-Wildwuchs: ca. 15 Knopf-, 15 Karten-, 10 Chip-, 7 Tab-Arten, keine gemeinsame Dialog-Komponente.
7. Ungenutzt: `BrandLockup`, `SectionHeader`, `UpdateCardHost`; wirkungslos: `focusGlow`, `primary` in `buttonColors`; `focusScale`-Werte über 1,04.
8. Kommentare veraltet: `Brand.kt` nennt `ic_brand_lockup` 2,4:1 und Ladebildschirm; das Bild ist 434×512 und unbenutzt. `Ui.kt` nennt Radien „DESIGN.md 2.3".
9. `focus-check.py` meldet `SettingsTabs.kt:70` (`onEnter` ohne `focusGroup()`); der Kommentar darüber sagt, genau das sei nötig. Wirkung am Gerät unbestätigt; als Fehlerliste, nicht nebenbei beheben.
10. Eigenes drittes Design in den Handy-Webseiten (CSS in `PhoneImport.kt:81-105`, fest Grün/Navy, hell per `prefers-color-scheme`): gehört es zum Redesign?
11. App-Icon-Vektoren sind nur Hüllen um PNGs (`ic_launcher_foreground.xml`, `_monochrome.xml`); Banner `banner.png` 640×360. Für Punkt 9 neu als Vektor sinnvoll.
12. `PRODUCT.md` liegt bereits im Repo-Stamm (STATUS führt `init` als offen: prüfen statt neu anlegen). Im Stamm ist außerdem `kotlin-0.0.1.tar.gz` eingecheckt (nicht geprüft).
13. `ui-check.sh`, `/ui-system` und `docs/DESIGN.md` erzwingen den alten Look und müssen in Phase 4 ersetzt werden.
