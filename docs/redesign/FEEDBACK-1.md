# Rückmeldung nach dem ersten Gerätetest (22.12.2026) und Plan

Der Nutzer hat den Branch installiert und Seite für Seite durchgesehen. Alle Punkte stehen hier. Er hat alle nötigen Freigaben für diese Punkte erteilt, auch für neue Einstellungen. **Kein Merge nach `dev` oder `main`, kein PR, kein Release.** Jede Aufgabe läuft in einer eigenen Session, immer nur eine gleichzeitig.

Anleitung, Werkzeuge, Grenzen und Ablauf: `NIGHT-RUN.md`. **Wo diese Datei etwas anderes sagt, gilt diese Datei.** „DEV-Stand" heißt `origin/dev`: dort nachsehen, wie es vorher war (`git show origin/dev:<Datei>`).

## Neue Grundregeln (ersetzen die alten)

- **Fokus: Standard ist Weiß wie im DEV-Stand** (weiße Fläche, dunkle Schrift). Der Nutzer fand die grüne Akzentfläche gewöhnungsbedürftig. Wählbar: Weiß, Akzentfarbe, nur Umrandung.
- **Kein Glas** in der ganzen App. Deckende Flächen.
- **Die Ladeanimation mit den Vierecken gibt es nur beim Hinzufügen einer Playlist.** Überall sonst ein Kreis, der sich dreht, wie im DEV-Stand.
- **Knopffarben:** Hauptknopf Akzent. Schwarz für alles, was den Titel betrifft (Meine Liste, Favorit, Trailer, Gesehen). Blau für alle anderen.
- **Kompakter:** Mehr Inhalt auf einen Blick ist wichtiger als große Flächen. Gilt vor allem für Sports Hub, Einstellungen, Discover und Senderliste. (Ausnahme: Einfacher Modus.)
- Neue Einstellungen kommen in Backup, Zurücksetzen und Einstellungssuche. Wer nichts gewählt hat, bekommt den neuen Standard.
- Handy und Tablet ziehen mit, soweit es dort passt. Schwache Geräte bleiben schlicht.

## Entscheidungen des Nutzers (22.12.2026)

- Live-Player: Knöpfe **links** (F13). Filmplayer: zentriert (F12).
- Sports Hub: alle acht Reiter wie im DEV-Stand, jeder ausblendbar (F7, F8).
- Score-Overlay im Live-Player ab Werk ausgeblendet, in den Einstellungen einschaltbar (F13).
- Untertitel bei Live TV nur zeigen, wenn der Sender welche hat (F13).
- Die schlichte Fassung geht auf schwachen Geräten weiter von selbst an, zusätzlich zum neuen Stil (F11).
- **Modell: Alle Sessions laufen mit Sonnet, Aufwand mittel. Nie Opus.** Die Haupt-Session verteilt und prüft nur.

> F10 bis F13 baut der zweite Arbeitsstrang auf `redesign-b`, siehe `PARALLEL.md`. Der erste Strang hört nach F9 auf und wartet auf den Nutzer.

## Aufgaben

### F1 Fokusfarbe und Ladeanzeige (ganze App)
- [x] Einstellung „Fokus" unter Design und Farbe: Weiß (Standard), Akzentfarbe, nur Umrandung. Wirkt überall, auch im Player, in Fenstern und auf Kacheln. Im Studio sofort zu sehen. Schrift und Symbole auf jeder Variante gut lesbar.
- [x] Ladeanimation mit den Vierecken nur noch bei „Playlist hinzufügen". Sonst der drehende Kreis, auch im Player; wo gar keine Anzeige nötig ist, keine.

### F2 Glas, Kopfzeile, Seitenleiste
- [x] Startseite, Filme, Serien: Glas entfernen, auch am Knopf „Alle anzeigen".
- [x] Uhrzeit ohne Behälter.
- [x] Knopf der Schnelleinstellungen in den Behälter zu Aktualisieren, Hinweisen und Profil setzen.
- [x] Beim Aktualisieren der Playlist fehlt der dünne Ladebalken, der zeigt, wie weit es ist. Wieder einbauen.
- [x] Seitenleiste schmaler: Logo ganz weg, damit alle Seiten mehr Platz haben.

