# Inventar Bereich C: Einstellungen, Playlists, Backup, Profile, Boomer-Modus, Import

Stand: Branch `redesign`. **Nur im Code gelesen** – nichts gebaut, gestartet oder auf einem Gerät gesehen. Aussagen zum Aussehen (Überläufe, Lesbarkeit) sind aus Maßen abgeleitet und damit unbestätigt. Pfade relativ zu `app/src/main/java/com/ipvio/stream/`. Zeilen beziehen sich auf den heutigen Stand. UI-Texte stehen als deutsche Schlüssel.

Zu „Stand Telefon/Tablet“: Es gibt **keine eigenen Telefon-Layouts** für Bereich C. Telefon/Tablet nutzen dieselben Composables mit Verzweigungen über `isTouch()` / `currentSizeClass()` („angepasst“ = solche Verzweigungen vorhanden; „TV“ = keine gefunden).

**Nicht vollständig gelesen:** PlaylistStore.kt (nur Ausschnitte), Models.kt (Parser teilweise), StalkerApi.kt, XtreamApi.kt, CatalogWriter, BrowseDb*, CatalogDb (nur Schema), TransferUi.kt, VpnSettings.kt (früher nur überflogen), TlsConsent-/Update-Logik. Keine Builds, keine Tests, keine Geräteprüfung.

## Bildschirme

