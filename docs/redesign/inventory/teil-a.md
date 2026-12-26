# Bestandsaufnahme Teil A: App-Rahmen und Stöbern

Stand: 2026-12-21, Branch `redesign`. **Alles stammt aus dem Lesen des Codes.** Nichts wurde gebaut, getestet oder auf einem Gerät gesehen. Pfade relativ zu `app/src/main/java/com/ipvio/stream/`. „unbestätigt“ = nicht sicher aus dem Code belegbar.

UI-Technik: Kotlin, Jetpack Compose ohne material3, keine ViewModels. Zustand liegt in Composables und Singletons (`SearchState`, `Billboard`, `ViewLive` u. a.). TV-Maße laufen über eine Dichte-Skalierung (`MainActivity.kt:375,388`; `dpx()/spx()` in `DesignK.kt:23,26`).

Tab-Nummern: 0 Start, 1 Filme, 2 Serien, 3 Live, 4 Suche, 5 Einstellungen, 6 EPG, 7 Favoriten, 8 Meine Liste, 9 Verlauf, 10 Sport, 11 Downloads, 12 Archiv, 13 Discover.

## Bildschirme

„Telefon: TV-Layout“ heißt: kein eigenes Layout, nur Touch-Anpassungen.

| Bildschirm | Zweck | Hauptelemente | Zustände | Quelle | UI-Probleme | Stand TV | Stand Telefon/Tablet |
|---|---|---|---|---|---|---|---|
| App-Rahmen | Navigation, Startablauf, Overlays | Verzweigung Player > Person > Detail > Stöbern > Kategorien > Playlist hinzufügen > Discover-Einrichtung > Boomer > Suche > Downloads > Discover > Home-Tabs | Profilwahl beim Start; Fortsetzen letzter Sender/Titel; fester Startsender | `MainActivity.kt:371,497,1045-1125` | Navigation ist eine `when`-Kette mit vielen Flags | Haupt-Layout | TV-Layout, Querformat vorgegeben |
| Overlays global | Meldungen über allem | Handy-Fernbedienung (QR), EPG-Auswahl, Neuigkeiten, Ansicht-Live-Leiste, Metadaten-Badge, Erinnerungskarte, Toast, Inhaltsauswahl, Update, TLS-Zustimmung, Sport-Alarm (OK springt zum Sender) | Erinnerung schließt nach 60 s | `MainActivity.kt:186,404-412,1131-1145` | Kein einheitliches Overlay-System | ja | ja |
| Seitenleiste | Hauptmenü | Icons (Canvas), Beschriftungen, TV unten „Handy-Suche“ | Position Links/Rechts/Oben; eingeklappt/aufgeklappt bei Fokus; Downloads nur wenn vorhanden; Discover abgedunkelt/gesperrt | `Sidebar.kt:221,252,317-365` | Auf Telefon dieselbe Leiste, keine Bottom-Navigation | ja | Leiste ohne Handy-Suche |
| Kopfzeile | Suche, Bereichs-Tabs, Status | Suchfeld „Suche nach Sendern, Filmen, Serien …“, Tabs „Kategorien“/„Top bewertet“/„Neu hinzugefügt“/„Alle Filme/Serien“ + Importlisten, Playlist-Wahl (ab 2), Uhr, Neu laden, Glocke, Profil | Glocken-Popup („Keine Benachrichtigungen“, Update, neue Folgen, Erinnerungen); DEMO-Badge; schrumpft stufenweise | `Header.kt:64,152,177,316,411` | `ViewButton` „Ansicht“ ist toter Code (`Header.kt:246`) | ja | linke Gruppe horizontal scrollbar |
| Start (Home) | Einstieg | Slideshow („Jetzt ansehen“, „Mehr Infos“/„Zur Liste“), Kacheln, Reihen, „Alle anzeigen“, „Startseite anpassen“ | `PlaylistLoadingOverlay`; Skelett; Fehler „Die Playlist konnte nicht geladen werden“ („Erneut versuchen“, „Playlist hinzufügen“); „Alle Sprachen dieser Playlist sind ausgeblendet“; „Noch keine Sender“; Teilstand aus Snapshot; Nachlade-Balken; Modus „Klassisch“/„Große Vorschau“; Ruhemodus mit Trailer | `HomeScreen.kt:350,1063-1180` | Sehr große Datei; Logik in Composables | Haupt-Layout | TV-Layout mit Touch-Rücktaste und Long-Press |
| Billboard-Vorschau | Großbild zum fokussierten Titel | Backdrop (vorberechnet), Infozeile, optional Trailer oder stumme Live-Vorschau | nach ca. 300 ms Fokusruhe | `Billboard.kt:115,188`; `LivePreview.kt:60`; `TrailerPreview.kt:89` | Fokusgetrieben, ohne Fernbedienung kaum sinnvoll | ja | Verhalten per Touch unbestätigt |
| Schnellmenü Titel | Aktionen ohne Detailseite | Favorit, Meine Liste, Gesehen | offen/zu | `HomeQuickMenu.kt:18` | Nicht sichtbar angekündigt | OK lang/Menü | Long-Press |
| Favoriten sortieren | Reihenfolge ändern | „Nach oben/unten verschieben“, „An den Anfang verschieben“, „Aus Favoriten entfernen“ | Fokus folgt der Karte | `FavReorder.kt:66` | dito | ja | Long-Press teils |
| Favoriten (Tab 7) | Favoriten | Kartenreihen | leer „Noch keine Favoriten“ → „Zu Live TV“ | `HomeScreen.kt:1230` | Leertext nennt „OK gedrückt halten“ auch auf Touch | ja | TV-Layout |
| Meine Liste (Tab 8) | Merkliste | Raster | leer „Noch nichts in deiner Liste“ → „Filme entdecken“ | `HomeScreen.kt:1260` | – | ja | TV-Layout |
| Verlauf (Tab 9) | Zuletzt gestartet | Reihen/Raster | leer „Noch nichts angesehen“ | `HomeScreen.kt:1283` | – | ja | TV-Layout |
| Stöbern (Filme/Serien) | Gefiltertes Raster | Titel, „N Titel“, Filter-Pillen (Sortierung 10 Werte, Rating, Jahr, Kategorie, Genre, Land, Sprache, Quelle, „Zurücksetzen“), aktive Chips, Ansicht Raster/Kino, Titel pro Zeile | Skelett; „Lade …“; „Keine Treffer“/„Filter zurücksetzen“; „Neue Infos · aktualisieren“ | `BrowseScreen.kt:444,625-750` | „Zurück = Filter“ auch auf Touch sichtbar, falls Zweig nicht ausgeblendet (unbestätigt, `:631`) | ja | TV-Layout; Back verlässt sofort |
| Jahr-Popup | Jahresfilter | Jahresraster, „Älter“, „Von“/„Bis“ mit Ziffernblock, Jahrzehnte, „Anwenden“/„Abbrechen“ | 2 Unteransichten | `BrowseScreen.kt:201,284` | Eigener Ziffernblock auch auf Touch | ja | TV-Layout (300 dp) |
| Kino-Ansicht | Reihe oben, Detail unten | Kartenreihe + eingebettete Detailseite | offen/zu; Hinweis „Runter für …“/„Tippen für …“ | `BrowseScreen.kt:826-896` | Zwei Ebenen in einem Bild, eng auf Telefon | ja (Standard) | TV-Layout |
| Live TV | Sender nach Kategorien | 3 Spalten: Kategorien, Senderliste, Jetzt-Panel | Spezialeinträge (Playlist, Quelle, „Mehrfachansicht“, TV-Guide, „Sender suchen“, Start, „Favoriten“, eigene Listen, „Neue Senderliste“, Alle Sender, Aufnahmen, Genres, Anbieterkategorien, Ausgeblendete) | `LiveTab.kt:117,402-440,603-715` | 270 dp + 0,9 + 1,1 Gewicht: auf Telefon hochkant unbrauchbar | ja | TV-Layout |
| Live „Start“ | Übersicht | Reihen „Zuletzt gesehen“, „Favoriten“, Genres | leer → Reihe entfällt | `LiveTab.kt:985-1018` | – | ja | TV-Layout |
| Live Leerzustände | – | Text | „Noch keine Favoriten“, „Keine Treffer“, „Diese Liste ist noch leer“, „Keine Sender“; ohne Live-Inhalt ein fest englischer Satz „There are no live channels. …“ | `LiveTab.kt:647,654` | Englischer Text ohne deutschen Schlüssel (in jeder Sprache englisch: unbestätigt) | ja | ja |
| Menü Kategorie (Live) | Verwalten | Favorit, „Kategorie ausblenden“, „Privat machen“/„Nicht mehr privat“, Verschieben, Sortieren („Anbieter-Reihenfolge“, „A–Z“, „Eigene Reihenfolge“); Genre-Menü; Listen-Menü „Umbenennen“/„Liste löschen“ | schwebende Kategorie beim Verschieben | `LiveTab.kt:549-591` | Sehr lange Aktionsliste | ja | ohne Hoch/Runter-Verschieben |
| Menü Sender | Senderaktionen | Qualitätsvarianten, „Zu Favoriten“, Verschieben, Listen, „Neue Senderliste …“, „Als Startsender festlegen“/„Startsender entfernen“, „TV-Guide wählen …“ | – | `LiveTab.kt:921-945` | Nur per OK lang/Menü/Long-Press | ja | Long-Press |
| Namensdialog | Liste anlegen/umbenennen | Eingabe + eigene Tastatur bzw. Gerätetastatur | – | `LiveTab.kt:754` | 520 dp breit; keine IME-Insets | ja | zu breit hochkant |
| Liste befüllen/löschen | Eigene Listen | „Sender hinzufügen“, „Umbenennen“, „Liste löschen“ (Bestätigung), Modus „Fertig“ | Hinzufügemodus | `LiveTab.kt:608-643` | Modus schwer erkennbar (unbestätigt) | ja | TV-Layout |
| Erinnerungskarte | Sendung beginnt | Text, Buttons | 60 s | `LiveTab.kt:954` | – | ja | ja (max 760 dp) |
| Detail Film | Infos, Abspielen | Backdrop, Titel, Meta, Ratings (IMDb/RT/TMDB/MDBList), „Mehr lesen“/„Weniger“, „Abspielen“/„Erneut abspielen“/„Fortsetzen · N Min“, „Von vorn“, „Meine Liste“, „Zu Favoriten“, „Trailer“, „Extern“, „Gesehen“, „Herunterladen“, „Aus „Zuletzt geschaut“ entfernen“, „Wiedergabe-Optionen“, Regie, Besetzung, „Ähnliche Titel in deiner Playlist“, TMDB-Hinweis | Trailer läuft/pausiert; Auto-Trailer nach 2 s (nur TV) | `DetailScreen.kt:170,556-680` | Sehr viele gleichrangige Buttons | ja | gleiche Seite, Zeilen brechen um (`:1135`) |
| Detail Serie | Staffeln/Folgen | TV zweispaltig: Staffel-Chips, Folgenpanel, „Als Nächstes“, „Mehr anzeigen“; Touch/eingebettet: Staffelspalte + Folgen; „Zu Folge springen“ (Feld „Folgennummer“), „Folgen wählen“, „Staffel laden“ | „Folgen werden geladen …“; Fehler mit „Erneut versuchen“/„Zurück“, bei Stalker mit Portal-Rohantwort | `DetailScreen.kt:107,143-152,327,697-727,987,1143,1313` | Zwei getrennte Layoutpfade | ja | eigener Zweig |
| Dialog Gesehen | Staffel/Serie markieren | 2 Optionen | – | `DetailScreen.kt:1115` | 560 dp fix | ja | zu breit hochkant |
| Trailer-Popup/-Dialog | Trailer abspielen | „In der App abspielen“/„Mit YouTube öffnen“; Vollbild-WebView, „Im YouTube öffnen“ fokussiert | mehrere Ladewege, je 10 s; externer Fallback | `TrailerDialog.kt:64` | – | ja | ja |
| Personenseite | Filmografie | linke Profilspalte, Tabs „Übersicht“/„Filmografie“, Chips Alle/Filme/Serien, Raster, „Nicht in der Playlist“ | Laden; „Infos konnten nicht geladen werden.“ | `CastUi.kt:128-286` | 380 dp feste Spalte | ja | Spalte scrollt per Touch, sonst TV |
| Suche | Suche über alles | links Feld, Treffer „{0} Treffer in {1} Kategorien“, „Vorschläge“/„Letzte Suchen“, eigene Tastatur („Leer“, „Handy“, Mikro, „Alles löschen“); rechts Hero („Details“, „Merkliste“), 6 Kacheln, Reihen | leer/Startzustand, „Suche …“, „Keine Treffer“, Portal-Fortschritt, TMDB-Schlüssel-Hinweis, „Alle Treffer zeigen“, „Sports Hub öffnen“ | `SearchScreen.kt:165,386-520,943,1011` | 601 px feste linke Spalte (Entwurfsmaß) | ja | Gerätetastatur, sonst TV-Layout |
| Dialog Suchverlauf | Alle Begriffe | Chips, „Verlauf löschen“ | – | `SearchScreen.kt:483-495` | 620 dp fix | ja | zu breit hochkant |
| Discover Start | Einführung | „Was schauen wir heute?“, 7 Poster, „Los geht's“, „Wie zuletzt“ | – | `DiscoverFlow.kt:71,124` | – | ja | TV-Layout |
| Discover Fragen | 4 Fragen | Genre, Stimmung, Zeit, Film/Serie, Schrittleiste, „Zurück: vorherige Frage“ | – | `DiscoverFlow.kt:173,250` | Hinweistext fernbedienungsbezogen | ja | TV-Layout |
| Discover Ergebnis | 5 Vorschläge | großer Titel; „Abspielen“, „Trailer“, „Mehr davon“, „Kein Interesse“, „Meine Liste“, „Weiter“, „Neu wählen“ | „Noch keine Vorschläge“, „Nichts Passendes gefunden“ (Erweitern-Buttons), wenig TMDB-Daten, Laden, „von vorn“ | `DiscoverScreen.kt:151,353,465` | Aktionen wirken nur auf den großen Titel | ja | TV-Layout |
| Discover „Mein Profil“ | Gelerntes ansehen | „Gefällt mir“, „Gesehene Titel“, Genre-Punkte, Stimmungen, „Rückgängig“ | leer „Noch nichts.“ | `DiscoverScreen.kt:601-648` | – | ja | TV-Layout |
| Discover aus/Intro/Setup | Aktivieren | „Discover einschalten“, „Anpassen“, „Vorerst überspringen“ | ohne Schlüssel „Kein TMDB-Schlüssel“ / „TMDB-Schlüssel hinzufügen“ | `DiscoverIntro.kt:34,68` | – | ja | TV-Layout |
| Downloads (Tab 11) | Offline-Titel | nach Serie gruppiert („Folgen anzeigen“, „Zurück“), Zeilenaktionen „Abspielen“, „Pausieren“/„Fortsetzen“, „Wiederholen“, „Löschen“; „Gesamt:“ | „Keine Downloads.“; Löschbestätigung | `DownloadUi.kt:287,389,457` | Titelspalte 420 dp fix auf TV (`:345`) | ja | Titel füllt Zeile (`:403`) |
| Download-Dialoge | Auswahl | Hinweis (einmalig), „Qualität wählen“, Folgenauswahl | – | `DownloadUi.kt:52,100-188` | 560/720 dp fix | ja | zu breit hochkant |
| Archiv (Tab 12) | Catch-up | Senderspalte, Tages-Tabs, Sendungen, Beschreibung | „Kein Sender mit Archiv“, „Lädt …“, „Kein Programm bekannt“ | `ArchivePage.kt:58,81,88,148` | Senderspalte `dpx(440)` | ja | TV-Layout |
| Einstellungen > Ansicht | Darstellung | Tabs „Karten“, „Seitenleiste“, „Raster“, „Startseite“, „Kategorien“, Mini-Vorschau, „Live-Vorschau starten“ | – | `ViewSettings.kt:35-372` | Vorschau fest 400×225 dp | ja | TV-Layout |
| Ansicht-Live-Leiste | Darstellung live ändern | Leiste unten/oben, „Leiste nach oben/unten“, „Fertig“ | schwebt über der App | `ViewLive.kt:213` | – | ja | TV-Layout |
| Kategorie-Einstellungen | Seitenpanel | Sortierung, Quelle, Ansicht, Spalten, „Alle Ansichtseinstellungen“ | rechts | `CatQuick.kt:52` | 352,5 dp Panel | ja | TV-Layout |

