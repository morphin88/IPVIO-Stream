# Status: IPVIO Redesign

Diese Datei zuerst lesen und hier weitermachen. Auftrag und Regeln stehen in `BRIEF.md`.

- **T-479:** `dev` (`bf14d3a4`) ist eingearbeitet, siehe `docs/tasks/T-479-merge-dev-into-redesign.md`.
- **Branch:** `redesign`, abgezweigt von `dev` (`d7834887`, 21.12.2026). Push nach jedem Paket ist freigegeben, Merge nicht.
- **Phase:** Alle Pakete sind fertig (T-385 bis T-396). **Wartet auf den Test des Nutzers:** `TESTLISTE.md`
- **Runde 1:** `elements.html`, 29 Elemente. Hochgeladen (nur für den Nutzer): https://claude.ai/artifact/29aPzFRPGR44XqfVi4BCQD, Datenbank `picks/current`
- **Runde 2:** `elements-2.html`, nur die sechs Punkte mit Notiz (5, 7, 8, 15, 23, 27), Karten ab .6. Hochgeladen: https://claude.ai/artifact/UMVCixjAU7ekY2AirEqbGM, Datenbank `picks/runde2` (`notes.rest` = Einwände zur Verteilung der übrigen Favoriten)
- **Runde 3:** `elements-3.html`, Auswahl auf Seriendetail, Startseite und Live TV. Hochgeladen: https://claude.ai/artifact/M2T6LjbgHdxn2Ew5wvTMAV, Datenbank `picks/runde3` (`foc` 6/7/8/1 = 1.6 Farbrahmen, 1.7 Satte Farbe, 1.8 Weißer Ring, 1.1 Heute; `btn` 10/11 = 5.10 Zwei Stärken, 5.11 Alle gleich; `notes`)
- **Als Nächstes:** Testliste am Fire TV, Handy und Tablet, dann die Entscheidungen am Ende der Testliste.

## Nachtauftrag (21.12.2026, abends)

Der Nutzer ist nicht da und will morgen einen fertigen Branch zum Testen. Auftrag: alle Pakete allein nacheinander abarbeiten, bei Fragen immer die empfohlene Lösung. Der Masterprompt (`BRIEF.md`) gilt weiter, nur der Aufbau der Seiten bleibt. Ausdrücklich gewünscht: Schnelleinstellungen als Sidebar auf passenden Seiten, Überarbeitung des Einfachen Modus, Überarbeitung aller Einstellungen unter „Appearance", bei allem eine schlichte, speichersparende Version für schwache Geräte. Kein Merge nach `dev` oder `main`, kein PR, kein Release.

Anleitung für jede Session: `NIGHT-RUN.md`. Jede Seite läuft in einer eigenen Session, eine nach der anderen; die Haupt-Session startet sie.

Dem Nutzer gestellte Fragen; ohne andere Antwort gilt die Vorgabe: (1) schlichte Version geht bei wenig Arbeitsspeicher von selbst an, solange „Geräteleistung" auf Automatisch steht; (2) unter Appearance fällt nichts weg, nur neu geordnet mit Vorschau (ersetzt Entscheidung 3 von STOP 1); (3) Handy bleibt standardmäßig quer; (4) `fix/boomer-restore-lockout` kommt mit in `redesign`.

Pakete, nach jedem: Tests, Bilder, Doku, Commit, Push, hier abhaken:

- [x] 1 Film- und Seriendetail (T-385): 3123 Tests ohne Fehler, nicht am Gerät geprüft
- [x] 2 Startseite, Filme und Serien, Live TV (T-386): Tests und Build ohne Fehler, nicht am Gerät geprüft. Seitenleiste und Kopfzeile sind am TV auf jeder Seite neu. „Endlose Frames" war ein Fehler des Bildwerkzeugs, nicht der App
- [x] 3 Schnelleinstellungen als Sidebar (T-387): ein gemeinsames Panel auf Startseite, Live TV, TV-Guide, Kategorien und Sports Hub. Tests und Build ohne Fehler, nicht am Gerät geprüft
- [x] 4 Einstellungen, vor allem Appearance (T-388): Studio mit Leiste und echter App daneben, übrige Einstellungsseiten im neuen Look, Schnelleinstellungen auf Filme und Serien. 3160 Tests ohne Fehler, Build ohne Fehler, Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 5 Einfacher Modus (mit T-384, T-389): drei Bereiche, sichtbarer Ausgang, eigene Serienseite, einfacher Player, Einstellungen im Studio. 3192 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 6 Sports Hub (T-390): vier Bereiche statt acht Reiter, ein Filter, eine Spielzeile mit Sendername, klare Zustände. 3192 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 7a Suche, TV-Guide, Dialoge, Laden, PIN, Downloads und kleine Seiten (T-391): Tests und Build ohne Fehler (Zahlen im Abschnitt unten), Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 7b Ersteinrichtung und Playlist-Import (T-392): ohne Eingriff in Parser, Quellen und Speicherung; was dafür offen bleibt, steht im Abschnitt unten. 3237 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 8 Player: Leiste, Menüs, Einblendungen, Senderliste, Archiv, Mehrfachansicht (T-393): nur Darstellung und Menüebenen. 3246 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 8b Handy und Tablet im neuen Look (T-394): jede Seite auf Touch mit denselben Bausteinen wie am TV, Hochformat benutzbar, Sports Hub am Tablet quer zweispaltig. 3258 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung wie vorher (3 alte Marker), nicht am Gerät geprüft
- [x] 9a Aufräumen und Code-Prüfung (T-395): Umschalter und alter Code weg, 7 Befunde der Prüfung behoben. 3250 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung 0 fehlende Marker, nicht am Gerät geprüft
- [x] 9b Alle Seiten zusammen angesehen, `critique`, `audit` und `polish` über die ganze App, 15 Befunde behoben, Testliste (`TESTLISTE.md`), CHANGELOG geordnet (T-396): 3258 Tests ohne Fehler (2 übersprungen), Build ohne Fehler, Registerprüfung 0 fehlende Marker, nicht am Gerät geprüft

## Rückmeldung nach dem ersten Gerätetest

Dritte Runde (H1 bis H9, in Arbeit): `FEEDBACK-3.md`. Zweite Runde (G1 bis G8, alle gebaut; am Gerät noch offen): `FEEDBACK-2.md`. Plan, Regeln und Haken der ersten Runde: `FEEDBACK-1.md` (F1 bis F14). Je Aufgabe eine Session, eine nach der anderen.

## Antworten aus Runde 1 (21.12.2026)

1: 1.5, 1.3, 1.1 · 2: 2.5, 2.3 · 3: 3.3, 3.1 · 4: 4.1, 4.5 · 5: 5.3, 5.2, 5.1, 5.5 · 6: 6.3 · 7: 7.2, 7.3 · 8: 8.2, 8.1 · 9: 9.2 · 10: 10.1 · 11: 11.2, 11.1, 11.3 · 12: 12.1 · 13: 13.1 · 14: 14.1, 14.5 · 15: 15.5, 15.3, 15.1 · 16: 16.3, 16.1 · 17: 17.4, 17.1, 17.3 · 18: 18.1 · 19: 19.3, 19.2 · 20: 20.1, 20.3, 20.2 · 21: 21.3, 21.4, 21.5, 21.1 · 22: 22.4, 22.1 · 23: 23.2, 23.1 · 24: 24.3, 24.1 · 25: 25.1, 25.3 · 26: 26.1 · 27: 27.3, 27.5 · 28: 28.4, 28.3 · 29: 29.2, 29.5

Notizen: 5 Mix aus verschiedenen Ecken, auf der Seriendetailseite sehen alle Knöpfe gleich aus. 7 nicht zu viele Pillen. 8 mit Akzentfarbe. 15 „Heute" hat die meisten Infos, die anderen sehen besser aus. 23 Tasten sehen alle gleich aus. 27 Taste mit Zähler darunter.