| Bildschirm | Zweck | Hauptelemente | Zustände (laden, leer, Fehler, Sondermodi, Dialoge) | Quelle | UI-Probleme | Stand TV | Stand Telefon/Tablet |
|---|---|---|---|---|---|---|---|
| Einstellungen (Übersicht) | 24 Seiten erreichen | Suchfeld „Suche“, Gruppen System/Konto/Inhalte/Wiedergabe/Aussehen + Fußzeile, Kacheln | Trefferliste, „Keine Treffer“ | SettingsHub.kt:53-350 | 5 feste Spalten; Seiten sind nur Nummern | vollständig | keine eigene Spaltenlogik |
| Allgemein | Start-/Verhaltensoptionen | Auswahlzeilen, Schalter, DNS- und VPN-Abschnitt | Overlay-Berechtigung fehlt | SettingsHub.kt:685-752 | sehr lange Liste, ungegliedert | vollständig | angepasst („Auf dem Handy im Querformat“) |
| Sprache & Region | Sprache, Zeit | „Sprache der App“, „Zeitformat“, „Zeitzone“ | – | SettingsHub.kt:605 | – | vollständig | wie TV |
| Ansicht | Kachel-/Listendarstellung | Tabs (selectOnFocus), Seitenvorschau 330 dp | – | DesignPreview.kt, SettingsTabs.kt | Vorschau fest rechts, von HomeScreen platziert | vollständig | Vorschau auf 360 dp nicht tragfähig |
| Design und Farbe | Stil, Farben, Schrift | Tabs Stil/Farbthema/Hintergrund/Animationen/Anzeigegröße/Bildschirm anpassen/Schriftart | Kontrastwarnung, FitCalibration (nur TV) | SettingsHub.kt:952-1135 | Innenabstand rechts 354 dp für Vorschau | vollständig | problematisch |
| Menü | Menüpunkte ordnen/ausblenden | BlockRow greifen/verschieben/schalten, „Standard-Reihenfolge wiederherstellen“ | Start (0) und Einstellungen (5) nicht ausblendbar | MenuEditor.kt | Greifmodus ist fernbedienungslogisch | vollständig | Vorschau nur TV |
| Player | Wiedergabeoptionen | Tabs Wiedergabe / Intro und nächste Folge / Uhr im Bild / Netzwerk und Bildrate / Zusatzbild / Quelle & Qualität | – | SettingsHub.kt:820-949 | sehr viele Optionen | vollständig | wie TV |
| Ton & Untertitel | Spuren, Pegel, Untertitelstil | Chips mit Vorschau | – | SettingsHub.kt:1284-1317; SettingsExtra.kt | – | vollständig | wie TV |
| Genres & Kategorien | Sprachen/Gruppen/Kategorien filtern | 4 Tabs, Entwurf, „Übernehmen“ | „Mindestens eine Sprache muss sichtbar bleiben.“, zu groß, Trefferkappung 200 | SettingsHub.kt:1346-1545 | Übernahme auch beim Verlassen | vollständig | wie TV |
| Live-TV & Guide | Guide, Listen, Archiv, Erinnerungen, Aufnahme | Schalter, XMLTV-Feld, Listen, Aufnahmen (max. 40) | „Speichern & laden“/„Neu laden“, Drive-Fehler (englisch) | SettingsHub.kt:1602; LiveSettingsUi.kt | Löschen von Aufnahmen ohne Rückfrage | vollständig | angepasste Hinweistexte |
| Playlists | Listen verwalten, Aktualisierung | Zeile je Liste (Typzahlen, Ablauf, Backup-Server), Pillen, Aktualisierungsplan | „Nicht erreichbar“, Klartext-Fallback-Hinweis | SettingsHub.kt:1651-1788 | **„Mit Handy bearbeiten“ doppelt** (1722, 1730) | vollständig | wie TV |
| Dialog „Playlist bearbeiten“ | Name, Adresse/Login, Inhalt, Aktualisierung, Ablaufdatum, Backup-Server | Felder, „Übernehmen“/„Abbrechen“, „Zur Hauptliste machen“, „Löschen“ (2× OK) | Feldfehler; Entwurf | PlaylistEditDialog.kt:45-282 | sehr lang; Mischung aus Entwurf und Sofortaktionen | vollständig | 760 dp wird auf Bildschirmbreite begrenzt, Höhe berücksichtigt |
| Dialog „Mit Handy bearbeiten“ | Adresse + Code | URL, Code, „Schließen“ (kein QR) | „… gerade nicht verfügbar. Prüfe das WLAN.“ | PhoneEdit.kt:73-105 | kein QR-Code, Seite auf Englisch | vollständig | auf Telefon fragwürdig (kein Touch-Gate) |
| Profile | wechseln, umbenennen, PIN, löschen | Zeilen, „Profil hinzufügen“ (max. 5), „Beim Start fragen: Wer schaut?“ | PinPad-Sperre | SettingsHub.kt:1790-1893; Profiles.kt | PinPad/Umbenennen erscheinen unter der Liste, kein Dialog | vollständig | wie TV |
| „Wer schaut?“ | Profilwahl beim Start | runde Avatare 110 dp | PIN-Abfrage je gesperrtem Profil (bis zu 2) | Profiles.kt:207-300 | Reihe ohne Umbruch/Scroll: 5 Profile ≈ 850 dp | vollständig | **Überlauf auf Telefon** (abgeleitet) |
| API-Schlüssel | TMDB, OMDb, OpenSubtitles, SubDL, MDBList | Handy-Eingabe `/keys`, Felder, „Speichern und prüfen“, „Schlüssel entfernen“; MDBList-Listen (10) | Prüfergebnis | SettingsHub.kt:1900-2084 | – | vollständig | wie TV |
| Jugendschutz | PIN, Erwachsenen-Inhalte, private Kategorien | PinPad (Schritte 0-5) | Falsche PIN, Sperre | SettingsHub.kt:624-682, 2189 | Hinweis PrivateCats englisch | vollständig | wie TV |
| Speicher | Cache, Verlauf, Downloads | 3 Tabs, „Leeren“, Lösch-Pillen | – | SettingsHub.kt:783 | feste Spalte 420 dp | vollständig | wie TV |
| Diagnose | Bericht | „Bericht kopieren“, „Am Handy öffnen/beenden“ (QR+Code), Logbox | – | SettingsHub.kt:1138-1274 | Label-Spalte 170 dp | vollständig | Loghöhe angepasst |
| Import & Trakt | Letterboxd/MAL-Import, Trakt | „Datei vom Gerät wählen“, „Import im WLAN starten“, „Mit Trakt verbinden“, Sync-Panel, Intervall-Chips | keine Dateiauswahl, kein WLAN, „Wird synchronisiert …“, zwei englische Texte | ListImportUi.kt:33-160 | – | vollständig | wie TV |
| Boomer Mode (Einstellungen) | einfache Oberfläche einrichten | PinPad, Reihen-Baukasten, Sender-/VOD-Auswahl, Aussehen, Vorschau, „Boomer Mode jetzt starten“ | PIN fragen/neu/bestätigen | Boomer.kt:456-547 | sehr lange Seite | vollständig | Vorschau ausgeblendet |
| Boomer: Auswahlfenster | Sender / Filme+Serien wählen | Vollbilddialog, Chips, Liste, „Fertig“ | „Noch nichts ausgewählt.“, „Hier gibt es nichts.“; Gruppen auf 300 gekappt | Boomer.kt:642-698 | keine Suche | vollständig | wie TV |
| Boomer: Startseite | große Kacheln | Überschrift, Uhr, Reihen | „Die Inhalte werden geladen …“, leer, PIN-Overlay | Boomer.kt:238-370 | siehe eigener Abschnitt | vollständig | angepasst (Langdruck Titel) |
| Boomer: Player-Einblendung | Sendername / Fehler | Pille 3 s; Fehlerbild 6 s, dann zurück | Fehler | Boomer.kt:415 | – | vollständig | wie TV |
| Startseite anpassen / Sports Hub / Discover (Einstellungsseiten) | Bereiche konfigurieren | Block-Liste; Tabs Sportarten/Wettbewerbe/Hinweise/Bereiche; Hauptschalter + Zeilen, „Profil zurücksetzen“ | Discover: Hinweis fehlender Schlüssel; Dialog „Score-Overlay“ | SettingsHub.kt (CATS 17/18/22); SportSettings.kt; DiscoverSettingsPage.kt | – | vollständig | wie TV |
| Über IPVIO Stream | Version, Update | „Systemeinstellungen der App“, Auto-Update, „Jetzt nach Update suchen“, eigene Update-Adresse | Update-Zustände | SettingsHub.kt:2085, 2151 | – | vollständig | wie TV |
| Alles zurücksetzen + Dialog | Einstellungen zurücksetzen | Rückfrage-Dialog, Fokus auf „Abbrechen“ | – | SettingsHub.kt:2109-2150 | Dialog 560 dp | vollständig | wie TV |
| Spende | Spendenweg | QR 160 dp, Text | – | Donate.kt | Hinweise englisch | vollständig | Antippen öffnet Link |
| Sicherung | Drive / Handy (WLAN) / Datei | 3 Tabs (Drive nur mit Google-Client) | Statuszeile; „Letzte Wiederherstellung rückgängig“ | BackupUi.kt:23-137; DriveUi.kt; TransferUi.kt; BackupFlowLogic.kt | Drive-Tab teils englisch („Live sync“) | vollständig | wie TV |
| Drive: Verbinden/Wiederherstellen | Code-Login, Sicherung wählen | Code + QR, Inhaltskarte, Schalter, „Wiederherstellen“ (2×) | abgelehnt/abgelaufen/falsches Passwort/ungültig; App-Neustart | DriveUi.kt:160-316 | alles inline, lang | vollständig | wie TV |
| Onboarding 1: Wege | Start ohne Playlist | „Playlist hinzufügen“, „Sicherung wiederherstellen“, „Weiter ohne Playlist“ (Demo)/„Abbrechen“ | Fortsetzen eines abgebrochenen Ladens | AddPlaylistScreen.kt:42; AddPlaylistRestoreUi.kt | – | vollständig | angepasst |
| Onboarding 2: Manuell | M3U-Link / Xtream-Login / Stalker-Portal | Felder, „Aus Zwischenablage einfügen“, „Datei vom Gerät“, „Erweitert“, Inhalts-Schalter, Backup-Server, „Hinzufügen“, Handy-Karte | „Angaben unvollständig: …“, ungültige Datei, „Sprachen wählen“ | AddPlaylistScreen.kt | TV und Touch zeigen andere Felder | vollständig | angepasst; Handy-Karte entfällt kompakt |
| QR-Großdialog | QR groß | 440 dp QR + 420 dp Spalte | – | AddPlaylistScreen.kt:572 | ~900 dp nebeneinander | vollständig | quetscht |
| Onboarding 2: Wiederherstellen | Drive / Handy / Datei | Weg-Buttons, Panels (`/restore`) | keine Datei auf Fire TV | AddPlaylistRestoreUi.kt | – | vollständig | angepasst |
| Lade-Overlay | Import-Fortschritt | Phase, „{n} Einträge geladen“, Balken 480 dp, MB/% | Doppel-Zurück (3 s), „Abbrechen“ (Touch), Hinweis nach 15 min | LoadingOverlay.kt:57-206 | nur Gesamtzahl, nicht je Typ | vollständig | angepasst |
| Sprachfrage (Intro + Auswahl) | zu große Liste | „Welche Inhalte möchtest du sehen?“, „Sprachen auswählen“/„Alles laden“, 3 Spalten | Speicherhinweis | LoadingOverlay.kt:207-355 | 3 feste Spalten | vollständig | eng |
| Inhaltswahl Schritt 1 | Sprachen wählen | Kacheln, „Laden“, „Weiter“, „Alle/Keine auswählen“, „Alles laden“, „Auf dem Handy wählen“ | „Bitte mindestens eine Kategorie wählen.“ | ContentChoiceScreen.kt:163-207 | 3 feste Spalten | vollständig | angepasst („Abbrechen“) |
| Inhaltswahl Schritt 2 | Kategorien wählen | Ordner/Kacheln, Suche, Typ-Chips, „Neue Kategorien“ | „Keine Kategorie gefunden“ | ContentChoiceScreen.kt:222-401 | 4 feste Spalten, Text 11-15 sp, sehr langer Hilfetext | vollständig | Kopf scrollt mit; 4 Spalten bei 360 dp unbrauchbar |
| Handy-Karte Inhaltswahl | QR zum Handy | QR 240 dp, Code, „Auf dem Fernseher wählen“ | wartet / Handy wählt | ContentChoiceScreen.kt:130-160 | – | vollständig | nur ohne Touch (`tv = !isTouch()`) |
| Kategorien (Filme/Serien/Live) | Kategorien ordnen, favorisieren, privat | Kopf, Suche, „Quelle“, „Sortierung“, Playlist-Pille, Liste+Raster oder Kacheln | „No category found“, Auto-Genres aus/lädt | CategoriesScreen.kt | feste Spalte 250 dp, 3 Spalten fest | vollständig | angepasste Hinweise |
| Playlist-Menü je Bereich | Liste je Bereich wählen | Popup 320 dp, Häkchen | „Wird geladen …“, Fehlerzeile | SectionPlaylistUi.kt | – | vollständig | wie TV |
| TV-Guide-Auswahl (EPG-Picker) | Sender zuordnen | Suche, „Automatisch“, „Kein TV-Guide“ | laden, leer | EpgPicker.kt | Karte 720 dp | vollständig | „Schließen“ + Scrim |
| „Mit dem Handy suchen“ | Fernsteuer-Webseite `/r` | QR 280 dp, Code | kein WLAN, Serverfehler | RemoteUi.kt:49-100 | – | vollständig | Einstieg auf Touch ausgeblendet (Sidebar.kt:319) |
| „Was ist neu“ | Neuerungen | Dialog, „OK“ | scrollt mit Hoch/Runter | WhatsNew.kt | – | vollständig | wie TV |
| Update-Dialog / Erststart-Karte | Update | „Jetzt aktualisieren“/„Später“; Karte unten rechts | CHECKING/UP_TO_DATE/AVAILABLE/OFFLINE/ERROR; Pflichtupdate ohne „Später“ | UpdatePrompt.kt; UpdateCard.kt | Karte fordert keinen Fokus | vollständig | wie TV |
| TLS-Zustimmung | unverschlüsselt verbinden | Dialog 720 dp | – | TlsConsentDialog.kt | kein expliziter Startfokus | vollständig | wie TV |
| Demo-Modus | UI ohne Playlist | Beispieleinträge, Bildblöcke | endet beim Hinzufügen | DemoMode.kt:21-80 | – | vollständig | wie TV |
| Handy-Webseiten | `/`, `/send`, `/upload`, `/epg`, `/keys`, `/edit`, `/choose`, `/listimport`, `/vpn`, `/transfer`, `/backup`, `/restore`, `/crash`, `/trakt`, `/r` | HTML vom TV-Server | 4-stelliger Code, Sperre nach 5 Fehlern (60 s), Port 8765-8775 | PhoneImport.kt:301-700; PhoneContentPage.kt; PhoneEditLogic.kt | eigener Look, teils nur Englisch; **HTTP ohne Verschlüsselung** | außerhalb der App-UI (Routen geschützt) | – |