**Nicht zugeteilt:** `CategoriesScreen.kt` steht in keinem Bereich meiner Liste (C/D-Aufträge kenne ich nicht) und wurde nicht einzeln erfasst.

## Komponenten

| Komponente | Zweck | verwendet in | Quelle | Abhängigkeiten | Varianten |
|---|---|---|---|---|---|
| Titelkarten | Film/Serie/Sender | Home, Listen, Live, Suche, Person | `HomeParts.kt:474,560,607,750,979`; `HomeScreen.kt:1437`; `CastUi.kt:236` | Coil, favKeys/menuKeys | `PosterTile`, `LandscapeCard`, `RowPosterCard`, `ChannelNowCard`, `ChannelDetailCard`, `WideCard`, `PosterCard`, `LiveCard`, `SportCard` (`SearchScreen.kt:885`), `CatTile` |
| Kartenreihe/Raster | Scrollende Reihen | Home, Suche | `HomeParts.kt:266,674,732,920`; `SearchScreen.kt:770,804` | `CenterFollow`, `PivotSpec` | eigene Reihen in Suche und Live |
| Buttons/Pillen | Aktionen | überall | `HomeParts.kt:209,239`; `SearchScreen.kt:750`; `TopTab.kt`; `Header.kt:210,228` | DS-Token | `HeroButton` doppelt (Home und privat in Suche), `PillButton`, `SmallPill`, `DetailPill`, `FilterPill`, `TopTab`, `MiniChip`, `TextLinkButton` (`DetailScreen.kt:1281`) |
| Auswahl-Chips | Wahl | Kopfzeile, Discover, Ansicht | `Header.kt:298`; `DiscoverFlow.kt:299`; `ViewLive.kt:64`; `ViewSettings.kt:91` | – | vier Umsetzungen |
| Popups/Dialoge | Auswahl, Bestätigung | Stöbern, Live, Detail, Downloads, Suche | `BrowseScreen.kt:284`; `LiveTab.kt:754`; `DetailScreen.kt:1115`; `DownloadUi.kt:100`; `SearchScreen.kt:490` | – | `OptionPopup`, `Dialog`, `Popup`, selbstgebautes Overlay; Breiten 300/520/560/620/720 dp |
| Bildschirmtastatur | Texteingabe TV | Suche, Live | `SearchScreen.kt:943,1011` | – | `SearchKeyboard`/`KbKey` und `SketchKeyboard`/`SketchKey` |
| Personenkarte | Besetzung | Detail, Suche | `CastUi.kt:41`; `SearchScreen.kt:1159` | TMDB | zwei |
| Großbild/Hero | Titel groß | Home, Suche, Detail, Discover, Live | `HomeScreen.kt:1470,1590`; `Billboard.kt:115`; `SearchScreen.kt:1080`; `DiscoverScreen.kt:465`; `LiveNow.kt:53,101` | Coil, WebView | je Bildschirm eigener Aufbau; Leistungsvarianten `BillboardBake/Surface/Perf`, `HeroBaked`, `LightBackdrop` (Schalter in Testbuilds) |
| Meta-/Bewertungszeile | Jahr, Dauer, Rating | Home, Detail | `HomeParts.kt:128,166`; `DetailScreen.kt:1266` | TMDB u. a. | zwei |
| Kategoriezeile/Senderzeile | Live-Listen | Live, Archiv | `LiveTab.kt:776,821`; `ArchivePage.kt:108,177` | favKeys/menuKeys | Live und Archiv getrennt |
| Leerzustand | Icon, Text, Aktion | Home-Tabs, Stöbern, Archiv | `HomeScreen.kt:1230,1352`; `ArchivePage.kt:81` | – | `EmptyState`, `EmptyHint`, reiner Text |
| Fokus-/Tastenmodifier | OK lang, Menü, Long-Press | überall | `Keys.kt:27,39,64,71,84` | `LONG_OK_MS`=350 | `favKeys`, `menuKeys`, `tapOrHold` |
| Uhr | Zeit | Kopfzeile, Home | `Header.kt:368`; `HomeScreen.kt:1137` | – | `ClockPill`, `ClockWidget` (Home-Zweig nicht erreichbar, da kein Block „clock“) |

