# Inventar Teil B: Player und Sport

Stand: Branch `redesign`, nur durch Code-Lesen ermittelt (nichts gebaut, nichts auf Gerät gesehen). Pfade relativ zu `app/src/main/java/com/ipvio/stream/`. „unbestätigt" = nicht sicher aus dem Code ableitbar. Deutsche Beschriftungen sind Übersetzungsschlüssel und bleiben unverändert.

Grundlage „Telefon": Die App skaliert die Dichte mit 0,72–1 (ThemeMath.kt:177), ein 360-dp-Telefon im Hochformat hat also etwa 500 App-dp Breite. Standard auf Mobilgeräten ist erzwungenes Querformat (MobilePrefs.kt:36), Hochformat nur bei ausgeschaltetem „Auf dem Handy im Querformat" (SettingsHub.kt:746).

## Bildschirme

### Player

| Bildschirm | Zweck | Hauptelemente | Zustände | Quelle | UI-Probleme | Stand TV | Stand Telefon/Tablet |
|---|---|---|---|---|---|---|---|
| Player (Grundbild) | Live, Film, Serie, Archiv | Video, Overlays, Panels | Laden (Spinner), Fehlerbox mittig, Neuverbinden-Texte, Bildschirm-wach-Warnung | PlayerScreen.kt:105 | Fehlertext nennt „Zurück-Taste" auch auf Touch (PlayerScreen.kt:741-803) | vollständig | Tippen/Doppeltippen vorhanden (PlayerScreen.kt:1383) |
| Fehler und Neuverbinden | Störungen melden | „Verbindung hängt – neuer Versuch (n)", „Stream beendet – verbinde neu …", „Serverfehler (…)", „Verbindung unterbrochen …", „Diese Sendung ist im Archiv des Anbieters nicht abrufbar.  Zurück = Live-Sender.", „Verbindung wieder da – lade neu …" | 5-s-Watchdog, Quellen-/Qualitäts-Fallback „… – wechsle auf X" | PlayerScreen.kt:363, 692, 741, 959 | nur Text, keine Schaltfläche „Erneut" | ja | wie TV |
| Hinweise (notice) | Kurzmeldungen 5 s | oben Mitte: Audio nicht abspielbar, „Ruckelt – Puffer …", Aufnahme/2 Verbindungen, Speicher, Stalker-Adresse (bis 6 Zeilen Detail), Format | – | PlayerScreen.kt:444, 518, 979-1006 | lange Texte | ja | ja |
| Flash-Symbol | Rückmeldung Aktion | 96-dp-Symbol/Text 900 ms | „LIVE", „Nicht im Archiv verfügbar", ±Sekunden, n %, „Sleep-Timer" | PlayerScreen.kt:608-647 | – | ja | ja |
| Steuerleiste Live | Senderinfo und Aktionen | LiveInfoBlock, „Zuletzt gesehen", horizontal scrollbare Knopfreihe, Fokustext + Tastenhinweis | mit/ohne Live-Puffer, Archiv-Sender, Aufnahme (● REC), Qualitäts-Chips | PlayerScreen.kt:1539-1834; PlayerButtonPrefs.kt:39 | Tastenhinweis auch auf Touch (PlayerScreen.kt:1734) | ja | Zusatzknöpfe „Senderliste", „TV-Guide", Pause |
| Steuerleiste VOD/Archiv | Spulen, Play, Folgen | Titel 28 sp, Chips „Archiv"/„Staffel n"/„Folge n", Suchleiste, Zeitzeile, Knopfzeile, „Endet um {0}" | pausiert, Scrubbing, Archiv („Zurück zu Live") | PlayerScreen.kt:1539-1834 | Titel mit end=360 dp (1561), Knopfzeile ohne Scroll (1765-1823) | ja | Hochformat bricht |
| LiveBanner (Zappen) | Sender nach Umschalten, 4 s | LIVE, Nummer, Qualität, Fortschritt, „Danach" | ohne Programm | PlayerLive.kt:100 | – | ja | ja |
| Nummerneingabe | Sendernummer | Ziffernfeld oben rechts 56 sp, Übernahme nach 1,8 s oder OK | „Kein Sender mit dieser Nummer"; „0" allein = letzter Sender | PlayerScreen.kt:1198-1311 | nur Fernbedienung | ja | keine Touch-Eingabe |
| Mini-Suchleiste | Spulen ohne Steuerleiste | schmale Leiste 1,8 s; ScrubCard mit Differenz, „Schnell »»" | Turbo bei gehaltener Taste | PlayerOverlays.kt:27; PlayerScreen.kt:2076 | – | ja | ja |
| Skip-Pille / Nächste Folge | Intro/Abspann überspringen, Folge wechseln | „label (OK)", „Nächste Folge · n s" unten rechts | 10 s sichtbar, bei Steuerleiste wieder; Rest < 30 s | PlayerScreen.kt:1059-1081; PlayerOverlays.kt:46 | „(OK)" auf Touch | ja | antippbar |
| Folgen-Banner | Titel der neuen Folge 5 s | „Staffel n · Folge m" | – | PlayerScreen.kt:1539 ff. | – | ja | ja |
| Techinfo-Chips (VOD) | 6 s Info | Chips oben rechts | nur VOD ohne Steuerleiste | PlayerScreen.kt:1539 ff. | – | ja | ja |
| Technik-Info | Diagnose | oben links: „Video:", „Video-Rate (laut Datei):", „Ton:", „Bilder:", „Puffer:" | 1-s-Aktualisierung | PlayerTech.kt:26 | – | ja | ja |
| Uhr/Endzeit im Bild | Dauer-Overlay | Uhr, „Endet um" | nur bei geschlossener Steuerleiste (Endzeit) | PlayerControls.kt:294 | – | ja | ja |
| Untertitel-Vorschau | Stil zeigen | „So sehen deine Untertitel aus" | während Stil-Panel | PlayerScreen.kt:1514 | end=480 dp, auf Telefon unbrauchbar | ja | bricht |
| Panel „Audio & Untertitel" | Spuren wählen | zwei Spalten „Audio"/„Untertitel", „Aus", „Untertitel online suchen" (nur VOD), „Aussehen der Untertitel" | „Keine Auswahl verfügbar", „Dieser Stream enthält keine Untertitel." | PlayerPanels.kt:51 | feste 680 dp | ja | zu breit im Hochformat |
| Panel Untertitelsuche | OpenSubtitles + SubDL | Liste bis 40 Treffer | „Suche …", „lädt …", „Keine Untertitel gefunden", „Untertitel konnte nicht geladen werden" | SubSearchUi.kt:34 | 640 dp | ja | zu breit |
| Panel „Untertitel-Stil" | Größe, Farbe, Hintergrund, Rand | Zeilen, OK = nächster Wert | – | PlayerSettingsPanels.kt:18 | zyklisch, ohne Liste | ja | 440 dp passt |
| Panels Verzögerung | Untertitel (±100/1000 ms, nur dieser Titel), Ton (±50/250, alle) | „Aktuell", Später/Früher, „Zurücksetzen" | – | PlayerSettingsPanels.kt:107, 116; PlayerPanels.kt:244 | – | ja | ja |
| Panel „Sprungweite" | Sekunden je Sprung | Liste | – | PlayerSettingsPanels.kt:125 | – | ja | ja |
| Panels Uhrzeit/Endzeit im Bild | Position/Format | Auswahllisten | „Gilt nur, wenn die Steuerleiste zu ist. …" | PlayerSettingsPanels.kt:40, 74 | – | ja | ja |
| Panel „Videoqualität" | Quelle/Bildspur | „Quelle", „Bildspur", „Automatisch", Warnsymbol bei toten Links | „Keine Auswahl verfügbar (feste Qualität)." | PlayerScreen.kt:1866-2070 | – | ja | ja |
| Panels „Wiedergabe-Tempo", „Sleep-Timer", „Bildformat" | Auswahllisten | „Aus", „n min"; 8 Formate (0..7) | Meldung „Das Bild hat schon das Format des Fernsehers" (auch auf Telefon) | PlayerScreen.kt:1318-1371, 1866-2070 | Text „Fernseher" | ja | ja |
| Menü „Einstellungen" | Sammelmenü 440 dp | Zusatzbild, Anordnung, Ton von, Fenstergröße, Position, Streams tauschen, Sprungweite, Untertitel-Stil/-Verzögerung, Ton-Verzögerung, Videoqualität, Wiedergabe-Tempo, Bildformat, Nächste Folge automatisch, Abspann überspringen, Endzeit anzeigen, Uhrzeit/Endzeit im Bild, Technik-Info, Sleep-Timer, Letzter Kanal, Extern öffnen | Einträge je nach Kontext | PlayerScreen.kt:1866-2070 | über 20 flache Zeilen, keine Gruppen | ja | ja |
| Panel „Folgen" | Folge wählen 520 dp | Staffelköpfe, 50er-Blöcke, „läuft" | lange Serien | PlayerPanels.kt:172 | 50er-Sprung nur per Taste | ja | nur Scrollen; 520 > 500 |
| Senderliste (ChannelOverlay) | Zappen mit Vorschau-Info | Kategorien 300 dp, Sender 430 dp, Info rechts, Kopf-Pillen „Alle"/„Favoriten"/Listen, Hinweis „OK = ansehen  ·  halten = Favorit  ·  Links = Kategorien" | kein Leer-Text für leere Liste (Fokus evtl. verloren, unbestätigt) | PlayerLive.kt:162 | feste Spalten, Info auf Telefon ohne Platz | ja | bricht bei offener Kategorie |
| TV-Guide (im Player) | Programmraster | Kategorien 206 dp, Sender 208 dp, Zeitraster, Vorschauvideo (400×225) oben rechts, Detailbereich „JETZT"/„IM ARCHIV"/„BEENDET"/„in n Min"/„noch n Min", „Suche", „Jetzt", Zahnrad „TV-Guide – Ansicht" | „Keine Sender", „lädt …", „Kein Programm verfügbar", Erinnerungs-Toast | PlayerGuide.kt:108 | Kopfzeile fest, Tastenlegende auch auf Touch (456-465) | ja | Ziehen für Zeit, kein Vorschaubild, Kopf schrumpft |
| Guide-Suche | Sender/Sendung finden | TV 1180 dp mit App-Tastatur, Touch Vollbild mit Systemtastatur, „Sender oder Sendung" | „Keine Treffer" | GuideSearch.kt:70 | eigene `fillMaxWidth` überschattet Compose (140) | ja | Vollbild |
| Archiv-Panel (Player) | Verpasste Sendungen | Spalten „Sender" 290 dp, „Tag" 210 dp, „Sendungen" | „lädt …", „Keine vergangenen Sendungen im Programm." | PlayerArchive.kt:62 | Mindestbreite 600 dp | ja | bricht (Sendungsspalte ohne Platz) |
| Zusatzbild (PiP/Split) | Zweiter Stream | Titel „♪ …", PiP 220/300/400/520 dp | „Zusatzbild nicht abspielbar" + Tipp, 1 Auto-Retry | DualView.kt:50, 146 | nicht fokussierbar, nicht ziehbar | ja | 400/520 zu breit |
| Zweiter-Stream-Auswahl | pickSecond | Senderliste/Guide | – | PlayerScreen.kt:1838-1864 | Modus kaum sichtbar (unbestätigt) | ja | ja |
| Boomer-Overlay und Fehler | Seniorenmodus | eigenes Overlay, boomerFail | nur Zappen möglich | PlayerScreen.kt:1198-1311 (Detail: Teil C) | – | ja | Doppeltipp zappt |
| Mehrfachansicht | bis 4 Sender | Kopf mit 3 Layouts „Zwei gleich groß"/„Einer groß, einer klein"/„Vier im Raster", „Schließen", Kacheln | leere Kachel, Sender wählen per Guide-Suche, „OK = Ton hierher, OK lange = Sender wechseln"; Zustand nicht gespeichert | MultiView.kt:65; Aufruf LiveTab.kt:176 | Kopf läuft im Hochformat über, Kacheln passen sich nicht an | ja | quer nutzbar |
| Bildschirmrand einstellen | Overscan 0–10 % | Vollbild-Dialog mit Anleitung | – | FitCalibration.kt:40; Aufruf SettingsHub.kt:1111 | reine Tastenbedienung | ja | nicht bedienbar (nur System-Zurück) |
| Score-Overlay-Dialog | Mini-Spielstand konfigurieren | Anzeige An/Aus, Position, Anordnung, Größe, „Ausgewählte Spiele entfernen", „Schließen" | Beispiel „Team A/B" | SportAlerts.kt:300 | Pillenreihen, FlowRow | ja | ja (FlowRow) |

ScreenTiming.kt:15 ist reine Diagnose ohne UI.

### Sports Hub

| Bildschirm | Zweck | Hauptelemente | Zustände | Quelle | UI-Probleme | Stand TV | Stand Telefon/Tablet |
|---|---|---|---|---|---|---|---|
| Hub-Rahmen | Reiter + Schnelleinstellungen | 8 Reiter (Reihenfolge Übersicht, Live, Spielplan, Archiv, Ligen, Teams, Favoriten, Sender), Regler-Knopf | „Live-Ergebnisse sind aus" + „Einschalten" (außer Sender) | SportHub.kt:141, 232-251 | kein eigener Zurück-Knopf | ja | Reiter scrollen |
| Sportleiste | Sportart- und Favoritenfilter auf allen Reitern | Chips „Alle", Sportarten mit Zahl, „Nur Favoriten" | nur Sportarten mit Spielen | SportBar.kt:60 | – | ja | ja (scrollt) |
| Übersicht | Tagesüberblick | Held (189 dp) + „Heute für dich" (248 dp), „Jetzt live" (4er-Raster), „Deine Ligen"/„Beliebte Ligen", „Demnächst", „Ergebnisse von heute", „Nachrichten" | „Lade Spiele …", „Daten konnten nicht geladen werden" (Code, „Erneut versuchen"), „Heute keine Spiele gefunden.", Hinweis veralteter Stand | SportHub.kt:371-472 | feste Spalten; Heldhöhe fest | ja | bricht (s. u.) |
| Live | laufende Spiele | Kopf „Live-Spiele" mit Zahl, Wettbewerbs-Dropdown, Zeilen, Fußhinweis (nur TV) | „Gerade läuft nichts"/„Keine Spiele für diese Auswahl." + „Als Nächstes" | SportHub.kt:493-546 | Zeile mit ~400 dp fester Spalten | ja | bricht |
| Spielplan | 7 Tage zurück, 14 vor | Tageschips + Kalenderknopf, Überschrift „Heute – …", Zeilen | Laden, Fehler, leer (Hinweis Tennis/F1 …) | SportHub.kt:551-613; SportBar.kt:224 | wie Live | ja | Chips scrollen, Zeilen brechen |
| Archiv (Hub) | beendete Spiele aus Sender-Archiv abspielen | Tageschips, Schalter „Ergebnisse verbergen", Zeilen mit „ARCHIV"-Marke, Fortschritts-Spinner | „Suche im Archiv …", „Kein Sender mit Archiv", „Keine Spiele im Archiv", Fehler | SportArchive.kt:64 | 477 dp feste Spalten; Stalker nie | ja | bricht |
| Ligen | Ligaraster + Tabelle | links „Beliebte Ligen"/„Weitere Wettbewerbe", rechts „Tabelle" mit Liga-Dropdown | „Keine Treffer", „Lade Teams …", „Keine Tabelle verfügbar." + Retry | SportLeague.kt:407-466 | zweispaltig | ja | im Hochformat zu schmal |
| Teams | Teamsuche | Suchfeld, Liga-Dropdown, „Meine Teams", Wappenraster 6/Zeile | „Keine Liga aktiv.", Laden, „Keine Teams gefunden.", „Keine Treffer" | SportLeague.kt:476-531 | 6 Spalten fest; Leertext verweist auf Reiter „Sender" (veraltet, s. Auffälligkeiten) | ja | Kacheln ~60 dp |
| Favoriten | eigene Teams/Wettbewerbe/Spieler/Sportarten | Unterchips, Teamkarten (Form S/U/N, LIVE/nächstes Spiel), „Hinzufügen", „Jetzt live", „Nächste Spiele …", „Letzte Ergebnisse" | „Noch keine Favoriten" + „Sport entdecken" | SportLeague.kt:539-716 | Fixbreite Spalten in Zeilen | ja | Karten min. 120 dp, scrollen |
| Sender (neu) | laufende Sportsendungen | „Sportsender jetzt" (4er-Kacheln) mit „Alle Sportsender", „Kommende Sendungen" (Glocke) | „Lade …", „TV-Guide wird noch geladen", „Keine Sendungen für diese Auswahl" | SportChannels.kt:47 | 4 Kacheln fest, Zeile ~415 dp fest | ja | bricht |
| Alle Sportsender (alt) | frühere Sportseite | links 270 px Liste (Alle, Kalender, Meine Teams, Kategorien); rechts Datum, „Einstellungen", Mini-Spielstand-Setup, Ligenwahl, Kalender, „Teams merken", Spielreihen je Liga mit „Tabelle", „Jetzt live auf deinen Sendern", „Heute"/„Morgen", „Sportsender"; Knopf „Zurück" | „Keine Sportsender gefunden", Lade-/Fehlerstatus, „TV-Guide wird noch geladen", „Filter zurücksetzen" | SportTab.kt:70; SportHub.kt:265-267 | anderes Design (dpx, Karten 330 px) als der Rest des Hubs | ja | Seitenspalte frisst Breite |
| Dialog „Sender korrigieren" | Sender je Spiel zuordnen | Liste, „Zurücksetzen (automatisch)" | – | SportTab.kt:178-197 | Liste 420×300 px fest | ja | ja |
| Dialog Tabelle | Fußballtabelle | Zeilen, „Schließen" | „Lade…", „Keine Tabelle verfügbar." | SportTable.kt:104 | 560 px; zweite Tabellenimplementierung | ja | evtl. zu breit |
| Schnelleinstellungen | Panel rechts 352,5 dp | Hinweise, Verzögerung, Erinnerung, Score-Overlay-Position, Ergebnisse verbergen, Startbereich, alle Einstellungen | Vorschau-Overlay während offen | SportQuick.kt:54 | – | ja | passt |
| Match Center (Seite) | Spieldetails | Kopf (Wappen, Stand), Aktionen („Live ansehen", „Sender (n)"/„Sender zuordnen", Teams, Liga, „Score-Overlay: An/Aus", Hinweise), Tabs Übersicht, Statistik, Aufstellung/Spieler, Ereignisse, Kommentar, Direktvergleich, Klassement, Kampfabend | „Lade Details …", „Keine Details verfügbar.", „Noch keine Ergebnisse"; Aktualisierung 30 s wenn live | SportMatch.kt:240 | bis 9 gleichrangige Knöpfe | ja | Aktionen scrollen (283) |
| Liga-Center | Liga | Logo, Tabs Übersicht, Tabelle, Spielplan, Ergebnisse, Torjäger/Topspieler, Statistik, Favoritknopf | Laden, leer („Keine Spiele geplant"/„Keine Ergebnisse"), „Heute keine Spiele." | SportLeague.kt:737 | Statistikzeile 36+220+260+60 px fest | ja | Spalten brechen |
| Team Center | Team | Kopf mit „Als Favorit merken"/„Favorit", Tabs Übersicht, Tabelle, Spielplan, Ergebnisse, Kader, Statistik; Kästen Position/Bilanz/Letzte 5 Spiele/Nächstes Spiel | „Lade Details …", „Keine Details verfügbar." + Retry | SportLeague.kt:831; SportTeam.kt:143 | 4 Kästen nebeneinander | ja | gestaucht |
| Spielerseite | Spielerprofil | Foto, Fakten, Saisonstatistik, Favorit | „Lade Details …", „Keine Spielerdaten" | SportLeague.kt:925 | zweispaltig 300 px; Fokusanforderung nie gesetzt | ja | eng |
| Live ansehen (Watch) | Sender für Spiel wählen | Kopf, „Live ansehen", „Sender zuordnen"/„Anderen Sender wählen", „Automatisch zuordnen", „Mehr Infos", Trefferliste mit Grund („Von dir zugeordnet", „Laut TV-Guide", „Sendername passt") und „Verfügbar"/„Gestört" | Laden, „Kein passender Sender gefunden" | SportWatch.kt:313 | – | ja | Knopfreihe ohne Scroll (326) |
| Dialog „Sender zuordnen" | Handzuordnung | Liste 520×420 px | „Keine Sender in der Playlist." | SportWatch.kt:362 | feste Größe | ja | ja |
| Nachrichten-Dialog | Schlagzeile + Kurztext | Bild, Liga, Text, „Schließen" | – | SportLeague.kt:968-1007 | 60 % Breite | ja | Text scrollt nur auf Touch |
| Sport-Hinweis (Popup) | Toast unten Mitte 9 s | Titel, Text, ggf. Sprunghinweis | Erinnerung, „Dein Team spielt gleich/jetzt", „Punkte!" | SportAlerts.kt:241 | nimmt keinen Fokus | OK springt | Tippen springt |
| Mini-Spielstand | Ecke, bis 4 Spiele | Logos, Kürzel, Stand, Minute | Vorschau beim Einrichten | SportAlerts.kt:267 | feste Ränder 36×28 dp | ja | verdeckt viel Bild |
| Einstellungen > Sports Hub | Sportarten, Wettbewerbe, Hinweise, Bereiche | Tabs, Schalter, Stummgeschaltet-Liste | – | SportSettings.kt:18 (Rahmen: Teil C) | – | ja | wie Einstellungen |