## Komponenten

| Komponente | Zweck | verwendet in | Quelle | Abhängigkeiten | Varianten |
|---|---|---|---|---|---|
| SettingsCard / SettingsBack | Kachel, Zurück | Übersicht | SettingsHub.kt:357, 387 | DS, Fokus | 84 dp / 52 dp |
| PillButton / SmallPill / FocusButton | Aktionen | fast überall | gemeinsame Datei (Bereich D) | – | light, primary, compact, icon |
| PillRow / ChoiceButtonRow | Pillenreihen | Einstellungen / Inhaltswahl | SettingsHub.kt:405; ContentChoiceScreen.kt:409 | FlowRow | Umbruch nur Touch bzw. immer |
| ConfirmPill | Zweimal-OK | Löschen, Wiederherstellen | SettingsHub.kt:516 | 4 s Zeitfenster | „Wirklich? OK zum Bestätigen“ |
| ToggleRow | An/Aus | Einstellungen, Backup, Boomer | SettingsHub.kt:483 | max. 760 dp | mit/ohne Untertext |
| SelectRow + OptionPopup | Auswahl | Einstellungen, Bearbeiten-Dialog | SettingsHub.kt:530 | Popup | An/Aus auch als SelectRow (zwei Muster für Schalter) |
| ChoiceChip / ViewChip / Swatch | Chips | Stil, Boomer, Trakt, Auswahlfenster | SettingsHub.kt:427-470 | – | mit Farbpunkten |
| SectionTitle / Hint / StatusLine | Text | überall | SettingsHub.kt:414-426 | 680 dp | – |
| SettingsTabs / SettingsTabBar | Tabs | Player, Design, Speicher, Sicherung, Filter | SettingsTabs.kt | Fokus-Rückkehr | selectOnFocus |
| PinPad | 4-stellige PIN | Jugendschutz, Profile, Boomer | SettingsHub.kt:555-602 | Hardware-Ziffern, Startfokus „5“ | – |
| Field / EyeToggle | Eingabe | Add, Bearbeiten, Schlüssel | AddPlaylistScreen.kt:561 | Tastatur | Auge 40 dp (< 48) |
| ModeTab / Step / BackupFields / HostHealthLine | Onboarding-Bausteine | Add, Bearbeiten | AddPlaylistScreen.kt:652-720 | HostFailover | TV vs. Touch |
| PhoneCard / PhoneCardTv / PhoneChoiceCard / RemoteOverlay / QrImage / QrWithLabel | Handy-Kopplung | Add, Inhaltswahl, Remote, Import, Drive | AddPlaylistScreen.kt:498-650 u. a. | PhoneImport | **mind. 5 ähnliche QR-Karten** |
| LangTile | Sprachkachel | Lade-Overlay, Inhaltswahl | LoadingOverlay.kt:315 | 68 dp | – |
| ChoiceTile | Häkchen-Kachel | Inhaltswahl | ContentChoiceScreen.kt:366 | tapOrHold/favKeys | Ordner/Kategorie, 3 Zustände |
| BlockLayoutPage / BlockRow | Ordnen/Schalten | Menü, Startseite, Boomer | MenuEditor.kt; HomeLayout.kt | BlockLayout-Prefs | – |
| BoomerTile / PickRow | große Kachel, Auswahlzeile | Boomer | Boomer.kt:374, 610 | dpx/spx | Maßstab k |
| Dialoge | diverse | s. o. | Compose `Dialog` bzw. eigene Scrim-Boxen | – | Breiten 560/640/720/760 dp, **keine gemeinsame Dialog-Komponente** |

