# Testliste zum Redesign (F1 bis F13 und G1 bis G8)

Stand 22.12.2026, Branch `redesign`. Geprüft sind Build, automatische Tests und gezeichnete Bilder. Die Änderungen nach deinem ersten Test sind **noch nicht am Gerät** gelaufen.

Punkt abhaken, wenn es wie beschrieben passiert. Sonst Gerät, Seite und letzte Taste notieren.

**Vor dem Update:** Sicherung machen (Einstellungen > Sicherung) und die neue Version über die alte installieren. Der Testbau (`assembleBench`, optimiert, oder `assembleDebug`, langsamer) ist eine eigene App und fängt leer an; „Daten noch da“ prüfst du nur mit einem Bau mit deinem Schlüssel.

**Stand 23.12.2026:** Am Emulator geprüft (eigener Bau aus `dev`). Alles in Ordnung, was hier nicht steht. Offen und in Arbeit (`FEEDBACK-3.md`): Downloads zu versteckt, Absturz im Sports Hub, Senderauswahl, Serien in der Kinoansicht, eigener Punkt für Updates.

## Runde 2: deine letzten Punkte (G1 bis G8, etwa 15 Minuten)

1. [ ] **Discover.** Vier Fragen beantworten > Trailer starten > stoppen > immer weiter Zurück bis „Los geht's". Einmal mit dem Knopf stoppen, einmal mit Zurück. → Nichts liegt übereinander, kein Absturz. Stürzt es ab: Einstellungen > Diagnose > „Letzter Absturz" notieren.
2. [ ] **Filmplayer.** → Pause genau in der Mitte, Einstellungen rechts, Knöpfe klein, aber vom Sofa erkennbar.
3. [ ] **Live TV.** → Rechts stehen die kommenden Sendungen untereinander über die ganze Breite.
4. [ ] **Scrollen.** Senderliste und TV-Guide mit gedrückter Taste. → Flüssig?
5. [ ] **Sports Hub > Sender.** → Jedes Spiel einmal mit Senderzahl; OK zeigt die Sender, ein Sender startet.
6. [ ] **Sports Hub > Sender > Suche.** Mannschaft eingeben. → Spiel und Sender erscheinen; X und Zurück leeren die Suche.
7. [ ] **Filter Bewertung.** → Auswahlliste wie früher, kein eigenes Fenster.
8. [ ] **Kinoansicht.** Hoch. → Cursor auf den Filtern, Schnelleinstellungen am Ende der Zeile. Runter führt zum vorigen Titel.
9. [ ] **Film- und Seriendetail.** → Schwarze Knöpfe zusammen direkt nach Abspielen.
10. [ ] **Folgen.** Einzeln und mit gedrückter Taste durchgehen. → Markierte Folge sofort groß, die Liste bleibt ruhig.
11. [ ] **Einstellungen, Übersicht.** → Kacheln gleich groß; Zurücksetzen, Spende und Über unten rechts.
12. [ ] **Allgemein, API-Schlüssel, Playlists.** → Bei jedem Text ist klar, wozu er gehört.
13. [ ] **Suche in den Einstellungen.** Treffer öffnen, Zurück, Zurück. → Erst die Treffer, dann die Übersicht. X geht auch. App auf Englisch: „card size" findet etwas.
14. [ ] **Seitenleiste.** → Einträge senkrecht in der Mitte, Downloads dabei; ausblenden und einblenden wirkt sofort.
15. [ ] **Download.** Film und Folge starten. → Meldung, Eintrag mit Fortschritt auf der Seite. App ganz schließen und öffnen: steht noch da. Bei „Fehlgeschlagen" den Grund notieren.
16. [ ] **Suche.** Text eingeben, X drücken. → Cursor bleibt auf X.
17. [ ] **Playlist mit dem Handy bearbeiten.** → QR-Code da, das Handy öffnet die Seite, die Änderung kommt an.

## Schnelltest am Fire TV (etwa 15 Minuten)