### F3 Live TV: Senderliste
- [x] Logos weiter nach links, der Abstand zur Seitenleiste ist zu groß.
- [x] Bei „Normal" fehlen Infos, oft sogar der Name des Senders. „Klein" wird Standard. Gestaltung überarbeiten: Sender **und** laufende Sendung müssen in der Zeile lesbar sein, ohne die Vorschau rechts anzusehen, in jeder Größe.
- [x] Fortschrittslinie dünner und an den unteren Rand der Zeile, wie der Balken auf den Titelkarten.

### F4 Filme, Serien, Kategorien, Filter, Kinoansicht
- [x] Diashow auf Filme und Serien: neben Abspielen der Knopf **Info** wie auf der Startseite statt „Zur Liste".
- [x] Schnelleinstellungen: Kartengröße „Normal" und „Groß" sind gleich groß. Fehler beheben, drei klar verschiedene Größen.
- [x] Kategorienseite: Beim Öffnen der Suche wird das Eingabefeld riesig. Es soll gleich groß bleiben.
- [x] Filter: Jahresauswahl neu gestalten, sie ist unschön und schlecht zu bedienen. Bewertung gleich mit, im selben Muster.
- [x] Kinoansicht: Knopf für Schnelleinstellungen mit den Ansichtseinstellungen. Dazu eine neue Einstellung, ob der Trailer auf der Infoseite von selbst läuft.
- [x] Kinoansicht, Detail nach Runter: Auch dort den Trailer in der App abspielen können.

(F4: gebaut und im Bild geprüft, nicht am Gerät. Trailerwiedergabe selbst ließ sich hier nicht abspielen. T-400.)

### F5 Filmdetail und Trailer
- [x] Knopffarben nach der Grundregel oben. Abspielen bleibt, wie es ist.
- [x] Während der Trailer läuft, gibt es „Abspielen" und „Trailer stoppen". Sobald der Cursor auf „Trailer stoppen" geht, springt die Ansicht zurück, der Cursor landet auf „Abspielen", und OK startet den Film. Neu: Die Traileransicht endet **nur** durch Zurück oder „Trailer stoppen", nicht durch Bewegen des Cursors. Auch auf der Startseite prüfen (Billboard). (Tasten als JVM-Test und im Bild; am Gerät ungeprüft. Startseite nur am Code geprüft.)
- [ ] „In der App abspielen" zeigt nur ein schwarzes Bild, der automatische Trailer funktioniert. Der Knopf soll genau dasselbe tun wie das Warten auf den automatischen Trailer. Gilt auch für den Trailer in Discover (F9) und die Serienseite.