## Verhalten je Bildschirm

### Global
- [ ] Start: Profilwahl wenn nötig (`MainActivity.kt:399`); letzter Live-Sender bzw. Titel wird nach Einstellung fortgesetzt (`:947-948`), fester Startsender (`:944`); im Demo-Modus nicht
- [ ] Ohne gespeicherte Playlist öffnet „Playlist hinzufügen“ (`:532`)
- [ ] Watch-Next, Erinnerungen und Intents (`onNewIntent`) öffnen den Titel (`:195,892`)
- [ ] Farbtasten als Kurzbefehle (`:173`); Home-Taste führt zur Startseite
- [ ] OK auf Sport-Alarm springt zum Sender (`:186`)
- [ ] Nach Player aus Live/Archiv: Tab Live, Fokus auf letztem Sender (nicht wenn aus Sport)
- [ ] Drehung erzeugt die Activity nicht neu (`AndroidManifest.xml:47`)

### Seitenleiste und Kopfzeile
- [ ] Leiste klappt bei Fokus auf (erst nach erstem Tastendruck)
- [ ] Menüreihenfolge und ausgeblendete Einträge aus `AppSettings.menuOrder/menuHidden`; Position/Beschriftung in Prefs `ipvio_side` (`pos`, `labels`) je Profil
- [ ] Zurück in der Leiste → Start-Tab
- [ ] Profilkreis: Profilwahl (>1 Profil), sonst Einstellungen > Profile; Glocke und Neu laden