1. [ ] **Trailer in der App.** Film öffnen > „Trailer“ > „In der App abspielen“. → Bild **und** Ton kommen, nichts bleibt schwarz. Dasselbe auf einer Serienseite und in Discover.
2. [ ] **Trailer stoppen.** Während der Trailer läuft mit Links und Rechts zwischen „Abspielen“ und „Trailer stoppen“ wechseln. → Der Trailer läuft weiter. Erst „Trailer stoppen“ oder Zurück beendet ihn, der Cursor steht dann auf „Abspielen“.
3. [ ] **Live-Player.** Sender starten, OK. → Oben links Logo, Nummer, Sendung und „Danach“, oben rechts LIVE, unten runde Tasten links. Bild dahinter gut zu sehen. Zehnmal umschalten: so schnell wie vorher.
4. [ ] **Filmplayer.** Film starten, OK. → Runde Tasten mittig. „Einstellungen“ ist eine einzige Liste. Beim Laden dreht sich nur ein Kreis.
5. [ ] **Senderliste.** Live TV und die Liste im Player. → Sendername und laufende Sendung in jeder Zeile lesbar, Logo nah am Menü.
6. [ ] **Sports Hub.** Alle acht Reiter durchgehen, mehrere Sportarten anhaken. → Viel auf einen Blick, nichts abgeschnitten.
7. [ ] **Sports Hub anpassen** (Stift neben den Reitern). Reiter verschieben und ausblenden, „Dichte“ öffnen und über die Werte gehen. → Die Vorschau zeigt schon den markierten Wert, Zurück verwirft ihn, OK übernimmt. „Rückgängig“ geht.
8. [ ] **Stile.** Einstellungen > Design und Farbe > Stil: über alle sieben gehen, einen mit OK wählen, danach zurück auf deinen. → Jeder sieht deutlich anders aus.
9. [ ] **Fokusfarbe.** Design und Farbe > „Fokus“: Weiß, Akzentfarbe, nur Umrandung. → Wirkt überall, auch im Player; Schrift immer lesbar.
10. [ ] **Ladebalken.** Playlist aktualisieren. → Oben läuft ein dünner Balken bis zum Ende.

## Ausführlich je Seite

### Zuerst: Daten und Anmeldung
- [ ] Nach dem Update sind Playlists, Favoriten, Meine Liste, Verlauf, Profile, Farben und Einstellungen wie vorher, auch deine Wahl bei Senderzeilen, Sport-Reitern und Player-Tasten.
- [ ] Einstellungen > Playlists > Weitere Playlist > Mit dem Handy eintragen. → QR-Code, die Playlist lädt, danach die Seite mit den Zahlen.
- [ ] Sicherung erstellen und wiederherstellen. → Stil, Fokus, Sports-Hub-Aufbau und Live-Player-Tasten kommen mit.

### Startseite, Filme, Serien
- [ ] Mit allen Pfeiltasten durch Kopfzeile, Banner und Reihen. → Man sieht immer, wo der Cursor steht; kein durchsichtiges „Glas“ mehr, Uhrzeit ohne Kasten.
- [ ] Diashow auf Filme und Serien: neben Abspielen steht „Mehr Infos“.
- [ ] Schnelleinstellungen > Kartengröße: Klein, Normal, Groß sehen klar verschieden aus.
- [ ] Stil „Kompakt“, Reihe „Live TV“: lange Sendernamen stehen zweizeilig und sind lesbar (ohne Uhrzeit, mit Fortschritt).

### Kategorien, Filter, Kinoansicht
- [ ] Kategorien: Suche öffnen. → Das Feld bleibt so groß wie der Knopf.
- [ ] Filter „Jahr“ (Fenster) und „Bewertung“ (Auswahlliste): Werte wählen, zurücksetzen.
- [ ] Kinoansicht: Schnelleinstellungen, Trailer auf der Infoseite an und aus, „In der App abspielen“.