## Komponenten

| Komponente | Zweck | verwendet in | Quelle | Abhängigkeiten | Varianten |
|---|---|---|---|---|---|
| PRoundButton, PChip, PLiveChip, PSkipPill | Player-Knöpfe/Chips | Steuerleiste | PlayerControls.kt:66-122 | Fokus weiß, Zoom 1.12 | primär/sekundär |
| PSeekTrack, PSeekBar, PMiniSeek, PTimeRow, PTimeBubble | Zeitleiste | VOD/Archiv, Live-Puffer | PlayerControls.kt:150-257 | Tasten + Tippen/Ziehen | groß/mini |
| PPanelFrame, PSimplePanel, PPanelRow, PColumnHeader | Panel-Grundbau | alle Player-Panels | PlayerControls.kt:350-443 | Fokusfalle, touchSwallow | Breite je Panel, Scroll nur Touch |
| PChoiceList, SyncRows | Auswahlliste, Verzögerung | Panels | PlayerPanels.kt:37, 244 | PPanelRow | – |
| PIcon/PlayerIcon | eigene Canvas-Symbole | Player | PlayerIcons.kt:24 | Canvas | daneben AIcon/AppIcon und MenuIcon (drei Symbolsysteme) |
| LiveInfoBlock, RecentChannelsRow, ChannelRow, PCatRow | Senderinfos/-zeilen | Steuerleiste, Senderliste | PlayerLive.kt:55, 340, 371, 439 | Xmltv, History | – |
| touchInteract, touchSwallow, tapOrHold, favKeys, menuKeys, longOkKeys | Eingabe-Modifier | Player, Hub | PlayerTouch.kt:18; Keys.kt:39-84 | LONG_OK_MS=350 | – |
| HubSportBar, HubChip, HubDropdown, HubTab, HubIconButton, HubDayBar/HubDayChip, HubToggle, HubMore, HubHint, HubHead, HubButton | Hub-Bausteine neu | Hub-Reiter | SportBar.kt:60-351 | AIcon, OptionPopup | Chip, Tab, Schalter, Button primär/sekundär |
| HubCardFrame, HubRowFrame, HubGrid, HubTile, HubLeagueTile, HubAddTile, HubChannelTile | Karten/Zeilen neu | Übersicht, Ligen, Teams, Favoriten, Sender | SportUi.kt:499-757 | Weiß-Fokus, Zoom 1.02/1.04 | Karte, Zeile, Kachel |
| LiveRow, ScheduleRow, HubArchiveRow, HubUpcomingRow, HubTodayRow, HubFavNextRow, HubBroadcastRow, TeamResultRow | Spielzeilen | je ein Reiter | SportUi.kt:403, 1018, 1088, 767-797; SportTeam.kt:198 | SportFilterLogic | 8 Varianten desselben Musters |
| HubHero, HubLiveCard, HubResultCard, MatchCard(kompakt), GameCard | Spielkarten | Übersicht, alte Seite | SportUi.kt:303, 561, 587, 822; SportTab.kt:413 | LiveCrest/TeamLogo | 5 Varianten |
| MatchRow, UpcomingRow, ResultRow, FRow, HubCardBox, LogoTile | Hub-Bausteine alt | Match/Liga/Team-Seiten, Watch | SportUi.kt:231-365, 1239; SportLeague.kt:720 | dpx/spx | parallel zu den neuen |
| HubPageFrame, HubNav, HubFocusRestore | Seitenstapel (Dialoge) | alle Detailseiten | SportUi.kt:114-168 | ContentMemory | Kopf mit/ohne Titel |
| TeamTabs, TeamFollowButton, TeamBox, FormBadge, TeamFacts, TeamHeaderLine | Team Center | Team Center | SportTeam.kt:44-180 | – | eigene Tabs neben HubTabs und HubTab |
| MatchStatus, MatchHeader, TeamName, TeamLogo, LiveCrest, EventMark, CompetitionHeader | Spielteile | Hub | SportUi.kt:177-297, 478, 889, 1202, 1257 | AsyncImage | zwei Wappen (TeamLogo, LiveCrest) |
| statisticsItems, timelineItems, standingsItems, hubStandingsItems | Listenblöcke | Detailseiten, Ligen | SportUi.kt:656, 1166-1232 | – | zwei Tabellen + SportTableDialog |
| HubLoading, HubEmpty, FavoriteButton, WatchLiveButton, HubSectionTitle, HubTabs, SportDropdown, SportFilter, DateStepper, DateSelector | Zustände/alte Filter | Hub | SportUi.kt:208, 900-973, 1121-1155 | Spinner, ErrorState, EmptyState | SportFilter/SportDropdown/DateSelector evtl. ungenutzt (unbestätigt) |
| QuickRow, QuickSwitchRow, QuickSelectRow, QuickTexts | Schnelleinstellungen | SportQuick | SportQuick.kt:125-180 | OptionPopup | Schalter, Auswahl |
| FilterPill, PillButton, HeroButton, OptionPopup, DropdownPill, ToggleRow, SelectRow, Field, Spinner | geteilte Bausteine | Player-Dialoge, Hub | Dropdown.kt:43-158; Components.kt:91; HomeParts.kt:209; Ui.kt:358, 506 | Teil D | – |