### Start
- [ ] Anfangsfokus „Jetzt ansehen“ bis zur ersten Taste; Fokus und Reihen-Scrollstand werden wiederhergestellt
- [ ] OK auf Karte → Detail/Wiedergabe; OK lang oder Menü → Schnellmenü (Touch: Long-Press)
- [ ] Senderkarte: OK lang schaltet Favorit direkt (`HomeParts.kt:474-490`)
- [ ] „Weiterschauen“: OK lang/Long-Press entfernt, Toast „Aus „Weiterschauen“ entfernt“ (`HomeScreen.kt:1399,1424`)
- [ ] Favoriten: Verschiebemenü, Fokus folgt
- [ ] Hoch von einer Karte erreicht „Alle anzeigen“; Rückkehr auf dieselbe Pille
- [ ] Zurück (TV): laufenden Trailer stoppen → nach oben scrollen → „Jetzt ansehen“ → Seitenleiste → zweimal Zurück binnen 2,5 s („Noch einmal Zurück drücken zum Beenden“, `:881,913`)
- [ ] Zurück Filme/Serien: erst Kopf-Tabs, dann Seitenleiste; Touch: eigene Stufen (`HomeTouchLogic`)
- [ ] Slideshow wechselt nach `General.heroSec` (0/6/9/15 s), Punkteanzeige (`:1477`)
- [ ] Vorschau/Trailer nach Fokusruhe; Ruhemodus nach 3 s mit „Jetzt ansehen“/„Trailer stoppen“
- [ ] Klick im Teilstand: „Die Playlist wird noch geladen.“