### Film- und Serienseite
- [ ] „Meine Liste“, „Favorit“, „Trailer“, „Gesehen“ sind schwarz, der Rest blau.
- [ ] Serie: alle Knöpfe in einer Reihe, ein Download-Knopf mit „Folgen wählen“ oder „Staffel wählen“.
- [ ] Folgenliste: markierte Folge wird größer und zeigt die Beschreibung. Rechts führt zur nächsten Staffel, Links auf der ersten Folge zur vorigen.
- [ ] „Zu Folge springen“ öffnet ein kleines Feld.
- [ ] Besetzung und ähnliche Titel unten über die ganze Breite.

### Live TV und TV-Guide
- [ ] Kategorie wählen, Sender starten, Zurück. → Kategorie und Sender wieder markiert.
- [ ] Senderzeilen Klein, Normal, Groß: Name, Sendung und dünne Fortschrittslinie passen.
- [ ] OK halten auf einem Sender: Favorit, Liste, Aufnahme.
- [ ] TV-Guide: Runter und Rechts gedrückt halten, eine vergangene Sendung aus dem Archiv starten.

### Live-Player
- [ ] Menü „Einstellungen“: nur, was zu Live TV passt. Untertitel nur bei Sendern, die welche haben.
- [ ] Senderliste (Links), TV-Guide (Rechts), Aufnahme, Zeitversatz, Mehrfachansicht wie vorher.
- [ ] Einstellungen > Live TV > „Player-Tasten (Live TV)“: „Score-Overlay“ dazunehmen, Reihenfolge ändern. → Der Player folgt, der Filmplayer bleibt.
- [ ] Sender, der nicht läuft: klare Meldung, Zurück geht immer.

### Film- und Serienplayer
- [ ] Spulen, Pause, nächste Folge, Intro überspringen, Zusatzbild.
- [ ] Audio und Untertitel wechseln: wirkt sofort und bleibt.
- [ ] Archivsendung: Tasten und „Zurück zu Live“.

### Discover
- [ ] „Weiter“, „Kein Interesse“, „Mehr davon“: Cursor bleibt auf dem gedrückten Knopf, „Trailer“ bleibt an seinem Platz.
- [ ] „Passende Titel“: der große Titel steht nicht noch einmal darunter.

### Sports Hub
- [ ] Alte Favoriten und Erinnerungen sind da. Versteckte Reiter von früher bleiben versteckt.
- [ ] OK auf ein laufendes Spiel: Spielseite, zweites OK startet den Sender.
- [ ] Reiter „Sender“ > „Alle Sportsender“: links die Gruppen, rechts die Sender.
- [ ] Reiter „Archiv“: ein vergangenes Spiel starten, Zurück, dann „Spielplan“: die kommenden Spiele sind da.
- [ ] „Sports Hub anpassen“: Reihenfolge der Abschnitte, Wappen, Sendername, Liga; danach „Zurücksetzen“.
- [ ] „Ergebnisse verbergen“: nirgends steht ein Ergebnis.

### Einstellungen und Studio
- [ ] Übersicht: alle Beschreibungen ganz lesbar; Suchfeld so hoch wie ein Knopf; Suche „Schrift“ springt zur Zeile.
- [ ] Unterseiten sind dicht; bei „API-Schlüssel“ passt alles auf einen Bildschirm.
- [ ] „Anzeigegröße“, „Schriftgröße“, „Schriftart“ öffnen und markieren: Vorschau folgt, Zurück verwirft.
- [ ] „Ansicht“ hat keine Gruppe „Beim Laden“ mehr.
- [ ] Startseite anpassen: Reihe mit OK greifen, verschieben, ausblenden, „Rückgängig“.
- [ ] Schriftgröße ganz groß: Übersicht und API-Schlüssel bleiben bedienbar.
- [ ] „Alles zurücksetzen“ zuletzt und nur nach einer Sicherung.

### Suche, Fenster, Downloads
- [ ] Hintergrund „OLED-Schwarz“: Suchfeld, API-Schlüssel und XMLTV sind auch ohne Cursor zu sehen.
- [ ] Suche mit Bildschirmtastatur und Sprache.
- [ ] Beim Löschen steht der Cursor auf „Abbrechen“.
- [ ] Download starten und ohne Internet abspielen.