## Verhalten je Bildschirm

### Player allgemein
- [ ] Zurück wird 350 ms entprellt, in dieser Reihenfolge: Scrub abbrechen, Panel zu (zum Elternpanel), Guide, Kategorien, Senderliste, Steuerleiste, „Nächste Folge" verwerfen, Archiv zu Live, Player verlassen (PlayerScreen.kt:666-683); Zurück wirkt bei KeyUp
- [ ] Fernbedienung bei offenem Panel/Guide/Liste geht an diese; Bildschirm bleibt wach (PlayerScreen.kt:124)
- [ ] Startzustand: Live öffnet mit Steuerleiste; AppNav.openGuide öffnet den Guide; Standard-Bildformat aus Einstellungen (PlayerScreen.kt:133-174)
- [ ] Steuerleiste blendet nach AppSettings.hideSec ohne Eingabe aus (nicht bei Panel/Liste/Guide, nicht bei pausiertem VOD) (PlayerScreen.kt:1116)
- [ ] Fokus beim Öffnen: Panel > Guide > Kategorien > Liste > Steuerleiste (letzter Panel-Knopf, ggf. Suchleiste, sonst erster Knopf) > Wurzel; bis 12×70 ms Wiederholung (PlayerScreen.kt:1125)
- [ ] Senderliste schließt nach 15 s, Guide nach 180 s (PlayerScreen.kt:1146-1149)
- [ ] Sleep-Timer pausiert und meldet „Sleep-Timer" (PlayerScreen.kt:1152)
- [ ] ON_PAUSE: Pause, Fortschritt speichern, Decoder nach Verzögerung freigeben, beim Zurückkehren fortsetzen (PlayerScreen.kt:912-957)
- [ ] Ende: nächste Archivsendung sonst Live; nächste Folge bei Auto; sonst zurück (PlayerScreen.kt:657)
- [ ] Auto-Weiter wenn Rest ≤ 700 ms; „Nächste Folge"-Karte unter 30 s Rest
- [ ] Vorschau-Player wird übernommen (PlayerHandover, PlayerScreen.kt:110)