## Verhalten je Bildschirm

### Einstellungen allgemein
- [ ] Start: Fokus auf erster Kachel; nach Rückkehr auf zuletzt geöffneter Kachel; Zurück: Seite → Übersicht (SettingsHub.kt:196-350).
- [ ] Suche findet Einzeloptionen und springt zur Seite; Tiefenlink `SettingsNav.openPage` (SettingsHub.kt:87-170).
- [ ] Runter-Taste mit 350-ms-Drossel führt zum Zurück-Pfeil.
- [ ] „Diese Seite zurücksetzen“ (2× OK) nur wenn `SettingsResetLogic.hasReset`; PIN und Suchverlauf bleiben (SettingsReset.kt).
- [ ] Einstellungen je Profil (`ipvio_general`, `ipvio_settings`, … mit `_p<ID>`).

### Allgemein / Sprache & Region
- [ ] „Beim Einschalten des Geräts öffnen“ (+ „Einstellung öffnen“, „Prüfen“), „Startseite“ (Start/Filme/Serien/Live TV/Suche), „Letzten Sender beim Start abspielen“, „Startsender entfernen“, „Letzten Film / letzte Serie beim Start fortsetzen“, „Weiterschauen auf dem TV-Startbildschirm“, „Filme und Serien direkt zu den Kategorien“, „Tastatur des Geräts in der Suche“, „Beenden bestätigen“, „Bildschirm beim Stöbern wach halten“, „Geräteleistung“, „Trailer automatisch abspielen“, „Trailer auf der Startseite“, „Auf dem Handy im Querformat“ (nur mobil), DNS (Vorlagen/eigen, „DNS speichern“, „DNS testen“), VPN (WireGuard-Datei, Import im WLAN mit QR, verbinden/trennen/löschen).
- [ ] „Sprache der App“, „Zeitformat“, „Zeitzone“, aktuelle Uhrzeit.

### Ansicht / Design / Menü
- [ ] Stil (IPVIO, Minimal, Modern dunkel): Vorschau bei Fokus, OK wendet an; Farbthema + eigene Farben (Hex, Kontrastwarnung); Hintergrund; Animationen; Anzeigegröße (Standard 85 %); Bildschirm anpassen (nur TV) + „Uhr anzeigen“; Schriftart + Schriftgröße.
- [ ] Menü: Einträge greifen/verschieben/ein-aus; 0 und 5 bleiben sichtbar; Zurücksetzen. Menüposition inkl. „oben“ (Sidebar.kt:178-194, `ipvio_side` pos/labels).

### Player / Ton & Untertitel
- [ ] Sprung links/rechts (5-60 s), Standard-Bildformat, Steuerleiste ausblenden (3-15), Stream-Info am Start, Endzeit anzeigen.
- [ ] Intro überspringen anbieten/automatisch, Nächste Folge automatisch, Abspann überspringen.
- [ ] Uhr im Bild und Endzeit im Bild (Ort, Deckkraft, Größe, Hintergrund; Text „Endet um“).
- [ ] Puffer, automatische Neuversuche, Live-Vorschau auf der Startseite, Bildrate anpassen (Aus/Nur nahtlos/Immer), Zusatzbild (Anordnung/Größe/Position).
- [ ] Quelle: Bei mehreren Quellen, automatisch wechseln, Qualität bei Ruckeln, Technische Infos, Tunneling, Tonausgabe, gelernte Grenze zurücksetzen, defekte Links.
- [ ] Spuren: Tonspur, zweite Tonspur, Optionen immer zeigen, Untertitelmodus, 1.-3. Sprache, nur eigene Sprachen suchen, CC; „Ton angleichen“ (Aus/Standard/Klare Sprache/Nachtmodus/Eigene); Untertitelstil Größe/Farbe/Hintergrund/Rand.