### Einfacher Modus und Ersteinrichtung
- [ ] Aus drei Metern lesbar; Sender mit Hoch und Runter wechseln; „Einfachen Modus beenden“ und „PIN vergessen“ (zehn Sekunden halten) führen hinaus.
- [ ] Nach App-Neustart „Weiterschauen“ bei einer Serie.
- [ ] Frische Installation: falsches Passwort gibt eine klare Meldung, die Eingaben bleiben. Die Ladeanimation mit den Vierecken erscheint nur beim Hinzufügen einer Playlist.

## Handy (quer) und Tablet
- [ ] Alle Bereiche öffnen: Knöpfe mit Text oder Namen, nichts zu klein zum Treffen.
- [ ] Player: Tippen zeigt die Leiste, Doppeltipp spult; auf schmalen Geräten lässt sich die Tastenreihe schieben.
- [ ] Eingabefeld bleibt über der Tastatur sichtbar.
- [ ] Studio und „Sports Hub anpassen“: Zeilen mit den Pfeilen verschieben.
- [ ] Hochkant (Querformat ausschalten) und Tablet quer: nichts überlappt.

## Schwaches Gerät (Fire TV Stick)
Bei wenig Arbeitsspeicher geht die schlichte Fassung von selbst an (Einstellungen > Allgemein > Geräteleistung).
- [ ] Start messen: nicht langsamer als die alte Version.
- [ ] In langen Reihen Rechts gedrückt halten, Player-Leiste zehnmal öffnen: kein Stocken.
- [ ] Stil „Schwaches Gerät“: eckig, flach, ohne Bewegung; Eingabefelder sichtbar.
- [ ] 15 Minuten zwischen Startseite, Filmseite, Live TV und Player wechseln: kein Absturz.

## Sprache und Farben
- [ ] Arabisch oder Hebräisch: alles gespiegelt und lesbar.
- [ ] Eigene Farbe sehr hell und sehr dunkel: Hauptknopf und Cursor sichtbar.

## Offen oder ungeprüft

**Nur am Gerät prüfbar:** Trailerwiedergabe (Bild und Ton), Tempo, Speicher, Fernbedienung, Wiedergabe, Bildschirmtastatur, Gesten, echte Playlists, Downloads, Google Drive, Trakt.

**Nicht gezeichnet:** Update-Fenster, Trailer-Ansicht auf der Startseite, Archiv im Sports Hub mit Treffern, „Sports Hub anpassen“ am Tablet und gespiegelt.

**Bekannt:**
- Der Absturz in Discover ließ sich am Rechner nicht auslösen. Ob er weg ist, zeigt nur das Gerät.
- „Automatisch löschen" bei Downloads löscht vermutlich nie etwas (auch in `dev`). Nicht geändert, weil eine Behebung Dateien löscht.
- Google Drive fehlt in Bauten ohne `secrets.properties` und ist in deinem eigenen Bau da.
- Bei der normalen Kartengröße kann ein sehr langer Sendername auf den Live-Karten der Startseite mit „…“ enden.
- Neue Texte in 16 Sprachen hat kein Muttersprachler gelesen.
- Einstellungen: Von unten nach oben landet der Cursor auf dem nächsten Reiter, nicht auf dem offenen.
- Arabisch und Hebräisch: Im Live-Player steht die Uhrzeitspanne mit dem Ende zuerst.
- Warum der Ladebalken beim ersten Test fehlte, ist nicht geklärt. Bitte besonders prüfen (Schnelltest 10).

**Noch zu tun:** F14, die Gesamtprüfung. Davor muss `dev` in `redesign` gemergt werden. Kein Merge nach `dev` oder `main` ist erfolgt.

**Noch zu entscheiden:**
1. Playlist-Import weiterbauen (abgewählte Arten nicht laden, Länder als feste Regel)? Das braucht eine echte Playlist zum Testen.
2. „Boomer Mode“ lassen oder „Simple Mode“?
3. Zurück-Knopf auf Filmseiten am Handy ergänzen?