### Tasten (PlayerScreen.kt:1198-1311)
- [ ] Ohne Overlay: Links = Senderliste (Live) / zurückspulen; Rechts = TV-Guide (Live) / vorspulen
- [ ] OK: erst „Nächste Folge"-Karte, dann Skip, dann Live: Steuerleiste; VOD: Scrub bestätigen, innerhalb 1,5 s nach Spulen weiterspielen, sonst Play/Pause (Pause öffnet Leiste)
- [ ] OK lang (Live, ohne Overlay, nicht Archiv/Boomer) = letzter Sender (PlayerScreen.kt:167)
- [ ] Hoch/Runter Live = Sender wechseln (Richtung nach LiveSettings.upIsNext); VOD: Hoch = Leiste mit Fokus auf Suchleiste, Runter = auf Knöpfe
- [ ] Menü = Steuerleiste
- [ ] Gehalten Links/Rechts im VOD ohne Leiste = schnelles Spulen (Turbostufen bei 300/220 ms Lücke); Spulen wird nach 450 ms angewendet (PlayerScreen.kt:1059)
- [ ] MediaPlayPause/Leertaste, MediaPlay, MediaPause; FF/Rew spulen VOD bzw. im Live-Puffer mit ±s-Flash
- [ ] MediaNext/Prev und Kanaltasten: Live zappen (Kanaltasten unabhängig von upIsNext); Archiv nächste/vorige Sendung (ohne nächste → Live); VOD Folgen
- [ ] Ziffern Live: bis 4, OK bestätigt, sonst nach 1,8 s; „0" allein = letzter Sender; VOD ohne Leiste: Ziffer = Sprung n×10 % mit Flash
- [ ] Boomer Live: nur Links/Rechts/MediaPrev/Next zappen, alles andere verschluckt