### Genres & Kategorien / Live-TV & Guide / Sport / Discover
- [ ] Sprachen: „Nur meine Sprache“, „Alle an/aus“, „Übernehmen und laden“, „Verwerfen“; mindestens eine bleibt; Meldung zu groß.
- [ ] Gruppen ignorieren nach Anbieterkennung, „Ohne Kennung“, „Alle wieder einschalten“; Kategorien ein/aus mit Suche, „Alle aus/an“; Auto-Genres.
- [ ] Entwurf wird beim Verlassen angewendet (SettingsHub.kt:1346ff).
- [ ] Vorschau im TV-Guide, Genre-Kategorien, Qualitäten bündeln, Senderzeilen, eigene XMLTV-Adresse, eigenen Guide zuerst, Logos aus Guide; Senderlisten; Archiv; „Hoch führt zum nächsten Sender“, Live zurückspulen, Puffergröße; Speicherort/Nachlauf Aufnahmen, Aufnahmen „In Drive kopieren/Stoppen/Löschen“; Tasten des Players; Erinnerungen (Vorlauf, Liste, „Löschen“).
- [ ] Sport: „Live-Ergebnisse“, Sportarten, Wettbewerbe, Hinweise (inkl. Verzögerung, Score-Overlay, stummgeschaltet, „Ergebnisse verbergen“), Bereiche, Startbereich. Discover: Hauptschalter, Zeilen, Profil/Verlauf zurücksetzen.

### Playlists
- [ ] Zeile zeigt Name, Haupt-/Zusatzliste, Host·Typ·Modus, Xtream-Ablauf, Typzahlen, Backup-Server, Erreichbarkeit.
- [ ] „Alle Inhalte zeigen“, „Neu laden“, „Inhalte wählen“, „Bearbeiten“, „+ Weitere Playlist hinzufügen“, „Aktive Playlist neu laden“, „Mit Handy bearbeiten“, „Playlist komplett neu laden“.
- [ ] „Inhalte vor dem Laden wählen“, „Nur gewählte Kategorien herunterladen“, „Staffeln zusammenfassen“, „Sprachen der Inhalte öffnen“.
- [ ] Automatisch aktualisieren: Bei jedem Start/Alle paar Stunden/Täglich/Wöchentlich/Nur von Hand (+ Abstand, Wochentag, Uhrzeit).
- [ ] Bearbeiten: Fokus auf Namensfeld; Änderungen erst mit „Übernehmen“; Zurück verwirft; unveränderter Xtream-Login lässt Adresse byteweise gleich; Stalker-Felder; Zugangsdaten-JSON-Adresse; Inhalte Live/Filme/Serien (letzter bleibt an); zusätzlich anzeigen; Plan; Ablaufdatum (+1 Woche/Monat/Jahr, „Kein Datum“, Anbieterdatum); „Zur Hauptliste machen“, „Löschen“ (bei letzter Liste → Add-Screen) (PlaylistEditDialog.kt:88-213).

### Onboarding, Laden, Inhaltswahl
- [ ] Unterbrochener Ladevorgang: Felder vorbefüllt, automatische Fortsetzung (max. 3 Versuche, LoadLogic).
- [ ] Handy-Empfänger läuft, solange der Screen offen ist (send, upload, restore, epg, list).
- [ ] Zurück: Schritt 2 → 1; sonst Abbrechen, wenn schon Listen existieren. Startfokus je Schritt.
- [ ] Laden: Zurück zweimal (3 s) bricht ab; Angaben bleiben („Laden abgebrochen. Deine Angaben bleiben gespeichert.“); Langsam-Hinweis nach 15 min „Sprachen wählen“/„Weiter warten“.
- [ ] Inhaltswahl: wird bei neuer Liste gefragt (Schalter an), erneut über „Inhalte wählen“; App-Sprache + Englisch vorausgewählt; ohne Sprache bleibt gewählt; OK schaltet Kategorie, OK auf Ordner öffnet, OK lang (Touch: Langdruck) schaltet ganzen Ordner; Ordner zu → Fokus zurück auf Ordnerkachel (ContentChoiceScreen.kt:265-283); Startfokus „Laden“; neue Kategorien markiert; „Laden“ ohne Auswahl wirkungslos; Zurück: Ordner → Schritt 1 → Hinweis → Abbruch.
- [ ] Handy-Wahl: Karte erscheint bei neuer Liste automatisch (nicht Touch); TV wartet auf „Fertig“.

### Kategorien-Screen
- [ ] Lange OK/Menütaste: verschieben (Ende/hoch/runter), Favorit, privat; schwebendes Verschieben nur TV.
- [ ] Links in erster Spalte → Kategorie; Hoch in erster Reihe → Pille; Zurück: Pillen, dann verlassen (Touch: direkt).
- [ ] Auswahl je Art gemerkt (CatMemory); `ipvio_cat` (Listenmodus, `cat_sort`).

### Profile / Jugendschutz
- [ ] „Wer schaut?“ nur bei >1 Profil und „Beim Start fragen“; Start-Fokus auf aktivem Profil; gesperrtes Profil verlangt PIN beim Verlassen und Betreten.
- [ ] Wechseln startet die App neu; Löschen nicht für Profil 0/aktives; Name max. 20; max. 5.
- [ ] PIN: 4 Ziffern, automatisch abgeschickt; 5 Fehlversuche → 60 s Sperre (ParentalLogic.kt:42).
- [ ] „Inhalte für Erwachsene ausblenden“, „Erwachsenen-Inhalte nie auf den Startseiten“, private Kategorien („Nicht mehr privat“), Freischaltung endet beim Verlassen.