(F5: gebaut und im Bild geprüft, T-401. **Ob Bild und Ton bei „In der App abspielen" wirklich kommen, ist nur am Gerät prüfbar und noch offen**, deshalb dieser Haken erst danach.)

### F6 Seriendetail
- [x] Knopffarben wie beim Film.
- [x] „Mehr anzeigen" weg, alle Knöpfe in eine Reihe. Nur **ein** Download-Knopf, danach Auswahl „Folgen wählen" oder „Staffel wählen".
- [x] Bild rechts weg, es ist schon im Hintergrund zu sehen.
- [x] Marke „Als Nächstes" durch „Jetzt ansehen" ersetzen, den Knopf „Jetzt ansehen" in der Karte entfernen.
- [x] Staffelknöpfe schwarz wie die Titelknöpfe.
- [x] „Zu Folge springen" öffnet ein riesiges Eingabefeld. Viel kleiner.
- [x] „OK halten = gesehen" nicht mehr in die Folgenzeilen. Stattdessen ein Hinweistext oben rechts in der Ecke, auch dass Rechts in der Folgenliste zur nächsten Staffel führt (prüfen, ob es so ist, sonst einbauen).
- [x] Folgenzeile wird beim Markieren größer und zeigt die Beschreibung.
- [x] Besetzung und ähnliche Titel überarbeiten. Ähnliche Titel so groß wie auf der Filmseite und über die ganze Bildschirmbreite; die Folgenliste endet darüber.

(F6: gebaut und im Bild geprüft, T-402. Nicht am Gerät: Fernbedienung, Bildschirmtastatur, echte Downloads, Flüssigkeit beim Halten von Runter. „Links zur vorigen Staffel" gilt auf der ersten Folge einer Staffel, damit Links weiter unten wie bisher zu den Staffeln führt.)

### F7 Sports Hub: Aufteilung und Dichte
- [x] Alles kleiner und dichter, deutlich mehr auf einen Blick, auf allen Seiten des Hubs.
- [x] Reiter wie im DEV-Stand zurück: Übersicht, Live, Spielplan, Ligen, Teams, Favoriten, Sender, Archiv. **Ligen und Teams getrennt.** Die guten Teile der neuen Fassung behalten (Spielzeile mit Sendername, klare Zustände, Fehlerbehebungen).
- [x] Sportarten: Mehrfachauswahl wie bei den Playlists. (Logik als JVM-Test und Liste im Bild; das Anhaken mit Tasten ließ sich im Bildwerkzeug nicht durchspielen.)
- [x] Sender und Archiv: alle Sportarten als Filter sichtbar, wie im DEV-Stand. (Archiv mit Treffern nicht im Bild, nur leer.)
- [x] Seite „Alle Sportsender" zurück: links Alle, Kalender, Meine Teams, dann die Gruppen (Fußball usw.), rechts die Sender. An den neuen Look anpassen.

(F7: gebaut und im Bild geprüft, T-403. Nicht am Gerät.)

### F8 Sports Hub selbst zusammenstellen
- [x] Der Nutzer entscheidet selbst, welche Elemente er sieht und in welcher Reihenfolge, wie bei „Startseite anpassen": im Studio, mit Live-Vorschau, Rückgängig und Zurücksetzen. Dazu Reiter ein- und ausblenden und die Dichte.

(F8: gebaut und im Bild geprüft, T-404. Nicht am Gerät.)

### F9 Discover
- [x] „Mein Profil" und „Einstellungen" sind viel zu groß. Kleiner, Symbol mit Text, eckig, und klar als Discover-Knöpfe erkennbar, nicht zu verwechseln mit dem Profil der Kopfzeile.
- [x] Ergebnisse: „Auswahl ändern", Profil, Einstellungen ebenfalls viel kleiner.
- [x] Titel unten etwas größer, die Marke „FILM" wird abgeschnitten und muss kleiner werden. Überschrift über der Reihe, etwa „Passende Titel".
- [ ] Trailer zeigt nur Schwarz (Lösung aus F5 benutzen). (Angeschlossen und im Bild geprüft; ob Bild und Ton wirklich kommen, ist nur am Gerät prüfbar.)
- [x] Der große Titel oben darf nicht auch an erster Stelle der Vorschläge unten stehen.
- [x] Bei jedem Druck auf „Weiter" oder „Kein Interesse" verschwindet der Trailer-Knopf und kommt wieder. Er soll ruhig stehen bleiben.
- [x] Nach „Mehr davon" springt der Cursor auf Abspielen. Der Cursor bleibt immer auf dem gedrückten Knopf.

(F9: T-405, gebaut und im Bild geprüft, nicht am Gerät. „Auswahl ändern" steht nur auf den Ergebnissen.)

### F10 Einstellungen
- [x] Suchfeld viel zu hoch und groß.
- [x] Übersicht: Beschreibungen sind uneinheitlich, manche kleben am unteren Rand und sind abgeschnitten. Alles muss ganz lesbar und gleich ausgerichtet sein.
- [x] Alle Unterseiten (Allgemein und die übrigen, Beispiel API-Schlüssel) dichter, damit mehr Einstellungen auf einmal zu sehen sind.

(F10: gebaut und im Bild geprüft, nicht am Gerät. T-440.)

### F11 Appearance (der Nutzer lobt das Studio ausdrücklich: Muster behalten)
- [x] Ansicht: Gruppe „Beim Laden" ganz entfernen.
- [x] Stile richtig ausarbeiten: Drei sind zu wenig, und man sieht fast keinen Unterschied. Mehr und deutlich verschiedene Stile, dazu einer für schwache Geräte.
- [x] Anzeigegröße, Schriftgröße, Schriftart usw.: schon das Markieren eines Werts zeigt ihn in der Vorschau, OK übernimmt, Zurück verwirft.

(F11: gebaut und im Bild geprüft, nicht am Gerät. T-430.)

### F12 Player für Filme und Serien
- [x] Die Knöpfe gefallen nicht, die ursprünglichen waren schöner: rund wie im DEV-Stand, in Schwarz wie auf der Detailseite, **zentriert**.
- [x] Einstellungen wieder auf einer Ebene, ohne „Weitere Einstellungen".
- [x] Laden im Player: nur der drehende Kreis.

(F12: gebaut und im Bild geprüft, nicht am Gerät, T-450. Der Ladekreis war schon seit F1 so.)

### F13 Player für Live TV
- [x] Knöpfe rund wie im DEV-Stand, in Schwarz. Der dunkle Hintergrund der Leiste ist zu groß, viel kleiner.
- [x] Sendername, Logo, Sendung, Fortschritt und „Danach" nach **oben links**, LIVE bleibt oben rechts. Unten bleiben nur „Zuletzt gesehen", die Knöpfe und der Hinweistext.
- [x] Eigene Einstellungen statt derselben wie im Filmplayer: nur, was bei Live TV sinnvoll ist. Untertitel nur, wenn der Sender welche hat. Score-Overlay stört, wenn man nie Sport schaut: ab Werk aus dem Menü, einschaltbar.
- [x] Einstellung zum Anpassen: welche Knöpfe im Live-Player erscheinen und in welcher Reihenfolge, getrennt vom Filmplayer (vorhanden: `PlayerButtonPrefs.kt`).

(F13: gebaut und im Bild geprüft, nicht am Gerät, T-420. Ob ein Sender Untertitel meldet, ist nur am Gerät zu sehen.)

### F14 Gesamtprüfung
- [ ] Jeden Haken dieser Datei am Code und im Bild nachprüfen, Code-Review des Unterschieds seit 9c36b620, `TESTLISTE.md` erneuern.

## Ablauf je Aufgabe

1. `git fetch origin redesign dev`, Branch `redesign` auschecken und aktualisieren. Lesen: `CLAUDE.md`, diese Datei ganz, `NIGHT-RUN.md`, `docs/DESIGN.md` Abschnitt 3, die letzten Aufgabendateien in `docs/tasks/`, die das Gebiet betreffen.
2. Nur die eigene Aufgabe bauen. Keine Rückfragen; bei Zweifeln die empfohlene Lösung nehmen und in `STATUS.md` festhalten. Keine Subagenten, kein Modellwechsel, keine weitere Session.
3. Fokussierbares: `focusFill`, `focusOutline`, `FocusInkScope`, `LogoPlate` (siehe `DESIGN.md`). Warten: `LoadingCircle`, `LoadingLine`. Fenster: `AppDialog`, `AppPopup`, `AskDialog`. Logik in `*Logic.kt` mit Tests. Neue Texte in alle vorhandenen Sprachen.
4. Skills `ui-system` und `impeccable` (critique vorher, audit und polish danach; `overdrive` gesperrt).
5. Mit `docs/redesign/tools/shots.sh` zeichnen und jeden Bogen wirklich ansehen: TV in Ruhe und mit Fokus, schwaches Gerät, Handy quer. Jeden Punkt der Aufgabe im Bild wiederfinden. Bilder nur zur eigenen Kontrolle. Bei 429 von Maven Central hilft der Spiegel aus `STATUS.md` in `~/.gradle/init.d`.
6. Prüfen: `testDebugUnitTest`, `assembleDebug`, `behaviour-check` (0 fehlende Marker), `ui-check`, `focus-check`, `untranslated-check`, `protected-check` gegen `origin/dev`.
7. Register, `CHANGELOG.md`, `DESIGN.md` bei neuen Regeln, Aufgabendatei mit der nächsten freien Nummer, Haken hier. Einen Haken nur setzen, wenn der Punkt gebaut **und** geprüft ist; sonst den Grund dazuschreiben.
8. Kleine englische Commits nach `redesign` pushen. Kein PR, kein Merge nach `dev` oder `main`, kein Release, kein Force-Push.
9. Zum Schluss, auch bei Teilerfolg, mit `send_message` (claude-code-remote) an die Haupt-Session berichten: letzter Commit, was geändert ist, welche Prüfungen mit welchem Ergebnis liefen, was offen oder ungeprüft ist, was die nächsten Aufgaben wissen müssen.