### Touch (PlayerScreen.kt:1383-1411, PlayerTouchLogic.kt:17)
- [ ] Tippen: Leiste an/aus, Panel zu, Senderliste zu (nichts bei Guide und Boomer)
- [ ] Doppeltippen Drittel: links/rechts VOD spulen, Live im Puffer sonst zappen; Mitte Play/Pause; Boomer Seiten zappen
- [ ] Keine Wischgesten (Lautstärke, Helligkeit, Zappen)

### Steuerleiste
- [ ] Live: Anfangsfokus erster Knopf (Zurückspringen falls vorhanden); Runter schließt; Unterzeile zeigt Name des fokussierten Knopfs
- [ ] Live-Knöpfe konfigurierbar (Reihenfolge/Sichtbarkeit, `ipvio_playerbtns`): „Zurück zu Live", „Aufnehmen"/„Aufnahme beenden" (mit Flash), „Von Anfang an" („Kein Programm bekannt"), „Archiv: verpasste Sendungen", Favoriten, „Audio & Untertitel", „Qualität", „Score-Overlay", „Bildformat", „Zusatzbild", „Extern öffnen"; „Einstellungen" immer
- [ ] VOD: Suchleiste Runter → Knöpfe, Knöpfe Hoch → Suchleiste, Knöpfe Runter schließt; Links/Rechts auf Leiste springen
- [ ] VOD-Knöpfe: voriges, −s, Play/Pause, +s, nächstes; rechts „Zurück zu Live" + Archiv, „Audio & Untertitel", „Folgen" (bei >1), „Einstellungen"
- [ ] Nach Schließen eines Panels kehrt der Fokus auf den öffnenden Knopf zurück (lastPanel); Menü merkt die Zeile (menuSel)

### Panels
- [ ] Links = Elternpanel nur mit leftBack, Rechts wird verschluckt; PPanelRow mit Chevron: Rechts öffnet Untermenü (PlayerControls.kt:385-406)
- [ ] Spurenpanel: Anfangsfokus erste Audiospur; Links schließt, Rechts wechselt zu Untertiteln
- [ ] Folgen: Fokus auf aktueller; Rechts/FF/Kanal runter = +50, Rew/Kanal hoch = −50 (PlayerPanels.kt:172)
- [ ] Untertitel geladen: Hinweis „Untertitel geladen: …", alle Panels zu

### Senderliste (PlayerLive.kt:162)
- [ ] Anfangsfokus aktueller Sender; Rechts schließt (bzw. Kategorien); Links öffnet Kategorien
- [ ] Pillenreihe: Runter → Liste, Links auf erster → Kategorien, Rechts auf letzter → schließen
- [ ] OK = ansehen; OK lang = Favorit an/aus mit Toast (bei eigenen Listen ChannelMenu); Menü = ChannelMenu; Kategorie OK halten = Kategorie-Favorit
- [ ] Gehaltenes Hoch/Runter gedrosselt; Zuletzt-gesehen (10, OK lang entfernt, PlayerLive.kt:439)
- [ ] Liste gefiltert nach Kategorie/Liste des Zap-Kontexts (PlayerScreen.kt:222)

### TV-Guide (PlayerGuide.kt)
- [ ] Anfangsfokus Zelle des laufenden Senders
- [ ] Zurück: Sendung → Senderzelle → Kategorie → schließen (220-229)
- [ ] Links in Kategorien schließt; Links auf Senderzelle → Kategorien; Rechts auf Senderzelle → laufende Sendung; Links auf erster sichtbarer → Sender
- [ ] Hoch/Runter springt am Rand um (nur bei neuem Druck), gehalten ca. 9/s (413)
- [ ] Medien FF/Rew = ±1 Tag; „Jetzt" zurück zu jetzt und laufendem Sender
- [ ] OK Sender: mit Vorschau erst Vorschau, zweites OK spielt (444); ohne Vorschau direkt
- [ ] OK Sendung: Zukunft = Erinnerung an/aus (Toast, ggf. Berechtigungsfrage), Vergangenheit mit Archiv = abspielen, sonst Sender
- [ ] Gemerkt: Zoom, Zeilenhöhe, Vergangenes (`ipvio_guide` zoom, row, past); Tage rückwärts laut Anbieter, 2 vorwärts
- [ ] Touch: horizontales Ziehen verschiebt Zeit, Kategorie antippen

### Guide-Suche, Archiv-Panel, Zusatzbild
- [ ] Suche: Fokus Tastatur/Feld nach 150 ms, 250 ms Entprellung; auf Touch „Schließen"
- [ ] Archiv: Links/Rechts wechselt Spalte, Links in „Sender" schließt, Zurück schließt; Anfangsfokus laufende/neueste Sendung; Tippen wählt
- [ ] Zusatzbild: Geteilt oder Bild-in-Bild, Ecke/Größe/Ton gemerkt (`ipvio_dual` split, size, corner, audio); Ton-Wahl und Tausch über Menü

### Mehrfachansicht, Bildschirmrand
- [ ] Mehrfachansicht: OK = Ton auf Kachel, OK lang = Sender wählen; Start verzögert 400 ms; Anfangsfokus nicht explizit gesetzt (unbestätigt)
- [ ] Bildschirmrand: Links/Rechts Seitenrand, Hoch/Runter oben/unten (0–10 %), OK speichert, Zurück bricht ab

### Hub-Rahmen und Fokus
- [ ] Aus der Seitenleiste Fokus auf gewählten Reiter (SportHub.kt:209)
- [ ] Runter vom Reiter auf den gewählten Sport-Chip; Hoch aus dem Inhalt auf den gewählten Reiter
- [ ] Zurück im Inhalt → Reiter; auf „Alle Sportsender" erst → Reiter „Sender"; in der Reiterzeile übernimmt Home (SportHubLogic.kt:42; SportHub.kt:216)
- [ ] Detailseite: Zurück schließt nur oberste, Fokus nach 120 ms auf Auslöser (SportUi.kt:135)
- [ ] Reiter, Sportart, „Nur Favoriten", Spielplantag, Archivtag bleiben für die Sitzung (nicht gespeichert); Startreiter aus Einstellungen (SportHub.kt:122-149)
- [ ] Offene Seiten werden nach Wiedergabe wiederhergestellt (HubMemory.keep, SportHub.kt:103, 156)

### Hub-Reiter
- [ ] OK auf laufendem Spiel mit Sender startet ihn, sonst Match Center (SportHub.kt:115); Live: OK lang = Match Center
- [ ] Held: „Live ansehen" (nur mit Sender) und „Match Center"
- [ ] Spielplan: OK = Match Center; Menü oder OK lang (Touch: lang tippen) = Erinnerung nur für nicht begonnene Spiele, Toast „Erinnerung gesetzt/entfernt"
- [ ] Sender-Reiter: OK auf Kachel/Zeile spielt; Menü/OK lang = Erinnerung zur Sendung
- [ ] Archiv: OK spielt Sendung ab Beginn aus dem Archiv (SportArchive.kt:172-176)
- [ ] Ligen: OK Kachel = Liga-Center, OK Tabellenzeile = Team Center (nur Teamsport)
- [ ] Favoriten: OK Karte = Team Center; OK auf Sportart schaltet Favorit
- [ ] Alte Seite: Anfangsfokus „Alle"; OK Spiel startet ersten passenden Sender, sonst Toast „Kein Sender gefunden. Lange drücken zum Korrigieren." + Dialog; lang = Sender korrigieren
- [ ] Fußhinweise („OK: …", „Menü: Erinnern") nur auf TV

### Detailseiten, Watch, Overlays
- [ ] Anfangsfokus: Match/Liga/Team erster Tab; Watch „Sender zuordnen"; Spieler Fallback „Zurück"
- [ ] Match Center aktualisiert alle 30 s solange live
- [ ] Watch: OK auf Treffer spielt, Liste dient als Zap-Liste; Zuordnung wird gespeichert
- [ ] Hinweis-Popup 9 s, OK (TV) / Tippen (Touch) springt zum Sender, abschaltbar (`jump`)
- [ ] Score-Overlay: Spiel im Match Center anpinnen (max. 4, fertige werden entfernt)
- [ ] Schnelleinstellungen: Fokus erste Zeile, Zurück schließt, „Alle Einstellungen" öffnet Einstellungen > Sports Hub

## Kleine Bildschirme

**Feste Breiten über ca. 500 App-dp (360 dp Hochformat):**
- TracksPanel 680 dp (PlayerPanels.kt:51), SubSearch 640 dp (SubSearchUi.kt:34), Folgen 520 dp (PlayerPanels.kt:172), ArchivePanel mind. 600 dp (PlayerArchive.kt:62), PiP 520 dp (DualView.kt:160)
- Senderliste 300+430 dp (PlayerLive.kt:162); TV-Guide feste Spalten 206+208 dp und volle Kopfzeile (PlayerGuide.kt:346, 652)
- VOD: Titel mit 360 dp rechtem Abstand (PlayerScreen.kt:1561), Knopfzeile mit bis zu 8 Knöpfen ohne Scroll (1765-1823); Untertitel-Vorschau end 480 dp (1514)
- Hub: Übersicht Held neben 248-dp-Panel mit je 48 dp Seitenrand (≈144 dp für den Helden, SportHub.kt:426); LiveRow/ScheduleRow ≈490 dp Festanteil (SportUi.kt:419-455, 1039-1068); Archivzeile 477 dp (1096-1112); Sendungszeile 415 dp (769-776); 4er-/6er-Raster; Statistik-/Aufstellungsspalten (SportLeague.kt:817-823; SportMatch.kt:428); Liga-Tab zweispaltig; SportTab-Seitenspalte; Spielerseite 300 px
- Touch-Mindesthöhe 48 reale dp (≈67 App-dp) sprengt feste Höhen: „Heute für dich" (3 Zeilen in 189 dp) und Held-Knöpfe werden wahrscheinlich abgeschnitten (SportHub.kt:426-487; SportUi.kt:537, 863) – unbestätigt, nur gerechnet

**Nur per Fernbedienung erreichbar:**
- Bildschirmrand einstellen (FitCalibration.kt:40)
- Ziffern-Sendereingabe, „letzter Sender" per OK lang (Menüeintrag „Letzter Kanal" existiert), VOD-Prozentsprung
- 50er-Sprung in „Folgen"; FF/Rew ±1 Tag im Guide (Ziehen ersetzt es teilweise)
- Ansonsten haben lange Drücker (Favorit, Erinnerung, Korrektur) eine Lang-Tipp-Entsprechung