### Sicherung / Import
- [ ] Datei: 3 Umfangs-Schalter (Standard alle an), „Sicherung erstellen“, „… speichern unter“, „… mit Playlists speichern“, „wiederherstellen“/„aus Datei laden“ (2× OK), Neustart mit Hinweis, „rückgängig“ (BackupUi.kt:37-137).
- [ ] Handy (WLAN): Sicherung herunterladen/einspielen über `/transfer`; 4 MB Grenze (Backup.kt:57).
- [ ] Drive: verbinden (Code), Sync-Passwort (≥8), sichern mit/ohne Playlists, Liste und Kategorien wählen, Live sync (3 Schalter), täglich automatisch (WLAN/LAN), „Von Google trennen“ (DriveUi.kt).
- [ ] Listenimport: ZIP/CSV (Letterboxd), XML (MAL), max. 16 MB; Trakt verbinden, synchronisieren, Intervall, trennen.

### Sonstige
- [ ] API-Schlüssel: per Handy oder Felder; leere Handyfelder behalten gespeicherte Werte; „Speichern und prüfen“.
- [ ] Speicher-Löschaktionen; Diagnose kopieren/Handy; Update-Dialog: Startfokus „Jetzt aktualisieren“; „Was ist neu“ einmal je Version (`ipvio_whatsnew`); „Alles zurücksetzen“ Startfokus „Abbrechen“.
- [ ] Demo: nichts wird gespeichert, keine Netz-Metadaten, endet bei echter Playlist.

## Kleine Bildschirme

Alles aus dem Code abgeleitet, nicht am Gerät geprüft. Hinweis: `width(x.dp)` wird von Compose auf die verfügbare Breite begrenzt – feste Dialogbreiten laufen also nicht über, verlieren aber Rand und Proportion. Echte Brüche entstehen durch feste Spalten und Reihen.
- Feste Spalten: Einstellungsübersicht 5 (SettingsHub.kt:196-350), Inhaltswahl 3 bzw. 4 (ContentChoiceScreen.kt:197, 328), Sprachauswahl 3 (LoadingOverlay.kt:267), Kategorien-Kacheln 3 + Spalte 250 dp (CategoriesScreen.kt).
- Reihen ohne Umbruch: „Wer schaut?“ (Profiles.kt:207ff, ~850 dp bei 5), QR-Großdialog 440+420 dp (AddPlaylistScreen.kt:572), Ablaufdatum-Pillen (PlaylistEditDialog.kt:231), Boomer-Aussehen zweispaltig, Profilzeilen.
- Vorschaupanel 330 dp + Innenabstand (Design/Ansicht). Speicher-Spalte 420 dp, Diagnose-Labels 170 dp.
- Zu kleine Ziele: EyeToggle 40 dp; Inhaltswahl-Kacheln 11 sp Text.
- Nur per Fernbedienung: Boomer-Ausgang per Zurück halten (Touch-Ersatz: Titel lang drücken – unauffindbar); Kategorien-Verschieben „schwebend“ (TV); Hinweistexte nennen „OK“/„OK gehalten“ auch auf Touch (ContentChoiceScreen.kt:291); Doppel-Zurück-Abbruch (Touch hat „Abbrechen“).
- Handy-Kopplung (QR, „mit Handy …“) ergibt auf dem Handy selbst keinen Sinn; teils ausgeblendet (Inhaltswahl, Sidebar-Suche, Add-Screen kompakt), in Einstellungen (Playlists, Import, Schlüssel, Diagnose, VPN) offenbar nicht (unbestätigt).
- Insets: Systemleisten werden auf Touch ausgeblendet (MainActivity.kt:115, `MobilePrefs.applySystemBars`). `imePadding` kommt im gesamten Quellcode nicht vor (Suche: 0 Treffer). Ob die Tastatur Felder verdeckt, ist unbestätigt.
- Drehung: Standard ist „Auf dem Handy im Querformat“ (abschaltbar). Die Activity wird bei Drehung nicht neu erzeugt (`configChanges` mit `orientation|screenSize`, AndroidManifest.xml:47), `remember`-Zustände bleiben also erhalten; nach Prozessende gehen sie verloren.

## Boomer-Modus heute

- **Zeigt:** Überschrift „Was möchtest du sehen?“, Uhr (Block „clock“), Reihen nach `BoomerLayout` (HomeLayout.kt:142, `ipvio_boomerlayout`; „wl“, „hist“, „newm“, „news“ standardmäßig aus): Sender (`ch`), Weiterschauen (`resume`, 20), eigene Filme/Serien (`vod`), Merkliste, Verlauf, neue Filme/Serien. Leere Reihen verschwinden. Senderauswahl: eigene Auswahl → Live-Favoriten → zuletzt gesehen → erste 12 (Boomer.kt:162-188). Private Kategorien nie.
- **Rein:** Einstellungen → „Boomer Mode“ (Seite 16) → PIN (vorhandene oder neu anlegen; es ist die Jugendschutz-PIN) → „Boomer Mode jetzt starten“ (Boomer.kt:456-547). Kein Schalter. Fehlt die Overlay-Berechtigung, öffnet sich die Android-Einstellung. BootReceiver startet die App bei aktivem Modus (General.kt:312).
- **Raus:** Zurück 10 s halten (`EXIT_SEC`, ab Sekunde 2 Countdown) → PIN → aus. Touch: Überschrift lang drücken → PIN (Boomer.kt:311). Kurzes Zurück wird geschluckt.
- **Speicher:** `ipvio_boomer` je Profil: `on`, `custom`, `vod`, `tile`, `text`, `color`, `thick`, `inner`, `anim`, `logos`; plus `ipvio_boomerlayout`. Beides in der Sicherung.
- **Wiederverwendet:** PinPad, Parental, Library/History/WatchStore, BlockLayout, ClockWidget, normaler Player mit `BoomerPlayerOverlay`; im Player Hoch/Runter- bzw. Tipp-Zappen nur eingeschränkt, Menüs/Meldungen unterdrückt (PlayerScreen.kt:1234, 1389-1506).
- **Wo er nicht einfach ist:** Ausgang versteckt und unerklärt auf der Startseite; 10 s halten ist für die Zielgruppe (und Helfer) unklar; Fehlermeldung beim Leerzustand („Bitte lass den Bildschirm einrichten.“) ohne Weg dorthin; bis zu 8 Reihen mit horizontalem Scrollen; Einrichtung ist eine sehr lange Seite mit 7 Aussehens-Optionen; Filme starten sofort, Serien öffnen die normale Detailseite (MainActivity.kt:1096-1110) – dort gilt die normale, komplexe UI (unbestätigt, wie weit man von dort navigieren kann); kein Beschriftungshinweis „OK = ansehen“.
- **PIN/Sperre:** 5 Fehlversuche → 60 s. Pro Profil. Vergessene PIN: kein Weg in Bereich C gefunden.