### Stöbern und Kino-Ansicht
- [ ] Zurück (TV): erst Fokus auf Filter, dann verlassen; Touch: sofort (`BrowseScreen.kt:469-470`)
- [ ] Menü → Sortierfilter (`:589`)
- [ ] OK lang auf Karte → Schnellmenü
- [ ] Kino: Runter/OK öffnet Detail, Zurück/Hoch schließt (`:866`)
- [ ] Fokusindex wird wiederhergestellt; seitenweises Nachladen aus der DB
- [ ] Gespeichert: Ansicht (`ipvio_browse`/`detail2`, Standard Kino), Sprache (`BrowseLangPrefs`), Sortierung

### Live TV
- [ ] Öffnet „Start“, außer bei Rückkehr aus dem Player
- [ ] Kategorie: OK/Rechts → Liste; Links/Zurück → Kategorie (nicht Touch) (`LiveTab.kt:343-362`); Hoch/Runter läuft rundum; gehaltene Taste gedrosselt; Umschalten nach 140 ms Ruhe (`:51`)
- [ ] OK auf Sender: Wiedergabe; OK lang/Menü/Long-Press: Sendermenü (`:821-855`)
- [ ] Kategorie OK lang/Menü: Kategoriemenü; Verschiebemodus
- [ ] „Zuletzt gesehen“: OK lang entfernt
- [ ] Hinzufügemodus: Zurück oder „Fertig“ beendet
- [ ] Gespeichert: letzte Kategorie `ipvio_live`/`sel` je Profil, private nie (`:55-56`)