**Falsche Hinweistexte auf Touch:** Tastenhinweis Live-Leiste (PlayerScreen.kt:1734), Guide-Legende (PlayerGuide.kt:456), „label (OK)", „Zurück mit der Zurück-Taste", „Links = zurück" in Panels.

**Insets, Orientierung, Rotation:**
- Systemleisten auf Telefon/Tablet app-weit ausgeblendet, per Wisch kurz sichtbar (MobilePrefs.kt:46-59); Wurzel polstert nur den Displayausschnitt (MainActivity.kt:155) → Video wird um den Ausschnitt verkleinert
- Kein `imePadding` und kein `windowSoftInputMode` gefunden: Systemtastatur kann Suchfelder/Treffer verdecken (unbestätigt)
- Dialoge sind eigene Fenster; ob sie im Vollbild bleiben und den Ausschnitt beachten: unbestätigt
- Manifest behandelt orientation/screenSize selbst (AndroidManifest.xml:47): Drehen startet den Player nicht neu. Der Player erzwingt keine eigene Ausrichtung; es gilt die App-Einstellung. Layout des Players reagiert nicht gesondert auf Hochformat
- Kein Android-Bild-in-Bild (kein supportsPictureInPicture im Manifest)

## Sport-Daten

**Quelle:** inoffizielle ESPN-Adressen (site.api.espn.com, site.web.api.espn.com), ohne Schlüssel (SportData.kt:17-20, 419-423). Scoreboard je Liga, `summary` je Spiel, `standings`, `statistics` (Torjäger), Team-Endpunkte (Info, Spielplan, Kader, Statistik), Athlet, News. Streams liefert ESPN nicht; Abspielen nur über eigene Sender (SportWatch.kt:45-51).