## Import-Datenstruktur

### Ablauf allgemein
`PlaylistStore.load` → `loadInner` (PlaylistStore.kt:3263-3440): gespeicherte Liste lesen → ggf. Netz → **alle Quellen werden in eine M3U-Datei umgesetzt** (`pl_<key>.m3u`) → `M3uParser` (Models.kt:445-850) → Cache/Datenbank. Auswahl der Quelle in `download` (PlaylistStore.kt:ab 1508).

### Xtream
- Basis: `player_api.php?username=…&password=…&action=…` (XtreamLogic.kt:65). Standardmäßig API zuerst, `get.php` (M3U) als Fallback bzw. für Konten, bei denen die API unvollständig war (`xt_api_<key>`).
- Reihenfolge (XtreamApi.kt:402-481): Zugang prüfen → parallel (1-3 Verbindungen je nach Konto) `get_vod_categories` + `get_vod_streams`, `get_series_categories` + `get_series`, `get_live_categories` + `get_live_streams`. Geschrieben in Reihenfolge Sender, Filme, Serien.
- Serien nur als Platzhalter; Episoden erst beim Öffnen (`get_series_info`).
- Felder: Sender `stream_id, name, epg_channel_id→tvg-id, stream_icon, category_id/category_ids, tv_archive(_duration)`; Filme zusätzlich `year/releaseDate, added, tmdb, container_extension`; Serien `series_id, name, cover, last_modified, tmdb` (XtreamLogic.kt:92-135). Fehlende Kategorie → „Sonstige“. **Land/Sprache der API werden nicht gelesen.**
- Kategorieliste vorab (`categoryChoices`, XtreamApi.kt:93): drei Anfragen, ohne Anzahl; Frage erscheint schon während des Downloads. Mit „Nur gewählte Kategorien herunterladen“ je Kategorie `&category_id=`.
- `get.php`-Fallback prüft auf fehlende Live-/VOD-Kategorien (<50 %) und wechselt dann zur API (PlaylistStore.kt, `downloadViaList`, `vodViaApi`).

### Stalker
- `handshake` → `get_profile` → `itv/get_genres` → `itv/get_all_channels` (Fallback seitenweise `get_ordered_list`) → `vod/get_categories` + `series/get_categories` → **je Kategorie nur die erste Seite** (neueste) (StalkerApi.kt:97-259). Rest beim Öffnen/Scrollen (`loadChunk`, Zeile 328; Merker `stalker_more_<key>.tsv`). Pausen/Wiederholung bei Ausfällen.
- Felder → M3U (StalkerLogic.kt:242-290): `xmltv_id→tvg-id, logo→tvg-logo, tv_genre_id→group-title`, Filme Kategorie als group-title, Serien als „<Name> S01E01“-Platzhalter. Anzahlen vor dem vollständigen Laden sind unvollständig.