### Detail
- [ ] Anfangsfokus Abspielen; nach Personenseite Fokus zurück auf Besetzung/Ähnliche/Regie; nach Player zurück auf Staffel/Folge (`DetailReturn`)
- [ ] Zurück stoppt zuerst den Trailer (`DetailScreen.kt:539-541`); Tastendruck pausiert den Auto-Trailer
- [ ] Folgen: Links → Staffeln, Rechts → nächster Abschnitt; OK lang „gesehen“ umschalten; Menü → Download; Touch Long-Press → Menü (`:1143-1161`)
- [ ] „Zu Folge springen“ ab langen Staffeln
- [ ] Gespeichert: Variantenwahl je Titel, Gesehen, Folgenfortschritt, „Wiedergabe-Optionen“ offen/zu
- [ ] Spuren werden nach 1,5 s Wiedergabe gemerkt (`MediaProbe.kt`)

### Person
- [ ] Standard-Tab „Filmografie“; Zurück schließt (`CastUi.kt:129`); Titel der Playlist öffnet Detail

### Suche
- [ ] Ab 2 Zeichen, 250 ms Verzögerung (`SearchScreen.kt:319`)
- [ ] Zurück (TV): Treffer → Eingabe → Seitenleiste → Start; Touch: sofort Start (`:246,341-343`)
- [ ] Verlauf: OK lang/Menü/Long-Press entfernt; „Verlauf löschen“
- [ ] Begriff bleibt in der Sitzung (`SearchState`), Verlauf dauerhaft (`AppSettings.addSearch`)
- [ ] Geräte- oder App-Tastatur nach Einstellung (`:233`); Mikro; „Handy“ zeigt QR