**Sportarten (SportData.kt:60-65):** Fußball, Basketball, NFL, NHL, Tennis, Formel 1, MLB, UFC, Cricket, Golf, Tischtennis, Rallye. Arten: Team, Tennis, Rennen, Kampf, Golf, Cricket. Zusatzligen standardmäßig aus, Pfade laut Code ungeprüft (68-102).

**Felder:**
- Spiel: Liga, Start, Status (0/1/2), Detailtext, Uhr, Periode, Abschnittsergebnisse, Ort, Notiz, TV-Sender (nur Text), Turniergruppe, Ende (SportData.kt:29-44)
- Team: Name, Kurzname, Kürzel, Logo, Stand, Sieger, Bilanz, Farbe, ID (22); Einzelereignis: Position, Name, Flagge, Wert (26)
- Match-Details nur Teamsport: Statistik, Aufstellungen/Spielerwerte, Ereignisse, Kommentar, Zuschauer, Bericht, Direktvergleich, Form (SportMatch.kt:39-53, 188)
- Tabellen je Sportart mit eigenen Spalten (SportLeague.kt:86); Leader nur Teamsport, max. 25 (160); Team: Bilanz, Platz, Punkte, letzte/nächste 20, Kader, Trainer, Statistik, Stadion (183-186); Spieler: Fakten + Saisonwerte; News: Titel, Text, Bild