## Antworten aus Runde 2 (21.12.2026)

7: 7.7 · 8: 8.6 · 15: alle vier gut, Entscheidung an mich übergeben · 23: 23.6 · 27: 27.6 · 5: offen, die gemischten Knöpfe gefallen nicht.

Notiz zu 5: Der Fokus macht die Schrift dunkel und schwer lesbar. **Vorgabe: helle Schrift bleibt im Fokus hell**, wenn der Nutzer nicht ausdrücklich 1.1 wählt.

Meine Entscheidung zu 15: 15.6 für die Größen Normal und Groß, 15.9 für Klein. Die Einstellung „Senderzeilen" gibt es schon (`channel_row_size`), es kommt keine neue Funktion dazu. Zeilen behalten eine feste Höhe.

## Antworten aus Runde 3 (21.12.2026)

Fokus: **1.7 Satte Farbe**. Knöpfe: **5.10 Zwei Stärken**. Notiz: Diese Knöpfe **nur als Symbol**, der Text erscheint erst, wenn der Cursor draufsteht (zum Beispiel „Zu Favoriten hinzufügen"). Danach im Chat: gilt auch für die **Film-Detailseite**, nicht nur für Serien.

So umgesetzt (`KeyLook.kt`, T-385): Nur Abspielen/Fortsetzen trägt Text und behält seine Farbe, im Fokus mit weißem Ring. Alle anderen sind Symbolknöpfe, die Zeile für den Text darunter ist fest reserviert. Handy und Tablet haben keinen Cursor und behalten beschriftete Knöpfe. Die Fokusfarbe wird aus der Akzentfarbe so berechnet, dass weiße Schrift in jedem Farbschema gut lesbar ist (`ThemeMath.focusFillRgb`).

## Korrektur des Auftrags (geht vor BRIEF.md)

Der Nutzer will **keinen neuen Aufbau und keine neue Struktur**. Der Aufbau aller Seiten bleibt. Neu gestaltet werden die Elemente: Knöpfe, Poster, Senderliste, Deckkraft, Ränder, Schatten, Ecken, Fokus und so weiter, gewählt je Element auf einer Auswahlseite. `gallery.html` (fünf Gesamtrichtungen) ist damit verworfen und dient nicht als Vorlage. Alte Antworten aus früheren Auswahlseiten nicht übernehmen.

## Erledigt

- [x] Pilot: Film- und Seriendetail auf dem TV (T-385)
- [x] Branch angelegt, Agenten in `.claude/agents/` angelegt
- [x] Inventar: `INVENTORY.md` mit vier Teilen (Sonnet, medium)
- [x] Zehn UX-Probleme und Bugliste in `INVENTORY.md`, Vorschläge in `FUNCTIONAL_PROPOSALS.md` (Opus, high)
- [x] Build, Tests und Screenshots der App hier ausprobiert
- [x] Impeccable geprüft: vorhanden, Launcher läuft
- [x] 2a: `gallery.html` mit A Abendlinie, B Vorhang, C Klartext, D Zehn Tasten, E Mattscheibe; Konzepte in `shape/`

## Entscheidungen von STOP 1 (21.12.2026, „Empfehlung OK")

1. Ausgangsstand ist `dev`.
2. Texte bleiben im Wörterbuch (`I18nCore`, `Dict*.kt`). Kein Umzug in String-Ressourcen, nur Ausreißer einsammeln. Damit ist Punkt 5 des Auftrags bewusst geändert.
3. Eine feste Identität mit wenigen abgestimmten Akzenten statt freier Farbwahl. Gespeicherte Schlüssel bleiben erhalten.
4. Alle Empfehlungen in `FUNCTIONAL_PROPOSALS.md` sind freigegeben, auch: „Klassisch" entfällt, Boomer-Optionen gekürzt, Eingriff in IPTV-Kern und Boomer-Zweig des Players.
5. Boomer-Ausschluss vorab beheben: erledigt als T-384 auf lokalem Branch `fix/boomer-restore-lockout` (von `dev`). Tests grün, nicht am Gerät geprüft, gepusht.
6. Die deutschen Redesign-Dokumente dürfen auf GitHub.
7. **Neu:** Das Schnellmenü des Sports Hub wird Muster für alle passenden Bildschirme (`FUNCTIONAL_PROPOSALS.md`, Abschnitt 5).

Gewählte Vorgaben ohne Rückfrage: keine ViewModels einführen; neue Texte in alle vorhandenen 16 Sprachen eintragen, keine neue Sprache; `PRODUCT.md` und Agenten bleiben englisch; Roborazzi als Screenshot-Bibliothek (neue Test-Abhängigkeit, Einbau in Phase 4).

8. **Hinweis des Nutzers:** Das Telefon gab es bisher praktisch nur im Querformat. Hochformat ist also neu, Quer ist das Gewohnte und muss mindestens so gut werden. Vorgabe für den Bau: Die App folgt der Drehung des Geräts; die vorhandene Einstellung „Auf dem Handy im Querformat" (`ipvio_mobile`/`landscape`) bleibt. Ob sie für bestehende Nutzer an bleibt, an STOP 2 fragen. Die Galerie zeigt Telefon hochkant und quer.

9. **Wunsch des Nutzers:** fünfte Richtung E auf Grundlage des iOS-Glas-Designs. Bedingung: am TV kein Live-Blur, sondern eine vorab weichgezeichnete Kopie des Hintergrunds auf wenigen festen Flächen; eigene Schrift und Symbole.

## Push-Freigabe (21.12.2026)

- `redesign` darf nach jedem Arbeitspaket nach GitHub gepusht werden. `fix/boomer-restore-lockout` ist gepusht. Kein Pull Request und kein Merge ohne Freigabe.

## Bausteine für die nächsten Pakete (T-386)

- Seite umstellen: `KeyLookScope { … }` um den Inhalt. Bereiche der Startseite (Einstellungen, Sports Hub, Archiv) dagegen in `KeyLookPages.home` freischalten, mit Test `KeyLookPagesTest`.
- Fertig: `controlColors` (Knöpfe), `keySurface` + `keyClip` (Kacheln, Zeilen), `keyGlass` (Kapsel), `KeyWell` (Eingabefeld), `KeyProgress`, `keyCategoryInk`, `KeySign`/`Badge` (Marken), `OptionPopup`, `FilterPill`, `FilterTile`, `PillButton`, `SmallPill`, `FocusButton`. Tabelle in `docs/DESIGN.md`, Abschnitt 3.
- Entschieden: Senderzeilen einspaltig neben dem Logo, weil die Spalte neben dem Programmfeld nur rund 290 dp breit ist. „Alle anzeigen" behält den Text und zeigt die Zahl nur, wenn sie stimmt. Schnellkacheln und Kategoriekacheln ohne Bild und Verlauf.
- Geklärt in T-396: Der fehlende Fokus der Kategorienseite war ein Fehler des Bildwerkzeugs, nicht der App.

## Schnelleinstellungen (T-387)

- Neue Seite anschließen: `QuickSettings { close, leave -> QuickPanel(…) }` als letztes Element der Kopfzeile; in `HeaderBar` über den Parameter `quick`. Zeilen als Liste aus `QuickEntry.Switch`, `Choice`, `Menu`. Welche Zeilen erscheinen, steht in `QuickPanelLogic` mit Test. Der umgebenden Zeile `zIndex(1f)` geben, sonst liegt der Name des Knopfs unter dem Inhalt.
- Entschieden: Hintergrund nur noch 35 statt 62 Prozent abgedunkelt, damit man die Wirkung sieht. Panel deckend. Live TV hat keine Kopfzeile, der Knopf steht dort oben rechts über dem Programmfeld. „Vorschau beim Markieren" fehlt auf der Startseite, weil sie dort nichts bewirkt; „Klassisch" fehlt, weil es entfällt. Im TV-Guide öffnen Zoom und Zeilenhöhe eine Liste statt durchzuschalten. „Alle Live-TV-Einstellungen" im TV-Guide beendet den Sender. Handy quer: Panel rechts statt Blatt von unten.
- Offen: Die Startseiten von Filmen und Serien haben noch keinen Knopf (war nicht beauftragt, geht mit einem Parameter). Paket 6 (Sports Hub) hat Panel und Knopf schon. Paket 8 kann `QuickPanel` für den Player nutzen.
- Nicht gezeichnet: das offene Panel der Kategorienseite (Bildwerkzeug ohne Fokus dort, siehe T-386), Auswahllisten im Panel, mehrere Playlists.
- Bildwerkzeug: Tasten gehen jetzt auch in offene Dialogfenster, `tap(x, y)` tippt auf dem Handy. Antwortet Maven Central mit 429, hilft der Spiegel aus der Prüfumgebung.

## Appearance-Studio (T-388)

- Neuordnung mit Begründung je Einstellung: `APPEARANCE.md`. Aufgabe mit Entscheidungen und Audit: `docs/tasks/T-388-appearance-studio.md`.
- Neue Einstellung, die das Aussehen ändert: Zeile in `StudioPages` mit `StudioChoice`, `StudioSwitch` oder `StudioLink`, dazu ein `Spot` (wo man sie sieht), Feld in `StudioValues` (sonst kennt Rückgängig sie nicht) und Schlüssel in `SettingsResetLogic`.
- Einstellungsseiten außerhalb des Studios haben den Key-Look über `KeyLookPages.home`. Gruppenflächen: `Modifier.settingsPanel()`.
- Paket 5: Die Seite des Einfachen Modus nutzt weiter `BlockLayoutPage` in `HomeLayout.kt` mit der alten weißen Zeile `BlockRow`. Das Muster von `StudioBlock` passt auch dort.
- Paket 8b: Auf dem Handy ist das Studio schon neu, die übrigen Einstellungsseiten noch nicht.
- Entschieden: „Spalten" und „Zeilen" wirken nur auf die grauen Platzhalter beim Laden, sie bleiben und heißen jetzt so; Empfehlung: entfernen. „Vorschau beim Markieren" steht bei den Listen, weil sie auf der Startseite nie wirkt. „Klassisch" bleibt.
- Bildwerkzeug: Eine Taste direkt nach dem Öffnen einer Seite trifft noch das alte Bild; erst zeichnen, dann weiterdrücken. Drosselt Maven Central mit 429, hilft ein Init-Skript mit dem Spiegel in `~/.gradle/init.d`.

## Einfacher Modus (T-389)

- Aufgabe mit Critique, Entscheidungen und Audit: `docs/tasks/T-389-boomer-mode.md`. Register B-622.
- Entschieden: Auf Deutsch heißt er „Einfacher Modus", auf Englisch bleibt „Boomer Mode" (so im Auftrag). Falls das Englische auch freundlicher werden soll („Simple Mode"), genügen die englischen Spalten in `DictT389.kt`.
- Entschieden: Reihenfolge der drei Bereiche bleibt änderbar. „Fernsehen" ist nicht abschaltbar. Die Uhr ist immer da. Ohne eigene Auswahl zeigt „Filme und Serien" Favoriten und Meine Liste, sonst die neuesten Titel; wer das nicht will, schaltet den Bereich ab.
- Entschieden: Die Einstellungsseite verlangt die PIN nur, wenn der Ausgang geschützt ist.
- Das Studio kann jetzt auch Seiten außerhalb von „Aussehen" zeigen (`StudioLogic.BOOMER`, `ViewLive.simple`). Paket 6 kann es für den Sports Hub genauso machen.
- Paket 7: Der leise Einstieg beim ersten Start fehlt noch, er gehört zur Ersteinrichtung. `PinPad` ist noch das gemeinsame alte Feld, im Ausgang nur größer gezeichnet.
- Paket 8: Im Player sind nur die Zweige mit `Boomer.enabled` geändert. `BoomerPlayerOverlay` hat keine Steuerleiste; bitte so lassen.
- Paket 9: `RestTouchLogic.layoutHintKey` wird nur noch von Tests benutzt.
- Bildwerkzeug: Nach einem Seitenwechsel braucht der Fokus dort mehrere Sekunden Testzeit; eine unbenutzte Taste (F12) als Pause hilft. Je Schritt ein Bild, sonst gehen Tasten verloren.

## Sports Hub (T-390)

- Aufgabe mit Critique, Entscheidungen und Audit: `docs/tasks/T-390-sports-hub.md`. Register B-447 bis B-449, die älteren Sport-Einträge sind angepasst.
- Bereiche: Heute, Spielplan (mit Archiv), Meine Teams & Ligen, Sender. „Alle Ligen", „Teams suchen" und „Läuft jetzt: Alle zeigen" sind Listen eine Ebene darunter, Zurück führt zum Bereich.
- **Für den Nutzer spürbar:** OK auf einem laufenden Spiel startet nicht mehr sofort, sondern öffnet die Spielseite mit „Live ansehen"; das zweite OK startet. Menü oder OK lang bietet beides direkt an.
- Alle Elemente des Hubs bauen auf `HubKey` (`SportBar.kt`) und sehen auf TV und Handy gleich aus. Ausnahme: der Hauptknopf (`HeroButton`) ist auf dem Handy noch die alte Pille, das löst Paket 8b.
- Entschieden: Das Archiv wird für vergangene Tage von selbst durchsucht, für heute erst mit „Nur im Archiv", weil das bis zu 120 Senderprogramme liest. „Ergebnisse verbergen" steht nur noch in Schnelleinstellungen und Einstellungen und verdeckt jetzt auch Bericht, Ereignisse und Form.
- Entschieden: Der Ergebnisdienst gilt als gestört, wenn mindestens die Hälfte der abgefragten Ligen nicht antwortet. „Kein Sender" steht nur bei Spielen in den nächsten 48 Stunden, so weit reicht der TV-Guide des Hubs.
- Die alte Senderseite (`SportTab.kt`) ist weg. Wo ihre Inhalte jetzt sind, steht als Tabelle in der Aufgabendatei. Der Dialog „Score-Overlay" hat dafür zwei Einstellungen mehr; Paket 8 (Player) benutzt ihn auch.
- Offen für Paket 8b: Tablet quer mit Liste links und Spielseite rechts, Hochformat ansehen (Zeilen haben schon eine zweizeilige Form, nicht gezeichnet).
- Nicht gezeichnet: Archivmarken, „Teams suchen", Aufstellung, Spielerseite, Auswahllisten, Einstellungsseite, lange Sprachen.
- Bildwerkzeug: `SportShotTest.kt.txt` füllt alle Sport-Caches mit erfundenen Ligen und Teams; `app(…, items = …)` nimmt jetzt eigene Sender. Der Filter für Maven-Drosselung (429): `~/.gradle/init.d/mirror.gradle.kts`.

## Suche, TV-Guide, Dialoge, Laden, PIN (T-391)

- Aufgabe mit Critique, Entscheidungen und Audit: `docs/tasks/T-391-search-guide-windows.md`. Register B-624 bis B-627.
- Prüfungen: 3209 Tests ohne Fehler (2 übersprungen), `assembleDebug` ohne Fehler, `ui-check` ohne neue Funde (16 feste Farben weniger, Grundlinie gesenkt), `untranslated-check` ohne Funde, `behaviour-check` nur die 3 alten Marker.
- Fenster immer mit `AppDialog`/`AppPopup` öffnen, nie mit `Dialog`/`Popup` (Test `AppWindowSourceTest`). Damit sind alle Fenster in Arabisch und Hebräisch gespiegelt und folgen der Anzeigegröße. Rückfragen mit `AskDialog`.
- Fertige Teile: `WindowCard`, `InputKey`/`NumberKeys`/`PinPad`, `KeyLoader`/`LoadingLine`, `HeaderKey`. `KeyButton` zeigt auf Touch jetzt immer seinen Text und ist dort 48 dp hoch, der Schalter `LocalKeyLook` ist damit auch auf dem Handy benutzbar (hilft Paket 8b).
- Entschieden: keine OK-Taste auf dem PIN-Feld, weil vier Ziffern von selbst abschicken. Das Logo steht beim Laden still, nur die Tasten laufen. „Liste löschen" im Kontextmenü fragt jetzt nach. Kurze Hinweise sind helle Schilder (25.3).
- Umgestellt (TV): Startseite, Filme, Serien, Kategorien, Live TV mit Aufnahmen, Detailseiten, Einstellungen, Studio, Einfacher Modus, Sports Hub, Suche, TV-Guide, Archiv, Downloads, Discover, Personen-Seite, Profilwahl, Spenden (Teil der Einstellungen), alle Fenster und Menüs, PIN- und Jahresfeld, Ladeanzeige.
- Noch altes Aussehen: für 7b `AddPlaylistScreen.kt`, `AddPlaylistRestoreUi.kt`, `ListImportUi.kt`, `ContentChoiceScreen.kt`, Sprachauswahl in `LoadingOverlay.kt` (`LangPicker`, `LangTile`), `DiscoverSetupStep`; für 8 `PlayerControls.kt`, `PlayerPanels.kt`, `PlayerSettingsPanels.kt`, `PlayerOverlays.kt`, `PlayerLive.kt`, `PlayerArchive.kt`, `SubSearchUi.kt` (hängt an den Player-Menüs), `MultiView.kt`, `DualView.kt`, `Spinner` im Player; für 8b die Seiten auf dem Handy, die über `KeyLookScope` nur am TV neu sind.
- `UpdateCard.kt` wird seit T-140 nirgends angezeigt, Kandidat zum Entfernen in Paket 9.
- Beim Zeichnen gefunden und behoben: Auf der Personen-Seite füllte der erste Reiter die ganze Zeile, „Filmografie" lag außerhalb des Bildes.
- Nicht gezeichnet: Ergebnisse von Discover, gefüllte Downloads, Update-Fenster, Qualität und Folgen wählen, lange Sprachen, Tablet. Wie flüssig der TV-Guide beim Blättern ist, kann nur das Gerät zeigen; pro Feld wird jetzt weniger gezeichnet als vorher.
- Bildwerkzeug: `PartShotTest.kt.txt` zeichnet einzelne Fenster und Seitenteile nacheinander in einem Lauf, auch gespiegelt und auf dem Handy.

## Ersteinrichtung und Import (T-392)

- Aufgabe mit Critique, Entscheidungen und Audit: `docs/tasks/T-392-first-setup-import.md`. Register B-454 bis B-456.
- Prüfungen: 3237 Tests ohne Fehler (2 übersprungen), `assembleDebug` ohne Fehler, `ui-check` und `untranslated-check` ohne neue Funde (11 Teilstücke von Fehlertexten in der Ausnahmeliste), `behaviour-check` nur die 3 alten Marker.
- Neu für den Nutzer: „Mit dem Handy eintragen" steht am TV zuerst. Filme, Serien und Live TV lassen sich gleich im Formular abwählen. Nach einem Fehler steht da, was zu tun ist, samt Knopf. Nach dem Laden kommt eine Seite mit den Zahlen. Gefragt wird nach Ländern statt nach Sprachen.
- Entschieden: Der leise Einstieg in den Einfachen Modus steht auf der Ergebnisseite nach der allerersten Playlist, nicht auf dem Startbild, weil der Modus ohne Sender nichts zeigen kann. Er öffnet Einstellungen mit Vorschau und schaltet nichts ein; die Discover-Frage bleibt dann weg.
- Entschieden: Gespeichert wird weiter nur die Liste der abgewählten Kategorien. Wo ein Name nur eine Sprache verrät, steht die Sprache statt eines Landes.
- **Bewusst offen, nicht nachts gebaut** (Eingriff in Quellen oder Speicherung, Gründe in der Aufgabendatei): abgewählte Arten gar nicht erst herunterladen; eine fehlende Art einzeln nachladen; Länder als gespeicherte Regel für spätere Aktualisierungen (heute kommt eine neue Kategorie eines abgewählten Landes herein); Auswahl in Sicherung und Übertragung; `tvg-country` und Kürzel in Sendernamen; Länder auf der Handy-Seite der Auswahl. Empfehlung: einzeln, mit echter Playlist zum Testen, das getrennte Laden zuerst.
- Beim Lesen gefunden und behoben: Nach einem gescheiterten Laden waren die Schalter für Filme und Serien zurückgesetzt, und ein wieder eingeschalteter Inhalt blieb trotzdem aus.
- Fertige Teile: `setupPage`, `aboveKeyboard` (für Paket 8b: jede Seite mit Eingabefeldern auf dem Handy), `WayRow`, `ProblemBox`, `CheckTile`. `ModeTab` und `EyeToggle` sind im Key-Look, die Bearbeitung einer Playlist nutzt das Auge mit.
- Noch altes Aussehen nach 7b: nur die Player-Dateien (8) und die Seiten, die über `KeyLookScope` nur am TV neu sind (8b).
- Nicht gezeichnet: Tablet, Hochformat, offene Tastatur (nur am Gerät prüfbar), großes QR-Bild, Google-Drive-Anmeldung, Auswahl am Handy, Sprachfrage bei sehr großen Listen, lange Sprachen.
- Bildwerkzeug: `SetupShotTest.kt.txt`. `PartShotTest` zeichnet jetzt nach jeder Taste, weil das Layout dort erst beim Zeichnen entsteht; damit gehen nach einem Seitenwechsel keine Tasten mehr verloren.

## Player (T-393)

- Aufgabe mit Critique, Entscheidungen und Audit: `docs/tasks/T-393-player-look.md`. Register B-457, B-458.
- Prüfungen: 3246 Tests ohne Fehler (2 übersprungen), `assembleDebug` ohne Fehler, `ui-check` ohne neue Funde (33 feste Farben und 3 feste Ecken weniger, Grundlinie gesenkt), `untranslated-check` ohne Funde, `behaviour-check` nur die 3 alten Marker. Der Unterschied an `PlayerScreen.kt` ist Zeile für Zeile gelesen: Wiedergabe, Puffer, Umschalten, Wiederverbinden, Tasten, Zeiten und Reihenfolge der Effekte sind unverändert.
- **Für den Nutzer spürbar:** Das Menü „Einstellungen" im Player hat höchstens sieben Zeilen, zuerst Audio & Untertitel und Bildformat; alles andere steht unter „Weitere Einstellungen". Läuft ein Zusatzbild, hat es ein eigenes Menü; Ausschalten braucht dadurch ein OK mehr. Die Endzeit steht jetzt neben der Restzeit.
- Entschieden: `QuickPanel` wird im Player nicht benutzt, weil es ein eigenes Fenster ist, das Bild abdunkelt und dem Player die Tasten nimmt. Die vorhandenen Panels bekamen denselben Look.
- Entschieden: Auf dem Handy steht unter den Tasten immer ein kurzer Name, nur nicht unter Zurück, Vor, Spulen und Wiedergabe. Der Favoritenstern in der Leiste ist im Akzent statt gold, weil dort „an" überall gleich aussieht.
- Nebenbei behoben: Nach dem Schließen von „Qualität" über die Taste in der Live-Leiste kehrt der Cursor auf die Taste zurück.
- Fertige Teile: `playerSurface`, `playerHead`/`playerFoot` (Abdunklung, die zum Text gehört), `PlayerMessage`, `PlayerFlash`, `PlayerLoading`, `PPanelRow` mit Schalter. Neue Menüzeile: Nummer und Ebene in `PlayerMenuLogic` (mit Test), Text und Wirkung in `PlayerScreen.kt`. Der Kreis `Spinner` ist entfernt, niemand benutzte ihn mehr.
- Für Paket 8b: Der Player ist auf dem Handy schon im neuen Look, alles hängt an `isTouch()`, nicht am Schalter. Offen dort: Tablet und Hochformat ansehen; Menüs zeigen am Handy quer nur vier bis fünf Zeilen auf einmal und scrollen.
- Für Paket 9: `LocalKeyLook provides true` um `ChannelOverlay` in `PlayerScreen.kt` fällt mit dem Schalter weg.
- Nicht gezeichnet: Menü eines laufenden Zusatzbilds, Audio- und Untertitelliste mit Spuren, Folgenliste, Untertitelsuche, gefülltes Archiv, Tablet, lange Sprachen. Ob die Leiste auf dem Fire TV Stick flüssig aufgeht, kann nur das Gerät zeigen.
- Bildwerkzeug: `PlayerShotTest.kt.txt` zeichnet den echten Player ohne Stream über weißem oder schwarzem Bild. Der erste Pfeil nach dem Öffnen bringt dort nur den Fokus in den Player, vor dem Umbau genauso. Die Warnung zum Bildschirmschoner ist nur im Werkzeug immer da.

## Handy und Tablet (T-394)

- Aufgabe mit Critique, Entscheidungen und Audit: `docs/tasks/T-394-phone-tablet-look.md`. Register B-459, B-460.
- Prüfungen: 3258 Tests ohne Fehler (2 übersprungen), `assembleDebug` ohne Fehler, `ui-check` und `untranslated-check` ohne neue Funde, `behaviour-check` nur die 3 alten Marker. Drei Registermarker zeigen auf geänderte Codezeilen, das Verhalten dahinter ist gleich.
- TV vorher und nachher verglichen (Startseite, Filme, Serien, Live TV, Favoriten, Einstellungen, je Ruhe und zwei Fokusstellungen): Unterschiede nur bei Uhrzeit und Programmzeiten.
- **Schalter:** `KeyLookScope` und `LocalKeyLook` fragen nicht mehr nach dem Gerät. „Text oder nur Symbol" beantwortet allein `DetailTouchLogic.iconOnly`. Paket 9 kann den Schalter und alle Zweige `else` dahinter löschen, dazu `KeyLookPages` (heute alles wahr) und in `DetailScreen.kt` den Zweig mit drei Knopfreihen. Der Standardwert ist noch `false`: Vorher prüfen, ob etwas außerhalb eines `KeyLookScope` steht, es bekäme dann auch am TV den neuen Look.
- **Für den Nutzer spürbar:** Die Seitenleiste zeigt auf Touch die Namen unter den Symbolen und ist dafür breiter (Handy rund 75 statt 47 dp). Texte und Symbole sind auf dem Handy größer (Text mindestens 11 sp, vorher 8 bis 9). Was man drückt, leuchtet in der Akzentfarbe. Hinweise sprechen vom Berühren statt von OK.
- Entschieden: Der gedrückte Zustand kommt für die ganze App aus `KeyPress` in `App()`; neue Elemente brauchen nur `clickable` nach `clip` und Hintergrund.
- Entschieden: Hochkant behält ein Designpixel die Größe vom Querformat, sonst wird alles winzig. Dafür zeigt die Seite weniger: Reiter in eigener Zeile, keine Uhr, drei Poster je Reihe, Einstellungen zweispaltig, Live TV ohne Programmfeld, Suche übereinander. Schalter im Code: `Design.narrow`. Die Einstellung fürs Querformat und ihr Standard sind unverändert.
- Entschieden: Sports Hub am Tablet quer: Die Liste hat die volle Breite, bis man ein Spiel antippt; dann steht die Spielseite rechts, die Liste markiert das Spiel. Ohne Umbau der Navigation: Team-, Liga- und Senderseiten liegen weiter als Fenster darüber.
- Offen: Auf Detailseiten gibt es auf Touch keinen sichtbaren Zurück-Knopf (war so, Zurück-Geste geht). Eingabefelder außerhalb der Ersteinrichtung verlassen sich wie bisher darauf, dass Android die Seite über die Tastatur schiebt (`aboveKeyboard` nur in der Ersteinrichtung); am Gerät prüfen, vor allem Live TV > Sender suchen quer. „Categories" im Suchknopf der Kategorienseite ist nicht übersetzt (war so, auch am TV).
- Nicht gezeichnet: Tablet hochkant, Player auf Tablet und hochkant, offene Tastatur, lange Sprachen, Arabisch und Hebräisch auf dem Handy, mehrere Playlists in der Kopfzeile, Kameraausschnitt. Alles ohne Gerät.
- Bildwerkzeug: `TouchShotTest.kt.txt` zeichnet dieselbe Seite auf Handy, Tablet, hochkant und TV (je Seite eine Klasse). `press(x, y)` hält den Finger gedrückt. Mehr Klassen auf einmal: `SHOT_TIMEOUT=900` vor `shots.sh`.

## Aufräumen und Code-Prüfung (T-395)

- Aufgabe mit allen Befunden: `docs/tasks/T-395-redesign-cleanup-review.md`.
- `dev` ist nicht weiter als die gemeinsame Basis (`d7834887`), es gab nichts zu mergen.
- Der Umschalter ist weg (`LocalKeyLook`, `KeyLookScope`, `KeyLookPages`, `keyLook` in `AppDialog`). Eine neue Seite nimmt einfach die Bausteine. 99 Bilder vorher und nachher unterscheiden sich nur in Uhr- und Programmzeiten.
- **Behobene Fehler:** großes QR-Bild lag nach der Anmeldung vom Handy über dem Ergebnis; „Auswahl ändern" wirkte bei Portalen und gespeicherten Playlists nicht; abgewählte Inhalte kamen nach einem Neustart zurück; Einfacher Modus: Serie fortsetzen nach einem App-Start, Absturz bei doppeltem Sender, alte Filmseite nach dem Beenden; Sports Hub: „Spielplan" behielt den Archivfilter.
- Entschieden: Die wirkungslose Fokusregel der Reiter in den Einstellungen ist entfernt statt repariert. Sie wieder einzuschalten machte die Reiter am echten Fire TV unerreichbar (`27d5d8bc`), das geht nur mit Gerät. Nach oben landet der Fokus also auf dem nächstgelegenen Reiter, nicht auf dem offenen.
- Entschieden: 132 Wörterbucheinträge, die seit dem Redesign nirgends mehr wörtlich vorkommen, bleiben (Schlüssel können zur Laufzeit zusammengesetzt sein; 425 waren schon vorher unbenutzt). `UpdateCard.kt` bleibt, weil `FEATURES.md` das so festhält und es nicht vom Redesign stammt.
- Entschieden: Die drei alten Registermarker waren nur veraltet, das Verhalten ist da. Die Registerprüfung muss ab jetzt 0 fehlende Marker zeigen.
- Für 9b: Zuerst am Gerät zu testen sind Anmeldung vom Handy, „Weiterschauen" im Einfachen Modus direkt nach einem App-Start und die Reiter der Einstellungen (jeder mit Links und Rechts erreichbar).
- Bildwerkzeug: Bilder aus einem eigenen `git worktree` zeichnen, dann kann nebenher weitergebaut werden.

## Gesamtprüfung (T-396)

- Aufgabe mit allen Befunden: `docs/tasks/T-396-redesign-final-check.md`. Register B-461 bis B-463. **Für den Nutzer: `TESTLISTE.md`.**
- Prüfungen: 3258 Tests ohne Fehler (2 übersprungen), `assembleDebug` ohne Fehler, `behaviour-check` 0 fehlende Marker, `ui-check`, `untranslated-check` und `focus-check` ohne Funde.
- Gezeichnet: jede Seite am TV mit sehr heller und sehr dunkler Akzentfarbe, auf Ukrainisch und auf Arabisch (schwaches Gerät), am Handy quer auf Ukrainisch und Arabisch, am Tablet quer auf Französisch.
- **Kategorienseite ohne Cursor:** Fehler des Bildwerkzeugs. Es rechnete nach einem Seitenwechsel kein Layout; am Gerät endet jedes Bild mit einem. Mit unveränderter App ist der Cursor sofort da, auch auf Film- und Serienseiten.
- **Für den Nutzer spürbar:** Geräte mit wenig Arbeitsspeicher (bis etwa 1,5 GB) zeigen die schlichte Fassung jetzt von selbst. So war es vorgegeben (Nachtauftrag, Frage 1), eingebaut war es bisher nicht. „Starkes Gerät“ schaltet alles wieder ein.
- Entschieden: Eine eigene Akzentfarbe, die fast so dunkel ist wie der Hintergrund, wird etwas heller gezeichnet; gespeichert bleibt sie, wie sie ist. Die fertigen Farbschemata ändern sich nicht.
- Entschieden: Leere Seiten aus dem Menü sehen alle gleich aus (Mitte, gestrichelte Poster); leere Teile einer Seite stehen weiter links.
- Entschieden: Die Filmseite behält auf schwachen Geräten zwei Verläufe über einem halb so großen Bild, sonst ist der Text schlecht lesbar.
- Nicht gezeichnet: Update-Fenster, laufende Downloads, Ergebnisse von Discover, echte Ton- und Untertitelspuren, Aufstellungen, Player am Tablet und hochkant, offene Tastatur.
- Bildwerkzeug: `OverShotTest.kt.txt` zeichnet jede Seite in jedem Aussehen (`'*OverDark*'`, `'*OverAr*'` und so weiter). `onStep` öffnet vor einem Schritt die nächste Seite, `moreMs` gibt einem langen Lauf mehr Zeit.

## Impeccable-Checkliste

| Phase | Befehl | Stand |
|---|---|---|
| 1 | `init` (PRODUCT.md, Platform android, TV und Telefon gleichrangig) | erledigt 21.12.: alte Look-Vorgaben entfernt, TV und Telefon gleichrangig. Rückfragen zum Produkt laufen über STOP 1 |
| 1 | `document` | bewusst nicht (würde den alten Look festschreiben) |
| 2a | `shape` Startseite; `shape` Kanal-/Programmliste | erledigt 21.12., Ergebnis in `shape/` |
| 2a | `bolder` / `quieter` / `typeset` / `layout` / `colorize` (wo Varianten zu ähnlich sind) | `typeset`, `layout` angewendet; `quieter` nur teilweise gelesen; `bolder`, `colorize` nicht nötig, Richtungen sind klar verschieden |
| 2b | `shape` vor jedem größeren Bildschirmkonzept | offen |
| 2b | `live` (anbieten, wenn unentschieden) | offen |
| 3 | `critique` auf drei zusammengesetzte Bildschirme | offen |
| 4 | `document` nach Freigabe des Piloten (DESIGN.md) | offen |
| 5 | je Bildschirm: `audit`, Korrekturen, `polish`; dazu `adapt`, `harden`, `onboard`, `clarify`, `animate` wo passend | Tabelle folgt mit dem Inventar |
| 5 | Paket 2: `critique` vorher, `audit` (16/20), `polish` | erledigt 21.12., Befunde in `docs/tasks/T-386-key-look-home-live.md` |
| 5 | Paket 3: `critique` vorher, `audit` (17/20), `polish` | erledigt 22.12., Befunde in `docs/tasks/T-387-quick-settings-panel.md` |
| 5 | Paket 4: `critique` vorher (14/40), `audit` (17/20), `clarify`, `polish` | erledigt 22.12., Befunde in `APPEARANCE.md` und `docs/tasks/T-388-appearance-studio.md` |
| 5 | Paket 5: `critique` vorher (17/40), `audit` (17/20), `clarify`, `polish` | erledigt 22.12., Befunde in `docs/tasks/T-389-boomer-mode.md` |
| 5 | Paket 6: `critique` vorher (18/40), `audit` (17/20), `clarify`, `polish` | erledigt 22.12., Befunde in `docs/tasks/T-390-sports-hub.md` |
| 5 | Paket 7a: `critique` vorher (20/40), `audit` (17/20), `harden`, `polish` | erledigt 22.12., Befunde in `docs/tasks/T-391-search-guide-windows.md` |
| 5 | Paket 7b: `critique` vorher (18/40), `audit` (17/20), `onboard`, `clarify`, `polish` | erledigt 22.12., Befunde in `docs/tasks/T-392-first-setup-import.md` |
| 5 | Paket 8: `critique` vorher (22/40), `audit` (17/20), `polish` | erledigt 22.12., Befunde in `docs/tasks/T-393-player-look.md` |
| 5 | Paket 8b: `critique` vorher (19/40), `adapt` (nativ), `audit` (17/20), `polish` | erledigt 22.12., Befunde in `docs/tasks/T-394-phone-tablet-look.md` |
| 6 | `critique` (29/40), `audit` (17/20), `optimize` (schwache Geräte, nur Code), `polish` über die ganze App | erledigt 22.12., Befunde in `docs/tasks/T-396-redesign-final-check.md` |
| alle | `overdrive` | verboten |

## Prüfumgebung (am 21.12.2026 ausprobiert)

- **Build und Tests laufen hier:** `testDebugUnitTest assembleDebug` erfolgreich, 3119 Tests, 0 Fehler, 2 übersprungen, knapp 5 Minuten. Die Aussage in `CLAUDE.md` Abschnitt 3 („cannot run Gradle") gilt für diese Umgebung nicht mehr.
- Pro neuem Container nötig: Android-SDK nach `/opt/android-sdk` (`cmdline-tools` von `dl.google.com`, dann `platform-tools`, `platforms;android-37.0`, `build-tools;37.0.0`, `ANDROID_HOME` setzen) und JDK 25 (`apt-get install openjdk-25-jdk-headless`, foojay ist gesperrt).
- Kein `/dev/kvm`, also kein brauchbarer Emulator. Leistung, Fernbedienung, Wiedergabe und Touch testet der Maintainer.
- **Screenshots der echten App funktionieren:** Roborazzi 1.82.0 mit Robolectric 4.19-beta-1 (sdk 36) rendert `MainActivity` im Demo-Modus für TV und Telefon in rund 35 s. Nur in einer Wegwerfkopie probiert, nicht im Projekt. Vorlage: `evidence/SpikeShotTest.kt.txt`. Dort waren zusätzlich zwei Testschalter in `MainActivity` eingebaut (Startbildschirm überspringen, Reiter wählen).
- Dafür nötig: `isIncludeAndroidResources = true`; Maven-Central-Spiegel `https://maven-central.storage-download.googleapis.com/maven2` in `settings.gradle.kts` und als `robolectric.dependency.repo.url` (nur in dieser Umgebung, weil `gcp.mirrors.maven.org` gesperrt ist).
- Bilder vom heutigen Stand: `evidence/vorher-telefon-quer.jpg` (normaler Betrieb) und `evidence/vorher-tv-telefon.jpg` (TV, dazu Telefon hochkant erzwungen).

## F1 Fokusfarbe und Ladeanzeige (T-397, 22.12.2026)

- Erledigt und geprüft (nicht am Gerät). Details, geprüfte Dateien und Entscheidungen: `docs/tasks/T-397-focus-look-and-loading-sign.md`, Register B-464 und B-465.
- Für die nächsten Aufgaben: Jedes neue fokussierbare Element braucht `focusFill` + `focusOutline` + `FocusInkScope` (DESIGN.md Abschnitt 3). Flächen mit eigenem Grund darin `FocusInkScope(false)`, Senderlogos `LogoPlate`, blasse Flächen `focusTint`. Keine eigenen dunklen Farben je Seite, kein `KeyFocusFill` mehr.
- Warten: `LoadingCircle` / `LoadingLine`, nie `KeyLoader` (nur Playlist hinzufügen, Test `LoadingSignSourceTest`).
- Ohne Rückfrage entschieden: Hauptknopf im Fokus bei Weiß auch weiß (wie DEV); „Kategorien werden gelesen" gehört zum Hinzufügen und behält die Vierecke; Neuladen in den Einstellungen zeigt den Kreis.
- Impeccable: `audit` der geänderten Teile ohne offenen Befund.
- Bildwerkzeug: Maven-Drosselung: in `~/.gradle/init.d/mirror.gradle.kts` die URL der Central-Repositories ersetzen (`withType(MavenArtifactRepository)`), nur Zusatz-Repositories anhängen reicht nicht.

## F2 Glas, Kopfzeile, Seitenleiste (T-398, 22.12.2026)

- Erledigt und geprüft (nicht am Gerät). Details: `docs/tasks/T-398-glass-header-sidebar.md`, Register B-398 und B-466.
- Für die nächsten Aufgaben: `keyGlass` und `Tok.Glass` gibt es nicht mehr; kleine Tasten mit eigener Fläche nehmen `Modifier.solidKey`. Die Seitenleiste ist am TV 68 Designpixel breit (vorher 92), Seiten rechnen über `DS.SidebarW`. Der Knopf der Schnelleinstellungen sitzt in der Kopfzeile im Behälter (`grouped = true`), auf den anderen Seiten hat er weiter seine eigene Fläche.
- Ohne Rückfrage entschieden: Reiter sind einzelne Tasten statt einer gemeinsamen Leiste; „Alle anzeigen" ist eine kleine deckende Taste; der Ladebalken liegt über allen Seiten (nicht im Player und nicht im Einfachen Modus) und wandert, wenn die Größe unbekannt ist; am Handy dürfen Namen in der Leiste zweizeilig sein.
- Offen: Warum der Balken am Gerät nicht zu sehen war, ist unbestätigt (Code wie im DEV-Stand war vorhanden).

## F3 Live TV: Senderliste (T-399, 22.12.2026)

- Erledigt und im Bild geprüft (nicht am Gerät). Details und Maße: `docs/tasks/T-399-live-channel-rows.md`, Register B-467.
- Für die nächsten Aufgaben: Senderzeilen bauen `ChannelRowLines` + `Modifier.edgeProgress` (`ChannelRowLogic` für die Maße). Standardgröße ist „Klein" (`ChannelRowLogic.DEFAULT_SIZE`).
- Ohne Rückfrage entschieden: bei 12-Stunden-Uhr nur die Startzeit; „Klein" zeigt von der Qualitätsmarke nur die Auflösung; die Liste im Player nutzt immer „Klein"; der große Titel in der Vorschau rechts ist kleiner; Kacheln (Suche, Favoriten), Archiv und TV-Guide sind andere Elemente und bleiben.
- Bildwerkzeug: Bei 429 die Central-URL in `~/.gradle/init.d` ersetzen (`beforeSettings` und `allprojects`), sonst scheitert schon `foojay-resolver`.
- Offen: flüssiges Scrollen mit sehr langen Listen nur am Code beurteilt (kein zusätzliches Layout je Zeile, feste Höhen).

## F4 Filme, Serien, Kategorien, Filter, Kinoansicht (T-400, 22.12.2026)

- Erledigt und im Bild geprüft (nicht am Gerät). Details: `docs/tasks/T-400-movies-filters-cinema.md`, Register B-468 bis B-471.
- Für F5: „In der App abspielen" läuft in der Kinoansicht schon über den Weg des automatischen Trailers (`trailerAsked` in `DetailScreen.kt`); auf der vollen Detailseite nur die Bedingung `embedded` entfernen. Der automatische Trailer stoppt weiter bei jedem Tastendruck (`cursorStill`), das ist der gemeldete Sprung.
- Ohne Rückfrage entschieden: Standard der Kartengröße ist jetzt „Normal" (sieht auf der Startseite aus wie vorher); ein selbst gewähltes „Groß" ist jetzt wirklich größer (6 Poster). Filter wirken sofort, ohne „Anwenden". Bewertung ohne halbe Stufen. „Ansicht" und „Titel pro Zeile" stehen in den Schnelleinstellungen statt in der Filterzeile. Kinoansicht nutzt die vorhandene Einstellung „Trailer automatisch abspielen".
- Offen: Trailerwiedergabe in der Kinoansicht ungeprüft (nur am Gerät möglich).


## F5 Filmdetail und Trailer (T-401, 22.12.2026)

- Gebaut, im Bild geprüft, nicht am Gerät. Details: `docs/tasks/T-401-detail-buttons-and-trailer-view.md`, Register B-400, B-472.
- Für die nächsten Aufgaben: Knopffarben nur über `KeyRole` (`HeroButton(primary = true)`, `title = true`, sonst blau); Regel in `DESIGN.md` Abschnitt 3 (F6, F9, F12, F13). Trailer nur über `TrailerPreview` (unter der Seite) mit `TrailerControls`; Seiten ohne automatischen Trailer nehmen `PageTrailer` (wie Discover). `TrailerDialog` gibt es nicht mehr.
- Ohne Rückfrage entschieden: Startseite: Hoch und Runter holen wie bisher die Seite zurück (der Trailer läuft dahinter weiter), damit man beim Stöbern nicht festhängt; der Cursor startet dort auf „Trailer stoppen". Nach dem Beenden steht der Cursor auf „Trailer". In der Traileransicht entfallen „Von vorn" und alle anderen Knöpfe. „Trailer weiter" startet sofort.
- Offen: Bild und Ton der Trailer nur am Gerät prüfbar. Ursache des schwarzen Fensters nur vermutet (WebView innerhalb von Compose bzw. eines Fensters, wie T-032). Startseite und Discover in der Traileransicht nicht gezeichnet.

## F13 Player für Live TV (T-420, Branch `redesign-b`)

- Gebaut und im Bild geprüft, nicht am Gerät. Details und Entscheidungen: `docs/tasks/T-420-live-player-look.md`, Register B-520, B-521.
- Für F12: runde Knöpfe mit `PDiscButton` (gleiche Parameter wie `PRoundButton`, `main = true` für Abspielen). `PlayerMenuLogic.top`/`more` gelten nur noch für Filme und Serien.

## F9 Discover (T-405, 22.12.2026)

- Erledigt und im Bild geprüft, nicht am Gerät. Register B-500 bis B-503.
- Ohne Rückfrage entschieden: Fokus auf einem Poster ändert den großen Titel nicht mehr; OK tauscht ihn nach oben, die Detailseite öffnet der neue Knopf „Mehr Infos". Bei „Nichts gefunden" ohne Erweiterung führt ein Knopf zurück zur Auswahl. Einen Knopf „Gesehen" gibt es in Discover nicht, es kam keiner dazu.
- `protected-check` meldet drei entfernte Pref-Namen (`ipvio_previewrow`, `ipvio_recommended`, `ipvio_smartcat`); diese Aufgabe hat sie nicht angefasst.
- Neu im Bildwerkzeug: `DiscoverShotTest.kt.txt` (Ergebnisse mit erfundenen Titeln).

## F7 Sports Hub: Aufteilung und Dichte (T-403, 22.12.2026)

- Erledigt, im Bild geprüft, nicht am Gerät. Aufgabe mit Critique, Zahlen und Entscheidungen: `docs/tasks/T-403-sports-hub-tabs-density.md`, Register B-480 bis B-485.
- Acht Reiter, Sportarten mehrfach, „Alle Sportsender", zweispaltige Spielzelle `HubGameCell`. Spiele auf 960×540: Übersicht 7 → 17, Spielplan 8 → 27.
- Für F8: Reiter `SportHubLogic.TABS` und Abschnitte der Übersicht `SportHubLogic.SECTIONS` sind geordnete Listen mit festen Kennungen (`Tab.id`, `Section.id`). Ausblenden der Reiter gibt es schon (`hidden`), Reihenfolge und Abschnitte noch nicht gespeichert.
- Entschieden: Aus „Alle" heraus wählt der erste Haken nur diese Sportart (eigener Zustand, nicht wie bei Playlists erst alles abhaken). Der Schalter „Nur im Archiv" im Spielplan ist weg, dafür der Reiter Archiv. Die Sportauswahl wird jetzt gespeichert (neuer Schlüssel `sports`).


## F8 Sports Hub selbst zusammenstellen (T-404, 22.12.2026)

- Erledigt, im Bild geprüft, nicht am Gerät. Aufgabe: `docs/tasks/T-404-sports-hub-customize.md`, Register B-490 bis B-493.
- Entschieden: Die Vorschau nutzt immer erfundene Spiele (auch wenn echte geladen sind), damit jeder Abschnitt zu sehen ist und nichts abgefragt wird. „Groß" stellt Spiele in eine Spalte. „Ergebnisse verbergen" bleibt in Schnelleinstellungen und Einstellungen und steht nicht im Studio. „Alles zurücksetzen" setzt jetzt auch Reiter und Start-Reiter des Hubs zurück.
- Das Studio kennt jetzt `Screen.SPORT` und die Seite `StudioLogic.SPORT_HUB` (keine Kachel der Einstellungen).

## Zusammenführung F10 bis F13 auf `redesign-b`

- `redesign-b-f11`, `redesign-b-f10` und `redesign` sind in `redesign-b` gemergt. Konflikte nur in `Lang.kt`, `CHANGELOG.md`, Register und dieser Datei; beide Seiten sind erhalten. Keine T- oder B-Nummer ist dadurch doppelt.
- Tests, Build und Prüfskripte sind grün. Player, Einstellungsseiten, Auswahlfenster und die Liste der Live-Player-Tasten wurden im Bild geprüft, nicht am Gerät.
- Offen (nicht durch das Zusammenführen entstanden): Auf OLED-Schwarz, also auch im Stil „Schwaches Gerät", sind Eingabefelder nicht zu erkennen (Suche und API-Schlüssel), weil `KeyWell` dort Schwarz ist.
- Offen (aus F11): Im Stil Kompakt werden Sendernamen auf den Live-Karten der Startseite abgeschnitten.

## Zusammenführung F10 bis F13 auf `redesign` (T-460, 22.12.2026)

- `redesign-b` ist in `redesign` gemergt. Die zwei oben als offen genannten Darstellungsfehler sind behoben (Eingabefelder auf OLED-Schwarz, Sendernamen auf schmalen Karten). „Sports Hub anpassen“ zeigt markierte Werte jetzt auch in der Vorschau.
- Prüfungen: `testDebugUnitTest` 3362 Tests ohne Fehler (2 übersprungen), `assembleDebug`, `behaviour-check` 0 fehlende Marker (1553), `ui-check`, `focus-check`, `untranslated-check`, `protected-check` gegen d7834887 ohne Änderung. Nicht am Gerät.
- Bildwerkzeug: Tasten gehen nicht in Auswahllisten (`Popup`); ein eigener Test schickt sie an das oberste Fenster (`WindowManagerGlobal`).
- Vor der Gesamtprüfung F14 muss `dev` gemergt werden (`dev` hat seit dem Abzweig neue Einstellungen).

## G5 Filter, Kinoansicht, Detailseiten (T-474, 22.12.2026)

- Erledigt, im Bild und mit Tasten im Bildwerkzeug geprüft, nicht am Gerät. Register B-590 bis B-593.
- Ohne Rückfrage entschieden: Der Knopf der Schnelleinstellungen folgt dem letzten Filter; bei vielen Filtern bleibt er rechts stehen. Mit aktivem Filter führt Runter erst zu den Chips, dann zum Titel. Die Folgenzeilen bleiben beim Halten von Hoch oder Runter klein. In der zweispaltigen Ansicht steht die markierte Folge an zweiter Stelle der Liste.
- Gefunden und behoben: Bei 0 Treffern verdeckte die Kinoansicht den Leer-Hinweis.
- Beobachtet, nicht behoben (auch ohne diese Änderung): Im Bildwerkzeug steht der Cursor beim Öffnen der Rasteransicht in der Seitenleiste statt auf dem ersten Titel. Am Gerät prüfen.
- Neu im Bildwerkzeug: `BrowseShotTest.kt.txt` (Titelliste, Kinoansicht und Raster).

## G1 Discover nach dem Trailer (T-470, 22.12.2026)

- Ursache der übereinanderliegenden Seiten: Das Fenster hat keinen Hintergrund (T-296), die Wurzel lässt ihre Füllung unter dem großen Bild aus. `BillboardCover.covers` war kein Compose-Zustand; verschwand das Bild in einer eigenen Zeichenebene (`screenEnter`), zeichnete die Wurzel nie neu. Scharf erst nach dem Trailer, weil er die Wurzel einmal neu zeichnen lässt. Behoben in `BillboardBake.kt` und `BillboardBackdropBaked.kt`, dazu meldet die versteckte Startseite nichts mehr (`onScreen`). Außerhalb des Discover-Gebiets, weil die Ursache dort liegt.
- Absturz: nicht nachstellbar. Abgesichert: `onRenderProcessGone` im Trailer (ohne das beendet Android die App), „Letzter Absturz" nennt auch Stellen in Bibliotheken.
- Bildwerkzeug: Es zeichnet jedes Bild neu und zeigt stehengebliebene Reste nicht; nachweisen lässt sich das nur über eine Sonde auf der Wurzel. `DiscoverShotBase` beendet nach 100 s den ganzen Lauf.

## G9 Downloads automatisch löschen (T-478, 22.12.2026)

- Ursache bestätigt (fertige Downloads stehen nicht in `currentDownloads`), behoben, mit der echten Engine auf dem Baurechner geprüft, nicht am Gerät. Register B-610 bis B-614.
- Ohne Rückfrage entschieden: „Genutzt“ ist das letzte Abspielen; nie Abgespieltes zählt ab der ersten Prüfung. Während etwas spielt, wird nichts gelöscht. Kein neuer Text.
- Nebenbei behoben: Ein von Hand gelöschter fertiger HLS-Download ließ seine Segmente liegen.
- Beobachtet, nicht geändert (auch in `dev`): Die Engine führt eine Liste für alle Profile, die Dateien liegen je Profil.
- Bildwerkzeug: neu `DownloadCleanupTest.kt.txt` (echte Download-Engine).

## H5 Seite "Deine Playlist ist da" (T-494, 23.12.2026)

- Entfernt. Nach der ersten Playlist kommt die Startseite, nach einer weiteren der Reiter, von dem aus hinzugefügt wurde (wie vorher "Los geht's"; aus den Einstellungen ist das die Übersicht). Der Discover-Schritt für neue Nutzer mit TMDB-Schlüssel kommt wie bisher davor.
- Ersatzlos weg: Anzahl gewählter Kategorien und ohne Land, Hinweis auf den Einfachen Modus.