### Discover
- [ ] Zurück geht Fragen/Ergebnis schrittweise (`DiscoverScreen.kt:303`); Profil schließen (`:603`); beim Einrichtungs-Intro = Überspringen
- [ ] „Wie zuletzt“ nutzt `ipvio_discover`/`last`; Hauptschalter `on`, je Profil

### Downloads und Archiv
- [ ] Zurück aus Serienansicht zur Liste (`DownloadUi.kt:324`); Löschen mit Bestätigung
- [ ] Downloads-Einstellungen: Speicherort, Auto-Löschen (Aus/14/30/90), „Nur im WLAN laden“ (`:245`)
- [ ] Archiv: Rechts/OK zu Sendungen; Touch: Tippen wählt, Long-Press Beschreibung (`ArchivePage.kt:186`); nichts dauerhaft

## Kleine Bildschirme

**Formfaktor:** `MobilePrefs.isMobile` = kein leanback/fire_tv und Touchscreen (`MobilePrefs.kt:26`); `SizeClassLogic`: nicht mobil → TV, kleinste Breite ≥ 600 dp → TABLET, sonst PHONE (`SizeClassLogic.kt:16-24`). Verzweigungen meist über `isTouch()`; Tablet und Telefon unterscheiden sich kaum.

**Ausrichtung:** Standard ist Querformat erzwungen (`SENSOR_LANDSCAPE`, Prefs `ipvio_mobile`/`landscape`, `MobilePrefs.kt:33`). Hochformat nur nach Abschalten.

**Skalierung:** Dichtefaktor bis minimal 0,72 (`MainActivity.kt:375`). Ein 360 dp breites Telefon hat dann rechnerisch ca. 500 App-dp; 16 sp wirken wie ca. 11,5 sp. Touch-Ziele 48 echte dp über `touchHeight/touchTarget`, aber nicht nachweislich überall (unbestätigt).

**Feste Maße, die hochkant brechen** (App-dp, Grenze ca. 500):
- Dialoge 520/560/620/720 dp: `LiveTab.kt:762`, `DetailScreen.kt:1118`, `DownloadUi.kt:100-188`, `SearchScreen.kt:490`
- Live 270 dp + zwei Gewichtsspalten (`LiveTab.kt:402,603,703`)
- Suche: linke Spalte 601 Entwurfs-px (`SearchScreen.kt:389`)
- Person: 380 dp (`CastUi.kt:167`); Archiv: `dpx(440)` (`ArchivePage.kt:88`)
- Downloads 420 dp (nur TV-Zweig); Panel Kategorie 352,5 dp; Vorschau 400 dp