**Senderabgleich:** 1. Handzuordnung, 2. TV-Guide (±3 h bzw. läuft/mehrtägig), 3. Sendername; Rennen/Golf/UFC über Muster (SportWatch.kt:91-289). Sportsender per Kategorie-/Namensmuster (SportLogic.kt:29).

**Aktualisierung:** Hub-Feed je Liga 30 s live (Golf/Cricket 60, UFC 45), 60 s bei Anstoß ≤15 min, sonst 180 s (SportHub.kt:79-90); Cache 40 s (fremder Tag 300 s); Guide-Scan alle 60 s geprüft, neu nach 30 min (SportWatchLogic.kt:53); Spielplan lädt nur bei Tag-/Ligenwechsel; alte Seite 45/180 s; Tabellen 5 min, Leader/News/Spieler 10 min, Team 2 min, Details 25 s; Hinweise 30 s live/60 s (SportAlerts.kt:226), nur bei laufender App.

**Gespeichert (je Profil, `Profiles.sp`):**
- `ipvio_sportfavs`: k (normalisierte Teamnamen)
- `ipvio_sporthub`: l, s, t, p (Ligen, Sportarten, Teams, Spieler)
- `ipvio_sportfix`: m (Spiel → Sender-ID)
- `ipvio_sportleagues`: off, seed
- `ipvio_sportalerts`: on, delay, mini, mpos, msize, mnames, mtime, mlayout, pinned, mutedGames, mutedTeams, reminders, remindersOn
- `ipvio_sportset`: jump, hideResults, start, hidden (Reiter-Indizes 0–7, Archiv = 7; SportHubLogic.kt:5-16)
- `sport_live` in den allgemeinen Einstellungen (General.kt:185, 238)

**Fehlerfälle:** Bei Fehler letzter Stand, `lastOk`/`lastError` („HTTP 503", Ausnahmename) (SportData.kt:145-148, 462-477); Warnzustand mit „Erneut versuchen"; alte Seite: „Ergebnisse gerade nicht erreichbar …"; unvollständige Einträge werden übersprungen. Teamdaten: alle Aufrufe fehlgeschlagen → alter Stand oder leer. Erster Start: bis ca. 13 s ohne Sendertreffer, so lange kein „Kein Sender"-Text (SportHub.kt:227, 392-398).

**Struktur:** Übersicht · Live · Spielplan · Archiv · Ligen · Teams · Favoriten · Sender (mit Unteransicht „Alle Sportsender"); darüber Seiten Match Center, Liga-Center, Team Center, Spieler, Live ansehen.

## Auffälligkeiten

**Mögliche Fehler (nur gelesen, nicht reproduziert):**
1. „Alle zeigen"/„Spielplan"/„Im Archiv ansehen" u. a. rufen `goTab` ohne Prüfung ausgeblendeter Reiter auf: Inhalt eines ausgeblendeten Bereichs erscheint, kein Reiter trägt den Fokus-Requester (SportHub.kt:158, 439-484).
2. Spielerseite: `first` wird übergeben, aber an kein Element gehängt; Anfangsfokus hängt am Fallback (SportLeague.kt:930-932; SportUi.kt:153-156). Ob der Fallback greift: unbestätigt.
3. GuideSearch.kt:140 definiert eine eigene `Modifier.fillMaxWidth()` = feste 720 dp und überschattet Compose (Wirkung unbestätigt).
4. Senderliste ohne Leerzustand (PlayerLive.kt:162): Fokus evtl. verloren (unbestätigt).
5. Spielplan lädt laufende Spiele nicht selbst nach; nur `SportFeed.latest` aktualisiert heutige Spiele (SportHub.kt:557-576).
6. „Das Bild hat schon das Format des Fernsehers" und „Zurück-Taste" auch auf Telefon.
7. Teams-Reiter, „Keine Liga aktiv.": der Text nennt „Sender" → „Ligen" (SportLeague.kt:521); die Ligenwahl liegt aber nur in „Alle Sportsender" → „Meine Teams" (SportTab.kt:287) und in den Einstellungen.
8. Mini-Spielstand, Popup (bottom 48 dp) und Player-Overlays teilen keine Kollisionsregeln (SportAlerts.kt:244, 282).

**Schwer änderbare Kopplungen:**
- PlayerScreen.kt (2110 Zeilen): Zustände, Tasten, Timer, Wiedergabelogik und Layout in einer Funktion; Panels teils inline. Redesign braucht sorgfältiges Herauslösen; Player ist geschützter Bereich (CLAUDE.md §5).
- Fokuslogik hängt an konkreten Elementen (firstFocus, focusSeek, lastPanel, menuSel; ContentFocus.req im Hub) – Layoutänderungen können Fokus brechen.
- Zurück-Reihenfolge und Tastenverhalten sind auf die heutige Overlay-Struktur zugeschnitten.
- Hub-Seiten sind Dialoge übereinander (eigene Fenster), Fokusrückgabe per Verzögerung (120 ms).
- Hub mischt zwei Designgenerationen (dpx/spx mit Design.k und feste dp/sp) sowie doppelte Bausteine (3 Tab-Arten, 3 Tabellen, 3 Symbolsysteme).
- UI-Code enthält Geschäftslogik (Sortierung/Abgleich in Composables: SportTab.kt:87-177, SportArchive.kt:83-127, SportAlerts.run in SportAlerts.kt:178).
- Deutsche Texte sind Schlüssel: neue oder geänderte Beschriftungen erfordern Wörterbucheinträge und Freigabe.
- Reiter-Indizes und SharedPreferences-Schlüssel sind geschützt.