### M3U
- `#EXTM3U` (`url-tvg`/`x-tvg-url`), `#EXTINF`: `group-title` → sonst `tvg-group` (beliebige Schreibweise, ' oder ") → sonst `#EXTGRP:` → sonst „Sonstige“ (M3uGroupLogic.kt:11-36; Models.kt:531-570). Außerdem `tvg-id`, `tvg-logo`, Catchup-Attribute, `#EXTVLCOPT/#KODIPROP/#EXTHTTP`. Name = Text nach dem Komma. Zeilen wie `***`, `---`, `===`, `###`, `___` sind Trenner.
- Art (Models.kt:573-605): Live-Adresse → Live; sonst Muster `S01E02` oder `/series/` → Serie; sonst `/movie/`, Videodatei oder Kategorie mit film|movie|vod|kino|cinema → Film; sonst Live.

### Getrenntes Laden von Sendern/Filmen/Serien heute
- Ja, als **Inhalts-Schalter** je Playlist (Bitmaske Live=1, Filme=2, Serien=4; PlaylistModeLogic.kt:15-56), im Add-Screen, Bearbeiten-Dialog und Handy-Seite; wirkt als Pseudo-Code beim Parsen (`~live ~movie ~series ~vod`).
- Ja, als Typ-Filter und Kategorieauswahl in der Inhaltswahl (`ContentPicker`).
- **Nicht** als getrennter Download: `XtreamApi.write` lädt immer alle drei Arten (nur Kategorie-Ausschluss wirkt auf den Download, `chosenCut`); M3U ist eine Datei; Stalker lädt alle. Kein Fortschritt und kein Ergebnis je Art während des Ladens.

### Fortschritt und Fehler
- `phase` (Text), `bytesRead/totalBytes`, Gesamtzahl Einträge; Status `loading`, `error`, `refreshError`, `extraError`.
- Meldungen: `MSG_CANCEL/MSG_TOO_BIG/MSG_INCOMPLETE` (PlaylistStore.kt:557-559), `PlaylistLogic.httpError/friendlyError` (PlaylistLogic.kt:51-112), eigene Portal-/Anbietertexte. Downloads sind fortsetzbar (Range). Ergebnis: Typzahlen `cnt_<key>` in der Playlist-Zeile; Details nur in Diagnose.

### Speicherorte
- Prefs `ipvio`: `lists_enc`/`lists`, `active`, `multi`, `lists_enc_stash`, `lists_enc_unreadable`, `pending_enc`/`pending`, `xt_api_<key>`, `cnt_<key>`, `pl_choice_<h>`, `pl_choice_<h>_only`, UA-Schlüssel (PlaylistUaLogic). `<key>` = `url.trim().hashCode()` (PlaylistStore.kt:1021).
- Dateien: `pl_<key>.bin/.m3u/.m3u.gz/.part/.info/.db/.keys`, `stalker_more_<key>.tsv`, `pl_choice_<h>.cats` (ContentChoiceStore.kt:48), Home-Snapshot je Profil.
- SQLite `pl_<key>.db`, Schema 4: u. a. `meta, prefix, grp, item, episodes, ord` (CatalogLogic.kt:15-67).
- Sprachfilter: `ipvio_lang` (`hidden, all, script_migrated`) je Profil; `ipvio_browselang`.

### Länder-/Spracherkennung (vorhanden)
- **LangTagLogic** (`detect` Zeile 135, `of` Zeile 244, Codetabelle 56-128): erkennt eine **Sprache**, kein Land. Quellen: Erwachsenen-Wörter; Kategoriename (erste zwei Wörter, letztes Wort, Volltextwörter); dann Titel (Live: beliebig, VOD: nur eindeutige Tags am Anfang/Ende/Klammer); dann Schrift (>50 % z. B. kyrillisch/arabisch); sonst `?`.
- Beispiele aus LangTagLogicTest: `DE | Action`→de, `|DE| NETFLIX`→de, `TR: Yerli Filmler`→tr, `VOD - DE - Comedy`→de, `[EN] Movies 2024`→en, `AR ▎ MBC`→ar, `Netflix Serien [GER]`→de, `Türkiye Ulusal`→tr, `Peliculas Latino`→es, Titel `Michael 4K (French) (2026)`→fr; keine Erkennung: `beIN Sports 1`, `Al Jazeera`, `Action 4K`, `NO SIGNAL`, Titel `IT - Welcome to Derry`, `Us (2019)`.
- Länder fallen zusammen: DE/AT/CH→de, US/UK/GB→en, ES/LAT/MX→es, BR/PT→pt, HR/RS/BA/SI/MK→yu; `IN, AL, NO, CA, SE, BE, MY` sind bewusst mehrdeutig und ausgelassen (IndianLangTagTest beachten).
- **GroupPatternLogic** (Ordner nach Präfix, ContentChoiceLogic.kt:21): Präfixe wie `DE`, `4K`, `24/7`, `EU | DE` – näher am „Land“, aber ungeprüft. `PhoneContentLogic.matchesCode` filtert Kategorien nach ganzem Wort.
- **General.kt** enthält nichts zu Ländern.

### Nicht vorhanden
- `tvg-country` und `tvg-language` werden **nirgends gelesen** (Suche in `app/src/main`: 0 Treffer). Kein Länderfeld in `Item`, kein Länderausschluss, keine Länderliste, keine Länder aus Xtream/Stalker.
- Unerkannte Einträge werden nicht verworfen: Sprache `?` bleibt standardmäßig gewählt (ContentChoiceLogic.kt:120). Sie sind aber in Schritt 1 **unsichtbar** (Zeile `?` wird ausgefiltert, ContentChoiceScreen.kt:62).
- Vorschlag (nicht umgesetzt, braucht Freigabe, da außerhalb der UI): „Land“ aus Kategoriepräfix ableiten und `?` als eigene Gruppe „Ohne Land“ zeigen. Wie viele reale Listen Präfixe tragen, ist ohne Beispieldaten unbestätigt.

## Auffälligkeiten

1. „Mit Handy bearbeiten“ zweimal auf der Playlist-Seite (SettingsHub.kt:1722 und 1730) – vermutlich Fehler.
2. Inhaltswahl-Handykarte nur, wenn nicht Touch (`tv = !isTouch()`, ContentChoiceScreen.kt:82): Tablet an der Wand hätte sie nicht; so beabsichtigt (unbestätigt).
3. Unübersetzte/englische Texte in deutscher UI: „No category found“, „Categories“, „Live sync“ samt Zeilen (DriveUi.kt:119-135), „Connected to Trakt.“, „Last recording upload failed:“, PrivateCats-Hinweis, Handy-Seiten (`/keys` „Open“, `/edit`).
4. Aufnahmen löschen ohne Rückfrage (LiveSettingsUi.kt).
5. Inhaltswahl: „Laden“ ohne Auswahl tut nichts (nur roter Text).
6. Bearbeiten-Dialog mischt Entwurf („Übernehmen“) und Sofortaktionen („Löschen“, „Hauptliste“).
7. PinPad/Umbenennen unterhalb der Profilliste können außerhalb des Sichtbereichs liegen (unbestätigt).
8. Kopplung: Seitennummer = Index in `CATS` = Schlüssel in `SettingsResetLogic` und `SettingsNav` (SettingsHub.kt:53-194, 327) – Umsortieren bricht Suche, Tiefenlinks und Zurücksetzen.
9. Einstellungen leben in der `LazyColumn` des HomeScreen (`LocalScrollTop`, `ContentFocus.req`); DesignPreview wird von HomeScreen platziert – neue Navigation muss das ersetzen.
10. Fokus-Workarounds (FocusPark, `focusSoon`, Dialog-Startfokus, Fire-TV-Zurück in RemoteUi) sind Teil des Verhaltens und müssen erhalten bleiben.
11. Geschäftslogik in Composables (z. B. Löschen/Neuladen und Speichern im Bearbeiten-Dialog, PlaylistEditDialog.kt:158-208; Drive-Restore in DriveUi.kt) – Redesign muss sie mitnehmen oder herausziehen (letzteres = Änderung außerhalb der UI-Schicht).
12. Geschützt (CLAUDE.md §5): Prefs-Namen, Dateinamen, Backup-Schlüssel (Backup.kt:23), Routen `/r`, `/b/CODE`, deutsche Textschlüssel.
13. Handy-Server nutzt reines HTTP und 4-stelligen Code (bekannt).
14. `WhatsNew`-Eintrag „Handy: neue Einstellungen über das Zahnrad oben“ – ob damit das Telefon-Layout mit Menü oben (`pos = TOP`) gemeint ist, ist unbestätigt.