**Nur oder primär per Fernbedienung:**
- Farbtasten-Kurzbefehle
- Verschieben mit Hoch/Runter (Touch hat stattdessen Menüeinträge/„Hoch“/„Runter“)
- Menü-Taste → Sortierfilter im Stöbern (Filter selbst antippbar)
- OK-lang-Aktionen: auf Touch per Long-Press, aber ohne sichtbaren Hinweis; Vollständigkeit je Karte unbestätigt
- Texte mit Tastenbezug auf Touch: „OK lange drücken = entfernen“, „Noch keine Favoriten“-Text

**Insets:** nur `displayCutout` bei Touch (`MainActivity.kt:155`), Systemleisten über `applySystemBars` (`MobilePrefs.kt:45`). Kein `imePadding`, `adjustResize` oder `windowSoftInputMode` im Projekt (grep ohne Treffer): Tastatur kann Inhalte verdecken.

**Drehung:** keine Neuerzeugung (`configChanges`); Layout folgt der Konfiguration. Erhalt von Scroll/Fokus beim Drehen unbestätigt.

**Wischgesten:** außer normalem Scrollen, Tippen und Long-Press habe ich im Bereich A keine eigenen gefunden (unbestätigt).

## Auffälligkeiten

### Mögliche Fehler (nur gelesen, nicht reproduziert)
1. Fest englischer Leertext in Live (`LiveTab.kt:654`).
2. Home-Zweig `"clock"` ist nicht erreichbar, weil `HOME_BLOCKS` keinen Block „clock“ hat (`HomeScreen.kt:1137`, `HomeLayout.kt:98-114`).
3. `ViewButton`/Popup „Ansicht“ in der Kopfzeile ungenutzt (`Header.kt:246`).
4. Touch zeigt Fernbedienungstexte (siehe oben).
5. Feste Dialogbreiten ragen auf Telefonen hochkant über den Rand (rechnerisch).

### Schwer zu änderende Kopplungen
- Keine ViewModels; Datenaufbereitung, Persistenzaufrufe und Fokuslogik in `HomeScreen`, `LiveTab`, `BrowseScreen`, `DetailScreen`, `SearchScreen`. Ein neues Layout muss diese Logik erst herauslösen oder mitkopieren (Änderung nur in der UI-Schicht, aber riskant).
- `MainActivity` hält Navigation als verschachtelte Zustände; keine Navigationsbibliothek.
- Fokus-Wiederherstellung über globale Objekte (`LastFocus`, `DetailReturn`, `FavFocus`, `RowStates`, `PillMemory`): jede Layoutänderung kann sie still brechen (`docs/BEHAVIOUR-REGISTER.md` beachten).
- Trailer als WebView unter Compose mit „Loch“ (`TrailerHole`): schränkt Überlagerungen und Hintergründe ein.
- Leistungsvarianten des Billboards sind eng mit dem Home-Aufbau verzahnt.
- Sichtbarer deutscher Text ist zugleich Übersetzungsschlüssel.

### Startseiten-Abschnitte und Reihenfolge
- Prefs `ipvio_homelayout`, je Profil, Schlüssel `order` (IDs, kommagetrennt) und `hidden` (`HomeLayout.kt:71-77,118`).
- IDs: `hero` („Große Slideshow“, fest), `tiles` („Kacheln“), `resume` („Weiterschauen“), `favch` („Meine Sender“), `chnow` („Live TV gerade“), `trend` („Top 10 heute“), `because` („Weil du etwas geschaut hast“), `wl` („Meine Liste“), `histlive` („Zuletzt geschaut · Live TV“), `hist` („Zuletzt geschaut“), `newm` („Neue Filme“), `topm` („Beste Filme“), `news` („Neue Serien“), `tops` („Beste Serien“), `sg` („Serien nach Genre“), `mg` („Filme nach Genre“).
- Standardmäßig ausgeblendet: `favch`, `hist`. Kacheln im neuen Home zusätzlich nur mit `General.homeTiles`; ohne Kacheln rückt `chnow` unter das Großbild (`BillboardLogic.kt:92-98`).
- Editor: OK greift/legt ab, Hoch/Runter verschiebt, „Gezeigt“/„Versteckt“, mobil zusätzlich „Hoch“/„Runter“, „Auf Standard zurücksetzen“ (`HomeLayout.kt:153-223`).
- Kacheln: Live TV, Filme, Serien, Favoriten, Meine Liste.
- Boomer-Modus hat ein eigenes Layout (`ipvio_boomerlayout`, Bereich C).
